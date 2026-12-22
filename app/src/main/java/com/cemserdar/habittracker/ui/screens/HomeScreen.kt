package com.cemserdar.habittracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cemserdar.habittracker.data.Habit
import com.cemserdar.habittracker.ui.components.BottomButton
import com.cemserdar.habittracker.ui.components.HabitIconTile
import com.cemserdar.habittracker.ui.theme.HabitColors
import com.cemserdar.habittracker.ui.theme.habitColor
import com.cemserdar.habittracker.ui.theme.toStored
import com.cemserdar.habittracker.viewmodel.HabitViewModel
import com.cemserdar.habittracker.viewmodel.HabitWithStreak
import com.cemserdar.habittracker.viewmodel.Progress
import com.cemserdar.habittracker.viewmodel.progressOn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val turkish = Locale("tr")
private val headerDate = DateTimeFormatter.ofPattern("d MMMM EEEE", turkish)
private val dayName = DateTimeFormatter.ofPattern("EEE", turkish)
private val spokenDate = DateTimeFormatter.ofPattern("d MMMM", turkish)

@Composable
fun HomeScreen(
    viewModel: HabitViewModel,
    onNavigateToAddHabit: () -> Unit,
    onHabitClick: (Int) -> Unit
) {
    val loadedHabits by viewModel.habitsWithStreak.collectAsState()
    val today by viewModel.today.collectAsState()
    val habits = loadedHabits ?: return

    if (habits.isEmpty()) {
        FirstHabitScreen(
            today = today,
            onPick = viewModel::saveHabit,
            onCreateOwn = onNavigateToAddHabit
        )
    } else {
        HabitListScreen(
            habits = habits,
            today = today,
            onToggle = { habitId, completed -> viewModel.toggleHabitCompletion(habitId, completed) },
            onNavigateToAddHabit = onNavigateToAddHabit,
            onHabitClick = onHabitClick
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitListScreen(
    habits: List<HabitWithStreak>,
    today: LocalDate,
    onToggle: (habitId: Int, completed: Boolean) -> Unit,
    onNavigateToAddHabit: () -> Unit,
    onHabitClick: (Int) -> Unit
) {
    val (completed, pending) = habits.partition { today in it.completedDates }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddHabit,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Alışkanlık ekle") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                ScreenHeader(
                    today = today,
                    title = if (pending.isEmpty()) "Bugün hepsi tamam"
                    else "Bugün ${completed.size} / ${habits.size} tamam"
                )
            }
            item(key = "week") { WeekStrip(habits, today) }

            fun card(item: HabitWithStreak, isCompleted: Boolean): @Composable (Modifier) -> Unit = { modifier ->
                HabitCard(
                    habitItem = item,
                    today = today,
                    isCompleted = isCompleted,
                    onToggle = { onToggle(item.habit.id, it) },
                    onClick = { onHabitClick(item.habit.id) },
                    modifier = modifier
                )
            }

            items(pending, key = { it.habit.id }) { card(it, false)(Modifier.animateItemPlacement()) }
            if (completed.isNotEmpty()) {
                item(key = "completed") {
                    Text(
                        text = "Tamamlananlar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 4.dp, top = 10.dp)
                            .animateItemPlacement()
                    )
                }
            }
            items(completed, key = { it.habit.id }) { card(it, true)(Modifier.animateItemPlacement()) }
            item(key = "developer") { DeveloperCredit(Modifier.animateItemPlacement()) }
        }
    }
}

