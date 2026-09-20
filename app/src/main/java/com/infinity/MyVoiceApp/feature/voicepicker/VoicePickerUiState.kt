package com.infinity.MyVoiceApp.feature.voicepicker

import com.infinity.MyVoiceApp.domain.model.VoiceOption
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * A voice shown in the picker, paired with an optional group-local ordinal.
 *
 * When two rows in the same language group would render the same primary label (e.g. two Google
 * "female" voices for `en-US`), the VM assigns each one an ordinal (1, 2, …) so the UI can
 * disambiguate them as "Female voice 1", "Female voice 2". Unique labels keep [ordinal] null
 * and render cleanly as just "Female voice".
 */
data class VoicePickerRow(
    val voice: VoiceOption,
    val ordinal: Int? = null,
)

data class VoiceGroup(
    val languageDisplay: String,
    val rows: ImmutableList<VoicePickerRow>,
)

data class VoicePickerUiState(
    val groups: ImmutableList<VoiceGroup> = persistentListOf(),
    val selectedVoiceId: String? = null,
)
