package com.infinity.MyVoiceApp.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine
import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import com.infinity.MyVoiceApp.domain.repository.PhraseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val phraseRepository: PhraseRepository,
    private val ttsEngine: TextToSpeechEngine,
) : ViewModel() {

    private val currentText = MutableStateFlow("")
    private val speakingTarget = MutableStateFlow<SpeakingTarget?>(null)

    private val events = Channel<MainEvent>(Channel.BUFFERED)
    val eventFlow: Flow<MainEvent> = events.receiveAsFlow()

    val uiState: StateFlow<MainUiState> = combine(
        currentText,
        speakingTarget,
        phraseRepository.observePhrases(),
        ttsEngine.systemVolumeLevel,
    ) { text, target, phrases, volume ->
        MainUiState(
            currentText = text,
            speakingTarget = target,
            phrases = phrases,
            systemVolumeLevel = volume,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    init {
        viewModelScope.launch {
            ttsEngine.isSpeaking.collect { speaking -> if (!speaking) speakingTarget.value = null }
        }
        viewModelScope.launch {
            ttsEngine.errors.collect { error -> events.trySend(MainEvent.SpeechError(error)) }
        }
    }

    fun onTextChanged(text: String) {
        currentText.value = text
    }

    fun onSpeakClicked() {
        val state = uiState.value
        when {
            state.isSpeaking -> {
                ttsEngine.stop()
                events.trySend(MainEvent.SpeakToggled)
            }
            state.currentText.isBlank() -> events.trySend(MainEvent.EmptyTextRejected)
            else -> {
                speakingTarget.value = SpeakingTarget.MainInput
                ttsEngine.start(state.currentText)
                events.trySend(MainEvent.SpeakToggled)
            }
        }
    }

    fun onSaveClicked() {
        val text = uiState.value.currentText
        if (text.isBlank()) {
            events.trySend(MainEvent.EmptyTextRejected)
            return
        }
        viewModelScope.launch {
            phraseRepository.save(text, ttsEngine.currentLanguageTag())
            events.trySend(MainEvent.PhraseSaved)
        }
    }

    fun onDisplayClicked() {
        val text = uiState.value.currentText
        if (text.isBlank()) {
            events.trySend(MainEvent.EmptyTextRejected)
            return
        }
        ttsEngine.stop()
        events.trySend(MainEvent.DisplayRequested(text))
    }

    fun onPhraseTapped(phrase: QuickPhrase) {
        if (uiState.value.isSpeaking) return
        speakingTarget.value = SpeakingTarget.Phrase(phrase.id)
        ttsEngine.start(phrase.text)
        events.trySend(MainEvent.SpeakToggled)
    }

    fun onPhraseEdit(phrase: QuickPhrase) {
        currentText.value = phrase.text
    }

    fun onPhraseRemove(phrase: QuickPhrase) {
        viewModelScope.launch { phraseRepository.remove(phrase.id) }
    }

    fun onClearText() {
        currentText.value = ""
    }

    fun onPasteText(text: String) {
        currentText.value = text
    }

    fun stopSpeaking() {
        if (uiState.value.isSpeaking) ttsEngine.stop()
    }
}
