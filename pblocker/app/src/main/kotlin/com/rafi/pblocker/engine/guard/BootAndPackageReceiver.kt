package com.rafi.pblocker.engine.guard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import com.rafi.pblocker.PBlockerApp
import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.engine.vpn.BlockerVpnService
import kotlinx.coroutines.launch

class BootAndPackageReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        val container = PBlockerApp.instance.container

        when (action) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                container.logger.info("Boot", "Received $action")
                ensureProtectionRunning(appContext)
                WatchdogScheduler.scheduleNext(appContext, INITIAL_BOOT_DELAY_MS, wakeDevice = true)
                if (hasInternet(appContext)) {
                    val pending = goAsync()
                    container.appScope.launch {
                        try {
                            container.ntpTimeProvider.syncFromNetwork()
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val pending = goAsync()
                container.appScope.launch {
                    try {
                        val synced = if (hasInternet(appContext)) container.ntpTimeProvider.syncFromNetwork() else false
                        val trusted = container.ntpTimeProvider.nowTrusted()
                        if (trusted.clockSpoofDetected || (!synced && container.policyRepository.lockPolicy.value.isUnlockPending)) {
                            container.policyRepository.recordTamperEvent("System clock changed during protected state")
                            NotificationHelper.showSecurityAlert(
                                appContext,
                                "Clock Tamper Warning",
                                "Manual time change detected. Time-delay lock relies on trusted NTP time."
                            )
                            container.heartbeatClient.sendAlert(
                                "Clock Tamper Detected",
                                "System clock was manually modified ($action)."
                            )
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }

            Intent.ACTION_PACKAGE_ADDED,
            Intent.ACTION_PACKAGE_REPLACED -> {
                val pkg = intent.data?.schemeSpecificPart ?: return
                if (pkg == appContext.packageName) return
                val extraBlocked = container.policyRepository.extraBlockedPackages.value
                val isHighRisk = BlockerConstants.isHighRiskBypassPackage(pkg, extraBlocked)
                if (isHighRisk && container.policyRepository.mode.value.isActive) {
                    container.policyRepository.recordTamperEvent("High-risk bypass app installed: $pkg")
                    NotificationHelper.showSecurityAlert(
                        appContext,
                        "Blocked Bypass App Detected",
                        "High-risk app ($pkg) was installed. Tamper Guard will block it."
                    )
                    container.onHighRiskPackageDetected?.invoke(pkg)
                    val pending = goAsync()
                    container.appScope.launch {
                        try {
                            container.heartbeatClient.sendAlert("High-Risk App Installed", "Package: $pkg")
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            BlockerConstants.ACTION_WATCHDOG_CHECK -> {
                runWatchdogCheck(appContext)
            }
        }
    }

    private fun runWatchdogCheck(context: Context) {
        val container = PBlockerApp.instance.container
        val mode = container.policyRepository.mode.value

        if (!container.prefs.verifyOrInitIntegrity()) {
            container.policyRepository.recordTamperEvent("Watchdog detected tampered config seal")
            container.policyRepository.setModeInternal(BlockMode.STRICT)
            NotificationHelper.showSecurityAlert(
                context,
                "Config Tamper Detected",
                "Local configuration integrity failed. Protection escalated to STRICT."
            )
        }

        val vpnAlive = BlockerVpnService.isRunning.value
        if (mode.isActive && !vpnAlive) {
            val restarted = ensureProtectionRunning(context)
            if (!restarted) {
                container.policyRepository.recordTamperEvent("Watchdog found VPN down and lacks permission to auto-restart")
                NotificationHelper.showSecurityAlert(
                    context,
                    "Protection Offline!",
                    "PBlocker DNS Shield is stopped. Open PBlocker immediately to re-enable."
                )
            }
        }

        if (mode.isActive) {
            WatchdogScheduler.scheduleNext(context)
        }

        // Skip unnecessary network/NTP wakeups if offline and nothing urgent is due
        val unlockPending = container.policyRepository.lockPolicy.value.isUnlockPending
        val ntpStale = (System.currentTimeMillis() - container.prefs.lastVerifiedUtcMs) > BlockerConstants.NTP_SYNC_VALIDITY_MS
        val needVpnAlert = mode.isActive && !BlockerVpnService.isRunning.value && VpnService.prepare(context) != null
        val heartbeatDue = container.heartbeatClient.isConfigured &&
            (System.currentTimeMillis() - container.prefs.lastHeartbeatUtcMs) >= BlockerConstants.HEARTBEAT_INTERVAL_MS

        if (!hasInternet(context) || (!unlockPending && !ntpStale && !needVpnAlert && !heartbeatDue)) {
            return
        }

        val pending = goAsync()
        container.appScope.launch {
            try {
                if (unlockPending || ntpStale) {
                    container.ntpTimeProvider.syncFromNetwork()
                }
                if (needVpnAlert) {
                    container.heartbeatClient.sendAlert(
                        "VPN Shield Down",
                        "DNS Shield is NOT running while mode is ${mode.displayName}."
                    )
                } else if (heartbeatDue) {
                    container.heartbeatClient.sendHeartbeatIfDue(
                        vpnRunning = BlockerVpnService.isRunning.value,
                        deviceOwner = container.isDeviceOwnerActive()
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun ensureProtectionRunning(context: Context): Boolean {
        val container = PBlockerApp.instance.container
        if (!container.policyRepository.mode.value.isActive) return false
        return if (VpnService.prepare(context) == null) {
            runCatching { BlockerVpnService.start(context) }.isSuccess
        } else {
            false
        }
    }

    private fun hasInternet(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        private const val INITIAL_BOOT_DELAY_MS = 60_000L
    }
}
