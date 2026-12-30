package com.example.models

import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

enum class ReminderChannel(val channelId: String, val label: String) {
    URGENT_PREP("campus_urgent", "Llevar, Imprimir y Pre-clase"),
    SCHEDULE_BLOCK("campus_schedule", "Horario y Bloques")
}

data class Reminder(
    val id: Long = 0L,
    val title: String,
    val body: String = "",
    val channel: ReminderChannel = ReminderChannel.URGENT_PREP,
    val triggerAtMillis: Long,
    val linkedBlockId: Long? = null,
    val linkedQuickItemId: Long? = null,
    val nativeNotificationId: Int,
    val isEnabled: Boolean = true,
    val isRecurringWeekly: Boolean = false,
    /** 1 = Lunes .. 7 = Domingo when isRecurringWeekly == true */
    val dayOfWeek: Int? = null,
    /** Minutes since 00:00 when isRecurringWeekly == true */
    val minutesOfDay: Int? = null
)

object ReminderTimeHelper {

    private val idCounter = AtomicInteger(1)
    private const val RESERVED_TEST_ID = 900_001

    fun generateNotificationId(): Int {
        var candidate: Int
        do {
            val seq = idCounter.getAndIncrement()
            val mix = (java.util.UUID.randomUUID().hashCode() xor (seq * 31)) and 0x7FFFFFFF
            candidate = if (mix == 0) seq and 0x7FFFFFFF else mix
        } while (candidate == 0 || candidate == RESERVED_TEST_ID)
        return candidate
    }

    /** Computes local epoch millis for a given YYYY-MM-DD and minutesOfDay (0..1439). */
    fun dateAndMinutesToLocalMillis(isoDate: String, minutesOfDay: Int): Long {
        val parts = isoDate.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()?.minus(1)
            val day = parts[2].toIntOrNull()
            if (year != null && month != null && day != null) {
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month)
                cal.set(Calendar.DAY_OF_MONTH, day)
            }
        }
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        cal.set(Calendar.HOUR_OF_DAY, clamped / 60)
        cal.set(Calendar.MINUTE, clamped % 60)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /**
     * Computes the next future local epoch millis for [isoDayOfWeek] (1=Mon..7=Sun)
     * and [minutesOfDay] strictly after [afterMillis].
     */
    fun nextWeeklyOccurrenceMillis(
        isoDayOfWeek: Int,
        minutesOfDay: Int,
        afterMillis: Long = System.currentTimeMillis()
    ): Long {
        val targetCalDay = isoDayToCalendarDay(isoDayOfWeek)
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        val cal = Calendar.getInstance().apply {
            timeInMillis = afterMillis
            set(Calendar.HOUR_OF_DAY, clamped / 60)
            set(Calendar.MINUTE, clamped % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var daysAhead = (targetCalDay - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, daysAhead)
        if (cal.timeInMillis <= afterMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 7)
        }
        return cal.timeInMillis
    }

    /** Shifts an ISO dayOfWeek (1..7) and minutes by a negative offset in minutes (e.g. -30, -60). */
    fun shiftDayAndMinutes(isoDayOfWeek: Int, startMinutes: Int, offsetMinutes: Int): Pair<Int, Int> {
        var total = startMinutes + offsetMinutes
        var dow = isoDayOfWeek
        while (total < 0) {
            total += 24 * 60
            dow = if (dow == 1) 7 else dow - 1
        }
        while (total >= 24 * 60) {
            total -= 24 * 60
            dow = if (dow == 7) 1 else dow + 1
        }
        return dow to total
    }

    /** Returns previous ISO dayOfWeek (1..7) at 21:00 (9:00 PM). */
    fun previousNightDayAndMinutes(isoDayOfWeek: Int): Pair<Int, Int> {
        val prevDow = if (isoDayOfWeek == 1) 7 else isoDayOfWeek - 1
        return prevDow to (21 * 60)
    }

    /** Formats a local epoch millis timestamp into a concise Spanish 12h string, e.g. "Hoy, 6:00 PM". */
    fun formatTriggerFriendly(triggerAtMillis: Long, todayIso: String = DateTimeHelper.todayIso()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
        val iso = String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val dayLabel = DateTimeHelper.formatRelativeDueDate(iso, todayIso)
        val timeLabel = formatTime12h(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
        return "$dayLabel, $timeLabel"
    }

    fun formatWeeklyFriendly(isoDayOfWeek: Int, minutesOfDay: Int): String {
        val dayShort = DateTimeHelper.dayNamesFull
            .getOrElse((isoDayOfWeek - 1).coerceIn(0, 6)) { "Lun" }
            .take(3)
        return "Cada $dayShort, ${formatTime12h(minutesOfDay)}"
    }

    fun formatTime12h(minutesOfDay: Int): String {
        val clamped = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val period = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
    }

    fun localMillisToIsoAndMinutes(millis: Long): Pair<String, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val iso = String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return iso to mins
    }

    private fun isoDayToCalendarDay(isoDow: Int): Int = when (isoDow) {
        1 -> Calendar.MONDAY
        2 -> Calendar.TUESDAY
        3 -> Calendar.WEDNESDAY
        4 -> Calendar.THURSDAY
        5 -> Calendar.FRIDAY
        6 -> Calendar.SATURDAY
        7 -> Calendar.SUNDAY
        else -> Calendar.MONDAY
    }
}
