// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "models",
    indices = [Index(value = ["name"], unique = true)],
)
data class ModelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val version: String,
    val fileName: String,
    val localPath: String,
    val sizeBytes: Long,
    val source: String,                 // "DOWNLOAD" | "IMPORT"
    val sha256: String?,
    val backend: String,                // "CPU" | "GPU"
    val maxNumTokens: Int,
    val samplerDefaultsJson: String,
    val supportImage: Boolean,
    val supportAudio: Boolean,
    val description: String?,
    val license: String?,
    val createdAt: Long,
)
