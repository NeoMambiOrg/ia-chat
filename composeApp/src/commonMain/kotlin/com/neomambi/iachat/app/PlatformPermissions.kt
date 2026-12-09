// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import androidx.compose.runtime.Composable

@Composable
expect fun rememberAudioPermissionLauncher(onResult: (granted: Boolean) -> Unit): () -> Unit

@Composable
expect fun rememberNotificationsPermissionLauncher(onResult: (granted: Boolean) -> Unit): () -> Unit

/**
 * Permisos del dictado: micrófono y, en iOS, reconocimiento de voz. [onResult] recibe
 * true solo si se concedieron todos (en el hilo principal).
 */
@Composable
expect fun rememberSpeechPermissionLauncher(onResult: (granted: Boolean) -> Unit): () -> Unit
