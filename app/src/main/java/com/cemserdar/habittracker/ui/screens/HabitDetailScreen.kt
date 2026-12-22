package com.cemserdar.habittracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cemserdar.habittracker.ui.components.BottomButton
import com.cemserdar.habittracker.ui.components.HabitIconTile
import com.cemserdar.habittracker.ui.theme.habitColor
import com.cemserdar.habittracker.viewmodel.HabitViewModel
import com.cemserdar.habittracker.viewmodel.HabitWithStreak
import com.cemserdar.habittracker.viewmodel.progressIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val turkish = Locale("tr")
private val monthTitle = DateTimeFormatter.ofPattern("LLLL yyyy", turkish)
private val spokenDate = DateTimeFormatter.ofPattern("d MMMM", turkish)

@Composable
fun HabitDetailScreen(
    habitId: Int,
    viewModel: HabitViewModel,
    onEdit: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val habits by viewModel.habitsWithStreak.collectAsState()
    val today by viewModel.today.collectAsState()
    val habitItem = habits?.find { it.habit.id == habitId }

    val isDeleted = habits != null && habitItem == null
    LaunchedEffect(isDeleted) {
        if (isDeleted) onNavigateBack()
    }
    if (habitItem == null) return

    HabitDetail(
        habitItem = habitItem,
        today = today,
        onToggle = { date, completed -> viewModel.toggleHabitCompletion(habitId, completed, date) },
        onEdit = onEdit,
        onDelete = { viewModel.deleteHabit(habitItem.habit) },
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitDetail(
    habitItem: HabitWithStreak,
    today: LocalDate,
    onToggle: (LocalDate, completed: Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val habit = habitItem.habit
    val color = habitColor(habit.color)
    val isCompletedToday = today in habitItem.completedDates

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var monthsBack by rememberSaveable { mutableLongStateOf(0L) }
    val month = YearMonth.from(today).minusMonths(monthsBack)

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Alışkanlığı Sil") },
            text = { Text("Bu alışkanlığı ve tüm geçmişini silmek istediğinize emin misiniz?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text("Sil", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Düzenle")
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Diğer seçenekler")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Sil", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                showDeleteDialog = true
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            BottomButton(
                text = if (isCompletedToday) "Bugün tamamlandı" else "Bugünü tamamla",
                icon = if (isCompletedToday) Icons.Filled.Check else null,
                onClick = { onToggle(today, !isCompletedToday) },
                containerColor = color
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HabitIconTile(habit.icon, color, size = 64.dp)
                Column {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (habit.description.isNotBlank()) {
                        Text(
                            text = habit.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val thisMonth = habitItem.progressIn(YearMonth.from(today), today)
            Panel {
                Row(modifier = Modifier.padding(vertical = 16.dp)) {
                    Stat("${habitItem.currentStreak} gün", "Güncel seri", MaterialTheme.colorScheme.tertiary)
                    Stat("${habitItem.bestStreak} gün", "En iyi seri")
                    Stat("%${(thisMonth.fraction * 100).roundToInt()}", "Bu ay")
                }
            }

            Panel {
                MonthCalendar(
                    habitItem = habitItem,
                    month = month,
                    today = today,
                    color = color,
                    onPreviousMonth = { monthsBack++ },
                    onNextMonth = { monthsBack-- },
                    onToggle = onToggle
                )
            }
        }
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

@Composable
private fun RowScope.Stat(value: String, label: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthCalendar(
    habitItem: HabitWithStreak,
    month: YearMonth,
    today: LocalDate,
    color: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggle: (LocalDate, completed: Boolean) -> Unit
) {
    val progress = habitItem.progressIn(month, today)
    Column(modifier = Modifier.padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki ay")
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = month.format(monthTitle),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${progress.completed} / ${progress.total} gün",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onNextMonth, enabled = month < YearMonth.from(today)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki ay")
            }
        }

        Row(modifier = Modifier.padding(vertical = 4.dp).clearAndSetSemantics {}) {
            DayOfWeek.values().forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, turkish),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val leadingBlanks = month.atDay(1).dayOfWeek.value - 1
        val cells = List<LocalDate?>(leadingBlanks) { null } + (1..month.lengthOfMonth()).map(month::atDay)
        cells.chunked(7).forEach { week ->
            Row {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        CalendarDay(
                            date = date,
                            today = today,
                            isCompleted = date in habitItem.completedDates,
                            color = color,
                            onToggle = { onToggle(date, it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }

        Text(
            text = "Unuttuğun günü işaretlemek için güne dokun.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 12.dp)
        )
    }
}

@Composable
private fun CalendarDay(
    date: LocalDate,
    today: LocalDate,
    isCompleted: Boolean,
    color: Color,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier
) {
    val isFuture = date.isAfter(today)
    val circle = Modifier.size(36.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .toggleable(value = isCompleted, enabled = !isFuture, role = Role.Checkbox, onValueChange = onToggle)
            .semantics { contentDescription = date.format(spokenDate) },
        contentAlignment = Alignment.Center
    ) {
        if (date == today) {
            Box(modifier = Modifier.size(44.dp).border(2.dp, MaterialTheme.colorScheme.primary, CircleShape))
        }
        Box(
            modifier = when {
                isCompleted -> circle.background(color, CircleShape)
                isFuture -> circle
                else -> circle.border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${date.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium,
                color = if (isCompleted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}
