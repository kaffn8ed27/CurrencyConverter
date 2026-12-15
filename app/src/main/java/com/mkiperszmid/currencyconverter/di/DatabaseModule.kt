package com.mkiperszmid.currencyconverter.di

import android.content.Context
import androidx.room.Room
import com.mkiperszmid.currencyconverter.db.AppDatabase
import com.mkiperszmid.currencyconverter.db.CurrencyDao
import com.mkiperszmid.currencyconverter.db.CurrencyExchangeDao
import com.mkiperszmid.currencyconverter.db.MIGRATION_1_2
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    @Singleton
    fun provideCurrencyDao(db: AppDatabase): CurrencyDao = db.currencyDao()

    @Provides
    @Singleton
    fun provideCurrencyExchangeDao(db: AppDatabase): CurrencyExchangeDao = db.currencyExchangeDao()
}