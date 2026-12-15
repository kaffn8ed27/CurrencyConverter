package com.mkiperszmid.currencyconverter.db

import android.database.sqlite.SQLiteDatabase
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * There's no exported v1 schema (exportSchema was false), and two different v1 schemas exist
 * in the wild, so each v1 database is built by hand with raw SQL matching what Room generated.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val testDb = "migration-test.db"
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Before
    fun deleteOldDb() {
        context.deleteDatabase(testDb)
    }

    @Test
    fun v1WithoutExchangesTable_migratesTo2() {
        createV1(withExchanges = false)

        val db = helper.runMigrationsAndValidate(testDb, 2, true, MIGRATION_1_2)

        db.query("SELECT isoCode FROM currencies").use {
            assertTrue(it.moveToFirst())
            assertEquals("USD", it.getString(0))
        }
        db.query("SELECT COUNT(*) FROM currencyExchanges").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
    }

    @Test
    fun v1WithExchangesTable_migratesTo2_keepingRows() {
        createV1(withExchanges = true)

        val db = helper.runMigrationsAndValidate(testDb, 2, true, MIGRATION_1_2)

        db.query("SELECT base, quote, rate, lastAccessed FROM currencyExchanges ORDER BY base").use {
            assertEquals(2, it.count)
            it.moveToFirst()
            assertEquals("GBP", it.getString(0))
            assertEquals("USD", it.getString(1))
            assertEquals(1.27, it.getDouble(2), 1e-9)
            assertEquals(0L, it.getLong(3))
        }
    }

    private fun createV1(withExchanges: Boolean) {
        val file = context.getDatabasePath(testDb).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `currencies` (`isoCode` TEXT NOT NULL, " +
                    "`name` TEXT NOT NULL, `symbol` TEXT NOT NULL, PRIMARY KEY(`isoCode`))"
            )
            db.execSQL("INSERT INTO currencies VALUES ('USD', 'United States Dollar', '$')")
            if (withExchanges) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `currencyExchanges` (`base` TEXT NOT NULL, " +
                        "`date` TEXT NOT NULL, `quote` TEXT NOT NULL, `rate` REAL NOT NULL, " +
                        "PRIMARY KEY(`base`, `quote`))"
                )
                db.execSQL("INSERT INTO currencyExchanges VALUES ('USD', '2026-12-14', 'GBP', 0.79)")
                db.execSQL("INSERT INTO currencyExchanges VALUES ('GBP', '2026-12-14', 'USD', 1.27)")
            }
            // Room stores its schema hash here; any value works since the migration rewrites it.
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
            db.execSQL("INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, 'v1')")
            db.version = 1
        }
    }
}
