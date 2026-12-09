// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neomambi.iachat.ui.icons.Chat
import com.neomambi.iachat.ui.icons.Cpu
import com.neomambi.iachat.ui.icons.Download
import com.neomambi.iachat.ui.icons.IconTone
import com.neomambi.iachat.ui.icons.NmIcons
import com.neomambi.iachat.ui.icons.Settings
import neomambiiachat.composeapp.generated.resources.Res
import neomambiiachat.composeapp.generated.resources.neo_mambi_report_logo_ia_chat
import org.jetbrains.compose.resources.painterResource

/** Las secciones principales de IA Chat (riel en tablet, cajón en el móvil). */
enum class AppSection(val title: String, val icon: () -> ImageVector, val tone: IconTone) {
    Chat("Chats", { NmIcons.Chat }, IconTone.Purple),
    Models("Modelos", { NmIcons.Cpu }, IconTone.Blue),
    Catalog("Catálogo", { NmIcons.Download }, IconTone.Teal),
    Settings("Ajustes", { NmIcons.Settings }, IconTone.Slate),
}

private val RailWidth = 92.dp
private val RailSlot = 72.dp

/**
 * Riel lateral para tablets, iPad y plegables abiertos: la barra inferior de Neo Mambí puesta de
 * pie. Superficie pegada a la izquierda con la esquina libre redondeada, raya fina, sombra y la
 * loma que viaja con un resorte hasta la sección elegida; los iconos que cruza crecen a su paso
 * y debajo de la sección activa va una rayita de su color.
 */
@Composable
fun AppRail(
    selected: AppSection?,
    onSelect: (AppSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val sections = AppSection.entries
    val selectedTone = selected?.tone?.tint() ?: colors.primary
    val surface = colors.surface
    val hairline = hairlineColor()

    BoxWithConstraints(modifier.fillMaxHeight().width(RailWidth + BumpRise)) {
        // Arriba el logo; las secciones empiezan debajo, una cada RailSlot.
        val top = 96.dp
        fun centerOf(i: Int): Float = with(density) { (top + RailSlot * (i + 0.5f)).toPx() }
        val index = sections.indexOf(selected)
        val bump = rememberBump(if (index >= 0) centerOf(index) else null)

        Box(
            Modifier
                .fillMaxHeight()
                .width(RailWidth + BumpRise)
                .dockedBar(DockEdge.Start, surface, hairline, bump, elevation = 10.dp),
        ) {
            Column(
                Modifier
                    .fillMaxHeight()
                    .width(RailWidth)
                    .navigationBarsPadding()
                    // La rayita de la sección activa, a la derecha del icono: va con la loma.
                    .drawBehind {
                        val a = bump.shown
                        if (a <= 0f) return@drawBehind
                        val w = 3.dp.toPx()
                        val h = 18.dp.toPx()
                        drawRoundRect(
                            selectedTone.copy(alpha = a),
                            topLeft = Offset(size.width - 7.dp.toPx() - w, bump.position - h / 2),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(w / 2),
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.height(top), contentAlignment = Alignment.Center) { RailLogo() }
                sections.forEachIndexed { i, section ->
                    RailSlot(
                        section = section,
                        selected = section == selected,
                        near = { bump.near(centerOf(i), density) },
                        onClick = {
                            if (section != selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(section)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RailLogo() {
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(brandGradient()),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(Res.drawable.neo_mambi_report_logo_ia_chat),
                contentDescription = "Neo Mambí IA Chat",
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)),
            )
        }
    }
}

@Composable
private fun RailSlot(
    section: AppSection,
    selected: Boolean,
    near: () -> Float,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val on by animateFloatAsState(if (selected) 1f else 0f, tween(220), label = "sección")
    val tint = lerp(colors.onSurfaceVariant, section.tone.tint(), on)
    val labelColor = lerp(colors.onSurfaceVariant, colors.onSurface, on)
    val icon = section.icon()
    Box(
        Modifier
            .fillMaxWidth()
            .height(RailSlot)
            .semantics {
                contentDescription = section.title
                this.selected = selected
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier
                    .size(44.dp, 30.dp)
                    .graphicsLayer {
                        val n = near()
                        val k = 1f + 0.12f * n
                        scaleX = k
                        scaleY = k
                        translationX = 2.5.dp.toPx() * n
                    }
                    .clip(RoundedCornerShape(15.dp))
                    .background(section.tone.container().copy(alpha = section.tone.container().alpha * on)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (selected) NmIcons.active(icon) else icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                section.title,
                color = labelColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
