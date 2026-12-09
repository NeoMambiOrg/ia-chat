// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.chat

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContextCompactionTest {

    @Test
    fun unknownOrEmptyCountNeverCompacts() {
        assertFalse(ContextCompaction.shouldCompact(null, 4096))
        assertFalse(ContextCompaction.shouldCompact(0, 4096))
        assertFalse(ContextCompaction.shouldCompact(1000, 0))
    }

    @Test
    fun belowThresholdKeepsConversation() {
        assertFalse(ContextCompaction.shouldCompact(2457, 4096))
    }

    @Test
    fun atOrAboveThresholdCompacts() {
        assertTrue(ContextCompaction.shouldCompact(2458, 4096))
        assertTrue(ContextCompaction.shouldCompact(31_000, 32_000))
    }
}
