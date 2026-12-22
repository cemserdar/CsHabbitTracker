package com.cemserdar.habittracker.viewmodel

import com.cemserdar.habittracker.data.Habit
import com.cemserdar.habittracker.data.HabitDao
import com.cemserdar.habittracker.data.HabitLog
import com.cemserdar.habittracker.data.HabitRepository
import com.cemserdar.habittracker.reminder.HabitReminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    private val reminders = FakeReminders()
    private val start = ZonedDateTime.of(2026, 12, 22, 23, 59, 0, 0, ZoneId.of("Europe/Istanbul"))
    private val water = Habit(id = 1, name = "Su", description = "", color = 0)
    private val book = Habit(id = 2, name = "Kitap", description = "", color = 0)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel() =
        HabitViewModel(HabitRepository(dao), reminders) { start.plus(Duration.ofMillis(currentTime)) }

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
        backgroundScope.launch { viewModel.habitsWithStreak.collect {} }
        runCurrent()

        viewModel.toggleHabitCompletion(water.id, true)
        runCurrent()
        assertEquals(setOf(LocalDate.of(2026, 12, 22)), viewModel.single().completedDates)

        advanceTimeBy(Duration.ofMinutes(2).toMillis())
        runCurrent()
        assertEquals(LocalDate.of(2026, 12, 23), viewModel.today.value)
        assertFalse(viewModel.today.value in viewModel.single().completedDates)
        assertEquals(1, viewModel.single().currentStreak)

        viewModel.toggleHabitCompletion(water.id, true)
        runCurrent()
        assertEquals(listOf("2026-12-22", "2026-12-23"), dao.logs.value.map { it.dateCompleted })
        assertEquals(2, viewModel.single().currentStreak)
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
        assertEquals(0, viewModel.single().currentStreak)
    }

    @Test
    fun `habits are null until the first load`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.habitsWithStreak.collect {} }
        assertNull(viewModel.habitsWithStreak.value)

        runCurrent()
        assertEquals(emptyList<HabitWithStreak>(), viewModel.habitsWithStreak.value)
    }

    @Test
    fun `a forgotten day can be marked and joins the streak`() = runTest(dispatcher) {
        dao.habits.value = listOf(water)
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.habitsWithStreak.collect {} }

        viewModel.toggleHabitCompletion(water.id, true)
        viewModel.toggleHabitCompletion(water.id, true, LocalDate.of(2026, 12, 21))
        runCurrent()
        assertEquals(2, viewModel.single().currentStreak)

        viewModel.toggleHabitCompletion(water.id, false, LocalDate.of(2026, 12, 21))
        runCurrent()
        assertEquals(1, viewModel.single().currentStreak)
    }

    @Test
    fun `reminder follows the saved habit`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.saveHabit(Habit(name = "Su", description = "", color = 0, reminderMinutes = 600))
        runCurrent()
        val saved = dao.habits.value.single()
        assertEquals(mapOf(saved.id to 600), reminders.scheduled)

        viewModel.saveHabit(saved.copy(name = "Su iç", reminderMinutes = null))
        runCurrent()
        assertEquals("Su iç", dao.habits.value.single().name)
        assertEquals(emptyMap<Int, Int>(), reminders.scheduled)
    }

    @Test
    fun `deleting a habit cancels its reminder`() = runTest(dispatcher) {
        val habit = water.copy(reminderMinutes = 600)
        dao.habits.value = listOf(habit)
        val viewModel = createViewModel()
        viewModel.restoreReminders()
        runCurrent()
        assertEquals(mapOf(habit.id to 600), reminders.scheduled)

        viewModel.deleteHabit(habit)
        runCurrent()
        assertEquals(emptyMap<Int, Int>(), reminders.scheduled)
    }

    private fun HabitViewModel.single() = habitsWithStreak.value!!.single()
}

private class FakeReminders : HabitReminders {
    val scheduled = mutableMapOf<Int, Int>()

    override fun schedule(habitId: Int, minutesOfDay: Int) {
        scheduled[habitId] = minutesOfDay
    }

    override fun cancel(habitId: Int) {
        scheduled.remove(habitId)
    }
}

private class FakeHabitDao : HabitDao {
    val habits = MutableStateFlow<List<Habit>>(emptyList())
    val logs = MutableStateFlow<List<HabitLog>>(emptyList())

    override fun getAllHabits(): Flow<List<Habit>> = habits

    override suspend fun getHabit(habitId: Int): Habit? = habits.value.find { it.id == habitId }

    override suspend fun getHabitsWithReminder(): List<Habit> =
        habits.value.filter { it.reminderMinutes != null }

    override suspend fun insertHabit(habit: Habit): Long {
        val id = if (habit.id != 0) habit.id else (habits.value.maxOfOrNull { it.id } ?: 0) + 1
        habits.value = habits.value.filter { it.id != id } + habit.copy(id = id)
        return id.toLong()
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

    override suspend fun isCompleted(habitId: Int, date: String): Boolean =
        logs.value.any { it.habitId == habitId && it.dateCompleted == date }

    override fun getAllLogs(): Flow<List<HabitLog>> = logs
}
