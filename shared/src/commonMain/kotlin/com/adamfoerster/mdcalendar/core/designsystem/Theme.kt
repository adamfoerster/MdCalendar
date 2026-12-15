package com.adamfoerster.mdcalendar.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Primary = Color(0xFF1B6B93)
private val PrimaryDark = Color(0xFF7FC4E8)
private val Accent = Color(0xFFF2A541)

private val LightScheme = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE8F3),
    onPrimaryContainer = Color(0xFF0B3B52),
    secondary = Accent,
    onSecondary = Color.White,
    surface = Color(0xFFFDFDFE),
    background = Color(0xFFF7F9FB),
)

private val DarkScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = Color(0xFF0B3B52),
    primaryContainer = Color(0xFF16455E),
    onPrimaryContainer = Color(0xFFCFE8F3),
    secondary = Accent,
    onSecondary = Color(0xFF3A2B00),
)

@Composable
fun MdCalendarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content,
    )
}