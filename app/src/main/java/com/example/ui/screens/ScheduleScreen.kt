package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backpack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.models.DateTimeHelper
import com.example.models.ScheduleBlock
import com.example.models.Subject
import com.example.state.ScheduleViewMode
import com.example.state.UniUiState
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private const val START_HOUR = 6
private const val END_HOUR = 23
private val GRID_TOP_OFFSET = 12.dp

private data class PositionedBlock(
    val block: ScheduleBlock,
    val columnIndex: Int,
    val totalColumns: Int
)

private fun layoutOverlappingBlocks(blocks: List<ScheduleBlock>): List<PositionedBlock> {
    if (blocks.isEmpty()) return emptyList()
    val sorted = blocks.sortedWith(
        compareBy<ScheduleBlock> { it.startMinutes }
            .thenByDescending { it.endMinutes - it.startMinutes }
            .thenBy { it.id }
    )

    val result = mutableListOf<PositionedBlock>()
    val currentCluster = mutableListOf<ScheduleBlock>()
    var clusterEnd = Int.MIN_VALUE

    fun flushCluster() {
        if (currentCluster.isEmpty()) return
        val columnEnds = mutableListOf<Int>()
        val assignments = mutableListOf<Pair<ScheduleBlock, Int>>()
        currentCluster.forEach { block ->
            val effectiveEnd = maxOf(block.endMinutes, block.startMinutes + 1)
            var assignedCol = -1
            for (i in columnEnds.indices) {
                if (columnEnds[i] <= block.startMinutes) {
                    assignedCol = i
                    columnEnds[i] = effectiveEnd
                    break
                }
            }
            if (assignedCol == -1) {
                assignedCol = columnEnds.size
                columnEnds += effectiveEnd
            }
            assignments += block to assignedCol
        }
        val totalCols = columnEnds.size.coerceAtLeast(1)
        assignments.forEach { (block, col) ->
            result += PositionedBlock(
                block = block,
                columnIndex = col,
                totalColumns = totalCols
            )
        }
        currentCluster.clear()
        clusterEnd = Int.MIN_VALUE
    }

    sorted.forEach { block ->
        val effectiveEnd = maxOf(block.endMinutes, block.startMinutes + 1)
        if (currentCluster.isNotEmpty() && block.startMinutes >= clusterEnd) {
            flushCluster()
        }
        currentCluster += block
        if (effectiveEnd > clusterEnd) {
            clusterEnd = effectiveEnd
        }
    }
    flushCluster()
    return result
}

