// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.speech

/**
 * Convierte el markdown de una respuesta en texto para leer en voz alta: quita
 * encabezados, énfasis, código, enlaces (deja su texto), imágenes (deja su texto
 * alternativo), viñetas, tablas y reglas, sin perder el contenido. Los bloques de
 * código y el razonamiento (`<think>`) se omiten: leídos en voz alta no sirven.
 */
object SpeechText {

    private val fencedCode = Regex("```[\\s\\S]*?(```|\\z)")
    private val thinkBlock = Regex("<think>[\\s\\S]*?(</think>|\\z)", RegexOption.IGNORE_CASE)
    private val image = Regex("!\\[([^\\]]*)]\\([^)]*\\)")
    private val link = Regex("\\[([^\\]]+)]\\([^)]*\\)")
    private val autoLink = Regex("<(https?://[^>]+)>")
    private val inlineCode = Regex("`([^`]+)`")
    private val boldItalic = Regex("(\\*\\*\\*|___)(.+?)\\1")
    private val bold = Regex("(\\*\\*|__)(.+?)\\1")
    private val italicStar = Regex("(?<![\\w*])\\*(?!\\s)(.+?)(?<!\\s)\\*(?![\\w*])")
    private val italicUnderscore = Regex("(?<![\\w_])_(?!\\s)(.+?)(?<!\\s)_(?![\\w_])")
    private val strike = Regex("~~(.+?)~~")
    private val heading = Regex("^\\s{0,3}#{1,6}\\s+(.*?)\\s*#*\\s*$")
    private val quote = Regex("^\\s*>+\\s?")
    private val bullet = Regex("^\\s*[-*+•]\\s+")
    private val ordered = Regex("^\\s*(\\d+)[.)]\\s+")
    private val rule = Regex("^\\s*([-*_])(\\s*\\1){2,}\\s*$")
    private val tableSeparator = Regex("^\\s*\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)*\\|?\\s*$")
    private val htmlTag = Regex("</?[a-zA-Z][^>]*>")
    private val spaces = Regex("[ \\t]{2,}")
    private val blankRuns = Regex("\n{3,}")

    fun fromMarkdown(markdown: String): String {
        var text = thinkBlock.replace(markdown, "")
        text = fencedCode.replace(text, "")
        val lines = text.lines().mapNotNull { raw ->
            var line = raw
            if (rule.matches(line) || tableSeparator.matches(line)) return@mapNotNull null
            heading.matchEntire(line)?.let { m ->
                val title = m.groupValues[1].trimEnd()
                line = if (title.isNotEmpty() && title.last() in ".:!?") title else "$title."
            }
            line = quote.replace(line, "")
            line = bullet.replace(line, "")
            line = ordered.replace(line) { "${it.groupValues[1]}. " }
            if (line.trimStart().startsWith("|")) {
                line = line.trim().trim('|').split('|').joinToString(", ") { it.trim() }
            }
            line = image.replace(line) { it.groupValues[1] }
            line = link.replace(line) { it.groupValues[1] }
            line = autoLink.replace(line) { it.groupValues[1] }
            line = inlineCode.replace(line) { it.groupValues[1] }
            line = boldItalic.replace(line) { it.groupValues[2] }
            line = bold.replace(line) { it.groupValues[2] }
            line = italicStar.replace(line) { it.groupValues[1] }
            line = italicUnderscore.replace(line) { it.groupValues[1] }
            line = strike.replace(line) { it.groupValues[1] }
            line = htmlTag.replace(line, "")
            spaces.replace(line, " ").trim()
        }
        // Las líneas en blanco separan párrafos: se deja una sola, para la pausa.
        return blankRuns.replace(lines.joinToString("\n"), "\n\n").trim()
    }
}
