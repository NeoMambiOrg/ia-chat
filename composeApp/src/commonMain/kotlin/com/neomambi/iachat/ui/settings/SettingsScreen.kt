// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.settings

import com.neomambi.iachat.ui.design.centeredContent
import com.neomambi.iachat.ui.icons.Folder
import com.neomambi.iachat.ui.icons.History
import com.neomambi.iachat.ui.icons.Moon
import com.neomambi.iachat.ui.icons.Shield
import com.neomambi.iachat.ui.icons.Sparkles
import com.neomambi.iachat.ui.icons.Tune

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.neomambi.iachat.app.ThemeMode
import com.neomambi.iachat.app.rememberClipboardCopier
import com.neomambi.iachat.app.rememberFolderPicker
import com.neomambi.iachat.getPlatform
import com.neomambi.iachat.domain.model.AppSettings
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onOpenLicenses: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
    com.neomambi.iachat.domain.analytics.TrackScreen(screenName = "settings", screenClass = "SettingsScreen")
    val state by viewModel.state.collectAsState()
    val modelsDisplayPath by viewModel.modelsDisplayPath.collectAsState()
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        com.neomambi.iachat.ui.models.ScreenTopBar(title = "Ajustes", onBack = onBack)
        SettingsContent(
            state = state,
            modelsDisplayPath = modelsDisplayPath,
            onThemeChange = viewModel::setThemeMode,
            onDownloadDirChange = viewModel::setDownloadDirUri,
            onContextWindowChange = viewModel::setContextWindowMessages,
            onTempChange = viewModel::setDefaultTemperature,
            onTopKChange = viewModel::setDefaultTopK,
            onTopPChange = viewModel::setDefaultTopP,
            onMaxTokensChange = viewModel::setDefaultMaxTokens,
            onThinkingChange = viewModel::setEnableThinking,
            onSpeculativeDecodingChange = viewModel::setEnableSpeculativeDecoding,
            onAutoCompactChange = viewModel::setAutoCompactContext,
            onLiveMetricsChange = viewModel::setShowLiveMetrics,
            onOpenLicenses = onOpenLicenses,
        )
    }
}

