package com.infinity.MyVoiceApp.feature.voicepicker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType
import com.infinity.MyVoiceApp.core.ui.ModalTopBar
import com.infinity.MyVoiceApp.domain.model.VoiceOption
import com.infinity.MyVoiceApp.domain.model.VoiceQuality

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicePickerScreen(
    onDone: () -> Unit,
    viewModel: VoicePickerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalMyVoiceColors.current
    val listState = rememberLazyListState()

    LaunchedEffect(state.groups, state.selectedVoiceId) {
        val selectedId = state.selectedVoiceId ?: return@LaunchedEffect
        val flatIndex = flattenedIndexOf(state.groups, selectedId) ?: return@LaunchedEffect
        listState.scrollToItem(flatIndex)
        val itemInfo = listState.layoutInfo.visibleItemsInfo.find { it.index == flatIndex }
        if (itemInfo != null) {
            val viewportCenter = listState.layoutInfo.viewportSize.height / 2
            val itemCenter = itemInfo.offset + itemInfo.size / 2
            listState.animateScrollBy((itemCenter - viewportCenter).toFloat())
        }
    }

    Scaffold(
        topBar = { ModalTopBar(title = stringResource(R.string.nav_title_select_voice), onDismiss = onDone) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            TextField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.voice_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.blueDark) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = colors.white,
                    unfocusedContainerColor = colors.white,
                    cursorColor = colors.orangeMain,
                ),
            )

            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                state.groups.forEach { group ->
                    stickyHeader(key = "header_${group.languageDisplay}") {
                        VoiceGroupHeader(text = group.languageDisplay)
                    }
                    items(items = group.voices, key = { it.id }) { voice ->
                        VoiceRow(
                            voice = voice,
                            isSelected = voice.id == state.selectedVoiceId,
                            onClick = {
                                viewModel.onVoiceSelected(voice)
                                onDone()
                            },
                        )
                    }
                }
            }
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
            .height(32.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text = text, style = MyVoiceType.footnote, color = colors.blueDark)
    }
}

@Composable
private fun VoiceRow(voice: VoiceOption, isSelected: Boolean, onClick: () -> Unit) {
    val colors = LocalMyVoiceColors.current
    val qualityColor = if (voice.quality == VoiceQuality.DEFAULT) colors.blueDark else colors.orangeMain
    val networkContentDescription = stringResource(R.string.a11y_voice_requires_network)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.white)
            .semantics(mergeDescendants = true) {}
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = voice.displayName, style = MyVoiceType.subheadline, color = colors.black)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(qualityLabelRes(voice.quality)),
                    style = MyVoiceType.caption,
                    color = qualityColor,
                )
                if (voice.requiresNetwork) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Cloud,
                        contentDescription = networkContentDescription,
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

private fun qualityLabelRes(quality: VoiceQuality) = when (quality) {
    VoiceQuality.DEFAULT -> R.string.voice_quality_default
    VoiceQuality.ENHANCED -> R.string.voice_quality_enhanced
    VoiceQuality.PREMIUM -> R.string.voice_quality_premium
}