@Composable
fun ScheduleScreen(
    uiState: UniUiState,
    onSelectMode: (ScheduleViewMode) -> Unit,
    onSelectDay: (Int) -> Unit,
    onAddBlockClick: () -> Unit,
    onBlockClick: (ScheduleBlock) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            ScheduleHeader(
                selectedMode = uiState.selectedScheduleMode,
                onSelectMode = onSelectMode,
                onAddBlockClick = onAddBlockClick
            )

            when (uiState.selectedScheduleMode) {
                ScheduleViewMode.DAY -> {
                    DaySelectorStrip(
                        selectedDay = uiState.selectedDayOfWeek,
                        todayDay = uiState.todayDayOfWeek,
                        onSelectDay = onSelectDay
                    )
                    HorizontalDivider(color = DividerSubtle, thickness = 1.dp)
                    DayTimelineContent(
                        blocks = uiState.selectedDayBlocks,
                        upcomingOneOffs = uiState.upcomingOneOffBlocks,
                        subjectsById = uiState.subjectsById,
                        isTodaySelected = uiState.selectedDayOfWeek == uiState.todayDayOfWeek,
                        onBlockClick = onBlockClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                ScheduleViewMode.WEEK -> {
                    WeekGridContent(
                        weekBlocksByDay = uiState.weekBlocksByDay,
                        todayDay = uiState.todayDayOfWeek,
                        onDayHeaderClick = { dow ->
                            onSelectDay(dow)
                            onSelectMode(ScheduleViewMode.DAY)
                        },
                        onBlockClick = onBlockClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleHeader(
    selectedMode: ScheduleViewMode,
    onSelectMode: (ScheduleViewMode) -> Unit,
    onAddBlockClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.schedule_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentedScheduleToggle(
                selectedMode = selectedMode,
                onSelectMode = onSelectMode
            )

            IconButton(
                onClick = onAddBlockClick,
                modifier = Modifier.testTag("schedule_add_block_button")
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
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_block),
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentedScheduleToggle(
    selectedMode: ScheduleViewMode,
    onSelectMode: (ScheduleViewMode) -> Unit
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
        ScheduleViewMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) CardSurfaceElevated else Color.Transparent)
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 12.dp)
                    .testTag("schedule_mode_${mode.name.lowercase()}"),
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
private fun DaySelectorStrip(
    selectedDay: Int,
    todayDay: Int,
    onSelectDay: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DateTimeHelper.dayLetters.forEachIndexed { index, letter ->
            val dayOfWeek = index + 1
            val isSelected = dayOfWeek == selectedDay
            val isToday = dayOfWeek == todayDay

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectDay(dayOfWeek) }
                    .testTag("day_strip_$dayOfWeek"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) TextPrimary else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) AppBackground else TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (isToday && !isSelected) CategoryClass else Color.Transparent
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTimelineContent(
    blocks: List<ScheduleBlock>,
    upcomingOneOffs: List<ScheduleBlock>,
    subjectsById: Map<Long, Subject>,
    isTodaySelected: Boolean,
    onBlockClick: (ScheduleBlock) -> Unit,
    modifier: Modifier = Modifier
) {
    val hourHeight: Dp = 64.dp
    val totalHours = END_HOUR - START_HOUR + 1
    val totalGridHeight = hourHeight * totalHours + GRID_TOP_OFFSET * 2
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    var currentMinutes by remember { mutableIntStateOf(DateTimeHelper.currentMinutesOfDay()) }
    LaunchedEffect(isTodaySelected) {
        if (!isTodaySelected) return@LaunchedEffect
        while (true) {
            currentMinutes = DateTimeHelper.currentMinutesOfDay()
            delay(60_000L)
        }
    }

    val positionedBlocks = remember(blocks) { layoutOverlappingBlocks(blocks) }

    LaunchedEffect(Unit) {
        // Scroll initially near 07:30 so classes are immediately in view
        val initialScrollPx = with(density) { (hourHeight * 1.5f).toPx().toInt() }
        scrollState.scrollTo(initialScrollPx)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(bottom = 108.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalGridHeight)
                .padding(horizontal = 16.dp)
        ) {
            // Hour grid lines & labels aligned identically at lineY
            for (h in START_HOUR..END_HOUR) {
                val lineY = GRID_TOP_OFFSET + hourHeight * (h - START_HOUR)
                Box(
                    modifier = Modifier
                        .offset(y = lineY - 7.dp)
                        .width(46.dp)
                        .height(14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = DateTimeHelper.formatMinutes(h * 60),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                HorizontalDivider(
                    color = DividerSubtle,
                    thickness = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp)
                        .offset(y = lineY)
                )
            }

            // Scheduled blocks positioned by time with proportional columns for overlaps
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 52.dp)
            ) {
                positionedBlocks.forEach { pos ->
                    val block = pos.block
                    val startOffsetMinutes = (block.startMinutes - START_HOUR * 60).coerceAtLeast(0)
                    val durationMinutes = (block.endMinutes - block.startMinutes).coerceAtLeast(30)
                    val topDp = GRID_TOP_OFFSET + hourHeight * (startOffsetMinutes / 60f) + 1.dp
                    val heightDp = (hourHeight * (durationMinutes / 60f) - 2.dp).coerceAtLeast(36.dp)
                    val subject = block.subjectId?.let { subjectsById[it] }

                    val gap = if (pos.totalColumns > 1) 4.dp else 0.dp
                    val columnWidth = ((maxWidth - gap * (pos.totalColumns - 1)) / pos.totalColumns)
                        .coerceAtLeast(48.dp)
                    val xOffset = (columnWidth + gap) * pos.columnIndex

                    DayTimelineBlockItem(
                        block = block,
                        subject = subject,
                        isCompactColumn = pos.totalColumns > 1,
                        onClick = { onBlockClick(block) },
                        modifier = Modifier
                            .offset(x = xOffset, y = topDp)
                            .width(columnWidth)
                            .height(heightDp)
                    )
                }
            }

            // Current time ("Ahora") indicator when viewing today
            val minGridMinutes = START_HOUR * 60
            val maxGridMinutes = END_HOUR * 60 + 59
            if (isTodaySelected && currentMinutes in minGridMinutes..maxGridMinutes) {
                val nowOffsetMinutes = currentMinutes - minGridMinutes
                val nowY = GRID_TOP_OFFSET + hourHeight * (nowOffsetMinutes / 60f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp)
                        .offset(y = nowY - 4.dp)
                        .testTag("schedule_now_indicator"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(DangerRed)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(DangerRed.copy(alpha = 0.9f))
                    )
                }
            }
        }

        if (upcomingOneOffs.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Bloques puntuales próximos",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                upcomingOneOffs.forEach { block ->
                    val accent = Color(block.category.colorHex)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBlockClick(block) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${DateTimeHelper.formatIsoDateFriendly(block.specificDateIso)} • ${
                                        DateTimeHelper.formatRange(block.startMinutes, block.endMinutes)
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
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
private fun DayTimelineBlockItem(
    block: ScheduleBlock,
    subject: Subject?,
    isCompactColumn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(block.category.colorHex)
    val fill = accent.copy(alpha = 0.28f).compositeOver(CardSurface)
    val border = accent.copy(alpha = 0.45f)
    val hasKit = !subject?.kitItems.isNullOrEmpty()
    val room = block.location.ifBlank { subject?.room.orEmpty() }
    val showRoom = room.isNotBlank() && (block.endMinutes - block.startMinutes) >= 75

    Surface(
        modifier = modifier.testTag("day_block_${block.id}"),
        shape = RoundedCornerShape(14.dp),
        color = fill,
        border = BorderStroke(1.dp, border)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(accent)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(
                            horizontal = if (isCompactColumn) 8.dp else 12.dp,
                            vertical = 8.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = DateTimeHelper.formatRange(block.startMinutes, block.endMinutes),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = block.title,
                        style = if (isCompactColumn) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showRoom) {
                        Text(
                            text = room,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (hasKit) {
                Icon(
                    imageVector = Icons.Outlined.Backpack,
                    contentDescription = stringResource(R.string.cd_has_kit),
                    tint = TextPrimary.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun WeekGridContent(
    weekBlocksByDay: Map<Int, List<ScheduleBlock>>,
    todayDay: Int,
    onDayHeaderClick: (Int) -> Unit,
    onBlockClick: (ScheduleBlock) -> Unit,
    modifier: Modifier = Modifier
) {
    val hourHeight: Dp = 46.dp
    val totalHours = END_HOUR - START_HOUR + 1
    val gridHeight = hourHeight * totalHours + GRID_TOP_OFFSET * 2
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(Unit) {
        val initialScrollPx = with(density) { (hourHeight * 1.5f).toPx().toInt() }
        scrollState.scrollTo(initialScrollPx)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Sticky 7-day header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DateTimeHelper.dayLetters.forEachIndexed { index, letter ->
                val dow = index + 1
                val isToday = dow == todayDay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDayHeaderClick(dow) }
                        .testTag("week_header_day_$dow"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isToday) TextPrimary else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isToday) AppBackground else TextSecondary
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = DividerSubtle, thickness = 1.dp)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(bottom = 108.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .padding(end = 8.dp)
            ) {
                // Horizontal hour lines & gutter aligned identically at lineY
                for (h in START_HOUR..END_HOUR) {
                    val lineY = GRID_TOP_OFFSET + hourHeight * (h - START_HOUR)
                    Box(
                        modifier = Modifier
                            .offset(y = lineY - 7.dp)
                            .width(36.dp)
                            .height(14.dp)
                            .padding(end = 6.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = String.format("%02d", h),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextMuted,
                            textAlign = TextAlign.End
                        )
                    }
                    HorizontalDivider(
                        color = DividerSubtle.copy(alpha = 0.7f),
                        thickness = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 42.dp)
                            .offset(y = lineY)
                    )
                }

                // 7 columns for Mon..Sun
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 42.dp)
                ) {
                    for (dow in 1..7) {
                        val dayBlocks = weekBlocksByDay[dow].orEmpty()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(
                                    width = 0.5.dp,
                                    color = DividerSubtle.copy(alpha = 0.45f)
                                )
                        ) {
                            dayBlocks.forEach { block ->
                                val startOffset = (block.startMinutes - START_HOUR * 60).coerceAtLeast(0)
                                val duration = (block.endMinutes - block.startMinutes).coerceAtLeast(30)
                                val topDp = GRID_TOP_OFFSET + hourHeight * (startOffset / 60f) + 1.dp
                                val heightDp = (hourHeight * (duration / 60f) - 2.dp).coerceAtLeast(24.dp)
                                val accent = Color(block.category.colorHex)
                                val fill = accent.copy(alpha = 0.34f).compositeOver(CardSurface)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp)
                                        .offset(y = topDp)
                                        .height(heightDp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(fill)
                                        .border(
                                            width = 1.dp,
                                            color = accent.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable { onBlockClick(block) }
                                        .padding(horizontal = 3.dp, vertical = 2.dp)
                                        .testTag("week_block_${block.id}")
                                ) {
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = TextPrimary,
                                        maxLines = 2,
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
}
