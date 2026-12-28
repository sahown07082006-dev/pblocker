package com.rafi.pblocker.engine.guard

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.rafi.pblocker.core.config.BlockerConstants

object WatchdogScheduler {

    private const val REQUEST_CODE = 4401
    private const val BATTERY_FRIENDLY_INTERVAL_MS = 20 * 60 * 1000L // 20 min non-wakeup

    fun scheduleNext(
        context: Context,
        delayMs: Long = BATTERY_FRIENDLY_INTERVAL_MS,
        wakeDevice: Boolean = false
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context)
        val triggerAt = SystemClock.elapsedRealtime() + delayMs

        alarmManager.cancel(pendingIntent)
        val type = if (wakeDevice) {
            AlarmManager.ELAPSED_REALTIME_WAKEUP
        } else {
            // Non-wakeup saves battery: never wakes sleeping phone unnecessarily at night
            AlarmManager.ELAPSED_REALTIME
        }
        alarmManager.setAndAllowWhileIdle(type, triggerAt, pendingIntent)
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, BootAndPackageReceiver::class.java).apply {
            action = BlockerConstants.ACTION_WATCHDOG_CHECK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
