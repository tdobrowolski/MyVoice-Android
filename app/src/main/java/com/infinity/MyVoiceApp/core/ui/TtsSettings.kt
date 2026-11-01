package com.infinity.MyVoiceApp.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech

/**
 * Try engine-specific "install TTS data" intent first (Google TTS handles this and jumps
 * straight to the voice download flow), then fall back to the system TTS settings screen,
 * then the generic Settings root. Wrapped so a missing activity can't crash the caller.
 */
fun openTtsSettings(context: Context) {
    val candidates = listOf(
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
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
