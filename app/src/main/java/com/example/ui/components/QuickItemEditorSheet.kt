package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.LocalFileStorage
import com.example.models.ActionTag
import com.example.models.DateTimeHelper
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.Reminder
import com.example.models.ReminderTimeHelper
import com.example.models.Subject
import com.example.notifications.NotificationChannels
import com.example.ui.theme.ActionBring
import com.example.ui.theme.ActionPrint
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File

private enum class QuickReminderPreset {
    TODAY_18,
    TODAY_20,
    TOMORROW_07,
    CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickItemEditorSheet(
    initialType: QuickItemType,
    editingItem: QuickItem?,
    existingReminder: Reminder?,
    subjects: List<Subject>,
    noteGroups: List<NoteGroup> = emptyList(),
    fileStorage: LocalFileStorage,
    defaultSubjectId: Long? = null,
    defaultGroupId: Long? = null,
    onQuickCreateGroup: ((NoteGroup, (Long) -> Unit) -> Unit)? = null,
    onDeleteTempFiles: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onSave: (item: QuickItem, reminderEnabled: Boolean, reminderTriggerAtMillis: Long?) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingItem != null
    val itemType = editingItem?.type ?: initialType

    val defaultActionTag = remember(itemType, editingItem) {
        editingItem?.actionTag ?: when (itemType) {
            QuickItemType.PHOTO -> ActionTag.REVIEW
            QuickItemType.FILE -> ActionTag.PRINT
            QuickItemType.TASK -> ActionTag.SUBMIT
            QuickItemType.NOTE -> ActionTag.REVIEW
        }
    }

    val todayIso = remember { DateTimeHelper.todayIso() }
    val tomorrowIso = remember { DateTimeHelper.dateIsoOffset(1) }

    var title by rememberSaveable(editingItem?.id, itemType) {
        mutableStateOf(editingItem?.title.orEmpty())
    }
    var selectedSubjectId by rememberSaveable(editingItem?.id, defaultSubjectId) {
        mutableStateOf(editingItem?.subjectId ?: defaultSubjectId)
    }
    var selectedGroupId by rememberSaveable(editingItem?.id, defaultGroupId) {
        mutableStateOf(editingItem?.groupId ?: defaultGroupId)
    }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var actionTagName by rememberSaveable(editingItem?.id, itemType) {
        mutableStateOf(defaultActionTag.name)
    }
    val actionTag = ActionTag.entries.firstOrNull { it.name == actionTagName } ?: defaultActionTag

    var dueDateIso by rememberSaveable(editingItem?.id) {
        mutableStateOf(editingItem?.dueDateIso)
    }
    var notes by rememberSaveable(editingItem?.id) {
        mutableStateOf(editingItem?.notes.orEmpty())
    }

    var localFilePath by rememberSaveable(editingItem?.id) {
        mutableStateOf(editingItem?.localFilePath)
    }
    var fileName by rememberSaveable(editingItem?.id) {
        mutableStateOf(editingItem?.fileName)
    }
    var mimeType by rememberSaveable(editingItem?.id) {
        mutableStateOf(editingItem?.mimeType)
    }

    // Reminder state
    var reminderEnabled by rememberSaveable(editingItem?.id, existingReminder?.id) {
        mutableStateOf(existingReminder?.isEnabled == true)
    }
    val defaultReminderMillis = remember(todayIso, tomorrowIso, existingReminder) {
        existingReminder?.triggerAtMillis ?: run {
            val todaySixPm = ReminderTimeHelper.dateAndMinutesToLocalMillis(todayIso, 18 * 60)
            if (todaySixPm > System.currentTimeMillis() + 60_000L) {
                todaySixPm
            } else {
                ReminderTimeHelper.dateAndMinutesToLocalMillis(tomorrowIso, 7 * 60)
            }
        }
    }
    var reminderTriggerMillis by rememberSaveable(editingItem?.id, existingReminder?.id) {
        mutableLongStateOf(defaultReminderMillis)
    }
    var selectedReminderPresetName by rememberSaveable(editingItem?.id, existingReminder?.id) {
        mutableStateOf(
            if (existingReminder != null) {
                QuickReminderPreset.CUSTOM.name
            } else {
                val todaySixPm = ReminderTimeHelper.dateAndMinutesToLocalMillis(todayIso, 18 * 60)
                if (todaySixPm > System.currentTimeMillis() + 60_000L) {
                    QuickReminderPreset.TODAY_18.name
                } else {
                    QuickReminderPreset.TOMORROW_07.name
                }
            }
        )
    }
    val selectedReminderPreset = QuickReminderPreset.entries
        .firstOrNull { it.name == selectedReminderPresetName } ?: QuickReminderPreset.CUSTOM

    var isProcessingFile by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showReminderDatePicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var pendingReminderDateIso by remember { mutableStateOf(todayIso) }
    var pendingReminderMinutes by remember { mutableIntStateOf(18 * 60) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Persisted across Activity recreation / rotation while external camera app runs
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    val sessionCreatedPaths = remember { mutableStateListOf<String>() }

    fun cleanupUncommittedFiles(keepPath: String? = null) {
        val toDelete = sessionCreatedPaths.filter { it != keepPath }
        if (toDelete.isNotEmpty()) {
            onDeleteTempFiles(toDelete)
        }
    }

    fun handleDismiss() {
        cleanupUncommittedFiles(keepPath = null)
        onDismiss()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            statusMessage = "Permiso de notificaciones denegado. Podrás activarlo luego en la campana."
        }
    }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationChannels.hasPostNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        pendingCameraPath = null
        val tempFile = path?.let { File(it) }
        val capturedUri = path?.let { fileStorage.getContentUriForFile(it) }

        if (success && capturedUri != null) {
            isProcessingFile = true
            statusMessage = null
            coroutineScope.launch {
                val stored = fileStorage.saveCompressedImageFromUri(
                    sourceUri = capturedUri,
                    preferredName = "Foto_${DateTimeHelper.todayIso()}.jpg"
                )
                tempFile?.delete()
                isProcessingFile = false
                if (stored != null) {
                    sessionCreatedPaths.add(stored.localFilePath)
                    localFilePath = stored.localFilePath
                    fileName = stored.fileName
                    mimeType = stored.mimeType
                    if (title.isBlank()) {
                        title = "Foto de clase"
                    }
                    validationError = null
                } else {
                    statusMessage = "No se pudo procesar la foto capturada."
                }
            }
        } else {
            tempFile?.delete()
        }
    }

