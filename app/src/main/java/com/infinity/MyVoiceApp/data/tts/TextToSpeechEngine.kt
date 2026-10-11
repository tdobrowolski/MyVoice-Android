package com.infinity.MyVoiceApp.data.tts

import android.content.Context
import android.database.ContentObserver
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.speech.tts.UtteranceProgressListener
import com.infinity.MyVoiceApp.data.prefs.SettingsRepository
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import com.infinity.MyVoiceApp.domain.model.VolumeLevel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "TextToSpeechEngine"

// TextToSpeech rejects values <= 0 (returns ERROR and keeps the previous value), but the
// Settings sliders reach 0. Floors match the minimums of Android's own TTS settings screen.
private const val MIN_SPEECH_RATE = 0.1f
private const val MIN_PITCH = 0.25f

/** Thin wrapper around [TextToSpeech], exposing its callback-based API as Flow state. */
@Singleton
class TextToSpeechEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val audioManager: AudioManager,
) {
    private var tts: TextToSpeech? = null
    private var focusRequest: AudioFocusRequest? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Each refresh queries the engine inside the lock, so the last one to publish is also the
    // last one to have queried — an older snapshot can never overwrite a newer one.
    private val voiceRefreshMutex = Mutex()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<ImmutableList<VoiceOption>>(persistentListOf())
    val availableVoices: StateFlow<ImmutableList<VoiceOption>> = _availableVoices.asStateFlow()

    private val defaultVoiceId = MutableStateFlow<String?>(null)

    /**
     * The voice the app speaks with: the user's saved pick, or the engine's default voice for the
     * system TTS language when nothing is saved (or the saved voice is no longer installed).
     */
    val selectedVoice: Flow<VoiceOption?> = combine(
        settingsRepository.voiceId,
        availableVoices,
        defaultVoiceId,
        ::resolveSelectedVoice,
    )

    /** Synchronous read of what [selectedVoice] resolves to right now. */
    fun currentSelectedVoice(): VoiceOption? = resolveSelectedVoice(
        savedId = settingsRepository.voiceId.value,
        voices = availableVoices.value,
        defaultId = defaultVoiceId.value,
    )

    private fun resolveSelectedVoice(
        savedId: String?,
        voices: List<VoiceOption>,
        defaultId: String?,
    ): VoiceOption? = voices.findByBaseId(savedId) ?: voices.findByBaseId(defaultId)

    private val _systemVolumeLevel = MutableStateFlow(currentVolumeLevel())
    val systemVolumeLevel: StateFlow<VolumeLevel> = _systemVolumeLevel.asStateFlow()

    private val _errors = MutableSharedFlow<TtsError>(extraBufferCapacity = 1)
    val errors: SharedFlow<TtsError> = _errors.asSharedFlow()

    private val volumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            _systemVolumeLevel.value = currentVolumeLevel()
        }
    }

    // Progress callbacks arrive on a binder thread while start()/stop() run on main; the lock keeps
    // "which utterance is current" and [isSpeaking] changing together. Callbacks for any other id
    // are stale (flushed or explicitly stopped) and must not touch the current state.
    private val utteranceLock = Any()
    private var currentUtteranceId: String? = null

    private val progressListener = object : UtteranceProgressListener() {
        // isSpeaking already flipped in start(): waiting for this callback left a window where a
        // Stop tap had no state transition to undo, and the UI stayed stuck on "Stop".
        override fun onStart(utteranceId: String) = Unit

        override fun onDone(utteranceId: String) {
            finishUtterance(utteranceId)
        }

        override fun onStop(utteranceId: String, interrupted: Boolean) {
            finishUtterance(utteranceId)
        }

        override fun onError(utteranceId: String, errorCode: Int) {
            if (finishUtterance(utteranceId)) _errors.tryEmit(ttsErrorFromCode(errorCode))
        }

        @Deprecated("Deprecated in Java", ReplaceWith("onError(utteranceId, -1)"))
        override fun onError(utteranceId: String) {
            onError(utteranceId, -1)
        }
    }

    init {
        tts = TextToSpeech(context, ::onTtsInit)
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, volumeObserver)
    }

    private fun onTtsInit(status: Int) {
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            _isReady.value = false
            return
        }
        engine.setAudioAttributes(ttsAudioAttributes)
        engine.setOnUtteranceProgressListener(progressListener)
        defaultVoiceId.value = engine.defaultVoice?.name
        refreshAvailableVoices(engine)
        applyPersistedVoice(engine)
        _isReady.value = true
    }

    private fun refreshAvailableVoices(engine: TextToSpeech) {
        // null means the engine couldn't answer (e.g. its service died), not that no voices are
        // installed — keep the last known list instead of wiping the picker.
        val available = engine.voices?.filterNot { it.name.isNullOrBlank() } ?: return

        // Google TTS ships the same voice as a `-local` + `-network` pair with the same base id
        // (and some voices show up as an installed variant plus a not-installed one). Collapse
        // each base id to a single row, preferring the variant that works offline: no network
        // requirement AND the voice data is present on device.
        val deduped = available
            .groupBy { baseVoiceId(it.name) }
            .values
            .map { group -> group.firstOrNull { it.isTrulyOffline() } ?: group.first() }

        _availableVoices.value = deduped.toVoiceOptions().toPersistentList()
    }

    // Base-id match: the engine may report the local/network twin of the row we kept above.
    private fun List<VoiceOption>.findByBaseId(id: String?): VoiceOption? {
        val baseId = id?.let(::baseVoiceId) ?: return null
        return find { baseVoiceId(it.id) == baseId }
    }

    private fun Voice.isTrulyOffline(): Boolean =
        !isNetworkConnectionRequired &&
            !features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)

    private fun applyPersistedVoice(engine: TextToSpeech) {
        val savedVoiceId = settingsRepository.voiceId.value ?: return
        engine.voices?.find { it.name == savedVoiceId }?.let(engine::setVoice)
    }

    /** Returns whether the utterance was accepted; [isSpeaking] is `true` from this call onward. */
    fun start(text: String): Boolean {
        val engine = tts ?: return false
        if (!_isReady.value || text.isBlank()) return false

        val rate = settingsRepository.rate.value.coerceAtLeast(MIN_SPEECH_RATE)
        if (engine.setSpeechRate(rate) != TextToSpeech.SUCCESS) {
            Log.w(TAG, "Engine rejected speech rate $rate")
        }
        val pitch = settingsRepository.pitch.value.coerceAtLeast(MIN_PITCH)
        if (engine.setPitch(pitch) != TextToSpeech.SUCCESS) {
            Log.w(TAG, "Engine rejected pitch $pitch")
        }
        settingsRepository.voiceId.value?.let { id ->
            engine.voices?.find { it.name == id }?.let(engine::setVoice)
        }

        val utteranceId = UUID.randomUUID().toString()
        synchronized(utteranceLock) {
            currentUtteranceId = utteranceId
            _isSpeaking.value = true
            requestAudioFocus()
        }
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) != TextToSpeech.SUCCESS) {
            finishUtterance(utteranceId)
            return false
        }
        return true
    }

    fun stop() {
        currentUtteranceId?.let(::finishUtterance)
        tts?.stop()
    }

    /** Returns `false` (and changes nothing) when [utteranceId] is no longer the current one. */
    private fun finishUtterance(utteranceId: String): Boolean = synchronized(utteranceLock) {
        if (utteranceId != currentUtteranceId) return false
        currentUtteranceId = null
        _isSpeaking.value = false
        abandonAudioFocus()
        true
    }

    fun setVoice(voice: VoiceOption) {
        tts?.voices?.find { it.name == voice.id }?.let { tts?.setVoice(it) }
    }

    /**
     * Re-enumerate installed voices from the TTS service, off the main thread: `getVoices()` is a
     * binder call into the engine's process and, with mapping, takes tens of milliseconds. Call
     * this when the user may have installed a voice outside the app — the initial snapshot from
     * [onTtsInit] is otherwise held for the process lifetime.
     */
    fun refreshVoices() {
        val engine = tts ?: return
        if (!_isReady.value) return
        scope.launch {
            voiceRefreshMutex.withLock { refreshAvailableVoices(engine) }
        }
    }

    fun currentLanguageTag(): String = tts?.voice?.locale?.toLanguageTag() ?: Locale.getDefault().toLanguageTag()

    fun shutdown() {
        context.contentResolver.unregisterContentObserver(volumeObserver)
        abandonAudioFocus()
        tts?.shutdown()
        tts = null
    }

    private fun requestAudioFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(ttsAudioAttributes)
            .setOnAudioFocusChangeListener { focusChange ->
                if (focusChange == AudioManager.AUDIOFOCUS_LOSS) stop()
            }
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun abandonAudioFocus() {
        focusRequest?.let(audioManager::abandonAudioFocusRequest)
        focusRequest = null
    }

    private fun currentVolumeLevel(): VolumeLevel {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return VolumeLevel.NONE
        val ratio = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
        return when {
            ratio <= 0f -> VolumeLevel.NONE
            ratio <= 0.25f -> VolumeLevel.LOW
            ratio <= 0.75f -> VolumeLevel.MEDIUM
            else -> VolumeLevel.HIGH
        }
    }

    private companion object {
        // USAGE_MEDIA, not USAGE_ASSISTANCE_ACCESSIBILITY: this app IS the user's voice, so its
        // output is media the user is producing, not an assistive announcement layered over other
        // audio. The accessibility usage also routes through STREAM_ACCESSIBILITY on API 26+,
        // which has a separate volume slider — the media-volume indicator in the UI would then
        // show "loud" while TTS played through a silent stream.
        val ttsAudioAttributes: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}
