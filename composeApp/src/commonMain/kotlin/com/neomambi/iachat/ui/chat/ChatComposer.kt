// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.iachat.ui.design.BumpRise
import com.neomambi.iachat.ui.design.ChatColumnWidth
import com.neomambi.iachat.ui.design.DockEdge
import com.neomambi.iachat.ui.design.brandGradient
import com.neomambi.iachat.ui.design.centeredContent
import com.neomambi.iachat.ui.design.dockedBar
import com.neomambi.iachat.ui.design.hairlineColor
import com.neomambi.iachat.ui.design.isDarkTheme
import com.neomambi.iachat.ui.design.rememberBump
import com.neomambi.iachat.ui.icons.Add
import com.neomambi.iachat.ui.icons.Camera
import com.neomambi.iachat.ui.icons.Close
import com.neomambi.iachat.ui.icons.File
import com.neomambi.iachat.ui.icons.Headphones
import com.neomambi.iachat.ui.icons.IconTile
import com.neomambi.iachat.ui.icons.IconTone
import com.neomambi.iachat.ui.icons.Image
import com.neomambi.iachat.ui.icons.Lock
import com.neomambi.iachat.ui.icons.Mic
import com.neomambi.iachat.ui.icons.NmIcons
import com.neomambi.iachat.ui.icons.Send
import com.neomambi.iachat.ui.icons.Stop
import kotlin.math.roundToInt

/** Una opción del menú «+» de la caja de texto. */
data class AttachOption(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tone: IconTone,
    /** false: el modelo activo no admite este tipo; se ve apagada y explica por qué. */
    val available: Boolean,
    val onClick: () -> Unit,
)

/** Opciones del menú «+» según lo que admite el modelo activo. */
fun attachOptions(
    activeModel: ModelInfo?,
    onPickFromGallery: () -> Unit,
    onPickFromCamera: () -> Unit,
    onRecordAudio: () -> Unit,
    onPickAudioFile: () -> Unit,
    onPickDocument: () -> Unit,
    onUnsupported: (String) -> Unit,
): List<AttachOption> {
    val label = activeModel?.name?.substringBeforeLast('.')
    fun explain(kind: String) = onUnsupported(
        "El modelo \"$label\" no admite $kind. Cambia a un modelo multimodal (por ejemplo Gemma 4) en Modelos.",
    )
    val image = activeModel?.supportImage == true
    val audio = activeModel?.supportAudio == true
    return listOf(
        AttachOption("Imagen", "Una foto de la galería", NmIcons.Image, IconTone.Purple, image) {
            if (image) onPickFromGallery() else explain("imágenes")
        },
        AttachOption("Cámara", "Toma una foto ahora", NmIcons.Camera, IconTone.Blue, image) {
            if (image) onPickFromCamera() else explain("imágenes")
        },
        AttachOption("Grabar audio", "El modelo escucha tu voz", NmIcons.Mic, IconTone.Red, audio) {
            if (audio) onRecordAudio() else explain("audio")
        },
        AttachOption("Archivo de audio", "Sube una grabación", NmIcons.Headphones, IconTone.Orange, audio) {
            if (audio) onPickAudioFile() else explain("audio")
        },
        AttachOption("Documento", "PDF o texto para preguntarle", NmIcons.File, IconTone.Teal, true) {
            onPickDocument()
        },
    )
}

/**
 * La caja de texto del chat como barra acoplada abajo, con la silueta de la barra inferior de
 * Neo Mambí: esquinas de arriba redondeadas, raya fina, sombra y una loma que sube sobre la
 * acción principal. Con texto la loma va a «Enviar»; con el menú «+» abierto viaja hasta el «+».
 *
 * [onPlusAnchor] da la posición del «+» para que el menú salga de él ([AttachMenuOverlay]).
 */
