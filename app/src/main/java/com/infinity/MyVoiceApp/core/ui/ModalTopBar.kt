package com.infinity.MyVoiceApp.core.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.infinity.MyVoiceApp.R

/** Shared top bar for modal screens (Settings, Voice picker, Help): title + trailing dismiss action. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModalTopBar(title: String, onDismiss: () -> Unit) {
    TopAppBar(
        title = { Text(text = title, style = MaterialTheme.typography.titleSmall) },
        actions = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_done),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}
