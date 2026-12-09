// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.domain.catalog

import com.neomambi.iachat.data.remote.BundledPromptsAsset
import com.neomambi.iachat.data.remote.LocalCatalogProvider
import com.neomambi.iachat.data.remote.PromptsProvider
import com.neomambi.iachat.data.remote.RemoteCatalogApi
import com.neomambi.iachat.data.remote.dto.ModelManifestDto
import com.neomambi.iachat.domain.repo.CatalogRepository
import com.neomambi.iachat.domain.repo.PromptsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Wires the catalog + prompts source of truth on every app start:
 *
 *  1. **First launch seed.** If either DB table is empty, populate it from the
 *     matching bundled asset (`models.json` for the catalog,
 *     `prompts.json` for the system + repeat prompts). This guarantees the
 *     app has something to show even with no network access ever.
 *  2. **Best-effort remote refresh.** Fetch the unified manifest from the
 *     Neo Mambí backend. On success, replace the local catalog with the
 *     upstream set (added/removed/updated rows handled atomically) and
 *     overwrite the prompts when the response includes them.
 *
 * Installed models (downloaded files) live in a different table and are
 * untouched — if upstream removes a model the user already downloaded, the
 * file + its per-model config stay on the device.
 *
 * Idempotent: calling [run] more than once per process is a no-op after the
 * first invocation.
 */
class CatalogBootstrap(
    private val catalogRepo: CatalogRepository,
    private val promptsRepo: PromptsRepository,
    private val promptsProvider: PromptsProvider,
    private val localProvider: LocalCatalogProvider,
    private val bundledPrompts: BundledPromptsAsset,
    private val remoteApi: RemoteCatalogApi,
) {
    private val mutex = Mutex()
    private var alreadyRan = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun runOnAppStart() {
        scope.launch { run() }
    }

    suspend fun run() = mutex.withLock {
        if (alreadyRan) return@withLock
        alreadyRan = true
        log("starting bootstrap")

        // First-launch seed of the catalog table.
        runCatching {
            val existing = catalogRepo.count()
            log("catalog row count = $existing")
            if (existing == 0) {
                localProvider.load().onSuccess { manifest ->
                    if (manifest.models.isNotEmpty()) {
                        catalogRepo.syncFromManifest(manifest)
                        log("SEEDED ${manifest.models.size} models from bundled asset")
                    } else {
                        log("bundled models.json parsed OK but had 0 models")
                    }
                }.onFailure { t ->
                    log("bundled models.json seed FAILED: ${t::class.simpleName} — ${t.message}", isError = true)
                }
            }
        }.onFailure { t ->
            log("catalog seed step threw: ${t::class.simpleName} — ${t.message}", isError = true)
        }

        // First-launch seed of the prompts row.
        runCatching {
            val current = promptsRepo.get()
            log("prompts row exists = ${current.system.isNotBlank() || current.repeat.isNotBlank()}")
            if (current.system.isBlank() && current.repeat.isBlank()) {
                val bundled = bundledPrompts.load()
                if (bundled.system.isNotBlank() || bundled.repeat.isNotBlank()) {
                    promptsRepo.replace(system = bundled.system, repeat = bundled.repeat)
                    promptsProvider.invalidate()
                    log("SEEDED prompts from bundled asset")
                } else {
                    log("bundled prompts.json parsed OK but both fields empty")
                }
            }
        }.onFailure { t ->
            log("prompts seed step threw: ${t::class.simpleName} — ${t.message}", isError = true)
        }

        // Best-effort remote refresh.
        runCatching {
            log("fetching remote manifest…")
            remoteApi.fetch()
                .onSuccess { manifest ->
                    log("remote OK: ${manifest.models.size} models, system=${manifest.system != null}, repeat=${manifest.repeat != null}")
                    applyRemoteManifest(manifest)
                }
                .onFailure { t ->
                    log("remote refresh failed: ${t::class.simpleName} — ${t.message}")
                }
        }
        log("bootstrap finished")
    }

    /**
     * Single logger so all bootstrap output uses a consistent tag — `adb logcat`
     * can filter for [CatalogBootstrap] to see seed + sync activity at a glance.
     */
    private fun log(msg: String, isError: Boolean = false) {
        val line = "[CatalogBootstrap] $msg"
        println(if (isError) "E $line" else line)
    }

    private suspend fun applyRemoteManifest(manifest: ModelManifestDto) {
        catalogRepo.syncFromManifest(manifest)
        println("[CatalogBootstrap] synced ${manifest.models.size} models from remote endpoint")

        // Replace prompts only when the response actually carries them — we
        // never want to blank out the existing prompts because the backend
        // returned partial data.
        val remoteSystem = manifest.system
        val remoteRepeat = manifest.repeat
        if (!remoteSystem.isNullOrBlank() || !remoteRepeat.isNullOrBlank()) {
            val current = promptsRepo.get()
            promptsRepo.replace(
                system = remoteSystem?.takeIf { it.isNotBlank() } ?: current.system,
                repeat = remoteRepeat?.takeIf { it.isNotBlank() } ?: current.repeat,
            )
            promptsProvider.invalidate()
            println("[CatalogBootstrap] prompts updated from remote endpoint")
        }
    }
}
