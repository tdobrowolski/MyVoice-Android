package com.infinity.MyVoiceApp.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private fun colorSchemeOf(colors: MyVoiceColors, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = colors.orangeMain,
        onPrimary = colors.white,
        error = colors.redMain,
        onError = colors.white,
        background = colors.background,
        onBackground = colors.black,
        surface = colors.white,
        onSurface = colors.black,
        surfaceVariant = colors.blueLight,
        onSurfaceVariant = colors.blueDark,
    )
} else {
    lightColorScheme(
        primary = colors.orangeMain,
        onPrimary = colors.white,
        error = colors.redMain,
        onError = colors.white,
        background = colors.background,
        onBackground = colors.black,
        surface = colors.white,
        onSurface = colors.black,
        surfaceVariant = colors.blueLight,
        onSurfaceVariant = colors.blueDark,
    )
}

@Composable
fun MyVoiceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val myVoiceColors = if (darkTheme) DarkMyVoiceColors else LightMyVoiceColors

    CompositionLocalProvider(LocalMyVoiceColors provides myVoiceColors) {
        MaterialTheme(
            colorScheme = colorSchemeOf(myVoiceColors, darkTheme),
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}
