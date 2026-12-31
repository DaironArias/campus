package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backpack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Room
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.models.DateTimeHelper
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.ScheduleBlock
import com.example.models.Subject
import com.example.ui.components.ActionTagPill
import com.example.ui.components.NoteGroupCollageCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectDetailScreen(
    subject: Subject,
    blocks: List<ScheduleBlock>,
    quickItems: List<QuickItem>,
    noteGroups: List<NoteGroup>,
    todayIso: String,
    onBack: () -> Unit,
    onEditSubject: () -> Unit,
    onBlockClick: (ScheduleBlock) -> Unit,
    onAddSessionClick: () -> Unit,
    onAddQuickItemClick: () -> Unit,
    onCreateGroupClick: () -> Unit,
    onOpenGroup: (NoteGroup) -> Unit,
    onQuickItemClick: (QuickItem) -> Unit,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val accent = Color(subject.colorHex)

    val sortedBlocks = remember(blocks) {
        blocks.sortedWith(
            compareBy<ScheduleBlock> { !it.isRecurring }
                .thenBy { if (it.isRecurring) it.dayOfWeek else 99 }
                .thenBy { it.specificDateIso ?: "" }
                .thenBy { it.startMinutes }
        )
    }

    val groupIds = remember(noteGroups) { noteGroups.map { it.id }.toSet() }
    val itemsByGroupId = remember(quickItems) { quickItems.groupBy { it.groupId } }
    val groupRows = remember(noteGroups) { noteGroups.chunked(2) }
    val looseNotes = remember(quickItems, groupIds) {
        quickItems
            .filter { it.groupId == null || it.groupId !in groupIds }
            .sortedWith(
                compareBy<QuickItem> { it.isCompleted }
                    .thenByDescending { it.createdAtMillis }
            )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle ambient top glow in the subject's color
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.22f),
                            accent.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 108.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Back arrow + discreet Edit button
            item(key = "detail_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("subject_detail_back")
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
                                contentDescription = "Volver a Materias",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onEditSubject)
                            .testTag("subject_detail_edit")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Editar",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Glass Hero Header card
            item(key = "detail_hero") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    borderTopAlpha = 0.18f,
                    borderBottomAlpha = 0.05f
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = subject.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (subject.courseCode.isNotBlank() || subject.groupLabel.isNotBlank()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (subject.courseCode.isNotBlank()) {
                                    DetailMetaPill(
                                        text = subject.courseCode,
                                        accent = accent
                                    )
                                }
                                if (subject.groupLabel.isNotBlank()) {
                                    DetailMetaPill(
                                        text = subject.groupLabel,
                                        accent = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 1: Información
            item(key = "detail_info") {
                val hasProfessor = subject.professorName.isNotBlank()
                val hasContact = subject.professorContact.isNotBlank()
                val hasCodeOrCredits = subject.courseCode.isNotBlank() || subject.credits.isNotBlank()
                val hasDefaultRoom = subject.room.isNotBlank()
                val hasAnyInfo = hasProfessor || hasContact || hasCodeOrCredits || hasDefaultRoom

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Información",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        if (!hasAnyInfo) {
                            Text(
                                text = "Sin detalles adicionales. Pulsa Editar para agregar código, grupo, profesor o contacto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            if (hasProfessor) {
                                InfoRow(
                                    icon = Icons.Outlined.Person,
                                    label = "Profesor",
                                    value = subject.professorName
                                )
                            }
                            if (hasContact) {
                                InfoRow(
                                    icon = Icons.Outlined.Email,
                                    label = "Contacto",
                                    value = subject.professorContact,
                                    trailingIcon = Icons.Outlined.ContentCopy,
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(
                                            ClipData.newPlainText("Contacto", subject.professorContact)
                                        )
                                        onCopiedMessage("Contacto copiado al portapapeles")
                                    },
                                    testTag = "subject_detail_copy_contact"
                                )
                            }
                            if (hasCodeOrCredits) {
                                val combined = buildList {
                                    if (subject.courseCode.isNotBlank()) add(subject.courseCode)
                                    if (subject.credits.isNotBlank()) {
                                        val cr = subject.credits.trim()
                                        add(if (cr.any { it.isLetter() }) cr else "$cr créditos")
                                    }
                                }.joinToString(" · ")
                                InfoRow(
                                    icon = Icons.Outlined.School,
                                    label = "Código / Créditos",
                                    value = combined
                                )
                            }
                            if (hasDefaultRoom) {
                                InfoRow(
                                    icon = Icons.Outlined.Room,
                                    label = "Salón habitual",
                                    value = subject.room
                                )
                            }
                        }
                    }
                }
            }

            // Card 2: Horarios y salones
            item(key = "detail_sessions") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Horarios y salones",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onAddSessionClick)
                                    .testTag("subject_detail_add_session")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Agregar sesión",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent
                                    )
                                }
                            }
                        }

                        if (sortedBlocks.isEmpty()) {
                            Text(
                                text = "No hay sesiones vinculadas aún. Agrega los días y salones de esta materia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            sortedBlocks.forEachIndexed { index, block ->
                                if (index > 0) {
                                    HorizontalDivider(color = DividerSubtle, thickness = 1.dp)
                                }
                                val dayLabel = if (block.isRecurring) {
                                    DateTimeHelper.dayNamesFull.getOrElse((block.dayOfWeek - 1).coerceIn(0, 6)) { "Lunes" }
                                } else {
                                    DateTimeHelper.formatIsoDateFriendly(block.specificDateIso)
                                }
                                val timeRange = DateTimeHelper.formatRange(block.startMinutes, block.endMinutes)
                                val sessionRoom = block.location.ifBlank { subject.room }.ifBlank { "Sin salón" }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onBlockClick(block) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("subject_session_${block.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(block.category.colorHex))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "$dayLabel · $timeRange",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Room,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = sessionRoom,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = block.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Kit pre-clase
            item(key = "detail_kit") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backpack,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Kit pre-clase",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }

                        if (subject.kitItems.isEmpty()) {
                            Text(
                                text = "Sin elementos fijos configurados. Agrégalos desde Editar para verlos en tu Mochila de hoy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subject.kitItems.forEach { kitItem ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(AppBackground)
                                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = kitItem,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 4: Apuntes y grupos de esta materia
            item(key = "detail_notes_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Apuntes de esta materia (${quickItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .height(32.dp)
                                .clickable(onClick = onCreateGroupClick)
                                .testTag("subject_detail_create_group")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Grupo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(32.dp)
                                .clickable(onClick = onAddQuickItemClick)
                                .testTag("subject_detail_add_note")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Añadir",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }

            // 2-column collage cards for this subject's class groups
            if (groupRows.isNotEmpty()) {
                items(
                    items = groupRows,
                    key = { row -> "subject_group_row_${row.first().id}" }
                ) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { group ->
                            NoteGroupCollageCard(
                                title = group.title,
                                subject = subject,
                                items = itemsByGroupId[group.id].orEmpty(),
                                onClick = { onOpenGroup(group) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("subject_detail_group_${group.id}")
                            )
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (noteGroups.isEmpty() && looseNotes.isEmpty()) {
                item(key = "detail_notes_empty") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Aún no tienes grupos, fotos, PDFs o tareas vinculadas a ${subject.name}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else if (looseNotes.isNotEmpty()) {
                if (noteGroups.isNotEmpty()) {
                    item(key = "detail_loose_notes_label") {
                        Text(
                            text = "Apuntes sueltos (${looseNotes.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                items(
                    items = looseNotes,
                    key = { "detail_note_${it.id}" }
                ) { item ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subject_detail_note_${item.id}"),
                        cornerRadius = 14.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQuickItemClick(item) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.isCompleted) TextMuted else TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ActionTagPill(tag = item.actionTag)
                                    if (!item.dueDateIso.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = null,
                                                tint = TextMuted,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = DateTimeHelper.formatRelativeDueDate(item.dueDateIso, todayIso),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = item.type.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetaPill(
    text: String,
    accent: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = if (accent == TextSecondary) TextPrimary else accent
        )
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val baseModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
        .let { m -> if (testTag != null) m.testTag(testTag) else m }
        .padding(vertical = 4.dp, horizontal = 2.dp)

    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = "Copiar",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
