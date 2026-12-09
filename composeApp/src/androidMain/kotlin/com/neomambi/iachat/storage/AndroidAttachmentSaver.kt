// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.storage

import com.neomambi.freedom.offlineai.document.PdfTextExtractor
import com.neomambi.iachat.domain.model.AttachmentType
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.iachat.domain.storage.AttachmentSaver
import com.neomambi.freedom.offlineai.storage.StorageLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

class AndroidAttachmentSaver(
    private val storage: StorageLocator,
) : AttachmentSaver {

    override suspend fun saveImagePng(bytes: ByteArray, conversationId: String): Result<MediaAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val file = newFile(conversationId, ext = "png")
            file.writeBytes(bytes)
            MediaAttachment(
                type = AttachmentType.IMAGE,
                path = file.absolutePath,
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
            val file = newFile(conversationId, ext = ext)
            file.writeBytes(bytes)
            MediaAttachment(
                type = AttachmentType.AUDIO,
                path = file.absolutePath,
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
            val safeName = sanitize(displayName)
            val ext = safeName.substringAfterLast('.', missingDelimiterValue = "txt")
            val file = newFile(conversationId, ext = ext)
            file.writeBytes(bytes)
            MediaAttachment(
                type = AttachmentType.DOCUMENT,
                path = file.absolutePath,
                mime = mime,
                displayName = safeName,
                sizeBytes = bytes.size.toLong(),
            )
        }
    }

    override suspend fun readBytes(path: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching { File(path).readBytes() }
    }

    override suspend fun readText(path: String, maxBytes: Int): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            val limit = maxBytes.coerceAtLeast(1)
            // PDFs are binary — extract real text instead of decoding raw bytes as UTF-8.
            if (PdfTextExtractor.isPdf(file)) {
                return@runCatching PdfTextExtractor.extract(file, maxChars = limit)
            }
            val total = file.length()
            val toRead = if (total > limit) limit.toLong() else total
            val buffer = ByteArray(toRead.toInt())
            file.inputStream().use { it.read(buffer) }
            val text = buffer.toString(Charsets.UTF_8)
            if (total > limit) {
                text + "\n\n[…archivo truncado a ${limit / 1024} KB…]"
            } else {
                text
            }
        }
    }

    private fun newFile(conversationId: String, ext: String): File {
        val dir = File(storage.attachmentsBaseDir(), conversationId).apply { mkdirs() }
        val name = "${System.currentTimeMillis()}_${Random.nextInt(0, 9999)}.$ext"
        return File(dir, name)
    }

    private fun sanitize(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "documento" }
}
