// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.share

import com.neomambi.iachat.domain.model.AttachmentType
import com.neomambi.iachat.domain.model.ChatMessage
import com.neomambi.iachat.domain.model.Conversation
import com.neomambi.iachat.domain.repo.ChatRepository
import com.neomambi.iachat.domain.storage.AttachmentSaver
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Output of [ChatExporter.buildExportPackage]. The envelope is what gets
 * serialized as `manifest.json` inside the archive; [attachmentFiles] is the
 * map of zip-internal paths (referenced from the envelope's
 * [NmiacAttachment.attachmentFile]) to their raw bytes — handed off to
 * [IacnmArchive.pack] to produce the final `.iacnm` blob.
 */
data class ExportPackage(
    val envelope: NmiacEnvelope,
    val attachmentFiles: Map<String, ByteArray>,
)

/**
 * Builds the in-memory representation of a `.iacnm` export. Attachments are
 * collected as named entries rather than inlined base64 — the platform
 * service then packs them into a ZIP. See [IacnmArchive] for the rationale
 * (binary archives don't get text-injected by transports like WhatsApp).
 *
 * Per-attachment cap [NmiacFormat.MAX_INLINE_ATTACHMENT_BYTES] still applies:
 * anything larger keeps only its metadata, no binary content. The receiver
 * sees that something was attached but can't open it.
 */
class ChatExporter(
    private val chatRepo: ChatRepository,
    private val attachmentSaver: AttachmentSaver,
) {
    @OptIn(ExperimentalTime::class)
    suspend fun buildExportPackage(conversationId: String): ExportPackage? {
        val conversation = chatRepo.getConversation(conversationId) ?: return null
        val messages = chatRepo.observeMessages(conversationId).first()

        // Pre-scan to assign unique zip-internal paths so duplicate display
        // names across messages don't collide. We index globally so the
        // sequence is stable across the whole export.
        val attachmentFiles = mutableMapOf<String, ByteArray>()
        var attachmentCounter = 0

        val nmiacMessages = messages.map { msg ->
            val mappedAttachments = msg.attachments.map { att ->
                val mediaAttachment = att
                val sizeOk = (mediaAttachment.sizeBytes ?: 0L) in 1..NmiacFormat.MAX_INLINE_ATTACHMENT_BYTES
                val bytes = if (sizeOk) {
                    attachmentSaver.readBytes(mediaAttachment.path).getOrNull()
                } else null

                val archivePath = if (bytes != null && bytes.size.toLong() <= NmiacFormat.MAX_INLINE_ATTACHMENT_BYTES) {
                    val extension = inferExtension(mediaAttachment)
                    val idx = ++attachmentCounter
                    val path = "attachments/att_${idx.toString().padStart(3, '0')}$extension"
                    attachmentFiles[path] = bytes
                    path
                } else null

                NmiacAttachment(
                    type = mediaAttachment.type,
                    mime = mediaAttachment.mime,
                    displayName = mediaAttachment.displayName,
                    durationMs = mediaAttachment.durationMs,
                    sizeBytes = mediaAttachment.sizeBytes,
                    // New format: point at the file inside the zip. dataBase64
                    // stays null in new exports — old importers that only
                    // understand base64 will see the metadata but no payload,
                    // which is consistent with the over-size-cap fallback.
                    dataBase64 = null,
                    attachmentFile = archivePath,
                )
            }
            NmiacMessage(
                id = msg.id,
                role = msg.role,
                content = msg.content,
                createdAt = msg.createdAt,
                isPartial = msg.isPartial,
                errorMessage = msg.errorMessage,
                variants = msg.variants,
                selectedVariantIndex = msg.selectedVariantIndex,
                attachments = mappedAttachments,
                stats = msg.stats,
            )
        }

        val envelope = NmiacEnvelope(
            exportedAt = Clock.System.now().toEpochMilliseconds(),
            conversation = conversation.toNmiacConversation(),
            messages = nmiacMessages,
        )
        return ExportPackage(envelope = envelope, attachmentFiles = attachmentFiles)
    }

    private fun Conversation.toNmiacConversation() = NmiacConversation(
        id = id,
        title = title,
        modelId = modelId,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    /**
     * Picks a sensible extension for the zip entry name. The MIME type is the
     * source of truth; we fall back to the original filename's extension or a
     * generic suffix when MIME is unknown. Keeping the extension lets the
     * archive be inspected with any unzip tool without losing type info.
     */
    private fun inferExtension(att: com.neomambi.iachat.domain.model.MediaAttachment): String {
        val fromMime = when {
            att.mime.equals("image/png", ignoreCase = true) -> ".png"
            att.mime.equals("image/jpeg", ignoreCase = true) ||
                att.mime.equals("image/jpg", ignoreCase = true) -> ".jpg"
            att.mime.equals("image/webp", ignoreCase = true) -> ".webp"
            att.mime.contains("wav", ignoreCase = true) -> ".wav"
            att.mime.contains("mpeg", ignoreCase = true) ||
                att.mime.contains("mp3", ignoreCase = true) -> ".mp3"
            att.mime.contains("ogg", ignoreCase = true) -> ".ogg"
            att.mime.contains("m4a", ignoreCase = true) || att.mime.contains("mp4", ignoreCase = true) -> ".m4a"
            att.mime.equals("application/pdf", ignoreCase = true) -> ".pdf"
            else -> null
        }
        if (fromMime != null) return fromMime
        val nameSource = att.displayName ?: att.path
        val dot = nameSource.lastIndexOf('.')
        if (dot > 0 && dot < nameSource.lastIndex) {
            val ext = nameSource.substring(dot).lowercase()
            // Sanity-check: only adopt sensible extensions, not pieces of
            // a path or stray dots in a display name.
            if (ext.length in 2..8 && ext.drop(1).all { it.isLetterOrDigit() }) {
                return ext
            }
        }
        return when (att.type) {
            AttachmentType.IMAGE -> ".img"
            AttachmentType.AUDIO -> ".audio"
            AttachmentType.DOCUMENT -> ".bin"
        }
    }
}
