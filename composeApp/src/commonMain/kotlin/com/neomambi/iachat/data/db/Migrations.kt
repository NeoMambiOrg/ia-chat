// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * v6 → v7: catalogue rows gain the model's SHA-256, Neo Mambí's direct URL and
 * its CAVS hub location. Additive, so conversations and installed models are
 * kept (the destructive fallback would wipe them).
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE catalog_models ADD COLUMN sha256 TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE catalog_models ADD COLUMN directUrl TEXT DEFAULT NULL")
        connection.execSQL("ALTER TABLE catalog_models ADD COLUMN cavsJson TEXT DEFAULT NULL")
    }
}

/** Every migration the app ships, for both platforms' database builders. */
val ALL_MIGRATIONS = arrayOf(MIGRATION_6_7)
