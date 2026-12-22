package com.cemserdar.habittracker.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

val Primary = Color(0xFF5B51E8)
val PrimaryLight = Color(0xFFA9A3FF)
val PrimarySoft = Color(0xFFECEBFE)
val PrimarySoftDark = Color(0xFF323057)
val Accent = Color(0xFF00C9A7)
val Streak = Color(0xFFB45309)
val StreakDark = Color(0xFFFFB454)

val Background = Color(0xFFF8F9FA)
val Surface = Color(0xFFFFFFFF)
val TextPrimary = Color(0xFF2D3142)
val TextSecondary = Color(0xFF5C6178)
val Outline = Color(0xFF858AA0)
val Divider = Color(0xFFDCDEE8)
val Track = Color(0xFFE4E5EE)

val BackgroundDark = Color(0xFF1A1A2E)
val SurfaceDark = Color(0xFF22223B)
val TextPrimaryDark = Color(0xFFF1F1F1)
val TextSecondaryDark = Color(0xFFB4B7C9)
val DividerDark = Color(0xFF41415E)
val TrackDark = Color(0xFF3A3A57)

class HabitColor(val name: String, val color: Color)

// Every color keeps at least 4.5:1 contrast with the white icons and text drawn on it.
val HabitColors = listOf(
    HabitColor("Yeşil", Color(0xFF1B8053)),
    HabitColor("Turkuaz", Color(0xFF0B7F86)),
    HabitColor("Mavi", Color(0xFF1B75BC)),
    HabitColor("Mor", Color(0xFF8A4FCB)),
    HabitColor("Pembe", Color(0xFFC4437A)),
    HabitColor("Kırmızı", Color(0xFFCB3E36)),
    HabitColor("Turuncu", Color(0xFFAD5E08))
)

// Habits saved before the palette changed still hold these values.
private val legacyHabitColors = mapOf(
    0xFFFF6B6B to Color(0xFFCB3E36),
    0xFF4ECDC4 to Color(0xFF0B7F86),
    0xFFFFD166 to Color(0xFFAD5E08),
    0xFF06D6A0 to Color(0xFF1B8053),
    0xFF118AB2 to Color(0xFF1B75BC),
    0xFFEF476F to Color(0xFFC4437A)
)

fun habitColor(stored: Long): Color = legacyHabitColors[stored and 0xFFFFFFFF] ?: Color(stored)

fun Color.toStored(): Long = toArgb().toLong()
