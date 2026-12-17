package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.NoteColor

@Composable
fun noteTintColor(
    noteColor: NoteColor,
    darkTheme: Boolean = MaterialTheme.colorScheme.background.luminanceIsDark()
): Color {
    return if (darkTheme) {
        when (noteColor) {
            NoteColor.DEFAULT -> MaterialTheme.colorScheme.surface
            NoteColor.SAGE -> Color(0xFF1D2E29)
            NoteColor.SAND -> Color(0xFF2D271E)
            NoteColor.APRICOT -> Color(0xFF33231C)
            NoteColor.MIST -> Color(0xFF1E2B33)
            NoteColor.LAVENDER -> Color(0xFF2B2333)
        }
    } else {
        when (noteColor) {
            NoteColor.DEFAULT -> MaterialTheme.colorScheme.surface
            NoteColor.SAGE -> Color(0xFFE4F2EC)
            NoteColor.SAND -> Color(0xFFF6EFE0)
            NoteColor.APRICOT -> Color(0xFFFBEDE2)
            NoteColor.MIST -> Color(0xFFE6EFF6)
            NoteColor.LAVENDER -> Color(0xFFF0EBF6)
        }
    }
}

private fun Color.luminanceIsDark(): Boolean {
    val luma = 0.2126f * red + 0.7152f * green + 0.0722f * blue
    return luma < 0.5f
}
