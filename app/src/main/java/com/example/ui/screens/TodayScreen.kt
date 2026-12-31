package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backpack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.models.ActionTag
import com.example.models.BackpackItem
import com.example.models.ScheduleBlock
import com.example.state.UniUiState
import com.example.ui.components.ActionTagPill
import com.example.ui.components.StatusCounterPill
import com.example.ui.components.TimelineBlockCard
import com.example.ui.theme.ActionBring
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.CategoryGym
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.GlassCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TodayScreen(
    uiState: UniUiState,
    onToggleBackpackExpanded: () -> Unit,
    onToggleBackpackItem: (BackpackItem) -> Unit,
    onAddExtraBackpackClick: () -> Unit,
    onDeleteCustomBackpackItem: (Long) -> Unit,
    onBlockClick: (ScheduleBlock) -> Unit,
    onNotificationsClick: () -> Unit,
    onGoToSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 108.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = uiState.todayHeader,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier.testTag("today_notifications_button")
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = stringResource(R.string.cd_notifications),
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            if (uiState.activeRemindersCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CategoryClass)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "backpack_card") {
                BackpackCard(
                    items = uiState.backpackItems,
                    pendingCount = uiState.pendingBackpackCount,
                    isExpanded = uiState.isBackpackExpanded,
                    onToggleExpanded = onToggleBackpackExpanded,
                    onToggleItem = onToggleBackpackItem,
                    onAddExtraClick = onAddExtraBackpackClick,
                    onDeleteCustomItem = onDeleteCustomBackpackItem
                )
            }

            item(key = "timeline_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.today_timeline_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    if (uiState.todayBlocks.isNotEmpty()) {
                        Text(
                            text = "${uiState.todayBlocks.size} bloques",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (uiState.todayBlocks.isEmpty()) {
                item(key = "empty_timeline") {
                    EmptyTodayTimelineCard(onGoToSchedule = onGoToSchedule)
                }
            } else {
                items(
                    items = uiState.todayBlocks,
                    key = { "today_block_${it.id}" }
                ) { block ->
                    TimelineBlockCard(
                        block = block,
                        subject = block.subjectId?.let { uiState.subjectsById[it] },
                        onClick = { onBlockClick(block) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BackpackCard(
    items: List<BackpackItem>,
    pendingCount: Int,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleItem: (BackpackItem) -> Unit,
    onAddExtraClick: () -> Unit,
    onDeleteCustomItem: (Long) -> Unit
) {
    val badgeText = when {
        items.isEmpty() -> "Sin kit"
        pendingCount == 0 -> "Todo listo"
        pendingCount == 1 -> "1 pend."
        else -> "$pendingCount pend."
    }
    val badgeColor = when {
        items.isEmpty() -> TextSecondary
        pendingCount == 0 -> CategoryGym
        else -> CategoryClass
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backpack_card"),
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                    .testTag("backpack_header_toggle"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Backpack,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.today_backpack_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                StatusCounterPill(
                    text = badgeText,
                    accentColor = badgeColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CategoryClass.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CategoryClass.copy(alpha = 0.34f)),
                    modifier = Modifier
                        .height(30.dp)
                        .clickable(onClick = onAddExtraClick)
                        .testTag("backpack_add_extra_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = CategoryClass,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Extra",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CategoryClass
                        )
                    }
                }
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = stringResource(R.string.cd_toggle_backpack),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ),
                exit = shrinkVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = DividerSubtle, thickness = 1.dp)
                    if (items.isEmpty()) {
                        Text(
                            text = "No tienes materiales pre-clase programados para hoy. Agrega un kit en Materias o añade algo solo para hoy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            items.forEach { item ->
                                BackpackChecklistRow(
                                    item = item,
                                    onToggle = { onToggleItem(item) },
                                    onDeleteCustom = item.customBackpackItemId?.let { customId ->
                                        { onDeleteCustomItem(customId) }
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = DividerSubtle.copy(alpha = 0.7f), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onAddExtraClick)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("backpack_add_extra_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Añadir algo solo para hoy...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackpackChecklistRow(
    item: BackpackItem,
    onToggle: () -> Unit,
    onDeleteCustom: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(
                start = 16.dp,
                end = if (onDeleteCustom != null) 4.dp else 16.dp,
                top = if (onDeleteCustom != null) 4.dp else 10.dp,
                bottom = if (onDeleteCustom != null) 4.dp else 10.dp
            )
            .testTag("backpack_item_${item.key}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (item.isChecked) CategoryClass else CardSurface
                )
                .border(
                    width = 1.5.dp,
                    color = if (item.isChecked) CategoryClass else TextMuted,
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (item.isChecked) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val displayLabel = if (!item.isOnlyToday && !item.subjectName.isNullOrBlank()) {
                "${item.label} (${item.subjectName})"
            } else {
                item.label
            }
            Text(
                text = displayLabel,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (item.isChecked) FontWeight.Normal else FontWeight.Medium,
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (item.isChecked) TextMuted else TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.isOnlyToday && !item.subtitle.isNullOrBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (item.isOnlyToday) {
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ActionBring.copy(alpha = 0.16f))
                        .border(1.dp, ActionBring.copy(alpha = 0.34f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Solo hoy",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = ActionBring
                    )
                }
                if (item.actionTag == ActionTag.PRINT) {
                    ActionTagPill(tag = ActionTag.PRINT)
                }
            }
        } else if (item.actionTag != null) {
            Spacer(modifier = Modifier.width(8.dp))
            ActionTagPill(tag = item.actionTag)
        }

        if (onDeleteCustom != null) {
            IconButton(
                onClick = onDeleteCustom,
                modifier = Modifier.testTag("backpack_delete_custom_${item.customBackpackItemId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Quitar elemento de hoy",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyTodayTimelineCard(
    onGoToSchedule: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "Día libre en tu horario",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "Agrega bloques desde la pestaña Horario para organizar tus clases, estudio o gym.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CategoryClass.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CategoryClass.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clickable(onClick = onGoToSchedule)
                    .testTag("empty_today_open_schedule")
            ) {
                Text(
                    text = "Ir a Horario",
                    style = MaterialTheme.typography.labelLarge,
                    color = CategoryClass,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}
