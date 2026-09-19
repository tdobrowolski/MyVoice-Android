package com.infinity.MyVoiceApp.feature.main

import androidx.compose.animation.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.CardCornerShape
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType
import com.infinity.MyVoiceApp.core.ui.ActionButton
import com.infinity.MyVoiceApp.core.ui.ActionButtonTone
import com.infinity.MyVoiceApp.core.ui.ActionButtonType
import com.infinity.MyVoiceApp.core.ui.ImeToolbar
import com.infinity.MyVoiceApp.core.ui.SwipeableQuickPhraseRow
import com.infinity.MyVoiceApp.data.tts.TtsError
import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import com.infinity.MyVoiceApp.domain.model.VolumeLevel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDisplay: (String) -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalMyVoiceColors.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val networkErrorMessage = stringResource(R.string.tts_error_network)
    val genericErrorMessage = stringResource(R.string.tts_error_generic)
    val placeholderColor = remember { Animatable(colors.blueDark) }
    val clipboard = LocalClipboard.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var isTextFieldFocused by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.stopSpeaking()
    }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                MainEvent.SpeakToggled, MainEvent.PhraseSaved ->
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)

                MainEvent.EmptyTextRejected -> {
                    haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    placeholderColor.animateTo(
                        targetValue = colors.blueDark,
                        animationSpec = keyframes {
                            durationMillis = 900
                            colors.blueDark at 0 using EaseOutCubic
                            colors.orangeMain at 260 using EaseInOutCubic
                            colors.orangeMain at 440 using EaseInOutCubic
                            colors.blueDark at 900
                        },
                    )
                }

                is MainEvent.DisplayRequested -> {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onOpenDisplay(event.text)
                }

                is MainEvent.SpeechError -> {
                    val message = if (event.error == TtsError.NETWORK) networkErrorMessage else genericErrorMessage
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
                navigationIcon = {
                    IconButton(onClick = onOpenHelp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.a11y_open_help),
                            tint = colors.orangeMain,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.a11y_open_settings),
                            tint = colors.orangeMain,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                MainTextInput(
                    text = state.currentText,
                    onTextChanged = viewModel::onTextChanged,
                    placeholderColor = placeholderColor.value,
                    onFocusChanged = { isTextFieldFocused = it },
                )
                Spacer(Modifier.height(16.dp))
                ActionButtonsRow(
                    state = state,
                    onSpeakClick = viewModel::onSpeakClicked,
                    onDisplayClick = viewModel::onDisplayClicked,
                    onSaveClick = viewModel::onSaveClicked,
                )
                Spacer(Modifier.height(16.dp))
                QuickAccessSection(
                    phrases = state.phrases,
                    speakingPhraseId = (state.speakingTarget as? SpeakingTarget.Phrase)?.id,
                    onPhraseTap = viewModel::onPhraseTapped,
                    onPhraseEdit = viewModel::onPhraseEdit,
                    onPhraseRemove = viewModel::onPhraseRemove,
                )
            }
            AnimatedVisibility(visible = isTextFieldFocused && WindowInsets.isImeVisible) {
                ImeToolbar(
                    modifier = Modifier.imePadding(),
                    onPaste = {
                        scope.launch {
                            val pastedText = clipboard.getClipEntry()
                                ?.clipData
                                ?.getItemAt(0)
                                ?.text
                                ?.toString()
                                ?.trim()
                            if (pastedText.isNullOrEmpty()) {
                                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.onPasteText(pastedText)
                            }
                        }
                    },
                    onClear = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        viewModel.onClearText()
                    },
                    onHideKeyboard = { focusManager.clearFocus() },
                )
            }
        }
    }
}

@Composable
private fun MainTextInput(
    text: String,
    onTextChanged: (String) -> Unit,
    placeholderColor: Color,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current
    val phraseLabel = stringResource(R.string.a11y_phrase)
    val phraseHint = stringResource(R.string.a11y_tap_enter_phrase)

    CompositionLocalProvider(
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colors.orangeMain,
            backgroundColor = colors.orangeMain.copy(alpha = 0.4f),
        ),
    ) {
        TextField(
            value = text,
            onValueChange = onTextChanged,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp)
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .semantics {
                    contentDescription = phraseLabel
                    stateDescription = phraseHint
                },
            placeholder = {
                Text(
                    text = stringResource(R.string.main_placeholder),
                    style = MyVoiceType.bodyEmphasis,
                    color = placeholderColor,
                )
            },
            textStyle = MyVoiceType.bodyEmphasis.copy(color = colors.black),
            shape = CardCornerShape,
            colors = TextFieldDefaults.colors(
                cursorColor = colors.orangeMain,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = colors.white,
                unfocusedContainerColor = colors.white,
            ),
        )
    }
}

