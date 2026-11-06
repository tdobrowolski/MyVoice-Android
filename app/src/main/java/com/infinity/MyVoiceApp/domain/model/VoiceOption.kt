package com.infinity.MyVoiceApp.domain.model

import java.util.Locale

data class VoiceOption(
    val id: String,
    val displayName: String,
    val locale: Locale,
    val quality: VoiceQuality,
    val requiresNetwork: Boolean,
    val gender: VoiceGender? = null,
    val country: String? = null,
    val labelKind: VoiceLabelKind = VoiceLabelKind.RAW,
    /** 1-based number shown after the label, when voices of one language would otherwise share it. */
    val ordinal: Int? = null,
) {
    val languageDisplay: String get() = locale.displayName
}

enum class VoiceQuality { DEFAULT, ENHANCED, PREMIUM }

enum class VoiceGender { MALE, FEMALE }

/**
 * How the picker should render this voice's primary label.
 *
 * The mapper classifies each engine voice; the UI resolves the classification to a localized
 * string (with an optional group-local ordinal). [RAW] is the "unknown format" escape hatch —
 * the picker then shows [VoiceOption.displayName] (which for RAW is a cleaned-up form of the
 * engine id, not the raw id).
 */
enum class VoiceLabelKind { FEMALE_VOICE, MALE_VOICE, DEFAULT_VOICE, GENERIC_VOICE, RAW }
