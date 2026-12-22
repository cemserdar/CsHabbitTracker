package com.cemserdar.habittracker.data

import kotlinx.coroutines.flow.Flow

class HabitRepository(private val habitDao: HabitDao) {

    val allHabits: Flow<List<Habit>> = habitDao.getAllHabits()
    
    val allLogs: Flow<List<HabitLog>> = habitDao.getAllLogs()

    suspend fun getHabitsWithReminder(): List<Habit> = habitDao.getHabitsWithReminder()

    /** Returns the id of the saved habit. */
    suspend fun insertHabit(habit: Habit): Int = habitDao.insertHabit(habit).toInt()

    suspend fun deleteHabit(habit: Habit) {
        habitDao.deleteHabitWithLogs(habit)
    }

    suspend fun toggleHabitCompletion(habitId: Int, date: String, isCompleted: Boolean) {
        if (isCompleted) {
            habitDao.insertHabitLog(HabitLog(habitId = habitId, dateCompleted = date))
        } else {
            habitDao.deleteHabitLog(habitId = habitId, dateCompleted = date)
        }
    }
}
