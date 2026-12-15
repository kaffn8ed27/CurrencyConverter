package com.mkiperszmid.currencyconverter.db

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "currencyExchanges", primaryKeys = ["base", "quote"])
data class CurrencyExchangeEntity(
    val base: String,
    val date: String,
    val quote: String,
    val rate: Double,
    /** Epoch millis of the last time the user selected this pair; drives LRU eviction. */
    @ColumnInfo(defaultValue = "0")
    val lastAccessed: Long
)
