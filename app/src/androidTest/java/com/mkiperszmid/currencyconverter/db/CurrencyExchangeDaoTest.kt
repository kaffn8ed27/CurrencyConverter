package com.mkiperszmid.currencyconverter.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CurrencyExchangeDaoTest {
    // Independent of the app's configured cap; the DAO takes the limit as a parameter
    private val maxPairs = 3
    private lateinit var db: AppDatabase
    private lateinit var dao: CurrencyExchangeDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java
        ).build()
        dao = db.currencyExchangeDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun insertingPastCapacity_evictsLeastRecentlyUsedPair() = runBlocking {
        // pairs USD/C0 … USD/C3, inserted with increasing timestamps
        repeat(maxPairs + 1) { insertPair("USD", "C$it", at = it.toLong()) }

        val keys = pairKeys()
        assertEquals(maxPairs, keys.size)
        assertFalse("oldest pair should be evicted", "C0/USD" in keys)
        assertTrue("C$maxPairs/USD" in keys)
        // both directions of each survivor remain
        assertEquals(maxPairs * 2, dao.getAll().first().size)
    }

    @Test
    fun touchingAPair_protectsItFromEviction() = runBlocking {
        repeat(maxPairs) { insertPair("USD", "C$it", at = it.toLong()) }

        dao.touchPair("C0", "USD", now = 100) // either argument order works
        insertPair("USD", "NEW", at = 101)

        val keys = pairKeys()
        assertTrue("touched pair should survive", "C0/USD" in keys)
        assertFalse("next-oldest pair should be evicted", "C1/USD" in keys)
    }

    @Test
    fun touchPair_updatesBothDirections() = runBlocking {
        insertPair("USD", "GBP", at = 1)

        dao.touchPair("USD", "GBP", now = 50)

        assertTrue(dao.getAll().first().all { it.lastAccessed == 50L })
    }

    @Test
    fun reinsertingCachedPair_doesNotEvictAnything() = runBlocking {
        repeat(maxPairs) { insertPair("USD", "C$it", at = it.toLong()) }

        insertPair("USD", "C5", at = 100)

        assertEquals(maxPairs, pairKeys().size)
    }

    private suspend fun insertPair(a: String, b: String, at: Long) {
        dao.insertAndEvict(
            listOf(
                CurrencyExchangeEntity(base = a, date = "2026-12-15", quote = b, rate = 2.0, lastAccessed = at),
                CurrencyExchangeEntity(base = b, date = "2026-12-15", quote = a, rate = 0.5, lastAccessed = at)
            ),
            maxPairs
        )
    }

    private suspend fun pairKeys(): Set<String> =
        dao.getAll().first().map { listOf(it.base, it.quote).sorted().joinToString("/") }.toSet()
}
