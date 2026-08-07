package com.infinity.MyVoiceApp.domain.repository

import com.infinity.MyVoiceApp.data.db.PhraseDao
import com.infinity.MyVoiceApp.data.db.PhraseEntity
import com.infinity.MyVoiceApp.domain.model.QuickPhrase
import java.util.UUID
import javax.inject.Inject
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PhraseRepositoryImpl @Inject constructor(
    private val phraseDao: PhraseDao,
) : PhraseRepository {

    override fun observePhrases(): Flow<ImmutableList<QuickPhrase>> =
        phraseDao.observeAll().map { entities -> entities.map(PhraseEntity::toDomain).toPersistentList() }

    override suspend fun save(text: String, preferredLanguage: String?) {
        phraseDao.insert(
            PhraseEntity(
                id = UUID.randomUUID().toString(),
                phrase = text,
                createdAt = System.currentTimeMillis(),
                preferredLanguage = preferredLanguage,
            ),
        )
    }

    override suspend fun remove(id: String) {
        phraseDao.deleteById(id)
    }
}

private fun PhraseEntity.toDomain() = QuickPhrase(
    id = id,
    text = phrase,
    createdAt = createdAt,
    preferredLanguage = preferredLanguage,
)
