package com.example.notifications

import com.example.models.Reminder

/**
 * Contract for native local Android notifications (AlarmManager / NotificationManager).
 */
interface LocalReminderScheduler {
    fun schedule(reminder: Reminder)
    fun cancel(nativeNotificationId: Int)
    fun canScheduleExactAlarms(): Boolean
    fun showTestNotification(): Boolean
}
