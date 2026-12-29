package com.callisto.keys.core.preferences

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesSecurityModule {

    @Binds
    @Singleton
    abstract fun bindSecretStringCipher(
        impl: AndroidKeystoreSecretCipher,
    ): SecretStringCipher
}
