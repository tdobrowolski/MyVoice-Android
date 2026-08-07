package com.infinity.MyVoiceApp.domain.model

data class QuickPhrase(
    val id: String,
    val text: String,
    val createdAt: Long,
    val preferredLanguage: String?,
)
