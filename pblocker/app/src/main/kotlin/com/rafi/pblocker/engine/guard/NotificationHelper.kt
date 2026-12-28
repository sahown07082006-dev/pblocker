package com.rafi.pblocker.engine.guard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.rafi.pblocker.MainActivity
import com.rafi.pblocker.core.config.BlockerConstants
import com.rafi.pblocker.domain.model.BlockMode

object NotificationHelper {

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val vpnChannel = NotificationChannel(
            BlockerConstants.CHANNEL_VPN_ID,
            "PBlocker Active Shield",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent status notification while DNS protection is active."
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }

        val alertChannel = NotificationChannel(
            BlockerConstants.CHANNEL_ALERT_ID,
            "PBlocker Security Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when tampering, bypass attempts, or VPN revocations happen."
            enableVibration(true)
        }

        manager.createNotificationChannel(vpnChannel)
        manager.createNotificationChannel(alertChannel)
    }

    fun buildVpnNotification(
        context: Context,
        mode: BlockMode,
        blockedCount: Long
    ): Notification {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, BlockerConstants.CHANNEL_VPN_ID)
            .setSmallIcon(com.rafi.pblocker.R.drawable.ic_notification_shield)
            .setContentTitle("PBlocker Shield: ${mode.displayName}")
            .setContentText("DNS filtering active • $blockedCount blocked")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun updateVpnNotification(context: Context, mode: BlockMode, blockedCount: Long) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(BlockerConstants.NOTIF_ID_VPN, buildVpnNotification(context, mode, blockedCount))
    }

    fun showSecurityAlert(context: Context, title: String, message: String) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val openIntent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, BlockerConstants.CHANNEL_ALERT_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(BlockerConstants.NOTIF_ID_ALERT, notification)
    }
}
