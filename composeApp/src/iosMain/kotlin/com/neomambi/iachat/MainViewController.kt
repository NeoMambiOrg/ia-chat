// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

import com.neomambi.freedom.offlineai.OfflineAi
import androidx.compose.ui.window.ComposeUIViewController
import com.neomambi.iachat.analytics.NativeAnalyticsBridge
import com.neomambi.iachat.data.db.AppDatabase
import com.neomambi.iachat.data.db.ContainerPathMigration
import com.neomambi.iachat.di.commonModule
import com.neomambi.iachat.di.iosModule
import com.neomambi.iachat.domain.catalog.CatalogBootstrap
import com.neomambi.freedom.offlineai.inference.InferenceEngine
import com.neomambi.iachat.domain.share.PendingChatImports
import com.neomambi.freedom.offlineai.download.NativeDownloadBridge
import com.neomambi.freedom.offlineai.inference.NativeLlmBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationDidReceiveMemoryWarningNotification

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun MainViewController(): platform.UIKit.UIViewController {
    // Ganchos de prueba/capturas (`-demo_model auto …`): sólo en el binario de depuración.
    if (kotlin.native.Platform.isDebugBinary) {
        com.neomambi.iachat.app.DemoHooks.configure { key ->
            platform.Foundation.NSUserDefaults.standardUserDefaults.stringForKey(key)
        }
    }
    return ComposeUIViewController { App() }
}

/**
 * Entry point for the Swift app (`iOSApp.swift`): wires the Swift-side
 * bridges into Koin and replicates what `IaChatApplication` does on Android
 * (catalog bootstrap, unloading the model in the background or under memory
 * pressure).
 */
object IosApp {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingUnloadJob: Job? = null
    private var started = false

    fun start(
        llmBridge: NativeLlmBridge,
        downloadBridge: NativeDownloadBridge,
        analyticsBridge: NativeAnalyticsBridge,
    ) {
        if (started) return
        started = true
        OfflineAi.strings = IaChatStrings
        startKoin {
            modules(commonModule, iosModule(llmBridge, downloadBridge, analyticsBridge))
        }
        val koin = KoinPlatform.getKoin()
        appScope.launch {
            ContainerPathMigration.run(koin.get<AppDatabase>())
            // Seed the catalog DB on first launch and refresh it from the backend.
            koin.get<CatalogBootstrap>().runOnAppStart()
        }
        // Eagerly create the downloader so background-session events from a
        // previous launch find their listener.
        koin.get<com.neomambi.freedom.offlineai.download.DownloadOrchestrator>()
        observeLifecycle()
    }

    /** Called by Swift's `onOpenURL` with `.iacnm` files opened from other apps. */
    fun handleOpenUrl(url: String) {
        KoinPlatform.getKoin().get<PendingChatImports>().push(url)
    }

    private fun observeLifecycle() {
        val center = NSNotificationCenter.defaultCenter
        val main = NSOperationQueue.mainQueue
        center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, main) { _ ->
            // Delayed so quick app switches don't pay for reloading the model.
            scheduleUnload(BACKGROUND_UNLOAD_GRACE_MS)
        }
        center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, main) { _ ->
            pendingUnloadJob?.cancel()
            pendingUnloadJob = null
        }
        center.addObserverForName(UIApplicationDidReceiveMemoryWarningNotification, null, main) { _ ->
            scheduleUnload(0)
        }
    }

    private fun scheduleUnload(delayMs: Long) {
        pendingUnloadJob?.cancel()
        pendingUnloadJob = appScope.launch {
            delay(delayMs)
            val engine: InferenceEngine = KoinPlatform.getKoin().get()
            // Don't yank the model out from under an in-flight generation.
            if (engine.isBusy.value) return@launch
            runCatching { engine.unload() }
        }
    }

    private const val BACKGROUND_UNLOAD_GRACE_MS = 30_000L
}
