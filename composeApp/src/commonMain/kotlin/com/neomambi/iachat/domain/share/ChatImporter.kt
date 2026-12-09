// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.share

import com.neomambi.iachat.domain.model.AttachmentType
import com.neomambi.iachat.domain.model.ChatMessage
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.iachat.domain.model.MessageRole
import com.neomambi.iachat.domain.repo.ChatRepository
import com.neomambi.iachat.domain.storage.AttachmentSaver
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Result of importing a `.iacnm` file. Carries the new conversation id so the
 * UI can navigate to it immediately after the import succeeds.
 */
data class ChatImportResult(
    val conversationId: String,
    val title: String,
    val messagesImported: Int,
    val attachmentsRestored: Int,
)

/**
 * Reverse of [ChatExporter]: takes the raw bytes of a `.iacnm` payload,
 * parses the envelope, materializes attachments on disk and inserts the whole
 * conversation into the local repository under fresh ids so it doesn't clash
 * with anything the user already has.
 *
 * Supports two on-disk shapes transparently:
 *  - **New (ZIP)**: a `PK`-prefixed archive containing `manifest.json` plus
 *    binary entries under an `attachments/` prefix. Used by all current
 *    exports — survives text-mangling transports like WhatsApp because the
 *    bytes are binary.
 *  - **Legacy (JSON)**: a plain JSON envelope with attachments encoded as
 *    base64 inside `dataBase64`. Used by builds before the ZIP packaging.
 *
 * The shape is detected by sniffing the first bytes; the rest of the import
 * pipeline is unified.
 */
class ChatImporter(
    private val chatRepo: ChatRepository,
    private val attachmentSaver: AttachmentSaver,
    private val json: Json,
    private val archive: IacnmArchive,
) {

    @OptIn(ExperimentalEncodingApi::class, ExperimentalTime::class)
    suspend fun importBytes(bytes: ByteArray): Result<ChatImportResult> = runCatching {
        // Decide between ZIP and legacy JSON by looking at the magic bytes
        // first. Falls back to JSON parse if the ZIP unpack fails (some
        // ill-formed archives still parse as text via Base64).
        val unpacked: UnpackedArchive? = if (looksLikeZip(bytes)) archive.unpack(bytes) else null
        val (envelope, attachmentBlobs) = if (unpacked != null) {
            json.decodeFromString<NmiacEnvelope>(unpacked.manifestJson) to unpacked.attachments
        } else {
            val payload = bytes.decodeToString()
            json.decodeFromString<NmiacEnvelope>(payload) to emptyMap()
        }
        require(envelope.type in NmiacFormat.ACCEPTED_TYPES) {
            "Tipo de archivo no soportado: ${envelope.type}"
        }
        require(envelope.formatVersion <= NmiacFormat.MAX_SUPPORTED_VERSION) {
            "Versión del archivo (${envelope.formatVersion}) más nueva que esta app."
        }

        // Always create a fresh local conversation so re-importing the same chat
        // doesn't collide with the original (when the sender and receiver are the
        // same person, or when someone imports the chat twice).
        val titleSuffix = if (envelope.conversation.title.endsWith("(importada)")) "" else " (importada)"
        val conversation = chatRepo.createConversation(
            modelId = envelope.conversation.modelId,
            title = envelope.conversation.title + titleSuffix,
        )

        var attachmentsRestored = 0
        val sortedMessages = envelope.messages.sortedBy { it.createdAt }
        for ((idx, msg) in sortedMessages.withIndex()) {
            val restoredAttachments = mutableListOf<MediaAttachment>()
            for (att in msg.attachments) {
                val saved = saveImportedAttachment(att, conversation.id, attachmentBlobs)
                if (saved != null) {
                    restoredAttachments.add(saved)
                    attachmentsRestored++
                }
            }
            // Spread createdAt by index when the envelope's timestamps collide,
            // so message ordering is preserved on display.
            val createdAt = msg.createdAt.takeIf { it > 0 } ?: (nowMs() + idx)
            val newId = when (msg.role) {
                MessageRole.USER -> "u_${Random.nextLong().toString(16)}"
                MessageRole.ASSISTANT -> "a_${Random.nextLong().toString(16)}"
                MessageRole.SYSTEM -> "s_${Random.nextLong().toString(16)}"
            }
            chatRepo.insertMessage(
                ChatMessage(
                    id = newId,
                    conversationId = conversation.id,
                    role = msg.role,
                    content = msg.content,
                    attachments = restoredAttachments,
                    isPartial = false,
                    errorMessage = msg.errorMessage,
                    variants = msg.variants,
                    selectedVariantIndex = msg.selectedVariantIndex,
                    createdAt = createdAt,
                    stats = msg.stats,
                )
            )
        }

        ChatImportResult(
            conversationId = conversation.id,
            title = conversation.title,
            messagesImported = sortedMessages.size,
            attachmentsRestored = attachmentsRestored,
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun saveImportedAttachment(
        att: NmiacAttachment,
        conversationId: String,
        attachmentBlobs: Map<String, ByteArray>,
    ): MediaAttachment? {
        // Two sources of bytes — new exports point at a zip entry via
        // [attachmentFile], legacy exports embed them as base64 in
        // [dataBase64]. attachmentFile wins when both are present.
        val bytes: ByteArray? = when {
            att.attachmentFile != null -> attachmentBlobs[att.attachmentFile]
            att.dataBase64 != null -> runCatching { Base64.decode(att.dataBase64) }.getOrNull()
            else -> null
        }
        if (bytes == null) return null

        return when (att.type) {
            AttachmentType.IMAGE -> attachmentSaver.saveImagePng(bytes, conversationId).getOrNull()
            AttachmentType.AUDIO -> attachmentSaver.saveAudio(
                bytes = bytes,
                conversationId = conversationId,
                durationMs = att.durationMs,
                mime = att.mime,
                displayName = att.displayName,
            ).getOrNull()
            AttachmentType.DOCUMENT -> attachmentSaver.saveDocument(
                bytes = bytes,
                displayName = att.displayName ?: "documento",
                mime = att.mime,
                conversationId = conversationId,
            ).getOrNull()
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
