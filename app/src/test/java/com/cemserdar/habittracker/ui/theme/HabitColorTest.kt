package com.cemserdar.habittracker.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitColorTest {

    @Test
    fun `colors saved by earlier versions map to the current palette`() {
        val previous = listOf(0xFFFF6B6B, 0xFF4ECDC4, 0xFFFFD166, 0xFF06D6A0, 0xFF118AB2, 0xFFEF476F)
        val palette = HabitColors.map { it.color }

        previous.forEach { assertTrue(habitColor(Color(it).toStored()) in palette) }
    }

    @Test
    fun `current colors survive saving and keep white readable`() {
        HabitColors.forEach {
            assertEquals(it.color, habitColor(it.color.toStored()))
            assertTrue(it.name, 1.05f / (it.color.luminance() + 0.05f) >= 4.5f)
        }
    }
}
