// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.neomambi.iachat.domain.share.PendingChatImports
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val pendingChatImports: PendingChatImports by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Ganchos de prueba/capturas: sólo en builds depurables.
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            com.neomambi.iachat.app.DemoHooks.configure { key -> intent?.getStringExtra(key) }
        }
        setContent {
            App()
        }
        // Cold-start path: the activity was launched specifically to handle an
        // incoming .nmiac file. Push the URI before composition collects so
        // the import fires as soon as the ViewModel subscribes.
        handleIncomingIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Warm-start path: the user already had the app open and tapped a
        // .nmiac elsewhere — the system delivers the new intent here.
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.let(::queueImport)
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                val uri: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
                uri?.let(::queueImport)
            }
        }
    }

    private fun queueImport(uri: Uri) {
        pendingChatImports.push(uri.toString())
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    AppFallback()
}
