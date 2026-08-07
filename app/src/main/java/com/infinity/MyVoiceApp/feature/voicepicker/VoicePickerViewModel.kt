package com.infinity.MyVoiceApp.feature.voicepicker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infinity.MyVoiceApp.data.prefs.SettingsRepository
import com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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

    private val query = MutableStateFlow("")

    val uiState: StateFlow<VoicePickerUiState> = combine(
        query,
        query.debounce(300.milliseconds),
        ttsEngine.availableVoices,
        settingsRepository.voiceId,
    ) { immediateQuery, debouncedQuery, voices, selectedId ->
        val filtered = if (debouncedQuery.isBlank()) {
            voices
        } else {
            voices.filter { voice ->
                voice.displayName.contains(debouncedQuery, ignoreCase = true) ||
                    voice.languageDisplay.contains(debouncedQuery, ignoreCase = true)
            }
        }
        val groups = filtered
            .groupBy { it.languageDisplay }
            .toSortedMap()
            .map { (language, voicesInGroup) ->
                VoiceGroup(language, voicesInGroup.sortedBy { it.displayName }.toPersistentList())
            }
            .toPersistentList()
        VoicePickerUiState(query = immediateQuery, groups = groups, selectedVoiceId = selectedId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VoicePickerUiState())

    fun onQueryChanged(value: String) {
        query.value = value
    }

    fun onVoiceSelected(voice: VoiceOption) {
        viewModelScope.launch { settingsRepository.setVoiceId(voice.id) }
    }
}
