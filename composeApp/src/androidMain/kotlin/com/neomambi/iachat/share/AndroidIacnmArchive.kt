// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.share

import com.neomambi.iachat.domain.share.IacnmArchive
import com.neomambi.iachat.domain.share.UnpackedArchive
import com.neomambi.iachat.domain.share.looksLikeZip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Android-side ZIP read/write using java.util.zip. The archive bytes are
 * produced fully in memory because `.iacnm` exports are bounded by the
 * per-attachment cap in [com.neomambi.iachat.domain.share.NmiacFormat]
 * (8MB each) — typical conversations sit at a few MB total, well within
 * heap budgets on modern devices.
 */
class AndroidIacnmArchive : IacnmArchive {

    override suspend fun pack(
        manifestJson: String,
        attachments: Map<String, ByteArray>,
    ): ByteArray = withContext(Dispatchers.IO) {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            // Manifest first so unpackers that stream the archive don't have
            // to read everything before seeing the structure.
            zip.putNextEntry(ZipEntry(MANIFEST_PATH))
            zip.write(manifestJson.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            // Attachments next, in stable insertion order so the archive is
            // reproducible across exports (helps debugging + diffs).
            for ((path, bytes) in attachments) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        out.toByteArray()
    }

    override suspend fun unpack(bytes: ByteArray): UnpackedArchive? = withContext(Dispatchers.IO) {
        if (!looksLikeZip(bytes)) return@withContext null
        runCatching {
            var manifestJson: String? = null
            val attachments = mutableMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        // readBytes() de Kotlin: InputStream.readAllBytes() es de la API 33.
                        val entryBytes = zip.readBytes()
                        if (entry.name == MANIFEST_PATH) {
                            manifestJson = entryBytes.toString(Charsets.UTF_8)
                        } else {
                            attachments[entry.name] = entryBytes
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            val mj = manifestJson ?: return@runCatching null
            UnpackedArchive(manifestJson = mj, attachments = attachments)
        }.getOrNull()
    }

    private companion object {
        const val MANIFEST_PATH = "manifest.json"
    }
}
