package com.infinity.MyVoiceApp.feature.voicepicker

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType
import com.infinity.MyVoiceApp.core.ui.SecondaryScreenTopBar
import com.infinity.MyVoiceApp.core.ui.icons.Cloud
import com.infinity.MyVoiceApp.core.ui.icons.CloudDownload
import com.infinity.MyVoiceApp.core.ui.icons.MyVoiceIcons
import com.infinity.MyVoiceApp.domain.model.VoiceLabelKind
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import com.infinity.MyVoiceApp.domain.model.VoiceQuality

// Kept together so the sticky-header height, list padding and row spacing stay in sync with
// the scroll compensation that offsets the selected row out from under the sticky header on
// initial scroll-to-selected. Sticky headers pin at the viewport top (y=0), while items rest at
// y=contentPadding.top after scrollToItem — the delta between those is the scroll compensation.
private val GroupHeaderHeight: Dp = 32.dp
private val ListVerticalPadding: Dp = 8.dp
private val RowSpacing: Dp = 2.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicePickerScreen(
    onNavigateBack: () -> Unit,
    viewModel: VoicePickerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val colors = LocalMyVoiceColors.current
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val stickyHeaderOffsetPx = with(LocalDensity.current) {
        (GroupHeaderHeight - ListVerticalPadding).roundToPx()
    }

    LaunchedEffect(state.groups, state.selectedVoiceId) {
        val selectedId = state.selectedVoiceId ?: return@LaunchedEffect
        val flatIndex = flattenedIndexOf(state.groups, selectedId) ?: return@LaunchedEffect
        // Negative offset seats the row right beneath the sticky header instead of behind it.
        listState.scrollToItem(flatIndex, scrollOffset = -stickyHeaderOffsetPx)
    }

    // Re-enumerate voices whenever the picker resumes, so a voice the user just downloaded from
    // the system TTS settings shows up as installed instead of network-only.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshVoices()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            SecondaryScreenTopBar(
                title = stringResource(R.string.nav_title_select_voice),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val searchInteractionSource = remember { MutableInteractionSource() }
            val searchFieldColors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = colors.white,
                unfocusedContainerColor = colors.white,
                cursorColor = colors.orangeMain,
            )
            val searchLabel = stringResource(R.string.voice_search_hint)
            BasicTextField(
                value = query,
                onValueChange = viewModel::onQueryChanged,
                singleLine = true,
                textStyle = MyVoiceType.searchHint,
                cursorBrush = SolidColor(colors.orangeMain),
                interactionSource = searchInteractionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, 0.dp, end = 16.dp, bottom = 8.dp)
                    .height(54.dp)
                    .semantics { contentDescription = searchLabel },
            ) { innerTextField ->
                TextFieldDefaults.DecorationBox(
                    value = query,
                    innerTextField = innerTextField,
                    enabled = true,
                    singleLine = true,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = searchInteractionSource,
                    placeholder = { Text(stringResource(R.string.voice_search_hint), style = MyVoiceType.searchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.blueDark) },
                    shape = CircleShape,
                    colors = searchFieldColors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = ListVerticalPadding),
                verticalArrangement = Arrangement.spacedBy(RowSpacing),
            ) {
                state.groups.forEach { group ->
                    stickyHeader(key = "header_${group.languageDisplay}") {
                        VoiceGroupHeader(text = group.languageDisplay)
                    }
                    itemsIndexed(
                        items = group.rows,
                        key = { _, row -> row.voice.id },
                    ) { index, row ->
                        VoiceRow(
                            row = row,
                            isSelected = row.voice.id == state.selectedVoiceId,
                            shape = sectionShape(index, group.rows.size),
                            onClick = {
                                viewModel.onVoiceSelected(row.voice)
                                onNavigateBack()
                            },
                        )
                    }
                }
                item(key = "install_more_voices_footer") {
                    Spacer(Modifier.height(8.dp))
                    InstallMoreVoicesRow(onClick = { openTtsSettings(context) })
                }
            }
        }
    }
}

private fun flattenedIndexOf(groups: List<VoiceGroup>, voiceId: String): Int? {
    var index = 0
    for (group in groups) {
        index++ // header
        val localIndex = group.rows.indexOfFirst { it.voice.id == voiceId }
        if (localIndex != -1) return index + localIndex
        index += group.rows.size
    }
    return null
}

