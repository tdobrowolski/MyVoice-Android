package com.infinity.MyVoiceApp.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "phrases")
data class PhraseEntity(
    @PrimaryKey val id: String,
    val phrase: String,
    val createdAt: Long,
    val preferredLanguage: String?,
)
