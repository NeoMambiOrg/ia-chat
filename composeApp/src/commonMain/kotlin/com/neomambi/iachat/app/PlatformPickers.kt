// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.runtime.Composable

@Composable
expect fun rememberFolderPicker(onPicked: (uri: String) -> Unit): () -> Unit

@Composable
expect fun rememberModelFilePicker(onPicked: (uri: String, displayName: String) -> Unit): () -> Unit

@Composable
expect fun rememberImagePicker(onPicked: (bytes: ByteArray) -> Unit): () -> Unit

@Composable
expect fun rememberCameraPicker(onPicked: (bytes: ByteArray) -> Unit): () -> Unit

@Composable
expect fun rememberAudioFilePicker(onPicked: (bytes: ByteArray, displayName: String, mime: String) -> Unit): () -> Unit

@Composable
expect fun rememberDocumentFilePicker(onPicked: (bytes: ByteArray, displayName: String, mime: String) -> Unit): () -> Unit

/**
 * SAF "Save As" picker. Returns a `launch(suggestedName)` lambda — invoking
 * it opens Android's CreateDocument flow scoped to MIME `application/zip`
 * (so the user gets a proper "save anywhere" experience including Drive,
 * Downloads, SD card, etc). The callback delivers the destination URI the
 * user picked; callers are responsible for streaming the bytes there.
 */
@Composable
expect fun rememberIacnmSavePicker(onPicked: (uri: String) -> Unit): (suggestedName: String) -> Unit
