package com.infinity.MyVoiceApp.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.domain.model.VoiceLabelKind
import com.infinity.MyVoiceApp.domain.model.VoiceOption

/** User-facing name of a voice, e.g. "Female voice 2". Shared by the voice picker and Settings. */
@Composable
fun voiceLabel(voice: VoiceOption): String {
    val base = when (voice.labelKind) {
        VoiceLabelKind.FEMALE_VOICE -> stringResource(R.string.voice_label_female_voice)
        VoiceLabelKind.MALE_VOICE -> stringResource(R.string.voice_label_male_voice)
        VoiceLabelKind.DEFAULT_VOICE -> stringResource(R.string.voice_label_default_voice)
        VoiceLabelKind.GENERIC_VOICE -> stringResource(R.string.voice_label_generic_voice)
        VoiceLabelKind.RAW -> voice.displayName
    }
    val ordinal = voice.ordinal
    return if (ordinal != null && voice.labelKind != VoiceLabelKind.RAW) {
        stringResource(R.string.voice_label_indexed, base, ordinal)
    } else {
        base
    }
}
