package com.infinity.MyVoiceApp.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [PhraseEntity::class], version = 1, exportSchema = true)
abstract class MyVoiceDatabase : RoomDatabase() {
    abstract fun phraseDao(): PhraseDao
}
