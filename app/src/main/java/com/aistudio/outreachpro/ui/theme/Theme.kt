package com.aistudio.outreachpro.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Green80 = Color(0xFF00C853)
private val Green40 = Color(0xFF007B33)
private val GreenContainer = Color(0xFFB9F6CA)

private val LightColorScheme = lightColorScheme(
    primary = Green40,
    onPrimary = Color.White,
    primaryContainer = GreenContainer,
    onPrimaryContainer = Color(0xFF002111),
    secondary = Color(0xFF52634F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5E8CF),
    background = Color(0xFFF8FDF7),
    surface = Color.White,
    onBackground = Color(0xFF191D18),
    onSurface = Color(0xFF191D18),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF71796E)
)

@Composable
fun AIOutreachProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography(),
        content = content
    )
}
