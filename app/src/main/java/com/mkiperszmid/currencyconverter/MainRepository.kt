package com.mkiperszmid.currencyconverter

import com.mkiperszmid.currencyconverter.db.CurrencyEntity
import com.mkiperszmid.currencyconverter.db.CurrencyExchangeEntity
import kotlinx.coroutines.flow.Flow

interface MainRepository {

    suspend fun getCurrencyExchange(from: String, to: String): Flow<CurrencyExchangeEntity?>

    /**
     * Records that the user picked this pair (for LRU) and, if possible, fetches fresh rates for
     * both directions. Fails if the rates couldn't be fetched; cached rates are still readable.
     */
    suspend fun selectPair(from: String, to: String): Result<Unit>

    suspend fun getCurrencies(): Flow<List<CurrencyEntity>>

    /**
     * Refreshes the currencies list and every cached pair's rates, without affecting LRU order.
     * Succeeds if anything was refreshed; fails only if nothing could be.
     */
    suspend fun refreshAll(): Result<Unit>
}
