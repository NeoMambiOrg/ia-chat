// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.model

data class DocumentVectorInfo(
    val id: String,
    val conversationId: String?,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val chunkCount: Int,
    val createdAt: Long,
)

data class DocumentChunkResult(
    val chunkId: String,
    val documentId: String,
    val documentName: String,
    val chunkIndex: Int,
    val text: String,
    val score: Float,
)
