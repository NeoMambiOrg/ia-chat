// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ModelManifestDto(
    @SerialName("models")
    val models: List<CatalogModelDto> = emptyList(),
    /** Bundled system prompt fed to every chat. Null when absent in the source. */
    @SerialName("system")
    val system: String? = null,
    /** Bundled regenerate-action prompt. Null when absent in the source. */
    @SerialName("repeat")
    val repeat: String? = null,
)

@Serializable
data class CatalogModelDto(
    @SerialName("name")
    val name: String,
    @SerialName("modelId")
    val modelId: String,
    @SerialName("modelFile")
    val modelFile: String,
    @SerialName("description")
    val description: String? = null,
    @SerialName("sizeInBytes")
    val sizeInBytes: Long = 0,
    @SerialName("minDeviceMemoryInGb")
    val minDeviceMemoryInGb: Int = 0,
    @SerialName("commitHash")
    val commitHash: String? = null,
    @SerialName("llmSupportImage")
    val llmSupportImage: Boolean = false,
    @SerialName("llmSupportAudio")
    val llmSupportAudio: Boolean = false,
    @SerialName("defaultConfig")
    val defaultConfig: DefaultConfigDto = DefaultConfigDto(),
    @SerialName("taskTypes")
    val taskTypes: List<String> = emptyList(),
    @SerialName("bestForTaskTypes")
    val bestForTaskTypes: List<String> = emptyList(),
)

@Serializable
data class DefaultConfigDto(
    @SerialName("topK")
    val topK: Int = 40,
    @SerialName("topP")
    val topP: Float = 0.95f,
    @SerialName("temperature")
    val temperature: Float = 0.8f,
    @SerialName("maxTokens")
    val maxTokens: Int = 4096,
    @SerialName("accelerators")
    val accelerators: String = "cpu",
)

@Serializable
data class ModelDto(
    @SerialName("id")
    val id: String,
    @SerialName("name")
    val name: String,
    @SerialName("version")
    val version: String = "1.0.0",
    @SerialName("file_name")
    val fileName: String,
    @SerialName("url")
    val url: String,
    @SerialName("size_bytes")
    val sizeBytes: Long = 0,
    @SerialName("sha256")
    val sha256: String? = null,
    @SerialName("backend")
    val backend: String = "CPU",
    @SerialName("max_num_tokens")
    val maxNumTokens: Int = 4096,
    @SerialName("support_image")
    val supportImage: Boolean = false,
    @SerialName("support_audio")
    val supportAudio: Boolean = false,
    @SerialName("sampler")
    val sampler: SamplerDto = SamplerDto(),
    @SerialName("description")
    val description: String? = null,
    @SerialName("license")
    val license: String? = null,
)

@Serializable
data class SamplerDto(
    @SerialName("top_k")
    val topK: Int = 40,
    @SerialName("top_p")
    val topP: Float = 0.95f,
    @SerialName("temperature")
    val temperature: Float = 0.8f,
)

/**
 * Adapts a flat catalog model entry into a [ModelDto] used by the existing
 * download/import pipeline (DownloadOrchestrator, ModelInfo, etc.). The
 * download URL is derived from the Hugging Face repo at the pinned commit.
 */
fun CatalogModelDto.toDownloadDto(): ModelDto {
    val derivedId = "${modelId.replace('/', '_').replace(' ', '_')}__${modelFile.substringBeforeLast('.')}"
    val ref = commitHash?.takeIf { it.isNotBlank() } ?: "main"
    val url = "https://huggingface.co/${modelId}/resolve/${ref}/${modelFile}"
    // Prefer CPU when the catalog lists both accelerators: GPU is faster but
    // LiteRT's CL/GL accelerator crashes natively on some devices (no way to
    // recover — the JVM dies inside libLiteRtClGlAccelerator.so). The user
    // can always switch to GPU from the per-model Configuración screen once
    // they've confirmed it works on their device.
    val accelerators = defaultConfig.accelerators
        .split(',')
        .map { it.trim().uppercase() }
        .filter { it.isNotBlank() }
    val backend = accelerators.firstOrNull { it == "CPU" }
        ?: accelerators.firstOrNull()
        ?: "CPU"
    return ModelDto(
        id = derivedId,
        name = name,
        // The pinned revision doubles as the installed version, so the catalog
        // can tell when the team publishes a newer file for the same model.
        version = commitHash?.takeIf { it.isNotBlank() } ?: LEGACY_MODEL_VERSION,
        fileName = modelFile,
        url = url,
        sizeBytes = sizeInBytes,
        sha256 = null,
        backend = backend,
        maxNumTokens = defaultConfig.maxTokens.takeIf { it > 0 } ?: 4096,
        supportImage = llmSupportImage,
        supportAudio = llmSupportAudio,
        sampler = SamplerDto(
            topK = defaultConfig.topK,
            topP = defaultConfig.topP,
            temperature = defaultConfig.temperature,
        ),
        description = description?.let { stripMarkdownLinks(it) },
        license = null,
    )
}

/** Version stored for downloads made before the revision was recorded. */
const val LEGACY_MODEL_VERSION = "1.0.0"

private fun stripMarkdownLinks(text: String): String {
    val regex = Regex("""\[([^\]]+)\]\(([^)]+)\)""")
    return regex.replace(text) { it.groupValues[1] }
}
