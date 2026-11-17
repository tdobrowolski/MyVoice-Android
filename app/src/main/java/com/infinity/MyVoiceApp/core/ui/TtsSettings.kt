package com.infinity.MyVoiceApp.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech

/**
 * Opens the voice download screen of [enginePackage], the engine the app speaks through, falling
 * back to the system TTS settings, then the Settings root. Wrapped so a missing activity can't
 * crash the caller.
 *
 * The install intent is addressed to that one engine: sent to nobody in particular, every
 * installed engine answers it, and on Samsung phones (Samsung TTS + Google TTS) the user gets a
 * chooser that leads to voices of an engine the app isn't using.
 */
fun openTtsSettings(context: Context, enginePackage: String?) {
    val candidates = listOfNotNull(
        enginePackage?.let { Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(it) },
        Intent("com.android.settings.TTS_SETTINGS"),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return
            }
        } catch (_: ActivityNotFoundException) {
            // Try the next candidate.
        }
    }
}