    fun launchCameraNow() {
        runCatching {
            val (file, uri) = fileStorage.createTempCameraCapture()
            pendingCameraPath = file.absolutePath
            takePictureLauncher.launch(uri)
        }.onFailure {
            pendingCameraPath = null
            statusMessage = "No se pudo abrir la cámara en este dispositivo."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        } else {
            statusMessage = "Permiso de cámara denegado. Puedes elegir una foto de la galería."
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingFile = true
            statusMessage = null
            coroutineScope.launch {
                val stored = fileStorage.saveCompressedImageFromUri(uri)
                isProcessingFile = false
                if (stored != null) {
                    sessionCreatedPaths.add(stored.localFilePath)
                    localFilePath = stored.localFilePath
                    fileName = stored.fileName
                    mimeType = stored.mimeType
                    if (title.isBlank()) {
                        title = stored.fileName.substringBeforeLast('.').ifBlank { "Foto de clase" }
                    }
                    validationError = null
                } else {
                    statusMessage = "No se pudo guardar la imagen seleccionada."
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isProcessingFile = true
            statusMessage = null
            coroutineScope.launch {
                val stored = fileStorage.copyDocumentFromUri(uri)
                isProcessingFile = false
                if (stored != null) {
                    val previousFileName = fileName
                    sessionCreatedPaths.add(stored.localFilePath)
                    localFilePath = stored.localFilePath
                    fileName = stored.fileName
                    mimeType = stored.mimeType
                    if (title.isBlank() || title == previousFileName) {
                        title = stored.fileName
                    }
                    validationError = null
                } else {
                    statusMessage = "No se pudo copiar el archivo seleccionado."
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = ::handleDismiss,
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val sheetTitle = if (isEditing) {
                    "Editar ${itemType.label.lowercase()}"
                } else {
                    when (itemType) {
                        QuickItemType.PHOTO -> "Nueva foto"
                        QuickItemType.FILE -> "Nuevo archivo"
                        QuickItemType.TASK -> "Nueva tarea"
                        QuickItemType.NOTE -> "Nueva nota"
                    }
                }
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (isEditing && editingItem != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_quick_item_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar apunte",
                            tint = DangerRed
                        )
                    }
                }
            }

            // Photo or File Attachment Section
            if (itemType == QuickItemType.PHOTO) {
                PhotoAttachmentSection(
                    localFilePath = localFilePath,
                    isProcessing = isProcessingFile,
                    onTakePhoto = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            launchCameraNow()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickGallery = {
                        pickPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemovePhoto = {
                        localFilePath = null
                        fileName = null
                        mimeType = null
                    }
                )
            } else if (itemType == QuickItemType.FILE) {
                FileAttachmentSection(
                    localFilePath = localFilePath,
                    fileName = fileName,
                    mimeType = mimeType,
                    isProcessing = isProcessingFile,
                    onPickFile = {
                        openDocumentLauncher.launch(arrayOf("*/*"))
                    },
                    onRemoveFile = {
                        localFilePath = null
                        fileName = null
                        mimeType = null
                    }
                )
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = ActionPrint
                )
            }

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Título") },
                placeholder = {
                    Text(
                        when (itemType) {
                            QuickItemType.PHOTO -> "Ej. Fórmulas Termodinámica"
                            QuickItemType.FILE -> "Ej. Guia_Lab_3.pdf"
                            QuickItemType.TASK -> "Ej. Taller ejercicios cap. 4"
                            QuickItemType.NOTE -> "Ej. Traer bata para práctica 3"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_item_title_input"),
                colors = darkTextFieldColors(),
                shape = RoundedCornerShape(12.dp)
            )

            // Action tag selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Etiqueta de acción",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionTag.entries.forEach { tag ->
                        val selected = tag == actionTag
                        val accent = Color(tag.colorHex)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else AppBackground,
                            border = BorderStroke(
                                1.dp,
                                if (selected) accent else CardBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { actionTagName = tag.name }
                                .testTag("quick_item_tag_${tag.name.lowercase()}")
                        ) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) accent else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Optional Subject selector
            if (subjects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Materia (opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickSubjectChip(
                            label = "General",
                            dotColor = TextMuted,
                            selected = selectedSubjectId == null,
                            onClick = { selectedSubjectId = null }
                        )
                        subjects.forEach { subject ->
                            QuickSubjectChip(
                                label = subject.name,
                                dotColor = Color(subject.colorHex),
                                selected = selectedSubjectId == subject.id,
                                onClick = { selectedSubjectId = subject.id }
                            )
                        }
                    }
                }
            }

            // Optional NoteGroup / Class session selector
            if (noteGroups.isNotEmpty() || onQuickCreateGroup != null) {
                val relevantGroups = remember(noteGroups, selectedSubjectId, selectedGroupId) {
                    val base = if (selectedSubjectId != null) {
                        noteGroups.filter { it.subjectId == selectedSubjectId || it.subjectId == null }
                    } else {
                        noteGroups
                    }
                    val top = base.take(6)
                    val currentlySelected = selectedGroupId?.let { id -> noteGroups.firstOrNull { it.id == id } }
                    if (currentlySelected != null && top.none { it.id == currentlySelected.id }) {
                        listOf(currentlySelected) + top.take(5)
                    } else {
                        top
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Grupo / clase (opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickDateChip(
                            label = "Sin grupo",
                            selected = selectedGroupId == null,
                            onClick = { selectedGroupId = null },
                            testTag = "quick_group_none"
                        )
                        relevantGroups.forEach { grp ->
                            val isSelected = selectedGroupId == grp.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) CategoryClass.copy(alpha = 0.22f) else AppBackground,
                                border = BorderStroke(1.dp, if (isSelected) CategoryClass else CardBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        selectedGroupId = grp.id
                                        if (selectedSubjectId == null && grp.subjectId != null) {
                                            selectedSubjectId = grp.subjectId
                                        }
                                    }
                                    .testTag("quick_group_${grp.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FolderOpen,
                                        contentDescription = null,
                                        tint = if (isSelected) CategoryClass else TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = grp.title,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (onQuickCreateGroup != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CategoryClass.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CategoryClass.copy(alpha = 0.42f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showCreateGroupDialog = true }
                                    .testTag("quick_group_create_new")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = CategoryClass,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Nuevo grupo",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = CategoryClass
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional target date quick chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Fecha objetivo (opcional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                val isCustomDate = dueDateIso != null &&
                    dueDateIso != todayIso &&
                    dueDateIso != tomorrowIso

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickDateChip(
                        label = "Sin fecha",
                        selected = dueDateIso == null,
                        onClick = { dueDateIso = null },
                        testTag = "quick_date_none"
                    )
                    QuickDateChip(
                        label = "Hoy",
                        selected = dueDateIso == todayIso,
                        onClick = { dueDateIso = todayIso },
                        testTag = "quick_date_today"
                    )
                    QuickDateChip(
                        label = "Mañana",
                        selected = dueDateIso == tomorrowIso,
                        onClick = { dueDateIso = tomorrowIso },
                        testTag = "quick_date_tomorrow"
                    )
                    QuickDateChip(
                        label = if (isCustomDate) {
                            DateTimeHelper.formatIsoDateFriendly(dueDateIso)
                        } else {
                            "Elegir fecha"
                        },
                        selected = isCustomDate,
                        leadingCalendar = true,
                        onClick = { showDueDatePicker = true },
                        testTag = "quick_date_pick"
                    )
                }
            }

            // Optional Local Reminder section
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
                                text = "Recordatorio",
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
                            modifier = Modifier.testTag("quick_reminder_switch")
                        )
                    }

                    if (reminderEnabled) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickDateChip(
                                label = "Hoy 6:00 PM",
                                selected = selectedReminderPreset == QuickReminderPreset.TODAY_18,
                                onClick = {
                                    selectedReminderPresetName = QuickReminderPreset.TODAY_18.name
                                    reminderTriggerMillis = ReminderTimeHelper.dateAndMinutesToLocalMillis(
                                        todayIso,
                                        18 * 60
                                    )
                                    validationError = null
                                },
                                testTag = "quick_reminder_today_18"
                            )
                            QuickDateChip(
                                label = "Hoy 8:00 PM",
                                selected = selectedReminderPreset == QuickReminderPreset.TODAY_20,
                                onClick = {
                                    selectedReminderPresetName = QuickReminderPreset.TODAY_20.name
                                    reminderTriggerMillis = ReminderTimeHelper.dateAndMinutesToLocalMillis(
                                        todayIso,
                                        20 * 60
                                    )
                                    validationError = null
                                },
                                testTag = "quick_reminder_today_20"
                            )
                            QuickDateChip(
                                label = "Mañana 7:00 AM",
                                selected = selectedReminderPreset == QuickReminderPreset.TOMORROW_07,
                                onClick = {
                                    selectedReminderPresetName = QuickReminderPreset.TOMORROW_07.name
                                    reminderTriggerMillis = ReminderTimeHelper.dateAndMinutesToLocalMillis(
                                        tomorrowIso,
                                        7 * 60
                                    )
                                    validationError = null
                                },
                                testTag = "quick_reminder_tomorrow_07"
                            )
                            QuickDateChip(
                                label = "Elegir día y hora",
                                selected = selectedReminderPreset == QuickReminderPreset.CUSTOM,
                                leadingCalendar = true,
                                onClick = {
                                    val (iso, mins) = ReminderTimeHelper.localMillisToIsoAndMinutes(
                                        reminderTriggerMillis
                                    )
                                    pendingReminderDateIso = iso
                                    pendingReminderMinutes = mins
                                    showReminderDatePicker = true
                                },
                                testTag = "quick_reminder_custom"
                            )
                        }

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
                                text = "Aviso: ${
                                    ReminderTimeHelper.formatTriggerFriendly(reminderTriggerMillis, todayIso)
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = CategoryClass
                            )
                        }
                    }
                }
            }

