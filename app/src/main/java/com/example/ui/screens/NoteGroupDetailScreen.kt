package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.LocalFileStorage
import com.example.data.StoredFileResult
import com.example.models.ActionTag
import com.example.models.DateTimeHelper
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.Reminder
import com.example.models.Subject
import com.example.ui.components.NoteMosaicItemCard
import com.example.ui.components.formatGroupItemsSummary
import com.example.ui.theme.ActionBring
import com.example.ui.theme.ActionPrint
import com.example.ui.theme.ActionReview
import com.example.ui.theme.ActionSubmit
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.glassBorderStroke
import kotlinx.coroutines.launch
import java.io.File

private enum class GroupSubFilter(val label: String) {
    ALL("Todo"),
    PHOTOS("Fotos"),
    FILES("Archivos"),
    TASKS_NOTES("Tareas/Notas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteGroupDetailScreen(
    group: NoteGroup?,
    subject: Subject?,
    items: List<QuickItem>,
    subjectsById: Map<Long, Subject>,
    remindersByQuickItemId: Map<Long, Reminder>,
    todayIso: String,
    fileStorage: LocalFileStorage,
    onBack: () -> Unit,
    onEditGroup: (NoteGroup) -> Unit,
    onDeleteGroup: (groupId: Long, deleteItems: Boolean) -> Unit,
    onItemClick: (QuickItem) -> Unit,
    onToggleItemCompleted: (QuickItem) -> Unit,
    onSaveBatchPhotos: (
        groupId: Long?,
        subjectId: Long?,
        actionTag: ActionTag,
        storedFiles: List<StoredFileResult>,
        onComplete: (Int) -> Unit
    ) -> Unit,
    onQuickAddTypedItem: (type: QuickItemType, groupId: Long?, subjectId: Long?) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedSubFilter by rememberSaveable(group?.id) { mutableStateOf(GroupSubFilter.ALL) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddHereSheet by remember { mutableStateOf(false) }

    // Batch import progress state
    var isImportingBatch by remember { mutableStateOf(false) }
    var batchImportedCount by remember { mutableIntStateOf(0) }
    var batchTotalCount by remember { mutableIntStateOf(0) }

    // Camera capture temp path persisted across Activity recreation
    var pendingCameraPath by rememberSaveable(group?.id) { mutableStateOf<String?>(null) }

    val accent = subject?.let { Color(it.colorHex) } ?: if (group == null) TextMuted else CategoryClass

    val photosCount = remember(items) { items.count { it.type == QuickItemType.PHOTO } }
    val filesCount = remember(items) { items.count { it.type == QuickItemType.FILE } }
    val tasksNotesCount = remember(items) {
        items.count { it.type == QuickItemType.TASK || it.type == QuickItemType.NOTE }
    }

    val filteredItems = remember(items, selectedSubFilter) {
        val sorted = items.sortedWith(
            compareBy<QuickItem> { it.isCompleted }
                .thenByDescending { it.createdAtMillis }
        )
        when (selectedSubFilter) {
            GroupSubFilter.ALL -> sorted
            GroupSubFilter.PHOTOS -> sorted.filter { it.type == QuickItemType.PHOTO }
            GroupSubFilter.FILES -> sorted.filter { it.type == QuickItemType.FILE }
            GroupSubFilter.TASKS_NOTES -> sorted.filter {
                it.type == QuickItemType.TASK || it.type == QuickItemType.NOTE
            }
        }
    }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isImportingBatch = true
            batchImportedCount = 0
            batchTotalCount = uris.size
            coroutineScope.launch {
                val storedList = mutableListOf<StoredFileResult>()
                uris.forEachIndexed { idx, uri ->
                    val stored = fileStorage.saveCompressedImageFromUri(uri)
                    if (stored != null) {
                        storedList.add(stored)
                    }
                    batchImportedCount = idx + 1
                }
                isImportingBatch = false
                if (storedList.isNotEmpty()) {
                    onSaveBatchPhotos(
                        group?.id,
                        group?.subjectId,
                        ActionTag.REVIEW,
                        storedList
                    ) { savedCount ->
                        val msg = if (savedCount == 1) {
                            "1 foto guardada en el grupo"
                        } else {
                            "$savedCount fotos guardadas en el grupo"
                        }
                        onFeedbackMessage(msg)
                    }
                } else {
                    onFeedbackMessage("No se pudieron importar las fotos seleccionadas.")
                }
            }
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
            isImportingBatch = true
            batchImportedCount = 0
            batchTotalCount = 1
            coroutineScope.launch {
                val stored = fileStorage.saveCompressedImageFromUri(
                    sourceUri = capturedUri,
                    preferredName = "Foto_${DateTimeHelper.todayIso()}.jpg"
                )
                tempFile?.delete()
                batchImportedCount = 1
                isImportingBatch = false
                if (stored != null) {
                    onSaveBatchPhotos(
                        group?.id,
                        group?.subjectId,
                        ActionTag.REVIEW,
                        listOf(stored)
                    ) {
                        onFeedbackMessage("Foto guardada en el grupo")
                    }
                } else {
                    onFeedbackMessage("No se pudo procesar la foto capturada.")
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
            onFeedbackMessage("No se pudo abrir la cámara en este dispositivo.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        } else {
            onFeedbackMessage("Permiso de cámara denegado. Puedes importar varias fotos de la galería.")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle ambient top glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.20f),
                            accent.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("group_detail_back")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardSurface.copy(alpha = 0.85f))
                            .border(1.dp, CardBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver a Apuntes",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        val heading = when {
                            group == null -> "Sin grupo"
                            subject != null -> "${subject.name} · ${group.title}"
                            else -> group.title
                        }
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val subtitle = buildString {
                        append(formatGroupItemsSummary(items))
                        if (group != null) {
                            append(" · ")
                            append(DateTimeHelper.formatIsoDateFriendly(group.sessionDateIso))
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (group != null) {
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("group_detail_menu")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CardSurface.copy(alpha = 0.85f))
                                    .border(1.dp, CardBorder, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Opciones del grupo",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = CardSurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Editar / renombrar grupo", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onEditGroup(group)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Eliminar grupo", color = DangerRed) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showDeleteDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // Sub-filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
            ) {
                items(GroupSubFilter.entries) { filter ->
                    val count = when (filter) {
                        GroupSubFilter.ALL -> items.size
                        GroupSubFilter.PHOTOS -> photosCount
                        GroupSubFilter.FILES -> filesCount
                        GroupSubFilter.TASKS_NOTES -> tasksNotesCount
                    }
                    val selected = filter == selectedSubFilter
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.22f) else CardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) accent.copy(alpha = 0.65f) else CardBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { selectedSubFilter = filter }
                            .testTag("group_subfilter_${filter.name.lowercase()}")
                    ) {
                        Text(
                            text = "${filter.label} ($count)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) TextPrimary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // 2-column Mosaic grid of items inside this group
            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = if (items.isEmpty()) {
                                    "Este grupo aún está vacío"
                                } else {
                                    "Sin elementos en ${selectedSubFilter.label.lowercase()}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Pulsa \"+ Añadir aquí\" para importar varias fotos de galería en lote, tomar una foto o adjuntar un PDF.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = 152.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredItems,
                        key = { "group_item_${it.id}" }
                    ) { item ->
                        NoteMosaicItemCard(
                            item = item,
                            subject = item.subjectId?.let { subjectsById[it] },
                            activeReminder = remindersByQuickItemId[item.id]?.takeIf { it.isEnabled },
                            todayIso = todayIso,
                            onClick = { onItemClick(item) },
                            onToggleCompleted = { onToggleItemCompleted(item) },
                            showSubject = group?.subjectId == null
                        )
                    }
                }
            }
        }

        // Floating pill button "+ Añadir aquí" cleanly above the glass bottom capsule
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CategoryClass,
            border = glassBorderStroke(width = 1.dp, topAlpha = 0.28f, bottomAlpha = 0.08f),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 88.dp)
                .clickable { showAddHereSheet = true }
                .testTag("group_detail_add_here")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "Añadir aquí",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }
        }
    }

    // Contextual "+ Añadir aquí" Bottom Sheet
    if (showAddHereSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddHereSheet = false },
            sheetState = sheetState,
            containerColor = CardSurface,
            contentColor = TextPrimary,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Añadir a ${group?.title ?: "Sin grupo"}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Importa varias fotos del tablero en un paso o adjunta archivos y tareas a esta sesión.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Primary highlight: Batch photo import from gallery
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CategoryClass.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CategoryClass.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAddHereSheet = false
                            multiPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("group_add_batch_photos")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(CategoryClass.copy(alpha = 0.22f))
                                .border(1.dp, CategoryClass.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = CategoryClass,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Varias fotos (Galería en lote)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Selecciona hasta 20 fotos y guárdalas comprimidas al instante",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // 2x2 Grid for Camera, File, Task, Note
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GroupAddOptionTile(
                        icon = Icons.Outlined.PhotoCamera,
                        title = "Tomar foto",
                        subtitle = "Cámara directa",
                        accent = ActionBring,
                        onClick = {
                            showAddHereSheet = false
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("group_add_camera_photo")
                    )
                    GroupAddOptionTile(
                        icon = Icons.Outlined.Description,
                        title = "Archivo / PDF",
                        subtitle = "Guía o taller",
                        accent = ActionPrint,
                        onClick = {
                            showAddHereSheet = false
                            onQuickAddTypedItem(QuickItemType.FILE, group?.id, group?.subjectId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("group_add_file")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GroupAddOptionTile(
                        icon = Icons.Outlined.CheckBox,
                        title = "Tarea",
                        subtitle = "Entrega o ejercicio",
                        accent = ActionSubmit,
                        onClick = {
                            showAddHereSheet = false
                            onQuickAddTypedItem(QuickItemType.TASK, group?.id, group?.subjectId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("group_add_task")
                    )
                    GroupAddOptionTile(
                        icon = Icons.Outlined.StickyNote2,
                        title = "Nota",
                        subtitle = "Dato clave corto",
                        accent = ActionReview,
                        onClick = {
                            showAddHereSheet = false
                            onQuickAddTypedItem(QuickItemType.NOTE, group?.id, group?.subjectId)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("group_add_note")
                    )
                }
            }
        }
    }

    // Batch photo compression progress dialog
    if (isImportingBatch) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = CardSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Optimizando fotos offline",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (batchTotalCount <= 1) {
                            "Comprimiendo y guardando foto..."
                        } else {
                            "Importando $batchImportedCount / $batchTotalCount fotos..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    LinearProgressIndicator(
                        progress = {
                            if (batchTotalCount > 0) {
                                (batchImportedCount.toFloat() / batchTotalCount.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = CategoryClass,
                        trackColor = CardBorder
                    )
                }
            },
            confirmButton = {}
        )
    }

    // Delete Group 3-option dialog
    if (showDeleteDialog && group != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = CardSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "Eliminar \"${group.title}\"",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (items.isEmpty()) {
                            "¿Seguro que deseas eliminar este grupo vacío?"
                        } else {
                            "Este grupo contiene ${items.size} apuntes. ¿Qué deseas hacer con ellos?"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    if (items.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                showDeleteDialog = false
                                onDeleteGroup(group.id, false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("delete_group_keep_items"),
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                        ) {
                            Text("Conservar apuntes sueltos")
                        }
                    }

                    Button(
                        onClick = {
                            showDeleteDialog = false
                            onDeleteGroup(group.id, true)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("delete_group_and_items"),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRed,
                            contentColor = TextPrimary
                        )
                    ) {
                        Text(
                            if (items.isEmpty()) "Eliminar grupo" else "Eliminar todo (${items.size})"
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun GroupAddOptionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppBackground,
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
