package com.callisto.keys.data.di

import com.callisto.keys.data.repository.AndroidImeStatusRepository
import com.callisto.keys.data.repository.KeyboardPreferencesRepositoryImpl
import com.callisto.keys.domain.repository.ImeStatusRepository
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindKeyboardPreferencesRepository(
        impl: KeyboardPreferencesRepositoryImpl,
    ): KeyboardPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindImeStatusRepository(
        impl: AndroidImeStatusRepository,
    ): ImeStatusRepository
}
