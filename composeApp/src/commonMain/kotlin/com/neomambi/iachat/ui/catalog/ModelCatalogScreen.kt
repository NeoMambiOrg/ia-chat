// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.catalog

import com.neomambi.iachat.ui.design.centeredContent
import com.neomambi.iachat.ui.design.hairlineColor
import com.neomambi.iachat.ui.icons.Cpu
import com.neomambi.iachat.ui.icons.IconTile
import com.neomambi.iachat.ui.icons.IconTone
import com.neomambi.iachat.ui.icons.NmIcons
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.grid.items

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neomambi.freedom.offlineai.download.DownloadStatus
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ModelCatalogScreen(
    onBack: () -> Unit = {},
    viewModel: ModelCatalogViewModel = koinViewModel(),
) {
    com.neomambi.iachat.domain.analytics.TrackScreen(screenName = "catalog", screenClass = "ModelCatalogScreen")
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        com.neomambi.iachat.ui.models.ScreenTopBar(
            title = "Catálogo de modelos",
            onBack = onBack,
            subtitle = if (state.totalCount > 0) "${state.totalCount} modelos disponibles" else null,
        )

        Column(modifier = Modifier.centeredContent(1100.dp).padding(horizontal = 16.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar nombre, repo, archivo o tarea…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
            if (state.isLoading) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (state.errorMessage != null) {
                Spacer(Modifier.height(6.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            state.errorMessage!!,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        TextButton(onClick = viewModel::clearError) { Text("Cerrar") }
                    }
                }
            }
        }

        if (state.entries.isEmpty() && !state.isLoading) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.query.isBlank())
                            "No hay modelos en el catálogo."
                        else
                            "No se encontraron modelos para \"${state.query}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.query.isBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = viewModel::refresh) { Text("Reintentar") }
                    }
                }
            }
        } else {
            // Una columna en el móvil; en tablet las tarjetas se reparten en varias.
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 340.dp),
                modifier = Modifier.weight(1f).centeredContent(1100.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.entries, key = { it.dto.id }) { entry ->
                    CatalogCard(
                        entry = entry,
                        onDownload = { viewModel.download(entry.dto) },
                        onCancel = { viewModel.cancel(entry.dto.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogCard(
    entry: CatalogEntry,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
) {
    val model = entry.model
    val cfg = model.defaultConfig
    val colors = MaterialTheme.colorScheme
    val tone = when {
        model.name.contains("gemma", ignoreCase = true) -> IconTone.Blue
        model.name.contains("qwen", ignoreCase = true) -> IconTone.Purple
        model.name.contains("deepseek", ignoreCase = true) -> IconTone.Indigo
        else -> IconTone.Teal
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .border(1.dp, hairlineColor(), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(NmIcons.Cpu, tone, size = 44.dp, iconSize = 24.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (model.modelId.isNotBlank()) {
                    Text(
                        text = model.modelId,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Lo que importa para elegir: tamaño, memoria, acelerador, contexto y lo que entiende.
        val chips = buildList<Pair<String, IconTone>> {
            if (model.sizeInBytes > 0) add(formatBytes(model.sizeInBytes) to IconTone.Blue)
            if (model.minDeviceMemoryInGb > 0) add("RAM ${model.minDeviceMemoryInGb} GB" to IconTone.Orange)
            val accel = cfg.accelerators.split(',').map { it.trim().uppercase() }.filter { it.isNotBlank() }.joinToString("/")
            if (accel.isNotBlank()) add(accel to IconTone.Slate)
            if (cfg.maxTokens > 0) add("Contexto ${cfg.maxTokens}" to IconTone.Teal)
            add("Texto" to IconTone.Purple)
            if (model.llmSupportImage) add("Imagen" to IconTone.Pink)
            if (model.llmSupportAudio) add("Audio" to IconTone.Red)
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            chips.forEach { (label, t) -> Tag(label = label, tone = t) }
        }

        val plainDescription = entry.dto.description
        if (!plainDescription.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = plainDescription,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(14.dp))
        CatalogActionRow(
            installed = entry.installed,
            updateAvailable = entry.updateAvailable,
            status = entry.status,
            onDownload = onDownload,
            onCancel = onCancel,
        )
    }
}

@Composable
private fun Tag(label: String, tone: IconTone) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tone.container())
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tone.tint(),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun CatalogActionRow(
    installed: Boolean,
    updateAvailable: Boolean,
    status: DownloadStatus,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
) {
    val idle = status is DownloadStatus.Idle || status is DownloadStatus.Succeeded
    if (installed && updateAvailable && idle) {
        Column {
            Text(
                text = "Hay una versión nueva de este modelo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            com.neomambi.iachat.ui.chat.PillButton("Actualizar", primary = true, onClick = onDownload)
        }
        return
    }
    if (installed && !updateAvailable) {
        Text(
            text = "Instalado · listo para usar sin conexión",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        return
    }
    when (status) {
        is DownloadStatus.Running -> {
            val pct = if (status.totalBytes > 0)
                (status.bytesDownloaded.toDouble() / status.totalBytes).toFloat().coerceIn(0f, 1f)
            else null
            Column {
                if (pct != null) {
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(4.dp))
                val rate = when {
                    status.isPaused -> " · En pausa: sigue cuando vuelva la conexión"
                    status.rateBps > 0 -> " · ${formatBytes(status.rateBps)}/s"
                    else -> ""
                }
                Text(
                    text = "${formatBytes(status.bytesDownloaded)} / ${formatBytes(status.totalBytes)}$rate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                com.neomambi.iachat.ui.design.StopDownloadButton(onCancel)
            }
        }
        is DownloadStatus.Enqueued -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("En cola…", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(8.dp))
                com.neomambi.iachat.ui.design.StopDownloadButton(onCancel)
            }
        }
        is DownloadStatus.Failed -> {
            Column {
                Text(
                    "Error: ${status.message ?: "desconocido"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(6.dp))
                com.neomambi.iachat.ui.chat.PillButton("Reintentar", primary = true, onClick = onDownload)
            }
        }
        is DownloadStatus.Cancelled -> {
            Column {
                Text("Cancelado", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Button(onClick = onDownload) { Text("Reanudar") }
            }
        }
        is DownloadStatus.Succeeded,
        is DownloadStatus.Idle,
        -> {
            com.neomambi.iachat.ui.chat.PillButton("Descargar", primary = true, onClick = onDownload)
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${(kb * 10).toLong() / 10.0} KB"
    val mb = kb / 1024.0
    if (mb < 1024) return "${(mb * 10).toLong() / 10.0} MB"
    val gb = mb / 1024.0
    return "${(gb * 10).toLong() / 10.0} GB"
}
