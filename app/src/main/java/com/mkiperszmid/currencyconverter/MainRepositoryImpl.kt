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
import kotlinx.coroutines.CancellationException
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
        private const val TAG = "MainRepositoryImpl"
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
        Log.d(TAG, "selectPair: fetching $key")
        return runCatchingCancellable {
            // store both current exchange & inverse so that swap button also works offline
            val body = fetchRate(from, to)
            val inverseBody = fetchRate(to, from)
            val now = timeProvider.now()
            currencyExchangeDao.insertAndEvict(
                listOf(body.toEntity(now), inverseBody.toEntity(now)),
                cacheConfig.maxCachedPairs
            )
            refreshedThisSession += key
        }
    }

    // TODO: Future enhancement - when offline, filter list of available currencies to only those
    //  with an exchange stored locally
    override suspend fun getCurrencies(): Flow<List<CurrencyEntity>> = currencyDao.getAll()

    override suspend fun refreshAll(): Result<Unit> {
        Log.d(TAG, "refreshAll: starting")
        if (!networkMonitor.isOnline.value) return Result.failure(OfflineException())

        val currenciesResult = refreshCurrencies()
        var lastError: Throwable? = currenciesResult.exceptionOrNull()
        var anySucceeded = currenciesResult.isSuccess

        // Update rates in place: a background refresh isn't a "use", so lastAccessed is untouched
        // and nothing is evicted. One failed pair doesn't stop the rest.
        val pairs = currencyExchangeDao.getAllOnce().groupBy { pairKey(it.base, it.quote) }
        for ((key, rows) in pairs) {
            runCatchingCancellable {
                rows.forEach { row ->
                    val fresh = fetchRate(row.base, row.quote)
                    currencyExchangeDao.updateRate(row.base, row.quote, fresh.rate, fresh.date)
                }
                refreshedThisSession += key
            }.onSuccess {
                anySucceeded = true
            }.onFailure {
                lastError = it
                Log.w(TAG, "Couldn't refresh $key", it)
            }
        }
        Log.d(TAG, "refreshAll: ${pairs.size} pairs, anySucceeded=$anySucceeded")

        return if (anySucceeded) Result.success(Unit) else Result.failure(lastError ?: OfflineException())
    }

    private suspend fun refreshCurrencies(): Result<Unit> = runCatchingCancellable {
        val url = "$BASE_URL$CURRENCIES_PATH"
        Log.d(TAG, "currencies URL: $url")
        val body = httpClient.get(url).body<List<CurrenciesResponse>>()
        currencyDao.insertAll(body.map { it.toEntity() })
    }

    private suspend fun fetchRate(base: String, quote: String): CurrencyExchangeResponse {
        return httpClient.get("$BASE_URL$EXCHANGE_PATH$base/$quote").body()
    }

    /** Like [runCatching], but lets coroutine cancellation propagate instead of swallowing it. */
    private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
