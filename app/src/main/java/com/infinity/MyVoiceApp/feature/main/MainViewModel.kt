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

    // The engine's isSpeaking is the single source of truth; speakingTarget only records *what* was
    // last started, so a stale target can never keep the UI in the "speaking" state on its own.
    val uiState: StateFlow<MainUiState> = combine(
        currentText,
        speakingTarget,
        ttsEngine.isSpeaking,
        phraseRepository.observePhrases(),
        ttsEngine.systemVolumeLevel,
    ) { text, target, speaking, phrases, volume ->
        MainUiState(
            currentText = text,
            speakingTarget = target.takeIf { speaking },
            phrases = phrases,
            systemVolumeLevel = volume,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    init {
        viewModelScope.launch {
            ttsEngine.errors.collect { error -> events.trySend(MainEvent.SpeechError(error)) }
        }
    }

    val ttsEnginePackage: String? get() = ttsEngine.enginePackage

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
            else -> startSpeaking(state.currentText, SpeakingTarget.MainInput)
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
        startSpeaking(phrase.text, SpeakingTarget.Phrase(phrase.id))
    }

    private fun startSpeaking(text: String, target: SpeakingTarget) {
        speakingTarget.value = target
        if (ttsEngine.start(text)) events.trySend(MainEvent.SpeakToggled)
    }

    fun onPhraseEdit(phrase: QuickPhrase) {
        currentText.value = phrase.text
    }

    fun onPhraseRemove(phrase: QuickPhrase) {
        viewModelScope.launch { phraseRepository.remove(phrase.id) }
    }

    fun stopSpeaking() {
        if (uiState.value.isSpeaking) ttsEngine.stop()
    }
}
