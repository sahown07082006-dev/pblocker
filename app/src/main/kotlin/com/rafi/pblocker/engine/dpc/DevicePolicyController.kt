package com.rafi.pblocker.engine.dpc

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager
import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.core.util.RingLogger
import com.rafi.pblocker.domain.repository.PolicyRepository

/**
 * Safely manages standard Device Admin (no PC needed, zero brick risk)
 * and OPTIONAL Device Owner protections (never locks factory reset or ADB by default).
 */
class DevicePolicyController(
    private val context: Context,
    private val policyRepository: PolicyRepository,
    private val logger: RingLogger
) {
    private val appContext = context.applicationContext
    private val dpm: DevicePolicyManager? = appContext.getSystemService(DevicePolicyManager::class.java)
    private val adminComponent = PBlockerAdminReceiver.getComponentName(appContext)

    fun isDeviceAdminActive(): Boolean {
        return dpm?.isAdminActive(adminComponent) == true
    }

    /**
     * Immediately locks the device screen using standard <force-lock /> Device Admin policy.
     * Breaks rapid thumb-hold / Recents tamper loops without risking a brick.
     */
    fun lockScreenIfAdminActive(): Boolean {
        val manager = dpm ?: return false
        if (!isDeviceAdminActive()) return false
        return runCatching {
            manager.lockNow()
            logger.warn("Admin", "Screen locked due to critical tamper attempt")
            true
        }.getOrDefault(false)
    }

    fun isDeviceOwnerActive(): Boolean {
        return dpm?.isDeviceOwnerApp(appContext.packageName) == true
    }

    /**
     * Standard safe intent — opens system Device Admin activation dialog (no PC required).
     */
    fun createEnableAdminIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Prevents accidental or impulsive uninstallation. Completely safe and reversible."
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Applies ONLY safe non-bricking restrictions if the user ever opted into Device Owner mode.
     * Intentionally NEVER sets DISALLOW_FACTORY_RESET or DISALLOW_DEBUGGING_FEATURES.
     */
    fun applySafePoliciesIfOwner() {
        val manager = dpm ?: return
        if (!isDeviceOwnerActive()) return
        val strict = policyRepository.mode.value.isStrictOrHigher

        runCatching {
            manager.setUninstallBlocked(adminComponent, appContext.packageName, strict)
            if (strict) {
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_PRIVATE_DNS)
                manager.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_VPN)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    manager.setAlwaysOnVpnPackage(adminComponent, appContext.packageName, true)
                }
            } else {
                manager.clearUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_PRIVATE_DNS)
                manager.clearUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_VPN)
            }
            logger.info("DPC", "Optional Device Owner safe policies applied (strict=$strict)")
        }.onFailure { err ->
            logger.error("DPC", "Failed applying optional MDM policy", err)
        }
    }

    /**
     * Suspends a high-risk bypass app ONLY when Device Owner is active and strict mode is on.
     */
    fun suspendHighRiskPackageIfOwner(packageName: String) {
        val manager = dpm ?: return
        if (!isDeviceOwnerActive() || !policyRepository.mode.value.isStrictOrHigher) return
        if (packageName == appContext.packageName) return
        runCatching {
            manager.setPackagesSuspended(adminComponent, arrayOf(packageName), true)
            logger.block("DPC", "Suspended bypass app: $packageName")
        }
    }

    fun syncAllHighRiskPackagesIfOwner() {
        val manager = dpm ?: return
        if (!isDeviceOwnerActive()) return
        val allRisk = (BlockerConstants.HIGH_RISK_PACKAGES + policyRepository.extraBlockedPackages.value)
            .filter { it != appContext.packageName }
            .toTypedArray()
        if (allRisk.isEmpty()) return
        val suspend = policyRepository.mode.value.isStrictOrHigher
        runCatching {
            manager.setPackagesSuspended(adminComponent, allRisk, suspend)
            logger.info("DPC", "Synced ${allRisk.size} high-risk packages (suspended=$suspend)")
        }
    }
}
