package com.infinity.MyVoiceApp.feature.settings

import com.infinity.MyVoiceApp.domain.model.VoiceOption

data class SettingsUiState(
    val rate: Float = 1f,
    val pitch: Float = 1f,
    val selectedVoice: VoiceOption? = null,
    val versionName: String = "",
)
