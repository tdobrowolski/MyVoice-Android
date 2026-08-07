package com.infinity.MyVoiceApp.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val KEY_RATE = floatPreferencesKey("speech_rate")
private val KEY_PITCH = floatPreferencesKey("speech_pitch")
private val KEY_VOICE_ID = stringPreferencesKey("speech_voice_id")

const val DEFAULT_SPEECH_RATE = 1f
const val DEFAULT_SPEECH_PITCH = 1f

/**
 * Exposes settings as [StateFlow] (not plain [kotlinx.coroutines.flow.Flow]) because
 * [com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine] needs to read the current rate/pitch/voice
 * synchronously when starting an utterance, without suspending.
 */
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val rate: StateFlow<Float> = dataStore.data
        .map { it[KEY_RATE] ?: DEFAULT_SPEECH_RATE }
        .stateIn(scope, SharingStarted.Eagerly, DEFAULT_SPEECH_RATE)

    val pitch: StateFlow<Float> = dataStore.data
        .map { it[KEY_PITCH] ?: DEFAULT_SPEECH_PITCH }
        .stateIn(scope, SharingStarted.Eagerly, DEFAULT_SPEECH_PITCH)

    val voiceId: StateFlow<String?> = dataStore.data
        .map { it[KEY_VOICE_ID] }
        .stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun setRate(value: Float) {
        dataStore.edit { it[KEY_RATE] = value }
    }

    suspend fun setPitch(value: Float) {
        dataStore.edit { it[KEY_PITCH] = value }
    }

    suspend fun setVoiceId(id: String?) {
        dataStore.edit { prefs ->
            if (id == null) prefs.remove(KEY_VOICE_ID) else prefs[KEY_VOICE_ID] = id
        }
    }
}
