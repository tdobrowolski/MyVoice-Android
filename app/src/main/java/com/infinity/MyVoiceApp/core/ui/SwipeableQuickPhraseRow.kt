package com.infinity.MyVoiceApp.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class SwipeAnchor { Settled, Revealed }

private val ActionButtonSize = 56.dp
private val ActionButtonGap = 8.dp
private val ActionsEndPadding = 8.dp

/** Wraps [QuickPhraseRow] with a swipe-left reveal of Edit (orange) and Remove (red) actions. */
@Composable
fun SwipeableQuickPhraseRow(
    phrase: QuickPhrase,
    isSpeaking: Boolean,
    showTip: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val editLabel = stringResource(R.string.main_edit)
    val removeLabel = stringResource(R.string.action_remove)

    val revealWidthPx = with(density) { (ActionButtonSize * 2 + ActionButtonGap + ActionsEndPadding).toPx() }
    val anchors = remember(revealWidthPx) {
        DraggableAnchors {
            SwipeAnchor.Settled at 0f
            SwipeAnchor.Revealed at -revealWidthPx
        }
    }
    val dragState = remember { AnchoredDraggableState(initialValue = SwipeAnchor.Settled) }
    dragState.updateAnchors(anchors)

    Box(
        modifier = modifier.anchoredDraggable(state = dragState, orientation = Orientation.Horizontal),
    ) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(end = ActionsEndPadding),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SwipeActionButton(
                icon = Icons.Rounded.Edit,
                contentDescription = editLabel,
                containerColor = colors.orangeMain,
                onClick = {
                    onEdit()
                    scope.launch { dragState.animateTo(SwipeAnchor.Settled) }
                },
            )
            Box(modifier = Modifier.size(ActionButtonGap))
            SwipeActionButton(
                icon = Icons.Rounded.Delete,
                contentDescription = removeLabel,
                containerColor = colors.redMain,
                onClick = onRemove,
            )
        }
        QuickPhraseRow(
            phrase = phrase,
            isSpeaking = isSpeaking,
            showTip = showTip,
            onTap = onTap,
            modifier = Modifier
                .offset { IntOffset(dragState.requireOffset().roundToInt(), 0) }
                .background(colors.white),
        )
    }
}

@Composable
private fun SwipeActionButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(ActionButtonSize)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick, role = Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = Color.White)
    }
}
