package com.example.foldisland.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val IslandColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF04121C),
    secondary = Color(0xFF818CF8),
    background = Color(0xFF0C0F17),
    onBackground = Color(0xFFF3F6FC),
    surface = Color(0xFF151A26),
    onSurface = Color(0xFFF3F6FC),
    surfaceVariant = Color(0xFF1D2434),
    onSurfaceVariant = Color(0xFF8B95AB),
)

@Composable
fun FoldIslandTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IslandColors,
        typography = Typography(),
        content = content,
    )
}
