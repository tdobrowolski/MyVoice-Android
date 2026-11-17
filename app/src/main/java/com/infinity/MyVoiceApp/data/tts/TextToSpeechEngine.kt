package com.infinity.MyVoiceApp.data.tts

import android.content.Context
import android.database.ContentObserver
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import kotlinx.coroutines.withContext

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
    private val connectivityManager: ConnectivityManager,
) {
    private var tts: TextToSpeech? = null
    private var focusRequest: AudioFocusRequest? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Each refresh queries the engine inside the lock, so the last one to publish is also the
    // last one to have queried — an older snapshot can never overwrite a newer one.
    private val voiceRefreshMutex = Mutex()

    // Set on main (connect, init callback) and by the first voice load on [scope]. READY means
    // connected AND the first voice list is loaded.
    @Volatile
    private var state = EngineState.CONNECTING

    /**
     * Package of the engine [tts] connected to, or `null` until a connection succeeds. Recorded at
     * connect time because a bound [TextToSpeech] never follows a later change of the system
     * default engine.
     */
    @Volatile
    var enginePackage: String? = null
        private set

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<ImmutableList<VoiceOption>>(persistentListOf())
    val availableVoices: StateFlow<ImmutableList<VoiceOption>> = _availableVoices.asStateFlow()

    // The engine's own objects behind [availableVoices], by name, so start() can apply a voice
    // without another getVoices() binder call.
    @Volatile
    private var platformVoices: Map<String, Voice> = emptyMap()

    private val automaticVoice = MutableStateFlow<VoiceOption?>(null)

    /**
     * The voice the app speaks with: the user's saved pick, or the automatic choice
     * ([pickAutomaticVoice]) when nothing is saved or the saved voice is no longer installed.
     * [start] applies exactly this voice, so what the screens show is what speaks.
     */
    val selectedVoice: Flow<VoiceOption?> = combine(
        settingsRepository.voiceId,
        availableVoices,
        automaticVoice,
        ::resolveSelectedVoice,
    )

    /** Synchronous read of what [selectedVoice] resolves to right now. */
    fun currentSelectedVoice(): VoiceOption? = resolveSelectedVoice(
        savedId = settingsRepository.voiceId.value,
        voices = availableVoices.value,
        automatic = automaticVoice.value,
    )

    private fun resolveSelectedVoice(
        savedId: String?,
        voices: List<VoiceOption>,
        automatic: VoiceOption?,
    ): VoiceOption? = voices.findByBaseId(savedId) ?: automatic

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
    private var currentUtterance: Utterance? = null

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
            val voice = (finishUtterance(utteranceId) ?: return).voice
            Log.w(TAG, "Utterance failed: code=$errorCode voice=${voice?.name}")
            _errors.tryEmit(classifyError(errorCode, voice))
        }

        @Deprecated("Deprecated in Java", ReplaceWith("onError(utteranceId, -1)"))
        override fun onError(utteranceId: String) {
            onError(utteranceId, -1)
        }
    }

    init {
        connect()
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, volumeObserver)
    }

    private fun connect() {
        state = EngineState.CONNECTING
        enginePackage = null
        tts = TextToSpeech(context, ::onTtsInit)
    }

    // TextToSpeech calls onInit once per instance, so a failed connection never recovers by itself.
    private fun reconnectIfFailed() {
        if (state != EngineState.FAILED) return
        tts?.shutdown()
        connect()
    }

    private fun onTtsInit(status: Int) {
        // With no engine installed this runs inside the TextToSpeech constructor, before [tts] is
        // assigned — so it only records the failure and never touches [tts].
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            state = EngineState.FAILED
            return
        }
        enginePackage = engine.defaultEngine
        engine.setAudioAttributes(ttsAudioAttributes)
        engine.setOnUtteranceProgressListener(progressListener)
        scope.launch {
            voiceRefreshMutex.withLock { refreshAvailableVoices(engine) }
            state = EngineState.READY
        }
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

        val options = deduped.toVoiceOptions().toPersistentList()
        // Re-read on every refresh, not once: the default changes when the user downloads its
        // language data or switches the system TTS language, and the device language can change too.
        val automatic = options.pickAutomaticVoice(engine.defaultVoice?.name, Locale.getDefault())
        platformVoices = deduped.associateBy { it.name }
        _availableVoices.value = options
        automaticVoice.value = automatic
    }

    private fun Voice.isTrulyOffline(): Boolean =
        !isNetworkConnectionRequired &&
            !features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)

    /**
     * Returns whether the utterance was accepted; [isSpeaking] is `true` from this call onward.
     * Every rejection other than blank text is also reported on [errors].
     */
    fun start(text: String): Boolean {
        if (text.isBlank()) return false
        val engine = tts
        if (state != EngineState.READY || engine == null) {
            reconnectIfFailed()
            _errors.tryEmit(TtsError.ENGINE_UNAVAILABLE)
            return false
        }
        // No voices means the engine couldn't list them last time (e.g. its service was
        // restarting): speak with the engine's own default now, and retry the list for next time.
        if (_availableVoices.value.isEmpty()) refresh()

        val rate = settingsRepository.rate.value.coerceAtLeast(MIN_SPEECH_RATE)
        if (engine.setSpeechRate(rate) != TextToSpeech.SUCCESS) {
            Log.w(TAG, "Engine rejected speech rate $rate")
        }
        val pitch = settingsRepository.pitch.value.coerceAtLeast(MIN_PITCH)
        if (engine.setPitch(pitch) != TextToSpeech.SUCCESS) {
            Log.w(TAG, "Engine rejected pitch $pitch")
        }
        // Applied on every utterance, not only for a saved pick: the client otherwise keeps the
        // voice it chose at connect time — picked without checking that its language is installed
        // — or a previously applied voice that may since have been uninstalled.
        val voice = currentSelectedVoice()?.let { platformVoices[it.id] }
        if (voice != null && engine.setVoice(voice) != TextToSpeech.SUCCESS) {
            Log.w(TAG, "Engine rejected voice ${voice.name}")
        }

        val utteranceId = UUID.randomUUID().toString()
        synchronized(utteranceLock) {
            currentUtterance = Utterance(utteranceId, voice)
            _isSpeaking.value = true
            requestAudioFocus()
        }
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) != TextToSpeech.SUCCESS) {
            finishUtterance(utteranceId)
            _errors.tryEmit(TtsError.OTHER)
            return false
        }
        return true
    }

    fun stop() {
        currentUtterance?.let { finishUtterance(it.id) }
        tts?.stop()
    }

    /** Returns `null` (and changes nothing) when [utteranceId] is no longer the current one. */
    private fun finishUtterance(utteranceId: String): Utterance? = synchronized(utteranceLock) {
        val finished = currentUtterance?.takeIf { it.id == utteranceId } ?: return null
        currentUtterance = null
        _isSpeaking.value = false
        abandonAudioFocus()
        finished
    }

    // Error codes alone can't tell these cases apart. Google TTS synthesizes a voice that isn't
    // downloaded on its servers and reports a failed request as ERROR_SERVICE, not ERROR_NETWORK.
    // A voice with no server version (e.g. Sindhi, Dogri) has nothing to fall back to: the engine
    // starts downloading it and fails the utterance with ERROR_SYNTHESIS right away.
    private fun classifyError(errorCode: Int, voice: Voice?): TtsError {
        if (voice == null || !voice.needsNetwork()) return ttsErrorFromCode(errorCode)
        return when {
            !isDeviceOnline() -> TtsError.UNAVAILABLE_OFFLINE
            voice.isNotInstalled() && errorCode == TextToSpeech.ERROR_SYNTHESIS -> TtsError.VOICE_DOWNLOADING
            else -> ttsErrorFromCode(errorCode)
        }
    }

    // VALIDATED, not just INTERNET: Wi-Fi behind a captive portal can't reach the engine's servers.
    private fun isDeviceOnline(): Boolean {
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
            ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Re-check the engine after the user may have changed something outside the app: retry a
     * connection that failed, reconnect if the system default engine changed, otherwise
     * re-enumerate voices (a newly installed voice, a changed system TTS language or device
     * language). Enumeration runs off the main thread:
     * `getVoices()` and `getDefaultVoice()` are binder calls into the engine's process and, with
     * mapping, take tens of milliseconds.
     */
    fun refresh() {
        when (state) {
            EngineState.FAILED -> reconnectIfFailed()
            EngineState.CONNECTING -> Unit
            EngineState.READY -> {
                val engine = tts ?: return
                scope.launch {
                    // getDefaultEngine() also asks PackageManager whether that engine is installed.
                    if (engine.defaultEngine != enginePackage) {
                        withContext(Dispatchers.Main) { switchEngine(from = engine) }
                    } else {
                        voiceRefreshMutex.withLock { refreshAvailableVoices(engine) }
                    }
                }
            }
        }
    }

    // The user picked another system default engine (e.g. Samsung TTS → Google TTS). A bound
    // TextToSpeech never follows that change, so drop it and connect to the new default; the
    // voice list and [enginePackage] are replaced once it is up.
    private fun switchEngine(from: TextToSpeech) {
        if (tts !== from) return
        stop()
        from.shutdown()
        connect()
    }

    fun currentLanguageTag(): String = (currentSelectedVoice()?.locale ?: Locale.getDefault()).toLanguageTag()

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

    private enum class EngineState { CONNECTING, READY, FAILED }

    /** [voice]: what start() applied, so a failure can be explained by the voice it used. */
    private class Utterance(val id: String, val voice: Voice?)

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
