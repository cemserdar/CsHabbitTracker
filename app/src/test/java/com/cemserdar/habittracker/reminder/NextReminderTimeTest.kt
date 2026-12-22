package com.cemserdar.habittracker.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NextReminderTimeTest {

    private val now = ZonedDateTime.of(2026, 12, 22, 18, 30, 0, 0, ZoneId.of("Europe/Istanbul"))

    @Test
    fun `a later time is today`() {
        assertEquals(now.plusMinutes(1), nextReminderTime(18 * 60 + 31, now))
    }

    @Test
    fun `the current minute and earlier times are tomorrow`() {
        assertEquals(now.plusDays(1), nextReminderTime(18 * 60 + 30, now))
        assertEquals(now.plusDays(1).withHour(0).withMinute(0), nextReminderTime(0, now))
    }
}
