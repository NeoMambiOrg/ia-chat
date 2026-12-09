// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neomambi.iachat.getPlatform
import com.neomambi.iachat.ui.chat.BackHandlerCompat
import com.neomambi.iachat.ui.design.centeredContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import neomambiiachat.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Ajustes → Licencias de código abierto. Everything is read from files bundled
 * in the app (composeResources/files/licenses), so it works offline:
 *  - NOTICE.txt: attribution for Google AI Edge Gallery and statement of changes.
 *  - extra_libraries.json: hand-kept entries (AI Edge Gallery, native runtimes,
 *    icons, iOS Swift packages) with links to full notice files.
 *  - libraries.json: generated from the Gradle dependencies by the
 *    aboutlibraries plugin (see docs/THIRD_PARTY_NOTICES.md).
 * Notice files that only exist for one platform (androidMain / iosMain
 * resources) are listed only on that platform.
 */
@Composable
fun LicensesScreen(onBack: () -> Unit = {}) {
    com.neomambi.iachat.domain.analytics.TrackScreen(screenName = "licenses", screenClass = "LicensesScreen")
    var data by remember { mutableStateOf<LicensesData?>(null) }
    var open by remember { mutableStateOf<LicenseEntry?>(null) }
    LaunchedEffect(Unit) { data = withContext(Dispatchers.IO) { loadLicenses() } }
    BackHandlerCompat(enabled = open != null) { open = null }

    val current = open
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        com.neomambi.iachat.ui.models.ScreenTopBar(
            title = current?.name ?: "Licencias de código abierto",
            subtitle = if (current == null) "Open-source licences" else current.version.ifBlank { null },
            isSection = false,
            onBack = { if (current != null) open = null else onBack() },
        )
        val loaded = data
        when {
            loaded == null -> Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }
            current != null -> LicenseDetail(current)
            else -> LicenseList(loaded, onOpen = { open = it })
        }
    }
}

@Composable
private fun LicenseList(data: LicensesData, onOpen: (LicenseEntry) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().centeredContent(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        item {
            Text(
                "IA Chat incluye software de código abierto. Toca una entrada para ver su licencia " +
                    "y sus avisos. Los modelos que descargas no forman parte de la app y tienen sus " +
                    "propias condiciones.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    data.notice,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        items(data.entries, key = { it.id }) { entry ->
            Surface(
                onClick = { onOpen(entry) },
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Text(entry.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    val meta = listOfNotNull(
                        entry.version.ifBlank { null },
                        entry.licenses.joinToString(", ") { it.name }.ifBlank { null },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun LicenseDetail(entry: LicenseEntry) {
    // Notice files can be a few MB: read them lazily and render paragraph by paragraph.
    var notice by remember(entry.id) { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(entry.id) {
        notice = entry.noticeFile?.let { path ->
            withContext(Dispatchers.IO) { readText(path) }?.split("\n\n")
        } ?: emptyList()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().centeredContent(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            listOfNotNull(entry.organization, entry.description, entry.website).forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        }
        entry.licenses.forEach { license ->
            item {
                Text(license.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (license.url.isNotBlank()) {
                    Text(license.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            items(license.content.split("\n\n")) { MonoParagraph(it) }
        }
        val paragraphs = notice
        if (entry.noticeFile != null) {
            item {
                Text("Avisos de terceros", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            if (paragraphs == null) item { CircularProgressIndicator() } else items(paragraphs) { MonoParagraph(it) }
        }
    }
}

@Composable
private fun MonoParagraph(text: String) {
    if (text.isBlank()) return
    Text(text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
}

// ---------------------------------------------------------------------------
// Data

internal data class LicenseText(val name: String, val url: String, val content: String)

internal data class LicenseEntry(
    val id: String,
    val name: String,
    val version: String,
    val organization: String?,
    val description: String?,
    val website: String?,
    val licenses: List<LicenseText>,
    val noticeFile: String?,
)

internal data class LicensesData(val notice: String, val entries: List<LicenseEntry>)

@Serializable
private data class LibrariesFile(
    val libraries: List<LibraryDto> = emptyList(),
    val licenses: Map<String, LicenseDto> = emptyMap(),
)

@Serializable
private data class LibraryDto(
    val uniqueId: String,
    val name: String? = null,
    val artifactVersion: String? = null,
    val description: String? = null,
    val website: String? = null,
    val organization: OrganizationDto? = null,
    val licenses: List<String> = emptyList(),
    val platforms: List<String>? = null,
    val noticeFile: String? = null,
)

@Serializable
private data class OrganizationDto(val name: String? = null)

@Serializable
private data class LicenseDto(val name: String = "", val url: String? = null, val content: String? = null)

private val licensesJson = Json { ignoreUnknownKeys = true; isLenient = true }

@OptIn(ExperimentalResourceApi::class)
private suspend fun readText(path: String): String? =
    runCatching { Res.readBytes(path).decodeToString() }.getOrNull()

private suspend fun readLibraries(path: String): LibrariesFile =
    readText(path)?.let { runCatching { licensesJson.decodeFromString<LibrariesFile>(it) }.getOrNull() }
        ?: LibrariesFile()

internal suspend fun loadLicenses(): LicensesData {
    val platform = getPlatform().id
    val extra = readLibraries("files/licenses/extra_libraries.json")
    val generated = readLibraries("files/licenses/libraries.json")
    // Hand-kept texts fill the gaps of the generated list (e.g. Bouncy Castle).
    val texts = generated.licenses + extra.licenses.filterValues { !it.content.isNullOrBlank() }

    fun LibraryDto.toEntry() = LicenseEntry(
        id = uniqueId,
        name = name?.takeIf { it.isNotBlank() } ?: uniqueId,
        version = artifactVersion.orEmpty(),
        organization = organization?.name?.takeIf { it.isNotBlank() },
        description = description?.takeIf { it.isNotBlank() },
        website = website?.takeIf { it.isNotBlank() },
        licenses = licenses.map { key ->
            val t = texts[key]
            LicenseText(name = t?.name?.ifBlank { null } ?: key, url = t?.url.orEmpty(), content = t?.content.orEmpty())
        },
        noticeFile = noticeFile,
    )

    val hand = extra.libraries.filter { it.platforms == null || platform in it.platforms }.map { it.toEntry() }
    val auto = generated.libraries.map { it.toEntry() }.sortedBy { it.name.lowercase() }
    // NOTICE.txt is wrapped at 80 columns; reflow each paragraph to the screen width.
    val notice = readText("files/licenses/NOTICE.txt").orEmpty().trim()
        .split("\n\n").joinToString("\n\n") { it.replace('\n', ' ') }
    return LicensesData(notice = notice, entries = (hand + auto).distinctBy { it.id })
}
