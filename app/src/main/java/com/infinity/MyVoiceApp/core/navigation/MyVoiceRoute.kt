package com.infinity.MyVoiceApp.core.navigation

import kotlinx.serialization.Serializable

sealed interface MyVoiceRoute {
    @Serializable
    data object Main : MyVoiceRoute

    @Serializable
    data object Settings : MyVoiceRoute

    @Serializable
    data object VoicePicker : MyVoiceRoute

    @Serializable
    data class Display(val text: String) : MyVoiceRoute

    @Serializable
    data object Help : MyVoiceRoute
}
