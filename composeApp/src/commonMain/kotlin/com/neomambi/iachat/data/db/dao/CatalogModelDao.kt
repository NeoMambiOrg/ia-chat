// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.neomambi.iachat.data.db.entities.CatalogModelEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogModelDao {
    @Query("SELECT * FROM catalog_models ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CatalogModelEntity>>

    @Query("SELECT COUNT(*) FROM catalog_models")
    suspend fun count(): Int

    @Query("SELECT id FROM catalog_models")
    suspend fun allIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CatalogModelEntity>)

    @Query("DELETE FROM catalog_models WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    /**
     * Replaces the catalog wholesale with the given set, atomically: rows
     * absent from [incoming] are deleted (the upstream removed them), and the
     * remaining rows are upserted so any metadata changes (size, description,
     * defaults) get picked up.
     *
     * Doing this in a single transaction keeps observers from briefly seeing
     * an empty list between the delete and the re-insert.
     */
    @Transaction
    suspend fun replaceAll(incoming: List<CatalogModelEntity>) {
        val incomingIds = incoming.map { it.id }.toSet()
        val existingIds = allIds()
        val toDelete = existingIds.filterNot { it in incomingIds }
        if (toDelete.isNotEmpty()) deleteByIds(toDelete)
        if (incoming.isNotEmpty()) upsertAll(incoming)
    }
}