@Composable
private fun ActionButtonsRow(
    state: MainUiState,
    onSpeakClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSaveClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ActionButton(
            icon = speakIconFor(state.isSpeaking, state.systemVolumeLevel),
            label = stringResource(if (state.isSpeaking) R.string.action_stop else R.string.action_speak),
            type = ActionButtonType.SPEAK,
            tone = if (state.isSpeaking) ActionButtonTone.RED else ActionButtonTone.ORANGE,
            onClick = onSpeakClick,
            modifier = Modifier.weight(1f),
        )
        ActionButton(
            icon = Icons.Rounded.Fullscreen,
            label = stringResource(R.string.action_display),
            type = ActionButtonType.DISPLAY,
            tone = ActionButtonTone.ORANGE,
            onClick = onDisplayClick,
            modifier = Modifier.weight(1f),
        )
        ActionButton(
            icon = Icons.Rounded.AddComment,
            label = stringResource(R.string.action_save),
            type = ActionButtonType.SAVE,
            tone = ActionButtonTone.ORANGE,
            onClick = onSaveClick,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun speakIconFor(isSpeaking: Boolean, volume: VolumeLevel) = when {
    isSpeaking -> Icons.Rounded.Stop
    else -> when (volume) {
        VolumeLevel.NONE -> Icons.AutoMirrored.Rounded.VolumeOff
        VolumeLevel.LOW -> Icons.AutoMirrored.Rounded.VolumeMute
        VolumeLevel.MEDIUM -> Icons.AutoMirrored.Rounded.VolumeDown
        VolumeLevel.HIGH -> Icons.AutoMirrored.Rounded.VolumeUp
    }
}

@Composable
private fun QuickAccessSection(
    phrases: ImmutableList<QuickPhrase>,
    speakingPhraseId: String?,
    onPhraseTap: (QuickPhrase) -> Unit,
    onPhraseEdit: (QuickPhrase) -> Unit,
    onPhraseRemove: (QuickPhrase) -> Unit,
) {
    val colors = LocalMyVoiceColors.current
    Column {
        Text(
            text = stringResource(R.string.main_quick_access),
            style = MyVoiceType.screenTitle,
            color = colors.black,
        )
        Spacer(Modifier.height(8.dp))
        Crossfade(targetState = phrases.isEmpty(), label = "quickAccessCrossfade") { isEmpty ->
            if (isEmpty) {
                EmptyQuickAccessState()
            } else {
                QuickAccessList(
                    phrases = phrases,
                    speakingPhraseId = speakingPhraseId,
                    onTap = onPhraseTap,
                    onEdit = onPhraseEdit,
                    onRemove = onPhraseRemove,
                )
            }
        }
    }
}

@Composable
private fun EmptyQuickAccessState() {
    val colors = LocalMyVoiceColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.BookmarkBorder,
            contentDescription = null,
            tint = colors.blueDark,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.main_no_phrases_title),
            style = MyVoiceType.sectionHeader,
            color = colors.black,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.main_no_phrases_subtitle),
            style = MyVoiceType.subheadline,
            color = colors.blueDark,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun QuickAccessList(
    phrases: ImmutableList<QuickPhrase>,
    speakingPhraseId: String?,
    onTap: (QuickPhrase) -> Unit,
    onEdit: (QuickPhrase) -> Unit,
    onRemove: (QuickPhrase) -> Unit,
) {
    val colors = LocalMyVoiceColors.current
    Card(
        shape = CardCornerShape,
        colors = CardDefaults.cardColors(containerColor = colors.white),
    ) {
        Column {
            phrases.forEachIndexed { index, phrase ->
                SwipeableQuickPhraseRow(
                    phrase = phrase,
                    isSpeaking = phrase.id == speakingPhraseId,
                    showTip = phrases.size == 1 && index == 0,
                    onTap = { onTap(phrase) },
                    onEdit = { onEdit(phrase) },
                    onRemove = { onRemove(phrase) },
                )
                if (index != phrases.lastIndex) {
                    HorizontalDivider(color = colors.blueLight, thickness = 1.dp)
                }
            }
        }
    }
}
