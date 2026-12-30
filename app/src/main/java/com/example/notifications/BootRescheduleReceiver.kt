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

class BootRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.createChannels(appContext)
                val db = UniDatabase.getInstance(appContext)
                val dao = db.reminderDao()
                val scheduler = AndroidLocalReminderScheduler(appContext)
                val now = System.currentTimeMillis()

                val forceRecalcWeekly = action == Intent.ACTION_TIME_CHANGED ||
                    action == Intent.ACTION_TIMEZONE_CHANGED

                dao.getEnabledOnce().forEach { entity ->
                    val model = entity.toModel()
                    if (model.isRecurringWeekly && model.dayOfWeek != null && model.minutesOfDay != null) {
                        val nextTrigger = if (!forceRecalcWeekly && model.triggerAtMillis > now) {
                            model.triggerAtMillis
                        } else {
                            ReminderTimeHelper.nextWeeklyOccurrenceMillis(
                                isoDayOfWeek = model.dayOfWeek,
                                minutesOfDay = model.minutesOfDay,
                                afterMillis = now
                            ).also { dao.updateTriggerAt(model.id, it) }
                        }
                        scheduler.schedule(model.copy(triggerAtMillis = nextTrigger))
                    } else if (model.triggerAtMillis > now) {
                        scheduler.schedule(model)
                    } else {
                        dao.setEnabled(model.id, false)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
