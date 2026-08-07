package com.infinity.MyVoiceApp.data.tts

import android.speech.tts.Voice
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import com.infinity.MyVoiceApp.domain.model.VoiceQuality

internal fun Voice.toVoiceOption(): VoiceOption = VoiceOption(
    id = name,
    displayName = name,
    locale = locale,
    quality = when (quality) {
        Voice.QUALITY_VERY_HIGH -> VoiceQuality.PREMIUM
        Voice.QUALITY_HIGH -> VoiceQuality.ENHANCED
        else -> VoiceQuality.DEFAULT
    },
    requiresNetwork = isNetworkConnectionRequired,
)
