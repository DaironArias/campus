package com.example.ui.components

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.models.ActionTag
import com.example.models.DateTimeHelper
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.Reminder
import com.example.models.ReminderTimeHelper
import com.example.models.Subject
import com.example.ui.theme.ActionBring
import com.example.ui.theme.ActionPrint
import com.example.ui.theme.ActionSubmit
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.CategoryGym
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

fun formatGroupItemsSummary(items: List<QuickItem>): String {
    if (items.isEmpty()) return "Sin apuntes aún"
    val photos = items.count { it.type == QuickItemType.PHOTO }
    val pdfs = items.count {
        it.type == QuickItemType.FILE && (
            it.mimeType?.contains("pdf", ignoreCase = true) == true ||
                it.fileName?.endsWith(".pdf", ignoreCase = true) == true
            )
    }
    val otherFiles = items.count { it.type == QuickItemType.FILE } - pdfs
    val tasks = items.count { it.type == QuickItemType.TASK }
    val notes = items.count { it.type == QuickItemType.NOTE }

    return buildList {
        if (photos > 0) add(if (photos == 1) "1 foto" else "$photos fotos")
        if (pdfs > 0) add(if (pdfs == 1) "1 PDF" else "$pdfs PDFs")
        if (otherFiles > 0) add(if (otherFiles == 1) "1 archivo" else "$otherFiles archivos")
        if (tasks > 0) add(if (tasks == 1) "1 tarea" else "$tasks tareas")
        if (notes > 0) add(if (notes == 1) "1 nota" else "$notes notas")
    }.joinToString(" · ")
}

