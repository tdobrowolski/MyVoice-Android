package com.infinity.MyVoiceApp.data.tts

import com.infinity.MyVoiceApp.domain.model.VoiceOption
import java.util.Locale

/** Base-id match: the engine may report the local/network twin of the row the catalog kept. */
internal fun List<VoiceOption>.findByBaseId(id: String?): VoiceOption? {
    val baseId = id?.let(::baseVoiceId) ?: return null
    return find { baseVoiceId(it.id) == baseId }
}

/**
 * The voice to speak with when the user hasn't picked one.
 *
 * The engine's default voice (for the system TTS language) wins when it works offline. Otherwise
 * the voices are ranked: working offline first — this app is someone's voice and must not depend
 * on a connection — then the device language, the engine default, the device country and quality.
 * `null` only when the engine lists no voices at all.
 */
internal fun List<VoiceOption>.pickAutomaticVoice(
    defaultVoiceName: String?,
    deviceLocale: Locale,
): VoiceOption? {
    val default = findByBaseId(defaultVoiceName)
    if (default != null && !default.requiresNetwork) return default
    return maxWithOrNull(
        compareBy<VoiceOption> { !it.requiresNetwork }
            .thenBy { it.locale.hasSameLanguageAs(deviceLocale) }
            .thenBy { it.id == default?.id }
            .thenBy { it.locale.hasSameCountryAs(deviceLocale) }
            .thenBy { it.quality },
    )
}

// Engines mix ISO 639-1/3166 and ISO-3 codes (Samsung reports e.g. "rus_RUS"), so compare the
// ISO-3 forms. They throw for codes the platform doesn't know; fall back to the raw code then.
private fun Locale.hasSameLanguageAs(other: Locale): Boolean = iso3Language() == other.iso3Language()

private fun Locale.hasSameCountryAs(other: Locale): Boolean = iso3Country() == other.iso3Country()

private fun Locale.iso3Language(): String = runCatching { isO3Language }.getOrDefault(language)

private fun Locale.iso3Country(): String = runCatching { isO3Country }.getOrDefault(country)
