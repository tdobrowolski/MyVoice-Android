package com.infinity.MyVoiceApp.feature.voicepicker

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType
import com.infinity.MyVoiceApp.core.ui.SecondaryScreenTopBar
import com.infinity.MyVoiceApp.core.ui.openTtsSettings
import com.infinity.MyVoiceApp.core.ui.sectionShape
import com.infinity.MyVoiceApp.core.ui.voiceLabel
import com.infinity.MyVoiceApp.core.ui.icons.Cloud
import com.infinity.MyVoiceApp.core.ui.icons.CloudDownload
import com.infinity.MyVoiceApp.core.ui.icons.MyVoiceIcons
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import com.infinity.MyVoiceApp.domain.model.VoiceQuality

// Kept together so the sticky-header height, list padding and row spacing stay in sync with
// the scroll compensation that offsets the selected row out from under the sticky header on
// initial scroll-to-selected. Sticky headers pin at the viewport top (y=0), while items rest at
// y=contentPadding.top after requestScrollToItem — the delta between those is the scroll
// compensation. GroupHeaderHeight is a minimum: with a large system font the header grows to fit
// its text, and the compensation follows (see stickyHeaderOffsetPx).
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
    val screenTitle = stringResource(R.string.nav_title_select_voice)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val stickyHeaderOffsetPx = remember(density, textMeasurer) {
        val lineHeightPx = textMeasurer.measure("Ag", MyVoiceType.footnote).size.height
        with(density) { maxOf(GroupHeaderHeight.roundToPx(), lineHeightPx) - ListVerticalPadding.roundToPx() }
    }

    ListPositionEffect(listState, state, stickyHeaderOffsetPx)

    Scaffold(
        modifier = Modifier.semantics { paneTitle = screenTitle },
        topBar = {
            SecondaryScreenTopBar(
                title = screenTitle,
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
            BasicTextField(
                value = query,
                onValueChange = viewModel::onQueryChanged,
                singleLine = true,
                textStyle = MyVoiceType.searchHint.copy(color = colors.black),
                cursorBrush = SolidColor(colors.orangeMain),
                interactionSource = searchInteractionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, 0.dp, end = 16.dp, bottom = 8.dp)
                    .heightIn(min = 54.dp),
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
                        items = group.voices,
                        key = { _, voice -> voice.id },
                    ) { index, voice ->
                        VoiceRow(
                            voice = voice,
                            isSelected = voice.id == state.selectedVoiceId,
                            shape = sectionShape(index, group.voices.size),
                            onClick = {
                                viewModel.onVoiceSelected(voice)
                                onNavigateBack()
                            },
                        )
                    }
                }
                item(key = "install_more_voices_footer") {
                    Spacer(Modifier.height(8.dp))
                    InstallMoreVoicesRow(onClick = { openTtsSettings(context, viewModel.ttsEnginePackage) })
                }
            }
        }
    }
}

/**
 * Positions the list whenever its content is replaced: on first display it opens on the selected
 * voice (waiting for the voices if the engine isn't ready yet), and every search result opens at
 * its top. A search before the initial scroll happened takes over from it.
 *
 * `SideEffect` + `requestScrollToItem`, not `LaunchedEffect` + `scrollToItem`: a side effect runs
 * after composition but before that frame's layout, so the list's very first measure lands on the
 * requested item. A launched coroutine only resumes after the list has already composed the rows
 * at the old position, just to throw them away.
 */
@Composable
private fun ListPositionEffect(
    listState: LazyListState,
    state: VoicePickerUiState,
    stickyHeaderOffsetPx: Int,
) {
    var initialScrollPending by rememberSaveable { mutableStateOf(true) }
    var positionedForQuery by rememberSaveable { mutableStateOf(state.query) }
    SideEffect {
        if (state.query != positionedForQuery) {
            positionedForQuery = state.query
            initialScrollPending = false
            listState.requestScrollToItem(0)
        } else if (initialScrollPending) {
            val selectedId = state.selectedVoiceId ?: return@SideEffect
            val flatIndex = flattenedIndexOf(state.groups, selectedId) ?: return@SideEffect
            // Negative offset seats the row right beneath the sticky header instead of behind it.
            listState.requestScrollToItem(flatIndex, scrollOffset = -stickyHeaderOffsetPx)
            initialScrollPending = false
        }
    }
}

private fun flattenedIndexOf(groups: List<VoiceGroup>, voiceId: String): Int? {
    var index = 0
    for (group in groups) {
        index++ // header
        val localIndex = group.voices.indexOfFirst { it.id == voiceId }
        if (localIndex != -1) return index + localIndex
        index += group.voices.size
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
            .heightIn(min = GroupHeaderHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        // On the Text, not the Box: TalkBack focuses the text node and would never land on a heading
        // flag set on its non-focusable parent.
        Text(
            text = text,
            style = MyVoiceType.footnote,
            color = colors.blueDark,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun VoiceRow(
    voice: VoiceOption,
    isSelected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val colors = LocalMyVoiceColors.current
    val qualityColor = if (voice.quality == VoiceQuality.PREMIUM) colors.orangeMain else colors.blueDark

    val primary = voiceLabel(voice)
    val qualityText = stringResource(qualityLabelRes(voice.quality))
    val networkRequiredLabel = stringResource(R.string.voice_network_required)
    val a11yLabel = buildString {
        append(primary)
        append(", ")
        append(qualityText)
        if (voice.requiresNetwork) {
            append(", ")
            append(networkRequiredLabel)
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
                // TalkBack's own localized "Selected" / "Not selected".
                selected = isSelected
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
                contentDescription = null,
                tint = colors.orangeMain,
            )
        } else {
            Spacer(Modifier.width(24.dp))
        }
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
            .heightIn(min = 48.dp)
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

private fun qualityLabelRes(quality: VoiceQuality) = when (quality) {
    VoiceQuality.DEFAULT -> R.string.voice_quality_default
    VoiceQuality.ENHANCED -> R.string.voice_quality_enhanced
    VoiceQuality.PREMIUM -> R.string.voice_quality_premium
}
