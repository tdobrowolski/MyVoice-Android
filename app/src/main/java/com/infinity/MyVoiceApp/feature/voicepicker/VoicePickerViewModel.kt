package com.infinity.MyVoiceApp.feature.voicepicker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infinity.MyVoiceApp.data.prefs.SettingsRepository
import com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine
import com.infinity.MyVoiceApp.domain.model.VoiceLabelKind
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
@HiltViewModel
class VoicePickerViewModel @Inject constructor(
    private val ttsEngine: TextToSpeechEngine,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // 300 ms debounce on real keystrokes, but zero delay when the query is empty so the initial
    // load — and any clear-to-empty — reaches the list immediately instead of flashing an empty
    // placeholder for a beat.
    private val filterQuery = _query.debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }

    val uiState: StateFlow<VoicePickerUiState> = combine(
        filterQuery,
        ttsEngine.availableVoices,
        settingsRepository.voiceId,
    ) { query, voices, selectedId ->
        val filtered = if (query.isBlank()) {
            voices
        } else {
            voices.filter { voice ->
                voice.displayName.contains(query, ignoreCase = true) ||
                    voice.languageDisplay.contains(query, ignoreCase = true)
            }
        }
        val groups = filtered
            .groupBy { it.languageDisplay }
            .toSortedMap()
            .map { (language, voicesInGroup) ->
                val rows = voicesInGroup
                    .sortedBy { it.displayName }
                    .assignOrdinals()
                VoiceGroup(language, rows.toPersistentList())
            }
            .toPersistentList()
        VoicePickerUiState(groups = groups, selectedVoiceId = selectedId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoicePickerUiState())

    fun onQueryChanged(value: String) {
        _query.value = value
    }

    fun onVoiceSelected(voice: VoiceOption) {
        viewModelScope.launch { settingsRepository.setVoiceId(voice.id) }
    }

    fun refreshVoices() {
        ttsEngine.refreshVoices()
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}

/**
 * Assign a 1-based ordinal to voices that read better with one.
 *
 * `GENERIC_VOICE` always gets a number — bare "Voice" reads like a placeholder, whereas
 * "Voice 1" reads like the first variant. The gendered and default kinds only get a number
 * when two of them collide inside the same language group; a lone "Female voice" or
 * "Default voice" reads fine on its own. `RAW` labels are already unique per voice, so they
 * never take an ordinal.
 */
private fun List<VoiceOption>.assignOrdinals(): List<VoicePickerRow> {
    val counts = groupingBy { it.labelKind }.eachCount()
    val running = mutableMapOf<VoiceLabelKind, Int>()
    return map { voice ->
        val kind = voice.labelKind
        val needsOrdinal = when (kind) {
            VoiceLabelKind.GENERIC_VOICE -> true
            VoiceLabelKind.FEMALE_VOICE,
            VoiceLabelKind.MALE_VOICE,
            VoiceLabelKind.DEFAULT_VOICE -> (counts[kind] ?: 0) > 1
            VoiceLabelKind.RAW -> false
        }
        val ordinal = if (needsOrdinal) {
            val next = (running[kind] ?: 0) + 1
            running[kind] = next
            next
        } else {
            null
        }
        VoicePickerRow(voice = voice, ordinal = ordinal)
    }
}
