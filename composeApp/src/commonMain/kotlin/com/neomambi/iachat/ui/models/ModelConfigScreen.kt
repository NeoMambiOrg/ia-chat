// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.models

import com.neomambi.iachat.ui.design.centeredContent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.neomambi.freedom.offlineai.model.ModelBackend
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.freedom.offlineai.model.SamplerDefaults
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ModelConfigScreen(
    modelId: String,
    onBack: () -> Unit,
    viewModel: ModelConfigViewModel = koinViewModel(),
) {
    com.neomambi.iachat.domain.analytics.TrackScreen(
        screenName = "model_config",
        screenClass = "ModelConfigScreen",
    )
    LaunchedEffect(modelId) { viewModel.load(modelId) }
    val state by viewModel.state.collectAsState()

    // Once the save+unload completes, pop the screen so the user lands back on
    // the model list with the new settings already in effect.
    LaunchedEffect(state.applied) {
        if (state.applied) {
            viewModel.consumeApplied()
            onBack()
        }
    }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        ScreenTopBar(
            title = state.model?.name?.let { "Configurar: $it" } ?: "Configuración",
            onBack = onBack,
            isSection = false,
        )
        val model = state.model
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                model == null -> Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        state.errorMessage ?: "No se encontró el modelo.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                else -> ModelConfigForm(
                    model = model,
                    onSave = viewModel::save,
                    onCancel = onBack,
                )
            }

            if (state.isApplying) {
                ApplyingConfigOverlay()
            }
        }
    }
}

/**
 * The actual editable form. Kept stateless: receives a model + save callback,
 * holds the working draft locally so the screen-level VM only sees the final
 * snapshot when the user taps Guardar.
 */
@Composable
private fun ModelConfigForm(
    model: ModelInfo,
    onSave: (ModelInfo) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember(model.id) { mutableStateOf(model.name) }
    var description by remember(model.id) { mutableStateOf(model.description.orEmpty()) }
    var maxNumTokens by remember(model.id) { mutableStateOf(model.maxNumTokens.toString()) }
    var topK by remember(model.id) { mutableStateOf(model.sampler.topK.toString()) }
    var topP by remember(model.id) { mutableStateOf(model.sampler.topP.toString()) }
    var temperature by remember(model.id) { mutableStateOf(model.sampler.temperature.toString()) }
    var backend by remember(model.id) { mutableStateOf(model.backend) }
    var supportImage by remember(model.id) { mutableStateOf(model.supportImage) }
    var supportAudio by remember(model.id) { mutableStateOf(model.supportAudio) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .centeredContent()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ConfigSection(title = "Identidad") {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    minLines = 1,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ConfigSection(title = "Backend") {
                BackendSegmented(
                    selected = backend,
                    onSelect = { backend = it },
                )
            }

            ConfigSection(title = "Capacidades") {
                CapabilityRow(
                    label = "Soporta imágenes",
                    caption = "El modelo puede recibir adjuntos de imagen.",
                    checked = supportImage,
                    onCheckedChange = { supportImage = it },
                )
                Spacer(Modifier.height(4.dp))
                CapabilityRow(
                    label = "Soporta audio",
                    caption = "El modelo puede recibir adjuntos de audio.",
                    checked = supportAudio,
                    onCheckedChange = { supportAudio = it },
                )
            }

            ConfigSection(title = "Contexto") {
                OutlinedTextField(
                    value = maxNumTokens,
                    onValueChange = { maxNumTokens = it.filter { c -> c.isDigit() } },
                    label = { Text("Max tokens") },
                    supportingText = {
                        Text(
                            "Recomendado: 20.000. Valores altos aumentan el consumo de memoria al cargar el modelo.",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ConfigSection(title = "Sampler") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = topK,
                        onValueChange = { topK = it.filter { c -> c.isDigit() } },
                        label = { Text("Top-K") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = topP,
                        onValueChange = { topP = it },
                        label = { Text("Top-P") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = temperature,
                        onValueChange = { temperature = it },
                        label = { Text("Temperature") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // Sticky action bar: keeps Guardar / Cancelar in reach without forcing
        // the user to scroll back to the bottom on long forms.
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .centeredContent()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Cancelar", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = {
                    val updated = model.copy(
                        name = name.trim().ifBlank { model.name },
                        description = description.trim().ifBlank { null },
                        maxNumTokens = maxNumTokens.toIntOrNull()?.coerceAtLeast(64) ?: model.maxNumTokens,
                        backend = backend,
                        supportImage = supportImage,
                        supportAudio = supportAudio,
                        sampler = SamplerDefaults(
                            topK = topK.toIntOrNull()?.coerceAtLeast(1) ?: model.sampler.topK,
                            topP = topP.toFloatOrNull()?.coerceIn(0f, 1f) ?: model.sampler.topP,
                            temperature = temperature.toFloatOrNull()?.coerceAtLeast(0f) ?: model.sampler.temperature,
                        ),
                    )
                    onSave(updated)
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Guardar", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ConfigSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 1.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun BackendSegmented(
    selected: ModelBackend,
    onSelect: (ModelBackend) -> Unit,
) {
    val options = remember { listOf(ModelBackend.CPU, ModelBackend.GPU) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { backend ->
                val isSelected = backend == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { onSelect(backend) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            backend.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CapabilityRow(
    label: String,
    caption: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Blocking overlay shown while the engine is being unloaded so changes pick
 * up on next inference. Same visual language as the chat's loading overlay
 * (scrim + centered card) so the user reads it as the same kind of pause.
 */
@Composable
private fun ApplyingConfigOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
            .clickable(
                enabled = true,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { /* consume taps */ },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 260.dp, max = 340.dp)
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "Reimportando…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Aplicando los cambios y recargando el motor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
