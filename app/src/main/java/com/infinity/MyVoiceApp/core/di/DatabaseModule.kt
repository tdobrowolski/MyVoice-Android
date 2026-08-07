package com.infinity.MyVoiceApp.core.di

import android.content.Context
import androidx.room.Room
import com.infinity.MyVoiceApp.data.db.MyVoiceDatabase
import com.infinity.MyVoiceApp.data.db.PhraseDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MyVoiceDatabase =
        Room.databaseBuilder(context, MyVoiceDatabase::class.java, "myvoice.db").build()

    @Provides
    fun providePhraseDao(database: MyVoiceDatabase): PhraseDao = database.phraseDao()
}
