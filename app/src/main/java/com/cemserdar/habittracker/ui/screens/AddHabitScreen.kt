package com.cemserdar.habittracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cemserdar.habittracker.data.DEFAULT_HABIT_ICON
import com.cemserdar.habittracker.data.Habit
import com.cemserdar.habittracker.ui.components.BottomButton
import com.cemserdar.habittracker.ui.components.HabitIconTile
import com.cemserdar.habittracker.ui.components.HabitIcons
import com.cemserdar.habittracker.ui.components.rememberNotificationPermissionRequest
import com.cemserdar.habittracker.ui.theme.HabitColors
import com.cemserdar.habittracker.ui.theme.habitColor
import com.cemserdar.habittracker.ui.theme.toStored
import com.cemserdar.habittracker.viewmodel.HabitViewModel

private const val DEFAULT_REMINDER_MINUTES = 20 * 60

/** Adds a habit, or edits the one with [habitId] when it is not null. */
@Composable
fun AddHabitScreen(
    viewModel: HabitViewModel,
    habitId: Int?,
    onNavigateBack: () -> Unit
) {
    val habits by viewModel.habitsWithStreak.collectAsState()
    val existing = habits?.find { it.habit.id == habitId }?.habit
    if (habitId != null && existing == null) return

    HabitForm(
        existing = existing,
        onSave = {
            viewModel.saveHabit(it)
            onNavigateBack()
        },
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitForm(existing: Habit?, onSave: (Habit) -> Unit, onNavigateBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var description by rememberSaveable { mutableStateOf(existing?.description ?: "") }
    var icon by rememberSaveable { mutableStateOf(existing?.icon ?: DEFAULT_HABIT_ICON) }
    var storedColor by rememberSaveable {
        mutableLongStateOf((existing?.let { habitColor(it.color) } ?: HabitColors.first().color).toStored())
    }
    var reminderMinutes by rememberSaveable { mutableStateOf(existing?.reminderMinutes) }
    val color = habitColor(storedColor)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existing == null) "Yeni alışkanlık" else "Alışkanlığı düzenle",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            BottomButton(
                text = "Kaydet",
                onClick = {
                    val base = existing ?: Habit(name = "", description = "", color = 0)
                    onSave(
                        base.copy(
                            name = name.trim(),
                            description = description.trim(),
                            color = storedColor,
                            icon = icon,
                            reminderMinutes = reminderMinutes
                        )
                    )
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                enabled = name.isNotBlank()
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Preview(name, icon, color)

            FormField(label = "Adı", value = name, onValueChange = { name = it }, singleLine = true)
            FormField(
                label = "Hedef veya not (isteğe bağlı)",
                value = description,
                onValueChange = { description = it }
            )

            Picker(title = "Simge") {
                HabitIcons.forEach { option ->
                    val selected = option.key == icon
                    val shape = RoundedCornerShape(16.dp)
                    PickerCell(option.name, selected, onClick = { icon = option.key }) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surface,
                                    shape
                                )
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.image,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Picker(title = "Renk") {
                HabitColors.forEach { option ->
                    val selected = option.color == color
                    PickerCell(option.name, selected, onClick = { storedColor = option.color.toStored() }) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .background(option.color, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }

            ReminderRow(minutes = reminderMinutes, onChange = { reminderMinutes = it })
        }
    }
}

@Composable
private fun Preview(name: String, icon: String, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitIconTile(icon, color)
            Column {
                Text(
                    text = name.ifBlank { "Alışkanlığın" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Listede böyle görünecek",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        singleLine = singleLine
    )
}

@Composable
private fun Picker(title: String, options: @Composable RowScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = options
        )
    }
}

@Composable
private fun RowScope.PickerCell(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name }
            .padding(1.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun ReminderRow(minutes: Int?, onChange: (Int?) -> Unit) {
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    val requestPermission = rememberNotificationPermissionRequest { granted ->
        permissionDenied = !granted
        showTimePicker = granted
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            initialMinutes = minutes ?: DEFAULT_REMINDER_MINUTES,
            onConfirm = {
                onChange(it)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Outlined.Notifications,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClick = requestPermission)
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = "Hatırlatıcı",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = when {
                    permissionDenied -> "Bildirim izni kapalı. Telefon ayarlarından açabilirsin."
                    minutes == null -> "Kapalı"
                    else -> "Her gün ${formatTime(minutes)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = minutes != null,
            onCheckedChange = { if (it) requestPermission() else onChange(null) },
            modifier = Modifier.semantics { contentDescription = "Hatırlatıcı" }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(initialMinutes: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hatırlatma saati") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text("Tamam") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

private fun formatTime(minutes: Int): String = "%02d.%02d".format(minutes / 60, minutes % 60)
