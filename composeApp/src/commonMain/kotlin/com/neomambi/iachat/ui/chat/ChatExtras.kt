// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC
//
// Portions of this file may be adapted from Google AI Edge Gallery
// (https://github.com/google-ai-edge/gallery), Copyright 2025-2026 Google LLC,
// licensed under the Apache License, Version 2.0. Modified by Neo Mambi, LLC:
// rewritten for Kotlin Multiplatform (Android and iOS). See NOTICE.

package com.neomambi.iachat.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.iachat.ui.design.NmIconButton
import com.neomambi.iachat.ui.design.hairlineColor
import com.neomambi.iachat.ui.icons.Close
import com.neomambi.iachat.ui.icons.Code
import com.neomambi.iachat.ui.icons.Edit
import com.neomambi.iachat.ui.icons.IconTile
import com.neomambi.iachat.ui.icons.IconTone
import com.neomambi.iachat.ui.icons.Mail
import com.neomambi.iachat.ui.icons.NmIcons
import com.neomambi.iachat.ui.icons.School
import com.neomambi.iachat.ui.icons.Person
import com.neomambi.iachat.ui.icons.Sparkles
import com.neomambi.iachat.ui.icons.File
import com.neomambi.iachat.ui.icons.Translate

/** Atrás del sistema (Android) / gesto de volver: cierra lo que esté abierto. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun BackHandlerCompat(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

/** Sugerencias para empezar una conversación; cambian según lo que admite el modelo. */
internal fun chatSuggestions(model: ModelInfo?): List<Suggestion> = buildList {
    add(Suggestion("Explícame algo de forma sencilla", "Explícame de forma sencilla cómo funciona la inteligencia artificial en el teléfono, sin internet.", NmIcons.School, IconTone.Blue))
    add(Suggestion("Escribe un correo formal", "Escribe un correo formal y breve para pedir una cita en una oficina. Deja espacios para los datos.", NmIcons.Mail, IconTone.Orange))
    add(Suggestion("Traduce al inglés", "Traduce al inglés esta frase y explícame las palabras difíciles: «Mañana llego temprano para ayudarte con la mudanza».", NmIcons.Translate, IconTone.Teal))
    add(Suggestion("Ideas para un negocio", "Dame 5 ideas de pequeños negocios que se puedan empezar con poco dinero, con un paso concreto para cada una.", NmIcons.Sparkles, IconTone.Purple))
    add(Suggestion("Ayúdame con código", "Explícame qué hace este código y cómo mejorarlo: for (i in 1..10) println(i * i)", NmIcons.Code, IconTone.Slate))
    add(Suggestion("Resume un texto", "Resume en tres puntos las ventajas de usar un asistente de IA que funciona sin conexión.", NmIcons.File, IconTone.Green))
    add(Suggestion("Prepara una entrevista", "Hazme 5 preguntas típicas de una entrevista de trabajo y dime cómo responder bien cada una.", NmIcons.Person, IconTone.Pink))
    add(Suggestion("Planifica mi semana", "Ayúdame a organizar una semana con trabajo, ejercicio y tiempo en familia. Hazlo en una tabla.", NmIcons.Edit, IconTone.Amber))
}.also { check(model == null || it.isNotEmpty()) }

/**
 * Visor del texto de un documento adjunto (PDF o texto), como el de AI Edge Gallery 1.0.23:
 * muestra exactamente lo que el modelo puede leer de ese archivo.
 */
@Composable
internal fun DocumentViewerDialog(
    attachment: MediaAttachment,
    load: suspend () -> String?,
    onDismiss: () -> Unit,
) {
    var text by remember(attachment.path) { mutableStateOf<String?>(null) }
    var loaded by remember(attachment.path) { mutableStateOf(false) }
    LaunchedEffect(attachment.path) {
        text = runCatching { load() }.getOrNull()
        loaded = true
    }
    val isPdf = attachment.mime.contains("pdf", ignoreCase = true) ||
        (attachment.displayName ?: attachment.path).endsWith(".pdf", ignoreCase = true)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, hairlineColor()),
            modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 640.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile(NmIcons.File, if (isPdf) IconTone.Red else IconTone.Teal, size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            attachment.displayName ?: attachment.path.substringAfterLast('/'),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Texto que el modelo puede leer de este archivo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    NmIconButton(NmIcons.Close, "Cerrar", onDismiss, filled = true)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                ) {
                    when {
                        !loaded -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        text.isNullOrBlank() -> Text(
                            "No se pudo extraer texto de este archivo (puede ser un PDF escaneado, sólo con imágenes).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                        else -> SelectionContainer {
                            Text(
                                text!!,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp),
                            )
                        }
                    }
                }
                text?.let {
                    Text(
                        "${it.length} caracteres",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
