// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC
//
// Portions of this file may be adapted from Google AI Edge Gallery
// (https://github.com/google-ai-edge/gallery), Copyright 2025-2026 Google LLC,
// licensed under the Apache License, Version 2.0. Modified by Neo Mambi, LLC:
// rewritten for Kotlin Multiplatform (Android and iOS). See NOTICE.

package com.neomambi.iachat.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neomambi.iachat.domain.model.Conversation
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.iachat.ui.design.AppSection
import com.neomambi.iachat.ui.design.ChatColumnWidth
import com.neomambi.iachat.ui.design.NmIconButton
import com.neomambi.iachat.ui.design.brandGradient
import com.neomambi.iachat.ui.design.centeredContent
import com.neomambi.iachat.ui.design.hairlineColor
import com.neomambi.iachat.ui.icons.Activity
import com.neomambi.iachat.ui.icons.Add
import com.neomambi.iachat.ui.icons.Bolt
import com.neomambi.iachat.ui.icons.ChevronDown
import com.neomambi.iachat.ui.icons.Close
import com.neomambi.iachat.ui.icons.ChevronRight
import com.neomambi.iachat.ui.icons.Clock
import com.neomambi.iachat.ui.icons.Compress
import com.neomambi.iachat.ui.icons.Cpu
import com.neomambi.iachat.ui.icons.Edit
import com.neomambi.iachat.ui.icons.IconTile
import com.neomambi.iachat.ui.icons.IconTone
import com.neomambi.iachat.ui.icons.Layers
import com.neomambi.iachat.ui.icons.Menu
import com.neomambi.iachat.ui.icons.More
import com.neomambi.iachat.ui.icons.NmIcons
import com.neomambi.iachat.ui.icons.Share
import neomambiiachat.composeapp.generated.resources.Res
import neomambiiachat.composeapp.generated.resources.neo_mambi_report_logo_ia_chat
import org.jetbrains.compose.resources.painterResource

/** Nombre del modelo sin la extensión del archivo (".litertlm", ".task"…). */
internal fun String.withoutModelExtension(): String {
    val dot = lastIndexOf('.')
    if (dot <= 0 || dot == lastIndex) return this
    val ext = substring(dot + 1)
    return if (ext.length in 1..8 && ext.all { it.isLetterOrDigit() }) substring(0, dot) else this
}

/**
 * Barra superior del chat: menú (sólo en el móvil), título y la pastilla del modelo, y las
 * acciones (métricas en vivo, compartir, nueva conversación). Raya fina debajo, como las barras
 * de Neo Mambí.
 */
@Composable
fun ChatTopBar(
    title: String,
    activeModel: ModelInfo?,
    isLoadingModel: Boolean,
    showMenu: Boolean,
    showNewConversation: Boolean,
    showShare: Boolean,
    metricsOn: Boolean,
    showMetricsHint: Boolean,
    onOpenModelPicker: () -> Unit,
    onOpenDrawer: () -> Unit,
    onNewConversation: () -> Unit,
    onShare: () -> Unit,
    onToggleMetrics: () -> Unit,
    onDismissMetricsHint: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.background)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = if (showMenu) 6.dp else 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showMenu) {
                NmIconButton(NmIcons.Menu, "Conversaciones", onOpenDrawer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ModelChip(activeModel, isLoadingModel, onOpenModelPicker)
            }
            if (activeModel != null) {
                Box {
                    NmIconButton(
                        NmIcons.Activity,
                        if (metricsOn) "Ocultar métricas en vivo" else "Mostrar métricas en vivo",
                        onToggleMetrics,
                        tint = if (metricsOn) colors.primary else colors.onSurface,
                    )
                    if (showMetricsHint && !metricsOn) {
                        MetricsHint(onDismiss = onDismissMetricsHint)
                    }
                }
            }
            if (showShare) NmIconButton(NmIcons.Share, "Compartir conversación", onShare)
            if (showNewConversation) NmIconButton(NmIcons.Edit, "Nueva conversación", onNewConversation, filled = true)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairlineColor()))
    }
}

