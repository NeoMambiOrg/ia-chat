// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.storage

interface ModelSharer {
    suspend fun share(localPath: String, displayName: String): Result<Unit>
}
