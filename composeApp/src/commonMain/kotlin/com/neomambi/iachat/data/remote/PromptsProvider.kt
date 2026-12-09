// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.remote

import com.neomambi.iachat.domain.repo.PromptsRepository
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import neomambiiachat.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Shape of the bundled `prompts.json` asset (and of the prompts fields the
 * backend embeds in its manifest response). Kept as a top-level type so the
 * bootstrap can pull both fields out of a parsed JSON without duplicating
 * the contract.
 */
@Serializable
data class PromptsDto(
    @SerialName("system") val system: String = "",
    @SerialName("repeat") val repeat: String = "",
)

/**
 * Reads the bundled `prompts.json` once for the first-launch seed. The runtime
 * source of truth lives in the DB via [PromptsRepository] — this provider is
 * what feeds the DB the very first time, before any remote sync.
 */
class BundledPromptsAsset(
    private val json: Json,
) {
    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): PromptsDto = try {
        val bytes = Res.readBytes("files/prompts.json")
        json.decodeFromString<PromptsDto>(bytes.decodeToString())
    } catch (t: Throwable) {
        println("[BundledPromptsAsset] FAILED to load prompts.json: ${t::class.simpleName} ${t.message}")
        PromptsDto()
    }
}

/**
 * What the chat engine pulls before each generation. Reads from the DB
 * ([PromptsRepository]), which the bootstrap keeps in sync with either the
 * bundled asset (first launch) or the backend (every start).
 *
 * Intentionally NOT cached: the DB read is a single row lookup that's cheap,
 * and any caching here creates a race window with the bootstrap — if the
 * provider is queried before the seed lands, an empty result gets pinned
 * until something explicitly invalidates. Re-reading on each send/regenerate
 * keeps the prompts always reflecting the latest DB state.
 */
class PromptsProvider(
    private val repo: PromptsRepository,
) {
    suspend fun load(): PromptsDto {
        val active = repo.get()
        return PromptsDto(system = active.system, repeat = active.repeat)
    }

    /** Kept as a no-op so callers from the bootstrap path don't need to change. */
    fun invalidate() {
        // Nothing to invalidate now that there's no cache. Left in place so
        // call sites in CatalogBootstrap don't all need touching.
    }
}
