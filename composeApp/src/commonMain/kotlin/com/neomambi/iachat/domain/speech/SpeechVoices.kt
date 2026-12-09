// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC
//
// Portions of this file may be adapted from Google AI Edge Gallery
// (https://github.com/google-ai-edge/gallery), Copyright 2025-2026 Google LLC,
// licensed under the Apache License, Version 2.0. Modified by Neo Mambi, LLC:
// rewritten for Kotlin Multiplatform (Android and iOS). See NOTICE.

package com.neomambi.iachat.domain.speech

/**
 * Reglas comunes para elegir idioma y voz del sistema, sin depender de la plataforma.
 */
object SpeechVoices {

    /** Idioma de las voces y del dictado cuando el del dispositivo no es español. */
    const val FALLBACK_TAG = "es-US"

    /**
     * Si el dispositivo está en español se usa su variante (es-ES, es-MX…); si no, es-US,
     * el español más común entre las voces y reconocedores instalados.
     */
    fun spanishTag(deviceTag: String): String {
        val tag = normalize(deviceTag)
        return if (tag.substringBefore('-').equals("es", ignoreCase = true) && !isPseudoLocale(tag)) tag
        else FALLBACK_TAG
    }

    /**
     * De [available] (etiquetas BCP-47), la que mejor encaja con [wanted]: la misma, la
     * misma lengua y región, o cualquier español; null si no hay ninguna en español.
     */
    fun bestMatch(wanted: String, available: Collection<String>): String? {
        val w = normalize(wanted)
        val candidates = available.map(::normalize).filterNot(::isPseudoLocale)
        candidates.firstOrNull { it.equals(w, ignoreCase = true) }?.let { return it }
        val lang = w.substringBefore('-')
        val region = w.substringAfter('-', "").substringAfterLast('-')
        if (region.isNotEmpty()) {
            candidates.firstOrNull {
                it.substringBefore('-').equals(lang, true) && it.substringAfterLast('-').equals(region, true)
            }?.let { return it }
        }
        candidates.firstOrNull { it.equals(FALLBACK_TAG, ignoreCase = true) }?.let { return it }
        return candidates.firstOrNull { it.substringBefore('-').equals("es", ignoreCase = true) }
    }

    /**
     * Si una voz del sistema se puede usar (filtro de AI Edge Gallery, commit af9bfd5):
     * fuera los paquetes sin instalar, las que necesitan red, los alias sintéticos de
     * idioma heredados, las voces internas de ML Kit / Speech Services (-x-star, -x-gx)
     * y los pseudo-idiomas de prueba (-XA, -XB, -XC).
     */
    fun isSelectable(
        name: String,
        localeTag: String?,
        notInstalled: Boolean,
        requiresNetwork: Boolean,
    ): Boolean {
        if (notInstalled || requiresNetwork) return false
        val n = name.lowercase()
        if (n.isBlank()) return false
        if (n.contains("legacysetlanguagevoice") || n.endsWith("-language")) return false
        if (n.contains("-x-star") || n.contains("-x-gx") || n.contains("star_voice")) return false
        if (localeTag.isNullOrBlank() || localeTag.equals("und", ignoreCase = true)) return false
        return !isPseudoLocale(localeTag)
    }

    fun isPseudoLocale(tag: String): Boolean {
        val t = normalize(tag).uppercase()
        return t.endsWith("-XA") || t.endsWith("-XB") || t.endsWith("-XC")
    }

    private fun normalize(tag: String): String = tag.trim().replace('_', '-')
}
