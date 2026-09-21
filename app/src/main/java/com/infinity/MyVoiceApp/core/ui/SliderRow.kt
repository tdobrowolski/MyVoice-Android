package com.infinity.MyVoiceApp.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors

private const val SNAP_TOLERANCE = 0.04f

/**
 * Bipolar slider — the active track fills from the range midpoint (M3 [SliderDefaults.CenteredTrack])
 * when [defaultValue] sits at that midpoint, and releasing within 4% of [defaultValue] snaps and
 * haptic-ticks. Preserves the iOS 1.4.1 slider fix (spec §12): stops the value drifting off a
 * meaningful default by a hair's width.
 */
@Composable
fun SliderRow(
    value: Float,
    onValueSettled: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    defaultValue: Float,
    startIcon: ImageVector,
    endIcon: ImageVector,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current
    val haptics = LocalHapticFeedback.current
    val snapWindow = (valueRange.endInclusive - valueRange.start) * SNAP_TOLERANCE
    val snapRange = (defaultValue - snapWindow)..(defaultValue + snapWindow)
    val isCentered = defaultValue == (valueRange.start + valueRange.endInclusive) / 2f

    val sliderState = remember(value, valueRange) {
        SliderState(value = value, valueRange = valueRange)
    }
    sliderState.onValueChangeFinished = {
        val settled = if (sliderState.value in snapRange) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            defaultValue
        } else {
            sliderState.value
        }
        sliderState.value = settled
        onValueSettled(settled)
    }

    val sliderColors = SliderDefaults.colors(
        activeTrackColor = colors.orangeMain,
        inactiveTrackColor = colors.blueLight,
        thumbColor = colors.orangeMain,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.white)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = startIcon, contentDescription = null, tint = colors.blueDark)
        Slider(
            state = sliderState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            colors = sliderColors,
            track = { state ->
                if (isCentered) {
                    SliderDefaults.CenteredTrack(sliderState = state, colors = sliderColors)
                } else {
                    SliderDefaults.Track(sliderState = state, colors = sliderColors)
                }
            },
        )
        Icon(imageVector = endIcon, contentDescription = null, tint = colors.blueDark)
    }
}
