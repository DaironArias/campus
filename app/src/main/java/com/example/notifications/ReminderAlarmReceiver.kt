package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.UniDatabase
import com.example.data.toModel
import com.example.models.ReminderTimeHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        val reminderId = intent.getLongExtra(NotificationChannels.EXTRA_REMINDER_ID, -1L)
        val fallbackNotificationId = intent.getIntExtra(
            NotificationChannels.EXTRA_NOTIFICATION_ID,
            ReminderTimeHelper.generateNotificationId()
        )
        val fallbackTitle = intent.getStringExtra(NotificationChannels.EXTRA_TITLE) ?: "Recordatorio Campus"
        val fallbackBody = intent.getStringExtra(NotificationChannels.EXTRA_BODY).orEmpty()
        val fallbackChannel = intent.getStringExtra(NotificationChannels.EXTRA_CHANNEL_ID)
            ?: NotificationChannels.CHANNEL_URGENT_ID
        val fallbackQuickId = intent.getLongExtra(NotificationChannels.EXTRA_QUICK_ITEM_ID, -1L)
            .takeIf { it > 0L }
        val fallbackBlockId = intent.getLongExtra(NotificationChannels.EXTRA_BLOCK_ID, -1L)
            .takeIf { it > 0L }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = UniDatabase.getInstance(appContext)
                val dao = db.reminderDao()
                val entity = if (reminderId > 0L) dao.getById(reminderId) else null

                if (entity != null) {
                    if (!entity.isEnabled) {
                        return@launch
                    }
                    val model = entity.toModel()
                    NotificationChannels.showNotification(
                        context = appContext,
                        notificationId = model.nativeNotificationId,
                        title = model.title,
                        body = model.body,
                        channelId = model.channel.channelId,
                        linkedQuickItemId = model.linkedQuickItemId,
                        linkedBlockId = model.linkedBlockId
                    )

                    if (model.isRecurringWeekly && model.dayOfWeek != null && model.minutesOfDay != null) {
                        val nextTrigger = ReminderTimeHelper.nextWeeklyOccurrenceMillis(
                            isoDayOfWeek = model.dayOfWeek,
                            minutesOfDay = model.minutesOfDay,
                            afterMillis = System.currentTimeMillis() + 60_000L
                        )
                        dao.updateTriggerAt(model.id, nextTrigger)
                        AndroidLocalReminderScheduler(appContext).schedule(
                            model.copy(triggerAtMillis = nextTrigger)
                        )
                    } else {
                        dao.setEnabled(model.id, false)
                    }
                } else if (reminderId <= 0L) {
                    NotificationChannels.showNotification(
                        context = appContext,
                        notificationId = fallbackNotificationId,
                        title = fallbackTitle,
                        body = fallbackBody,
                        channelId = fallbackChannel,
                        linkedQuickItemId = fallbackQuickId,
                        linkedBlockId = fallbackBlockId
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
