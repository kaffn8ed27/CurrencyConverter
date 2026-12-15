package com.mkiperszmid.currencyconverter

import android.util.Log
import com.mkiperszmid.currencyconverter.db.CurrencyDao
import com.mkiperszmid.currencyconverter.db.CurrencyEntity
import com.mkiperszmid.currencyconverter.db.CurrencyExchangeDao
import com.mkiperszmid.currencyconverter.db.CurrencyExchangeEntity
import com.mkiperszmid.currencyconverter.db.toEntity
import com.mkiperszmid.currencyconverter.networkmodels.CurrenciesResponse
import com.mkiperszmid.currencyconverter.networkmodels.CurrencyExchangeResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MainRepositoryImpl @Inject constructor(
    private val httpClient: HttpClient,
    private val currencyDao: CurrencyDao,
    private val currencyExchangeDao: CurrencyExchangeDao
) : MainRepository {

    companion object {
        private const val BASE_URL = "https://api.frankfurter.dev/v2/"
        private const val CURRENCIES_PATH = "currencies"
        private const val EXCHANGE_PATH = "rate/"
    }

    override suspend fun getCurrencyExchange(from: String, to: String): Flow<CurrencyExchangeEntity?> =
        currencyExchangeDao.getExchange(base = from, quote = to)

    override suspend fun refreshCurrencyExchange(from: String, to: String): Result<Unit> {
        return try {
            // store both current exchange & inverse so that swap button also works offline
            val url = "$BASE_URL$EXCHANGE_PATH$from/$to"
            val response = httpClient.get("$BASE_URL$EXCHANGE_PATH$from/$to")
            Log.d(this.javaClass.simpleName, "exchange URL: $url")
            val inverseResponse = httpClient.get("$BASE_URL$EXCHANGE_PATH$to/$from")
            val body = response.body<CurrencyExchangeResponse>()
            val inverseBody = inverseResponse.body<CurrencyExchangeResponse>()
            // Add each new exchange to the db as they are fetched
            val now = System.currentTimeMillis()
            currencyExchangeDao.insertExchange(listOf(body.toEntity(now), inverseBody.toEntity(now)))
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
