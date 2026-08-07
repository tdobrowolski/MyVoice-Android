package com.infinity.MyVoiceApp.feature.main

import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import com.infinity.MyVoiceApp.domain.model.VolumeLevel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

sealed interface SpeakingTarget {
    data object MainInput : SpeakingTarget
    data class Phrase(val id: String) : SpeakingTarget
}

data class MainUiState(
    val currentText: String = "",
    val speakingTarget: SpeakingTarget? = null,
    val phrases: ImmutableList<QuickPhrase> = persistentListOf(),
    val systemVolumeLevel: VolumeLevel = VolumeLevel.MEDIUM,
) {
    val isSpeaking: Boolean get() = speakingTarget != null
}
