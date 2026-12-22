package com.cemserdar.habittracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cemserdar.habittracker.data.Habit
import com.cemserdar.habittracker.data.HabitLog
import com.cemserdar.habittracker.data.HabitRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class HabitWithStreak(
    val habit: Habit,
    val currentStreak: Int,
    val bestStreak: Int
)

class HabitViewModel(
    private val repository: HabitRepository,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() }
) : ViewModel() {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    
    private val _today = MutableStateFlow(now().toLocalDate())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    val habitsWithStreak: StateFlow<List<HabitWithStreak>> = combine(
        repository.allHabits,
        repository.allLogs,
        today
    ) { habitList, logsList, currentDate ->
        habitList.map { habit ->
            val habitLogs = logsList.filter { it.habitId == habit.id }
                .map { LocalDate.parse(it.dateCompleted, dateFormatter) }
                .sortedDescending()
                
            val currentStreak = calculateCurrentStreak(habitLogs, currentDate)
            val bestStreak = calculateBestStreak(habitLogs)
            
            HabitWithStreak(habit, currentStreak, bestStreak)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayLogs: StateFlow<List<HabitLog>> = today
        .flatMapLatest { date -> repository.getLogsForDate(date.format(dateFormatter)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Keeps [today] in step with the calendar until cancelled. Restart it whenever the UI becomes
     * visible: [delay] does not advance while the device is asleep.
     */
    suspend fun trackToday() {
        while (true) {
            val current = now()
            val date = current.toLocalDate()
            _today.value = date
            val nextMidnight = date.plusDays(1).atStartOfDay(current.zone)
            delay(Duration.between(current, nextMidnight).toMillis() + 1)
        }
    }

    fun addHabit(name: String, description: String, color: Long) {
        viewModelScope.launch {
            repository.insertHabit(Habit(name = name, description = description, color = color))
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            repository.insertHabit(habit)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    fun toggleHabitCompletion(habitId: Int, isCompleted: Boolean) {
        val date = today.value.format(dateFormatter)
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, date, isCompleted)
        }
    }
    
    private fun calculateCurrentStreak(dates: List<LocalDate>, today: LocalDate): Int {
        if (dates.isEmpty()) return 0
        
        var streak = 0
        var expectedDate = today
        
        // If not completed today, maybe it was completed yesterday. Check yesterday.
        if (!dates.contains(expectedDate)) {
            expectedDate = expectedDate.minusDays(1)
            if (!dates.contains(expectedDate)) return 0 // Streak broken
        }
        
        for (date in dates) {
            if (date == expectedDate) {
                streak++
                expectedDate = expectedDate.minusDays(1)
            } else if (date.isBefore(expectedDate)) {
                break
            }
        }
        return streak
    }
    
    private fun calculateBestStreak(dates: List<LocalDate>): Int {
        if (dates.isEmpty()) return 0
        var bestStreak = 0
        var currentStreak = 1
        var previousDate = dates.last() // oldest date
        
        val sortedDates = dates.sorted() // oldest to newest
        
        for (i in 1 until sortedDates.size) {
            val date = sortedDates[i]
            if (date == previousDate.plusDays(1)) {
                currentStreak++
            } else if (date != previousDate) { // Reset if not the same day
                if (currentStreak > bestStreak) bestStreak = currentStreak
                currentStreak = 1
            }
            previousDate = date
        }
        if (currentStreak > bestStreak) bestStreak = currentStreak
        return bestStreak
    }
}

class HabitViewModelFactory(private val repository: HabitRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HabitViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HabitViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
