package com.infinity.MyVoiceApp.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors

/** Toolbar docked above the software keyboard while the main text field is focused (spec §6.1.1). */
@Composable
fun ImeToolbar(
    onPaste: () -> Unit,
    onClear: () -> Unit,
    onHideKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current
    val clearA11yLabel = stringResource(R.string.ime_clear_a11y)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(colors.white)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPaste) {
            Icon(
                imageVector = Icons.Rounded.ContentPaste,
                contentDescription = stringResource(R.string.ime_paste),
                tint = colors.orangeMain,
            )
        }
        TextButton(
            onClick = onClear,
            modifier = Modifier.semantics { contentDescription = clearA11yLabel },
        ) {
            Text(text = stringResource(R.string.ime_clear), color = colors.redMain, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onHideKeyboard) {
            Icon(
                imageVector = Icons.Rounded.KeyboardHide,
                contentDescription = stringResource(R.string.ime_hide_keyboard),
                tint = colors.orangeMain,
            )
        }
    }
}
