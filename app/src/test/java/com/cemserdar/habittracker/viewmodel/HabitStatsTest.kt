package com.cemserdar.habittracker.viewmodel

import com.cemserdar.habittracker.data.Habit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class HabitStatsTest {

    private val zone = ZoneId.of("Europe/Istanbul")
    private val december = YearMonth.of(2026, 12)

    private fun habit(created: LocalDate, vararg completed: LocalDate) = HabitWithStreak(
        habit = Habit(
            name = "Su",
            description = "",
            color = 0,
            createdAt = created.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        ),
        currentStreak = 0,
        bestStreak = 0,
        completedDates = completed.toSet()
    )

    @Test
    fun `a day counts only the habits that existed then`() {
        val habits = listOf(
            habit(created = december.atDay(1), december.atDay(20)),
            habit(created = december.atDay(22))
        )

        assertEquals(Progress(1, 1), habits.progressOn(december.atDay(20), zone))
        assertEquals(Progress(0, 2), habits.progressOn(december.atDay(22), zone))
    }

    @Test
    fun `month progress starts on the day the habit was added`() {
        val habit = habit(created = december.atDay(11), december.atDay(11), december.atDay(12))

        assertEquals(Progress(2, 12), habit.progressIn(december, today = december.atDay(22), zone = zone))
    }

    @Test
    fun `an earlier day marked afterwards extends the month`() {
        val habit = habit(created = december.atDay(11), december.atDay(8))

        assertEquals(Progress(1, 15), habit.progressIn(december, today = december.atDay(22), zone = zone))
    }

    @Test
    fun `past months use all their days and months before the habit are empty`() {
        val habit = habit(created = LocalDate.of(2026, 10, 5))
        val today = december.atDay(22)

        assertEquals(Progress(0, 30), habit.progressIn(YearMonth.of(2026, 11), today, zone))
        assertEquals(Progress(0, 0), habit.progressIn(YearMonth.of(2026, 9), today, zone))
    }
}
