package com.infinity.MyVoiceApp.data.tts

import android.speech.tts.TextToSpeech

enum class TtsError { NETWORK, SYNTHESIS, OTHER }

internal fun ttsErrorFromCode(errorCode: Int): TtsError = when (errorCode) {
    TextToSpeech.ERROR_NETWORK, TextToSpeech.ERROR_NETWORK_TIMEOUT -> TtsError.NETWORK
    TextToSpeech.ERROR_SYNTHESIS -> TtsError.SYNTHESIS
    else -> TtsError.OTHER
}
