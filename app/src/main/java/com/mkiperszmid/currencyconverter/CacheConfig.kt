package com.mkiperszmid.currencyconverter

/**
 * Tunables for the local rate cache.
 *
 * @param maxCachedPairs LRU cap: number of currency pairs (each stored in both directions) kept in the DB.
 */
data class CacheConfig(val maxCachedPairs: Int)
