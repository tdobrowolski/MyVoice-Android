package com.infinity.MyVoiceApp.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhraseDao {
    @Query("SELECT * FROM phrases ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PhraseEntity>>

    @Insert
    suspend fun insert(entity: PhraseEntity)

    @Query("DELETE FROM phrases WHERE id = :id")
    suspend fun deleteById(id: String)
}
