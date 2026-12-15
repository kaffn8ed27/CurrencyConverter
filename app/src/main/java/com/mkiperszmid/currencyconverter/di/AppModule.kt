package com.mkiperszmid.currencyconverter.di

import com.mkiperszmid.currencyconverter.CacheConfig
import com.mkiperszmid.currencyconverter.TimeProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun provideCacheConfig(): CacheConfig = CacheConfig(maxCachedPairs = 20)

    @Provides
    fun provideTimeProvider(): TimeProvider = TimeProvider { System.currentTimeMillis() }
}
