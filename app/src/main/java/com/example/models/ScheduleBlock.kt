package com.example.models

enum class ScheduleCategory(val label: String, val colorHex: Long) {
    CLASS("Clase", 0xFF6366F1L),
    STUDY("Estudio", 0xFF3B82F6L),
    LUNCH("Almuerzo", 0xFFD97706L),
    GYM("Gym", 0xFF10B981L),
    GAME("Juego", 0xFF8B5CF6L),
    PERSONAL("Personal", 0xFF64748BL)
}

data class ScheduleBlock(
    val id: Long = 0L,
    val title: String,
    val category: ScheduleCategory,
    val subjectId: Long? = null,
    val isRecurring: Boolean = true,
    /** 1 = Lunes .. 7 = Domingo */
    val dayOfWeek: Int = 1,
    /** ISO-8601 date string YYYY-MM-DD when isRecurring == false */
    val specificDateIso: String? = null,
    /** Minutes from 00:00 (e.g., 480 = 08:00) */
    val startMinutes: Int,
    /** Minutes from 00:00 (e.g., 600 = 10:00) */
    val endMinutes: Int,
    val location: String = ""
)
