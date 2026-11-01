package com.infinity.MyVoiceApp.data.tts

import android.speech.tts.TextToSpeech

/** [ENGINE_UNAVAILABLE]: no connected engine to hand the text to (still starting, or failed). */
enum class TtsError { NETWORK, NOT_INSTALLED, SYNTHESIS, ENGINE_UNAVAILABLE, OTHER }

internal fun ttsErrorFromCode(errorCode: Int): TtsError = when (errorCode) {
    TextToSpeech.ERROR_NETWORK, TextToSpeech.ERROR_NETWORK_TIMEOUT -> TtsError.NETWORK
    TextToSpeech.ERROR_NOT_INSTALLED_YET -> TtsError.NOT_INSTALLED
    TextToSpeech.ERROR_SYNTHESIS -> TtsError.SYNTHESIS
    else -> TtsError.OTHER
}
