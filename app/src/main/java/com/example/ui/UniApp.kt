package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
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
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.QuickItemType
import com.example.models.ScheduleBlock
import com.example.models.Subject
import com.example.state.AppTab
import com.example.state.ScheduleViewMode
import com.example.state.UniViewModel
import com.example.ui.components.AddBackpackItemDialog
import com.example.ui.components.NoteGroupEditorDialog
import com.example.ui.components.QuickAddSheet
import com.example.ui.components.QuickItemDetailViewer
import com.example.ui.components.QuickItemEditorSheet
import com.example.ui.components.RemindersSheet
import com.example.ui.components.ScheduleBlockSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SubjectEditorSheet
import com.example.ui.screens.NoteGroupDetailScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CategoryClass
import com.example.ui.theme.FabContainer
import com.example.ui.theme.GlassCapsuleSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.glassBorderStroke
import com.example.ui.theme.glassSurface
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
    var viewingSubjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var viewingGroupKey by rememberSaveable { mutableStateOf<String?>(null) }

    var showQuickAddSheet by remember { mutableStateOf(false) }
    var quickEditorTypeName by rememberSaveable { mutableStateOf<String?>(null) }
    var editingQuickItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var viewingQuickItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var defaultQuickSubjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var defaultQuickGroupId by rememberSaveable { mutableStateOf<Long?>(null) }

    var showGroupEditorDialog by remember { mutableStateOf(false) }
    var editingNoteGroup by remember { mutableStateOf<NoteGroup?>(null) }
    var defaultGroupEditorSubjectId by remember { mutableStateOf<Long?>(null) }

    var showAddBackpackDialog by remember { mutableStateOf(false) }
    var showRemindersSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<ScheduleBlock?>(null) }
    var defaultBlockSubjectId by remember { mutableStateOf<Long?>(null) }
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
            viewingSubjectId = null
            viewingGroupKey = null
            viewingQuickItemId = link.quickItemId
            onConsumeDeepLink()
        } else if (link.blockId != null) {
            val block = uiState.allBlocks.firstOrNull { it.id == link.blockId }
            val isInToday = uiState.todayBlocks.any { it.id == link.blockId }
            viewingSubjectId = null
            viewingGroupKey = null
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

    val activeViewingSubject = if (currentTab == AppTab.SUBJECTS) {
        viewingSubjectId?.let { uiState.subjectsById[it] }
    } else {
        null
    }

    val isUngroupedDetail = viewingGroupKey == "UNGROUPED"
    val activeViewingGroup: NoteGroup? = if (viewingGroupKey?.startsWith("GROUP_") == true) {
        viewingGroupKey?.removePrefix("GROUP_")?.toLongOrNull()?.let { uiState.noteGroupsById[it] }
    } else {
        null
    }
    val isViewingGroupDetail = isUngroupedDetail || activeViewingGroup != null

    val activeGroupItems = remember(
        isViewingGroupDetail,
        isUngroupedDetail,
        activeViewingGroup,
        uiState.quickItems,
        uiState.noteGroupsById
    ) {
        if (!isViewingGroupDetail) {
            emptyList()
        } else if (isUngroupedDetail) {
            uiState.quickItems.filter { it.groupId == null || it.groupId !in uiState.noteGroupsById }
        } else {
            uiState.quickItems.filter { it.groupId == activeViewingGroup?.id }
        }
    }

    BackHandler(enabled = currentTab != AppTab.TODAY && activeViewingSubject == null && !isViewingGroupDetail) {
        currentTab = AppTab.TODAY
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppBackground,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        )
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                if (isViewingGroupDetail) {
                    NoteGroupDetailScreen(
                        group = activeViewingGroup,
                        subject = activeViewingGroup?.subjectId?.let { uiState.subjectsById[it] },
                        items = activeGroupItems,
                        subjectsById = uiState.subjectsById,
                        remindersByQuickItemId = uiState.remindersByQuickItemId,
                        todayIso = uiState.todayIso,
                        fileStorage = fileStorage,
                        onBack = { viewingGroupKey = null },
                        onEditGroup = { groupToEdit ->
                            editingNoteGroup = groupToEdit
                            defaultGroupEditorSubjectId = groupToEdit.subjectId
                            showGroupEditorDialog = true
                        },
                        onDeleteGroup = { groupId, deleteItems ->
                            viewModel.deleteNoteGroup(groupId, deleteItems) {
                                viewingGroupKey = null
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (deleteItems) "Grupo y apuntes eliminados" else "Grupo eliminado; apuntes conservados"
                                    )
                                }
                            }
                        },
                        onItemClick = { item ->
                            viewingQuickItemId = item.id
                        },
                        onToggleItemCompleted = viewModel::toggleQuickItemCompleted,
                        onSaveBatchPhotos = { groupId, subjectId, actionTag, storedFiles, onComplete ->
                            viewModel.saveBatchPhotosToGroup(
                                groupId = groupId,
                                subjectId = subjectId,
                                actionTag = actionTag,
                                storedFiles = storedFiles,
                                onComplete = onComplete
                            )
                        },
                        onQuickAddTypedItem = { type, groupId, subjectId ->
                            editingQuickItemId = null
                            defaultQuickGroupId = groupId
                            defaultQuickSubjectId = subjectId
                            quickEditorTypeName = type.name
                        },
                        onFeedbackMessage = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    )
                } else {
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
                            onAddExtraBackpackClick = { showAddBackpackDialog = true },
                            onDeleteCustomBackpackItem = viewModel::deleteCustomBackpackItem,
                            onBlockClick = { block ->
                                editingBlock = block
                                defaultBlockSubjectId = null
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
                                defaultBlockSubjectId = null
                                showBlockSheet = true
                            },
                            onBlockClick = { block ->
                                editingBlock = block
                                defaultBlockSubjectId = null
                                showBlockSheet = true
                            }
                        )

                        AppTab.NOTES -> NotesScreen(
                            uiState = uiState,
                            onSelectViewMode = viewModel::setNotesViewMode,
                            onSelectFilter = viewModel::selectNotesFilter,
                            onSelectSubject = viewModel::selectNotesSubject,
                            onToggleShowCompleted = viewModel::toggleShowCompletedNotes,
                            onCreateGroupClick = {
                                editingNoteGroup = null
                                defaultGroupEditorSubjectId = uiState.selectedNotesSubjectId
                                showGroupEditorDialog = true
                            },
                            onOpenGroup = { group ->
                                viewingGroupKey = if (group == null) "UNGROUPED" else "GROUP_${group.id}"
                            },
                            onToggleItemCompleted = viewModel::toggleQuickItemCompleted,
                            onItemClick = { item ->
                                viewingQuickItemId = item.id
                            }
                        )

                        AppTab.SUBJECTS -> {
                            if (activeViewingSubject != null) {
                                SubjectDetailScreen(
                                    subject = activeViewingSubject,
                                    blocks = uiState.allBlocks.filter { it.subjectId == activeViewingSubject.id },
                                    quickItems = uiState.quickItems.filter { it.subjectId == activeViewingSubject.id },
                                    noteGroups = uiState.noteGroups.filter { it.subjectId == activeViewingSubject.id },
                                    todayIso = uiState.todayIso,
                                    onBack = { viewingSubjectId = null },
                                    onEditSubject = {
                                        editingSubject = activeViewingSubject
                                        showSubjectSheet = true
                                    },
                                    onBlockClick = { block ->
                                        editingBlock = block
                                        defaultBlockSubjectId = null
                                        showBlockSheet = true
                                    },
                                    onAddSessionClick = {
                                        editingBlock = null
                                        defaultBlockSubjectId = activeViewingSubject.id
                                        showBlockSheet = true
                                    },
                                    onAddQuickItemClick = {
                                        defaultQuickSubjectId = activeViewingSubject.id
                                        defaultQuickGroupId = null
                                        showQuickAddSheet = true
                                    },
                                    onCreateGroupClick = {
                                        editingNoteGroup = null
                                        defaultGroupEditorSubjectId = activeViewingSubject.id
                                        showGroupEditorDialog = true
                                    },
                                    onOpenGroup = { group ->
                                        viewingGroupKey = "GROUP_${group.id}"
                                    },
                                    onQuickItemClick = { item ->
                                        viewingQuickItemId = item.id
                                    },
                                    onCopiedMessage = { msg ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                    }
                                )
                            } else {
                                SubjectsScreen(
                                    uiState = uiState,
                                    onAddSubjectClick = {
                                        editingSubject = null
                                        showSubjectSheet = true
                                    },
                                    onSubjectClick = { subject ->
                                        viewingSubjectId = subject.id
                                    },
                                    onSettingsClick = { showSettingsSheet = true }
                                )
                            }
                        }
                    }
                }
            }

            // Floating SnackbarHost cleanly above the glass bottom capsule
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 86.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CardSurface,
                    contentColor = TextPrimary,
                    actionColor = CategoryClass,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Floating Quick-Add FAB cleanly above the glass bottom capsule (hidden inside Group Detail)
            if (!isViewingGroupDetail && (currentTab == AppTab.TODAY || currentTab == AppTab.NOTES)) {
                Surface(
                    shape = CircleShape,
                    border = glassBorderStroke(width = 1.dp, topAlpha = 0.20f, bottomAlpha = 0.06f),
                    color = FabContainer,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 88.dp)
                ) {
                    FloatingActionButton(
                        onClick = {
                            defaultQuickSubjectId = if (currentTab == AppTab.NOTES) uiState.selectedNotesSubjectId else null
                            defaultQuickGroupId = null
                            showQuickAddSheet = true
                        },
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

            // Floating Liquid Glass Capsule Bottom Navigation Bar
            UniBottomBar(
                currentTab = currentTab,
                onSelectTab = { tab ->
                    currentTab = tab
                    viewingSubjectId = null
                    viewingGroupKey = null
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showAddBackpackDialog) {
        AddBackpackItemDialog(
            todayBlocks = uiState.todayBlocks,
            subjectsById = uiState.subjectsById,
            onDismiss = { showAddBackpackDialog = false },
            onAdd = { label, linkedBlockId, linkedSubjectName, actionTag ->
                viewModel.addCustomBackpackItem(
                    label = label,
                    linkedBlockId = linkedBlockId,
                    linkedSubjectName = linkedSubjectName,
                    actionTag = actionTag
                )
                showAddBackpackDialog = false
            }
        )
    }

    if (showQuickAddSheet) {
        QuickAddSheet(
            onDismiss = {
                showQuickAddSheet = false
                defaultQuickSubjectId = null
                defaultQuickGroupId = null
            },
            onSelectOption = { option ->
                showQuickAddSheet = false
                editingQuickItemId = null
                quickEditorTypeName = option.name
            },
            onCreateGroup = {
                showQuickAddSheet = false
                editingNoteGroup = null
                defaultGroupEditorSubjectId = defaultQuickSubjectId
                defaultQuickSubjectId = null
                defaultQuickGroupId = null
                showGroupEditorDialog = true
            }
        )
    }

    if (showGroupEditorDialog) {
        val isCreatingNew = editingNoteGroup == null
        NoteGroupEditorDialog(
            initialGroup = editingNoteGroup,
            defaultSubjectId = defaultGroupEditorSubjectId,
            todayIso = uiState.todayIso,
            subjects = uiState.subjects,
            onDismiss = {
                showGroupEditorDialog = false
                editingNoteGroup = null
                defaultGroupEditorSubjectId = null
            },
            onSave = { groupToSave ->
                showGroupEditorDialog = false
                editingNoteGroup = null
                defaultGroupEditorSubjectId = null
                viewModel.saveNoteGroup(groupToSave) { savedId ->
                    if (isCreatingNew && savedId > 0L) {
                        viewingGroupKey = "GROUP_$savedId"
                    }
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            if (isCreatingNew) "Grupo creado" else "Grupo actualizado"
                        )
                    }
                }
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
            noteGroups = uiState.noteGroups,
            fileStorage = fileStorage,
            defaultSubjectId = defaultQuickSubjectId,
            defaultGroupId = defaultQuickGroupId,
            onQuickCreateGroup = { newGroup, onCreated ->
                viewModel.saveNoteGroup(newGroup, onCreated)
            },
            onDeleteTempFiles = viewModel::deleteFiles,
            onDismiss = {
                quickEditorTypeName = null
                editingQuickItemId = null
                defaultQuickSubjectId = null
                defaultQuickGroupId = null
            },
            onSave = { savedItem, reminderEnabled, reminderTriggerAtMillis ->
                viewModel.saveQuickItemWithReminder(
                    item = savedItem,
                    reminderEnabled = reminderEnabled,
                    reminderTriggerAtMillis = reminderTriggerAtMillis
                )
                quickEditorTypeName = null
                editingQuickItemId = null
                defaultQuickSubjectId = null
                defaultQuickGroupId = null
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
                defaultQuickSubjectId = null
                defaultQuickGroupId = null
            }
        )
    }

    val viewingItem = viewingQuickItemId?.let { id ->
        uiState.quickItems.firstOrNull { it.id == id }
    }
    if (viewingItem != null) {
        val photoGallery = remember(
            viewingItem.id,
            viewingItem.groupId,
            isViewingGroupDetail,
            activeGroupItems,
            uiState.quickItems,
            uiState.filteredQuickItems
        ) {
            if (viewingItem.type != QuickItemType.PHOTO) {
                emptyList()
            } else {
                val sourceList = when {
                    isViewingGroupDetail -> activeGroupItems
                    viewingItem.groupId != null -> uiState.quickItems.filter { it.groupId == viewingItem.groupId }
                    else -> uiState.filteredQuickItems
                }
                sourceList
                    .filter { it.type == QuickItemType.PHOTO }
                    .sortedWith(
                        compareBy<QuickItem> { it.isCompleted }
                            .thenByDescending { it.createdAtMillis }
                    )
            }
        }

        QuickItemDetailViewer(
            item = viewingItem,
            subject = viewingItem.subjectId?.let { uiState.subjectsById[it] },
            todayIso = uiState.todayIso,
            fileStorage = fileStorage,
            onDismiss = { viewingQuickItemId = null },
            onToggleCompleted = { target -> viewModel.toggleQuickItemCompleted(target) },
            onEdit = { target ->
                viewingQuickItemId = null
                editingQuickItemId = target.id
                defaultQuickSubjectId = null
                defaultQuickGroupId = null
                quickEditorTypeName = target.type.name
            },
            onDelete = { target ->
                viewModel.deleteQuickItem(target.id)
                viewingQuickItemId = null
            },
            onFeedbackMessage = { msg ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            },
            photoGalleryItems = photoGallery,
            subjectsById = uiState.subjectsById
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
                    viewingSubjectId = null
                    viewingQuickItemId = reminder.linkedQuickItemId
                } else if (reminder.linkedBlockId != null) {
                    val block = uiState.allBlocks.firstOrNull { it.id == reminder.linkedBlockId }
                    if (block != null) {
                        editingBlock = block
                        defaultBlockSubjectId = null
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
            allBlocks = uiState.allBlocks,
            defaultSubjectId = defaultBlockSubjectId,
            onDismiss = {
                showBlockSheet = false
                defaultBlockSubjectId = null
            },
            onSave = { block, remEnabled, remTriggerMillis, remDow, remMins ->
                viewModel.saveScheduleBlockWithReminder(
                    block = block,
                    reminderEnabled = remEnabled,
                    reminderTriggerAtMillis = remTriggerMillis,
                    reminderDayOfWeek = remDow,
                    reminderMinutesOfDay = remMins
                )
                showBlockSheet = false
                defaultBlockSubjectId = null
            },
            onDelete = { id ->
                viewModel.deleteScheduleBlock(id)
                showBlockSheet = false
                defaultBlockSubjectId = null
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
                if (viewingSubjectId == id) {
                    viewingSubjectId = null
                }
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
            onClearAllData = { onComplete ->
                viewingSubjectId = null
                viewingGroupKey = null
                viewModel.clearAllData(onComplete)
            },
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
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp)
                .glassSurface(
                    cornerRadius = 24.dp,
                    containerColor = GlassCapsuleSurface,
                    borderWidth = 1.dp,
                    borderTopAlpha = 0.16f,
                    borderBottomAlpha = 0.05f
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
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

                val pillModifier = if (selected) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(
                            width = 0.75.dp,
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(16.dp)
                        )
                } else {
                    Modifier.clip(RoundedCornerShape(16.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(pillModifier)
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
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
