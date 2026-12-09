// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
actual fun rememberFolderPicker(onPicked: (uri: String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // ignore: permission may not be persistable for some providers
            }
            callback(uri.toString())
        }
    }
    return remember(launcher) { { launcher.launch(null) } }
}

@Composable
actual fun rememberModelFilePicker(onPicked: (uri: String, displayName: String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
            }
            val displayName = queryDisplayName(context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null))
                ?: uri.lastPathSegment ?: "model.bin"
            callback(uri.toString(), displayName)
        }
    }
    return remember(launcher) { { launcher.launch(arrayOf("*/*")) } }
}

@Composable
actual fun rememberImagePicker(onPicked: (bytes: ByteArray) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) callback(bytes)
        }
    }
    return remember(launcher) {
        {
            launcher.launch(
                androidx.activity.result.PickVisualMediaRequest(PickVisualMedia.ImageOnly),
            )
        }
    }
}

@Composable
actual fun rememberCameraPicker(onPicked: (bytes: ByteArray) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onPicked)
    val pendingFile = remember { mutableStateOf<File?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingFile.value
        if (success && file != null && file.exists() && file.length() > 0) {
            runCatching { callback(file.readBytes()) }
        }
        runCatching { file?.delete() }
        pendingFile.value = null
    }
    return remember(launcher) {
        {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
            pendingFile.value = file
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            launcher.launch(uri)
        }
    }
}

@Composable
actual fun rememberAudioFilePicker(
    onPicked: (bytes: ByteArray, displayName: String, mime: String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    .let { c -> queryDisplayName(c) } ?: (uri.lastPathSegment ?: "audio")
                val mime = context.contentResolver.getType(uri) ?: "audio/*"
                if (bytes != null) callback(bytes, name, mime)
            }
        }
    }
    return remember(launcher) {
        { launcher.launch(arrayOf("audio/*")) }
    }
}

@Composable
actual fun rememberDocumentFilePicker(
    onPicked: (bytes: ByteArray, displayName: String, mime: String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    .let { c -> queryDisplayName(c) } ?: (uri.lastPathSegment ?: "documento")
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                if (bytes != null) callback(bytes, name, mime)
            }
        }
    }
    return remember(launcher) {
        {
            launcher.launch(
                arrayOf(
                    "text/*",
                    "application/pdf",
                    "application/json",
                    "application/xml",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/octet-stream",
                ),
            )
        }
    }
}

private fun queryDisplayName(cursor: Cursor?): String? {
    cursor?.use {
        if (it.moveToFirst()) {
            val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return it.getString(idx)
        }
    }
    return null
}

@Suppress("unused")
private fun Uri._unused() = Unit

/**
 * SAF "Save As" picker for `.iacnm` exports. Wraps
 * [ActivityResultContracts.CreateDocument] with the zip MIME — Android then
 * shows a system "Save document" dialog where the user can pick any
 * accessible folder (Downloads, Drive, SD card, custom). The launcher
 * lambda accepts the suggested filename which is pre-filled in the picker.
 */
@Composable
actual fun rememberIacnmSavePicker(onPicked: (uri: String) -> Unit): (suggestedName: String) -> Unit {
    val callback by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) callback(uri.toString())
    }
    return remember(launcher) {
        { suggestedName: String -> launcher.launch(suggestedName) }
    }
}
