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
 * Sets two inexact alarms per habit, neither of which needs a special permission. The window alarm
 * arrives within [WINDOW_MILLIS] but is held back while the device dozes. The idle alarm gets
 * through then, but may be up to an hour late. Whichever fires first makes [ReminderReceiver]
 * schedule the next day, which replaces both.
 */
class AlarmHabitReminders(private val context: Context) : HabitReminders {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedule(habitId: Int, minutesOfDay: Int) {
        val time = nextReminderTime(minutesOfDay, ZonedDateTime.now()).toInstant().toEpochMilli()
        alarmManager.setWindow(AlarmManager.RTC_WAKEUP, time, WINDOW_MILLIS, windowIntent(habitId))
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, idleIntent(habitId))
    }

    override fun cancel(habitId: Int) {
        alarmManager.cancel(windowIntent(habitId))
        alarmManager.cancel(idleIntent(habitId))
    }

    // The action keeps the two alarms apart; alarms with equal intents replace each other.
    private fun windowIntent(habitId: Int) = pendingIntent(habitId, action = "window")

    private fun idleIntent(habitId: Int) = pendingIntent(habitId, action = null)

    private fun pendingIntent(habitId: Int, action: String?): PendingIntent = PendingIntent.getBroadcast(
        context,
        habitId,
        Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(EXTRA_HABIT_ID, habitId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal const val EXTRA_HABIT_ID = "habitId"

/** Android 12 and later extend any shorter window to 10 minutes. */
private const val WINDOW_MILLIS = 10 * 60 * 1000L

internal fun nextReminderTime(minutesOfDay: Int, now: ZonedDateTime): ZonedDateTime {
    fun onDay(daysFromNow: Long) = now.toLocalDate().plusDays(daysFromNow)
        .atTime(minutesOfDay / 60, minutesOfDay % 60)
        .atZone(now.zone)

    val today = onDay(0)
    return if (today.isAfter(now)) today else onDay(1)
}
