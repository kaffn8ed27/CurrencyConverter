package com.mkiperszmid.currencyconverter

/** Source of "now" in epoch millis; injectable so tests can control timestamps. */
fun interface TimeProvider {
    fun now(): Long
}