            // Short note input
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Nota corta (opcional)") },
                placeholder = { Text("Ej. Imprimir a doble cara o revisar ejercicio 5") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_item_notes_input"),
                colors = darkTextFieldColors(),
                shape = RoundedCornerShape(12.dp)
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed
                )
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = ::handleDismiss,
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
                    enabled = !isProcessingFile,
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isEmpty()) {
                            validationError = "Escribe un título breve para guardarlo."
                            return@Button
                        }
                        if (itemType == QuickItemType.PHOTO && localFilePath.isNullOrBlank()) {
                            validationError = "Toma una foto o elige una de la galería."
                            return@Button
                        }
                        if (itemType == QuickItemType.FILE && localFilePath.isNullOrBlank()) {
                            validationError = "Selecciona un archivo local."
                            return@Button
                        }
                        if (reminderEnabled && reminderTriggerMillis <= System.currentTimeMillis()) {
                            validationError = "Elige una fecha y hora futura para el recordatorio."
                            return@Button
                        }
                        cleanupUncommittedFiles(keepPath = localFilePath)
                        onSave(
                            QuickItem(
                                id = editingItem?.id ?: 0L,
                                subjectId = selectedSubjectId,
                                groupId = selectedGroupId,
                                type = itemType,
                                title = cleanTitle,
                                actionTag = actionTag,
                                localFilePath = localFilePath,
                                fileName = fileName,
                                mimeType = mimeType,
                                notes = notes.trim(),
                                isCompleted = editingItem?.isCompleted ?: false,
                                dueDateIso = dueDateIso,
                                createdAtMillis = editingItem?.createdAtMillis
                                    ?: System.currentTimeMillis()
                            ),
                            reminderEnabled,
                            if (reminderEnabled) reminderTriggerMillis else null
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_quick_item_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CategoryClass,
                        contentColor = TextPrimary
                    )
                ) {
                    Text("Guardar")
                }
            }
        }
    }

    if (showDueDatePicker) {
        val initialMillis = DateTimeHelper.isoToUtcMillis(dueDateIso ?: todayIso)
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dueDateIso = DateTimeHelper.utcMillisToIso(millis)
                        }
                        showDueDatePicker = false
                    }
                ) {
                    Text("Aceptar", color = CategoryClass)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showReminderDatePicker) {
        val initialMillis = DateTimeHelper.isoToUtcMillis(pendingReminderDateIso)
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showReminderDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            pendingReminderDateIso = DateTimeHelper.utcMillisToIso(millis)
                        }
                        showReminderDatePicker = false
                        showReminderTimePicker = true
                    }
                ) {
                    Text("Siguiente", color = CategoryClass)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDatePicker = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showReminderTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = (pendingReminderMinutes / 60).coerceIn(0, 23),
            initialMinute = (pendingReminderMinutes % 60).coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showReminderTimePicker = false },
            containerColor = CardSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextPrimary,
            title = { Text("Hora del recordatorio", style = MaterialTheme.typography.titleMedium) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosenMins = timeState.hour * 60 + timeState.minute
                        pendingReminderMinutes = chosenMins
                        reminderTriggerMillis = ReminderTimeHelper.dateAndMinutesToLocalMillis(
                            pendingReminderDateIso,
                            chosenMins
                        )
                        selectedReminderPresetName = QuickReminderPreset.CUSTOM.name
                        validationError = null
                        showReminderTimePicker = false
                    }
                ) {
                    Text("Aceptar", color = CategoryClass)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimePicker = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showDeleteConfirm && editingItem != null) {
        ConfirmDeleteDialog(
            title = "Eliminar apunte",
            message = "¿Seguro que deseas eliminar \"${editingItem.title}\"? Si tiene un archivo o foto local, también se borrará del almacenamiento.",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                cleanupUncommittedFiles(keepPath = null)
                onDelete(editingItem.id)
            }
        )
    }

    if (showCreateGroupDialog && onQuickCreateGroup != null) {
        NoteGroupEditorDialog(
            initialGroup = null,
            defaultSubjectId = selectedSubjectId,
            todayIso = todayIso,
            subjects = subjects,
            onDismiss = { showCreateGroupDialog = false },
            onSave = { newGroup ->
                showCreateGroupDialog = false
                onQuickCreateGroup(newGroup) { createdId ->
                    selectedGroupId = createdId
                    if (newGroup.subjectId != null) {
                        selectedSubjectId = newGroup.subjectId
                    }
                }
            }
        )
    }
}

