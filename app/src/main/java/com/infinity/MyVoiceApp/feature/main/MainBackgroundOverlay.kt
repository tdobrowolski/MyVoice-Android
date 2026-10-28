package com.infinity.MyVoiceApp.feature.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceTheme

// Fixed rather than a fraction of the overlay: the overlay shrinks while the main list scrolls, and a
// proportional fade would get squeezed into a hard-looking line under the top bar.
val MainBackgroundFadeHeight = 128.dp

@Composable
fun MainBackgroundOverlay(
    modifier: Modifier = Modifier,
    baseColor: Color = LocalMyVoiceColors.current.background,
    horizontalGradientColors: List<Color> = defaultHorizontalGradientColors(),
    bottomGradientColors: List<Color> = defaultBottomGradientColors(),
    fadeHeight: Dp = MainBackgroundFadeHeight,
) {
    Box(modifier = modifier) {
        BaseLayer(baseColor)
        HorizontalGradientLayer(horizontalGradientColors)
        BottomGradientLayer(bottomGradientColors, fadeHeight)
    }
}

@Composable
private fun BoxScope.BaseLayer(color: Color) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(color),
    )
}

@Composable
private fun BoxScope.HorizontalGradientLayer(colors: List<Color>) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .alpha(0.2f)
            .background(Brush.horizontalGradient(colors)),
        )
}

@Composable
private fun BoxScope.BottomGradientLayer(colors: List<Color>, height: Dp) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(height)
            .background(Brush.verticalGradient(colors)),
    )
}

@Composable
private fun defaultHorizontalGradientColors(): List<Color> {
    val colors = LocalMyVoiceColors.current
    return listOf(colors.orangeLight, colors.orangeMain)
}

@Composable
private fun defaultBottomGradientColors(): List<Color> {
    val background = LocalMyVoiceColors.current.background
    return listOf(background.copy(alpha = 0f), background)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun MainBackgroundOverlayPreview() {
    MyVoiceTheme(darkTheme = false) {
        MainBackgroundOverlay(modifier = Modifier.fillMaxSize())
    }
}
