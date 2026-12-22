package com.cemserdar.habittracker.viewmodel

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class Progress(val completed: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else completed.toFloat() / total
}

/** First day that counts for the habit: when it was added, or an earlier day marked afterwards. */
private fun HabitWithStreak.firstDay(zone: ZoneId): LocalDate {
    val created = Instant.ofEpochMilli(habit.createdAt).atZone(zone).toLocalDate()
    return completedDates.minOrNull()?.takeIf { it.isBefore(created) } ?: created
}

/** How many of the habits that existed on [date] were completed that day. */
fun List<HabitWithStreak>.progressOn(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()) = Progress(
    completed = count { date in it.completedDates },
    total = count { !it.firstDay(zone).isAfter(date) }
)

/** Completed days out of the days in [month] from the habit's first day up to [today]. */
fun HabitWithStreak.progressIn(
    month: YearMonth,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()
): Progress {
    val start = maxOf(month.atDay(1), firstDay(zone))
    val end = minOf(month.atEndOfMonth(), today)
    if (start.isAfter(end)) return Progress(0, 0)
    return Progress(
        completed = completedDates.count { it in start..end },
        total = (end.toEpochDay() - start.toEpochDay() + 1).toInt()
    )
}
