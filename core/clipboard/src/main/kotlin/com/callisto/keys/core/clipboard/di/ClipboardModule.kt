package com.callisto.keys.core.clipboard.di

import com.callisto.keys.core.clipboard.datasource.AndroidClipboardDataSource
import com.callisto.keys.core.clipboard.datasource.SystemClipboardDataSource
import com.callisto.keys.core.clipboard.history.ClipboardClock
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ClipboardModule {

    @Binds
    @Singleton
    abstract fun bindSystemClipboardDataSource(
        impl: AndroidClipboardDataSource,
    ): SystemClipboardDataSource

    companion object {
        @Provides
        @Singleton
        fun provideClipboardClock(): ClipboardClock = ClipboardClock { System.currentTimeMillis() }
    }
}
