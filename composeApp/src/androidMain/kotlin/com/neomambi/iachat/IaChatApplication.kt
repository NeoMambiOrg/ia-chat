// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.os.Bundle
import android.util.Log
import androidx.work.Configuration
import com.neomambi.iachat.di.androidModule
import com.neomambi.iachat.di.commonModule
import com.neomambi.iachat.domain.catalog.CatalogBootstrap
import com.neomambi.freedom.offlineai.inference.InferenceEngine
import com.neomambi.freedom.offlineai.storage.StorageLocator
import com.neomambi.freedom.offlineai.OfflineAi
import com.neomambi.freedom.offlineai.document.PdfTextExtractor
import com.neomambi.freedom.offlineai.download.DownloadOrchestrator
import com.neomambi.freedom.offlineai.download.DownloadedModels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import java.io.File

class IaChatApplication : Application(), Configuration.Provider {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var startedActivities = 0
    private var pendingUnloadJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        OfflineAi.strings = IaChatStrings
        loadNativeLibraries()
        // PDFBox Android needs the application context once before any PDF parse.
        runCatching { PdfTextExtractor.init(this) }
        startKoin {
            androidContext(this@IaChatApplication)
            modules(commonModule, androidModule)
        }
        cleanUpOrphanTmpFiles()
        // Seed the catalog DB on first launch and try to refresh from the
        // backend on every start. Network failures are silent — local-only
        // catalog still works.
        get<CatalogBootstrap>().runOnAppStart()
        // Created now so a download WorkManager resumes after a process restart
        // finds where to register the model.
        get<DownloadOrchestrator>()
        registerActivityLifecycleCallbacks(LifecycleTracker())
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            unloadEngineNow()
        }
    }

    private fun loadNativeLibraries() {
        listOf("litertlm_jni").forEach { name ->
            try {
                System.loadLibrary(name)
            } catch (t: Throwable) {
                Log.w(TAG, "No se pudo cargar $name: ${t.message}")
            }
        }
    }

    private fun cleanUpOrphanTmpFiles() {
        appScope.launch {
            runCatching {
                val storage = get<StorageLocator>()
                val baseDir = File(storage.modelsBaseDir())
                if (!baseDir.exists()) return@launch
                baseDir.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(DownloadedModels.PARTIAL_FILE_SUFFIX) }
                    .forEach { it.delete() }
            }
        }
    }

    private fun unloadEngineNow() {
        pendingUnloadJob?.cancel()
        pendingUnloadJob = appScope.launch {
            // Don't yank the model out from under an in-flight generation.
            val engine: InferenceEngine = get()
            if (engine.isBusy.value) return@launch
            runCatching { engine.unload() }
        }
    }

    private fun scheduleUnloadAfterBackground() {
        pendingUnloadJob?.cancel()
        pendingUnloadJob = appScope.launch {
            delay(BACKGROUND_UNLOAD_GRACE_MS)
            val engine: InferenceEngine = get()
            // Skip the unload while the engine is mid-generation; the model stays
            // resident so the user can come back to a still-running response.
            if (engine.isBusy.value) return@launch
            runCatching { engine.unload() }
        }
    }

    private inner class LifecycleTracker : ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {
            startedActivities++
            // Coming back to foreground: cancel any pending unload.
            pendingUnloadJob?.cancel()
            pendingUnloadJob = null
        }

        override fun onActivityResumed(activity: Activity) {}
        override fun onActivityPaused(activity: Activity) {}

        override fun onActivityStopped(activity: Activity) {
            startedActivities = (startedActivities - 1).coerceAtLeast(0)
            if (startedActivities == 0) {
                // App is no longer foreground — schedule a delayed unload so quick
                // task-switches don't pay the cost of reloading the model.
                scheduleUnloadAfterBackground()
            }
        }

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

        override fun onActivityDestroyed(activity: Activity) {
            // User explicitly closed the activity (back, swipe-away from recents,
            // or system finishing). Free the model right away.
            if (activity.isFinishing) {
                unloadEngineNow()
            }
        }
    }

    companion object {
        private const val TAG = "IaChatApp"
        private const val BACKGROUND_UNLOAD_GRACE_MS = 30_000L
    }
}
