package com.mkiperszmid.currencyconverter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val repo: MainRepository,
    private val reducer: CurrenciesReducer
) : ViewModel() {
    companion object {
        private const val OFFLINE_MESSAGE = "You're offline — showing saved rates"
    }

    var state by mutableStateOf(MainState())
        private set

    init {
        getCurrencies()
        getCurrencyExchange()
    }

    fun onAmountToConvertChange(value: String) {
        val cleanedValue = cleanCurrencyString(value)
        state = state.copy(
            amountToConvert = cleanedValue
        )
        if (value.isBlank() || state.rate == null) return
        val newValue = BigDecimal(cleanedValue).multiply(state.rate).toPlainString()
        state = state.copy(
            amountToQuote = newValue
        )
    }

    fun onAmountToQuoteChange(value: String) {
        state = state.copy(amountToQuote = value)
    }

    fun onCurrencyToConvertChange(currency: String) {
        state = state.copy(currencyToConvert = currency)
        getCurrencyExchange()
    }

    fun onCurrencyToQuoteChange(currency: String) {
        state = state.copy(currencyToQuote = currency)
        getCurrencyExchange()
    }

    fun swapCurrencies() {
        val currencyTemp = state.currencyToConvert
        val amountTemp = state.amountToConvert

        state = state.copy(
            amountToConvert = state.amountToQuote,
            currencyToConvert = state.currencyToQuote,
            amountToQuote = amountTemp,
            currencyToQuote = currencyTemp
        )
        getCurrencyExchange()
    }

    private fun getCurrencies() {
        state = state.copy(errorMessage = null)
        viewModelScope.launch {
            repo.refreshCurrencies().onFailure {
                state = state.copy(errorMessage = OFFLINE_MESSAGE)
            }
        }
        viewModelScope.launch {
            repo.getCurrencies().collect {
                state = state.copy(currencies = reducer.reduceCurrenciesResponse(it))
            }
        }
    }

    private fun getCurrencyExchange() {
        state = state.copy(errorMessage = null)
        viewModelScope.launch {
            repo.refreshCurrencyExchange(
                from = state.currencyToConvert,
                to = state.currencyToQuote
            ).onFailure {
                state = state.copy(errorMessage = OFFLINE_MESSAGE)
            }
            repo.getCurrencyExchange(from = state.currencyToConvert, to = state.currencyToQuote)
                .collect {
                    state = state.copy(
                        rate = it?.rate?.toBigDecimal()
                    )
                }
        }
    }

    private fun cleanCurrencyString(input: String): String = input.replace(Regex("[^\\d.]"), "")
}