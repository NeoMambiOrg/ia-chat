// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object Chat : Route

    @Serializable
    data object Models : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object Catalog : Route

    @Serializable
    data object Licenses : Route

    @Serializable
    data class ModelConfig(val modelId: String) : Route
}
