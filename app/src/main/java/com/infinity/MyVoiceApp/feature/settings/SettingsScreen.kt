package com.infinity.MyVoiceApp.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType
import com.infinity.MyVoiceApp.core.ui.SecondaryScreenTopBar
import com.infinity.MyVoiceApp.core.ui.SliderRow
import com.infinity.MyVoiceApp.core.ui.sectionShape
import com.infinity.MyVoiceApp.core.ui.voiceLabel

private const val RATE_MIN = 0.0f
private const val RATE_MAX = 2.0f
private const val RATE_DEFAULT = 1.0f
private const val PITCH_MIN = 0.0f
private const val PITCH_MAX = 2.0f
private const val PITCH_DEFAULT = 1.0f

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenVoicePicker: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCantOpenStoreDialog by rememberSaveable { mutableStateOf(false) }
    var showNoMailDialog by rememberSaveable { mutableStateOf(false) }
    var showNoBrowserDialog by rememberSaveable { mutableStateOf(false) }
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
    val screenTitle = stringResource(R.string.nav_title_settings)
    val rateLabel = stringResource(R.string.settings_section_rate)
    val pitchLabel = stringResource(R.string.settings_section_pitch)

    Scaffold(
        modifier = Modifier.semantics { paneTitle = screenTitle },
        topBar = {
            SecondaryScreenTopBar(
                title = screenTitle,
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(top = 0.dp, bottom = 16.dp),
        ) {
            SettingsSection(
                title = stringResource(R.string.settings_section_speech),
                footer = stringResource(R.string.settings_footer_speech),
            ) {
                val voice = state.selectedVoice
                SettingsRow(
                    title = stringResource(R.string.settings_row_speech_voice),
                    subtitle = if (voice != null) {
                        "${voice.languageDisplay} - ${voiceLabel(voice)}"
                    } else {
                        stringResource(R.string.settings_default_voice)
                    },
                    shape = sectionShape(0, 1),
                    onClick = onOpenVoicePicker,
                )
            }

            SettingsSection(
                title = rateLabel,
                footer = stringResource(R.string.settings_footer_rate),
            ) {
                SliderRow(
                    value = state.rate,
                    label = rateLabel,
                    onValueSettled = viewModel::onRateChanged,
                    valueRange = RATE_MIN..RATE_MAX,
                    defaultValue = RATE_DEFAULT,
                    startIcon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    endIcon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    shape = sectionShape(0, 1),
                )
            }

            SettingsSection(
                title = pitchLabel,
                footer = stringResource(R.string.settings_footer_pitch),
            ) {
                SliderRow(
                    value = state.pitch,
                    label = pitchLabel,
                    onValueSettled = viewModel::onPitchChanged,
                    valueRange = PITCH_MIN..PITCH_MAX,
                    defaultValue = PITCH_DEFAULT,
                    startIcon = Icons.Rounded.RemoveCircle,
                    endIcon = Icons.Rounded.AddCircle,
                    shape = sectionShape(0, 1),
                )
            }

            SettingsSection(
                title = stringResource(R.string.settings_section_other),
                footer = stringResource(R.string.settings_footer_version, state.versionName),
            ) {
                SettingsRow(
                    title = stringResource(R.string.settings_row_rate_this_app),
                    shape = sectionShape(0, 3),
                    onClick = {
                        openPlayStore(context = context, onFailure = { showCantOpenStoreDialog = true })
                    },
                )
                SettingsRow(
                    title = stringResource(R.string.settings_row_send_feedback),
                    shape = sectionShape(1, 3),
                    onClick = {
                        sendFeedback(
                            context = context,
                            versionName = state.versionName,
                            onFailure = { showNoMailDialog = true },
                        )
                    },
                )
                SettingsRow(
                    title = stringResource(R.string.settings_row_privacy_policy),
                    shape = sectionShape(2, 3),
                    onClick = {
                        openWebPage(
                            context = context,
                            url = privacyPolicyUrl,
                            onFailure = { showNoBrowserDialog = true },
                        )
                    },
                )
            }
        }
    }

    if (showCantOpenStoreDialog) {
        InfoDialog(
            title = stringResource(R.string.rate_cant_open_store_title),
            body = stringResource(R.string.rate_cant_open_store_body),
            onDismiss = { showCantOpenStoreDialog = false },
        )
    }
    if (showNoMailDialog) {
        InfoDialog(
            title = stringResource(R.string.feedback_no_mail_title),
            body = stringResource(R.string.feedback_no_mail_body),
            onDismiss = { showNoMailDialog = false },
        )
    }
    if (showNoBrowserDialog) {
        InfoDialog(
            title = stringResource(R.string.privacy_no_browser_title),
            body = stringResource(R.string.privacy_no_browser_body),
            onDismiss = { showNoBrowserDialog = false },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    footer: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalMyVoiceColors.current
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Text(
            text = title,
            style = MyVoiceType.footnote,
            color = colors.blueDark,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { heading() },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            content()
        }
        Text(
            text = footer,
            style = MyVoiceType.caption,
            color = colors.blueDark,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp),
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    val colors = LocalMyVoiceColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.white)
            .semantics(mergeDescendants = true) {}
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .defaultMinSize(minHeight = 24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title, style = MyVoiceType.body, color = colors.black)
        if (subtitle != null) {
            Text(text = subtitle, style = MyVoiceType.bodySecondary, color = colors.blueDark)
        }
    }
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_ok))
            }
        },
        title = { Text(title) },
        text = { Text(body) },
    )
}

private fun openPlayStore(context: Context, onFailure: () -> Unit) {
    // Debug builds carry a ".debug" suffix; the listing only exists for the published ID.
    val playId = context.packageName.removeSuffix(".debug")
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$playId"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onFailure()
    }
}

private fun openWebPage(context: Context, url: String, onFailure: () -> Unit) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE),
        )
    } catch (_: ActivityNotFoundException) {
        onFailure()
    }
}

private fun sendFeedback(context: Context, versionName: String, onFailure: () -> Unit) {
    val subject = context.getString(
        R.string.feedback_subject,
        versionName,
        deviceName(),
        Build.VERSION.RELEASE,
    )
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf("infinity.tobiasz.dobrowolski@gmail.com"))
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onFailure()
    }
}

// Some vendors (e.g. Google: "Pixel 8") already prefix the model with the brand, others
// (e.g. Samsung: "SM-S918B") don't — avoid "Google Google Pixel 8" in the former case.
private fun deviceName(): String {
    val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.titlecase() }
    val model = Build.MODEL
    return if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
}
