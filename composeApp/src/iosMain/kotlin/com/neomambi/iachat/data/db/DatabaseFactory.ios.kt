// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.neomambi.freedom.offlineai.platform.IosFiles

actual fun roomDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> =
    // Application Support: persistent and hidden from the Files app, unlike
    // Documents (which is shared so the user can drop model files in).
    Room.databaseBuilder<AppDatabase>(name = "${IosFiles.appSupportDir}/iachat.db")
        .setDriver(BundledSQLiteDriver())
        .addMigrations(*ALL_MIGRATIONS)
        // Same policy as Android: no migrations shipped yet, the catalog is
        // reseeded on start.
        .fallbackToDestructiveMigration(dropAllTables = true)
