package com.infinity.MyVoiceApp.feature.main

import com.infinity.MyVoiceApp.data.tts.TtsError

sealed interface MainEvent {
    data object SpeakToggled : MainEvent
    data object EmptyTextRejected : MainEvent
    data object PhraseSaved : MainEvent
    data class DisplayRequested(val text: String) : MainEvent
    data class SpeechError(val error: TtsError) : MainEvent
}
