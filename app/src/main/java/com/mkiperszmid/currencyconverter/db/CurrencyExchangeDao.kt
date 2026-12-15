package com.mkiperszmid.currencyconverter.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrencyExchangeDao {
    @Query("SELECT * FROM currencyExchanges ORDER BY base ASC")
    fun getAll(): Flow<List<CurrencyExchangeEntity>>

    @Query("SELECT * FROM currencyExchanges WHERE base == :base AND quote == :quote LIMIT 1")
    fun getExchange(base: String, quote: String): Flow<CurrencyExchangeEntity?>

    @Query("SELECT * FROM currencyExchanges")
    suspend fun getAllOnce(): List<CurrencyExchangeEntity>

    /** Updates a cached rate without changing [CurrencyExchangeEntity.lastAccessed]. */
    @Query("UPDATE currencyExchanges SET rate = :rate, date = :date WHERE base = :base AND quote = :quote")
    suspend fun updateRate(base: String, quote: String, rate: Double, date: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExchange(exchanges: List<CurrencyExchangeEntity>)

    /**
     * Marks both directions of a pair as used now, so it's the last to be evicted.
     * @return the number of rows updated (0 if the pair isn't cached)
     */
    @Query(
        "UPDATE currencyExchanges SET lastAccessed = :now " +
            "WHERE (base = :first AND quote = :second) OR (base = :second AND quote = :first)"
    )
    suspend fun touchPair(first: String, second: String, now: Long): Int

    /**
     * Keeps only the [maxPairs] most recently used pairs. A pair is both directions
     * (USD→GBP and GBP→USD), keyed direction-agnostically so they're kept or evicted together.
     */
    @Query(
        "DELETE FROM currencyExchanges WHERE MIN(base, quote) || '/' || MAX(base, quote) NOT IN (" +
            "SELECT MIN(base, quote) || '/' || MAX(base, quote) AS pairKey FROM currencyExchanges " +
            "GROUP BY pairKey ORDER BY MAX(lastAccessed) DESC LIMIT :maxPairs)"
    )
    suspend fun evictLeastRecentlyUsed(maxPairs: Int)

    @Transaction
    suspend fun insertAndEvict(exchanges: List<CurrencyExchangeEntity>, maxPairs: Int) {
        insertExchange(exchanges)
        evictLeastRecentlyUsed(maxPairs)
    }
}
