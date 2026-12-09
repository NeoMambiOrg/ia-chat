// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.share

/**
 * Packed result of an `.iacnm` archive: the manifest JSON plus every binary
 * attachment indexed by its path inside the archive (e.g.
 * `"attachments/img_001.png"`).
 */
data class UnpackedArchive(
    val manifestJson: String,
    val attachments: Map<String, ByteArray>,
)

/**
 * Reads + writes the binary form of `.iacnm` exports.
 *
 * Previously `.iacnm` was a plain JSON file with attachments base64-encoded
 * inline. WhatsApp / many chat apps detected the text content and either
 * injected previews / re-encoded it, corrupting the payload. The new
 * format is a ZIP archive identified by the `PK\x03\x04` magic bytes:
 *
 *   chat.iacnm  (ZIP)
 *   ├── manifest.json      — the [NmiacEnvelope] serialized
 *   └── attachments/
 *       ├── att_001.png
 *       ├── att_002.wav
 *       └── …
 *
 * Binary archives are opaque to text-aware transports so the bytes always
 * arrive on the receiver intact.
 *
 * The legacy JSON-with-base64 layout is still accepted by the importer
 * (see [com.neomambi.iachat.domain.share.ChatImporter]); files exported by
 * older builds keep working.
 */
interface IacnmArchive {
    /**
     * Builds the byte representation of an archive from its manifest JSON
     * and named binary blobs. Caller passes attachment data already named
     * with the path that should land inside the ZIP (e.g.
     * `"attachments/img_001.png"`).
     */
    suspend fun pack(manifestJson: String, attachments: Map<String, ByteArray>): ByteArray

    /**
     * Parses [bytes] as an `.iacnm` ZIP archive. Returns the manifest JSON
     * plus all the contained attachment binaries. Returns null when the
     * payload doesn't look like a ZIP (so callers can fall back to the
     * legacy JSON path).
     */
    suspend fun unpack(bytes: ByteArray): UnpackedArchive?
}

/**
 * Cheap pre-check: ZIP files always start with the local file header magic
 * `PK\x03\x04`. Used by [com.neomambi.iachat.domain.share.ChatImporter] to
 * decide between the new (ZIP) and legacy (JSON) import paths before
 * invoking the platform unzip.
 */
fun looksLikeZip(bytes: ByteArray): Boolean =
    bytes.size >= 4 &&
        bytes[0] == 0x50.toByte() && // 'P'
        bytes[1] == 0x4B.toByte() && // 'K'
        bytes[2] == 0x03.toByte() &&
        bytes[3] == 0x04.toByte()
