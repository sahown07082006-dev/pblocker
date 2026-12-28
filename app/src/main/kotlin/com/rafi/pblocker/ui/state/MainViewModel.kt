package com.rafi.pblocker.ui.state

import android.content.Context
import android.net.VpnService
import android.os.PowerManager
import com.rafi.pblocker.core.di.AppContainer
import com.rafi.pblocker.domain.model.BlockMode
import com.rafi.pblocker.domain.model.BlockerStatus
import com.rafi.pblocker.domain.usecase.RequestUnlockUseCase
import com.rafi.pblocker.engine.guard.BlockerAccessibilityService
import com.rafi.pblocker.engine.guard.WatchdogScheduler
import com.rafi.pblocker.engine.vpn.BlockerVpnService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(
    private val container: AppContainer
) {
    private val _uiState = MutableStateFlow(
        DashboardUiState(
            darkTheme = container.prefs.darkTheme,
            onboardingCompleted = container.prefs.onboardingCompleted,
            telegramBotToken = container.prefs.telegramBotToken,
            telegramChatId = container.prefs.telegramChatId
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private val policyRepo = container.policyRepository
    private val blocklistRepo = container.blocklistRepository

    init {
        refreshSystemState()
    }

    fun setForegroundActive(active: Boolean) {
        if (!active) {
            tickerJob?.cancel()
            tickerJob = null
            return
        }
        refreshSystemState()
        startTicker()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = container.appScope.launch {
            while (isActive) {
                refreshSystemState()
                val delayMs = if (policyRepo.lockPolicy.value.isUnlockPending) 1000L else 5000L
                delay(delayMs)
            }
        }
    }

    fun refreshSystemState() {
        val ctx = container.appContext
        val trusted = container.ntpTimeProvider.nowTrusted()
        val lockPolicy = policyRepo.lockPolicy.value
        val vpnPermGranted = VpnService.prepare(ctx) == null
        val batteryFree = isIgnoringBatteryOptimizations(ctx)

        val status = BlockerStatus(
            mode = policyRepo.mode.value,
            vpnRunning = BlockerVpnService.isRunning.value,
            deviceOwnerActive = container.devicePolicyController.isDeviceOwnerActive(),
            deviceAdminActive = container.devicePolicyController.isDeviceAdminActive(),
            accessibilityActive = BlockerAccessibilityService.isConnected.value,
            safeSearchEnabled = policyRepo.safeSearchEnabled.value,
            blockDohDot = policyRepo.blockDohDot.value,
            blockSocialNsfwStrict = policyRepo.blockSocialNsfwStrict.value,
            blockShortsReels = policyRepo.blockShortsReels.value,
            blockedCount = policyRepo.blockedCount.value,
            tamperCount = policyRepo.tamperCount.value,
            blocklistDomainCount = blocklistRepo.loadedDomainCount.value,
            lastBlocklistUpdateUtcMs = blocklistRepo.lastUpdateUtcMs.value,
            lockPolicy = lockPolicy,
            clockSpoofDetected = trusted.clockSpoofDetected,
            networkTimeVerified = trusted.isNetworkVerified
        )

        _uiState.update { current ->
            current.copy(
                status = status,
                darkTheme = container.prefs.darkTheme,
                onboardingCompleted = container.prefs.onboardingCompleted,
                vpnPermissionGranted = vpnPermGranted,
                batteryUnrestricted = batteryFree,
                customBlockedDomains = policyRepo.customBlockedDomains.value,
                customAllowedDomains = policyRepo.customAllowedDomains.value,
                extraBlockedPackages = policyRepo.extraBlockedPackages.value,
                isUpdatingBlocklist = blocklistRepo.isUpdating.value,
                remainingUnlockMs = lockPolicy.remainingMs(trusted.epochMs),
                isUnlockReady = lockPolicy.isUnlockReady(trusted.epochMs),
                logs = container.logger.entries.value
            )
        }
    }

    fun completeOnboarding() {
        container.prefs.onboardingCompleted = true
        _uiState.update { it.copy(onboardingCompleted = true) }
    }

    fun reopenOnboarding() {
        container.prefs.onboardingCompleted = false
        _uiState.update { it.copy(onboardingCompleted = false) }
    }

    fun toggleTheme() {
        val next = !container.prefs.darkTheme
        container.prefs.darkTheme = next
        _uiState.update { it.copy(darkTheme = next) }
    }

    fun onVpnPermissionResult(granted: Boolean) {
        if (granted) {
            BlockerVpnService.start(container.appContext)
            WatchdogScheduler.scheduleNext(container.appContext)
            showMessage("DNS Shield started.")
        } else {
            showMessage("VPN permission is required for DNS blocking.")
        }
        refreshSystemState()
    }

    fun stopVpnIfAllowed() {
        if (policyRepo.mode.value.isStrictOrHigher) {
            policyRepo.recordTamperEvent("Rejected stop button while in ${policyRepo.mode.value.displayName}")
            showMessage("Cannot stop VPN in Strict/Lockdown mode. Request Time-Delay unlock first.")
            return
        }
        BlockerVpnService.stop(container.appContext, force = true)
        WatchdogScheduler.cancel(container.appContext)
        showMessage("DNS Shield paused.")
        refreshSystemState()
    }

    fun setMode(target: BlockMode) {
        val current = policyRepo.mode.value
        val result = if (target.rank > current.rank) {
            container.requestUnlockUseCase.escalateMode(target)
        } else {
            container.requestUnlockUseCase.requestLowerMode(target)
        }
        handleActionResult(result)
        container.dnsCache.clear()
        container.devicePolicyController.applySafePoliciesIfOwner()
        if (policyRepo.mode.value.isActive) {
            WatchdogScheduler.scheduleNext(container.appContext)
            if (VpnService.prepare(container.appContext) == null && !BlockerVpnService.isRunning.value) {
                BlockerVpnService.start(container.appContext)
            }
        }
        refreshSystemState()
    }

    fun cancelPendingUnlock() {
        handleActionResult(container.requestUnlockUseCase.cancelPendingUnlock())
        refreshSystemState()
    }

    fun completeUnlockIfReady(target: BlockMode = BlockMode.STANDARD) {
        handleActionResult(container.requestUnlockUseCase.applyUnlockIfReady(target))
        container.dnsCache.clear()
        container.devicePolicyController.applySafePoliciesIfOwner()
        refreshSystemState()
    }

    fun setSafeSearchEnabled(enabled: Boolean) {
        if (!enabled && policyRepo.mode.value.isStrictOrHigher) {
            showMessage("SafeSearch is locked while in Strict/Lockdown mode.")
            return
        }
        policyRepo.setSafeSearchEnabled(enabled)
        container.dnsCache.clear()
        refreshSystemState()
    }

    fun setBlockDohDot(enabled: Boolean) {
        if (!enabled && policyRepo.mode.value.isStrictOrHigher) {
            showMessage("DoH/DoT blocking is locked while in Strict/Lockdown mode.")
            return
        }
        policyRepo.setBlockDohDot(enabled)
        container.dnsCache.clear()
        refreshSystemState()
    }

    fun setBlockShortsReels(enabled: Boolean) {
        if (!enabled && policyRepo.mode.value.isStrictOrHigher) {
            showMessage("Shorts & Reels block is locked in Strict/Lockdown mode.")
            return
        }
        policyRepo.setBlockShortsReels(enabled)
        refreshSystemState()
    }

    fun setBlockSocialNsfwStrict(enabled: Boolean) {
        if (!enabled && policyRepo.mode.value == BlockMode.LOCKDOWN) {
            showMessage("Social NSFW lock cannot be lowered in Lockdown mode.")
            return
        }
        policyRepo.setBlockSocialNsfwStrict(enabled)
        container.dnsCache.clear()
        refreshSystemState()
    }

    fun setUnlockDelayHours(hours: Long) {
        val current = policyRepo.lockPolicy.value
        if (current.isUnlockPending && hours < current.delayHours) {
            showMessage("Cannot shorten delay while an unlock countdown is active.")
            return
        }
        if (policyRepo.mode.value == BlockMode.LOCKDOWN && hours < current.delayHours) {
            showMessage("Cannot shorten delay while in Lockdown mode.")
            return
        }
        policyRepo.setUnlockDelayHours(hours)
        showMessage("Time-delay updated to ${policyRepo.lockPolicy.value.delayHours}h.")
        refreshSystemState()
    }

    fun addBlockedDomain(raw: String) {
        if (policyRepo.addCustomBlockedDomain(raw)) {
            container.dnsCache.clear()
            showMessage("Domain added to blocklist.")
        } else {
            showMessage("Enter a valid domain (e.g. example.com).")
        }
        refreshSystemState()
    }

    fun removeBlockedDomain(domain: String) {
        if (policyRepo.mode.value.isStrictOrHigher) {
            showMessage("Cannot remove blocked domains during Strict/Lockdown.")
            return
        }
        policyRepo.removeCustomBlockedDomain(domain)
        container.dnsCache.clear()
        refreshSystemState()
    }

    fun addAllowedDomain(raw: String) {
        if (policyRepo.mode.value == BlockMode.LOCKDOWN) {
            showMessage("Allowlist additions are disabled in Lockdown mode.")
            return
        }
        if (policyRepo.addCustomAllowedDomain(raw)) {
            container.dnsCache.clear()
            showMessage("Domain added to allowlist.")
        } else {
            showMessage("Enter a valid domain (e.g. docs.example.com).")
        }
        refreshSystemState()
    }

    fun removeAllowedDomain(domain: String) {
        policyRepo.removeCustomAllowedDomain(domain)
        container.dnsCache.clear()
        refreshSystemState()
    }

    fun addExtraBlockedPackage(rawPkg: String) {
        val pkg = rawPkg.trim()
        if (!pkg.contains('.')) {
            showMessage("Enter a valid package name (e.g. org.telegram.messenger).")
            return
        }
        policyRepo.addExtraBlockedPackage(pkg)
        container.devicePolicyController.suspendHighRiskPackageIfOwner(pkg)
        showMessage("Added $pkg to blocked apps.")
        refreshSystemState()
    }

    fun removeExtraBlockedPackage(pkg: String) {
        if (policyRepo.mode.value.isStrictOrHigher) {
            showMessage("Cannot unblock apps during Strict/Lockdown.")
            return
        }
        policyRepo.removeExtraBlockedPackage(pkg)
        refreshSystemState()
    }

    fun updateBlocklist() {
        container.appScope.launch {
            _uiState.update { it.copy(isUpdatingBlocklist = true) }
            val result = blocklistRepo.updateFromRemote()
            result.onSuccess { count ->
                container.dnsCache.clear()
                showMessage("Blocklist updated: $count domains active.")
            }.onFailure { err ->
                showMessage("Update failed: ${err.message ?: "Check internet"}")
            }
            refreshSystemState()
        }
    }

    fun syncNtpTime() {
        container.appScope.launch {
            val ok = container.ntpTimeProvider.syncFromNetwork()
            showMessage(if (ok) "Trusted NTP time verified." else "Could not reach NTP server.")
            refreshSystemState()
        }
    }

    fun saveTelegramConfig(token: String, chatId: String) {
        container.prefs.telegramBotToken = token
        container.prefs.telegramChatId = chatId
        _uiState.update {
            it.copy(
                telegramBotToken = container.prefs.telegramBotToken,
                telegramChatId = container.prefs.telegramChatId
            )
        }
        showMessage("Telegram settings saved.")
    }

    fun sendTestTelegramAlert() {
        container.appScope.launch {
            val result = container.heartbeatClient.sendTestMessage()
            result.onSuccess {
                showMessage("Test alert sent to Telegram!")
            }.onFailure { err ->
                showMessage("Telegram failed: ${err.message ?: "Check token/chat ID"}")
            }
            refreshSystemState()
        }
    }

    fun clearLogs() {
        container.logger.clear()
        refreshSystemState()
    }

    fun consumeMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun dispose() {
        tickerJob?.cancel()
    }

    private fun handleActionResult(result: RequestUnlockUseCase.ActionResult) {
        when (result) {
            is RequestUnlockUseCase.ActionResult.Success -> showMessage(result.message)
            is RequestUnlockUseCase.ActionResult.Rejected -> showMessage(result.reason)
        }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(userMessage = msg) }
    }

    private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
}