fun defaultClassGroupTitle(todayIso: String): String {
    val friendly = DateTimeHelper.formatIsoDateFriendly(todayIso)
    val shortDate = friendly.substringAfter(", ").ifBlank { friendly }
    return "Clase $shortDate"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteGroupCollageCard(
    title: String,
    subject: Subject?,
    items: List<QuickItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isUngroupedFallback: Boolean = false
) {
    val accent = subject?.let { Color(it.colorHex) } ?: if (isUngroupedFallback) TextMuted else CategoryClass
    val previewItems = remember(items) {
        val photos = items.filter {
            it.type == QuickItemType.PHOTO &&
                !it.localFilePath.isNullOrBlank() &&
                File(it.localFilePath).exists()
        }
        val others = items.filter { it !in photos }
        (photos + others).take(4)
    }
    val summary = remember(items) { formatGroupItemsSummary(items) }
    val pendingActionTags = remember(items) {
        items
            .asSequence()
            .filter { !it.isCompleted && it.actionTag != ActionTag.REVIEW }
            .map { it.actionTag }
            .distinct()
            .take(3)
            .toList()
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            // 2x2 Automatic Collage Cover
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
                    .background(AppBackground.copy(alpha = 0.72f))
            ) {
                when (previewItems.size) {
                    0 -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = accent.copy(alpha = 0.55f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    1 -> {
                        CollageTile(
                            item = previewItems[0],
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    2 -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            CollageTile(
                                item = previewItems[0],
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            CollageTile(
                                item = previewItems[1],
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    else -> {
                        val extraCount = (items.size - 4).coerceAtLeast(0)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CollageTile(
                                    item = previewItems[0],
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                CollageTile(
                                    item = previewItems[1],
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CollageTile(
                                    item = previewItems[2],
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                if (previewItems.size >= 4) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        CollageTile(
                                            item = previewItems[3],
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (extraCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.56f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+$extraCount",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = TextPrimary
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(CardSurface.copy(alpha = 0.55f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Metadata footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = subject?.name ?: if (isUngroupedFallback) "Sueltos" else "General",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (pendingActionTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        pendingActionTags.forEach { tag ->
                            CompactActionPill(tag = tag)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollageTile(
    item: QuickItem,
    modifier: Modifier = Modifier
) {
    val fileExists = remember(item.localFilePath) {
        !item.localFilePath.isNullOrBlank() && File(item.localFilePath).exists()
    }
    val hasValidPhoto = item.type == QuickItemType.PHOTO && fileExists
    val isPdf = item.mimeType?.contains("pdf", ignoreCase = true) == true ||
        item.fileName?.endsWith(".pdf", ignoreCase = true) == true

    Box(
        modifier = modifier.background(CardSurface),
        contentAlignment = Alignment.Center
    ) {
        if (hasValidPhoto) {
            AsyncImage(
                model = File(item.localFilePath.orEmpty()),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val icon = when (item.type) {
                QuickItemType.PHOTO -> Icons.Outlined.Photo
                QuickItemType.FILE -> if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description
                QuickItemType.TASK -> Icons.Outlined.CheckBoxOutlineBlank
                QuickItemType.NOTE -> Icons.Outlined.StickyNote2
            }
            val iconTint = when {
                item.type == QuickItemType.FILE && isPdf -> ActionPrint
                item.type == QuickItemType.TASK -> ActionSubmit
                item.type == QuickItemType.PHOTO -> ActionBring
                else -> TextSecondary
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun NoteMosaicItemCard(
    item: QuickItem,
    subject: Subject?,
    activeReminder: Reminder?,
    todayIso: String,
    onClick: () -> Unit,
    onToggleCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    showSubject: Boolean = true
) {
    val fileExists = remember(item.localFilePath) {
        !item.localFilePath.isNullOrBlank() && File(item.localFilePath).exists()
    }
    val hasValidPhoto = item.type == QuickItemType.PHOTO && fileExists
    val isPdf = item.mimeType?.contains("pdf", ignoreCase = true) == true ||
        item.fileName?.endsWith(".pdf", ignoreCase = true) == true

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("mosaic_item_${item.id}"),
        cornerRadius = 15.dp
    ) {
        if (hasValidPhoto) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onClick)
            ) {
                AsyncImage(
                    model = File(item.localFilePath.orEmpty()),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle bottom scrim for crisp legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                // Top-right 48dp touch-target check circle
                MosaicCheckOverlay(
                    isChecked = item.isCompleted,
                    onClick = onToggleCompleted,
                    itemId = item.id,
                    onPhotoSurface = true,
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                // Bottom-left pill + title
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CompactActionPill(tag = item.actionTag, darkBacking = true)
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (item.isCompleted) TextSecondary else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            // Balanced dark square card for PDF/File, Task, Note
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onClick)
            ) {
                MosaicCheckOverlay(
                    isChecked = item.isCompleted,
                    onClick = onToggleCompleted,
                    itemId = item.id,
                    onPhotoSurface = false,
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top icon badge
                    val icon = when (item.type) {
                        QuickItemType.PHOTO -> Icons.Outlined.Photo
                        QuickItemType.FILE -> if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description
                        QuickItemType.TASK -> Icons.Outlined.CheckBoxOutlineBlank
                        QuickItemType.NOTE -> Icons.Outlined.StickyNote2
                    }
                    val iconTint = when {
                        item.type == QuickItemType.FILE && isPdf -> ActionPrint
                        item.type == QuickItemType.TASK -> ActionSubmit
                        item.type == QuickItemType.PHOTO -> ActionBring
                        else -> TextSecondary
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(iconTint.copy(alpha = 0.14f))
                            .border(1.dp, iconTint.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Middle title & optional subject
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.isCompleted) TextMuted else TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showSubject && subject != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(subject.colorHex))
                                )
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Bottom action tag + reminder/date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactActionPill(tag = item.actionTag)
                        if (activeReminder != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = null,
                                    tint = CategoryClass,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = ReminderTimeHelper.formatTriggerFriendly(
                                        activeReminder.triggerAtMillis,
                                        todayIso
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (!item.dueDateIso.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = DateTimeHelper.formatRelativeDueDate(item.dueDateIso, todayIso),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MosaicCheckOverlay(
    isChecked: Boolean,
    onClick: () -> Unit,
    itemId: Long,
    onPhotoSurface: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .testTag("quick_item_check_$itemId"),
        contentAlignment = Alignment.TopEnd
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp, end = 8.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isChecked -> CategoryGym
                        onPhotoSurface -> Color.Black.copy(alpha = 0.48f)
                        else -> AppBackground.copy(alpha = 0.85f)
                    }
                )
                .border(
                    width = 1.5.dp,
                    color = when {
                        isChecked -> CategoryGym
                        onPhotoSurface -> Color.White.copy(alpha = 0.70f)
                        else -> TextMuted
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isChecked) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Completado",
                    tint = AppBackground,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun CompactActionPill(
    tag: ActionTag,
    darkBacking: Boolean = false
) {
    val accent = Color(tag.colorHex)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (darkBacking) {
                    Color.Black.copy(alpha = 0.58f)
                } else {
                    accent.copy(alpha = 0.16f)
                }
            )
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = tag.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            ),
            color = accent,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NoteGroupEditorDialog(
    initialGroup: NoteGroup?,
    defaultSubjectId: Long?,
    todayIso: String,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (NoteGroup) -> Unit
) {
    val isEditing = initialGroup != null
    var title by remember(initialGroup, todayIso) {
        mutableStateOf(initialGroup?.title ?: defaultClassGroupTitle(todayIso))
    }
    var selectedSubjectId by remember(initialGroup, defaultSubjectId) {
        mutableStateOf(initialGroup?.subjectId ?: defaultSubjectId)
    }
    var sessionDateIso by remember(initialGroup, todayIso) {
        mutableStateOf(initialGroup?.sessionDateIso ?: todayIso)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = if (isEditing) "Editar grupo" else "Nuevo grupo de clase",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Nombre de la sesión o grupo") },
                    placeholder = { Text("Ej. Clase 14 Oct, Lab. Genética 3") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_group_title_input"),
                    colors = darkTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )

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
                            GroupSubjectChoiceChip(
                                label = "General",
                                dotColor = TextMuted,
                                selected = selectedSubjectId == null,
                                onClick = { selectedSubjectId = null }
                            )
                            subjects.forEach { subject ->
                                GroupSubjectChoiceChip(
                                    label = subject.name,
                                    dotColor = Color(subject.colorHex),
                                    selected = selectedSubjectId == subject.id,
                                    onClick = { selectedSubjectId = subject.id }
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppBackground,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .testTag("note_group_date_picker")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = CategoryClass,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = DateTimeHelper.formatIsoDateFriendly(sessionDateIso),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Cambiar fecha",
                            style = MaterialTheme.typography.labelMedium,
                            color = CategoryClass
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "Escribe un nombre para el grupo."
                        return@Button
                    }
                    onSave(
                        NoteGroup(
                            id = initialGroup?.id ?: 0L,
                            title = trimmed,
                            subjectId = selectedSubjectId,
                            sessionDateIso = sessionDateIso,
                            createdAtMillis = initialGroup?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CategoryClass,
                    contentColor = TextPrimary
                ),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("save_note_group_button")
            ) {
                Text(if (isEditing) "Guardar" else "Crear")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                modifier = Modifier.height(44.dp)
            ) {
                Text("Cancelar")
            }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeHelper.isoToUtcMillis(sessionDateIso)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            sessionDateIso = DateTimeHelper.utcMillisToIso(millis)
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
            DatePicker(state = state)
        }
    }
}

@Composable
private fun GroupSubjectChoiceChip(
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}
