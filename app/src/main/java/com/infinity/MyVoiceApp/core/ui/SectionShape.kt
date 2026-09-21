package com.infinity.MyVoiceApp.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val Large = 16.dp
private val Small = 4.dp

fun sectionShape(index: Int, size: Int): RoundedCornerShape = when {
    size == 1 -> RoundedCornerShape(Large)
    index == 0 -> RoundedCornerShape(topStart = Large, topEnd = Large, bottomStart = Small, bottomEnd = Small)
    index == size - 1 -> RoundedCornerShape(topStart = Small, topEnd = Small, bottomStart = Large, bottomEnd = Large)
    else -> RoundedCornerShape(Small)
}
