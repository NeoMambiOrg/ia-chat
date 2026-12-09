// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.common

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
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.Foundation.NSURL

@Composable
actual fun AudioPlayer(
    path: String,
    durationMs: Long?,
    modifier: Modifier,
) {
    val player = remember(path) {
        runCatching { AVAudioPlayer(contentsOfURL = NSURL.fileURLWithPath(path), error = null) }.getOrNull()
    }
    val failed = remember(player) { player == null || !player.prepareToPlay() }
    var isPlaying by remember(path) { mutableStateOf(false) }
    var currentMs by remember(path) { mutableLongStateOf(0L) }
    val totalMs = remember(path) {
        ((player?.duration ?: 0.0) * 1000).toLong().coerceAtLeast(durationMs ?: 0L)
    }

    DisposableEffect(path) {
        onDispose { player?.stop() }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val p = player ?: break
            currentMs = (p.currentTime * 1000).toLong()
            if (!p.playing) {
                // Reached the end: AVAudioPlayer stops by itself.
                isPlaying = false
                currentMs = totalMs
            }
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
                val p = player ?: return@IconButton
                if (isPlaying) {
                    p.pause()
                    isPlaying = false
                } else {
                    AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, error = null)
                    AVAudioSession.sharedInstance().setActive(true, error = null)
                    if (currentMs >= totalMs && totalMs > 0) {
                        p.currentTime = 0.0
                        currentMs = 0L
                    }
                    if (p.play()) isPlaying = true
                }
            },
            enabled = !failed,
        ) {
            Text(
                text = if (failed) "⚠" else if (isPlaying) "⏸" else "▶",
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