@Composable
private fun SettingsContent(
    state: AppSettings,
    modelsDisplayPath: String,
    onThemeChange: (ThemeMode) -> Unit,
    onDownloadDirChange: (String) -> Unit,
    onContextWindowChange: (Int) -> Unit,
    onTempChange: (Float) -> Unit,
    onTopKChange: (Int) -> Unit,
    onTopPChange: (Float) -> Unit,
    onMaxTokensChange: (Int) -> Unit,
    onThinkingChange: (Boolean) -> Unit,
    onSpeculativeDecodingChange: (Boolean) -> Unit,
    onAutoCompactChange: (Boolean) -> Unit,
    onLiveMetricsChange: (Boolean) -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val pickFolder = rememberFolderPicker(onPicked = onDownloadDirChange)
    val copyToClipboard = rememberClipboardCopier()
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .centeredContent()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SettingsSection(title = "Almacenamiento") {
            Column {
                Text(
                    "Carpeta de descargas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                // Path text + Copiar button on the same row. Android 11+ blocks
                // external file managers from navigating to /Android/data/...,
                // so instead of an "open folder" button (which silently does
                // nothing on stock devices), we surface the absolute path so
                // the user can paste it in an advanced file manager or share
                // it for support.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = modelsDisplayPath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { copyToClipboard(modelsDisplayPath) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) { Text("Copiar") }
                }
                if (getPlatform().supportsCustomModelsDir) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = pickFolder,
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("Cambiar carpeta") }
                        if (state.downloadDirUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onDownloadDirChange("") },
                                shape = RoundedCornerShape(10.dp),
                            ) { Text("Restaurar por defecto") }
                        }
                    }
                    Text(
                        text = "Solo afecta nuevas descargas/imports. Los modelos existentes mantienen su ubicación.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    Text(
                        text = "Los modelos se guardan dentro de la app y puedes verlos en la app Archivos.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        SettingsSection(title = "Memoria del chat") {
            Text(
                "Mensajes recordados: ${state.contextWindowMessages}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Slider(
                value = state.contextWindowMessages.toFloat(),
                onValueChange = { onContextWindowChange(it.toInt()) },
                valueRange = 4f..64f,
                steps = 60 - 1,
            )
        }

        SettingsSection(title = "Parámetros por defecto del modelo") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(label = "Max tokens", value = state.defaultMaxTokens, onChange = onMaxTokensChange)
                NumberField(label = "Top-K", value = state.defaultTopK, onChange = onTopKChange)
                FloatField(label = "Top-P", value = state.defaultTopP, onChange = onTopPChange)
                FloatField(label = "Temperature", value = state.defaultTemperature, onChange = onTempChange)
            }
        }

        SettingsSection(title = "Respuestas") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ToggleRow(
                    title = "Razonar antes de responder",
                    subtitle = "Los modelos compatibles (Gemma 4) piensan antes de contestar. Respuestas más cuidadas, pero más lentas.",
                    checked = state.enableThinking,
                    onCheckedChange = onThinkingChange,
                )
                ToggleRow(
                    title = "Respuestas más rápidas (experimental)",
                    subtitle = "Usa la predicción de varios tokens (MTP) cuando el modelo la incluye. Se aplica al volver a cargar el modelo.",
                    checked = state.enableSpeculativeDecoding,
                    onCheckedChange = onSpeculativeDecodingChange,
                )
                ToggleRow(
                    title = "Compactar el contexto automáticamente",
                    subtitle = "Cuando un chat largo llena la memoria del modelo, se resume solo y se sigue con lo más reciente. Si lo apagas, la app te pregunta.",
                    checked = state.autoCompactContext,
                    onCheckedChange = onAutoCompactChange,
                )
                ToggleRow(
                    title = "Métricas en vivo",
                    subtitle = "Velocidad, contexto ocupado y memoria mientras el modelo responde.",
                    checked = state.showLiveMetrics,
                    onCheckedChange = onLiveMetricsChange,
                )
            }
        }

        SettingsSection(title = "Apariencia") {
            ThemeSegmented(current = state.themeMode, onChange = onThemeChange)
        }

        SettingsSection(title = "Origen de los modelos") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Los modelos se descargan del servidor de modelos de Neo Mambí en formato CAVS DB: " +
                        "llegan en bloques verificados uno a uno, la descarga sigue donde se cortó y " +
                        "en una actualización solo baja lo que cambió.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Si el servidor no responde, la app descarga el archivo completo desde el almacenamiento " +
                        "de Neo Mambí y, como último recurso, desde Hugging Face. En todos los casos el archivo " +
                        "se comprueba con su huella SHA-256 antes de usarlo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LegalLinkRow(
                    title = "Cómo funciona",
                    subtitle = "Documentación pública del servidor de modelos",
                    onClick = {
                        uriHandler.openUri("https://github.com/NeoMambiOrg/freedom-offline-ai/blob/main/docs/MODEL_HUB_API.md")
                    },
                )
            }
        }

        SettingsSection(title = "Legal") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LegalLinkRow(
                    title = "Política de privacidad",
                    subtitle = "Cómo tratamos tus datos",
                    onClick = { uriHandler.openUri("https://web.neomambi.com/ia-chat/privacy_es") },
                )
                HorizontalDivider()
                LegalLinkRow(
                    title = "Términos y condiciones",
                    subtitle = "Reglas de uso de la app",
                    onClick = { uriHandler.openUri("https://web.neomambi.com/ia-chat/terms_es") },
                )
                HorizontalDivider()
                LegalLinkRow(
                    title = "Licencias de código abierto",
                    subtitle = "Software de terceros incluido en la app",
                    onClick = onOpenLicenses,
                    external = false,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LegalLinkRow(title: String, subtitle: String, onClick: () -> Unit, external: Boolean = true) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (external) "↗" else "›",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val (icon, tone) = when (title) {
        "Almacenamiento" -> com.neomambi.iachat.ui.icons.NmIcons.Folder to com.neomambi.iachat.ui.icons.IconTone.Amber
        "Memoria del chat" -> com.neomambi.iachat.ui.icons.NmIcons.History to com.neomambi.iachat.ui.icons.IconTone.Teal
        "Parámetros por defecto del modelo" -> com.neomambi.iachat.ui.icons.NmIcons.Tune to com.neomambi.iachat.ui.icons.IconTone.Blue
        "Respuestas" -> com.neomambi.iachat.ui.icons.NmIcons.Sparkles to com.neomambi.iachat.ui.icons.IconTone.Purple
        "Apariencia" -> com.neomambi.iachat.ui.icons.NmIcons.Moon to com.neomambi.iachat.ui.icons.IconTone.Indigo
        "Origen de los modelos" -> com.neomambi.iachat.ui.icons.NmIcons.Folder to com.neomambi.iachat.ui.icons.IconTone.Teal
        else -> com.neomambi.iachat.ui.icons.NmIcons.Shield to com.neomambi.iachat.ui.icons.IconTone.Slate
    }
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
        ) {
            com.neomambi.iachat.ui.icons.IconTile(icon, tone, size = 30.dp, iconSize = 17.dp)
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, com.neomambi.iachat.ui.design.hairlineColor()),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun ThemeSegmented(current: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val options = remember {
        listOf(
            Triple(ThemeMode.LIGHT, "Claro", "☀"),
            Triple(ThemeMode.DARK, "Oscuro", "☾"),
            Triple(ThemeMode.SYSTEM, "Sistema", "⚙"),
        )
    }
    // Pill-shaped segmented control: one tonal track with three equal buttons.
    // Selected pill uses primary fill so the choice is obvious at a glance.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { (mode, label, glyph) ->
                val isSelected = current == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { onChange(mode) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            glyph,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            label,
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
private fun NumberField(label: String, value: Int, onChange: (Int) -> Unit) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { it.toIntOrNull()?.let(onChange) },
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FloatField(label: String, value: Float, onChange: (Float) -> Unit) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { it.toFloatOrNull()?.let(onChange) },
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}
