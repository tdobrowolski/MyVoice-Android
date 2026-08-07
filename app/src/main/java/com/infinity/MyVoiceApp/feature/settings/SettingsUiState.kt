package com.infinity.MyVoiceApp.feature.settings

data class SettingsUiState(
    val rate: Float = 1f,
    val pitch: Float = 1f,
    val selectedVoiceLabel: String? = null,
    val versionName: String = "",
)
