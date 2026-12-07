package com.smarttasbeeh.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val Light = lightColorScheme(
    primary = Color(0xFF0F5C4A), onPrimary = Color.White,
    primaryContainer = Color(0xFFD6ECE4), secondary = Color(0xFF9A7B2F), background = Color(0xFFFAF7F0)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF7ED3BA), onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF0F4C3E), secondary = Color(0xFFE0C275)
)

@Composable
fun TasbeehTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
    }
}
