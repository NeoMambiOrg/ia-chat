// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.share

import com.neomambi.iachat.domain.share.ChatImportSource
import com.neomambi.iachat.domain.share.ChatShareService
import com.neomambi.iachat.domain.share.ExportPackage
import com.neomambi.iachat.domain.share.IacnmArchive
import com.neomambi.iachat.domain.share.NmiacFormat
import com.neomambi.freedom.offlineai.platform.IosFiles
import com.neomambi.iachat.platform.IosPresenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerViewController

class IosChatShareService(
    private val json: Json,
    private val archive: IacnmArchive,
) : ChatShareService {

    override suspend fun exportAndShare(exportPackage: ExportPackage): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = writeExport(exportPackage, IosFiles.ensureDir("${IosFiles.cachesDir}/nmiac_share"), clean = true)
            IosPresenter.shareFile(file)
        }
    }

    /**
     * iOS has no "create document" picker that hands back a writable URI, so
     * [rememberIacnmSavePicker][com.neomambi.iachat.app.rememberIacnmSavePicker]
     * returns a staging path; the archive is written there and then handed to
     * the system export picker, which moves it wherever the user chooses.
     */
    override suspend fun exportToUri(
        exportPackage: ExportPackage,
        destinationUri: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val path = IosFiles.pathFromUri(destinationUri)
            IosFiles.writeBytes(path, archive.pack(json.encodeToString(exportPackage.envelope), exportPackage.attachmentFiles))
            IosPresenter.present(
                UIDocumentPickerViewController(forExportingURLs = listOf(NSURL.fileURLWithPath(path)), asCopy = false),
            )
        }
    }

    private suspend fun writeExport(exportPackage: ExportPackage, dir: String, clean: Boolean): String {
        val baseName = IosFiles.sanitizeFileName(exportPackage.envelope.conversation.title, "conversacion").take(80)
        if (clean) {
            platform.Foundation.NSFileManager.defaultManager.contentsOfDirectoryAtPath(dir, error = null)
                ?.forEach { IosFiles.delete("$dir/$it") }
        }
        val path = "$dir/$baseName.${NmiacFormat.FILE_EXTENSION}"
        IosFiles.writeBytes(path, archive.pack(json.encodeToString(exportPackage.envelope), exportPackage.attachmentFiles))
        return path
    }
}

/** Reads `.iacnm` files handed to the app by the system (Files, Mail, AirDrop…). */
class IosChatImportSource : ChatImportSource {
    override suspend fun readBytes(uri: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val url = NSURL.URLWithString(uri) ?: NSURL.fileURLWithPath(uri)
            // Files opened in place come with a security scope that must be held while reading.
            val scoped = url.startAccessingSecurityScopedResource()
            try {
                IosFiles.readBytes(url.path ?: error("URL sin ruta: $uri"))
            } finally {
                if (scoped) url.stopAccessingSecurityScopedResource()
            }
        }.onFailure { println("[IosChatImportSource] read failed: ${it.message}") }.getOrNull()
    }
}
