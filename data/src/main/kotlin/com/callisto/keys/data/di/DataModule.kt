package com.callisto.keys.data.di

import android.content.Context
import androidx.room.Room
import com.callisto.keys.core.ai.provider.AIProvider
import com.callisto.keys.core.ai.provider.DisabledAIProvider
import com.callisto.keys.core.ai.ranking.SuggestionPersonalizationHook
import com.callisto.keys.core.ai.repository.DefaultSuggestionRepository
import com.callisto.keys.core.ai.repository.PersonalDictionaryRepository
import com.callisto.keys.core.ai.repository.SuggestionRepository
import com.callisto.keys.core.clipboard.repository.ClipboardHistoryRepository
import com.callisto.keys.core.clipboard.repository.TextSnippetRepository
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.performance.KeyboardStartupMetrics
import com.callisto.keys.core.language.dictionary.OfflineWordCandidateProvider
import com.callisto.keys.core.language.dictionary.WordCandidateProvider
import com.callisto.keys.core.language.engine.RuleBasedSinhalaTransliterationEngine
import com.callisto.keys.core.language.engine.TransliterationEngine
import com.callisto.keys.core.language.repository.SinhalaDictionaryRepository
import com.callisto.keys.core.media.repository.EmojiRepository
import com.callisto.keys.core.media.repository.GifRepository
import com.callisto.keys.core.media.repository.StickerRepository
import com.callisto.keys.core.personalization.domain.engine.SuggestionRankingPersonalizer
import com.callisto.keys.core.personalization.domain.repository.TypingBehaviorRepository
import com.callisto.keys.data.local.CallistoDatabase
import com.callisto.keys.data.local.CorruptionRecoveringOpenHelperFactory
import com.callisto.keys.data.local.ClipboardHistoryDao
import com.callisto.keys.data.local.CustomThemeDao
import com.callisto.keys.data.local.EmojiUsageDao
import com.callisto.keys.data.local.GifItemDao
import com.callisto.keys.data.local.ImportedStickerDao
import com.callisto.keys.data.local.KeyboardBackgroundImageStorage
import com.callisto.keys.data.local.PersonalizationDao
import com.callisto.keys.data.local.PersonalDictionaryDao
import com.callisto.keys.data.local.SinhalaDictionaryDao
import com.callisto.keys.data.local.StickerUsageDao
import com.callisto.keys.data.local.TextSnippetDao
import com.callisto.keys.data.repository.AndroidImeStatusRepository
import com.callisto.keys.data.repository.KeyboardPreferencesRepositoryImpl
import com.callisto.keys.data.repository.RoomClipboardHistoryRepository
import com.callisto.keys.data.repository.RoomEmojiRepository
import com.callisto.keys.data.repository.RoomGifRepository
import com.callisto.keys.data.repository.RoomPersonalDictionaryRepository
import com.callisto.keys.data.repository.RoomSinhalaDictionaryRepository
import com.callisto.keys.data.repository.RoomStickerRepository
import com.callisto.keys.data.repository.RoomTextSnippetRepository
import com.callisto.keys.data.repository.RoomThemeRepository
import com.callisto.keys.data.repository.RoomTypingBehaviorRepository
import com.callisto.keys.domain.repository.ImeStatusRepository
import com.callisto.keys.domain.repository.KeyboardPreferencesRepository
import com.callisto.keys.keyboard.theme.repository.BackgroundImageImporter
import com.callisto.keys.keyboard.theme.repository.ThemeRepository
import com.callisto.keys.keyboard.swipe.data.repository.SwipeDictionaryRepositoryImpl
import com.callisto.keys.keyboard.swipe.domain.decoder.DefaultSwipeDecoder
import com.callisto.keys.keyboard.swipe.domain.decoder.SwipeDecoder
import com.callisto.keys.keyboard.swipe.domain.repository.SwipeDictionaryRepository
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

    @Binds
    @Singleton
    abstract fun bindThemeRepository(
        impl: RoomThemeRepository,
    ): ThemeRepository

    @Binds
    @Singleton
    abstract fun bindBackgroundImageImporter(
        impl: KeyboardBackgroundImageStorage,
    ): BackgroundImageImporter

    @Binds
    @Singleton
    abstract fun bindPersonalDictionaryRepository(
        impl: RoomPersonalDictionaryRepository,
    ): PersonalDictionaryRepository

    @Binds
    @Singleton
    abstract fun bindAiProvider(
        impl: DisabledAIProvider,
    ): AIProvider

    @Binds
    @Singleton
    abstract fun bindSuggestionRepository(
        impl: DefaultSuggestionRepository,
    ): SuggestionRepository

    @Binds
    @Singleton
    abstract fun bindClipboardHistoryRepository(
        impl: RoomClipboardHistoryRepository,
    ): ClipboardHistoryRepository

    @Binds
    @Singleton
    abstract fun bindTextSnippetRepository(
        impl: RoomTextSnippetRepository,
    ): TextSnippetRepository

    @Binds
    @Singleton
    abstract fun bindEmojiRepository(
        impl: RoomEmojiRepository,
    ): EmojiRepository

    @Binds
    @Singleton
    abstract fun bindGifRepository(
        impl: RoomGifRepository,
    ): GifRepository

    @Binds
    @Singleton
    abstract fun bindStickerRepository(
        impl: RoomStickerRepository,
    ): StickerRepository

    @Binds
    @Singleton
    abstract fun bindSwipeDictionaryRepository(
        impl: SwipeDictionaryRepositoryImpl,
    ): SwipeDictionaryRepository

    @Binds
    @Singleton
    abstract fun bindSwipeDecoder(
        impl: DefaultSwipeDecoder,
    ): SwipeDecoder

    @Binds
    @Singleton
    abstract fun bindTypingBehaviorRepository(
        impl: RoomTypingBehaviorRepository,
    ): TypingBehaviorRepository

    @Binds
    @Singleton
    abstract fun bindSuggestionPersonalizationHook(
        impl: SuggestionRankingPersonalizer,
    ): SuggestionPersonalizationHook

    companion object {
        @Provides
        @Singleton
        fun provideCallistoDatabase(
            @ApplicationContext context: Context,
            logger: CallistoLogger,
            startupMetrics: KeyboardStartupMetrics,
        ): CallistoDatabase = Room.databaseBuilder(
            context,
            CallistoDatabase::class.java,
            "callisto_keys.db",
        ).openHelperFactory(
            CorruptionRecoveringOpenHelperFactory(
                logger = logger,
                startupMetrics = startupMetrics,
            ),
        ).addMigrations(
            CallistoDatabase.MIGRATION_1_2,
            CallistoDatabase.MIGRATION_2_3,
            CallistoDatabase.MIGRATION_3_4,
            CallistoDatabase.MIGRATION_4_5,
            CallistoDatabase.MIGRATION_5_6,
        ).build()

        @Provides
        fun provideSinhalaDictionaryDao(
            database: CallistoDatabase,
        ): SinhalaDictionaryDao = database.sinhalaDictionaryDao()

        @Provides
        fun provideCustomThemeDao(
            database: CallistoDatabase,
        ): CustomThemeDao = database.customThemeDao()

        @Provides
        fun providePersonalDictionaryDao(
            database: CallistoDatabase,
        ): PersonalDictionaryDao = database.personalDictionaryDao()

        @Provides
        fun provideClipboardHistoryDao(
            database: CallistoDatabase,
        ): ClipboardHistoryDao = database.clipboardHistoryDao()

        @Provides
        fun provideTextSnippetDao(
            database: CallistoDatabase,
        ): TextSnippetDao = database.textSnippetDao()

        @Provides
        fun provideEmojiUsageDao(
            database: CallistoDatabase,
        ): EmojiUsageDao = database.emojiUsageDao()

        @Provides
        fun provideGifItemDao(
            database: CallistoDatabase,
        ): GifItemDao = database.gifItemDao()

        @Provides
        fun provideStickerUsageDao(
            database: CallistoDatabase,
        ): StickerUsageDao = database.stickerUsageDao()

        @Provides
        fun provideImportedStickerDao(
            database: CallistoDatabase,
        ): ImportedStickerDao = database.importedStickerDao()

        @Provides
        fun providePersonalizationDao(
            database: CallistoDatabase,
        ): PersonalizationDao = database.personalizationDao()
    }
}
