package com.kutirakushala.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KutiraColors = lightColorScheme(
    primary = Color(0xFF1B5E20),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF0E2E12),
    secondary = Color(0xFFEF6C00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE0B2),
    onSecondaryContainer = Color(0xFF3E1F00),
    background = Color(0xFFF4F7F3),
    onBackground = Color(0xFF1A1C19),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFFE7ECE5),
    onSurfaceVariant = Color(0xFF434942)
)

@Composable
fun KutiraKushalaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KutiraColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
