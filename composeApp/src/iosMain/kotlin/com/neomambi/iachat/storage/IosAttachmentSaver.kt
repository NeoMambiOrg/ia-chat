// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.storage

import com.neomambi.freedom.offlineai.document.PdfTextExtractor
import com.neomambi.iachat.domain.model.AttachmentType
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.iachat.domain.storage.AttachmentSaver
import com.neomambi.freedom.offlineai.storage.StorageLocator
import com.neomambi.freedom.offlineai.platform.IosFiles
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class IosAttachmentSaver(
    private val storage: StorageLocator,
) : AttachmentSaver {

    override suspend fun saveImagePng(bytes: ByteArray, conversationId: String): Result<MediaAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val path = newFile(conversationId, ext = "png")
            IosFiles.writeBytes(path, bytes)
            MediaAttachment(
                type = AttachmentType.IMAGE,
                path = path,
                mime = "image/png",
                sizeBytes = bytes.size.toLong(),
            )
        }
    }

    override suspend fun saveAudio(
        bytes: ByteArray,
        conversationId: String,
        durationMs: Long?,
        mime: String,
        displayName: String?,
    ): Result<MediaAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val ext = when {
                mime.contains("wav", true) -> "wav"
                mime.contains("mpeg", true) || mime.contains("mp3", true) -> "mp3"
                mime.contains("ogg", true) -> "ogg"
                mime.contains("flac", true) -> "flac"
                mime.contains("m4a", true) || mime.contains("mp4", true) -> "m4a"
                else -> "audio"
            }
            val path = newFile(conversationId, ext = ext)
            IosFiles.writeBytes(path, bytes)
            MediaAttachment(
                type = AttachmentType.AUDIO,
                path = path,
                mime = mime,
                displayName = displayName,
                durationMs = durationMs,
                sizeBytes = bytes.size.toLong(),
            )
        }
    }

    override suspend fun saveDocument(
        bytes: ByteArray,
        displayName: String,
        mime: String,
        conversationId: String,
    ): Result<MediaAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = IosFiles.sanitizeFileName(displayName, fallback = "documento")
            val ext = safeName.substringAfterLast('.', missingDelimiterValue = "txt")
            val path = newFile(conversationId, ext = ext)
            IosFiles.writeBytes(path, bytes)
            MediaAttachment(
                type = AttachmentType.DOCUMENT,
                path = path,
                mime = mime,
                displayName = safeName,
                sizeBytes = bytes.size.toLong(),
            )
        }
    }

    override suspend fun readBytes(path: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching { IosFiles.readBytes(path) }
    }

    override suspend fun readText(path: String, maxBytes: Int): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val limit = maxBytes.coerceAtLeast(1)
            // PDFs are binary — extract real text instead of decoding raw bytes as UTF-8.
            if (PdfTextExtractor.isPdf(path)) {
                return@runCatching PdfTextExtractor.extract(path, maxChars = limit)
            }
            val bytes = IosFiles.readBytes(path)
            val text = bytes.copyOf(minOf(bytes.size, limit)).decodeToString()
            if (bytes.size > limit) {
                text + "\n\n[…archivo truncado a ${limit / 1024} KB…]"
            } else {
                text
            }
        }
    }

    private fun newFile(conversationId: String, ext: String): String {
        val dir = IosFiles.ensureDir("${storage.attachmentsBaseDir()}/$conversationId")
        val name = "${Clock.System.now().toEpochMilliseconds()}_${Random.nextInt(0, 9999)}.$ext"
        return "$dir/$name"
    }
}
