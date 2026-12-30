package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.models.Reminder

class AndroidLocalReminderScheduler(
    private val context: Context
) : LocalReminderScheduler {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    override fun canScheduleExactAlarms(): Boolean {
        val manager = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun schedule(reminder: Reminder) {
        if (!reminder.isEnabled) {
            cancel(reminder.nativeNotificationId)
            return
        }
        val manager = alarmManager ?: return
        val triggerAt = reminder.triggerAtMillis
        if (triggerAt <= System.currentTimeMillis()) return

        val pendingIntent = buildAlarmPendingIntent(reminder)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (manager.canScheduleExactAlarms()) {
                    manager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                } else {
                    manager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }
            } else {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }.onFailure {
            runCatching {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
    }

    override fun cancel(nativeNotificationId: Int) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            nativeNotificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    override fun showTestNotification(): Boolean {
        return NotificationChannels.showNotification(
            context = context,
            notificationId = TEST_NOTIFICATION_ID,
            title = "Campus • Prueba de recordatorio",
            body = "Las notificaciones locales offline están funcionando correctamente.",
            channelId = NotificationChannels.CHANNEL_URGENT_ID
        )
    }

    private fun buildAlarmPendingIntent(reminder: Reminder): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(NotificationChannels.EXTRA_REMINDER_ID, reminder.id)
            putExtra(NotificationChannels.EXTRA_NOTIFICATION_ID, reminder.nativeNotificationId)
            putExtra(NotificationChannels.EXTRA_TITLE, reminder.title)
            putExtra(NotificationChannels.EXTRA_BODY, reminder.body)
            putExtra(NotificationChannels.EXTRA_CHANNEL_ID, reminder.channel.channelId)
            reminder.linkedQuickItemId?.let {
                putExtra(NotificationChannels.EXTRA_QUICK_ITEM_ID, it)
            }
            reminder.linkedBlockId?.let {
                putExtra(NotificationChannels.EXTRA_BLOCK_ID, it)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.nativeNotificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TEST_NOTIFICATION_ID = 900_001
    }
}
