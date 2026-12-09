// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "document_chunks",
    indices = [Index("documentId"), Index("conversationId")],
    foreignKeys = [
        ForeignKey(
            entity = DocumentVectorEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class DocumentChunkEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val conversationId: String?,
    val chunkIndex: Int,
    val text: String,
    /** Float vector serialized as little-endian IEEE-754 bytes (FloatArray * 4 bytes). */
    val embedding: ByteArray,
    val createdAt: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DocumentChunkEntity) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}
