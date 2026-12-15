package com.mkiperszmid.currencyconverter

import com.mkiperszmid.currencyconverter.db.CurrencyEntity
import com.mkiperszmid.currencyconverter.db.CurrencyExchangeEntity
import kotlinx.coroutines.flow.Flow

interface MainRepository {

    suspend fun getCurrencyExchange(from: String, to: String): Flow<CurrencyExchangeEntity?>

    suspend fun refreshCurrencyExchange(from: String, to: String): Result<Unit>

    suspend fun getCurrencies(): Flow<List<CurrencyEntity>>

    suspend fun refreshCurrencies(): Result<Unit>
}