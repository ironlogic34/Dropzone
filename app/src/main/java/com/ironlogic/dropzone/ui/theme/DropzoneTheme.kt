package com.ironlogic.dropzone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DropzoneColors = darkColorScheme(
    primary = Color(0xFF83D9FF),
    onPrimary = Color(0xFF002B3D),
    secondary = Color(0xFFB9A8FF),
    onSecondary = Color(0xFF25175B),
    tertiary = Color(0xFF8DE4C0),
    background = Color(0xFF090F1C),
    surface = Color(0xFF142035),
    surfaceVariant = Color(0xFF1D2B43),
    onBackground = Color(0xFFF0F5FF),
    onSurface = Color(0xFFF0F5FF),
    onSurfaceVariant = Color(0xFFB2C0D5),
    outline = Color(0xFF52627A)
)

@Composable
fun DropzoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DropzoneColors,
        content = content
    )
}
