package com.infinity.MyVoiceApp.core.di

import com.infinity.MyVoiceApp.domain.repository.PhraseRepository
import com.infinity.MyVoiceApp.domain.repository.PhraseRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPhraseRepository(impl: PhraseRepositoryImpl): PhraseRepository
}
