package com.mkiperszmid.currencyconverter.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrencyExchangeDao {
    @Query("SELECT * FROM currencyExchanges ORDER BY base ASC")
    fun getAll(): Flow<List<CurrencyExchangeEntity>>

    @Query("SELECT * FROM currencyExchanges WHERE base == :base AND quote == :quote LIMIT 1")
    fun getExchange(base: String, quote: String): Flow<CurrencyExchangeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchange(exchanges: List<CurrencyExchangeEntity>)
}