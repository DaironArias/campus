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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.models.ActionTag
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.state.NotesFilter
import com.example.state.NotesViewMode
import com.example.state.UniUiState
import com.example.ui.components.ActionTagPill
import com.example.ui.components.NoteGroupCollageCard
import com.example.ui.components.NoteMosaicItemCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun NotesScreen(
    uiState: UniUiState,
    onSelectViewMode: (NotesViewMode) -> Unit,
    onSelectFilter: (NotesFilter) -> Unit,
    onSelectSubject: (Long?) -> Unit,
    onToggleShowCompleted: () -> Unit,
    onCreateGroupClick: () -> Unit,
    onOpenGroup: (NoteGroup?) -> Unit,
    onToggleItemCompleted: (QuickItem) -> Unit,
    onItemClick: (QuickItem) -> Unit,
    modifier: Modifier = Modifier
) {
    // Compute filtered groups + ungrouped bucket for Groups mode
    val itemsByGroupId = remember(uiState.filteredQuickItems) {
        uiState.filteredQuickItems.groupBy { it.groupId }
    }
    val visibleGroups = remember(
        uiState.noteGroups,
        uiState.selectedNotesSubjectId,
        uiState.selectedNotesFilter,
        itemsByGroupId
    ) {
        uiState.noteGroups.filter { group ->
            val matchesSubject = uiState.selectedNotesSubjectId == null ||
                group.subjectId == uiState.selectedNotesSubjectId
            val hasMatchingItems = itemsByGroupId[group.id].orEmpty().isNotEmpty()
            val matchesTag = uiState.selectedNotesFilter == NotesFilter.ALL || hasMatchingItems
            matchesSubject && matchesTag
        }
    }
    val ungroupedItems = remember(uiState.filteredQuickItems, uiState.noteGroupsById) {
        uiState.filteredQuickItems.filter { item ->
            item.groupId == null || item.groupId !in uiState.noteGroupsById
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Header: "Apuntes" + compact 34dp Grupos|Mosaico toggle + New Group icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.notes_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SegmentedNotesToggle(
                        selectedMode = uiState.selectedNotesViewMode,
                        onSelectMode = onSelectViewMode
                    )
                    IconButton(
                        onClick = onCreateGroupClick,
                        modifier = Modifier.testTag("notes_create_group_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardSurface)
                                .border(1.dp, CardBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreateNewFolder,
                                contentDescription = "Nuevo grupo de clase",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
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
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                            .testTag("notes_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = textColor
                        )
                    }
                }
            }

            // Compact Subject filter row + discrete "Listos" toggle
            if (uiState.subjects.isNotEmpty() || uiState.completedQuickItemsCount > 0 || uiState.showCompletedNotes) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.subjects.isNotEmpty()) {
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

                    if (uiState.completedQuickItemsCount > 0 || uiState.showCompletedNotes) {
                        item(key = "toggle_completed_chip") {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (uiState.showCompletedNotes) CardSurfaceElevated else AppBackground,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onToggleShowCompleted)
                                    .testTag("notes_toggle_completed")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                        modifier = Modifier.size(14.dp)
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
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (uiState.selectedNotesViewMode) {
                NotesViewMode.GROUPS -> {
                    val hasAnyGroupCards = visibleGroups.isNotEmpty() || ungroupedItems.isNotEmpty()
                    if (!hasAnyGroupCards) {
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
                                onShowCompleted = onToggleShowCompleted,
                                onCreateGroupClick = onCreateGroupClick
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 6.dp,
                                bottom = 108.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = visibleGroups,
                                key = { "group_${it.id}" }
                            ) { group ->
                                val groupItems = itemsByGroupId[group.id].orEmpty()
                                NoteGroupCollageCard(
                                    title = group.title,
                                    subject = group.subjectId?.let { uiState.subjectsById[it] },
                                    items = groupItems,
                                    onClick = { onOpenGroup(group) },
                                    modifier = Modifier.testTag("note_group_card_${group.id}")
                                )
                            }

                            if (ungroupedItems.isNotEmpty()) {
                                item(key = "group_ungrouped") {
                                    NoteGroupCollageCard(
                                        title = "Sin grupo",
                                        subject = uiState.selectedNotesSubjectId?.let { uiState.subjectsById[it] },
                                        items = ungroupedItems,
                                        isUngroupedFallback = true,
                                        onClick = { onOpenGroup(null) },
                                        modifier = Modifier.testTag("note_group_card_ungrouped")
                                    )
                                }
                            }
                        }
                    }
                }

                NotesViewMode.MOSAIC -> {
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
                                onShowCompleted = onToggleShowCompleted,
                                onCreateGroupClick = onCreateGroupClick
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 6.dp,
                                bottom = 108.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.filteredQuickItems,
                                key = { "mosaic_item_${it.id}" }
                            ) { item ->
                                NoteMosaicItemCard(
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
    }
}

@Composable
private fun SegmentedNotesToggle(
    selectedMode: NotesViewMode,
    onSelectMode: (NotesViewMode) -> Unit
) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CardSurface)
            .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotesViewMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) CardSurfaceElevated else Color.Transparent)
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 12.dp)
                    .testTag("notes_mode_${mode.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (selected) TextPrimary else TextSecondary
                )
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
private fun NotesEmptyStateCard(
    selectedFilter: NotesFilter,
    hasHiddenCompleted: Boolean,
    onShowCompleted: () -> Unit,
    onCreateGroupClick: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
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
                text = "Crea un grupo de clase para reunir fotos en lote, PDFs y tareas, o usa el botón + para guardar algo rápido.",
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

            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CategoryClass.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CategoryClass.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onCreateGroupClick)
                        .testTag("empty_notes_create_group")
                ) {
                    Text(
                        text = "+ Nuevo grupo",
                        style = MaterialTheme.typography.labelLarge,
                        color = CategoryClass,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }

                if (hasHiddenCompleted) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardSurfaceElevated,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onShowCompleted)
                    ) {
                        Text(
                            text = "Ver completados",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
