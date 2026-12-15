package com.mkiperszmid.currencyconverter.db

import androidx.room.Entity

@Entity(tableName = "currencyExchanges", primaryKeys = ["base", "quote"])
data class CurrencyExchangeEntity(
    val base: String,
    val date: String,
    val quote: String,
    val rate: Double
)
