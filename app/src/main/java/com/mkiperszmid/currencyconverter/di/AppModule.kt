package com.mkiperszmid.currencyconverter.di

import com.mkiperszmid.currencyconverter.CacheConfig
import com.mkiperszmid.currencyconverter.TimeProvider
import com.mkiperszmid.currencyconverter.network.ConnectivityManagerNetworkMonitor
import com.mkiperszmid.currencyconverter.network.NetworkMonitor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Suppress("UNUSED") // only for Hilt DI
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    fun provideCacheConfig(): CacheConfig = CacheConfig(maxCachedPairs = 20)

    @Provides
    fun provideTimeProvider(): TimeProvider = TimeProvider { System.currentTimeMillis() }

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

@Suppress("UNUSED") // only for Hilt DI
@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkMonitorModule {
    @Binds
    abstract fun bindNetworkMonitor(impl: ConnectivityManagerNetworkMonitor): NetworkMonitor
}
