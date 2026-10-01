package com.infinity.MyVoiceApp.feature.voicepicker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infinity.MyVoiceApp.data.prefs.SettingsRepository
import com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine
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
        ttsEngine.selectedVoice,
    ) { query, voices, selectedVoice ->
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
                VoiceGroup(language, voicesInGroup.sortedBy { it.displayName }.toPersistentList())
            }
            .toPersistentList()
        VoicePickerUiState(groups = groups, selectedVoiceId = selectedVoice?.id)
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
