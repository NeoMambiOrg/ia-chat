// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "document_vectors",
    indices = [Index("conversationId"), Index("createdAt")],
)
data class DocumentVectorEntity(
    @PrimaryKey val id: String,
    val conversationId: String?,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val chunkCount: Int,
    val createdAt: Long,
)
