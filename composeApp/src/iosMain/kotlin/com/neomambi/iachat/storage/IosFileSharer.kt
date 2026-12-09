// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.storage

import com.neomambi.iachat.domain.storage.ModelSharer
import com.neomambi.freedom.offlineai.platform.IosFiles
import com.neomambi.iachat.platform.IosPresenter

class IosFileSharer : ModelSharer {
    override suspend fun share(localPath: String, displayName: String): Result<Unit> = runCatching {
        require(IosFiles.exists(localPath)) { "El archivo no existe: $localPath" }
        IosPresenter.shareFile(localPath)
    }
}