@Composable
private fun ScreenHeader(today: LocalDate, title: String) {
    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(
            text = today.format(headerDate),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun DeveloperCredit(modifier: Modifier = Modifier) {
    Text(
        text = "Geliştirici: b3arbyte",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
    )
}

@Composable
private fun WeekStrip(habits: List<HabitWithStreak>, today: LocalDate) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (daysAgo in 6L downTo 0L) {
            val date = today.minusDays(daysAgo)
            DayRing(date, habits.progressOn(date), isToday = daysAgo == 0L, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayRing(date: LocalDate, progress: Progress, isToday: Boolean, modifier: Modifier) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val ringColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .background(
                if (isToday) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                RoundedCornerShape(16.dp)
            )
            .padding(vertical = 8.dp)
            .clearAndSetSemantics {
                contentDescription = "${date.format(spokenDate)}: ${progress.completed} / ${progress.total} tamam"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = date.format(dayName),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            color = if (isToday) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .padding(2.dp)
                .drawBehind {
                    val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(trackColor, style = stroke)
                    if (progress.completed > 0) {
                        drawArc(ringColor, -90f, 360f * progress.fraction, useCenter = false, style = stroke)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${date.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HabitCard(
    habitItem: HabitWithStreak,
    today: LocalDate,
    isCompleted: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habit = habitItem.habit
    val color = habitColor(habit.color)

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitIconTile(habit.icon, color)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (habit.description.isNotBlank()) {
                    Text(
                        text = habit.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                // Wraps so the streak stays readable with large fonts on narrow screens.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    RecentDays(habitItem.completedDates, today, color)
                    StreakLabel(habitItem.currentStreak)
                }
            }

            // Check button
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .toggleable(value = isCompleted, role = Role.Checkbox, onValueChange = onToggle)
                    .semantics { contentDescription = "${habit.name}, bugün" },
                contentAlignment = Alignment.Center
            ) {
                val circle = Modifier.size(36.dp)
                Box(
                    modifier = if (isCompleted) circle.background(color, CircleShape)
                    else circle.border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/** One dot per day for the last seven days, ending today. */
@Composable
private fun RecentDays(completedDates: Set<LocalDate>, today: LocalDate, color: Color) {
    val days = (6L downTo 0L).map { today.minusDays(it) }
    val completedColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primary else color
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(18.dp).clearAndSetSemantics {
            contentDescription = "Son 7 günün ${days.count { it in completedDates }} günü tamam"
        }
    ) {
        days.forEach { day ->
            val dot = Modifier.size(10.dp)
            Box(
                modifier = when {
                    day in completedDates -> dot.background(completedColor, CircleShape)
                    day == today -> dot.border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                    else -> dot.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                }
            )
        }
    }
}

@Composable
private fun StreakLabel(streak: Int) {
    if (streak == 0) {
        Text(
            text = "Bugün başla",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.LocalFireDepartment,
            contentDescription = "Seri",
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$streak gün",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.padding(start = 2.dp)
        )
    }
}

private class HabitSuggestion(val name: String, val description: String, val icon: String, val colorName: String) {
    val color = HabitColors.first { it.name == colorName }.color
}

private val suggestions = listOf(
    HabitSuggestion("Su iç", "Günde 8 bardak", "water", "Mavi"),
    HabitSuggestion("Kitap oku", "Günde 20 sayfa", "book", "Mor"),
    HabitSuggestion("Yürüyüş", "30 dakika", "walk", "Yeşil"),
    HabitSuggestion("Erken uyu", "23.30'dan önce", "sleep", "Pembe")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FirstHabitScreen(today: LocalDate, onPick: (Habit) -> Unit, onCreateOwn: () -> Unit) {
    Scaffold(
        bottomBar = {
            BottomButton(
                text = "Kendi alışkanlığını yaz",
                onClick = onCreateOwn,
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ScreenHeader(today = today, title = "Küçük bir şeyle başla")
                Text(
                    text = "Birini seç, adını ve rengini sonra değiştirebilirsin.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 12.dp, end = 4.dp, bottom = 14.dp)
                )
            }
            items(suggestions) { suggestion ->
                Card(
                    onClick = {
                        onPick(
                            Habit(
                                name = suggestion.name,
                                description = suggestion.description,
                                color = suggestion.color.toStored(),
                                icon = suggestion.icon
                            )
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HabitIconTile(suggestion.icon, suggestion.color)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = suggestion.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = suggestion.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Ekle",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            item { DeveloperCredit() }
        }
    }
}
