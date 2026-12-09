// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.neomambi.iachat.data.db.entities.PromptsEntity

@Dao
interface PromptsDao {
    @Query("SELECT * FROM prompts WHERE key = :key LIMIT 1")
    suspend fun get(key: String = PromptsEntity.SINGLETON_KEY): PromptsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PromptsEntity)
}
