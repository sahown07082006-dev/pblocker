package com.rafi.pblocker.data.dns

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * Lightweight, Direct-Boot-safe SQLite domain database (WITHOUT ROWID primary key B-Tree).
 * Paired with an in-memory BloomFilter for sub-millisecond lookups at minimal RAM cost.
 */
class DomainDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext.createDeviceProtectedStorageContext(),
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS $TABLE_DOMAINS (" +
                "$COL_DOMAIN TEXT PRIMARY KEY NOT NULL" +
                ") WITHOUT ROWID"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_DOMAINS")
        onCreate(db)
    }

    fun count(): Int {
        val db = readableDatabase
        db.rawQuery("SELECT COUNT(*) FROM $TABLE_DOMAINS", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun exists(normalizedDomain: String): Boolean {
        val db = readableDatabase
        db.rawQuery(
            "SELECT 1 FROM $TABLE_DOMAINS WHERE $COL_DOMAIN = ? LIMIT 1",
            arrayOf(normalizedDomain)
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    /**
     * Builds an ultra-compact in-memory BloomFilter directly from the SQLite index.
     */
    fun buildBloomFilter(): Pair<BloomFilter, Int> {
        val total = count()
        if (total <= 0) return BloomFilter.empty() to 0

        val builder = BloomFilter.Builder(expectedElements = total, falsePositiveRate = 0.005)
        val db = readableDatabase
        db.rawQuery("SELECT $COL_DOMAIN FROM $TABLE_DOMAINS", null).use { cursor ->
            while (cursor.moveToNext()) {
                builder.add(cursor.getString(0))
            }
        }
        return builder.build() to total
    }

    /**
     * Replaces database contents atomically in a single SQLite transaction using a compiled statement.
     */
    fun replaceFromSources(
        rawStreamProvider: () -> InputStream?,
        cacheFile: File?
    ): Pair<BloomFilter, Int> {
        val db = writableDatabase
        val bloomBuilder = BloomFilter.Builder(expectedElements = 200_000, falsePositiveRate = 0.005)
        var inserted = 0

        db.beginTransaction()
        try {
            db.delete(TABLE_DOMAINS, null, null)
            val stmt = db.compileStatement("INSERT OR IGNORE INTO $TABLE_DOMAINS ($COL_DOMAIN) VALUES (?)")

            fun insertStream(stream: InputStream) {
                stream.use { input ->
                    BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).useLines { lines ->
                        lines.forEach { raw ->
                            val domain = DomainMatcher.parseRuleLine(raw) ?: return@forEach
                            stmt.clearBindings()
                            stmt.bindString(1, domain)
                            if (stmt.executeInsert() != -1L) {
                                bloomBuilder.add(domain)
                                inserted++
                            }
                        }
                    }
                }
            }

            rawStreamProvider()?.let { insertStream(it) }
            if (cacheFile != null && cacheFile.exists() && cacheFile.isFile && cacheFile.length() > 0L) {
                cacheFile.inputStream().let { insertStream(it) }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        // Rebuild right-sized BloomFilter if actual count differs significantly
        return if (inserted in 1..49_999 || inserted > 220_000) {
            buildBloomFilter()
        } else {
            bloomBuilder.build() to inserted
        }
    }

    companion object {
        private const val DB_NAME = "pblocker_domains.db"
        private const val DB_VERSION = 1
        private const val TABLE_DOMAINS = "blocked_domains"
        private const val COL_DOMAIN = "domain"
    }
}
