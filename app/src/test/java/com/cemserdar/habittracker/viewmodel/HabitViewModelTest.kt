package com.cemserdar.habittracker.viewmodel

import com.cemserdar.habittracker.data.Habit
import com.cemserdar.habittracker.data.HabitDao
import com.cemserdar.habittracker.data.HabitLog
import com.cemserdar.habittracker.data.HabitRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val dao = FakeHabitDao()
    private val start = ZonedDateTime.of(2026, 12, 22, 23, 59, 0, 0, ZoneId.of("Europe/Istanbul"))
    private val water = Habit(id = 1, name = "Su", description = "", color = 0)
    private val book = Habit(id = 2, name = "Kitap", description = "", color = 0)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel() =
        HabitViewModel(HabitRepository(dao)) { start.plus(Duration.ofMillis(currentTime)) }

    @Test
    fun `deleting a habit removes its logs and keeps the others`() = runTest(dispatcher) {
        dao.habits.value = listOf(water, book)
        val bookLog = HabitLog(id = 3, habitId = 2, dateCompleted = "2026-12-22")
        dao.logs.value = listOf(
            HabitLog(id = 1, habitId = 1, dateCompleted = "2026-12-21"),
            HabitLog(id = 2, habitId = 1, dateCompleted = "2026-12-22"),
            bookLog
        )

        createViewModel().deleteHabit(water)
        runCurrent()

        assertEquals(listOf(book), dao.habits.value)
        assertEquals(listOf(bookLog), dao.logs.value)
    }

    @Test
    fun `check-in after midnight is stored on the new day`() = runTest(dispatcher) {
        dao.habits.value = listOf(water)
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.trackToday() }
        backgroundScope.launch { viewModel.todayLogs.collect {} }
        backgroundScope.launch { viewModel.habitsWithStreak.collect {} }
        runCurrent()

        viewModel.toggleHabitCompletion(water.id, true)
        runCurrent()
        assertEquals(listOf("2026-12-22"), viewModel.todayLogs.value.map { it.dateCompleted })

        advanceTimeBy(Duration.ofMinutes(2).toMillis())
        runCurrent()
        assertEquals(LocalDate.of(2026, 12, 23), viewModel.today.value)
        assertTrue(viewModel.todayLogs.value.isEmpty())
        assertEquals(1, viewModel.habitsWithStreak.value.single().currentStreak)

        viewModel.toggleHabitCompletion(water.id, true)
        runCurrent()
        assertEquals(listOf("2026-12-22", "2026-12-23"), dao.logs.value.map { it.dateCompleted })
        assertEquals(2, viewModel.habitsWithStreak.value.single().currentStreak)
    }

    @Test
    fun `streak resets when a whole day passes without a check-in`() = runTest(dispatcher) {
        dao.habits.value = listOf(water)
        dao.logs.value = listOf(HabitLog(id = 1, habitId = 1, dateCompleted = "2026-12-22"))
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.trackToday() }
        backgroundScope.launch { viewModel.habitsWithStreak.collect {} }

        advanceTimeBy(Duration.ofHours(25).toMillis())
        runCurrent()

        assertEquals(LocalDate.of(2026, 12, 24), viewModel.today.value)
        assertEquals(0, viewModel.habitsWithStreak.value.single().currentStreak)
    }
}

private class FakeHabitDao : HabitDao {
    val habits = MutableStateFlow<List<Habit>>(emptyList())
    val logs = MutableStateFlow<List<HabitLog>>(emptyList())

    override fun getAllHabits(): Flow<List<Habit>> = habits

    override suspend fun insertHabit(habit: Habit) {
        habits.value = habits.value.filter { it.id != habit.id } + habit
    }

    override suspend fun deleteHabit(habit: Habit) {
        habits.value = habits.value.filter { it.id != habit.id }
    }

    override suspend fun deleteLogsForHabit(habitId: Int) {
        logs.value = logs.value.filter { it.habitId != habitId }
    }

    override suspend fun insertHabitLog(log: HabitLog) {
        logs.value = logs.value + log
    }

    override suspend fun deleteHabitLog(habitId: Int, dateCompleted: String) {
        logs.value = logs.value.filterNot { it.habitId == habitId && it.dateCompleted == dateCompleted }
    }

    override fun getLogsForDate(date: String): Flow<List<HabitLog>> =
        logs.map { list -> list.filter { it.dateCompleted == date } }

    override fun getAllLogs(): Flow<List<HabitLog>> = logs
}
