// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.chat

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LiveMetricsTest {

    @Test
    fun contextPercentRoundsToInteger() {
        assertEquals(33, LiveMetrics(contextTokens = 1000, contextMax = 3000).contextPercent)
        assertEquals(67, LiveMetrics(contextTokens = 2000, contextMax = 3000).contextPercent)
    }

    @Test
    fun contextPercentIsClampedAndNullWhenUnknown() {
        assertEquals(100, LiveMetrics(contextTokens = 5000, contextMax = 4096).contextPercent)
        assertNull(LiveMetrics(contextTokens = null, contextMax = 4096).contextPercent)
        assertNull(LiveMetrics(contextTokens = 10, contextMax = 0).contextPercent)
    }

    @Test
    fun memoryPercentUsesUsedOverTotal() {
        val gb = 1024L * 1024 * 1024
        assertEquals(75, LiveMetrics(deviceMemoryBytes = 8 * gb, deviceAvailableBytes = 2 * gb).memoryPercent)
        assertNull(LiveMetrics(deviceMemoryBytes = 8 * gb).memoryPercent)
    }

    @Test
    fun formatsAreShortAndUseDecimalComma() {
        assertEquals("850 MB", LiveMetrics.formatBytes(850L * 1024 * 1024))
        assertEquals("2,5 GB", LiveMetrics.formatBytes(2560L * 1024 * 1024))
        assertEquals("950 ms", LiveMetrics.formatMillis(950))
        assertEquals("1,2 s", LiveMetrics.formatMillis(1234))
        assertEquals("12,4", LiveMetrics.formatRate(12.44))
    }
}