@Composable
fun ChatComposer(
    text: String,
    onTextChange: (String) -> Unit,
    pendingAttachments: List<MediaAttachment>,
    onRemoveAttachment: (MediaAttachment) -> Unit,
    isGenerating: Boolean,
    isRecordingAudio: Boolean,
    activeModel: ModelInfo?,
    menuOpen: Boolean,
    menuProgress: Float,
    onToggleMenu: () -> Unit,
    onPlusAnchor: (LayoutCoordinates) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onStopAudio: () -> Unit,
    onRequestModel: () -> Unit,
    dictation: DictationUi?,
    onToggleDictation: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val hasModel = activeModel != null
    val canSend = hasModel && (text.isNotBlank() || pendingAttachments.isNotEmpty())
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    val send: () -> Unit = {
        val current = text.trim()
        if (current.isNotEmpty() || pendingAttachments.isNotEmpty()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onSend(current)
            onTextChange("")
        }
    }

    // Centros (px, en la barra) del «+» y del botón principal: la loma va de uno a otro.
    var plusX by remember { mutableStateOf<Float?>(null) }
    var actionX by remember { mutableStateOf<Float?>(null) }
    var barCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val bumpTarget = when {
        menuOpen -> plusX
        canSend || isGenerating -> actionX
        else -> null
    }
    val bump = rememberBump(bumpTarget)

    Box(
        modifier
            .fillMaxWidth()
            .onGloballyPositioned { barCoords = it }
            .dockedBar(DockEdge.Bottom, colors.surface, hairlineColor(), bump)
            // El fondo sigue por detrás del teclado / la barra del sistema.
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
    ) {
        Column(
            Modifier
                .centeredContent(ChatColumnWidth)
                .padding(start = 10.dp, end = 10.dp, top = BumpRise + 8.dp, bottom = 10.dp),
        ) {
            AnimatedVisibility(
                visible = pendingAttachments.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    PendingAttachmentsRow(pendingAttachments, onRemoveAttachment)
                    Spacer(Modifier.heightIn(min = 8.dp))
                }
            }
            if (isRecordingAudio) {
                RecordingStrip(onStop = onStopAudio)
                Spacer(Modifier.heightIn(min = 8.dp))
            }
            if (dictation?.listening == true) {
                DictationStrip(dictation, onStop = { onToggleDictation?.invoke() })
                Spacer(Modifier.heightIn(min = 8.dp))
            }
            Row(verticalAlignment = Alignment.Bottom) {
                // «+»: gira un cuarto de vuelta mientras se funde con la «×», como «Más» en Neo Mambí.
                PlusButton(
                    enabled = hasModel && !isGenerating,
                    progress = menuProgress,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (hasModel) onToggleMenu() else onRequestModel()
                    },
                    modifier = Modifier.onGloballyPositioned { c ->
                        onPlusAnchor(c)
                        val bar = barCoords ?: return@onGloballyPositioned
                        if (c.isAttached && bar.isAttached) {
                            plusX = bar.localPositionOf(c, Offset(c.size.width / 2f, 0f)).x
                        }
                    },
                )
                Spacer(Modifier.width(8.dp))
                // El campo: una pastilla con la raya fina que se tiñe de la marca al escribir.
                val border by animateColorAsState(
                    if (focused) colors.primary.copy(alpha = 0.45f) else hairlineColor(),
                    tween(200), label = "borde",
                )
                Box(Modifier.weight(1f)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.surfaceContainer)
                            .border(1.dp, border, RoundedCornerShape(24.dp))
                            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f).padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                            BasicTextField(
                                value = text,
                                onValueChange = onTextChange,
                                enabled = hasModel,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Default,
                                ),
                                maxLines = 6,
                                interactionSource = interaction,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (text.isEmpty()) {
                                Text(
                                    when {
                                        !hasModel -> "Elige un modelo para empezar"
                                        dictation?.listening == true -> "Te escucho…"
                                        else -> "Pregunta lo que quieras"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        // Dictado: sólo con la caja vacía, para no tapar a «Enviar».
                        AnimatedVisibility(
                            visible = hasModel && onToggleDictation != null && text.isBlank() && !isGenerating,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally(),
                        ) {
                            DictationButton(
                                listening = dictation?.listening == true,
                                level = dictation?.level ?: 0f,
                                onClick = { onToggleDictation?.invoke() },
                            )
                        }
                    }
                    // Sin modelo el campo no responde: toda la pastilla lleva al selector.
                    if (!hasModel) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onRequestModel),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                SendButton(
                    isGenerating = isGenerating,
                    enabled = isGenerating || canSend,
                    onSend = send,
                    onStop = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStop()
                    },
                    modifier = Modifier.onGloballyPositioned { c ->
                        val bar = barCoords ?: return@onGloballyPositioned
                        if (c.isAttached && bar.isAttached) {
                            actionX = bar.localPositionOf(c, Offset(c.size.width / 2f, 0f)).x
                        }
                    },
                )
            }
        }
    }
}

/** Lo que la caja de texto necesita saber del dictado. */
data class DictationUi(val listening: Boolean, val partial: String = "", val level: Float = 0f)

@Composable
private fun PlusButton(enabled: Boolean, progress: Float, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val k = progress.coerceIn(0f, 1f)
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .border(1.dp, hairlineColor(), CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (k > 0.5f) "Cerrar adjuntos" else "Adjuntar" },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.6f)
        Icon(
            NmIcons.Add, null, tint = tint,
            modifier = Modifier.size(24.dp).graphicsLayer {
                alpha = 1f - k
                rotationZ = 90f * k
            },
        )
        Icon(
            NmIcons.Close, null, tint = tint,
            modifier = Modifier.size(22.dp).graphicsLayer {
                alpha = k
                rotationZ = -90f * (1f - k)
            },
        )
    }
}

