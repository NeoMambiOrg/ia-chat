// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.storage

import com.neomambi.iachat.domain.model.MediaAttachment

interface AttachmentSaver {
    suspend fun saveImagePng(bytes: ByteArray, conversationId: String): Result<MediaAttachment>
    suspend fun saveAudio(
        bytes: ByteArray,
        conversationId: String,
        durationMs: Long?,
        mime: String = "audio/wav",
        displayName: String? = null,
    ): Result<MediaAttachment>
    suspend fun saveDocument(
        bytes: ByteArray,
        displayName: String,
        mime: String,
        conversationId: String,
    ): Result<MediaAttachment>
    suspend fun readBytes(path: String): Result<ByteArray>
    suspend fun readText(path: String, maxBytes: Int = 200_000): Result<String>
}
