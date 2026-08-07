package com.infinity.MyVoiceApp.core.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors

/**
 * Slider that only persists its value on release (not while dragging) and snaps to [defaultValue]
 * when released within 4% of it, firing a light haptic tick — preserves the iOS 1.4.1 slider fix
 * (spec §12): avoids the value drifting away from a meaningful default by a hair's width.
 */
@Composable
fun SliderRow(
    value: Float,
    onValueSettled: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    defaultValue: Float,
    startIcon: ImageVector,
    endIcon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current
    val haptics = LocalHapticFeedback.current
    var sliderPosition by remember(value) { mutableFloatStateOf(value) }
    val snapThreshold = (valueRange.endInclusive - valueRange.start) * 0.04f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = startIcon, contentDescription = null, tint = colors.blueDark)
        Slider(
            value = sliderPosition,
            onValueChange = { sliderPosition = it },
            onValueChangeFinished = {
                val settled = if (kotlin.math.abs(sliderPosition - defaultValue) <= snapThreshold) {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    defaultValue
                } else {
                    sliderPosition
                }
                sliderPosition = settled
                onValueSettled(settled)
            },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                activeTrackColor = colors.orangeMain,
                inactiveTrackColor = colors.blueLight,
                thumbColor = colors.orangeMain,
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        Icon(imageVector = endIcon, contentDescription = null, tint = colors.blueDark)
    }
}
