package com.infinity.MyVoiceApp.feature.main

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import com.infinity.MyVoiceApp.core.ui.SwipeablePhraseItem
import com.infinity.MyVoiceApp.core.ui.openTtsSettings
import com.infinity.MyVoiceApp.core.ui.icons.AddComment
import com.infinity.MyVoiceApp.core.ui.icons.ExpandContent
import com.infinity.MyVoiceApp.core.ui.icons.MyVoiceIcons
import com.infinity.MyVoiceApp.core.ui.icons.Settings
import com.infinity.MyVoiceApp.data.tts.TtsError
import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import com.infinity.MyVoiceApp.domain.model.VolumeLevel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoicePicker: () -> Unit,
    onOpenDisplay: (String) -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalMyVoiceColors.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val networkErrorMessage = stringResource(R.string.tts_error_network)
    val notInstalledErrorMessage = stringResource(R.string.tts_error_not_installed)
    val unavailableErrorMessage = stringResource(R.string.tts_error_unavailable)
    val offlineErrorMessage = stringResource(R.string.tts_error_unavailable_offline)
    val voiceDownloadingErrorMessage = stringResource(R.string.tts_error_voice_downloading)
    val genericErrorMessage = stringResource(R.string.tts_error_generic)
    val downloadActionLabel = stringResource(R.string.tts_error_action_download)
    val changeVoiceActionLabel = stringResource(R.string.tts_error_action_change_voice)
    val screenTitle = stringResource(R.string.app_name)
    val placeholderColor = remember { Animatable(colors.blueDark) }
    var actionButtonsCenterY by remember { mutableFloatStateOf(0f) }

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

                // Launched: showSnackbar suspends until dismissed, which would hold up later events.
                is MainEvent.SpeechError -> launch {
                    val message = when (event.error) {
                        TtsError.NETWORK -> networkErrorMessage
                        TtsError.NOT_INSTALLED -> notInstalledErrorMessage
                        TtsError.ENGINE_UNAVAILABLE -> unavailableErrorMessage
                        TtsError.UNAVAILABLE_OFFLINE -> offlineErrorMessage
                        TtsError.VOICE_DOWNLOADING -> voiceDownloadingErrorMessage
                        TtsError.SYNTHESIS, TtsError.OTHER -> genericErrorMessage
                    }
                    val actionLabel = when (event.error) {
                        TtsError.NOT_INSTALLED -> downloadActionLabel
                        TtsError.UNAVAILABLE_OFFLINE -> changeVoiceActionLabel
                        else -> null
                    }
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = actionLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        if (event.error == TtsError.UNAVAILABLE_OFFLINE) {
                            onOpenVoicePicker()
                        } else {
                            openTtsSettings(context, viewModel.ttsEnginePackage)
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .semantics { paneTitle = screenTitle },
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = screenTitle,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() },
                        )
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
                                imageVector = MyVoiceIcons.Settings,
                                contentDescription = stringResource(R.string.a11y_open_settings),
                                tint = colors.orangeMain,
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            ActionButtonsAnchoredOverlay(
                bottomY = { actionButtonsCenterY },
                minHeight = innerPadding.calculateTopPadding() + MainBackgroundFadeHeight,
            )
            MainContentList(
                state = state,
                onTextChanged = viewModel::onTextChanged,
                placeholderColor = placeholderColor.value,
                onSpeakClick = viewModel::onSpeakClicked,
                onDisplayClick = viewModel::onDisplayClicked,
                onSaveClick = viewModel::onSaveClicked,
                onPhraseTap = viewModel::onPhraseTapped,
                onPhraseEdit = viewModel::onPhraseEdit,
                onPhraseRemove = viewModel::onPhraseRemove,
                onActionButtonsCenterChanged = { actionButtonsCenterY = it },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
            )
        }
    }
}

/**
 * Reads [bottomY] in its own scope so scrolling recomposes only the overlay, not the whole screen.
 * [minHeight] keeps the top bar's backdrop and its fade intact once the buttons scroll under it.
 */
@Composable
private fun ActionButtonsAnchoredOverlay(bottomY: () -> Float, minHeight: Dp) {
    val height = maxOf(with(LocalDensity.current) { bottomY().toDp() }, minHeight)
    MainBackgroundOverlay(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
    )
}

