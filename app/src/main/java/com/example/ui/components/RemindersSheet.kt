package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.models.Reminder
import com.example.models.ReminderChannel
import com.example.models.ReminderTimeHelper
import com.example.notifications.NotificationChannels
import com.example.ui.theme.ActionPrint
import com.example.ui.theme.ActionSubmit
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.CategoryStudy
import com.example.ui.theme.DangerRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersSheet(
    reminders: List<Reminder>,
    todayIso: String,
    canScheduleExactAlarms: () -> Boolean,
    onToggleReminder: (Reminder) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onReminderClick: (Reminder) -> Unit,
    onSendTestNotification: () -> Boolean,
    onFeedbackMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasNotifPermission by remember {
        mutableStateOf(NotificationChannels.hasPostNotificationPermission(context))
    }
    var exactAlarmsAllowed by remember { mutableStateOf(canScheduleExactAlarms()) }
    var pendingTestAfterPermission by remember { mutableStateOf(false) }
    var deletingReminder by remember { mutableStateOf<Reminder?>(null) }

    LifecycleResumeEffect(Unit) {
        hasNotifPermission = NotificationChannels.hasPostNotificationPermission(context)
        exactAlarmsAllowed = canScheduleExactAlarms()
        onPauseOrDispose { }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NotificationChannels.hasPostNotificationPermission(context)
        if (granted && pendingTestAfterPermission) {
            pendingTestAfterPermission = false
            val sent = onSendTestNotification()
            onFeedbackMessage(
                if (sent) "Notificación de prueba enviada" else "No se pudo mostrar la notificación"
            )
        } else {
            pendingTestAfterPermission = false
            if (!granted) {
                onFeedbackMessage("Activa las notificaciones en Ajustes del sistema para recibir alertas.")
            }
        }
    }

    fun requestNotificationPermissionIfNeeded(forTest: Boolean = false): Boolean {
        if (NotificationChannels.hasPostNotificationPermission(context)) {
            hasNotifPermission = true
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingTestAfterPermission = forTest
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return false
        }
        return true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Centro de recordatorios",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    val activeCount = reminders.count { it.isEnabled }
                    Text(
                        text = if (activeCount == 1) "1 recordatorio activo" else "$activeCount recordatorios activos",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AppBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .clickable {
                            if (requestNotificationPermissionIfNeeded(forTest = true)) {
                                val sent = onSendTestNotification()
                                onFeedbackMessage(
                                    if (sent) "Notificación de prueba enviada" else "Permiso de notificaciones requerido"
                                )
                            }
                        }
                        .testTag("reminders_test_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = CategoryClass,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Probar",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Android 13+ notification permission banner
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ActionPrint.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ActionPrint.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                tint = ActionPrint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Notificaciones desactivadas",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Concede permiso para recibir alertas locales de kit pre-clase, archivos por imprimir y bloques.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = { requestNotificationPermissionIfNeeded(forTest = false) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ActionPrint,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("reminders_request_permission_button")
                        ) {
                            Text("Permitir notificaciones")
                        }
                    }
                }
            }

            // Android 12+ exact alarm optional banner
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAlarmsAllowed) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ActionSubmit.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, ActionSubmit.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Alarmas exactas restringidas",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Habilítalas para avisos al minuto exacto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ActionSubmit.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ActionSubmit),
                            modifier = Modifier.testTag("reminders_exact_alarm_button")
                        ) {
                            Text("Habilitar")
                        }
                    }
                }
            }

            if (reminders.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AppBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsNone,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Sin recordatorios programados",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Activa recordatorios al crear o editar un bloque de horario o un apunte rápido para recibir alertas locales offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    reminders.forEach { reminder ->
                        ReminderRowCard(
                            reminder = reminder,
                            todayIso = todayIso,
                            onClick = { onReminderClick(reminder) },
                            onToggle = {
                                if (!reminder.isEnabled) {
                                    requestNotificationPermissionIfNeeded(forTest = false)
                                }
                                onToggleReminder(reminder)
                            },
                            onDeleteClick = { deletingReminder = reminder }
                        )
                    }
                }
            }

            // Explicit test button at bottom too for easy discoverability
            OutlinedButton(
                onClick = {
                    if (requestNotificationPermissionIfNeeded(forTest = true)) {
                        val sent = onSendTestNotification()
                        onFeedbackMessage(
                            if (sent) "Notificación de prueba enviada" else "Activa permisos de notificación primero"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reminders_test_notification_now"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = null,
                    tint = CategoryClass,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Probar notificación ahora")
            }
        }
    }

    deletingReminder?.let { target ->
        ConfirmDeleteDialog(
            title = "Eliminar recordatorio",
            message = "¿Seguro que deseas cancelar y eliminar \"${target.title}\"?",
            onDismiss = { deletingReminder = null },
            onConfirm = {
                deletingReminder = null
                onDeleteReminder(target.id)
            }
        )
    }
}

@Composable
private fun ReminderRowCard(
    reminder: Reminder,
    todayIso: String,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = if (reminder.channel == ReminderChannel.URGENT_PREP) {
        CategoryClass
    } else {
        CategoryStudy
    }
    val scheduleText = if (reminder.isRecurringWeekly && reminder.dayOfWeek != null && reminder.minutesOfDay != null) {
        ReminderTimeHelper.formatWeeklyFriendly(reminder.dayOfWeek, reminder.minutesOfDay)
    } else {
        ReminderTimeHelper.formatTriggerFriendly(reminder.triggerAtMillis, todayIso)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppBackground,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_row_${reminder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (reminder.isEnabled) accent else TextMuted)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (reminder.isEnabled) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (reminder.body.isNotBlank()) {
                    Text(
                        text = reminder.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (reminder.isRecurringWeekly) {
                        Icon(
                            imageVector = Icons.Outlined.Repeat,
                            contentDescription = "Semanal",
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = scheduleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reminder.isEnabled) accent else TextMuted
                    )
                }
            }

            Switch(
                checked = reminder.isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TextPrimary,
                    checkedTrackColor = CategoryClass,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = CardSurfaceElevated,
                    uncheckedBorderColor = CardBorder
                ),
                modifier = Modifier.testTag("reminder_switch_${reminder.id}")
            )

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("reminder_delete_${reminder.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Eliminar recordatorio",
                    tint = DangerRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
