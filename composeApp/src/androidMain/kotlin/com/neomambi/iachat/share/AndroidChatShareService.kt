// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.neomambi.iachat.domain.share.ChatImportSource
import com.neomambi.iachat.domain.share.ChatShareService
import com.neomambi.iachat.domain.share.ExportPackage
import com.neomambi.iachat.domain.share.IacnmArchive
import com.neomambi.iachat.domain.share.NmiacFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

class AndroidChatShareService(
    private val context: Context,
    private val json: Json,
    private val archive: IacnmArchive,
) : ChatShareService {

    override suspend fun exportAndShare(exportPackage: ExportPackage): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            // Sanitize the conversation title for use as a filename: ASCII-ish,
            // no separators, capped length so different file systems are happy.
            val baseName = exportPackage.envelope.conversation.title
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .trim()
                .ifBlank { "conversacion" }
                .take(80)
            val manifestJson = json.encodeToString(exportPackage.envelope)
            // Pack everything into a single zip blob: manifest.json + every
            // referenced attachment binary. Storing as ZIP is what makes the
            // export survive transports like WhatsApp that re-encode text
            // payloads — opaque binary archives go through verbatim.
            val zipBytes = archive.pack(manifestJson, exportPackage.attachmentFiles)

            val shareDir = File(context.cacheDir, "nmiac_share").apply { mkdirs() }
            // Clean older exports — only keep the most recent file in the share
            // dir to bound disk usage; the OS share sheet copies the file before
            // returning anyway.
            shareDir.listFiles()?.forEach { runCatching { it.delete() } }
            val file = File(shareDir, "$baseName.${NmiacFormat.FILE_EXTENSION}")
            file.writeBytes(zipBytes)

            val authority = "${context.packageName}.fileprovider"
            val uri: Uri = FileProvider.getUriForFile(context, authority, file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                // Use the standard ZIP MIME so file managers (Files, etc) show
                // up alongside chat apps in the chooser — they don't know our
                // custom `application/x-iacnm` but they all handle zip.
                type = NmiacFormat.SHARE_MIME_TYPE
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, "$baseName.${NmiacFormat.FILE_EXTENSION}")
                putExtra(Intent.EXTRA_SUBJECT, baseName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Compartir conversación").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    override suspend fun exportToUri(
        exportPackage: ExportPackage,
        destinationUri: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val manifestJson = json.encodeToString(exportPackage.envelope)
            val zipBytes = archive.pack(manifestJson, exportPackage.attachmentFiles)
            // The CreateDocument picker hands us back a content:// URI scoped
            // to the chosen folder; we open it for writing through the
            // resolver so providers like Drive / Downloads / SAF roots all
            // accept the bytes uniformly.
            val parsed = Uri.parse(destinationUri)
            val resolver = context.contentResolver
            resolver.openOutputStream(parsed, "w")?.use { out ->
                out.write(zipBytes)
                out.flush()
            } ?: throw IOException("No se pudo abrir el destino: $destinationUri")
        }
    }
}

class AndroidChatImportSource(
    private val context: Context,
) : ChatImportSource {
    override suspend fun readBytes(uri: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            // Two flavors of incoming URI: `content://` (Storage Access Framework,
            // Gmail, Drive, …) and `file://` (file managers that haven't migrated).
            val parsed = Uri.parse(uri)
            context.contentResolver.openInputStream(parsed)?.use { it.readBytes() }
        }.getOrNull()
    }
}
