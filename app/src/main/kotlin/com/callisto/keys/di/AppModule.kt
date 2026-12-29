package com.callisto.keys.di

import android.util.Log
import com.callisto.keys.BuildConfig
import com.callisto.keys.core.common.CallistoLogger
import com.callisto.keys.core.common.DefaultDispatcherProvider
import com.callisto.keys.core.common.DispatcherProvider
import com.callisto.keys.core.common.SystemTimeProvider
import com.callisto.keys.core.common.TimeProvider
import com.callisto.keys.core.common.security.SafeDiagnosticLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = DefaultDispatcherProvider()

    @Provides
    @Singleton
    fun provideTimeProvider(): TimeProvider = SystemTimeProvider()

    @Provides
    @Singleton
    fun provideCallistoLogger(): CallistoLogger = SafeDiagnosticLogger(
        object : CallistoLogger {
            override fun debug(tag: String, message: String) {
                if (BuildConfig.DEBUG) {
                    Log.d(tag, message)
                }
            }

            override fun warn(tag: String, message: String, throwable: Throwable?) {
                if (BuildConfig.DEBUG) {
                    Log.w(tag, message, throwable)
                }
            }

            override fun error(tag: String, message: String, throwable: Throwable?) {
                if (BuildConfig.DEBUG) {
                    Log.e(tag, message, throwable)
                }
            }
        },
    )
}
