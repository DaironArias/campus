package com.example.models

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class BackpackItem(
    val key: String,
    val label: String,
    val subjectName: String? = null,
    val subtitle: String? = null,
    val actionTag: ActionTag? = null,
    val isChecked: Boolean = false,
    val quickItemId: Long? = null,
    val customBackpackItemId: Long? = null,
    val isOnlyToday: Boolean = false
)

data class CustomBackpackItem(
    val id: Long = 0L,
    val label: String,
    val dateIso: String,
    val linkedBlockId: Long? = null,
    val linkedSubjectName: String? = null,
    val actionTag: ActionTag = ActionTag.BRING,
    val isChecked: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CurrentDateInfo(
    val iso: String,
    val dayOfWeek: Int,
    val header: String
)

object DateTimeHelper {
    val dayLetters = listOf("L", "M", "X", "J", "V", "S", "D")
    val dayNamesShort = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
    val dayNamesFull = listOf(
        "Lunes",
        "Martes",
        "Miércoles",
        "Jueves",
        "Viernes",
        "Sábado",
        "Domingo"
    )
    private val monthNamesShort = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )

    fun currentDateInfo(): CurrentDateInfo {
        return CurrentDateInfo(
            iso = todayIso(),
            dayOfWeek = todayDayOfWeek(),
            header = formatTodayHeader()
        )
    }

    /** Returns 1 (Monday) through 7 (Sunday) for current local date. */
    fun todayDayOfWeek(): Int {
        val cal = Calendar.getInstance()
        return calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
    }

    /** Returns YYYY-MM-DD for current local date. */
    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return formatCalendarIso(cal)
    }

    /** Returns YYYY-MM-DD offset by [daysOffset] from today. */
    fun dateIsoOffset(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return formatCalendarIso(cal)
    }

    /** Returns the ISO date string for the given [dayOfWeek] (1..7) within the current week. */
    fun currentWeekDateIsoForDay(dayOfWeek: Int): String {
        val todayDow = todayDayOfWeek()
        val diff = dayOfWeek - todayDow
        return dateIsoOffset(diff)
    }

    /** Parses YYYY-MM-DD to UTC midnight epoch millis for Material3 DatePickerState. */
    fun isoToUtcMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val parts = iso.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = (parts[1].toIntOrNull() ?: return null) - 1
        val day = parts[2].toIntOrNull() ?: return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return cal.timeInMillis
    }

    /** Formats UTC millis returned by Material3 DatePicker into YYYY-MM-DD. */
    fun utcMillisToIso(utcMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return formatCalendarIso(cal)
    }

    /** Returns formatted header date in Spanish, e.g. "Miércoles, 30 Dic" */
    fun formatTodayHeader(): String {
        val cal = Calendar.getInstance()
        val isoDow = calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        val dayName = dayNamesFull[isoDow - 1]
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val monthShort = monthNamesShort[cal.get(Calendar.MONTH)]
        return "$dayName, $dayOfMonth $monthShort"
    }

    /** Formats a YYYY-MM-DD date as e.g. "Mié, 30 Dic" */
    fun formatIsoDateFriendly(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        val parts = iso.split("-")
        if (parts.size != 3) return iso
        val year = parts[0].toIntOrNull() ?: return iso
        val month = (parts[1].toIntOrNull() ?: return iso) - 1
        val day = parts[2].toIntOrNull() ?: return iso
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
        }
        val isoDow = calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        val dayShort = dayNamesFull[isoDow - 1].take(3)
        val monthShort = monthNamesShort.getOrElse(month) { "" }
        return "$dayShort, $day $monthShort"
    }

    /** Returns current local minutes since 00:00 (0..1439). */
    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /** Adds [days] to a YYYY-MM-DD string using UTC calendar arithmetic. */
    fun addDaysToIso(iso: String, days: Int): String? {
        val utcMillis = isoToUtcMillis(iso) ?: return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return formatCalendarIso(cal)
    }

    /** Returns "Hoy", "Mañana", or friendly short date like "Mié, 30 Dic". */
    fun formatRelativeDueDate(iso: String?, todayIso: String = todayIso()): String {
        if (iso.isNullOrBlank()) return ""
        val tomorrowIso = addDaysToIso(todayIso, 1) ?: dateIsoOffset(1)
        return when (iso) {
            todayIso -> "Hoy"
            tomorrowIso -> "Mañana"
            else -> formatIsoDateFriendly(iso)
        }
    }

    /** Converts minutes since midnight (e.g. 480) to "08:00". */
    fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        val h = clamped / 60
        val m = clamped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatRange(startMinutes: Int, endMinutes: Int): String {
        return "${formatMinutes(startMinutes)} - ${formatMinutes(endMinutes)}"
    }

    private fun calendarDayToIso(calDay: Int): Int {
        return when (calDay) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    private fun formatCalendarIso(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }
}
