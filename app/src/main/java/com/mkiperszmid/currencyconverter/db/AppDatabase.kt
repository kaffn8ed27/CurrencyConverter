package com.mkiperszmid.currencyconverter.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CurrencyEntity::class, CurrencyExchangeEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun currencyDao(): CurrencyDao

    abstract fun currencyExchangeDao(): CurrencyExchangeDao
}