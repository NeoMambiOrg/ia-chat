// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.chat

import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentExtensionTest {
    @Test
    fun keepsOnlyTheExtension() {
        assertEquals("pdf", documentExtension("Contrato de Ejemplo.PDF"))
        assertEquals("txt", documentExtension("notas.v2.txt"))
    }

    @Test
    fun noExtensionOrOddValuesBecomeNone() {
        assertEquals("none", documentExtension(null))
        assertEquals("none", documentExtension("sin_extension"))
        assertEquals("none", documentExtension("archivo.una extension rara"))
    }
}
