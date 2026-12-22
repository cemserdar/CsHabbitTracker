package com.cemserdar.habittracker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

const val DEFAULT_HABIT_ICON = "star"

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val color: Long, // Use ARGB format for Compose color
    val frequency: String = "DAILY", // Default frequency
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = DEFAULT_HABIT_ICON) val icon: String = DEFAULT_HABIT_ICON,
    val reminderMinutes: Int? = null // Minutes after midnight, null when there is no reminder
)

@Entity(tableName = "habit_logs")
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val habitId: Int,
    val dateCompleted: String // Format: YYYY-MM-DD
)
