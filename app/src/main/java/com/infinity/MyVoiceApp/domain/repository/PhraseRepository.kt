package com.infinity.MyVoiceApp.domain.repository

import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

interface PhraseRepository {
    fun observePhrases(): Flow<ImmutableList<QuickPhrase>>
    suspend fun save(text: String, preferredLanguage: String?)
    suspend fun remove(id: String)
}