@Composable
private fun VoiceGroupHeader(text: String) {
    val colors = LocalMyVoiceColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .height(GroupHeaderHeight)
            .semantics { heading() },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text = text, style = MyVoiceType.footnote, color = colors.blueDark)
    }
}

@Composable
private fun VoiceRow(
    row: VoicePickerRow,
    isSelected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val voice = row.voice
    val colors = LocalMyVoiceColors.current
    val qualityColor = if (voice.quality == VoiceQuality.PREMIUM) colors.orangeMain else colors.blueDark

    val primary = primaryLabelFor(voice, row.ordinal)
    val qualityText = stringResource(qualityLabelRes(voice.quality))
    val networkRequiredLabel = stringResource(R.string.voice_network_required)
    val selectedLabel = stringResource(R.string.a11y_voice_selected)
    val a11yLabel = buildString {
        append(primary)
        append(", ")
        append(qualityText)
        if (voice.requiresNetwork) {
            append(", ")
            append(networkRequiredLabel)
        }
        if (isSelected) {
            append(", ")
            append(selectedLabel)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.white)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = a11yLabel
                role = Role.Button
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = primary, style = MyVoiceType.subheadline, color = colors.black)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = qualityText, style = MyVoiceType.caption, color = qualityColor)
                if (voice.requiresNetwork) {
                    Text(
                        text = " · ",
                        style = MyVoiceType.caption,
                        color = colors.blueDark,
                    )
                    Icon(
                        imageVector = MyVoiceIcons.Cloud,
                        contentDescription = null,
                        tint = colors.blueDark,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.a11y_voice_selected),
                tint = colors.orangeMain,
            )
        } else {
            Spacer(Modifier.width(24.dp))
        }
    }
}

@Composable
private fun primaryLabelFor(voice: VoiceOption, ordinal: Int?): String {
    val base = when (voice.labelKind) {
        VoiceLabelKind.FEMALE_VOICE -> stringResource(R.string.voice_label_female_voice)
        VoiceLabelKind.MALE_VOICE -> stringResource(R.string.voice_label_male_voice)
        VoiceLabelKind.DEFAULT_VOICE -> stringResource(R.string.voice_label_default_voice)
        VoiceLabelKind.GENERIC_VOICE -> stringResource(R.string.voice_label_generic_voice)
        VoiceLabelKind.RAW -> voice.displayName
    }
    return if (ordinal != null && voice.labelKind != VoiceLabelKind.RAW) {
        stringResource(R.string.voice_label_indexed, base, ordinal)
    } else {
        base
    }
}

@Composable
private fun InstallMoreVoicesRow(onClick: () -> Unit) {
    val colors = LocalMyVoiceColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.white)
            .semantics(mergeDescendants = true) {}
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MyVoiceIcons.CloudDownload,
            contentDescription = null,
            tint = colors.orangeMain,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.voice_install_more),
            style = MyVoiceType.subheadline,
            color = colors.orangeMain,
        )
    }
}

/**
 * Try engine-specific "install TTS data" intent first (Google TTS handles this and jumps
 * straight to the voice download flow), then fall back to the system TTS settings screen,
 * then the generic Settings root. Wrapped so a missing activity can't crash the picker.
 */
private fun openTtsSettings(context: Context) {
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

private fun qualityLabelRes(quality: VoiceQuality) = when (quality) {
    VoiceQuality.DEFAULT -> R.string.voice_quality_default
    VoiceQuality.ENHANCED -> R.string.voice_quality_enhanced
    VoiceQuality.PREMIUM -> R.string.voice_quality_premium
}

private fun sectionShape(index: Int, size: Int): RoundedCornerShape {
    val large = 16.dp
    val small = 4.dp
    return when {
        size == 1 -> RoundedCornerShape(large)
        index == 0 -> RoundedCornerShape(topStart = large, topEnd = large, bottomStart = small, bottomEnd = small)
        index == size - 1 -> RoundedCornerShape(topStart = small, topEnd = small, bottomStart = large, bottomEnd = large)
        else -> RoundedCornerShape(small)
    }
}
