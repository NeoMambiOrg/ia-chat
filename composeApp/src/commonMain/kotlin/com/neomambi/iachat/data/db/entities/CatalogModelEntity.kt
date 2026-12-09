// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persisted shape of a catalog entry — the "browsable model" the user can pick
 * to download. Independent from [ModelEntity] (the installed-locally models)
 * on purpose: removing a model from the upstream manifest must NOT delete the
 * local file the user already downloaded.
 *
 * The schema mirrors [com.neomambi.iachat.data.remote.dto.CatalogModelDto];
 * nested objects (defaultConfig) are flattened into top-level columns since
 * Room handles primitives best, and list fields are stored as JSON strings
 * for the same reason.
 */
@Entity(tableName = "catalog_models")
data class CatalogModelEntity(
    @PrimaryKey val id: String,             // composite of modelId + modelFile, stable across syncs
    val name: String,
    val modelId: String,                    // HuggingFace repo path
    val modelFile: String,
    val description: String?,
    val sizeInBytes: Long,
    val minDeviceMemoryInGb: Int,
    val commitHash: String?,
    val llmSupportImage: Boolean,
    val llmSupportAudio: Boolean,
    // Flattened defaultConfig:
    val configTopK: Int,
    val configTopP: Float,
    val configTemperature: Float,
    val configMaxTokens: Int,
    val configAccelerators: String,
    // JSON-encoded List<String>:
    val taskTypesJson: String,
    val bestForTaskTypesJson: String,
    /** Wall-clock ms when this row was last upserted from a manifest sync. */
    val lastSyncedAt: Long,
)
