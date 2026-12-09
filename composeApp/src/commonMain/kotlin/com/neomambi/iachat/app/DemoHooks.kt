// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.app

/**
 * Ganchos para pruebas y capturas de tienda, sólo en compilaciones de depuración: permiten
 * abrir la app con un modelo ya elegido, un mensaje enviado de verdad al modelo, una sección
 * abierta o un tema fijo, sin tocar la pantalla. En las compilaciones de release no se leen
 * nunca (las plataformas sólo llaman a [configure] si la app es depurable).
 *
 * Android: `adb shell am start -n com.neomambi.iachat/.MainActivity --es demo_model auto --es demo_prompt "Hola"`
 * iOS: `xcrun simctl launch <udid> com.neomambi.iachat -demo_model auto -demo_prompt "Hola"`
 */
object DemoHooks {
    var enabled: Boolean = false
        private set

    /** "auto" (el primero descargado) o parte del id / nombre del modelo. */
    var model: String? = null
        private set
    var prompt: String? = null
        private set
    /** false: deja [prompt] escrito en la caja sin enviarlo. */
    var send: Boolean = true
        private set
    var imagePath: String? = null
        private set
    var documentPath: String? = null
        private set
    /** models | catalog | settings */
    var section: String? = null
        private set
    /** light | dark */
    var theme: String? = null
        private set
    /** true / false fija la barra de métricas en vivo; null la deja como esté. */
    var metrics: Boolean? = null
        private set
    var attachMenu: Boolean = false
        private set
    var drawer: Boolean = false
        private set

    fun configure(read: (key: String) -> String?) {
        model = read("demo_model")
        prompt = read("demo_prompt")
        send = read("demo_send") != "false"
        imagePath = read("demo_image")
        documentPath = read("demo_document")
        section = read("demo_section")
        theme = read("demo_theme")
        metrics = read("demo_metrics")?.let { it == "true" }
        attachMenu = read("demo_attach_menu") == "true"
        drawer = read("demo_drawer") == "true"
        enabled = listOf(model, prompt, imagePath, documentPath, section, theme).any { it != null } ||
            metrics != null || attachMenu || drawer
    }

    fun themeOverride(): ThemeMode? = when (theme) {
        "light" -> ThemeMode.LIGHT
        "dark" -> ThemeMode.DARK
        else -> null
    }
}

/** Lee un archivo local para los ganchos de demostración (imagen o documento a adjuntar). */
expect fun demoReadFile(path: String): ByteArray?
