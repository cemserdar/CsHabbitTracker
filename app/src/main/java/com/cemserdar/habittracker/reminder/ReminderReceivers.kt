package com.cemserdar.habittracker.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.cemserdar.habittracker.MainActivity
import com.cemserdar.habittracker.R
import com.cemserdar.habittracker.data.AppDatabase
import com.cemserdar.habittracker.data.Habit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val CHANNEL_ID = "habit_reminders"

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getIntExtra(EXTRA_HABIT_ID, 0)
        runInBackground {
            val dao = AppDatabase.getDatabase(context).habitDao()
            val habit = dao.getHabit(habitId)
            val minutes = habit?.reminderMinutes
            if (habit != null && minutes != null) {
                AlarmHabitReminders(context.applicationContext).schedule(habitId, minutes)
                if (!dao.isCompleted(habitId, LocalDate.now().toString())) notify(context, habit)
            }
        }
    }

    // Without the notification permission the system drops the notification silently.
    private fun notify(context: Context, habit: Habit) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Hatırlatıcılar", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(habit.name)
            .setContentText(habit.description.ifBlank { "Bugün henüz tamamlamadın" })
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(habit.id, notification)
    }
}

class ReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runInBackground {
            val reminders = AlarmHabitReminders(context.applicationContext)
            AppDatabase.getDatabase(context).habitDao().getHabitsWithReminder().forEach { habit ->
                habit.reminderMinutes?.let { reminders.schedule(habit.id, it) }
            }
        }
    }
}

private fun BroadcastReceiver.runInBackground(block: suspend () -> Unit) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pendingResult.finish()
        }
    }
}
