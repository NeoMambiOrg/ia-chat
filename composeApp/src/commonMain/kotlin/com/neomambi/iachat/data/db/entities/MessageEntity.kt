// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [Index("conversationId"), Index(value = ["conversationId", "createdAt"])],
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,                   // "USER" | "ASSISTANT" | "SYSTEM"
    val content: String,
    val isPartial: Boolean = false,
    val errorMessage: String? = null,
    val attachmentsJson: String? = null,
    /** JSON array of alternative response variants. Null when only one response exists. */
    val variantsJson: String? = null,
    /** Index into the variants list — points to the currently displayed answer. */
    val selectedVariantIndex: Int = 0,
    val createdAt: Long,
    /** JSON-serialized [com.neomambi.iachat.domain.model.MessageStats]; null for user
     * messages and partial/errored assistant messages. */
    val statsJson: String? = null,
)
