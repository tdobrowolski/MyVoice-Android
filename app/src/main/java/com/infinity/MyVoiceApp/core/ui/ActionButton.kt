package com.infinity.MyVoiceApp.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType

enum class ActionButtonTone { ORANGE, RED }

/** Per-action icon badge sizing — tweak these to nudge each button's optical alignment. */
enum class ActionButtonType(
    val badgeSize: DpSize,
    val iconSize: Dp,
) {
    SPEAK(badgeSize = DpSize(54.dp, 54.dp), iconSize = 32.dp),
    DISPLAY(badgeSize = DpSize(58.dp, 58.dp), iconSize = 34.dp),
    SAVE(badgeSize = DpSize(58.dp, 58.dp), iconSize = 30.dp),
}

/** [RoundedPolygon.toShape] is `@Composable` (it `remember`s the path), so the badge shape is resolved here. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActionButtonType.badgeShape(): Shape = when (this) {
    ActionButtonType.SPEAK -> CircleShape
    ActionButtonType.DISPLAY -> MaterialShapes.Pill.toShape()
    ActionButtonType.SAVE -> MaterialShapes.Slanted.toShape()
}

/** Speak / Display / Save buttons on the Main screen — differ in badge shape/size (by [type]), tone, icon, and label. */
@Composable
fun ActionButton(
    icon: ImageVector,
    label: String,
    type: ActionButtonType,
    tone: ActionButtonTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = label,
    stateDescription: String? = null,
) {
    val colors = LocalMyVoiceColors.current
    val (tintBg, tintFg) = when (tone) {
        ActionButtonTone.ORANGE -> colors.orangeLight to colors.orangeMain
        ActionButtonTone.RED -> colors.redLight to colors.redMain
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "actionButtonScale",
    )

    Card(
        onClick = onClick,
        modifier = modifier
            .scale(scale)
            .semantics {
                this.contentDescription = contentDescription
                stateDescription?.let { this.stateDescription = it }
                role = Role.Button
            },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.white),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(type.badgeSize)
                    .background(tintBg, type.badgeShape()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tintFg,
                    modifier = Modifier.size(type.iconSize),
                )
            }
            Text(
                text = label,
                style = MyVoiceType.buttonLabel,
                color = colors.black,
                textAlign = TextAlign.Center,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 11.sp,
                    maxFontSize = MyVoiceType.buttonLabel.fontSize,
                    stepSize = 0.5.sp,
                ),
                modifier = Modifier.padding(start = 8.dp, top = 10.dp, end = 8.dp),
            )
        }
    }
}
