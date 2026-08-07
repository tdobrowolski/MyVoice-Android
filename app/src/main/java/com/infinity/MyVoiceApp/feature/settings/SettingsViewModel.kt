package com.infinity.MyVoiceApp.feature.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infinity.MyVoiceApp.data.prefs.SettingsRepository
import com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val ttsEngine: TextToSpeechEngine,
    @ApplicationContext context: Context,
) : ViewModel() {

    private val versionName: String = context.readVersionName()

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.rate,
        settingsRepository.pitch,
        settingsRepository.voiceId,
        ttsEngine.availableVoices,
    ) { rate, pitch, voiceId, voices ->
        val selectedVoiceLabel = voiceId
            ?.let { id -> voices.find { it.id == id } }
            ?.let { "${it.languageDisplay} - ${it.displayName}" }
        SettingsUiState(rate = rate, pitch = pitch, selectedVoiceLabel = selectedVoiceLabel, versionName = versionName)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SettingsUiState(versionName = versionName),
    )

    fun onRateChanged(value: Float) {
        viewModelScope.launch { settingsRepository.setRate(value) }
    }

    fun onPitchChanged(value: Float) {
        viewModelScope.launch { settingsRepository.setPitch(value) }
    }
}

private fun Context.readVersionName(): String = try {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    info.versionName.orEmpty()
} catch (_: PackageManager.NameNotFoundException) {
    ""
}
