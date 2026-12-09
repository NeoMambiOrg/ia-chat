// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.share

import com.neomambi.iachat.domain.model.AttachmentType
import com.neomambi.iachat.domain.model.MessageRole
import com.neomambi.iachat.domain.model.MessageStats
import kotlinx.serialization.Serializable

/**
 * On-disk shape of a `.iacnm` export (formerly `.nmiac` — the legacy type
 * tag is still accepted by [com.neomambi.iachat.domain.share.ChatImporter]
 * for backward compatibility). A single file represents one conversation:
 * its metadata, every message in order, the per-message stats we captured
 * at generation time, and the bytes of small attachments inlined as base64.
 * Larger attachments (> [MAX_INLINE_ATTACHMENT_BYTES]) get their metadata
 * preserved but no bytes — the receiver sees that something was attached
 * but can't open it.
 *
 * The format is intentionally future-proof: a `formatVersion` field lets us
 * evolve. Readers should refuse versions newer than they understand.
 */
@Serializable
data class NmiacEnvelope(
    val formatVersion: Int = 1,
    val type: String = "nmiac.chat",
    val exportedAt: Long,
    val exportedBy: String = "Neo Mambí IA Chat",
    val conversation: NmiacConversation,
    val messages: List<NmiacMessage>,
)

@Serializable
data class NmiacConversation(
    val id: String,
    val title: String,
    val modelId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class NmiacMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val createdAt: Long,
    val isPartial: Boolean = false,
    val errorMessage: String? = null,
    val variants: List<String> = emptyList(),
    val selectedVariantIndex: Int = 0,
    val attachments: List<NmiacAttachment> = emptyList(),
    val stats: MessageStats? = null,
)

@Serializable
data class NmiacAttachment(
    val type: AttachmentType,
    val mime: String,
    val displayName: String? = null,
    val durationMs: Long? = null,
    val sizeBytes: Long? = null,
    /**
     * Legacy field — base64-encoded file bytes inlined in the manifest.
     * Populated by exports made before the ZIP packaging was introduced.
     * Still parsed by [com.neomambi.iachat.domain.share.ChatImporter] for
     * backward compatibility but never written by new exports.
     */
    val dataBase64: String? = null,
    /**
     * Path of the attachment binary inside the `.iacnm` zip archive
     * (e.g. `"attachments/att_001.png"`). Populated by all new exports.
     * Mutually exclusive with [dataBase64] in practice — the importer
     * prefers this when present.
     */
    val attachmentFile: String? = null,
)

object NmiacFormat {
    /** Per-file cap for inlined attachment bytes. Above this we keep metadata only. */
    const val MAX_INLINE_ATTACHMENT_BYTES: Long = 8L * 1024L * 1024L  // 8 MB
    const val MAX_SUPPORTED_VERSION: Int = 1
    const val FILE_EXTENSION = "nmiac"

    /**
     * Our "private" MIME identifier — only apps that explicitly declare it
     * (us) will respect this tag. Kept for compatibility with strict
     * pickers that respect custom MIMEs.
     */
    const val MIME_TYPE = "application/x-nmiac"

    /**
     * MIME type set on outgoing share intents. We deliberately use the
     * standard ZIP MIME instead of our private one because:
     *  - File managers (Files, Drive's "Save to") subscribe to zip and show
     *    up in the chooser — they don't recognize `application/x-iacnm`.
     *  - WhatsApp / Telegram / Gmail handle zip as plain binary and
     *    don't inject previews or re-encode text. (Plain-JSON exports got
     *    mangled because WhatsApp treated the contents as text.)
     */
    const val SHARE_MIME_TYPE = "application/zip"

    /**
     * Envelope `type` values accepted by the importer. Includes the legacy
     * `nmiac.chat` tag so files exported by older builds still open.
     */
    val ACCEPTED_TYPES = setOf("iacnm.chat", "nmiac.chat")
}
