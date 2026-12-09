// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.speech

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpeechVoicesTest {

    @Test
    fun spanishDeviceKeepsItsVariant() {
        assertEquals("es-ES", SpeechVoices.spanishTag("es_ES"))
        assertEquals("es-MX", SpeechVoices.spanishTag("es-MX"))
    }

    @Test
    fun otherLanguagesFallBackToUsSpanish() {
        assertEquals("es-US", SpeechVoices.spanishTag("en-US"))
        assertEquals("es-US", SpeechVoices.spanishTag("es-XA"))
    }

    @Test
    fun bestMatchPrefersExactThenRegionThenAnySpanish() {
        val available = listOf("en-US", "es-ES", "es-US", "es-MX")
        assertEquals("es-MX", SpeechVoices.bestMatch("es-MX", available))
        assertEquals("es-US", SpeechVoices.bestMatch("es-CU", available))
        assertEquals("es-ES", SpeechVoices.bestMatch("es-CU", listOf("en-US", "es-ES")))
        assertNull(SpeechVoices.bestMatch("es-CU", listOf("en-US", "es-XA")))
    }

    @Test
    fun filtersUnusableVoices() {
        assertTrue(SpeechVoices.isSelectable("es-us-x-esd-local", "es-US", notInstalled = false, requiresNetwork = false))
        assertFalse(SpeechVoices.isSelectable("es-us-x-esd-network", "es-US", notInstalled = false, requiresNetwork = true))
        assertFalse(SpeechVoices.isSelectable("es-us-x-esd-local", "es-US", notInstalled = true, requiresNetwork = false))
        assertFalse(SpeechVoices.isSelectable("es-US-language", "es-US", notInstalled = false, requiresNetwork = false))
        assertFalse(SpeechVoices.isSelectable("es-us-x-star-1", "es-US", notInstalled = false, requiresNetwork = false))
        assertFalse(SpeechVoices.isSelectable("en-xa-x-a", "en-XA", notInstalled = false, requiresNetwork = false))
    }
}
