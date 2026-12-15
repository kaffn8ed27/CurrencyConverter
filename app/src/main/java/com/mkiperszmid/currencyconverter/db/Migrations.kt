package com.mkiperszmid.currencyconverter.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v1 → v2: adds `lastAccessed` to `currencyExchanges` for LRU eviction.
 *
 * Two different schemas shipped as "version 1":
 *  - early builds had only the `currencies` table;
 *  - later builds also had `currencyExchanges` (without `lastAccessed`).
 * Handle both: add the column if the table exists, otherwise create the table in its v2 shape.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        if (db.tableExists("currencyExchanges")) {
            db.execSQL("ALTER TABLE `currencyExchanges` ADD COLUMN `lastAccessed` INTEGER NOT NULL DEFAULT 0")
        } else {
            // Must match Room's generated v2 schema exactly (see app/schemas/.../2.json).
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `currencyExchanges` (" +
                    "`base` TEXT NOT NULL, `date` TEXT NOT NULL, `quote` TEXT NOT NULL, " +
                    "`rate` REAL NOT NULL, `lastAccessed` INTEGER NOT NULL DEFAULT 0, " +
                    "PRIMARY KEY(`base`, `quote`))"
            )
        }
    }
}

private fun SupportSQLiteDatabase.tableExists(name: String): Boolean =
    query("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name)).use {
        it.moveToFirst()
    }
