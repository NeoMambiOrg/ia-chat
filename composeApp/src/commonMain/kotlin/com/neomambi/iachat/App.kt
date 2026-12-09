// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import com.neomambi.iachat.app.AppNavHost
import com.neomambi.iachat.app.IaChatTheme
import com.neomambi.iachat.app.ThemeMode
import com.neomambi.iachat.app.adaptive.ProvideWindowLayout
import com.neomambi.iachat.domain.model.AppSettings
import com.neomambi.iachat.domain.repo.SettingsRepository
import org.koin.compose.koinInject

@Composable
fun App() {
    val settingsRepo: SettingsRepository = koinInject()
    val settings by settingsRepo.settings.collectAsState(initial = AppSettings())
    IaChatTheme(themeMode = com.neomambi.iachat.app.DemoHooks.themeOverride() ?: settings.themeMode) {
        AppRoot()
    }
}

@Composable
fun AppFallback() {
    IaChatTheme(themeMode = ThemeMode.SYSTEM) {
        AppRoot()
    }
}

@Composable
private fun AppRoot() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            // Only consume the status bar inset at app level so screens have the
            // full window down to the bottom edge to work with. The navigation
            // bar / IME are handled per-screen, where the chat input combines
            // them via `WindowInsets.ime.union(WindowInsets.navigationBars)` so
            // the input sits flush against either the keyboard or the nav bar.
            contentWindowInsets = WindowInsets.statusBars,
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            val focusManager = LocalFocusManager.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    // Tap anywhere on the chrome (outside text fields, buttons,
                    // scroll handles, etc.) dismisses the keyboard. detectTapGestures
                    // only fires on UNCONSUMED taps so interactive widgets still win.
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    },
            ) {
                // Mide la ventana (giro, Split View, plegar/desplegar) y la bisagra.
                ProvideWindowLayout { AppNavHost() }
            }
        }
    }
}
