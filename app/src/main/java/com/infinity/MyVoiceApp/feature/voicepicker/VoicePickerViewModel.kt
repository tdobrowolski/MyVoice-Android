package com.infinity.MyVoiceApp.feature.voicepicker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infinity.MyVoiceApp.data.prefs.SettingsRepository
import com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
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
        ::buildUiState,
    )
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            // Built synchronously from what the engine already holds, so the first frame shows the
            // real list. An empty placeholder would cost a whole extra composition mid-transition.
            initialValue = buildUiState(
                query = _query.value,
                voices = ttsEngine.availableVoices.value,
                selectedVoice = ttsEngine.currentSelectedVoice(),
            ),
        )

    val ttsEnginePackage: String? get() = ttsEngine.enginePackage

    fun onQueryChanged(value: String) {
        _query.value = value
    }

    fun onVoiceSelected(voice: VoiceOption) {
        viewModelScope.launch { settingsRepository.setVoiceId(voice.id) }
    }

    private fun buildUiState(
        query: String,
        voices: List<VoiceOption>,
        selectedVoice: VoiceOption?,
    ): VoicePickerUiState {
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
        return VoicePickerUiState(groups = groups, selectedVoiceId = selectedVoice?.id, query = query)
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
