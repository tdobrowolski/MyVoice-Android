package com.infinity.MyVoiceApp.data.tts

import android.speech.tts.TextToSpeech

/**
 * [ENGINE_UNAVAILABLE]: no connected engine to hand the text to (still starting, or failed).
 * [UNAVAILABLE_OFFLINE]: the voice needs a connection (online-only or not downloaded) and the
 * device has none.
 * [VOICE_DOWNLOADING]: the voice isn't downloaded and has no server version to speak with, so the
 * engine started downloading it instead; speaking works once that finishes.
 */
enum class TtsError {
    NETWORK,
    NOT_INSTALLED,
    SYNTHESIS,
    ENGINE_UNAVAILABLE,
    UNAVAILABLE_OFFLINE,
    VOICE_DOWNLOADING,
    OTHER,
}

internal fun ttsErrorFromCode(errorCode: Int): TtsError = when (errorCode) {
    TextToSpeech.ERROR_NETWORK, TextToSpeech.ERROR_NETWORK_TIMEOUT -> TtsError.NETWORK
    TextToSpeech.ERROR_NOT_INSTALLED_YET -> TtsError.NOT_INSTALLED
    TextToSpeech.ERROR_SYNTHESIS -> TtsError.SYNTHESIS
    else -> TtsError.OTHER
}
