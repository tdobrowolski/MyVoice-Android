package com.infinity.MyVoiceApp.core.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Brand palette, kept alongside Material 3's [androidx.compose.material3.ColorScheme]
 * rather than folded entirely into it — several MyVoice surfaces (action button tints,
 * quick-phrase row icon wells) need both a "light" and "main" shade of the same hue,
 * which M3's scheme doesn't model 1:1.
 */
data class MyVoiceColors(
    val background: Color,
    val black: Color,
    val white: Color,
    val blueLight: Color,
    val blueDark: Color,
    val orangeLight: Color,
    val orangeMain: Color,
    val redLight: Color,
    val redMain: Color,
)

val LightMyVoiceColors = MyVoiceColors(
    background = Color(0xFFEEF4F6),
    black = Color(0xFF17171E),
    white = Color(0xFFFFFFFF),
    blueLight = Color(0xFFEEF4F6),
    blueDark = Color(0xFF889DAC),
    orangeLight = Color(0xFFFFDCC8),
    orangeMain = Color(0xFFFF792E),
    redLight = Color(0xFFFFC9C3),
    redMain = Color(0xFFFB422F),
)

val DarkMyVoiceColors = MyVoiceColors(
    background = Color(0xFF000000),
    black = Color(0xFFFFFFFF),
    white = Color(0xFF121219),
    blueLight = Color(0xFF22222D),
    blueDark = Color(0xFF8498A6),
    orangeLight = Color(0xFF41251D),
    orangeMain = Color(0xFFFF7121),
    redLight = Color(0xFF4D1E1E),
    redMain = Color(0xFFFD3C28),
)

val LocalMyVoiceColors = staticCompositionLocalOf { LightMyVoiceColors }
