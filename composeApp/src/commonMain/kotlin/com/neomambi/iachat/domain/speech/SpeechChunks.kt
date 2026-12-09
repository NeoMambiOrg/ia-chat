// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.speech

/**
 * Parte un texto largo en trozos de como mucho [maxChars] para el motor de voz (Android
 * no acepta más de unos 4000 caracteres por enunciado). Corta por párrafos, luego por
 * frases y, si una frase sola no cabe, por palabras.
 */
object SpeechChunks {

    private val sentenceEnd = Regex("(?<=[.!?…:;])\\s+")

    fun split(text: String, maxChars: Int = 3000): List<String> {
        require(maxChars > 0)
        val out = mutableListOf<String>()
        val current = StringBuilder()
        fun flush() {
            if (current.isNotBlank()) out += current.toString().trim()
            current.clear()
        }
        fun add(piece: String, sep: String) {
            if (current.isNotEmpty() && current.length + sep.length + piece.length > maxChars) flush()
            if (current.isNotEmpty()) current.append(sep)
            current.append(piece)
        }
        for (paragraph in text.split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }) {
            if (paragraph.length <= maxChars) {
                add(paragraph, "\n\n")
                continue
            }
            for (sentence in paragraph.split(sentenceEnd).filter { it.isNotBlank() }) {
                if (sentence.length <= maxChars) {
                    add(sentence, " ")
                    continue
                }
                for (word in sentence.split(' ').filter { it.isNotEmpty() }) {
                    word.chunked(maxChars).forEach { add(it, " ") }
                }
            }
        }
        flush()
        return out
    }
}
