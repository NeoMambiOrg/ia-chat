// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db

import androidx.room.execSQL
import androidx.room.useWriterConnection
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSUserDefaults

/**
 * iOS can move the app's data container (its path embeds a UUID) when the
 * app is updated or restored from a backup. Models and attachments are
 * stored by absolute path, so after a move every stored path points into the
 * old container. This rewrites the prefix once per move.
 */
internal object ContainerPathMigration {
    private const val KEY = "iachat.containerRoot"

    suspend fun run(db: AppDatabase) {
        val defaults = NSUserDefaults.standardUserDefaults
        val current = NSHomeDirectory()
        val previous = defaults.stringForKey(KEY)
        if (previous != null && previous != current) {
            runCatching {
                db.useWriterConnection { connection ->
                    connection.execSQL(
                        "UPDATE models SET localPath = REPLACE(localPath, '${previous.sql()}', '${current.sql()}')",
                    )
                    connection.execSQL(
                        "UPDATE messages SET attachmentsJson = REPLACE(attachmentsJson, '${previous.sql()}', '${current.sql()}') " +
                            "WHERE attachmentsJson IS NOT NULL",
                    )
                }
                println("[ContainerPathMigration] rebased paths $previous -> $current")
            }.onFailure { println("[ContainerPathMigration] failed: ${it.message}") }
        }
        defaults.setObject(current, forKey = KEY)
    }

    private fun String.sql(): String = replace("'", "''")
}
