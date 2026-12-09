// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.storage

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.neomambi.iachat.domain.storage.ModelSharer
import java.io.File

class AndroidFileSharer(
    private val context: Context,
) : ModelSharer {

    override suspend fun share(localPath: String, displayName: String): Result<Unit> = runCatching {
        val file = File(localPath)
        require(file.exists()) { "El archivo no existe: $localPath" }
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Compartir $displayName").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
