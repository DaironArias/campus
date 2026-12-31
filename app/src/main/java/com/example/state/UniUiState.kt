package com.example.state

import com.example.models.ActionTag
import com.example.models.BackpackItem
import com.example.models.DateTimeHelper
import com.example.models.NoteGroup
import com.example.models.QuickItem
import com.example.models.Reminder
import com.example.models.ScheduleBlock
import com.example.models.Subject

enum class AppTab(val label: String) {
    TODAY("Hoy"),
    SCHEDULE("Horario"),
    NOTES("Apuntes"),
    SUBJECTS("Materias")
}

enum class ScheduleViewMode(val label: String) {
    DAY("Día"),
    WEEK("Semana")
}

enum class NotesViewMode(val label: String) {
    GROUPS("Grupos"),
    MOSAIC("Mosaico")
}

enum class NotesFilter(val label: String, val tag: ActionTag?) {
    ALL("Todos", null),
    PRINT("Imprimir", ActionTag.PRINT),
    BRING("Llevar", ActionTag.BRING),
    SUBMIT("Entregar", ActionTag.SUBMIT),
    REVIEW("Repasar", ActionTag.REVIEW)
}

data class UniUiState(
    val isLoaded: Boolean = false,
    val todayHeader: String = DateTimeHelper.formatTodayHeader(),
    val todayIso: String = DateTimeHelper.todayIso(),
    val todayDayOfWeek: Int = DateTimeHelper.todayDayOfWeek(),
    val subjects: List<Subject> = emptyList(),
    val subjectsById: Map<Long, Subject> = emptyMap(),
    val allBlocks: List<ScheduleBlock> = emptyList(),
    val todayBlocks: List<ScheduleBlock> = emptyList(),
    val backpackItems: List<BackpackItem> = emptyList(),
    val isBackpackExpanded: Boolean = true,
    val selectedScheduleMode: ScheduleViewMode = ScheduleViewMode.DAY,
    val selectedDayOfWeek: Int = DateTimeHelper.todayDayOfWeek(),
    val selectedDayBlocks: List<ScheduleBlock> = emptyList(),
    val weekBlocksByDay: Map<Int, List<ScheduleBlock>> = emptyMap(),
    val upcomingOneOffBlocks: List<ScheduleBlock> = emptyList(),
    val selectedNotesViewMode: NotesViewMode = NotesViewMode.GROUPS,
    val selectedNotesFilter: NotesFilter = NotesFilter.ALL,
    val selectedNotesSubjectId: Long? = null,
    val showCompletedNotes: Boolean = false,
    val noteGroups: List<NoteGroup> = emptyList(),
    val noteGroupsById: Map<Long, NoteGroup> = emptyMap(),
    val quickItems: List<QuickItem> = emptyList(),
    val filteredQuickItems: List<QuickItem> = emptyList(),
    val completedQuickItemsCount: Int = 0,
    val reminders: List<Reminder> = emptyList(),
    val remindersByQuickItemId: Map<Long, Reminder> = emptyMap(),
    val remindersByBlockId: Map<Long, Reminder> = emptyMap()
) {
    val pendingBackpackCount: Int
        get() = backpackItems.count { !it.isChecked }

    val activeRemindersCount: Int
        get() = reminders.count { it.isEnabled }
}
