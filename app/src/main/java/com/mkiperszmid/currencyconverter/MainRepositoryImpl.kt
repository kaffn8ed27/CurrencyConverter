package com.mkiperszmid.currencyconverter

import android.util.Log
import com.mkiperszmid.currencyconverter.db.CurrencyDao
import com.mkiperszmid.currencyconverter.db.CurrencyEntity
import com.mkiperszmid.currencyconverter.db.CurrencyExchangeDao
import com.mkiperszmid.currencyconverter.db.CurrencyExchangeEntity
import com.mkiperszmid.currencyconverter.db.toEntity
import com.mkiperszmid.currencyconverter.network.NetworkMonitor
import com.mkiperszmid.currencyconverter.network.OfflineException
import com.mkiperszmid.currencyconverter.networkmodels.CurrenciesResponse
import com.mkiperszmid.currencyconverter.networkmodels.CurrencyExchangeResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

// Singleton so the per-session bookkeeping below is shared for the whole app process
@Singleton
class MainRepositoryImpl @Inject constructor(
    private val httpClient: HttpClient,
    private val currencyDao: CurrencyDao,
    private val currencyExchangeDao: CurrencyExchangeDao,
    private val cacheConfig: CacheConfig,
    private val timeProvider: TimeProvider,
    private val networkMonitor: NetworkMonitor
) : MainRepository {

    companion object {
        private const val BASE_URL = "https://api.frankfurter.dev/v2/"
        private const val CURRENCIES_PATH = "currencies"
        private const val EXCHANGE_PATH = "rate/"

        /** Direction-agnostic key, so USD→GBP and GBP→USD are the same pair. */
        private fun pairKey(a: String, b: String): String = if (a <= b) "$a/$b" else "$b/$a"
    }

    /** Pairs whose rates have already been fetched during this app session. */
    private val refreshedThisSession: MutableSet<String> = ConcurrentHashMap.newKeySet()

    override suspend fun getCurrencyExchange(from: String, to: String): Flow<CurrencyExchangeEntity?> =
        currencyExchangeDao.getExchange(base = from, quote = to)

    override suspend fun selectPair(from: String, to: String): Result<Unit> {
        // Count the selection as a use even if the network call below fails (e.g. offline)
        val touchedRows = currencyExchangeDao.touchPair(from, to, timeProvider.now())
        val isFullyCached = touchedRows == 2 // both directions present
        val key = pairKey(from, to)
        // Rates are refreshed at most once per session; re-selecting a fresh pair is free.
        // (Also checks the pair is still cached, in case it was evicted since.)
        if (isFullyCached && key in refreshedThisSession) return Result.success(Unit)
        if (!networkMonitor.isOnline.value) return Result.failure(OfflineException())
        return try {
            // store both current exchange & inverse so that swap button also works offline
            val url = "$BASE_URL$EXCHANGE_PATH$from/$to"
            val response = httpClient.get("$BASE_URL$EXCHANGE_PATH$from/$to")
            Log.d(this.javaClass.simpleName, "exchange URL: $url")
            val inverseResponse = httpClient.get("$BASE_URL$EXCHANGE_PATH$to/$from")
            val body = response.body<CurrencyExchangeResponse>()
            val inverseBody = inverseResponse.body<CurrencyExchangeResponse>()
            // Add each new exchange to the db as they are fetched
            val now = timeProvider.now()
            currencyExchangeDao.insertAndEvict(
                listOf(body.toEntity(now), inverseBody.toEntity(now)),
                cacheConfig.maxCachedPairs
            )
            refreshedThisSession += key
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // TODO: Future enhancement - when offline, filter list of available currencies to only those
    //  with an exchange stored locally
    override suspend fun getCurrencies(): Flow<List<CurrencyEntity>> = currencyDao.getAll()

    override suspend fun refreshCurrencies(): Result<Unit> {
        return try {
            val url = "$BASE_URL$CURRENCIES_PATH"
            Log.d(this.javaClass.simpleName, "currencies URL: $url")
            val response = httpClient.get("$BASE_URL$CURRENCIES_PATH")
            val body = response.body<List<CurrenciesResponse>>()
            currencyDao.insertAll(body.map { it.toEntity() })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
