package com.cemserdar.habittracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cemserdar.habittracker.data.DEFAULT_HABIT_ICON

/** [key] is stored in the database, so an existing key must not be renamed. */
class HabitIcon(val key: String, val name: String, val image: ImageVector)

val HabitIcons = listOf(
    HabitIcon(DEFAULT_HABIT_ICON, "Yıldız", Icons.Outlined.StarBorder),
    HabitIcon("water", "Su", Icons.Outlined.WaterDrop),
    HabitIcon("book", "Kitap", Icons.AutoMirrored.Outlined.MenuBook),
    HabitIcon("walk", "Yürüyüş", Icons.AutoMirrored.Outlined.DirectionsWalk),
    HabitIcon("sleep", "Uyku", Icons.Outlined.Bedtime),
    HabitIcon("health", "Sağlık", Icons.Outlined.FavoriteBorder),
    HabitIcon("sport", "Spor", Icons.Outlined.FitnessCenter)
)

fun habitIcon(key: String): HabitIcon = HabitIcons.find { it.key == key } ?: HabitIcons.first()

@Composable
fun HabitIconTile(icon: String, color: Color, size: Dp = 48.dp) {
    val dark = isSystemInDarkTheme()
    Box(
        modifier = Modifier
            .size(size)
            .background(if (dark) color else color.copy(alpha = 0.13f), RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = habitIcon(icon).image,
            contentDescription = null,
            tint = if (dark) Color.White else color,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}