@Composable
private fun PhotoAttachmentSection(
    localFilePath: String?,
    isProcessing: Boolean,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isProcessing) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = ActionBring
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Optimizando imagen...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else if (!localFilePath.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppBackground)
                    .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = File(localFilePath),
                    contentDescription = "Miniatura de foto adjunta",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                IconButton(
                    onClick = onRemovePhoto,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(AppBackground.copy(alpha = 0.78f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Quitar foto",
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !isProcessing, onClick = onTakePhoto)
                    .testTag("photo_take_camera_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = ActionBring,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tomar foto",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppBackground,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !isProcessing, onClick = onPickGallery)
                    .testTag("photo_pick_gallery_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = CategoryClass,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Galería",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun FileAttachmentSection(
    localFilePath: String?,
    fileName: String?,
    mimeType: String?,
    isProcessing: Boolean,
    onPickFile: () -> Unit,
    onRemoveFile: () -> Unit
) {
    if (isProcessing) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AppBackground,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = ActionPrint
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Copiando archivo localmente...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    } else if (!localFilePath.isNullOrBlank()) {
        val isPdf = mimeType?.contains("pdf", ignoreCase = true) == true ||
            fileName?.endsWith(".pdf", ignoreCase = true) == true
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AppBackground,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ActionPrint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                        contentDescription = null,
                        tint = ActionPrint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileName ?: "Archivo local",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Guardado offline en la app",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                TextButton(onClick = onPickFile) {
                    Text("Cambiar", color = CategoryClass)
                }
                IconButton(onClick = onRemoveFile) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Quitar archivo",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AppBackground,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPickFile)
                .testTag("file_pick_document_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.UploadFile,
                    contentDescription = null,
                    tint = ActionPrint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Seleccionar PDF, PPTX, DOCX o imagen",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun QuickSubjectChip(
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
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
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
private fun QuickDateChip(
    label: String,
    selected: Boolean,
    leadingCalendar: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CategoryClass.copy(alpha = 0.20f) else AppBackground,
        border = BorderStroke(1.dp, if (selected) CategoryClass else CardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingCalendar) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = if (selected) CategoryClass else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}
