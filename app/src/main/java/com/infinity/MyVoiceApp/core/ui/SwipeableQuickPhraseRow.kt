package com.infinity.MyVoiceApp.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.ui.icons.DeleteSweep
import com.infinity.MyVoiceApp.core.ui.icons.MyVoiceIcons
import com.infinity.MyVoiceApp.domain.model.QuickPhrase

/**
 * Wraps [QuickPhraseRow] in a Material 3 [SwipeToDismissBox]:
 *  - Swipe right (StartToEnd) → Edit; the row snaps back after firing.
 *  - Swipe left  (EndToStart) → Remove; the row is dismissed and the list removes it.
 *
 * Per-key state is provided by [rememberSwipeToDismissBoxState] inside a LazyColumn item, so the
 * revealed state stays attached to the phrase — not to the list slot — even when items are removed.
 */
@Composable
fun SwipeablePhraseItem(
    phrase: QuickPhrase,
    isSpeaking: Boolean,
    showTip: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onEdit()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onRemove()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            SwipeActionBackground(
                direction = dismissState.dismissDirection,
                editColor = colors.orangeMain,
                removeColor = colors.redMain,
            )
        },
    ) {
        QuickPhraseRow(
            phrase = phrase,
            isSpeaking = isSpeaking,
            showTip = showTip,
            onTap = onTap,
            onEdit = onEdit,
            onRemove = onRemove,
            modifier = Modifier.background(colors.white),
        )
    }
}

@Composable
private fun SwipeActionBackground(
    direction: SwipeToDismissBoxValue,
    editColor: Color,
    removeColor: Color,
) {
    val backgroundColor = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> editColor
        SwipeToDismissBoxValue.EndToStart -> removeColor
        SwipeToDismissBoxValue.Settled -> Color.Transparent
    }
    val alignment = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        SwipeToDismissBoxValue.Settled -> Alignment.Center
    }
    val icon = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> Icons.Rounded.Edit
        SwipeToDismissBoxValue.EndToStart -> MyVoiceIcons.DeleteSweep
        SwipeToDismissBoxValue.Settled -> null
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(horizontal = 20.dp),
        contentAlignment = alignment,
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White)
        }
    }
}
