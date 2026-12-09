// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.speech

import kotlin.test.Test
import kotlin.test.assertEquals

class SpeechTextTest {

    @Test
    fun stripsEmphasisAndInlineCode() {
        assertEquals(
            "Usa el comando ls para listar, con cuidado y rápido.",
            SpeechText.fromMarkdown("Usa el comando `ls` para **listar**, con *cuidado* y __rápido__."),
        )
    }

    @Test
    fun headingsBecomeSentences() {
        assertEquals("Consejos.\nPrimero", SpeechText.fromMarkdown("## Consejos\nPrimero"))
        assertEquals("¿Por qué?", SpeechText.fromMarkdown("### ¿Por qué?"))
    }

    @Test
    fun bulletsAndNumberedLists() {
        val md = "1. **Desactiva** la descarga.\n2. Reduce la calidad.\n- Wi-Fi\n* Datos"
        assertEquals(
            "1. Desactiva la descarga.\n2. Reduce la calidad.\nWi-Fi\nDatos",
            SpeechText.fromMarkdown(md),
        )
    }

    @Test
    fun linksKeepTheirTextAndImagesTheirAlt() {
        assertEquals(
            "Mira la guía y el logo",
            SpeechText.fromMarkdown("Mira [la guía](https://x.com/a) y ![el logo](logo.png)"),
        )
    }

    @Test
    fun dropsCodeBlocksRulesAndThinking() {
        val md = "<think>pienso</think>Antes\n```kotlin\nval x = 1\n```\n---\nDespués"
        assertEquals("Antes\n\nDespués", SpeechText.fromMarkdown(md))
    }

    @Test
    fun tablesAreReadAsLists() {
        val md = "| Moneda | Valor |\n|---|---|\n| USD | 300 |"
        assertEquals("Moneda, Valor\nUSD, 300", SpeechText.fromMarkdown(md))
    }

    @Test
    fun keepsUnderscoresAndAsterisksInsideWords() {
        assertEquals("archivo_final.txt listo, 2*3", SpeechText.fromMarkdown("archivo_final.txt listo, 2*3"))
    }
}
