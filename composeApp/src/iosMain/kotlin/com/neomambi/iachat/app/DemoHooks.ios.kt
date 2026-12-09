// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
actual fun demoReadFile(path: String): ByteArray? {
    // Rutas relativas: dentro de Documents de la app (el simulador no deja leer fuera del sandbox).
    val full = if (path.startsWith("/")) path else "${platform.Foundation.NSHomeDirectory()}/Documents/$path"
    val data = NSData.dataWithContentsOfFile(full) ?: return null
    val size = data.length.toInt()
    if (size == 0) return ByteArray(0)
    return ByteArray(size).apply { usePinned { memcpy(it.addressOf(0), data.bytes, data.length) } }
}
