// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.common

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
actual fun AudioPlayer(
    path: String,
    durationMs: Long?,
    modifier: Modifier,
) {
    val player = remember(path) { MediaPlayer() }
    var prepared by remember(path) { mutableStateOf(false) }
    var failed by remember(path) { mutableStateOf<String?>(null) }
    var isPlaying by remember(path) { mutableStateOf(false) }
    var currentMs by remember(path) { mutableLongStateOf(0L) }
    var totalMs by remember(path) { mutableLongStateOf(durationMs ?: 0L) }

    DisposableEffect(path) {
        runCatching {
            player.setOnPreparedListener { mp ->
                prepared = true
                totalMs = mp.duration.toLong().coerceAtLeast(durationMs ?: 0L)
            }
            player.setOnCompletionListener {
                isPlaying = false
                currentMs = totalMs
            }
            player.setOnErrorListener { _, what, extra ->
                failed = "MediaPlayer error ($what/$extra)"
                isPlaying = false
                true
            }
            player.setDataSource(path)
            player.prepareAsync()
        }.onFailure { failed = it.message ?: "No se pudo abrir el audio" }

        onDispose {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
        }
    }

    LaunchedEffect(isPlaying, prepared) {
        while (isPlaying && prepared) {
            currentMs = runCatching { player.currentPosition.toLong() }.getOrDefault(currentMs)
            delay(120)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                if (failed != null) return@IconButton
                if (isPlaying) {
                    runCatching { player.pause() }
                    isPlaying = false
                } else {
                    if (currentMs >= totalMs && totalMs > 0) {
                        runCatching { player.seekTo(0) }
                        currentMs = 0L
                    }
                    runCatching { player.start() }.onSuccess { isPlaying = true }
                }
            },
            enabled = prepared && failed == null,
        ) {
            Text(
                text = if (failed != null) "⚠" else if (isPlaying) "⏸" else "▶",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        Spacer(Modifier.width(4.dp))
        val progress = if (totalMs > 0) (currentMs.toFloat() / totalMs).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatDuration(currentMs) + " / " + formatDuration(totalMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
