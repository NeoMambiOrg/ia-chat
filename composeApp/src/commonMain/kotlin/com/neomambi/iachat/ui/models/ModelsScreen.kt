// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.models

import com.neomambi.iachat.ui.design.centeredContent
import com.neomambi.iachat.ui.icons.Cpu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neomambi.iachat.app.rememberModelFilePicker
import com.neomambi.iachat.data.remote.dto.ModelDto
import com.neomambi.freedom.offlineai.download.DownloadStatus
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.freedom.offlineai.model.ModelSource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ModelsScreen(
    onBack: () -> Unit = {},
    onAddModel: () -> Unit = {},
    onConfigureModel: (String) -> Unit = {},
    viewModel: ModelsViewModel = koinViewModel(),
) {
    com.neomambi.iachat.domain.analytics.TrackScreen(screenName = "models", screenClass = "ModelsScreen")
    val state by viewModel.state.collectAsState()
    var reimportTarget by remember { mutableStateOf<ModelInfo?>(null) }

    val pickModelFile = rememberModelFilePicker { uri, name ->
        val target = reimportTarget
        if (target != null) {
            viewModel.reimport(target, uri, name)
            reimportTarget = null
        } else {
            viewModel.import(uri, name)
        }
    }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenTopBar(title = "Modelos", onBack = onBack)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .centeredContent()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "Modelos instalados",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Modelos disponibles en este dispositivo. Toca \"+ Añadir modelo\" para descargar uno nuevo del catálogo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onAddModel,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("+  Añadir modelo", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = pickModelFile,
                    enabled = !state.isImporting,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(if (state.isImporting) "Importando…" else "Importar archivo")
                }
            }
        }

        if (state.isImporting) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Copiando el archivo a la carpeta de la app…", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        val p = state.importProgress
                        if (p != null) {
                            LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        // Captured here: the item lambda runs later and `state` may have changed by then.
        val errorMessage = state.errorMessage
        if (errorMessage != null) {
            item {
                ErrorCard(
                    message = errorMessage,
                    onDismiss = viewModel::clearError,
                )
            }
        }

        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                "En este dispositivo (${state.locals.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        if (state.locals.isEmpty()) {
            item { EmptyHint("Aún no hay modelos. Toca \"+ Añadir modelo\" o importa un archivo desde el dispositivo.") }
        } else {
            items(state.locals, key = { "local_${it.id}" }) { model ->
                LocalModelRow(
                    model = model,
                    onShare = { viewModel.share(model) },
                    onDelete = { viewModel.delete(model) },
                    onConfigure = { onConfigureModel(model.id) },
                    onReimport = {
                        reimportTarget = model
                        pickModelFile()
                    },
                )
            }
        }
    }
    }
}

@Composable
private fun ImportCard(
    isImporting: Boolean,
    importProgress: Float?,
    onPickFile: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Importar desde almacenamiento", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Selecciona un archivo de modelo (.task, .tflite, .gguf, etc.) para añadirlo a la app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onPickFile, enabled = !isImporting) {
                Text(if (isImporting) "Importando…" else "Seleccionar archivo")
            }
            if (isImporting) {
                Spacer(Modifier.height(8.dp))
                if (importProgress != null) {
                    LinearProgressIndicator(progress = { importProgress }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LocalModelRow(
    model: ModelInfo,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onConfigure: () -> Unit,
    onReimport: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top row: identity (avatar + name + meta) on the left, source
            // chip on the right. No actions live up here anymore — they all
            // moved to the explicit "Opciones" button at the bottom.
            Row(verticalAlignment = Alignment.CenterVertically) {
                ModelAvatar()
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        model.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${formatBytes(model.sizeBytes)} • ${model.fileName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "${model.maxNumTokens} tokens • ${model.backend}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SourceBadge(model.source)
            }

            Spacer(Modifier.height(10.dp))

            // Bottom action row: "Opciones" anchored to the right. The
            // DropdownMenu's anchor lives inside this Box so the menu
            // pops directly above the button instead of from the row top.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Box {
                    OutlinedButton(
                        onClick = { menuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 16.dp,
                            vertical = 8.dp,
                        ),
                    ) {
                        Text("Opciones", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "⌄",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Configuración") },
                            onClick = {
                                menuExpanded = false
                                onConfigure()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Reimportar") },
                            onClick = {
                                menuExpanded = false
                                onReimport()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Compartir") },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteModelRow(
    item: AvailableModel,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
) {
    val dto = item.dto
    val status = item.status
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(dto.name, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                "${formatBytes(dto.sizeBytes)} • ${dto.backend} • v${dto.version}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!dto.description.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(dto.description, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            when (status) {
                is DownloadStatus.Running -> {
                    val pct = if (status.totalBytes > 0) {
                        (status.bytesDownloaded.toDouble() / status.totalBytes).toFloat().coerceIn(0f, 1f)
                    } else null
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
                        "${formatBytes(status.bytesDownloaded)} / ${formatBytes(status.totalBytes)}$rate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    com.neomambi.iachat.ui.design.StopDownloadButton(onCancel)
                }
                is DownloadStatus.Enqueued -> {
                    Text("En cola…", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    com.neomambi.iachat.ui.design.StopDownloadButton(onCancel)
                }
                is DownloadStatus.Failed -> {
                    Text(
                        "Error: ${status.message ?: "desconocido"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onDownload) { Text("Reintentar") }
                }
                is DownloadStatus.Cancelled -> {
                    Text("Cancelado", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onDownload) { Text("Reanudar") }
                }
                else -> {
                    Button(onClick = onDownload) { Text("Descargar") }
                }
            }
        }
    }
}

@Composable
private fun SourceBadge(source: ModelSource) {
    val (label, color) = when (source) {
        ModelSource.DOWNLOAD -> "Descargado" to MaterialTheme.colorScheme.primary
        ModelSource.IMPORT -> "Importado" to MaterialTheme.colorScheme.tertiary
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun ScreenTopBar(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    isSection: Boolean = true,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    com.neomambi.iachat.ui.design.NmTopBar(
        title = title,
        subtitle = subtitle,
        onBack = onBack,
        isSection = isSection,
        actions = actions,
    )
}

@Composable
private fun ModelAvatar() {
    com.neomambi.iachat.ui.icons.IconTile(
        com.neomambi.iachat.ui.icons.NmIcons.Cpu,
        com.neomambi.iachat.ui.icons.IconTone.Blue,
        size = 42.dp,
        iconSize = 22.dp,
    )
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${kb.format1()} KB"
    val mb = kb / 1024.0
    if (mb < 1024) return "${mb.format1()} MB"
    val gb = mb / 1024.0
    return "${gb.format1()} GB"
}

private fun Double.format1(): String {
    val rounded = (this * 10).toLong() / 10.0
    return rounded.toString()
}
