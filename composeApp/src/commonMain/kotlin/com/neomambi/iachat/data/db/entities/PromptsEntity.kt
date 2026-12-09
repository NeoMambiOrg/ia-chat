// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Single-row table holding the active system + repeat prompts. The fixed
 * primary key [SINGLETON_KEY] guarantees only one row ever exists — upserts
 * effectively overwrite whatever was there.
 *
 * Backed by [com.neomambi.iachat.data.remote.dto.ModelManifestDto] fields:
 * - `system`  → applied as the engine's system instruction on every model load
 * - `repeat`  → prepended to the prompt when the user hits Regenerar
 */
@Entity(tableName = "prompts")
data class PromptsEntity(
    @PrimaryKey val key: String = SINGLETON_KEY,
    val systemPrompt: String,
    val repeatPrompt: String,
    /** Wall-clock ms when this row was last written. */
    val updatedAt: Long,
) {
    companion object {
        const val SINGLETON_KEY = "active"
    }
}
