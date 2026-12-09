// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.speech

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpeechChunksTest {

    @Test
    fun shortTextIsOneChunk() {
        assertEquals(listOf("Hola.\n\nAdiós."), SpeechChunks.split("Hola.\n\nAdiós.", maxChars = 100))
    }

    @Test
    fun splitsByParagraphThenSentenceThenWord() {
        val text = "Uno dos tres. Cuatro cinco seis.\n\nSiete ocho."
        val chunks = SpeechChunks.split(text, maxChars = 16)
        assertTrue(chunks.all { it.length <= 16 }, chunks.toString())
        assertEquals(text.replace("\n\n", " ").split(' ').filter { it.isNotEmpty() }, chunks.flatMap { it.split(Regex("\\s+")) })
    }

    @Test
    fun emptyTextHasNoChunks() {
        assertEquals(emptyList(), SpeechChunks.split("  \n\n "))
    }
}
