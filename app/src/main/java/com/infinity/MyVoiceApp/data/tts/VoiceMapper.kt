package com.infinity.MyVoiceApp.data.tts

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.infinity.MyVoiceApp.domain.model.VoiceGender
import com.infinity.MyVoiceApp.domain.model.VoiceLabelKind
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import com.infinity.MyVoiceApp.domain.model.VoiceQuality
import java.util.Locale

internal fun Voice.toVoiceOption(): VoiceOption {
    val parsed = parseVoiceName(name)
    val country = locale.country
        .takeUnless { it.isBlank() }
        ?.let { locale.getDisplayCountry(Locale.getDefault()) }
        ?.takeUnless { it.isBlank() }
    // "Requires network" from the user's point of view = "won't play without internet". That's
    // true both for voices the engine flags as network-only AND for voices whose data isn't
    // downloaded locally: Google TTS synthesizes those on its servers, which needs a
    // connection. Merging the two signals lets one cloud icon honestly cover both.
    val needsNetwork = isNetworkConnectionRequired ||
        features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
    return VoiceOption(
        id = name,
        displayName = parsed.rawFallback ?: name,
        locale = locale,
        quality = when (quality) {
            Voice.QUALITY_VERY_HIGH -> VoiceQuality.PREMIUM
            Voice.QUALITY_HIGH -> VoiceQuality.ENHANCED
            else -> VoiceQuality.DEFAULT
        },
        requiresNetwork = needsNetwork,
        gender = parsed.gender,
        country = country,
        labelKind = parsed.labelKind,
    )
}

/**
 * Base-id of a voice, used to de-duplicate local/network pairs of the same voice.
 *
 * Google TTS ships each voice twice: `en-us-x-sfg#female_1-local` and `…-network`. Same voice,
 * two shipping vehicles. Stripping the trailing `-local` / `-network` collapses them so the
 * engine layer can keep only the local one when both are present. Non-Google engines don't use
 * this suffix, so their base-id equals their name and no collapsing happens.
 */
internal fun baseVoiceId(name: String): String = when {
    name.endsWith("-local") -> name.removeSuffix("-local")
    name.endsWith("-network") -> name.removeSuffix("-network")
    else -> name
}

private data class ParsedVoice(
    val labelKind: VoiceLabelKind,
    val gender: VoiceGender?,
    val rawFallback: String?,
)

private val googleGenderRegex = Regex("""#(female|male)_(\d+)""", RegexOption.IGNORE_CASE)
private val samsungGenderRegex = Regex("""(?:^|[_-])(female|male)(?:[_-]|$)""", RegexOption.IGNORE_CASE)

private fun parseVoiceName(name: String): ParsedVoice {
    // Google TTS default fallback voice, e.g. "en-us-language". No gender, no variant.
    if (name.endsWith("-language", ignoreCase = true)) {
        return ParsedVoice(VoiceLabelKind.DEFAULT_VOICE, gender = null, rawFallback = null)
    }

    // Google TTS format: <lang>-<region>-x-<code>[#<gender>_<n>][-local|-network]
    if (name.contains("-x-")) {
        val gender = googleGenderRegex.find(name)?.groupValues?.get(1)?.let { g ->
            if (g.equals("female", ignoreCase = true)) VoiceGender.FEMALE else VoiceGender.MALE
        }
        val kind = when (gender) {
            VoiceGender.FEMALE -> VoiceLabelKind.FEMALE_VOICE
            VoiceGender.MALE -> VoiceLabelKind.MALE_VOICE
            null -> VoiceLabelKind.GENERIC_VOICE
        }
        return ParsedVoice(kind, gender = gender, rawFallback = null)
    }

    // Samsung TTS: en_US_default_female_c1_high, etc.
    samsungGenderRegex.find(name)?.let { match ->
        val gender = if (match.groupValues[1].equals("female", ignoreCase = true)) {
            VoiceGender.FEMALE
        } else {
            VoiceGender.MALE
        }
        val kind = if (gender == VoiceGender.FEMALE) {
            VoiceLabelKind.FEMALE_VOICE
        } else {
            VoiceLabelKind.MALE_VOICE
        }
        return ParsedVoice(kind, gender = gender, rawFallback = null)
    }

    return ParsedVoice(VoiceLabelKind.RAW, gender = null, rawFallback = prettifyRawName(name))
}

/** Best-effort tidy-up of an engine name we couldn't classify — keeps something legible. */
private fun prettifyRawName(name: String): String {
    val trimmed = name
        .replace(Regex("-x-[a-z0-9]+", RegexOption.IGNORE_CASE), "")
        .removeSuffix("-local")
        .removeSuffix("-network")
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
    return trimmed
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part -> part.replaceFirstChar { it.titlecase(Locale.getDefault()) } }
        .ifBlank { name }
}
