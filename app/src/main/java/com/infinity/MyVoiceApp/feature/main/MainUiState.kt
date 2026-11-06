package com.infinity.MyVoiceApp.feature.main

import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import com.infinity.MyVoiceApp.domain.model.VolumeLevel
import kotlinx.collections.immutable.ImmutableList

sealed interface SpeakingTarget {
    data object MainInput : SpeakingTarget
    data class Phrase(val id: String) : SpeakingTarget
}

data class MainUiState(
    val currentText: String = "",
    val speakingTarget: SpeakingTarget? = null,
    // null until Room's first read lands; an empty list would render the "no phrases" state on
    // every launch before the real list arrives.
    val phrases: ImmutableList<QuickPhrase>? = null,
    val systemVolumeLevel: VolumeLevel = VolumeLevel.MEDIUM,
) {
    val isSpeaking: Boolean get() = speakingTarget != null
}
