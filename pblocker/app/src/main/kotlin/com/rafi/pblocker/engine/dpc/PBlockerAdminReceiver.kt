package com.rafi.pblocker.engine.dpc

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.rafi.pblocker.PBlockerApp
import com.rafi.pblocker.engine.guard.NotificationHelper
import kotlinx.coroutines.launch

class PBlockerAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val container = PBlockerApp.instance.container
        container.logger.info("Admin", "Device Admin shield enabled")
        container.devicePolicyController.applySafePoliciesIfOwner()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val container = PBlockerApp.instance.container
        val mode = container.policyRepository.mode.value
        if (mode.isStrictOrHigher) {
            container.policyRepository.recordTamperEvent("User requested Device Admin removal during ${mode.displayName}")
            NotificationHelper.showSecurityAlert(
                context,
                "Device Admin Removal Attempt",
                "Removing Device Admin weakens uninstall protection. Wait for Time-Delay unlock if intentional."
            )
            container.appScope.launch {
                container.heartbeatClient.sendAlert(
                    "Device Admin Removal Attempt",
                    "Someone tried to disable Device Admin while in ${mode.displayName} mode."
                )
            }
            return "PBlocker is in ${mode.displayName} mode. Disabling Device Admin will trigger an accountability alert."
        }
        return "Disabling Device Admin allows easy uninstallation of PBlocker."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        val container = PBlockerApp.instance.container
        container.policyRepository.recordTamperEvent("Device Admin was disabled")
    }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context.applicationContext, PBlockerAdminReceiver::class.java)
        }
    }
}
