package com.infinity.MyVoiceApp.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType
import com.infinity.MyVoiceApp.domain.model.QuickPhrase

@Composable
fun QuickPhraseRow(
    phrase: QuickPhrase,
    isSpeaking: Boolean,
    showTip: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val colors = LocalMyVoiceColors.current
    val iconBg = if (isSpeaking) colors.orangeLight else colors.blueLight
    val iconFg = if (isSpeaking) colors.orangeMain else colors.blueDark
    val sayOutLoud = stringResource(R.string.a11y_say_out_loud)
    val speakingState = stringResource(R.string.a11y_state_speaking)
    val editLabel = stringResource(R.string.main_edit)
    val removeLabel = stringResource(R.string.action_remove)

    val a11yActions = buildList {
        onEdit?.let { add(CustomAccessibilityAction(editLabel) { it(); true }) }
        onRemove?.let { add(CustomAccessibilityAction(removeLabel) { it(); true }) }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = sayOutLoud, onClick = onTap)
            .clearAndSetSemantics {
                contentDescription = phrase.text
                if (isSpeaking) stateDescription = speakingState
                role = Role.Button
                if (a11yActions.isNotEmpty()) customActions = a11yActions
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = phrase.text,
                style = MyVoiceType.subheadlineSemiBold,
                color = colors.black
            )
            if (showTip) {
                Text(
                    text = stringResource(R.string.main_tip_select_text),
                    style = MyVoiceType.subheadline,
                    color = colors.blueDark,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, tint = iconFg, modifier = Modifier.size(24.dp))
        }
    }
}
