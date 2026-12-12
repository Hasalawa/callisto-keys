package com.callisto.keys.data.di

import android.content.Context
import androidx.room.Room
import com.callisto.keys.core.language.dictionary.OfflineWordCandidateProvider
import com.callisto.keys.core.language.dictionary.WordCandidateProvider
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.engine.TransliterationEngine
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.data.local.CallistoDatabase
import com.callisto.keys.data.local.SinhalaDictionaryDao
import com.callisto.keys.data.repository.AndroidImeStatusRepository
import com.callisto.keys.data.repository.KeyboardPreferencesRepositoryImpl
import com.callisto.keys.data.repository.RoomSinhalaDictionaryRepository
import com.callisto.keys.domain.repository.ImeStatusRepository
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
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

    @Binds
    @Singleton
    abstract fun bindSinhalaDictionaryRepository(
        impl: RoomSinhalaDictionaryRepository,
    ): SinhalaDictionaryRepository

    @Binds
    @Singleton
    abstract fun bindTransliterationEngine(
        impl: RuleBasedSinhalaTransliterationEngine,
    ): TransliterationEngine

    @Binds
    @Singleton
    abstract fun bindWordCandidateProvider(
        impl: OfflineWordCandidateProvider,
    ): WordCandidateProvider

    companion object {
        @Provides
        @Singleton
        fun provideCallistoDatabase(
            @ApplicationContext context: Context,
        ): CallistoDatabase = Room.databaseBuilder(
            context,
            CallistoDatabase::class.java,
            "callisto_keys.db",
        ).build()

        @Provides
        fun provideSinhalaDictionaryDao(
            database: CallistoDatabase,
        ): SinhalaDictionaryDao = database.sinhalaDictionaryDao()
    }
}