/** «Nuevo: métricas en vivo», una sola vez, debajo del botón. */
@Composable
private fun MetricsHint(onDismiss: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900)
        visible = true
        kotlinx.coroutines.delay(4500)
        visible = false
        onDismiss()
    }
    DropdownMenu(expanded = visible, onDismissRequest = {
        visible = false
        onDismiss()
    }) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconTile(NmIcons.Activity, IconTone.Purple, size = 32.dp, iconSize = 18.dp)
            Column {
                Text("Nuevo: métricas en vivo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Velocidad, contexto y memoria mientras el modelo responde.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ModelChip(active: ModelInfo?, loading: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "cargando")
    val a by pulse.animateFloat(
        0.3f, 1f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "punto",
    )
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active != null) colors.primaryContainer else colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 6.dp, top = 3.dp, bottom = 3.dp)
            .semantics { contentDescription = "Cambiar de modelo" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(7.dp)
                .alpha(if (loading) a else 1f)
                .clip(CircleShape)
                .background(
                    when {
                        loading -> colors.tertiary
                        active != null -> IconTone.Green.tint()
                        else -> colors.outline
                    },
                ),
        )
        Text(
            when {
                loading && active != null -> "Cargando ${active.name.withoutModelExtension()}…"
                active != null -> active.name.withoutModelExtension()
                else -> "Elegir modelo"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (active != null) colors.onPrimaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            NmIcons.ChevronDown, null,
            tint = if (active != null) colors.onPrimaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Métricas en vivo (como el «Live metrics HUD» de AI Edge Gallery): primera palabra, velocidad,
 * contexto ocupado, memoria y el acelerador. Cada cifra en una pastilla con el color de su tipo.
 */
@Composable
fun LiveMetricsBar(metrics: LiveMetrics, visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val m = metrics
            MetricPill(
                NmIcons.Bolt, IconTone.Purple,
                label = when (m.phase) {
                    TurnPhase.Prefill -> "Leyendo…"
                    else -> m.decodeTokensPerSecond?.let { "${LiveMetrics.formatRate(it)} tok/s" } ?: "— tok/s"
                },
                caption = "Velocidad",
            )
            MetricPill(
                NmIcons.Clock, IconTone.Blue,
                label = m.firstTokenMs?.let { LiveMetrics.formatMillis(it) } ?: "—",
                caption = "1.ª palabra",
            )
            MetricPill(
                NmIcons.Layers, IconTone.Teal,
                label = m.contextPercent?.let { "$it %" } ?: "—",
                caption = m.contextTokens?.let { t -> m.contextMax?.let { "Contexto · $t/$it" } } ?: "Contexto",
                warn = (m.contextPercent ?: 0) >= 60,
            )
            MetricPill(
                NmIcons.Cpu, IconTone.Orange,
                label = m.memoryPercent?.let { "$it %" } ?: "—",
                caption = m.appMemoryBytes?.let { "RAM · app ${LiveMetrics.formatBytes(it)}" } ?: "RAM",
                warn = (m.memoryPercent ?: 0) >= 85,
            )
            m.backend?.let { MetricPill(NmIcons.Activity, IconTone.Slate, label = it.uppercase(), caption = "Acelerador") }
        }
    }
}

@Composable
private fun MetricPill(icon: ImageVector, tone: IconTone, label: String, caption: String, warn: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val toneUsed = if (warn) IconTone.Red else tone
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(toneUsed.container())
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(NmIcons.duotone(icon), null, tint = toneUsed.tint(), modifier = Modifier.size(18.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurface, maxLines = 1)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * El contexto del modelo está casi lleno y la compactación automática está apagada: ofrece
 * comprimir y seguir o abrir otro chat, y recordarlo para la próxima vez (AI Edge Gallery 1.0.21).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContextLimitBanner(
    onCompress: (always: Boolean) -> Unit,
    onNewChat: (always: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var always by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.centeredContent(ChatColumnWidth).padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, hairlineColor()),
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(NmIcons.Compress, IconTone.Amber, size = 38.dp, iconSize = 20.dp)
                Column(Modifier.weight(1f)) {
                    Text("La conversación está llegando al límite", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Comprime el historial para seguir (el modelo conserva lo más reciente) o empieza otro chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                NmIconButton(NmIcons.Close, "Cerrar aviso", onDismiss, size = 32.dp, iconSize = 16.dp)
            }
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).clickable { always = !always }.padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = always, onCheckedChange = { always = it })
                Text("Comprimir automáticamente a partir de ahora", style = MaterialTheme.typography.bodySmall)
            }
            // Los botones bajan de línea si no caben, sin partir su texto.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Comprimir y continuar", primary = true) { onCompress(always) }
                PillButton("Nuevo chat", primary = false) { onNewChat(always) }
            }
        }
    }
}

@Composable
fun PillButton(label: String, primary: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (primary) Modifier.background(brandGradient())
                else Modifier.background(colors.surfaceContainer).border(1.dp, hairlineColor(), RoundedCornerShape(999.dp)),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) colors.onPrimary else colors.onSurface,
            maxLines = 1,
        )
    }
}

/** La raya «Contexto compactado» entre mensajes (AI Edge Gallery 1.0.21). */
@Composable
fun CompactionDivider() {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(hairlineColor()))
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(IconTone.Amber.container())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(NmIcons.Compress, null, tint = IconTone.Amber.tint(), modifier = Modifier.size(13.dp))
            Text(
                "Contexto compactado · se conserva lo más reciente",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
        Box(Modifier.weight(1f).height(1.dp).background(hairlineColor()))
    }
}

/**
 * Lista de conversaciones: en el cajón del móvil y como panel fijo en tablet. Con
 * [showSections] (sólo en el móvil) añade abajo las secciones de la app.
 */
