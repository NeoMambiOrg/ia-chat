// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

actual fun demoReadFile(path: String): ByteArray? = runCatching { java.io.File(path).readBytes() }.getOrNull()
