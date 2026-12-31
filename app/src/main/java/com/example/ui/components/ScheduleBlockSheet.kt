package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Room
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.models.DateTimeHelper
import com.example.models.Reminder
import com.example.models.ReminderTimeHelper
import com.example.models.ScheduleBlock
import com.example.models.ScheduleCategory
import com.example.models.Subject
import com.example.notifications.NotificationChannels
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class BlockReminderPreset(val label: String) {
    MIN_30("30 min antes"),
    HOUR_1("1 h antes"),
    PREV_NIGHT("Noche anterior 9:00 PM")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScheduleBlockSheet(
    initialBlock: ScheduleBlock?,
    existingReminder: Reminder?,
    defaultDayOfWeek: Int,
    subjects: List<Subject>,
    allBlocks: List<ScheduleBlock> = emptyList(),
    defaultSubjectId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (
        block: ScheduleBlock,
        reminderEnabled: Boolean,
        reminderTriggerAtMillis: Long?,
        reminderDayOfWeek: Int?,
        reminderMinutesOfDay: Int?
    ) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialBlock != null
    val defaultSubject = remember(defaultSubjectId, subjects) {
        defaultSubjectId?.let { id -> subjects.firstOrNull { it.id == id } }
    }

    var title by remember(initialBlock, defaultSubjectId) {
        mutableStateOf(initialBlock?.title ?: defaultSubject?.name.orEmpty())
    }
    var category by remember(initialBlock) {
        mutableStateOf(initialBlock?.category ?: ScheduleCategory.CLASS)
    }
    var selectedSubjectId by remember(initialBlock, defaultSubjectId) {
        mutableStateOf(initialBlock?.subjectId ?: defaultSubjectId)
    }
    var isRecurring by remember(initialBlock) { mutableStateOf(initialBlock?.isRecurring ?: true) }
    var dayOfWeek by remember(initialBlock) {
        mutableIntStateOf(initialBlock?.dayOfWeek ?: defaultDayOfWeek)
    }
    var specificDateIso by remember(initialBlock) {
        mutableStateOf(initialBlock?.specificDateIso ?: DateTimeHelper.todayIso())
    }
    var startMinutes by remember(initialBlock) {
        mutableIntStateOf(initialBlock?.startMinutes ?: (8 * 60))
    }
    var endMinutes by remember(initialBlock) {
        mutableIntStateOf(initialBlock?.endMinutes ?: (9 * 60 + 30))
    }
    var location by remember(initialBlock, defaultSubjectId) {
        mutableStateOf(initialBlock?.location ?: defaultSubject?.room.orEmpty())
    }

    val initialPreset = remember(initialBlock, existingReminder) {
        inferPresetFromExisting(initialBlock, existingReminder)
    }
    var reminderEnabled by remember(initialBlock, existingReminder) {
        mutableStateOf(existingReminder?.isEnabled == true)
    }
    var reminderPreset by remember(initialBlock, existingReminder) {
        mutableStateOf(initialPreset)
    }

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully if denied */ }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationChannels.hasPostNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val linkedSubject = selectedSubjectId?.let { id -> subjects.firstOrNull { it.id == id } }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditing) "Editar bloque" else "Nuevo bloque",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (initialBlock != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_block_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar bloque",
                            tint = DangerRed
                        )
                    }
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Categoría",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScheduleCategory.entries.forEach { cat ->
                        val selected = cat == category
                        val accent = Color(cat.colorHex)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else AppBackground,
                            border = BorderStroke(
                                1.dp,
                                if (selected) accent else CardBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    category = cat
                                    if (cat != ScheduleCategory.CLASS && cat != ScheduleCategory.STUDY) {
                                        selectedSubjectId = null
                                    }
                                    if (title.isBlank() && cat != ScheduleCategory.CLASS) {
                                        title = cat.label
                                    }
                                }
                                .testTag("block_category_${cat.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Optional Subject link for Clase / Estudio
            if (subjects.isNotEmpty() &&
                (category == ScheduleCategory.CLASS || category == ScheduleCategory.STUDY)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Materia vinculada (activa kit en Mochila)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SubjectLinkChip(
                            label = "Ninguna",
                            dotColor = TextMuted,
                            selected = selectedSubjectId == null,
                            onClick = { selectedSubjectId = null }
                        )
                        subjects.forEach { subject ->
                            SubjectLinkChip(
                                label = subject.name,
                                dotColor = Color(subject.colorHex),
                                selected = selectedSubjectId == subject.id,
                                onClick = {
                                    selectedSubjectId = subject.id
                                    if (category == ScheduleCategory.CLASS) {
                                        title = subject.name
                                        if (location.isBlank() && subject.room.isNotBlank()) {
                                            location = subject.room
                                        }
                                    } else if (title.isBlank() || title == "Estudio") {
                                        title = "Estudio: ${subject.name}"
                                    }
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Título del bloque") },
                placeholder = { Text("Ej. Lab. Química, Gym, Almuerzo") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("block_title_input"),
                colors = darkTextFieldColors(),
                shape = RoundedCornerShape(12.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Salón / aula de esta sesión") },
                    placeholder = { Text("Ej. Salón B-204, Lab. Genética 3") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Room,
                            contentDescription = null,
                            tint = if (linkedSubject != null) Color(linkedSubject.colorHex) else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("block_location_input"),
                    colors = darkTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )

                val suggestedRooms = remember(linkedSubject, allBlocks) {
                    if (linkedSubject == null) {
                        emptyList()
                    } else {
                        buildList {
                            if (linkedSubject.room.isNotBlank()) add(linkedSubject.room.trim())
                            allBlocks
                                .asSequence()
                                .filter { it.subjectId == linkedSubject.id }
                                .map { it.location.trim() }
                                .filter { it.isNotBlank() }
                                .forEach { add(it) }
                        }.distinct()
                    }
                }

                if (suggestedRooms.isNotEmpty()) {
                    val subjectAccent = linkedSubject?.let { Color(it.colorHex) } ?: CategoryClass
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedRooms.forEach { roomOption ->
                            val isSelected = location.trim().equals(roomOption, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) subjectAccent.copy(alpha = 0.20f) else AppBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) subjectAccent else CardBorder
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { location = roomOption }
                                    .testTag("block_room_chip_${roomOption.lowercase()}")
                            ) {
                                Text(
                                    text = roomOption,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Recurring vs One-off toggle
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Frecuencia",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppBackground)
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    FrequencyOption(
                        label = "Recurrente",
                        selected = isRecurring,
                        onClick = { isRecurring = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("block_freq_recurring")
                    )
                    FrequencyOption(
                        label = "Puntual (fecha)",
                        selected = !isRecurring,
                        onClick = { isRecurring = false },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("block_freq_oneoff")
                    )
                }

                if (isRecurring) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DateTimeHelper.dayLetters.forEachIndexed { idx, letter ->
                            val dow = idx + 1
                            val selected = dow == dayOfWeek
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { dayOfWeek = dow }
                                    .testTag("block_dow_$dow"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) TextPrimary else AppBackground)
                                        .border(
                                            1.dp,
                                            if (selected) TextPrimary else CardBorder,
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (selected) AppBackground else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AppBackground,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker = true }
                            .testTag("block_date_picker_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = CategoryClass,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = DateTimeHelper.formatIsoDateFriendly(specificDateIso),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "Cambiar",
                                style = MaterialTheme.typography.labelLarge,
                                color = CategoryClass
                            )
                        }
                    }
                }
            }

            // Start & End time cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeSelectionCard(
                    label = "Inicio",
                    minutes = startMinutes,
                    onClick = { showStartTimePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("block_start_time_button")
                )
                TimeSelectionCard(
                    label = "Fin",
                    minutes = endMinutes,
                    onClick = { showEndTimePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("block_end_time_button")
                )
            }

            // Pre-class / block Reminder section
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (reminderEnabled) CategoryClass else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Recordatorio pre-clase / bloque",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                reminderEnabled = enabled
                                validationError = null
                                if (enabled) {
                                    ensureNotificationPermission()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TextPrimary,
                                checkedTrackColor = CategoryClass,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = CardSurfaceElevated,
                                uncheckedBorderColor = CardBorder
                            ),
                            modifier = Modifier.testTag("block_reminder_switch")
                        )
                    }

                    if (reminderEnabled) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BlockReminderPreset.entries.forEach { preset ->
                                val selected = preset == reminderPreset
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) CategoryClass.copy(alpha = 0.20f) else CardSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) CategoryClass else CardBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            reminderPreset = preset
                                            validationError = null
                                        }
                                        .testTag("block_reminder_${preset.name.lowercase()}")
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) TextPrimary else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        val previewSchedule = computeBlockReminderSchedule(
                            isRecurring = isRecurring,
                            dayOfWeek = dayOfWeek,
                            specificDateIso = specificDateIso,
                            startMinutes = startMinutes,
                            preset = reminderPreset
                        )
                        val scheduleLabel = if (isRecurring && previewSchedule.dayOfWeek != null && previewSchedule.minutesOfDay != null) {
                            ReminderTimeHelper.formatWeeklyFriendly(
                                previewSchedule.dayOfWeek,
                                previewSchedule.minutesOfDay
                            )
                        } else {
                            ReminderTimeHelper.formatTriggerFriendly(previewSchedule.triggerAtMillis)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Alarm,
                                    contentDescription = null,
                                    tint = CategoryClass,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = scheduleLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CategoryClass
                                )
                            }
                            if (category == ScheduleCategory.CLASS && linkedSubject != null && linkedSubject.kitItems.isNotEmpty()) {
                                Text(
                                    text = "Incluirá kit: Lleva: ${linkedSubject.kitItems.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Text("Cancelar")
                }

                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        if (trimmedTitle.isEmpty()) {
                            validationError = "Escribe un título para el bloque."
                            return@Button
                        }
                        if (endMinutes <= startMinutes) {
                            validationError = "La hora de fin debe ser posterior a la de inicio."
                            return@Button
                        }

                        val reminderSchedule = if (reminderEnabled) {
                            computeBlockReminderSchedule(
                                isRecurring = isRecurring,
                                dayOfWeek = dayOfWeek,
                                specificDateIso = specificDateIso,
                                startMinutes = startMinutes,
                                preset = reminderPreset
                            )
                        } else {
                            null
                        }

                        if (reminderEnabled && !isRecurring &&
                            (reminderSchedule?.triggerAtMillis ?: 0L) <= System.currentTimeMillis()
                        ) {
                            validationError = "La fecha/hora del recordatorio puntual ya pasó."
                            return@Button
                        }

                        onSave(
                            ScheduleBlock(
                                id = initialBlock?.id ?: 0L,
                                title = trimmedTitle,
                                category = category,
                                subjectId = selectedSubjectId,
                                isRecurring = isRecurring,
                                dayOfWeek = dayOfWeek,
                                specificDateIso = if (isRecurring) null else specificDateIso,
                                startMinutes = startMinutes,
                                endMinutes = endMinutes,
                                location = location.trim()
                            ),
                            reminderEnabled,
                            reminderSchedule?.triggerAtMillis,
                            reminderSchedule?.dayOfWeek,
                            reminderSchedule?.minutesOfDay
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_block_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CategoryClass,
                        contentColor = TextPrimary
                    )
                ) {
                    Text(if (isEditing) "Guardar" else "Crear bloque")
                }
            }
        }
    }

    if (showStartTimePicker) {
        DarkTimePickerDialog(
            title = "Hora de inicio",
            initialMinutes = startMinutes,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { newMinutes ->
                startMinutes = newMinutes
                if (endMinutes <= newMinutes) {
                    endMinutes = (newMinutes + 60).coerceAtMost(23 * 60 + 45)
                }
                validationError = null
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        DarkTimePickerDialog(
            title = "Hora de fin",
            initialMinutes = endMinutes,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { newMinutes ->
                endMinutes = newMinutes
                validationError = null
                showEndTimePicker = false
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeHelper.isoToUtcMillis(specificDateIso)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            specificDateIso = DateTimeHelper.utcMillisToIso(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar", color = CategoryClass)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && initialBlock != null) {
        ConfirmDeleteDialog(
            title = "Eliminar bloque",
            message = "¿Seguro que deseas eliminar \"${initialBlock.title}\" de tu horario?",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDelete(initialBlock.id)
            }
        )
    }
}

private data class ComputedBlockReminder(
    val triggerAtMillis: Long,
    val dayOfWeek: Int?,
    val minutesOfDay: Int?
)

private fun computeBlockReminderSchedule(
    isRecurring: Boolean,
    dayOfWeek: Int,
    specificDateIso: String,
    startMinutes: Int,
    preset: BlockReminderPreset
): ComputedBlockReminder {
    return if (isRecurring) {
        val (remDow, remMins) = when (preset) {
            BlockReminderPreset.MIN_30 -> ReminderTimeHelper.shiftDayAndMinutes(dayOfWeek, startMinutes, -30)
            BlockReminderPreset.HOUR_1 -> ReminderTimeHelper.shiftDayAndMinutes(dayOfWeek, startMinutes, -60)
            BlockReminderPreset.PREV_NIGHT -> ReminderTimeHelper.previousNightDayAndMinutes(dayOfWeek)
        }
        val nextTrigger = ReminderTimeHelper.nextWeeklyOccurrenceMillis(remDow, remMins)
        ComputedBlockReminder(
            triggerAtMillis = nextTrigger,
            dayOfWeek = remDow,
            minutesOfDay = remMins
        )
    } else {
        val blockStartMillis = ReminderTimeHelper.dateAndMinutesToLocalMillis(specificDateIso, startMinutes)
        val triggerMillis = when (preset) {
            BlockReminderPreset.MIN_30 -> blockStartMillis - 30L * 60L * 1000L
            BlockReminderPreset.HOUR_1 -> blockStartMillis - 60L * 60L * 1000L
            BlockReminderPreset.PREV_NIGHT -> {
                val baseMidnight = ReminderTimeHelper.dateAndMinutesToLocalMillis(specificDateIso, 0)
                baseMidnight - 3L * 60L * 60L * 1000L // previous day 21:00
            }
        }
        ComputedBlockReminder(
            triggerAtMillis = triggerMillis,
            dayOfWeek = null,
            minutesOfDay = null
        )
    }
}

private fun inferPresetFromExisting(
    block: ScheduleBlock?,
    reminder: Reminder?
): BlockReminderPreset {
    if (block == null || reminder == null) return BlockReminderPreset.MIN_30
    if (reminder.isRecurringWeekly && reminder.dayOfWeek != null && reminder.minutesOfDay != null) {
        val prevNight = ReminderTimeHelper.previousNightDayAndMinutes(block.dayOfWeek)
        if (reminder.dayOfWeek == prevNight.first && reminder.minutesOfDay == prevNight.second) {
            return BlockReminderPreset.PREV_NIGHT
        }
        val oneHour = ReminderTimeHelper.shiftDayAndMinutes(block.dayOfWeek, block.startMinutes, -60)
        if (reminder.dayOfWeek == oneHour.first && reminder.minutesOfDay == oneHour.second) {
            return BlockReminderPreset.HOUR_1
        }
        return BlockReminderPreset.MIN_30
    } else if (!block.isRecurring && !block.specificDateIso.isNullOrBlank()) {
        val blockStartMillis = ReminderTimeHelper.dateAndMinutesToLocalMillis(
            block.specificDateIso,
            block.startMinutes
        )
        val prevNightMillis = ReminderTimeHelper.dateAndMinutesToLocalMillis(
            block.specificDateIso,
            0
        ) - 3L * 60L * 60L * 1000L
        val toleranceMs = 90_000L
        if (kotlin.math.abs(reminder.triggerAtMillis - prevNightMillis) <= toleranceMs) {
            return BlockReminderPreset.PREV_NIGHT
        }
        if (kotlin.math.abs(reminder.triggerAtMillis - (blockStartMillis - 60L * 60L * 1000L)) <= toleranceMs) {
            return BlockReminderPreset.HOUR_1
        }
        if (kotlin.math.abs(reminder.triggerAtMillis - (blockStartMillis - 30L * 60L * 1000L)) <= toleranceMs) {
            return BlockReminderPreset.MIN_30
        }
    }
    return BlockReminderPreset.MIN_30
}

@Composable
private fun SubjectLinkChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CardSurfaceElevated else AppBackground,
        border = BorderStroke(1.dp, if (selected) dotColor else CardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}

@Composable
private fun FrequencyOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) CardSurfaceElevated else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun TimeSelectionCard(
    label: String,
    minutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AppBackground,
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = DateTimeHelper.formatMinutes(minutes),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DarkTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text("Aceptar", color = CategoryClass)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
fun darkTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = AppBackground,
    unfocusedContainerColor = AppBackground,
    focusedBorderColor = CategoryClass,
    unfocusedBorderColor = CardBorder,
    focusedLabelColor = CategoryClass,
    unfocusedLabelColor = TextSecondary,
    cursorColor = CategoryClass,
    focusedPlaceholderColor = TextMuted,
    unfocusedPlaceholderColor = TextMuted
)
