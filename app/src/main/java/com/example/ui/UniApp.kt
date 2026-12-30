package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.NotificationDeepLink
import com.example.R
import com.example.data.LocalFileStorage
import com.example.models.QuickItemType
import com.example.models.ScheduleBlock
import com.example.models.Subject
import com.example.state.AppTab
import com.example.state.ScheduleViewMode
import com.example.state.UniViewModel
import com.example.ui.components.QuickAddSheet
import com.example.ui.components.QuickItemDetailViewer
import com.example.ui.components.QuickItemEditorSheet
import com.example.ui.components.RemindersSheet
import com.example.ui.components.ScheduleBlockSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SubjectEditorSheet
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.FabContainer
import com.example.ui.theme.NavBarBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun UniApp(
    viewModel: UniViewModel,
    fileStorage: LocalFileStorage,
    deepLinkFlow: StateFlow<NotificationDeepLink?>,
    onConsumeDeepLink: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingDeepLink by deepLinkFlow.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }

    var showQuickAddSheet by remember { mutableStateOf(false) }
    var quickEditorTypeName by rememberSaveable { mutableStateOf<String?>(null) }
    var editingQuickItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var viewingQuickItemId by rememberSaveable { mutableStateOf<Long?>(null) }

    var showRemindersSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<ScheduleBlock?>(null) }
    var showBlockSheet by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    var showSubjectSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Refresh current day automatically when app returns to foreground across midnight
    LifecycleResumeEffect(Unit) {
        viewModel.refreshCurrentDate()
        onPauseOrDispose { }
    }

    // Handle deep-links when tapping native notifications (wait for Room first emission on cold start)
    LaunchedEffect(pendingDeepLink, uiState.isLoaded) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        if (!uiState.isLoaded) return@LaunchedEffect
        if (link.quickItemId != null) {
            currentTab = AppTab.NOTES
            viewingQuickItemId = link.quickItemId
            onConsumeDeepLink()
        } else if (link.blockId != null) {
            val block = uiState.allBlocks.firstOrNull { it.id == link.blockId }
            val isInToday = uiState.todayBlocks.any { it.id == link.blockId }
            if (isInToday) {
                currentTab = AppTab.TODAY
            } else {
                currentTab = AppTab.SCHEDULE
                viewModel.setScheduleMode(ScheduleViewMode.DAY)
                if (block != null && block.isRecurring) {
                    viewModel.selectDayOfWeek(block.dayOfWeek)
                }
            }
            onConsumeDeepLink()
        }
    }

    BackHandler(enabled = currentTab != AppTab.TODAY) {
        currentTab = AppTab.TODAY
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CardSurface,
                    contentColor = TextPrimary,
                    actionColor = CategoryClass,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        bottomBar = {
            UniBottomBar(
                currentTab = currentTab,
                onSelectTab = { currentTab = it }
            )
        },
        floatingActionButton = {
            if (currentTab == AppTab.TODAY || currentTab == AppTab.NOTES) {
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CardBorder),
                    color = FabContainer
                ) {
                    FloatingActionButton(
                        onClick = { showQuickAddSheet = true },
                        shape = CircleShape,
                        containerColor = FabContainer,
                        contentColor = TextPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 2.dp,
                            pressedElevation = 4.dp
                        ),
                        modifier = Modifier.testTag("quick_add_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.cd_quick_add),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppTab.TODAY -> TodayScreen(
                    uiState = uiState,
                    onToggleBackpackExpanded = viewModel::toggleBackpackExpanded,
                    onToggleBackpackItem = { backpackItem ->
                        viewModel.toggleBackpackItem(backpackItem)
                        val qId = backpackItem.quickItemId
                        if (qId != null && !backpackItem.isChecked) {
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val result = snackbarHostState.showSnackbar(
                                    message = "Completado: ${backpackItem.label}",
                                    actionLabel = "Deshacer",
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.setQuickItemCompleted(qId, false)
                                }
                            }
                        }
                    },
                    onBlockClick = { block ->
                        editingBlock = block
                        showBlockSheet = true
                    },
                    onNotificationsClick = { showRemindersSheet = true },
                    onGoToSchedule = { currentTab = AppTab.SCHEDULE }
                )

                AppTab.SCHEDULE -> ScheduleScreen(
                    uiState = uiState,
                    onSelectMode = viewModel::setScheduleMode,
                    onSelectDay = viewModel::selectDayOfWeek,
                    onAddBlockClick = {
                        editingBlock = null
                        showBlockSheet = true
                    },
                    onBlockClick = { block ->
                        editingBlock = block
                        showBlockSheet = true
                    }
                )

                AppTab.NOTES -> NotesScreen(
                    uiState = uiState,
                    onSelectFilter = viewModel::selectNotesFilter,
                    onSelectSubject = viewModel::selectNotesSubject,
                    onToggleShowCompleted = viewModel::toggleShowCompletedNotes,
                    onToggleItemCompleted = viewModel::toggleQuickItemCompleted,
                    onItemClick = { item ->
                        viewingQuickItemId = item.id
                    }
                )

                AppTab.SUBJECTS -> SubjectsScreen(
                    uiState = uiState,
                    onAddSubjectClick = {
                        editingSubject = null
                        showSubjectSheet = true
                    },
                    onSubjectClick = { subject ->
                        editingSubject = subject
                        showSubjectSheet = true
                    },
                    onSettingsClick = { showSettingsSheet = true }
                )
            }
        }
    }

    if (showQuickAddSheet) {
        QuickAddSheet(
            onDismiss = { showQuickAddSheet = false },
            onSelectOption = { option ->
                showQuickAddSheet = false
                editingQuickItemId = null
                quickEditorTypeName = option.name
            }
        )
    }

    val activeQuickType = quickEditorTypeName?.let { name ->
        QuickItemType.entries.firstOrNull { it.name == name }
    }
    if (activeQuickType != null) {
        val editingQuickItem = editingQuickItemId?.let { id ->
            uiState.quickItems.firstOrNull { it.id == id }
        }
        val existingReminder = editingQuickItem?.id?.let { uiState.remindersByQuickItemId[it] }

        QuickItemEditorSheet(
            initialType = activeQuickType,
            editingItem = editingQuickItem,
            existingReminder = existingReminder,
            subjects = uiState.subjects,
            fileStorage = fileStorage,
            onDeleteTempFiles = viewModel::deleteFiles,
            onDismiss = {
                quickEditorTypeName = null
                editingQuickItemId = null
            },
            onSave = { savedItem, reminderEnabled, reminderTriggerAtMillis ->
                viewModel.saveQuickItemWithReminder(
                    item = savedItem,
                    reminderEnabled = reminderEnabled,
                    reminderTriggerAtMillis = reminderTriggerAtMillis
                )
                quickEditorTypeName = null
                editingQuickItemId = null
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        if (reminderEnabled) "Apunte y recordatorio guardados" else "Apunte guardado offline"
                    )
                }
            },
            onDelete = { id ->
                viewModel.deleteQuickItem(id)
                quickEditorTypeName = null
                editingQuickItemId = null
                viewingQuickItemId = null
            }
        )
    }

    val viewingItem = viewingQuickItemId?.let { id ->
        uiState.quickItems.firstOrNull { it.id == id }
    }
    if (viewingItem != null) {
        QuickItemDetailViewer(
            item = viewingItem,
            subject = viewingItem.subjectId?.let { uiState.subjectsById[it] },
            todayIso = uiState.todayIso,
            fileStorage = fileStorage,
            onDismiss = { viewingQuickItemId = null },
            onToggleCompleted = { viewModel.toggleQuickItemCompleted(viewingItem) },
            onEdit = {
                viewingQuickItemId = null
                editingQuickItemId = viewingItem.id
                quickEditorTypeName = viewingItem.type.name
            },
            onDelete = {
                viewModel.deleteQuickItem(viewingItem.id)
                viewingQuickItemId = null
            },
            onFeedbackMessage = { msg ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }

    if (showRemindersSheet) {
        RemindersSheet(
            reminders = uiState.reminders,
            todayIso = uiState.todayIso,
            canScheduleExactAlarms = viewModel::canScheduleExactAlarms,
            onToggleReminder = viewModel::toggleReminderEnabled,
            onDeleteReminder = viewModel::deleteReminder,
            onReminderClick = { reminder ->
                showRemindersSheet = false
                if (reminder.linkedQuickItemId != null) {
                    currentTab = AppTab.NOTES
                    viewingQuickItemId = reminder.linkedQuickItemId
                } else if (reminder.linkedBlockId != null) {
                    val block = uiState.allBlocks.firstOrNull { it.id == reminder.linkedBlockId }
                    if (block != null) {
                        editingBlock = block
                        showBlockSheet = true
                    }
                }
            },
            onSendTestNotification = viewModel::sendTestNotification,
            onFeedbackMessage = { msg ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            },
            onDismiss = { showRemindersSheet = false }
        )
    }

    if (showBlockSheet) {
        val existingBlockReminder = editingBlock?.id?.let { uiState.remindersByBlockId[it] }
        ScheduleBlockSheet(
            initialBlock = editingBlock,
            existingReminder = existingBlockReminder,
            defaultDayOfWeek = uiState.selectedDayOfWeek,
            subjects = uiState.subjects,
            onDismiss = { showBlockSheet = false },
            onSave = { block, remEnabled, remTriggerMillis, remDow, remMins ->
                viewModel.saveScheduleBlockWithReminder(
                    block = block,
                    reminderEnabled = remEnabled,
                    reminderTriggerAtMillis = remTriggerMillis,
                    reminderDayOfWeek = remDow,
                    reminderMinutesOfDay = remMins
                )
                showBlockSheet = false
            },
            onDelete = { id ->
                viewModel.deleteScheduleBlock(id)
                showBlockSheet = false
            }
        )
    }

    if (showSubjectSheet) {
        SubjectEditorSheet(
            initialSubject = editingSubject,
            onDismiss = { showSubjectSheet = false },
            onSave = { subject ->
                viewModel.saveSubject(subject)
                showSubjectSheet = false
            },
            onDelete = { id ->
                viewModel.deleteSubject(id)
                showSubjectSheet = false
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            todayIso = uiState.todayIso,
            subjectsCount = uiState.subjects.size,
            blocksCount = uiState.allBlocks.size,
            quickItemsCount = uiState.quickItems.size,
            activeRemindersCount = uiState.activeRemindersCount,
            fileStorage = fileStorage,
            onLoadStorageBytes = viewModel::getAttachmentsStorageBytes,
            onExportBackup = viewModel::exportBackup,
            onImportBackup = viewModel::importBackup,
            onClearAllData = viewModel::clearAllData,
            onFeedbackMessage = { msg ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            },
            onDismiss = { showSettingsSheet = false }
        )
    }
}

@Composable
private fun UniBottomBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavBarBackground)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = CardBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val icon: ImageVector = when (tab) {
                    AppTab.TODAY -> if (selected) Icons.Filled.Today else Icons.Outlined.Today
                    AppTab.SCHEDULE -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                    AppTab.NOTES -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
                    AppTab.SUBJECTS -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
                }
                val contentColor = if (selected) TextPrimary else TextSecondary

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
