package com.mkiperszmid.currencyconverter.db

import com.mkiperszmid.currencyconverter.networkmodels.CurrenciesResponse
import com.mkiperszmid.currencyconverter.networkmodels.CurrencyExchangeResponse

fun CurrenciesResponse.toEntity(): CurrencyEntity = CurrencyEntity(
    isoCode = isoCode,
    name = name,
    symbol = symbol ?: ""
)

fun CurrencyExchangeResponse.toEntity(lastAccessed: Long): CurrencyExchangeEntity = CurrencyExchangeEntity(
    base = base,
    date = date,
    quote = quote,
    rate = rate,
    lastAccessed = lastAccessed
)
