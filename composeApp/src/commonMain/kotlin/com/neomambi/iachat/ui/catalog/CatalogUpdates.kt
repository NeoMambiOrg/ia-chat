// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.catalog

import com.neomambi.iachat.data.remote.dto.LEGACY_MODEL_VERSION
import com.neomambi.iachat.data.remote.dto.ModelDto
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.freedom.offlineai.model.ModelSource

/**
 * True when [local] was downloaded from the catalog and the catalog entry
 * [catalog] now points at a different file revision.
 *
 * Downloads record the pinned commit as their version. Older downloads only
 * have [LEGACY_MODEL_VERSION], so for those the file size is the only signal:
 * a different size means a different file (the Qwen 2.5 refresh for
 * LiteRT-LM 0.18 changed it by a few KB), an equal size is assumed current.
 */
internal fun isUpdateAvailable(local: ModelInfo, catalog: ModelDto): Boolean {
    if (local.source != ModelSource.DOWNLOAD) return false
    if (catalog.version == LEGACY_MODEL_VERSION) return false
    if (local.version != LEGACY_MODEL_VERSION) return local.version != catalog.version
    return local.sizeBytes > 0 && catalog.sizeBytes > 0 && local.sizeBytes != catalog.sizeBytes
}
