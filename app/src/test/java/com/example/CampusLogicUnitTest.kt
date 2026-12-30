package com.example

import com.example.models.DateTimeHelper
import com.example.models.ReminderTimeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CampusLogicUnitTest {

    @Test
    fun nextWeeklyOccurrence_sameDayLater_returnsSameDay() {
        // Wednesday, 2026-10-14 at 07:30 local time
        val baseMillis = localMillis(2026, Calendar.OCTOBER, 14, 7, 30)
        // Target: Wednesday (3) at 09:00 (540 min)
        val result = ReminderTimeHelper.nextWeeklyOccurrenceMillis(
            isoDayOfWeek = 3,
            minutesOfDay = 9 * 60,
            afterMillis = baseMillis
        )
        val expected = localMillis(2026, Calendar.OCTOBER, 14, 9, 0)
        assertEquals(expected, result)
    }

    @Test
    fun nextWeeklyOccurrence_sameDayEarlier_rollsNextWeek() {
        // Wednesday, 2026-10-14 at 10:00 local time
        val baseMillis = localMillis(2026, Calendar.OCTOBER, 14, 10, 0)
        // Target: Wednesday (3) at 08:00 -> must roll to Wednesday 2026-10-21 at 08:00
        val result = ReminderTimeHelper.nextWeeklyOccurrenceMillis(
            isoDayOfWeek = 3,
            minutesOfDay = 8 * 60,
            afterMillis = baseMillis
        )
        val expected = localMillis(2026, Calendar.OCTOBER, 21, 8, 0)
        assertEquals(expected, result)
    }

    @Test
    fun nextWeeklyOccurrence_exactSameTimestamp_rollsNextWeek() {
        val baseMillis = localMillis(2026, Calendar.OCTOBER, 14, 8, 0)
        val result = ReminderTimeHelper.nextWeeklyOccurrenceMillis(
            isoDayOfWeek = 3,
            minutesOfDay = 8 * 60,
            afterMillis = baseMillis
        )
        val expected = localMillis(2026, Calendar.OCTOBER, 21, 8, 0)
        assertEquals(expected, result)
        assertTrue(result > baseMillis)
    }

    @Test
    fun nextWeeklyOccurrence_sundayToMondayWrap_returnsNextDay() {
        // Sunday, 2026-10-18 at 21:00
        val baseMillis = localMillis(2026, Calendar.OCTOBER, 18, 21, 0)
        // Target: Monday (1) at 07:00 -> Monday 2026-10-19 at 07:00
        val result = ReminderTimeHelper.nextWeeklyOccurrenceMillis(
            isoDayOfWeek = 1,
            minutesOfDay = 7 * 60,
            afterMillis = baseMillis
        )
        val expected = localMillis(2026, Calendar.OCTOBER, 19, 7, 0)
        assertEquals(expected, result)
    }

    @Test
    fun shiftDayAndMinutes_regularOffsets_keepsSameDay() {
        assertEquals(3 to (7 * 60 + 30), ReminderTimeHelper.shiftDayAndMinutes(3, 8 * 60, -30))
        assertEquals(5 to (14 * 60), ReminderTimeHelper.shiftDayAndMinutes(5, 15 * 60, -60))
    }

    @Test
    fun shiftDayAndMinutes_crossingMidnightMondayToSunday_wrapsCorrectly() {
        // Monday (1) at 00:15 minus 30 min -> Sunday (7) at 23:45
        val (dow, minutes) = ReminderTimeHelper.shiftDayAndMinutes(
            isoDayOfWeek = 1,
            startMinutes = 15,
            offsetMinutes = -30
        )
        assertEquals(7, dow)
        assertEquals(23 * 60 + 45, minutes)
    }

    @Test
    fun shiftDayAndMinutes_crossingMidnightMidweek_wrapsToPreviousDay() {
        // Wednesday (3) at 00:30 minus 60 min -> Tuesday (2) at 23:30
        val (dow, minutes) = ReminderTimeHelper.shiftDayAndMinutes(
            isoDayOfWeek = 3,
            startMinutes = 30,
            offsetMinutes = -60
        )
        assertEquals(2, dow)
        assertEquals(23 * 60 + 30, minutes)
    }

    @Test
    fun shiftDayAndMinutes_crossingMidnightForwardSundayToMonday_wrapsCorrectly() {
        // Sunday (7) at 23:45 plus 30 min -> Monday (1) at 00:15
        val (dow, minutes) = ReminderTimeHelper.shiftDayAndMinutes(
            isoDayOfWeek = 7,
            startMinutes = 23 * 60 + 45,
            offsetMinutes = 30
        )
        assertEquals(1, dow)
        assertEquals(15, minutes)
    }

    @Test
    fun previousNightDayAndMinutes_wrapsMondayToSundayAt2100() {
        assertEquals(7 to (21 * 60), ReminderTimeHelper.previousNightDayAndMinutes(1))
        assertEquals(2 to (21 * 60), ReminderTimeHelper.previousNightDayAndMinutes(3))
        assertEquals(6 to (21 * 60), ReminderTimeHelper.previousNightDayAndMinutes(7))
    }

    @Test
    fun generateNotificationId_avoidsReservedAndProducesUniqueIds() {
        val generated = (1..200).map { ReminderTimeHelper.generateNotificationId() }
        generated.forEach { id ->
            assertTrue("Notification ID must be positive", id > 0)
            assertNotEquals("Notification ID must not be 0", 0, id)
            assertNotEquals("Notification ID must not collide with test notification ID", 900_001, id)
        }
        assertEquals("IDs generated in rapid succession should be unique", 200, generated.toSet().size)
    }

    @Test
    fun dateTimeHelper_isoUtcMillisRoundtrip_preservesDates() {
        val samples = listOf("2026-10-14", "2028-02-29", "2026-12-31", "2027-01-01")
        samples.forEach { iso ->
            val millis = DateTimeHelper.isoToUtcMillis(iso)
            assertNotNull("Expected non-null millis for $iso", millis)
            assertEquals(iso, DateTimeHelper.utcMillisToIso(millis!!))
        }
        assertNull(DateTimeHelper.isoToUtcMillis(null))
        assertNull(DateTimeHelper.isoToUtcMillis(""))
        assertNull(DateTimeHelper.isoToUtcMillis("not-a-date"))
    }

    @Test
    fun dateTimeHelper_formatRelativeDueDate_handlesTodayTomorrowAndOther() {
        assertEquals("Hoy", DateTimeHelper.formatRelativeDueDate("2026-10-14", todayIso = "2026-10-14"))
        assertEquals("Mañana", DateTimeHelper.formatRelativeDueDate("2026-10-15", todayIso = "2026-10-14"))
        // Year-end rollover: Dec 31 -> Jan 1 is "Mañana"
        assertEquals("Mañana", DateTimeHelper.formatRelativeDueDate("2027-01-01", todayIso = "2026-12-31"))
        // Non-adjacent date renders friendly Spanish format
        assertEquals("Vie, 16 Oct", DateTimeHelper.formatRelativeDueDate("2026-10-16", todayIso = "2026-10-14"))
        assertEquals("", DateTimeHelper.formatRelativeDueDate(null, todayIso = "2026-10-14"))
    }

    private fun localMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
