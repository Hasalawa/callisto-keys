package com.callisto.keys.core.media.di

import com.callisto.keys.core.media.gif.ConfigurableGifProvider
import com.callisto.keys.core.media.gif.GifProvider
import com.callisto.keys.core.media.manager.MediaClock
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {

    @Binds
    @Singleton
    abstract fun bindGifProvider(
        impl: ConfigurableGifProvider,
    ): GifProvider

    companion object {
        @Provides
        @Singleton
        fun provideMediaClock(): MediaClock = MediaClock { System.currentTimeMillis() }
    }
}