@Composable
fun ConversationPanel(
    conversations: List<Conversation>,
    activeId: String?,
    showSections: Boolean,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    onRequestDelete: (Conversation) -> Unit,
    onShare: (Conversation) -> Unit,
    onSaveToFile: (Conversation) -> Unit,
    onOpenSection: (AppSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxHeight()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        if (showSections) {
            BrandHeader()
            Spacer(Modifier.height(16.dp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brandGradient())
                .clickable(onClick = onNew)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(NmIcons.Add, null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
            Text("Nueva conversación", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = colors.onPrimary)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Conversaciones",
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (conversations.isEmpty()) {
                Text(
                    "Aún no hay conversaciones. Las que empieces quedan guardadas aquí, en tu dispositivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            } else {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(conversations, key = { it.id }) { c ->
                        ConversationRow(
                            conversation = c,
                            active = c.id == activeId,
                            onSelect = { onSelect(c.id) },
                            onDelete = { onRequestDelete(c) },
                            onShare = { onShare(c) },
                            onSaveToFile = { onSaveToFile(c) },
                        )
                    }
                }
            }
        }
        if (showSections) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(hairlineColor()))
            Spacer(Modifier.height(8.dp))
            AppSection.entries.filter { it != AppSection.Chat }.forEach { section ->
                SectionRow(section) { onOpenSection(section) }
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(brandGradient()),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(Res.drawable.neo_mambi_report_logo_ia_chat),
                    contentDescription = "Neo Mambí IA Chat",
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("IA Chat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("de Neo Mambí · en tu dispositivo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SectionRow(section: AppSection, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(section.icon(), section.tone, size = 36.dp, iconSize = 20.dp)
        Text(
            section.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Icon(NmIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conversation: Conversation,
    active: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onSaveToFile: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) IconTone.Purple.container() else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            conversation.title.ifBlank { "Sin título" },
            modifier = Modifier.weight(1f).padding(vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box {
            NmIconButton(NmIcons.More, "Opciones de la conversación", { menu = true }, size = 34.dp, iconSize = 18.dp, tint = colors.onSurfaceVariant)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Compartir") }, onClick = { menu = false; onShare() })
                DropdownMenuItem(text = { Text("Guardar archivo") }, onClick = { menu = false; onSaveToFile() })
                DropdownMenuItem(
                    text = { Text("Eliminar", color = colors.error) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

/** Una sugerencia del estado vacío del chat. */
data class Suggestion(val title: String, val prompt: String, val icon: ImageVector, val tone: IconTone)

/**
 * Pantalla vacía del chat: el logo con el halo de la marca, el saludo y, con un modelo listo,
 * sugerencias para empezar (dos columnas en el móvil, cuatro en tablet).
 */
@Composable
fun ChatWelcome(
    activeModel: ModelInfo?,
    hasModels: Boolean,
    columns: Int,
    suggestions: List<Suggestion>,
    onSuggestion: (Suggestion) -> Unit,
    onRequestModel: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // Con poca altura (horizontal en teléfono o plegable) se desplaza y el logo se oculta,
    // para que las sugerencias no queden cortadas.
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val roomy = maxHeight >= 560.dp
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .heightIn(min = maxHeight)
            .centeredContent(ChatColumnWidth)
            .padding(horizontal = 20.dp, vertical = if (roomy) 24.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (roomy) Box(contentAlignment = Alignment.Center, modifier = Modifier.size(116.dp)) {
            Box(
                Modifier.size(116.dp).clip(CircleShape).background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(colors.primary.copy(alpha = 0.28f), colors.secondary.copy(alpha = 0.18f), colors.tertiary.copy(alpha = 0.12f)),
                    ),
                ),
            )
            Box(Modifier.size(90.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(Res.drawable.neo_mambi_report_logo_ia_chat),
                    contentDescription = "Neo Mambí IA Chat",
                    modifier = Modifier.size(74.dp).clip(CircleShape),
                )
            }
        }
        if (roomy) Spacer(Modifier.height(18.dp))
        Text(
            if (activeModel != null) "¿En qué te ayudo hoy?" else "IA privada, en tu dispositivo",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                activeModel != null -> "Conversas con ${activeModel.name.withoutModelExtension()}. Todo se procesa aquí, sin internet."
                hasModels -> "Elige uno de tus modelos para empezar a conversar."
                else -> "Descarga un modelo una vez y úsalo sin conexión, sin enviar tus datos a ningún servidor."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        if (activeModel == null) {
            PillButton(if (hasModels) "Elegir modelo" else "Descargar un modelo", primary = true, onClick = onRequestModel)
        } else {
            suggestions.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { s -> SuggestionCard(s, Modifier.weight(1f)) { onSuggestion(s) } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
}

@Composable
private fun SuggestionCard(s: Suggestion, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, hairlineColor(), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconTile(s.icon, s.tone, size = 36.dp, iconSize = 20.dp)
        Text(s.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
