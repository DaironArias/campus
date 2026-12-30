package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.models.ReminderChannel

object NotificationChannels {
    const val CHANNEL_URGENT_ID = "campus_urgent"
    const val CHANNEL_SCHEDULE_ID = "campus_schedule"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_QUICK_ITEM_ID = "extra_quick_item_id"
    const val EXTRA_BLOCK_ID = "extra_block_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val urgentChannel = NotificationChannel(
            CHANNEL_URGENT_ID,
            ReminderChannel.URGENT_PREP.label,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas importantes de kit pre-clase, imprimir y llevar archivos."
            enableVibration(true)
        }

        val scheduleChannel = NotificationChannel(
            CHANNEL_SCHEDULE_ID,
            ReminderChannel.SCHEDULE_BLOCK.label,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Recordatorios discretos para bloques de estudio, gym, juego y rutina."
            enableVibration(false)
        }

        manager.createNotificationChannel(urgentChannel)
        manager.createNotificationChannel(scheduleChannel)
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        channelId: String,
        linkedQuickItemId: Long? = null,
        linkedBlockId: Long? = null
    ): Boolean {
        if (!hasPostNotificationPermission(context)) return false
        createChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (linkedQuickItemId != null) {
                putExtra(EXTRA_QUICK_ITEM_ID, linkedQuickItemId)
            }
            if (linkedBlockId != null) {
                putExtra(EXTRA_BLOCK_ID, linkedBlockId)
            }
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = if (channelId == CHANNEL_URGENT_ID) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_campus)
            .setContentTitle(title)
            .setContentText(body.ifBlank { "Toca para abrir en Campus" })
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (body.length > 42) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        }.getOrDefault(false)
    }
}
