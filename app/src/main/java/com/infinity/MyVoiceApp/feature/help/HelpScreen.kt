package com.infinity.MyVoiceApp.feature.help

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import com.infinity.MyVoiceApp.R
import com.infinity.MyVoiceApp.core.theme.CardCornerShape
import com.infinity.MyVoiceApp.core.theme.LocalMyVoiceColors
import com.infinity.MyVoiceApp.core.theme.MyVoiceType
import com.infinity.MyVoiceApp.core.ui.SecondaryScreenTopBar
import kotlinx.coroutines.launch

private enum class HelpTopic {
    SPEAK_PHRASES, CUSTOMIZE_SPEAK, CHANGE_VOICE, DOWNLOAD_VOICE, QUICK_ACCESS
}

@Composable
fun HelpScreen(onNavigateBack: () -> Unit) {
    var expandedTopic by remember { mutableStateOf<HelpTopic?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val screenTitle = stringResource(R.string.nav_title_help)

    Scaffold(
        modifier = Modifier.semantics { paneTitle = screenTitle },
        topBar = {
            SecondaryScreenTopBar(
                title = screenTitle,
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp),
        ) {
            itemsIndexed(HelpTopic.entries, key = { _, topic -> topic.name }) { index, topic ->
                HelpCard(
                    title = stringResource(topicTitleRes(topic)),
                    expanded = expandedTopic == topic,
                    onToggle = {
                        val isExpanding = expandedTopic != topic
                        expandedTopic = if (isExpanding) topic else null
                        if (isExpanding) {
                            scope.launch { listState.animateScrollToItem(index) }
                        }
                    },
                    modifier = Modifier.padding(bottom = 12.dp),
                ) {
                    HelpBody(topic)
                }
            }
        }
    }
}

@Composable
private fun HelpCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    body: @Composable () -> Unit,
) {
    val colors = LocalMyVoiceColors.current
    val chevronRotation by animateFloatAsState(targetValue = if (expanded) 90f else 0f, label = "chevronRotation")
    val clickLabel = stringResource(if (expanded) R.string.a11y_collapse else R.string.a11y_expand)
    val expansionState = stringResource(if (expanded) R.string.a11y_state_expanded else R.string.a11y_state_collapsed)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardCornerShape,
        colors = CardDefaults.cardColors(containerColor = colors.white),
    ) {
        Column {
            // The padding sits inside the clickable so the whole header is the touch target and the
            // ripple / keyboard-focus highlight covers it (the Card clips it to the top corners).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { stateDescription = expansionState }
                    .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MyVoiceType.sectionHeader,
                    color = colors.black,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.blueLight),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.blueDark,
                        modifier = Modifier.rotate(chevronRotation),
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    body()
                }
            }
        }
    }
}

@Composable
private fun HelpBody(topic: HelpTopic) {
    val colors = LocalMyVoiceColors.current
    val text = if (topic == HelpTopic.DOWNLOAD_VOICE) {
        AnnotatedString.fromHtml(stringResource(R.string.help_topic_download_voice_body))
    } else {
        AnnotatedString(stringResource(topicBodyRes(topic)))
    }
    Text(text = text, style = MyVoiceType.subheadline, color = colors.black)
}

private fun topicTitleRes(topic: HelpTopic) = when (topic) {
    HelpTopic.SPEAK_PHRASES -> R.string.help_topic_speak_phrases_title
    HelpTopic.CUSTOMIZE_SPEAK -> R.string.help_topic_customize_speak_title
    HelpTopic.CHANGE_VOICE -> R.string.help_topic_change_voice_title
    HelpTopic.DOWNLOAD_VOICE -> R.string.help_topic_download_voice_title
    HelpTopic.QUICK_ACCESS -> R.string.help_topic_quick_access_title
}

private fun topicBodyRes(topic: HelpTopic) = when (topic) {
    HelpTopic.SPEAK_PHRASES -> R.string.help_topic_speak_phrases_body
    HelpTopic.CUSTOMIZE_SPEAK -> R.string.help_topic_customize_speak_body
    HelpTopic.CHANGE_VOICE -> R.string.help_topic_change_voice_body
    HelpTopic.DOWNLOAD_VOICE -> R.string.help_topic_download_voice_body
    HelpTopic.QUICK_ACCESS -> R.string.help_topic_quick_access_body
}
