package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.models.ActionTag
import com.example.models.DateTimeHelper
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.Reminder
import com.example.models.ReminderTimeHelper
import com.example.models.Subject
import com.example.state.NotesFilter
import com.example.state.UniUiState
import com.example.ui.components.ActionTagPill
import com.example.ui.theme.ActionPrint
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.CategoryGym
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun NotesScreen(
    uiState: UniUiState,
    onSelectFilter: (NotesFilter) -> Unit,
    onSelectSubject: (Long?) -> Unit,
    onToggleShowCompleted: () -> Unit,
    onToggleItemCompleted: (QuickItem) -> Unit,
    onItemClick: (QuickItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Header + discrete completed toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.notes_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                if (uiState.completedQuickItemsCount > 0 || uiState.showCompletedNotes) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (uiState.showCompletedNotes) CardSurfaceElevated else CardSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleShowCompleted)
                            .testTag("notes_toggle_completed")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.showCompletedNotes) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (uiState.showCompletedNotes) {
                                    "Ocultar (${uiState.completedQuickItemsCount})"
                                } else {
                                    "Listos (${uiState.completedQuickItemsCount})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Action filter pills bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(NotesFilter.entries, key = { it.name }) { filter ->
                    val selected = uiState.selectedNotesFilter == filter
                    val tagColor = filter.tag?.let { Color(it.colorHex) }

                    val bgColor = when {
                        selected && tagColor != null -> tagColor.copy(alpha = 0.22f)
                        selected -> CardSurfaceElevated
                        else -> CardSurface
                    }
                    val borderColor = when {
                        selected && tagColor != null -> tagColor.copy(alpha = 0.55f)
                        selected -> TextSecondary.copy(alpha = 0.45f)
                        else -> CardBorder
                    }
                    val textColor = when {
                        selected && tagColor != null -> tagColor
                        selected -> TextPrimary
                        else -> TextSecondary
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("notes_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = textColor
                        )
                    }
                }
            }

            // Compact Subject filter row
            if (uiState.subjects.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "subject_all") {
                        SubjectFilterChip(
                            label = "Todas",
                            dotColor = null,
                            selected = uiState.selectedNotesSubjectId == null,
                            onClick = { onSelectSubject(null) },
                            testTag = "notes_subject_all"
                        )
                    }
                    items(uiState.subjects, key = { "subject_filter_${it.id}" }) { subject ->
                        SubjectFilterChip(
                            label = subject.name,
                            dotColor = Color(subject.colorHex),
                            selected = uiState.selectedNotesSubjectId == subject.id,
                            onClick = { onSelectSubject(subject.id) },
                            testTag = "notes_subject_${subject.id}"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Items list or empty state
            if (uiState.filteredQuickItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NotesEmptyStateCard(
                        selectedFilter = uiState.selectedNotesFilter,
                        hasHiddenCompleted = uiState.completedQuickItemsCount > 0 && !uiState.showCompletedNotes,
                        onShowCompleted = onToggleShowCompleted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 6.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.filteredQuickItems,
                        key = { "quick_item_${it.id}" }
                    ) { item ->
                        QuickItemCard(
                            item = item,
                            subject = item.subjectId?.let { uiState.subjectsById[it] },
                            activeReminder = uiState.remindersByQuickItemId[item.id]?.takeIf { it.isEnabled },
                            todayIso = uiState.todayIso,
                            onClick = { onItemClick(item) },
                            onToggleCompleted = { onToggleItemCompleted(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectFilterChip(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) CardSurfaceElevated else AppBackground,
        border = BorderStroke(
            1.dp,
            if (selected) (dotColor ?: TextSecondary.copy(alpha = 0.5f)) else CardBorder
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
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

@Composable
private fun QuickItemCard(
    item: QuickItem,
    subject: Subject?,
    activeReminder: Reminder?,
    todayIso: String,
    onClick: () -> Unit,
    onToggleCompleted: () -> Unit
) {
    val fileExists = remember(item.localFilePath) {
        !item.localFilePath.isNullOrBlank() && File(item.localFilePath).exists()
    }
    val hasValidPhoto = item.type == QuickItemType.PHOTO && fileExists
    val isPdf = item.mimeType?.contains("pdf", ignoreCase = true) == true ||
        item.fileName?.endsWith(".pdf", ignoreCase = true) == true

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_item_card_${item.id}"),
        shape = RoundedCornerShape(15.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left thumbnail or stylized icon container
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppBackground)
                    .border(1.dp, CardBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasValidPhoto) {
                    AsyncImage(
                        model = File(item.localFilePath.orEmpty()),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    val icon = when (item.type) {
                        QuickItemType.PHOTO -> Icons.Outlined.Photo
                        QuickItemType.FILE -> if (isPdf) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description
                        QuickItemType.TASK -> Icons.Outlined.CheckBoxOutlineBlank
                        QuickItemType.NOTE -> Icons.Outlined.StickyNote2
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (item.type == QuickItemType.FILE && isPdf) ActionPrint else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Main content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (item.isCompleted) TextMuted else TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (subject != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(subject.colorHex))
                        )
                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionTagPill(tag = item.actionTag)
                    if (activeReminder != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = ReminderTimeHelper.formatTriggerFriendly(
                                    activeReminder.triggerAtMillis,
                                    todayIso
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (!item.dueDateIso.isNullOrBlank()) {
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

            // Interactive 48dp touch-target completion checkbox
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleCompleted)
                    .testTag("quick_item_check_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (item.isCompleted) CategoryGym else AppBackground)
                        .border(
                            width = 1.5.dp,
                            color = if (item.isCompleted) CategoryGym else TextMuted,
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isCompleted) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Completado",
                            tint = AppBackground,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesEmptyStateCard(
    selectedFilter: NotesFilter,
    hasHiddenCompleted: Boolean,
    onShowCompleted: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardSurfaceElevated)
                    .border(1.dp, CardBorder, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(26.dp)
                )
            }

            val emptyTitle = if (selectedFilter == NotesFilter.ALL) {
                "Sin apuntes pendientes"
            } else {
                "Sin elementos en \"${selectedFilter.label}\""
            }

            Text(
                text = emptyTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Usa el botón + para guardar una foto de tablero, PDF local, tarea corta o nota clave en menos de 10 segundos.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionTag.entries.forEach { tag ->
                    ActionTagPill(tag = tag)
                }
            }

            if (hasHiddenCompleted) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CategoryClass.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CategoryClass.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onShowCompleted)
                ) {
                    Text(
                        text = "Ver completados",
                        style = MaterialTheme.typography.labelLarge,
                        color = CategoryClass,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