@Composable
private fun SendButton(
    isGenerating: Boolean,
    enabled: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val active = enabled && !isGenerating
    val scale by animateFloatAsState(if (enabled) 1f else 0.92f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "enviar")
    Box(
        modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .then(
                when {
                    isGenerating -> Modifier.background(colors.error)
                    active -> Modifier.background(brandGradient())
                    else -> Modifier.background(colors.surfaceContainerHigh)
                },
            )
            .clickable(enabled = enabled) { if (isGenerating) onStop() else onSend() }
            .semantics { contentDescription = if (isGenerating) "Detener respuesta" else "Enviar" },
        contentAlignment = Alignment.Center,
    ) {
        if (isGenerating) {
            Icon(NmIcons.Stop, null, tint = colors.onError, modifier = Modifier.size(20.dp))
        } else {
            Icon(
                NmIcons.Send, null,
                tint = if (active) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DictationButton(listening: Boolean, level: Float, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ring by animateFloatAsState(if (listening) 1f + level.coerceIn(0f, 1f) * 0.35f else 1f, tween(90), label = "voz")
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        if (listening) {
            Box(
                Modifier
                    .size(40.dp)
                    .graphicsLayer {
                        scaleX = ring
                        scaleY = ring
                    }
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.18f)),
            )
        }
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (listening) colors.primary else Color.Transparent)
                .clickable(onClick = onClick)
                .semantics { contentDescription = if (listening) "Terminar dictado" else "Dictar" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                NmIcons.Mic, null,
                tint = if (listening) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun RecordingStrip(onStop: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "grabando")
    val a by pulse.animateFloat(
        0.35f, 1f,
        infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "punto",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.errorContainer)
            .clickable(onClick = onStop)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(10.dp).alpha(a).clip(CircleShape).background(colors.error))
        Text(
            "Grabando audio para el modelo",
            style = MaterialTheme.typography.labelLarge,
            color = colors.onErrorContainer,
            modifier = Modifier.weight(1f),
        )
        Text("Terminar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = colors.error)
    }
}

@Composable
private fun DictationStrip(dictation: DictationUi, onStop: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryContainer)
            .clickable(onClick = onStop)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VoiceBars(level = dictation.level, color = colors.primary)
        Text(
            dictation.partial.ifBlank { "Habla; el texto aparecerá aquí" },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onPrimaryContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text("Listo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = colors.primary)
    }
}

/** Cinco barras que se mueven con el volumen de la voz. */
@Composable
private fun VoiceBars(level: Float, color: Color) {
    val wave = rememberInfiniteTransition(label = "ondas")
    val t by wave.animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Restart), label = "t")
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(5) { i ->
            val phase = ((t + i * 0.18f) % 1f)
            val h = 6f + 14f * (0.35f + 0.65f * level.coerceIn(0f, 1f)) * (0.5f + 0.5f * kotlin.math.sin(phase * 6.283f))
            Box(
                Modifier
                    .width(3.dp)
                    .heightIn(min = h.dp, max = h.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}

/** Lo que distancia el centro del «+» del borde de abajo de la tarjeta del menú. */
private val MenuGap = 40.dp

/**
 * El menú «+»: una tarjeta del color del tema, con filo fino y sombra suave, pegada a la
 * izquierda encima del «+» ([anchor], en coordenadas de este Box). Sube desde abajo con el
 * resorte de [progress] y las opciones entran escalonadas, cada una con su icono en el recuadro
 * tenue de su color, como el menú «Más» de Neo Mambí. El fondo se oscurece; tocarlo cierra.
 */
@Composable
fun BoxScope.AttachMenuOverlay(
    options: List<AttachOption>,
    anchor: Offset,
    progress: Float,
    onDismiss: () -> Unit,
) {
    if (!anchor.isSpecified || progress <= 0.001f) return
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val p = progress.coerceIn(0f, 1f)
    var h by remember { mutableStateOf(0) }
    val gap = with(density) { MenuGap.toPx() }
    val left = with(density) { (anchor.x - 24.dp.toPx()).coerceAtLeast(12.dp.toPx()) }
    Box(
        Modifier
            .matchParentSize()
            .graphicsLayer { alpha = p }
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        tonalElevation = if (isDarkTheme()) 3.dp else 0.dp,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, hairlineColor()),
        modifier = Modifier
            .widthIn(min = 240.dp, max = 320.dp)
            .heightIn(max = with(density) { (anchor.y - gap).toDp() - 24.dp }.coerceAtLeast(160.dp))
            .onGloballyPositioned { h = it.size.height }
            .offset { IntOffset(left.roundToInt(), (anchor.y - gap - h).roundToInt()) }
            .graphicsLayer {
                alpha = p
                translationY = (1f - progress) * 28.dp.toPx()
                val k = 0.94f + 0.06f * p
                scaleX = k
                scaleY = k
                transformOrigin = TransformOrigin(0.12f, 1f)
            },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            Text(
                "Adjuntar",
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 4.dp),
            )
            options.forEachIndexed { i, option ->
                val order = options.size - 1 - i
                val t = ((progress - 0.06f * order) / (1f - 0.06f * (options.size - 1)).coerceAtLeast(0.4f)).coerceIn(0f, 1.2f)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            option.onClick()
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .graphicsLayer {
                            alpha = t.coerceAtMost(1f) * if (option.available) 1f else 0.55f
                            translationY = (1f - t) * 10.dp.toPx()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IconTile(option.icon, option.tone, size = 38.dp, iconSize = 21.dp)
                    Column(Modifier.weight(1f)) {
                        Text(option.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = colors.onSurface)
                        Text(option.subtitle, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    }
                    if (!option.available) {
                        Icon(NmIcons.Lock, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}
