// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.catalog

import com.neomambi.iachat.data.remote.dto.CatalogModelDto
import com.neomambi.iachat.data.remote.dto.LEGACY_MODEL_VERSION
import com.neomambi.iachat.data.remote.dto.toDownloadDto
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.freedom.offlineai.model.ModelSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogUpdatesTest {

    private val qwenNew = CatalogModelDto(
        name = "Qwen2.5-1.5B-Instruct",
        modelId = "litert-community/Qwen2.5-1.5B-Instruct",
        modelFile = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
        sizeInBytes = 1_597_922_856,
        commitHash = "5e6e7a58d03777898b31330a15d2e0a5a9107de3",
    ).toDownloadDto()

    private fun local(version: String, size: Long, source: ModelSource = ModelSource.DOWNLOAD) = ModelInfo(
        id = qwenNew.id,
        name = qwenNew.name,
        version = version,
        fileName = qwenNew.fileName,
        localPath = "/tmp/${qwenNew.fileName}",
        sizeBytes = size,
        source = source,
        createdAt = 0,
    )

    @Test
    fun downloadDtoCarriesPinnedRevisionAsVersion() {
        assertEquals("5e6e7a58d03777898b31330a15d2e0a5a9107de3", qwenNew.version)
        assertTrue(qwenNew.url.contains("/resolve/5e6e7a58d03777898b31330a15d2e0a5a9107de3/"))
    }

    @Test
    fun entryWithoutRevisionKeepsLegacyVersion() {
        val dto = CatalogModelDto(name = "x", modelId = "a/b", modelFile = "x.litertlm").toDownloadDto()
        assertEquals(LEGACY_MODEL_VERSION, dto.version)
    }

    @Test
    fun sameRevisionIsCurrent() {
        assertFalse(isUpdateAvailable(local(qwenNew.version, 1_597_922_856), qwenNew))
    }

    @Test
    fun differentRevisionNeedsUpdate() {
        assertTrue(isUpdateAvailable(local("19edb84c69a0212f29a6ef17ba0d6f278b6a1614", 1_597_922_856), qwenNew))
    }

    @Test
    fun legacyDownloadWithOtherSizeNeedsUpdate() {
        // Qwen downloaded by 1.1.0: no revision recorded, old file size.
        assertTrue(isUpdateAvailable(local(LEGACY_MODEL_VERSION, 1_597_931_520), qwenNew))
    }

    @Test
    fun legacyDownloadWithSameSizeIsAssumedCurrent() {
        assertFalse(isUpdateAvailable(local(LEGACY_MODEL_VERSION, 1_597_922_856), qwenNew))
    }

    @Test
    fun importedModelsAreNeverFlagged() {
        assertFalse(isUpdateAvailable(local(LEGACY_MODEL_VERSION, 1, ModelSource.IMPORT), qwenNew))
    }
}
