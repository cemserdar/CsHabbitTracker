package com.cemserdar.habittracker.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

interface HabitReminders {
    fun schedule(habitId: Int, minutesOfDay: Int)
    fun cancel(habitId: Int)
}

/**
 * Sets one alarm per habit; [ReminderReceiver] sets the next day's alarm when it fires. The alarms
 * are inexact, so they need no special permission but may arrive a few minutes late.
 */
class AlarmHabitReminders(private val context: Context) : HabitReminders {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedule(habitId: Int, minutesOfDay: Int) {
        val time = nextReminderTime(minutesOfDay, ZonedDateTime.now())
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            time.toInstant().toEpochMilli(),
            pendingIntent(habitId)
        )
    }

    override fun cancel(habitId: Int) {
        alarmManager.cancel(pendingIntent(habitId))
    }

    private fun pendingIntent(habitId: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        habitId,
        Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_HABIT_ID, habitId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal const val EXTRA_HABIT_ID = "habitId"

internal fun nextReminderTime(minutesOfDay: Int, now: ZonedDateTime): ZonedDateTime {
    fun onDay(daysFromNow: Long) = now.toLocalDate().plusDays(daysFromNow)
        .atTime(minutesOfDay / 60, minutesOfDay % 60)
        .atZone(now.zone)

    val today = onDay(0)
    return if (today.isAfter(now)) today else onDay(1)
}
