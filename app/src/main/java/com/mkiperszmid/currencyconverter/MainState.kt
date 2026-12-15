package com.mkiperszmid.currencyconverter

import java.math.BigDecimal

data class MainState(
    val currencies: List<String> = emptyList(),
    val amountToConvert: String = "",
    val currencyToConvert: String = "USD",
    val amountToQuote: String = "",
    val currencyToQuote: String = "ARS",
    val rate: BigDecimal? = null,
    val errorMessage: String? = null
)