package com.example.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BackupSummary
import com.example.data.LocalBackupManager
import com.example.data.StoredFileResult
import com.example.data.UniRepository
import com.example.models.ActionTag
import com.example.models.BackpackItem
import com.example.models.CurrentDateInfo
import com.example.models.CustomBackpackItem
import com.example.models.DateTimeHelper
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.Reminder
import com.example.models.ScheduleBlock
import com.example.models.ScheduleCategory
import com.example.models.Subject
import com.example.notifications.LocalReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class UniViewModel(
    private val repository: UniRepository,
    private val reminderScheduler: LocalReminderScheduler,
    private val backupManager: LocalBackupManager
) : ViewModel() {

    private val _currentDate = MutableStateFlow(DateTimeHelper.currentDateInfo())
    private val _isBackpackExpanded = MutableStateFlow(true)
    private val _scheduleMode = MutableStateFlow(ScheduleViewMode.DAY)
    private val _selectedDayOfWeek = MutableStateFlow(_currentDate.value.dayOfWeek)
    private val _notesViewMode = MutableStateFlow(NotesViewMode.GROUPS)
    private val _notesFilter = MutableStateFlow(NotesFilter.ALL)
    private val _notesSubjectId = MutableStateFlow<Long?>(null)
    private val _showCompletedNotes = MutableStateFlow(false)

    private data class NotesControls(
        val viewMode: NotesViewMode,
        val filter: NotesFilter,
        val subjectId: Long?,
        val showCompleted: Boolean
    )

    private data class UiControls(
        val currentDate: CurrentDateInfo,
        val isBackpackExpanded: Boolean,
        val scheduleMode: ScheduleViewMode,
        val selectedDayOfWeek: Int,
        val notesViewMode: NotesViewMode,
        val notesFilter: NotesFilter,
        val notesSubjectId: Long?,
        val showCompletedNotes: Boolean
    )

    private val notesControlsFlow = combine(
        _notesViewMode,
        _notesFilter,
        _notesSubjectId,
        _showCompletedNotes
    ) { viewMode, filter, subjectId, showCompleted ->
        NotesControls(viewMode, filter, subjectId, showCompleted)
    }

    private val controlsFlow = combine(
        _currentDate,
        _isBackpackExpanded,
        _scheduleMode,
        _selectedDayOfWeek,
        notesControlsFlow
    ) { currentDate, expanded, mode, dayOfWeek, notes ->
        UiControls(
            currentDate = currentDate,
            isBackpackExpanded = expanded,
            scheduleMode = mode,
            selectedDayOfWeek = dayOfWeek,
            notesViewMode = notes.viewMode,
            notesFilter = notes.filter,
            notesSubjectId = notes.subjectId,
            showCompletedNotes = notes.showCompleted
        )
    }

    private val kitChecksFlow = _currentDate.flatMapLatest { date ->
        repository.observeKitChecks(date.iso)
    }

    private val customBackpackFlow = _currentDate.flatMapLatest { date ->
        repository.observeCustomBackpackItems(date.iso)
    }

    private val dailyBackpackInputsFlow = combine(
        kitChecksFlow,
        customBackpackFlow
    ) { checks, customItems ->
        checks to customItems
    }

    private val notesRepoFlow = combine(
        repository.noteGroups,
        repository.quickItems
    ) { groups, items ->
        groups to items
    }

    private data class RepoSnapshot(
        val subjects: List<Subject>,
        val blocks: List<ScheduleBlock>,
        val kitChecks: Map<String, Boolean>,
        val customBackpackItems: List<CustomBackpackItem>,
        val noteGroups: List<NoteGroup>,
        val quickItems: List<QuickItem>,
        val reminders: List<Reminder>
    )

    private val repoFlow = combine(
        repository.subjects,
        repository.scheduleBlocks,
        dailyBackpackInputsFlow,
        notesRepoFlow,
        repository.reminders
    ) { subjects, blocks, (checks, customItems), (noteGroups, quickItems), reminders ->
        RepoSnapshot(subjects, blocks, checks, customItems, noteGroups, quickItems, reminders)
    }

    val uiState: StateFlow<UniUiState> = combine(repoFlow, controlsFlow) { repo, controls ->
        val currentDate = controls.currentDate
        val subjectsById = repo.subjects.associateBy { it.id }

        val todayBlocks = filterBlocksForDay(
            allBlocks = repo.blocks,
            dayOfWeek = currentDate.dayOfWeek,
            targetDateIso = currentDate.iso
        )

        val selectedDateIso = DateTimeHelper.currentWeekDateIsoForDay(controls.selectedDayOfWeek)
        val selectedDayBlocks = filterBlocksForDay(
            allBlocks = repo.blocks,
            dayOfWeek = controls.selectedDayOfWeek,
            targetDateIso = selectedDateIso
        )

        val weekBlocksByDay = (1..7).associateWith { dow ->
            val dateIso = DateTimeHelper.currentWeekDateIsoForDay(dow)
            filterBlocksForDay(repo.blocks, dow, dateIso)
        }

        val currentWeekDates = (1..7).map { DateTimeHelper.currentWeekDateIsoForDay(it) }.toSet()
        val upcomingOneOffs = repo.blocks
            .filter { block ->
                !block.isRecurring &&
                    block.specificDateIso != null &&
                    block.specificDateIso > currentDate.iso &&
                    block.specificDateIso !in currentWeekDates
            }
            .sortedWith(compareBy<ScheduleBlock> { it.specificDateIso }.thenBy { it.startMinutes })

        val tomorrowIso = DateTimeHelper.dateIsoOffset(1)
        val backpackItems = buildBackpackItems(
            todayBlocks = todayBlocks,
            subjectsById = subjectsById,
            kitChecks = repo.kitChecks,
            customItems = repo.customBackpackItems,
            quickItems = repo.quickItems,
            currentTodayIso = currentDate.iso,
            tomorrowIso = tomorrowIso
        )

        val activeSubjectFilter = controls.notesSubjectId?.takeIf { it in subjectsById }
        val filteredQuickItems = repo.quickItems.filter { item ->
            val matchesTag = controls.notesFilter.tag == null || item.actionTag == controls.notesFilter.tag
            val matchesSubject = activeSubjectFilter == null || item.subjectId == activeSubjectFilter
            val matchesCompletion = controls.showCompletedNotes || !item.isCompleted
            matchesTag && matchesSubject && matchesCompletion
        }.sortedWith(
            compareBy<QuickItem> { it.isCompleted }
                .thenByDescending { it.createdAtMillis }
        )

        val remindersByQuickItem = repo.reminders
            .filter { it.linkedQuickItemId != null }
            .associateBy { it.linkedQuickItemId!! }

        val remindersByBlock = repo.reminders
            .filter { it.linkedBlockId != null }
            .associateBy { it.linkedBlockId!! }

        UniUiState(
            isLoaded = true,
            todayHeader = currentDate.header,
            todayIso = currentDate.iso,
            todayDayOfWeek = currentDate.dayOfWeek,
            subjects = repo.subjects,
            subjectsById = subjectsById,
            allBlocks = repo.blocks,
            todayBlocks = todayBlocks,
            backpackItems = backpackItems,
            isBackpackExpanded = controls.isBackpackExpanded,
            selectedScheduleMode = controls.scheduleMode,
            selectedDayOfWeek = controls.selectedDayOfWeek,
            selectedDayBlocks = selectedDayBlocks,
            weekBlocksByDay = weekBlocksByDay,
            upcomingOneOffBlocks = upcomingOneOffs,
            selectedNotesViewMode = controls.notesViewMode,
            selectedNotesFilter = controls.notesFilter,
            selectedNotesSubjectId = activeSubjectFilter,
            showCompletedNotes = controls.showCompletedNotes,
            noteGroups = repo.noteGroups,
            noteGroupsById = repo.noteGroups.associateBy { it.id },
            quickItems = repo.quickItems,
            filteredQuickItems = filteredQuickItems,
            completedQuickItemsCount = repo.quickItems.count { it.isCompleted },
            reminders = repo.reminders,
            remindersByQuickItemId = remindersByQuickItem,
            remindersByBlockId = remindersByBlock
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UniUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededOnce()
        }
    }

    fun refreshCurrentDate() {
        val latest = DateTimeHelper.currentDateInfo()
        val previous = _currentDate.value
        if (latest.iso != previous.iso) {
            _currentDate.value = latest
            if (_selectedDayOfWeek.value == previous.dayOfWeek) {
                _selectedDayOfWeek.value = latest.dayOfWeek
            }
        }
    }

    fun toggleBackpackExpanded() {
        _isBackpackExpanded.value = !_isBackpackExpanded.value
    }

    fun toggleBackpackItem(item: BackpackItem) {
        viewModelScope.launch {
            when {
                item.customBackpackItemId != null -> {
                    repository.setCustomBackpackItemChecked(item.customBackpackItemId, !item.isChecked)
                }
                item.quickItemId != null -> {
                    repository.setQuickItemCompleted(item.quickItemId, !item.isChecked)
                }
                else -> {
                    repository.setKitItemChecked(
                        checkKey = item.key,
                        dateIso = _currentDate.value.iso,
                        isChecked = !item.isChecked
                    )
                }
            }
        }
    }

    fun addCustomBackpackItem(
        label: String,
        linkedBlockId: Long?,
        linkedSubjectName: String?,
        actionTag: ActionTag
    ) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.addCustomBackpackItem(
                CustomBackpackItem(
                    label = clean,
                    dateIso = _currentDate.value.iso,
                    linkedBlockId = linkedBlockId,
                    linkedSubjectName = linkedSubjectName,
                    actionTag = actionTag,
                    isChecked = false,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteCustomBackpackItem(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomBackpackItem(id)
        }
    }

    fun setQuickItemCompleted(itemId: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.setQuickItemCompleted(itemId, isCompleted)
        }
    }

    fun setScheduleMode(mode: ScheduleViewMode) {
        _scheduleMode.value = mode
    }

    fun selectDayOfWeek(dayOfWeek: Int) {
        _selectedDayOfWeek.value = dayOfWeek.coerceIn(1, 7)
    }

    fun setNotesViewMode(mode: NotesViewMode) {
        _notesViewMode.value = mode
    }

    fun selectNotesFilter(filter: NotesFilter) {
        _notesFilter.value = filter
    }

    fun selectNotesSubject(subjectId: Long?) {
        _notesSubjectId.value = subjectId
    }

    fun toggleShowCompletedNotes() {
        _showCompletedNotes.value = !_showCompletedNotes.value
    }

    fun saveNoteGroup(group: NoteGroup, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val id = repository.saveNoteGroup(group)
            onSaved?.invoke(id)
        }
    }

    fun deleteNoteGroup(groupId: Long, deleteItems: Boolean, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteNoteGroup(groupId, deleteItems)
            onComplete()
        }
    }

    fun saveBatchPhotosToGroup(
        groupId: Long?,
        subjectId: Long?,
        actionTag: ActionTag = ActionTag.REVIEW,
        storedFiles: List<StoredFileResult>,
        onComplete: ((Int) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val savedCount = repository.saveBatchPhotosToGroup(
                groupId = groupId,
                subjectId = subjectId,
                actionTag = actionTag,
                storedFiles = storedFiles
            )
            onComplete?.invoke(savedCount)
        }
    }

    fun saveSubject(subject: Subject) {
        viewModelScope.launch {
            repository.saveSubject(subject)
        }
    }

    fun deleteSubject(subjectId: Long) {
        viewModelScope.launch {
            repository.deleteSubject(subjectId)
        }
    }

    fun saveScheduleBlockWithReminder(
        block: ScheduleBlock,
        reminderEnabled: Boolean,
        reminderTriggerAtMillis: Long?,
        reminderDayOfWeek: Int?,
        reminderMinutesOfDay: Int?
    ) {
        val subject = block.subjectId?.let { uiState.value.subjectsById[it] }
        viewModelScope.launch {
            repository.saveScheduleBlockWithReminder(
                block = block,
                subject = subject,
                reminderEnabled = reminderEnabled,
                reminderTriggerAtMillis = reminderTriggerAtMillis,
                reminderDayOfWeek = reminderDayOfWeek,
                reminderMinutesOfDay = reminderMinutesOfDay
            )
        }
    }

    fun deleteScheduleBlock(blockId: Long) {
        viewModelScope.launch {
            repository.deleteScheduleBlock(blockId)
        }
    }

    fun saveQuickItemWithReminder(
        item: QuickItem,
        reminderEnabled: Boolean,
        reminderTriggerAtMillis: Long?
    ) {
        val subjectName = item.subjectId?.let { uiState.value.subjectsById[it]?.name }
        viewModelScope.launch {
            repository.saveQuickItemWithReminder(
                item = item,
                subjectName = subjectName,
                reminderEnabled = reminderEnabled,
                reminderTriggerAtMillis = reminderTriggerAtMillis
            )
        }
    }

    fun toggleQuickItemCompleted(item: QuickItem) {
        viewModelScope.launch {
            repository.setQuickItemCompleted(item.id, !item.isCompleted)
        }
    }

    fun deleteQuickItem(itemId: Long) {
        viewModelScope.launch {
            repository.deleteQuickItem(itemId)
        }
    }

    fun deleteFiles(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            repository.deleteFiles(paths)
        }
    }

    fun toggleReminderEnabled(reminder: Reminder) {
        viewModelScope.launch {
            repository.toggleReminderEnabled(reminder)
        }
    }

    fun deleteReminder(reminderId: Long) {
        viewModelScope.launch {
            repository.deleteReminder(reminderId)
        }
    }

    fun canScheduleExactAlarms(): Boolean = reminderScheduler.canScheduleExactAlarms()

    fun sendTestNotification(): Boolean = reminderScheduler.showTestNotification()

    suspend fun getAttachmentsStorageBytes(): Long = repository.getAttachmentsStorageBytes()

    fun clearAllData(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.clearAllData()
            onComplete()
        }
    }

    fun exportBackup(uri: Uri, onResult: (Result<BackupSummary>) -> Unit) {
        viewModelScope.launch {
            val result = backupManager.exportBackupToUri(uri)
            onResult(result)
        }
    }

    fun importBackup(uri: Uri, onResult: (Result<BackupSummary>) -> Unit) {
        viewModelScope.launch {
            val result = backupManager.importBackupFromUri(uri)
            onResult(result)
        }
    }

    private fun filterBlocksForDay(
        allBlocks: List<ScheduleBlock>,
        dayOfWeek: Int,
        targetDateIso: String
    ): List<ScheduleBlock> {
        return allBlocks.filter { block ->
            if (block.isRecurring) {
                block.dayOfWeek == dayOfWeek
            } else {
                block.specificDateIso == targetDateIso
            }
        }.sortedBy { it.startMinutes }
    }

    private fun buildBackpackItems(
        todayBlocks: List<ScheduleBlock>,
        subjectsById: Map<Long, Subject>,
        kitChecks: Map<String, Boolean>,
        customItems: List<CustomBackpackItem>,
        quickItems: List<QuickItem>,
        currentTodayIso: String,
        tomorrowIso: String
    ): List<BackpackItem> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<BackpackItem>()

        // 1. Pre-class kits strictly for CLASS blocks scheduled today
        todayBlocks
            .filter { it.category == ScheduleCategory.CLASS }
            .forEach { block ->
                val subject = block.subjectId?.let { subjectsById[it] } ?: return@forEach
                subject.kitItems.forEach { kitLabel ->
                    val clean = kitLabel.trim()
                    if (clean.isNotEmpty()) {
                        val key = "kit_${subject.id}_${clean.lowercase()}"
                        if (seenKeys.add(key)) {
                            result += BackpackItem(
                                key = key,
                                label = clean,
                                subjectName = subject.name,
                                actionTag = ActionTag.BRING,
                                isChecked = kitChecks[key] == true,
                                quickItemId = null
                            )
                        }
                    }
                }
            }

        // 2. Pending PRINT/BRING QuickItems that are unscheduled, overdue, due today,
        //    plus tomorrow's PRINT items so students remember to print the night before
        quickItems
            .filter { item ->
                if (item.isCompleted) return@filter false
                val due = item.dueDateIso
                when (item.actionTag) {
                    ActionTag.PRINT -> due == null || due <= currentTodayIso || due == tomorrowIso
                    ActionTag.BRING -> due == null || due <= currentTodayIso
                    else -> false
                }
            }
            .sortedBy { it.dueDateIso ?: "9999-12-31" }
            .forEach { item ->
                val subjectName = item.subjectId?.let { subjectsById[it]?.name }
                result += BackpackItem(
                    key = "quick_${item.id}",
                    label = item.title,
                    subjectName = subjectName,
                    actionTag = item.actionTag,
                    isChecked = item.isCompleted,
                    quickItemId = item.id
                )
            }

        // 3. Individual "Solo hoy" custom backpack items for currentTodayIso only
        customItems
            .filter { it.dateIso == currentTodayIso }
            .forEach { custom ->
                result += BackpackItem(
                    key = "custom_${custom.id}",
                    label = custom.label,
                    subjectName = null,
                    subtitle = custom.linkedSubjectName?.takeIf { it.isNotBlank() }?.let { "Para $it" },
                    actionTag = custom.actionTag,
                    isChecked = custom.isChecked,
                    quickItemId = null,
                    customBackpackItemId = custom.id,
                    isOnlyToday = true
                )
            }

        return result
    }

    class Factory(
        private val repository: UniRepository,
        private val reminderScheduler: LocalReminderScheduler,
        private val backupManager: LocalBackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return UniViewModel(repository, reminderScheduler, backupManager) as T
        }
    }
}
