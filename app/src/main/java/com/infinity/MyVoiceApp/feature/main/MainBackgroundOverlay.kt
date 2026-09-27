package com.infinity.MyVoiceApp.feature.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceTheme

private const val BottomGradientHeightFraction = 1f / 3f


@Composable
fun MainBackgroundOverlay(
    modifier: Modifier = Modifier,
    baseColor: Color = LocalMyVoiceColors.current.background,
    horizontalGradientColors: List<Color> = defaultHorizontalGradientColors(),
    bottomGradientColors: List<Color> = defaultBottomGradientColors(),
) {
    Box(modifier = modifier) {
        BaseLayer(baseColor)
        HorizontalGradientLayer(horizontalGradientColors)
        BottomGradientLayer(bottomGradientColors)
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
private fun BoxScope.BottomGradientLayer(colors: List<Color>) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .fillMaxHeight(BottomGradientHeightFraction)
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
