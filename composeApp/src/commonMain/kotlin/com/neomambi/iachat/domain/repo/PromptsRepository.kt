// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.repo

/** Active prompts used by the chat engine. */
data class ActivePrompts(
    val system: String,
    val repeat: String,
)

/**
 * Source of truth for the system + repeat prompts the chat engine uses. Both
 * fields live in a single DB row; the bootstrap seeds them from the bundled
 * `prompts.json` on first launch and overwrites them whenever the backend
 * returns fresh values.
 */
interface PromptsRepository {
    suspend fun get(): ActivePrompts
    suspend fun replace(system: String, repeat: String)
}
