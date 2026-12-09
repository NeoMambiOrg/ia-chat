// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

interface Platform {
    val name: String

    /** Short id sent to the backend: "android" or "ios". */
    val id: String

    /**
     * Whether the user can pick another folder for models. iOS apps can only
     * write downloads inside their own container (visible in the Files app).
     */
    val supportsCustomModelsDir: Boolean get() = true

    /**
     * Debug builds only: a catalogue to use instead of the backend's, for
     * testing model delivery against a local hub. Android reads
     * `<external files dir>/catalog_override.json` (`adb push` it there), iOS
     * `<Documents>/catalog_override.json`; release builds always return null.
     */
    fun debugCatalogOverride(): String? = null
}

expect fun getPlatform(): Platform