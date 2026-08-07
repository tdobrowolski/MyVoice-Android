package com.infinity.MyVoiceApp.domain.model

import java.util.Locale

data class VoiceOption(
    val id: String,
    val displayName: String,
    val locale: Locale,
    val quality: VoiceQuality,
    val requiresNetwork: Boolean,
) {
    val languageDisplay: String get() = locale.displayName
}

enum class VoiceQuality { DEFAULT, ENHANCED, PREMIUM }
