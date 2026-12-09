// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.chat

/**
 * Decides when the engine's conversation has grown close enough to the
 * model's context window that it must be rebuilt from the recent history.
 *
 * The engine keeps every turn in its KV cache while a chat goes on, and only
 * re-primes when the conversation changes. Without this check a long chat
 * eventually fails with a context overflow in the middle of an answer.
 */
internal object ContextCompaction {

    /**
     * Share of the window the cache may fill before compacting. The rest is
     * left for the new user turn, any document context and the reply.
     */
    const val THRESHOLD = 0.6

    fun shouldCompact(tokenCount: Int?, maxNumTokens: Int): Boolean {
        if (tokenCount == null || tokenCount <= 0 || maxNumTokens <= 0) return false
        return tokenCount >= maxNumTokens * THRESHOLD
    }
}
