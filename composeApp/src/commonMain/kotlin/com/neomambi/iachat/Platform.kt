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
}

expect fun getPlatform(): Platform