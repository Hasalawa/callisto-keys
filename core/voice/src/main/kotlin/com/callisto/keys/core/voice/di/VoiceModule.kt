package com.callisto.keys.core.voice.di

import com.callisto.keys.core.voice.permission.AndroidVoicePermissionManager
import com.callisto.keys.core.voice.permission.VoicePermissionManager
import com.callisto.keys.core.voice.provider.AndroidSpeechRecognitionProvider
import com.callisto.keys.core.voice.provider.SpeechRecognitionProvider
import com.callisto.keys.core.voice.repository.DefaultVoiceInputRepository
import com.callisto.keys.core.voice.repository.VoiceInputRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VoiceModule {

    @Binds
    @Singleton
    abstract fun bindSpeechRecognitionProvider(
        impl: AndroidSpeechRecognitionProvider,
    ): SpeechRecognitionProvider

    @Binds
    @Singleton
    abstract fun bindVoicePermissionManager(
        impl: AndroidVoicePermissionManager,
    ): VoicePermissionManager

    @Binds
    @Singleton
    abstract fun bindVoiceInputRepository(
        impl: DefaultVoiceInputRepository,
    ): VoiceInputRepository
}
