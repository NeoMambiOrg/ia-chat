// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import org.koin.core.context.GlobalContext
import org.koin.mp.KoinPlatform

actual fun roomDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val context: Context = KoinPlatform.getKoin().get()
    val dbFile = context.getDatabasePath("iachat.db")
    return Room.databaseBuilder<AppDatabase>(
        context = context.applicationContext,
        name = dbFile.absolutePath,
    )
        .setDriver(BundledSQLiteDriver())
        .addMigrations(*ALL_MIGRATIONS)
        // v1 → v2 added document_vectors / document_chunks. We don't yet ship a
        // migration, so wipe + recreate. The user's data lives in models +
        // conversations only at this point and the runtime can be reseeded.
        .fallbackToDestructiveMigration(dropAllTables = true)
}
