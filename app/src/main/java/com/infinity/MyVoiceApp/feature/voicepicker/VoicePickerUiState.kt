package com.infinity.MyVoiceApp.feature.voicepicker

import com.infinity.MyVoiceApp.domain.model.VoiceOption
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class VoiceGroup(
    val languageDisplay: String,
    val voices: ImmutableList<VoiceOption>,
)

data class VoicePickerUiState(
    val query: String = "",
    val groups: ImmutableList<VoiceGroup> = persistentListOf(),
    val selectedVoiceId: String? = null,
)