@Composable
private fun MainContentList(
    state: MainUiState,
    onTextChanged: (String) -> Unit,
    placeholderColor: Color,
    onSpeakClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSaveClick: () -> Unit,
    onPhraseTap: (QuickPhrase) -> Unit,
    onPhraseEdit: (QuickPhrase) -> Unit,
    onPhraseRemove: (QuickPhrase) -> Unit,
    onActionButtonsCenterChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current
    val phrases = state.phrases
    val speakingPhraseId = (state.speakingTarget as? SpeakingTarget.Phrase)?.id

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 16.dp),
    ) {
        item(key = "text_input") {
            MainTextInput(
                text = state.currentText,
                onTextChanged = onTextChanged,
                placeholderColor = placeholderColor,
            )
            Spacer(Modifier.height(12.dp))
        }
        item(key = "actions") {
            ActionButtonsRow(
                state = state,
                onSpeakClick = onSpeakClick,
                onDisplayClick = onDisplayClick,
                onSaveClick = onSaveClick,
                onVerticalCenterChanged = onActionButtonsCenterChanged,
            )
            Spacer(Modifier.height(16.dp))
        }
        item(key = "quick_access_title") {
            Text(
                text = stringResource(R.string.main_quick_access),
                style = MyVoiceType.screenTitle,
                color = colors.black,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
        }

        if (phrases == null) return@LazyColumn

        if (phrases.isEmpty()) {
            item(key = "empty_state") {
                EmptyQuickAccessState(modifier = Modifier.animateItem())
            }
        } else {
            itemsIndexed(
                items = phrases,
                key = { _, phrase -> phrase.id },
            ) { index, phrase ->
                val isFirst = index == 0
                val isLast = index == phrases.lastIndex
                Surface(
                    modifier = Modifier.animateItem(),
                    shape = groupedItemShape(isFirst = isFirst, isLast = isLast),
                    color = colors.white,
                ) {
                    Column {
                        SwipeablePhraseItem(
                            phrase = phrase,
                            isSpeaking = phrase.id == speakingPhraseId,
                            showTip = phrases.size == 1 && isFirst,
                            onTap = { onPhraseTap(phrase) },
                            onEdit = { onPhraseEdit(phrase) },
                            onRemove = { onPhraseRemove(phrase) },
                        )
                        if (!isLast) {
                            HorizontalDivider(color = colors.blueLight, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }
}

private fun groupedItemShape(isFirst: Boolean, isLast: Boolean): Shape {
    val radius = 16.dp
    val zero = 0.dp
    return when {
        isFirst && isLast -> CardCornerShape
        isFirst -> RoundedCornerShape(topStart = radius, topEnd = radius, bottomStart = zero, bottomEnd = zero)
        isLast -> RoundedCornerShape(topStart = zero, topEnd = zero, bottomStart = radius, bottomEnd = radius)
        else -> RectangleShape
    }
}

@Composable
private fun MainTextInput(
    text: String,
    onTextChanged: (String) -> Unit,
    placeholderColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMyVoiceColors.current

    CompositionLocalProvider(
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = colors.orangeMain,
            backgroundColor = colors.orangeMain.copy(alpha = 0.4f),
        ),
    ) {
        TextField(
            value = text,
            onValueChange = onTextChanged,
            // No contentDescription here: on a text field it replaces the placeholder as TalkBack's
            // hint and turns off reading the typed text by line.
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.main_placeholder),
                    style = MyVoiceType.bodyEmphasis,
                    color = placeholderColor,
                )
            },
            textStyle = MyVoiceType.bodyEmphasis.copy(color = colors.black),
            // Every keystroke saved matters to someone typing with a switch, head pointer or tremor.
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(24.dp),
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
    onVerticalCenterChanged: (Float) -> Unit,
) {
    // The LazyColumn stops laying out this row once it scrolls away, so clear the anchor instead of leaving it stale.
    DisposableEffect(Unit) {
        onDispose { onVerticalCenterChanged(0f) }
    }

    // IntrinsicSize.Min + fillMaxHeight makes every button match the tallest one (e.g. a wrapped label).
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .onGloballyPositioned { coordinates ->
                onVerticalCenterChanged(coordinates.positionInRoot().y + coordinates.size.height / 2f)
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ActionButton(
            icon = speakIconFor(state.isSpeaking, state.systemVolumeLevel),
            label = stringResource(if (state.isSpeaking) R.string.action_stop else R.string.action_speak),
            // The muted-speaker icon is the only cue that nothing will be heard; TalkBack itself plays
            // on the accessibility stream, so its user can't tell media volume is off.
            stateDescription = if (!state.isSpeaking && state.systemVolumeLevel == VolumeLevel.NONE) {
                stringResource(R.string.a11y_speak_volume_off)
            } else {
                null
            },
            type = ActionButtonType.SPEAK,
            tone = if (state.isSpeaking) ActionButtonTone.RED else ActionButtonTone.ORANGE,
            onClick = onSpeakClick,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        ActionButton(
            icon = MyVoiceIcons.ExpandContent,
            label = stringResource(R.string.action_display),
            type = ActionButtonType.DISPLAY,
            tone = ActionButtonTone.ORANGE,
            onClick = onDisplayClick,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        ActionButton(
            icon = MyVoiceIcons.AddComment,
            label = stringResource(R.string.action_save),
            type = ActionButtonType.SAVE,
            tone = ActionButtonTone.ORANGE,
            onClick = onSaveClick,
            modifier = Modifier.weight(1f).fillMaxHeight(),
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
private fun EmptyQuickAccessState(modifier: Modifier = Modifier) {
    val colors = LocalMyVoiceColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.empty_quick_access),
            contentDescription = null,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.main_no_phrases_title),
            style = MyVoiceType.sectionHeader,
            color = colors.black,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.main_no_phrases_subtitle),
            style = MyVoiceType.subheadline,
            color = colors.blueDark,
            textAlign = TextAlign.Center,
        )
    }
}

