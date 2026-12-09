// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC
//
// Portions of this file may be adapted from Google AI Edge Gallery
// (https://github.com/google-ai-edge/gallery), Copyright 2025-2026 Google LLC,
// licensed under the Apache License, Version 2.0. Modified by Neo Mambi, LLC:
// rewritten for Kotlin Multiplatform (Android and iOS). See NOTICE.

package com.neomambi.iachat.ui.chat

import com.neomambi.iachat.getPlatform
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neomambi.iachat.data.remote.PromptsProvider
import com.neomambi.iachat.data.remote.ReportApi
import com.neomambi.iachat.data.remote.ReportPayload
import com.neomambi.iachat.domain.analytics.AnalyticsEvents
import com.neomambi.iachat.domain.analytics.AnalyticsParams
import com.neomambi.iachat.domain.analytics.AnalyticsService
import com.neomambi.iachat.domain.analytics.CrashKeys
import com.neomambi.iachat.domain.analytics.CrashReporter
import com.neomambi.freedom.offlineai.audio.AudioCapture
import com.neomambi.freedom.offlineai.inference.ConversationTurn
import com.neomambi.freedom.offlineai.inference.EngineState
import com.neomambi.freedom.offlineai.inference.InferenceEngine
import com.neomambi.iachat.domain.model.AttachmentType
import com.neomambi.iachat.domain.model.ChatMessage
import com.neomambi.iachat.domain.model.Conversation
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.iachat.domain.model.MessageRole
import com.neomambi.freedom.offlineai.model.ModelInfo
import com.neomambi.iachat.domain.repo.ChatRepository
import com.neomambi.iachat.domain.repo.ModelRepository
import com.neomambi.iachat.domain.repo.SettingsRepository
import com.neomambi.iachat.domain.repo.VectorRepository
import com.neomambi.iachat.domain.share.ChatExporter
import com.neomambi.iachat.domain.share.ChatImportSource
import com.neomambi.iachat.domain.share.ChatImporter
import com.neomambi.iachat.domain.share.ChatShareService
import com.neomambi.iachat.domain.share.PendingChatImports
import com.neomambi.iachat.domain.storage.AttachmentSaver
import com.neomambi.freedom.offlineai.metrics.MemoryMonitor
import org.koin.core.component.KoinComponent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ChatViewModel(
    private val chatRepo: ChatRepository,
    private val modelRepo: ModelRepository,
    private val settings: SettingsRepository,
    private val engine: InferenceEngine,
    private val attachments: AttachmentSaver,
    private val audio: AudioCapture,
    private val vectors: VectorRepository,
    private val chatExporter: ChatExporter,
    private val chatShareService: ChatShareService,
    private val chatImporter: ChatImporter,
    private val chatImportSource: ChatImportSource,
    private val pendingChatImports: PendingChatImports,
    private val promptsProvider: PromptsProvider,
    private val analytics: AnalyticsService,
    private val crash: CrashReporter,
    private val reportApi: ReportApi,
) : ViewModel(), KoinComponent {

    // Lo registran los módulos de plataforma; si faltara, la barra de métricas
    // simplemente no muestra la memoria.
    private val memoryMonitor: MemoryMonitor? by lazy { getKoin().getOrNull<MemoryMonitor>() }

    private val _liveMetrics = MutableStateFlow(LiveMetrics())

    /** Métricas del turno en curso para la barra de métricas en vivo. */
    val liveMetrics: StateFlow<LiveMetrics> = _liveMetrics.asStateFlow()

    init {
        // Any messages left as `isPartial=true` from a previous run (process killed
        // mid-stream) are considered finished — flip them so the UI doesn't keep the
        // typing indicator on forever.
        viewModelScope.launch {
            runCatching { chatRepo.finalizeAbandonedMessages() }
        }
        // Watch for incoming `.nmiac` files opened from the system. Each URI is
        // pulled, parsed and turned into a fresh conversation that we then
        // make active so the user lands directly on the imported chat.
        viewModelScope.launch {
            pendingChatImports.uris.collect { uri ->
                val bytes = chatImportSource.readBytes(uri)
                if (bytes == null) {
                    transient.update { it.copy(errorMessage = "No se pudo leer el archivo .nmiac.") }
                    return@collect
                }
                chatImporter.importBytes(bytes)
                    .onSuccess { result ->
                        activeConversationId.value = result.conversationId
                        analytics.logEvent(
                            name = AnalyticsEvents.CONVERSATION_IMPORTED,
                            params = mapOf(
                                AnalyticsParams.MESSAGES_IMPORTED to result.messagesImported,
                                AnalyticsParams.ATTACHMENTS_RESTORED to result.attachmentsRestored,
                            ),
                        )
                    }
                    .onFailure { t ->
                        crash.recordException(t)
                        transient.update {
                            it.copy(errorMessage = "Importación fallida: ${t.message ?: "error desconocido"}")
                        }
                    }
            }
        }
    }

    private val activeConversationId = MutableStateFlow<String?>(null)
    private val transient = MutableStateFlow(TransientUi())
    private var generationJob: Job? = null
    private var audioJob: Job? = null

    // Tracks the (conversation, last-message) pair the engine's KV cache is
    // currently primed with, so we don't re-prime when the user keeps chatting
    // in the same conversation.
    private var enginePrimedKey: String? = null

    // Set by [stop] and read when the cancelled generation finishes: the KV
    // cache then holds a half-written turn, so the next send has to re-prime.
    @kotlin.concurrent.Volatile
    private var stoppedByUser: Boolean = false

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val messagesFlow = activeConversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else chatRepo.observeMessages(id)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val activeConversationFlow = activeConversationId.flatMapLatest { id ->
        if (id == null) flowOf<Conversation?>(null)
        else chatRepo.observeRecentConversations().map { list -> list.firstOrNull { it.id == id } }
    }

    val state: StateFlow<ChatUiState> = combine(
        chatRepo.observeConversationList(),
        activeConversationFlow,
        messagesFlow,
        modelRepo.observeAll(),
        settings.settings,
        engine.state,
        transient,
    ) { values: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        val conversations = values[0] as List<Conversation>
        @Suppress("UNCHECKED_CAST")
        val activeConv = values[1] as Conversation?
        @Suppress("UNCHECKED_CAST")
        val messages = values[2] as List<ChatMessage>
        @Suppress("UNCHECKED_CAST")
        val models = values[3] as List<ModelInfo>
        val s = values[4] as com.neomambi.iachat.domain.model.AppSettings
        val engineState = values[5] as EngineState
        val t = values[6] as TransientUi

        // The "active model" the UI exposes is whatever the inference engine
        // CURRENTLY has in memory — NOT the persisted settings preference.
        // On cold start the engine is Idle, so this resolves to null:
        //   - the model chip in the top bar shows "Selecciona modelo"
        //   - the input bar (and attachment / send / mic buttons) disable
        // The user has to explicitly pick a model again, which triggers a
        // fresh load into RAM via setActiveModel → ensureEngineLoadedFor.
        //
        // We DO consider [EngineState.Loading] as "active" too so the chip
        // shows the chosen model immediately while it's being loaded, rather
        // than flicker from empty → loading-spinner → ready.
        val loadedModelId = when (engineState) {
            is EngineState.Ready -> engineState.modelId
            is EngineState.Loading -> engineState.modelId
            is EngineState.Error, EngineState.Idle -> null
        }
        val active = loadedModelId?.let { id -> models.firstOrNull { it.id == id } }
        ChatUiState(
            conversations = conversations,
            activeConversation = activeConv,
            messages = messages,
            streamingText = t.streamingText,
            streamingThinking = t.streamingThinking,
            streamingMessageId = t.streamingMessageId,
            isGenerating = t.isGenerating,
            isPreparing = engineState is EngineState.Loading,
            models = models,
            activeModel = active,
            pendingAttachments = t.pendingAttachments,
            isRecordingAudio = t.isRecordingAudio,
            isIndexingDocument = t.isIndexingDocument,
            pendingAssistantStatus = t.pendingAssistantStatus,
            errorMessage = t.errorMessage ?: (engineState as? EngineState.Error)?.message,
            engineLoadFailed = engineState is EngineState.Error,
            reportingMessageId = t.reportingMessageId,
            reportFlash = t.reportFlash,
            showLiveMetrics = s.showLiveMetrics,
            showLiveMetricsHint = !s.liveMetricsHintShown && active != null,
            autoCompactContext = s.autoCompactContext,
            contextNearlyFull = t.contextNearlyFull && !s.autoCompactContext,
            compactedAfter = activeConv?.id?.let { t.compactedAfter[it] }.orEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatUiState())

    fun selectConversation(id: String) {
        activeConversationId.value = id
        viewModelScope.launch {
            val convo = chatRepo.getConversation(id)
            if (convo?.modelId != null) {
                ensureEngineLoadedFor(convo.modelId)
            }
            // Replay the saved turns into the engine so the model can follow
            // the thread when the user resumes a previous chat.
            primeEngineForConversation(id)
        }
    }

    fun newConversation() {
        viewModelScope.launch {
            val s = settings.settings.first()
            val convo = chatRepo.createConversation(s.activeModelId, "Nueva conversación")
            activeConversationId.value = convo.id
            engine.resetConversation()
            enginePrimedKey = engineKey(convo.id, null)
            analytics.logEvent(AnalyticsEvents.CONVERSATION_CREATED)
            crash.setKey(CrashKeys.ACTIVE_CONVERSATION_ID, convo.id)
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            val current = activeConversationId.value
            chatRepo.deleteConversation(id)
            if (current == id) {
                activeConversationId.value = null
                engine.unload()
                enginePrimedKey = null
            }
            analytics.logEvent(AnalyticsEvents.CONVERSATION_DELETED)
        }
    }

    fun setActiveModel(modelId: String) {
        viewModelScope.launch {
            settings.setActiveModelId(modelId)
            val model = modelRepo.getById(modelId)
            analytics.logEvent(
                name = AnalyticsEvents.MODEL_PICKED,
                params = mapOf(
                    AnalyticsParams.MODEL_ID to modelId,
                    AnalyticsParams.MODEL_NAME to model?.name,
                    AnalyticsParams.BACKEND to model?.backend?.name,
                ),
            )
            crash.setKey(CrashKeys.ACTIVE_MODEL_ID, modelId)
            if (model != null) crash.setKey(CrashKeys.ACTIVE_MODEL_NAME, model.name)
            ensureEngineLoadedFor(modelId)
        }
    }

    fun queueImage(bytes: ByteArray) {
        val current = transient.value.pendingAttachments.count { it.type == AttachmentType.IMAGE }
        if (current >= MAX_IMAGES_PER_MESSAGE) {
            transient.update { it.copy(errorMessage = "Máximo $MAX_IMAGES_PER_MESSAGE imágenes por mensaje.") }
            return
        }
        viewModelScope.launch {
            val convId = ensureConversation()
            attachments.saveImagePng(bytes, convId).onSuccess { att ->
                transient.update { it.copy(pendingAttachments = it.pendingAttachments + att) }
            }.onFailure { t ->
                transient.update { it.copy(errorMessage = "No se pudo guardar la imagen: ${t.message}") }
            }
        }
    }

    fun queueAudioFile(bytes: ByteArray, displayName: String, mime: String) {
        viewModelScope.launch {
            val convId = ensureConversation()
            attachments.saveAudio(bytes, convId, durationMs = null, mime = mime, displayName = displayName)
                .onSuccess { att ->
                    transient.update { it.copy(pendingAttachments = it.pendingAttachments + att) }
                }
                .onFailure { t ->
                    transient.update { it.copy(errorMessage = "No se pudo añadir el audio: ${t.message}") }
                }
        }
    }

    fun queueDocument(bytes: ByteArray, displayName: String, mime: String) {
        if (bytes.size > MAX_DOCUMENT_BYTES) {
            transient.update {
                it.copy(errorMessage = "El documento excede el tamaño máximo (${MAX_DOCUMENT_BYTES / (1024 * 1024)} MB).")
            }
            return
        }
        viewModelScope.launch {
            val convId = ensureConversation()
            attachments.saveDocument(bytes, displayName, mime, convId).onSuccess { att ->
                transient.update {
                    it.copy(
                        pendingAttachments = it.pendingAttachments + att,
                        isIndexingDocument = true,
                    )
                }
                // Run vector ingestion in the background so the user can keep typing.
                launch { ingestDocumentForRag(att, convId) }
            }.onFailure { t ->
                transient.update { it.copy(errorMessage = "No se pudo añadir el documento: ${t.message}") }
            }
        }
    }

    private suspend fun ingestDocumentForRag(att: MediaAttachment, conversationId: String) {
        val text = attachments.readText(att.path, maxBytes = MAX_DOCUMENT_BYTES).getOrNull()
        if (text.isNullOrBlank()) {
            transient.update { it.copy(isIndexingDocument = false) }
            return
        }
        vectors.ingestText(
            text = text,
            displayName = att.displayName ?: att.path.substringAfterLast('/'),
            mimeType = att.mime,
            sizeBytes = att.sizeBytes ?: text.length.toLong(),
            conversationId = conversationId,
        ).onFailure { t ->
            // Embedder unavailable / model missing: silently fall back to inline document
            // injection. We don't surface this as an error because the chat still works.
            transient.update { it.copy(isIndexingDocument = false) }
            return
        }
        transient.update { it.copy(isIndexingDocument = false) }
    }

    companion object {
        const val MAX_IMAGES_PER_MESSAGE = 5
        const val MAX_DOCUMENT_BYTES = 5_000_000
        private const val CHARS_PER_TOKEN = 3.5
        private const val PROMPT_FRAMING_CHARS = 400
        private const val STREAM_SAVE_INTERVAL_MS = 600L
    }

    fun startAudioRecording() {
        if (audio.isRecording()) return
        if (!audio.hasPermission()) {
            transient.update { it.copy(errorMessage = "Otorga permiso de micrófono para grabar audio.") }
            return
        }
        transient.update { it.copy(isRecordingAudio = true) }
        audioJob = viewModelScope.launch {
            val convId = ensureConversation()
            audio.startAndCapture()
                .onSuccess { recorded ->
                    attachments.saveAudio(recorded.wavBytes, convId, recorded.durationMs).onSuccess { att ->
                        transient.update {
                            it.copy(
                                pendingAttachments = it.pendingAttachments + att,
                                isRecordingAudio = false,
                            )
                        }
                    }.onFailure { t ->
                        transient.update {
                            it.copy(
                                isRecordingAudio = false,
                                errorMessage = "No se pudo guardar el audio: ${t.message}",
                            )
                        }
                    }
                }
                .onFailure { t ->
                    transient.update {
                        it.copy(
                            isRecordingAudio = false,
                            errorMessage = t.message ?: "No se pudo grabar el audio",
                        )
                    }
                }
        }
    }

    fun stopAudioRecording() {
        audio.stop()
    }

    fun removeAttachment(att: MediaAttachment) {
        transient.update { it.copy(pendingAttachments = it.pendingAttachments - att) }
    }

    fun send(text: String) {
        if (text.isBlank() && transient.value.pendingAttachments.isEmpty()) return
        if (transient.value.isGenerating) return
        viewModelScope.launch {
            val s = settings.settings.first()
            val activeModel = if (s.activeModelId == null) null else modelRepo.getById(s.activeModelId)
            if (activeModel == null) {
                transient.update { it.copy(errorMessage = "Selecciona un modelo activo en la pantalla de Modelos.") }
                return@launch
            }
            val convoId = ensureConversation()

            val now = nowMs()
            val pending = transient.value.pendingAttachments
            val hasImages = pending.any { it.type == AttachmentType.IMAGE }
            val hasAudio = pending.any { it.type == AttachmentType.AUDIO }
            val docs = pending.filter { it.type == AttachmentType.DOCUMENT }

            // Always persist the user's message + attachments first so the chat reflects
            // exactly what the user tried to send.
            val userMessage = ChatMessage(
                id = "u_${Random.nextLong().toString(16)}",
                conversationId = convoId,
                role = MessageRole.USER,
                content = text,
                attachments = pending,
                createdAt = now,
            )
            chatRepo.insertMessage(userMessage)
            analytics.logEvent(
                name = AnalyticsEvents.MESSAGE_SENT,
                params = mapOf(
                    AnalyticsParams.MODEL_NAME to activeModel.name,
                    AnalyticsParams.BACKEND to activeModel.backend.name,
                    AnalyticsParams.HAS_ATTACHMENT to pending.isNotEmpty(),
                    AnalyticsParams.ATTACHMENT_COUNT to pending.size,
                    AnalyticsParams.ATTACHMENT_TYPES to pending
                        .map { it.type.name.lowercase() }.distinct().sorted().joinToString(","),
                ),
            )

            // Validate model capabilities before invoking the native engine to avoid
            // a hard crash inside liblitertlm_jni when feeding unsupported modalities.
            val incompatibilities = mutableListOf<String>()
            if (hasImages && !activeModel.supportImage) incompatibilities += "imágenes"
            if (hasAudio && !activeModel.supportAudio) incompatibilities += "audio"
            if (incompatibilities.isNotEmpty()) {
                val warning = buildString {
                    append("El modelo \"${activeModel.name}\" no soporta ")
                    append(incompatibilities.joinToString(" ni "))
                    append(". Quita los archivos adjuntos o cambia a un modelo multimodal en Opciones → Modelos.")
                }
                val warningMessage = ChatMessage(
                    id = "w_${Random.nextLong().toString(16)}",
                    conversationId = convoId,
                    role = MessageRole.ASSISTANT,
                    content = warning,
                    attachments = emptyList(),
                    isPartial = false,
                    errorMessage = null,
                    createdAt = now + 1,
                )
                chatRepo.insertMessage(warningMessage)
                transient.update {
                    it.copy(
                        pendingAttachments = emptyList(),
                        isGenerating = false,
                        streamingText = "",
                        streamingThinking = "",
                        errorMessage = null,
                    )
                }
                return@launch
            }

            // Insert assistant placeholder NOW so the user sees a bubble immediately
            // and can watch the status text update through the preparation phases.
            val assistantId = "a_${Random.nextLong().toString(16)}"
            val placeholder = ChatMessage(
                id = assistantId,
                conversationId = convoId,
                role = MessageRole.ASSISTANT,
                content = "",
                attachments = emptyList(),
                isPartial = true,
                createdAt = now + 1,
            )
            chatRepo.insertMessage(placeholder)

            transient.update {
                it.copy(
                    isGenerating = true,
                    streamingText = "",
                    streamingThinking = "",
                    pendingAttachments = emptyList(),
                    errorMessage = null,
                    pendingAssistantStatus = "Preparando…",
                )
            }

            // If a document is still being indexed, wait for it to finish before
            // building the RAG context. Surface the wait to the user.
            if (transient.value.isIndexingDocument) {
                transient.update { it.copy(pendingAssistantStatus = "Esperando a que el documento se procese…") }
                transient.first { !it.isIndexingDocument }
            }

            // Make sure the engine is ready before we build the prompt.
            transient.update { it.copy(pendingAssistantStatus = "Cargando el modelo…") }
            ensureEngineLoadedFor(
                modelId = activeModel.id,
                supportImageHint = hasImages,
                supportAudioHint = hasAudio,
            )
            // Prime the engine with the conversation history (everything before
            // the user message we just inserted). Idempotent: a no-op when the
            // engine is already primed for this conversation. The returned
            // turns are exactly what's loaded in the engine — we'll attach
            // them to the response's promptDebug snapshot.
            var historyTurns = primeEngineForConversation(convoId, upToExclusiveMessageId = userMessage.id)
            // A long chat keeps growing the engine's KV cache turn after turn
            // without ever re-priming. Before it overflows, rebuild the
            // conversation from the budgeted recent history.
            if (ContextCompaction.shouldCompact(engine.tokenCount(), activeModel.maxNumTokens)) {
                historyTurns = primeEngineForConversation(
                    convoId,
                    upToExclusiveMessageId = userMessage.id,
                    force = true,
                )
                markCompacted(convoId, beforeMessageId = userMessage.id)
            }

            // Build the final prompt using RAG retrieval when possible, falling back
            // to inline document injection when the embedder is unavailable. The
            // builder NEVER truncates: if a document doesn't fit it fails fast and
            // we replace the assistant placeholder with detailed instructions so the
            // user knows exactly how to raise the model's context window.
            transient.update { it.copy(pendingAssistantStatus = "Recuperando contexto del documento…") }
            val budget = buildPromptWithRag(
                text = text,
                attachedDocuments = docs,
                conversationId = convoId,
                maxNumTokens = activeModel.maxNumTokens,
                modelDisplayName = activeModel.name,
            )
            val effectiveText: String = when (budget) {
                is PromptBudgetResult.Ok -> {
                    val notice = budget.notice
                    if (notice != null) {
                        chatRepo.insertMessage(
                            ChatMessage(
                                id = "i_${Random.nextLong().toString(16)}",
                                conversationId = convoId,
                                role = MessageRole.ASSISTANT,
                                content = notice,
                                attachments = emptyList(),
                                isPartial = false,
                                errorMessage = null,
                                createdAt = now + 1,
                            )
                        )
                    }
                    budget.prompt
                }
                is PromptBudgetResult.DocumentTooLarge -> {
                    val errorBody = buildDocumentTooLargeMessage(budget)
                    // Reuse the assistant placeholder we already inserted as the
                    // surface for the error — keeps the chat anchored where the
                    // user expected an answer.
                    chatRepo.updateMessage(
                        id = assistantId,
                        content = errorBody,
                        isPartial = false,
                        errorMessage = null,
                    )
                    analytics.logEvent(
                        name = AnalyticsEvents.DOCUMENT_TOO_LARGE,
                        params = mapOf(
                            AnalyticsParams.DOCUMENT_EXTENSION to documentExtension(budget.documentName),
                            AnalyticsParams.DOCUMENT_SIZE_CHARS to budget.documentChars,
                            AnalyticsParams.CURRENT_MAX_TOKENS to budget.currentMaxTokens,
                            AnalyticsParams.RECOMMENDED_MAX_TOKENS to budget.recommendedMaxTokens,
                            AnalyticsParams.MODEL_NAME to budget.modelDisplayName,
                        ),
                    )
                    transient.update {
                        it.copy(
                            isGenerating = false,
                            streamingText = "",
                            streamingThinking = "",
                            streamingMessageId = null,
                            pendingAssistantStatus = null,
                        )
                    }
                    return@launch
                }
            }

            // Auto-title from the first user message if the conversation is brand new.
            val convo = chatRepo.getConversation(convoId)
            if (convo != null && convo.title == "Nueva conversación" && text.isNotBlank()) {
                chatRepo.renameConversation(convoId, text.take(60))
            }

            // Read attachment bytes from disk (PNG for images, WAV for audio).
            transient.update { it.copy(pendingAssistantStatus = "Leyendo archivos adjuntos…") }
            val imageBytes = pending.filter { it.type == AttachmentType.IMAGE }
                .mapNotNull { attachments.readBytes(it.path).getOrNull() }
            val audioBytes = pending.filter { it.type == AttachmentType.AUDIO }
                .mapNotNull { attachments.readBytes(it.path).getOrNull() }

            // Show "thinking" state right before invoking the engine, until the
            // first token arrives.
            val thinkingLabel = if (pending.isNotEmpty()) {
                "Leyendo lo adjuntado…"
            } else {
                "Pensando…"
            }
            transient.update { it.copy(pendingAssistantStatus = thinkingLabel) }

            // Show "thinking" state right before invoking the engine, until the
            // first token arrives.
            // (Note: thinkingLabel was set just above in the existing code.)
            val systemPrompt = promptsProvider.load().system.takeIf { it.isNotBlank() }
            val promptDebug = com.neomambi.iachat.domain.model.MessagePromptDebug(
                systemPrompt = systemPrompt,
                historyTurns = historyTurns.map { turn ->
                    com.neomambi.iachat.domain.model.DebugTurn(
                        role = if (turn.isUser) "USER" else "ASSISTANT",
                        content = turn.text,
                    )
                },
                userTurn = effectiveText,
                isRegenerate = false,
            )
            generationJob = runEngineForMessage(
                assistantId = assistantId,
                effectiveText = effectiveText,
                imageBytes = imageBytes,
                audioBytes = audioBytes,
                existingVariants = emptyList(),
                appendAsVariant = false,
                isReasoning = activeModel.isReasoningModel(),
                activeModel = activeModel,
                promptDebug = promptDebug,
            )
        }
    }

    /**
     * Re-runs the previous user prompt to produce an alternative response. The new
     * answer is appended to the message's variants list and becomes the selected
     * one — the original answer is preserved so the user can flip back.
     */
    fun regenerate(messageId: String) {
        if (transient.value.isGenerating) return
        viewModelScope.launch {
            val convoId = activeConversationId.value ?: return@launch
            val msgs = chatRepo.observeMessages(convoId).first()
            val assistantIdx = msgs.indexOfFirst { it.id == messageId }
            if (assistantIdx <= 0) return@launch
            val target = msgs[assistantIdx]
            if (target.role != MessageRole.ASSISTANT) return@launch
            val sourceUser = (assistantIdx - 1 downTo 0)
                .map { msgs[it] }
                .firstOrNull { it.role == MessageRole.USER }
                ?: return@launch

            val s = settings.settings.first()
            val activeModel = if (s.activeModelId == null) null else modelRepo.getById(s.activeModelId)
            if (activeModel == null) {
                transient.update { it.copy(errorMessage = "Selecciona un modelo activo en Modelos.") }
                return@launch
            }

            // Validate compatibility for the user's attachments.
            val hasImages = sourceUser.attachments.any { it.type == AttachmentType.IMAGE }
            val hasAudio = sourceUser.attachments.any { it.type == AttachmentType.AUDIO }
            val incompatibilities = mutableListOf<String>()
            if (hasImages && !activeModel.supportImage) incompatibilities += "imágenes"
            if (hasAudio && !activeModel.supportAudio) incompatibilities += "audio"
            if (incompatibilities.isNotEmpty()) {
                transient.update {
                    it.copy(errorMessage = "El modelo \"${activeModel.name}\" no soporta ${incompatibilities.joinToString(" ni ")}.")
                }
                return@launch
            }

            analytics.logEvent(
                name = AnalyticsEvents.MESSAGE_REGENERATED,
                params = mapOf(
                    AnalyticsParams.MODEL_NAME to activeModel.name,
                    AnalyticsParams.BACKEND to activeModel.backend.name,
                ),
            )

            // Capture the existing answer as variant 0 if not already split into variants.
            val seedVariants = if (target.variants.isEmpty()) {
                if (target.content.isNotEmpty()) listOf(target.content) else emptyList()
            } else {
                target.variants
            }

            transient.update {
                it.copy(
                    isGenerating = true,
                    streamingText = "",
                    streamingThinking = "",
                    errorMessage = null,
                    pendingAssistantStatus = "Regenerando…",
                    // Set the streaming target up-front so the bubble switches to
                    // its in-progress state (showing "Regenerando…" / "Pensando…"
                    // instead of the old answer) on the very next recomposition.
                    streamingMessageId = target.id,
                )
            }

            // Capture the previous answer BEFORE we wipe the bubble — the
            // repeat template references it via the {{previous_answer}}
            // placeholder, so we need its original value. After this line
            // `target.content` (local val) stays the same (data class is
            // immutable) but the DB row goes to "" to drive the streaming UI.
            val previousAnswer = target.content

            // Wipe the visible content while regenerating — the old answer is
            // preserved in `variants[0]` so the user can flip back via the
            // navigation arrows once the new answer is ready.
            chatRepo.updateMessageVariants(
                id = target.id,
                content = "",
                variants = seedVariants,
                selectedIndex = (seedVariants.size - 1).coerceAtLeast(0),
                isPartial = true,
                errorMessage = null,
            )

            ensureEngineLoadedFor(activeModel.id, hasImages, hasAudio)
            // Isolate the regenerate: WIPE the engine's conversation history
            // entirely. The repeat template already carries both {{previous_question}}
            // and {{previous_answer}} substituted inline, so the model has all
            // the context it needs from the user turn alone. Priming with the
            // broader chat history made small models bleed unrelated earlier
            // turns into the reformulation (e.g. re-greeting "buenos días"
            // when regenerating an unrelated joke).
            //
            // Setting `enginePrimedKey = null` ensures the next regular send
            // re-primes the full conversation history — the wipe is only for
            // this regenerate's invocation, not a permanent reset.
            engine.resetConversation(history = emptyList())
            enginePrimedKey = null
            val historyTurns = emptyList<ConversationTurn>()

            // Render the repeat template by substituting {{previous_question}}
            // and {{previous_answer}}. The template itself controls how the
            // Q/A pair gets framed for the model, so the prompt author can
            // tune phrasing without code changes.
            val repeatTemplate = promptsProvider.load().repeat
            val regenerationText = if (repeatTemplate.isNotBlank()) {
                renderRepeatPrompt(
                    template = repeatTemplate,
                    previousQuestion = sourceUser.content,
                    previousAnswer = previousAnswer,
                )
            } else {
                // Canned fallback — keeps Regenerar working when the template
                // is empty (e.g., bundled asset missing).
                "Reformula tu respuesta anterior usando otra estructura o enfoque, sin repetir las mismas frases."
            }

            val budget = buildPromptWithRag(
                text = regenerationText,
                attachedDocuments = sourceUser.attachments.filter { it.type == AttachmentType.DOCUMENT },
                conversationId = convoId,
                maxNumTokens = activeModel.maxNumTokens,
                modelDisplayName = activeModel.name,
            )
            val effectiveText: String = when (budget) {
                is PromptBudgetResult.Ok -> budget.prompt
                is PromptBudgetResult.DocumentTooLarge -> {
                    val errorBody = buildDocumentTooLargeMessage(budget)
                    chatRepo.updateMessageVariants(
                        id = target.id,
                        content = errorBody,
                        variants = seedVariants + errorBody,
                        selectedIndex = seedVariants.size,
                        isPartial = false,
                        errorMessage = null,
                    )
                    transient.update {
                        it.copy(
                            isGenerating = false,
                            streamingText = "",
                            streamingThinking = "",
                            streamingMessageId = null,
                            pendingAssistantStatus = null,
                        )
                    }
                    return@launch
                }
            }

            val imageBytes = sourceUser.attachments.filter { it.type == AttachmentType.IMAGE }
                .mapNotNull { attachments.readBytes(it.path).getOrNull() }
            val audioBytes = sourceUser.attachments.filter { it.type == AttachmentType.AUDIO }
                .mapNotNull { attachments.readBytes(it.path).getOrNull() }

            val systemPrompt = promptsProvider.load().system.takeIf { it.isNotBlank() }
            val promptDebug = com.neomambi.iachat.domain.model.MessagePromptDebug(
                systemPrompt = systemPrompt,
                historyTurns = historyTurns.map { turn ->
                    com.neomambi.iachat.domain.model.DebugTurn(
                        role = if (turn.isUser) "USER" else "ASSISTANT",
                        content = turn.text,
                    )
                },
                userTurn = effectiveText,
                isRegenerate = true,
            )
            generationJob = runEngineForMessage(
                assistantId = target.id,
                effectiveText = effectiveText,
                imageBytes = imageBytes,
                audioBytes = audioBytes,
                existingVariants = seedVariants,
                appendAsVariant = true,
                isReasoning = activeModel.isReasoningModel(),
                activeModel = activeModel,
                promptDebug = promptDebug,
            )
        }
    }

    /** Switches between stored response variants of an assistant message. */
    fun selectVariant(messageId: String, delta: Int) {
        viewModelScope.launch {
            val convoId = activeConversationId.value ?: return@launch
            val msgs = chatRepo.observeMessages(convoId).first()
            val msg = msgs.firstOrNull { it.id == messageId } ?: return@launch
            if (msg.role != MessageRole.ASSISTANT || msg.variants.size <= 1) return@launch
            val newIndex = (msg.selectedVariantIndex + delta).coerceIn(0, msg.variants.lastIndex)
            if (newIndex == msg.selectedVariantIndex) return@launch
            chatRepo.updateMessageVariants(
                id = messageId,
                content = msg.variants[newIndex],
                variants = msg.variants,
                selectedIndex = newIndex,
                isPartial = msg.isPartial,
                errorMessage = msg.errorMessage,
            )
        }
    }

    /**
     * Shared driver for both initial sends and regenerations. Streams tokens from
     * the engine into [transient.streamingText] and persists the message
     * incrementally so the conversation survives crashes.
     */
    private fun runEngineForMessage(
        assistantId: String,
        effectiveText: String,
        imageBytes: List<ByteArray>,
        audioBytes: List<ByteArray>,
        existingVariants: List<String>,
        appendAsVariant: Boolean,
        isReasoning: Boolean,
        activeModel: com.neomambi.freedom.offlineai.model.ModelInfo? = null,
        promptDebug: com.neomambi.iachat.domain.model.MessagePromptDebug? = null,
    ): Job = viewModelScope.launch {
        val rawAcc = StringBuilder()             // raw text deltas as received
        val accThinkChannel = StringBuilder()    // engine-provided "thought" channel (Gemma)
        var error: String? = null
        var firstAnswerTokenSeen = false
        var lastSaveAt = 0L
        var displayedAnswer = ""
        // Telemetry: wall-clock anchors for TTFT and total duration.
        val startMs = currentMs()
        var firstTokenMs: Long? = null
        stoppedByUser = false
        val enableThinking = settings.settings.first().enableThinking
        _liveMetrics.update {
            it.copy(
                phase = TurnPhase.Prefill,
                firstTokenMs = null,
                decodeTokensPerSecond = null,
                generatedTokens = 0,
                contextMax = activeModel?.maxNumTokens,
                backend = (engine.activeBackend() ?: activeModel?.backend)?.name,
            )
        }

        try {
            engine.generate(effectiveText, imageBytes, audioBytes, enableThinking).collect { chunk ->
                if (chunk.errorMessage != null) error = chunk.errorMessage
                if (chunk.deltaText.isNotEmpty()) rawAcc.append(chunk.deltaText)
                chunk.deltaThinking?.let { accThinkChannel.append(it) }

                // Reasoning models (DeepSeek-R1, QwQ, Qwen3 thinking) emit the
                // chain-of-thought inline before </think>. Strip it so it never
                // reaches the bubble; keep the "Pensando…" status visible until
                // the actual answer starts.
                displayedAnswer = if (isReasoning)
                    splitReasoningStream(rawAcc.toString()).second
                else
                    rawAcc.toString()

                if (!firstAnswerTokenSeen && displayedAnswer.isNotEmpty()) {
                    firstAnswerTokenSeen = true
                    firstTokenMs = currentMs()
                }
                val firstAt = firstTokenMs
                if (firstAt != null) {
                    val tokens = (displayedAnswer.length / CHARS_PER_TOKEN).toInt().coerceAtLeast(1)
                    val decodeMs = currentMs() - firstAt
                    _liveMetrics.update {
                        it.copy(
                            phase = TurnPhase.Decode,
                            firstTokenMs = firstAt - startMs,
                            generatedTokens = tokens,
                            decodeTokensPerSecond = if (decodeMs >= 250) tokens * 1000.0 / decodeMs else it.decodeTokensPerSecond,
                        )
                    }
                }

                transient.update {
                    it.copy(
                        streamingText = displayedAnswer,
                        // Hide the chain-of-thought entirely for reasoning models;
                        // legacy Gemma "thought" channel still shows.
                        streamingThinking = if (isReasoning) "" else accThinkChannel.toString(),
                        streamingMessageId = it.streamingMessageId ?: assistantId,
                        pendingAssistantStatus = if (firstAnswerTokenSeen) null else it.pendingAssistantStatus,
                    )
                }
                // Throttle DB writes during streaming so we don't hammer SQLite —
                // every ~600ms is enough to survive crashes without measurable cost.
                val now = currentMs()
                if (now - lastSaveAt >= STREAM_SAVE_INTERVAL_MS && displayedAnswer.isNotEmpty()) {
                    runCatching {
                        chatRepo.updateMessage(
                            id = assistantId,
                            content = displayedAnswer,
                            isPartial = true,
                            errorMessage = null,
                        )
                    }
                    lastSaveAt = now
                }
            }
        } catch (t: Throwable) {
            error = t.message ?: "Error inesperado en la inferencia"
        }

        // Final commit. For reasoning models, fall back to the raw stream when
        // </think> never arrived (so the user isn't left with an empty bubble).
        val finalContent = displayedAnswer.ifEmpty {
            if (isReasoning) rawAcc.toString().ifEmpty { error.orEmpty() }
            else rawAcc.toString().ifEmpty { error.orEmpty() }
        }
        // Build the stats snapshot for successful completions (no error and
        // there was actual content) so we don't pollute the dataset with
        // unfinished/failed turns.
        val endMs = currentMs()
        val stats = if (error == null && finalContent.isNotBlank() && activeModel != null) {
            val totalMs = endMs - startMs
            val approxTokens = (finalContent.length / CHARS_PER_TOKEN).toInt().coerceAtLeast(1)
            val tps = if (totalMs > 0) approxTokens * 1000.0 / totalMs else null
            com.neomambi.iachat.domain.model.MessageStats(
                modelId = activeModel.id,
                modelName = activeModel.name,
                backend = activeModel.backend.name,
                firstTokenLatencyMs = firstTokenMs?.let { it - startMs },
                totalDurationMs = totalMs,
                tokensGenerated = approxTokens,
                tokensPerSecond = tps?.let { kotlin.math.round(it * 10) / 10 },
                promptDebug = promptDebug,
            )
        } else null

        if (stats != null) {
            analytics.logEvent(
                name = AnalyticsEvents.INFERENCE_COMPLETED,
                params = mapOf(
                    AnalyticsParams.MODEL_NAME to stats.modelName,
                    AnalyticsParams.BACKEND to stats.backend,
                    AnalyticsParams.FIRST_TOKEN_LATENCY_MS to stats.firstTokenLatencyMs,
                    AnalyticsParams.DURATION_MS to stats.totalDurationMs,
                    AnalyticsParams.TOKENS_GENERATED to stats.tokensGenerated,
                    AnalyticsParams.TOKENS_PER_SECOND to stats.tokensPerSecond,
                    AnalyticsParams.IS_REASONING to isReasoning,
                    AnalyticsParams.IS_REGENERATE to (promptDebug?.isRegenerate == true),
                ),
            )
        } else {
            // Snapshot the captured-and-mutated `error` into an immutable val
            // so the smart-cast holds inside this branch. `error` is a `var`
            // populated from an async `engine.generate` callback, which the
            // Kotlin compiler can't prove stable.
            val errMsg = error
            if (errMsg != null) {
                analytics.logEvent(
                    name = AnalyticsEvents.INFERENCE_FAILED,
                    params = mapOf(
                        AnalyticsParams.MODEL_NAME to activeModel?.name,
                        AnalyticsParams.BACKEND to activeModel?.backend?.name,
                        AnalyticsParams.ERROR to errMsg.take(200),
                        AnalyticsParams.IS_REGENERATE to (promptDebug?.isRegenerate == true),
                    ),
                )
                crash.log("inference_failed: ${errMsg.take(500)}")
            }
        }
        if (appendAsVariant) {
            val newVariants = if (finalContent.isNotEmpty()) existingVariants + finalContent else existingVariants
            chatRepo.updateMessageVariantsWithStats(
                id = assistantId,
                content = newVariants.lastOrNull().orEmpty(),
                variants = newVariants,
                selectedIndex = (newVariants.size - 1).coerceAtLeast(0),
                isPartial = false,
                errorMessage = error,
                stats = stats,
            )
        } else {
            chatRepo.updateMessageWithStats(
                id = assistantId,
                content = finalContent,
                isPartial = false,
                errorMessage = error,
                stats = stats,
            )
        }

        // Sync the engine-primed key with the new last message id. On error
        // the KV cache state may be inconsistent, so invalidate and force a
        // re-prime on the next interaction.
        val convoId = activeConversationId.value
        enginePrimedKey = if (error == null && !stoppedByUser && convoId != null) {
            engineKey(convoId, assistantId)
        } else {
            null
        }

        // Cuánto del contexto queda ocupado tras el turno: alimenta la barra de
        // métricas y el aviso de «contexto casi lleno».
        val usedTokens = runCatching { engine.tokenCount() }.getOrNull()
        val maxTokens = activeModel?.maxNumTokens
        val realBackend = engine.activeBackend()
        _liveMetrics.update {
            it.copy(
                phase = TurnPhase.Done,
                contextTokens = usedTokens,
                contextMax = maxTokens,
                backend = (realBackend ?: activeModel?.backend)?.name,
            )
        }
        val nearlyFull = maxTokens != null && ContextCompaction.shouldCompact(usedTokens, maxTokens)
        transient.update { it.copy(contextNearlyFull = nearlyFull) }

        transient.update {
            it.copy(
                isGenerating = false,
                streamingText = "",
                streamingThinking = "",
                streamingMessageId = null,
                pendingAssistantStatus = null,
                errorMessage = error,
            )
        }
    }

    /**
     * Splits the raw output stream of a reasoning model (e.g. DeepSeek-R1) into
     * its chain-of-thought and the actual answer. The chat template typically
     * inserts `<think>\n` as part of the assistant prefix, so the stream often
     * begins *inside* the thought; we still tolerate an explicit leading
     * `<think>` tag emitted by the model itself.
     */
    private fun splitReasoningStream(raw: String): Pair<String, String> {
        val withoutOpen = if (raw.startsWith("<think>")) raw.removePrefix("<think>") else raw
        val closeIdx = withoutOpen.indexOf("</think>")
        return if (closeIdx >= 0) {
            val thinking = withoutOpen.substring(0, closeIdx)
            val answer = withoutOpen.substring(closeIdx + "</think>".length)
                .trimStart('\n', '\r', ' ', '\t')
            thinking to answer
        } else {
            withoutOpen to ""
        }
    }

    private fun ModelInfo.isReasoningModel(): Boolean {
        val haystack = (name + " " + id).lowercase()
        return haystack.contains("deepseek-r1") ||
            haystack.contains("r1-distill") ||
            haystack.contains("qwen3") ||
            haystack.contains("qwen-3") ||
            haystack.contains("qwq")
    }

    @OptIn(ExperimentalTime::class)
    private fun currentMs(): Long = Clock.System.now().toEpochMilliseconds()

    fun stop() {
        stoppedByUser = true
        viewModelScope.launch { engine.stop() }
    }

    /**
     * Best-effort cancel of an in-flight model load. Signals the engine to drop
     * whatever it just allocated as soon as the native init returns. The
     * `EngineState` flow will go back to `Idle` once that happens, which
     * collapses the loading overlay in the UI.
     */
    fun cancelModelLoading() {
        engine.cancelLoad()
        analytics.logEvent(AnalyticsEvents.MODEL_LOAD_CANCELLED)
    }

    /**
     * Exports the conversation to a `.nmiac` file and opens the OS share sheet
     * so the user can send it via WhatsApp / email / etc. Errors surface in
     * the standard transient error banner.
     */
    fun shareConversation(conversationId: String) {
        viewModelScope.launch {
            val pkg = chatExporter.buildExportPackage(conversationId)
            if (pkg == null) {
                transient.update { it.copy(errorMessage = "No se encontró la conversación.") }
                return@launch
            }
            chatShareService.exportAndShare(pkg).onSuccess {
                analytics.logEvent(
                    name = AnalyticsEvents.CONVERSATION_SHARED,
                    params = mapOf(
                        AnalyticsParams.MESSAGE_COUNT to pkg.envelope.messages.size,
                        AnalyticsParams.ATTACHMENT_COUNT to pkg.attachmentFiles.size,
                    ),
                )
            }.onFailure { t ->
                crash.recordException(t)
                transient.update {
                    it.copy(errorMessage = "No se pudo compartir: ${t.message ?: "error desconocido"}")
                }
            }
        }
    }

    /**
     * Two-step "Save to file" flow used by the drawer's "Guardar archivo"
     * menu item:
     *
     *  1. [buildConversationExport] builds the export package (envelope +
     *     attachment bytes) and returns it. The UI then opens the SAF
     *     `CreateDocument` picker so the user can pick a destination URI.
     *  2. [saveConversationToUri] streams the zip bytes into that URI.
     *
     * Split this way because SAF launches must originate from a Compose
     * launcher (`rememberLauncherForActivityResult`) — the ViewModel can't
     * trigger the picker itself, only react to the URI it returns.
     */
    suspend fun buildConversationExport(conversationId: String): com.neomambi.iachat.domain.share.ExportPackage? =
        chatExporter.buildExportPackage(conversationId)

    fun saveConversationToUri(
        exportPackage: com.neomambi.iachat.domain.share.ExportPackage,
        destinationUri: String,
    ) {
        viewModelScope.launch {
            chatShareService.exportToUri(exportPackage, destinationUri).onSuccess {
                analytics.logEvent(
                    name = AnalyticsEvents.CONVERSATION_SHARED,
                    params = mapOf(
                        AnalyticsParams.MESSAGE_COUNT to exportPackage.envelope.messages.size,
                        AnalyticsParams.ATTACHMENT_COUNT to exportPackage.attachmentFiles.size,
                        AnalyticsParams.SOURCE to "saf_save",
                    ),
                )
            }.onFailure { t ->
                crash.recordException(t)
                transient.update {
                    it.copy(errorMessage = "No se pudo guardar: ${t.message ?: "error desconocido"}")
                }
            }
        }
    }

    fun clearError() {
        transient.update { it.copy(errorMessage = null) }
    }

    /**
     * Re-attempts to load the engine for whichever model is currently active
     * in settings. Used by the recovery panel that appears when a model load
     * fails — without this the user would be stuck with an error banner and
     * no way to retry short of switching models and switching back. After a
     * failed load the engine sits in Idle (see [LiteRtInferenceEngine.load]),
     * so `ensureEngineLoadedFor` will run the load path again cleanly.
     */
    fun retryActiveModelLoad() {
        transient.update { it.copy(errorMessage = null) }
        viewModelScope.launch {
            val activeId = settings.settings.first().activeModelId ?: return@launch
            ensureEngineLoadedFor(activeId)
        }
    }

    fun openReportSheet(messageId: String) {
        transient.update { it.copy(reportingMessageId = messageId) }
    }

    fun closeReportSheet() {
        transient.update { it.copy(reportingMessageId = null) }
    }

    fun clearReportFlash() {
        transient.update { it.copy(reportFlash = null) }
    }

    /**
     * Sends the user's report about a problematic assistant message to the
     * backend at POST /iachat/report. The endpoint is public (no auth) and the
     * call is best-effort: on failure we surface a flash message but never
     * crash or block the user. Per Google Play's generative-AI policy, every
     * AI response must be reportable from the chat surface itself.
     */
    fun submitReport(
        messageId: String,
        category: String?,
        reason: String,
        contact: String?,
    ) {
        val current = state.value
        val message = current.messages.firstOrNull { it.id == messageId } ?: return
        val userMessage = current.messages
            .takeWhile { it.id != messageId }
            .lastOrNull { it.role == MessageRole.USER }
            ?.content
        val model = current.activeModel
        val trimmedReason = reason.trim()
        if (trimmedReason.isBlank() && category.isNullOrBlank()) {
            transient.update { it.copy(reportFlash = "Indica una categoría o describe el problema.") }
            return
        }
        val payload = ReportPayload(
            modelId = model?.id,
            modelName = model?.name,
            userMessage = userMessage,
            assistantMessage = message.content,
            reason = trimmedReason.ifBlank { category.orEmpty() },
            category = category?.takeIf { it.isNotBlank() },
            contact = contact?.trim()?.takeIf { it.isNotBlank() },
            appVersion = null,
            platform = getPlatform().id,
            locale = null,
        )
        transient.update { it.copy(reportingMessageId = null) }
        viewModelScope.launch {
            reportApi.submit(payload).onSuccess {
                transient.update { it.copy(reportFlash = "Gracias, recibimos tu reporte.") }
            }.onFailure { t ->
                crash.recordException(t)
                transient.update { it.copy(reportFlash = "No se pudo enviar el reporte. Intenta de nuevo más tarde.") }
            }
        }
    }

    fun renameActiveConversation(newTitle: String) {
        val id = activeConversationId.value ?: return
        viewModelScope.launch { chatRepo.renameConversation(id, newTitle) }
    }

    private suspend fun ensureConversation(): String {
        val current = activeConversationId.value
        if (current != null) return current
        val s = settings.settings.first()
        val convo = chatRepo.createConversation(s.activeModelId, "Nueva conversación")
        activeConversationId.value = convo.id
        return convo.id
    }

    private fun engineKey(conversationId: String, lastMessageId: String?): String =
        "$conversationId#${lastMessageId.orEmpty()}"

    /**
     * Rebuilds the engine's conversation with the prior turns of [conversationId]
     * so the model has full context. Pass [upToExclusiveMessageId] to exclude a
     * specific (and everything after) message — used by [regenerate] so the
     * source user message is not duplicated as both history and the new prompt.
     * No-op when the engine is already primed for the same (conversation,
     * last-message) tuple.
     *
     * Returns the list of [ConversationTurn]s that ended up in the engine's
     * history (either freshly primed or already-primed). Callers use this
     * snapshot to populate [MessagePromptDebug] so the user can later see
     * what the model actually had as context.
     */
    private suspend fun primeEngineForConversation(
        conversationId: String,
        upToExclusiveMessageId: String? = null,
        force: Boolean = false,
    ): List<ConversationTurn> {
        if (engine.activeModelId() == null) return emptyList()
        val msgs = chatRepo.observeMessages(conversationId).first()
        val effective = if (upToExclusiveMessageId == null) msgs else {
            val idx = msgs.indexOfFirst { it.id == upToExclusiveMessageId }
            if (idx >= 0) msgs.take(idx) else msgs
        }
        val activeId = settings.settings.first().activeModelId
        val active = activeId?.let { modelRepo.getById(it) }
        val maxTokens = active?.maxNumTokens ?: 4096
        val turns = buildEngineHistory(effective, maxTokens)
        val key = engineKey(conversationId, effective.lastOrNull()?.id)
        if (!force && enginePrimedKey == key) {
            // Already primed for this slice — return the snapshot anyway so
            // the debug capture reflects exactly what the engine holds.
            return turns
        }
        engine.resetConversation(history = turns)
        enginePrimedKey = key
        return turns
    }

    /**
     * Picks the most recent user/assistant turns that fit a fixed slice of the
     * model's context window, preserving order. Skips placeholder messages,
     * failed assistant turns, and the system-injected info / warning notices
     * (id prefixes "i_" / "w_").
     */
    private fun buildEngineHistory(
        msgs: List<ChatMessage>,
        maxNumTokens: Int,
    ): List<ConversationTurn> {
        val candidates = msgs.mapNotNull { msg ->
            when {
                msg.content.isBlank() -> null
                msg.errorMessage != null && msg.role == MessageRole.ASSISTANT -> null
                msg.id.startsWith("i_") || msg.id.startsWith("w_") -> null
                msg.role == MessageRole.USER -> ConversationTurn(true, msg.content)
                msg.role == MessageRole.ASSISTANT -> ConversationTurn(false, msg.content)
                else -> null
            }
        }
        // Generous slice of the model's context window goes to history. 45%
        // is high enough that short-context models (Qwen 1.5B at 4k tokens)
        // still retain ~1000 words of memory, and big-context models
        // (Gemma 4 at 32k) get ~7500 words — easily covering hundreds of
        // turns. Reply / new user turn / RAG share the remaining 55%
        // (see buildPromptWithRag).
        //
        // Older messages drop first when budget overflows (iterate newest →
        // oldest, stop at the cap). For "what was the first question I
        // asked" to reliably work, the conversation has to actually fit
        // here; if it doesn't, the user is past the model's working memory
        // and we'd need summarization to compensate (out of scope today).
        val historyCharBudget = (maxNumTokens * 0.45 * CHARS_PER_TOKEN).toInt().coerceAtLeast(2048)
        var used = 0
        val keptReversed = mutableListOf<ConversationTurn>()
        for (turn in candidates.asReversed()) {
            val cost = turn.text.length + 32
            if (used + cost > historyCharBudget && keptReversed.isNotEmpty()) break
            keptReversed.add(turn)
            used += cost
        }
        return keptReversed.asReversed()
    }

    private suspend fun ensureEngineLoadedFor(
        modelId: String,
        supportImageHint: Boolean = true,
        supportAudioHint: Boolean = true,
    ) {
        if (engine.activeModelId() == modelId) return
        // About to (re)load the engine — whatever conversation memory it had
        // internally is gone. Our cached `enginePrimedKey` reflected that lost
        // state, so leaving it stale would trick the next
        // `primeEngineForConversation` into skipping (the key would match
        // even though the engine itself has zero history). Reset it so the
        // very next prime actually re-feeds the full transcript. This fixes
        // the "model forgot the first question" bug after the background
        // unload-grace fires (see IaChatApplication.scheduleUnloadAfterBackground).
        enginePrimedKey = null
        val info = modelRepo.getById(modelId) ?: run {
            transient.update { it.copy(errorMessage = "Modelo no encontrado en la base de datos.") }
            return
        }
        // Pull the system prompt from bundled `prompts.json` and feed it at
        // engine load. The conversation that the engine creates inherits this
        // instruction for every subsequent turn so we don't have to re-inject
        // it on each send.
        val prompts = promptsProvider.load()
        val systemPrompt = prompts.system.takeIf { it.isNotBlank() }
        val loadStart = currentMs()
        analytics.logEvent(
            name = AnalyticsEvents.MODEL_LOAD_STARTED,
            params = mapOf(
                AnalyticsParams.MODEL_NAME to info.name,
                AnalyticsParams.BACKEND to info.backend.name,
            ),
        )
        engine.load(
            model = info,
            supportImage = supportImageHint && info.supportImage,
            supportAudio = supportAudioHint && info.supportAudio,
            sampler = info.sampler,
            systemInstruction = systemPrompt,
            enableSpeculativeDecoding = settings.settings.first().enableSpeculativeDecoding,
        ).onSuccess {
            analytics.logEvent(
                name = AnalyticsEvents.MODEL_LOAD_COMPLETED,
                params = mapOf(
                    AnalyticsParams.MODEL_NAME to info.name,
                    AnalyticsParams.BACKEND to info.backend.name,
                    AnalyticsParams.DURATION_MS to (currentMs() - loadStart),
                ),
            )
            // La GPU rechazó el modelo y el motor lo cargó en CPU (AI Edge Gallery 1.0.23).
            val loadedOn = engine.activeBackend()
            if (loadedOn != null && loadedOn != info.backend) {
                analytics.logEvent(
                    name = AnalyticsEvents.MODEL_LOAD_BACKEND_FALLBACK,
                    params = mapOf(
                        AnalyticsParams.MODEL_NAME to info.name,
                        AnalyticsParams.BACKEND to loadedOn.name,
                    ),
                )
            }
            _liveMetrics.update { m -> m.copy(backend = (loadedOn ?: info.backend).name) }
        }.onFailure { t ->
            analytics.logEvent(
                name = AnalyticsEvents.MODEL_LOAD_FAILED,
                params = mapOf(
                    AnalyticsParams.MODEL_NAME to info.name,
                    AnalyticsParams.BACKEND to info.backend.name,
                    AnalyticsParams.ERROR to (t.message ?: "unknown").take(200),
                    AnalyticsParams.ERROR_CLASS to t::class.simpleName,
                ),
            )
            crash.log("model_load_failed: ${info.name} (${info.backend.name})")
            crash.recordException(t)
            transient.update { it.copy(errorMessage = "No se pudo cargar el modelo: ${t.message}") }
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    /**
     * Result of building the final prompt. Two outcomes only:
     *  - [Ok]: prompt fits within the model's context window, send it.
     *  - [DocumentTooLarge]: at least one document doesn't fit. We refuse to
     *    truncate (silent data loss hurts the answer quality) and surface a
     *    clear error so the user can either pick a smaller doc or raise
     *    `maxNumTokens` for this model.
     */
    private sealed class PromptBudgetResult {
        data class Ok(val prompt: String, val notice: String? = null) : PromptBudgetResult()
        data class DocumentTooLarge(
            val documentName: String,
            val documentChars: Int,
            val currentMaxTokens: Int,
            val recommendedMaxTokens: Int,
            val modelDisplayName: String?,
        ) : PromptBudgetResult()
    }

    /**
     * Substitutes the `{{previous_question}}` and `{{previous_answer}}`
     * placeholders in the bundled repeat template. The template author
     * decides how to frame the regenerate request — this function just
     * does the variable expansion and nothing else, so changing the prompt
     * never requires touching code.
     */
    private fun renderRepeatPrompt(
        template: String,
        previousQuestion: String,
        previousAnswer: String,
    ): String = template
        .replace("{{previous_question}}", previousQuestion)
        .replace("{{previous_answer}}", previousAnswer)

    /**
     * Formats a Markdown-aware message that tells the user exactly why their
     * document couldn't be sent, how big it is in tokens, what the current
     * window holds and the recommended new size + the navigation path to
     * change it. Kept human and concrete so the user can act on it directly.
     */
    private fun buildDocumentTooLargeMessage(err: PromptBudgetResult.DocumentTooLarge): String {
        val approxDocTokens = (err.documentChars / CHARS_PER_TOKEN).toInt()
        val modelLabel = err.modelDisplayName?.let { "«$it»" } ?: "el modelo activo"
        return buildString {
            appendLine("**⚠️ El documento no cabe en la ventana actual del modelo.**")
            appendLine()
            appendLine("**Documento:** `${err.documentName}`")
            appendLine("**Tamaño estimado:** ~${formatThousands(approxDocTokens)} tokens (${formatThousands(err.documentChars)} caracteres).")
            appendLine("**Ventana actual de $modelLabel:** ${formatThousands(err.currentMaxTokens)} tokens.")
            appendLine("**Mínimo recomendado:** ${formatThousands(err.recommendedMaxTokens)} tokens (incluye margen para tu pregunta y la respuesta).")
            appendLine()
            appendLine("**Cómo aumentar la ventana:**")
            appendLine("1. Abre el menú lateral (☰) → **Modelos**.")
            appendLine("2. Localiza ${modelLabel} y toca **Opciones** → **Configuración**.")
            appendLine("3. En la sección **Contexto**, cambia **Max tokens** a `${formatThousands(err.recommendedMaxTokens)}` o más.")
            appendLine("4. Toca **Guardar**. La app reimportará el modelo con la nueva ventana.")
            appendLine()
            appendLine("> ⚠️ Aumentar la ventana sube el consumo de memoria al cargar el modelo. Si el dispositivo va corto de RAM puede fallar la carga; en ese caso usa un documento más corto o divídelo en partes.")
        }
    }

    private fun formatThousands(value: Int): String {
        if (value < 1000) return value.toString()
        return value.toString().reversed().chunked(3).joinToString(".").reversed()
    }

    /**
     * Estimates the smallest `maxNumTokens` value that would fit the given
     * document plus the user message and a 35% reply headroom. We add 20%
     * margin on top so the user doesn't have to come back here twice when
     * follow-up turns add a tiny bit of history.
     */
    private fun recommendedMaxTokensFor(
        docChars: Int,
        userTextChars: Int,
        framingChars: Int = PROMPT_FRAMING_CHARS,
    ): Int {
        // total_chars / (1 - replyHeadroom%) = needed input budget in chars
        val totalChars = docChars + userTextChars + framingChars
        val neededInputBudgetChars = (totalChars / (1.0 - 0.35)).toInt()
        val neededTokens = (neededInputBudgetChars / CHARS_PER_TOKEN).toInt()
        // Round up to the nearest 1k for a clean number, with 20% safety margin.
        val withMargin = (neededTokens * 1.20).toInt()
        return ((withMargin + 999) / 1000) * 1000
    }

    private suspend fun buildPromptWithRag(
        text: String,
        attachedDocuments: List<MediaAttachment>,
        conversationId: String,
        maxNumTokens: Int,
        modelDisplayName: String?,
    ): PromptBudgetResult {
        // Reserve ~35% of the context window for the assistant's reply and overhead
        // (chat templates, system instruction, user text, etc.). Convert tokens to a
        // very rough character budget using ~3.5 chars per token.
        val replyHeadroom = (maxNumTokens * 0.35).toInt().coerceAtLeast(256)
        val contextTokenBudget = (maxNumTokens - replyHeadroom).coerceAtLeast(256)
        val charBudget = (contextTokenBudget * CHARS_PER_TOKEN).toInt()
        val userTextLen = text.length
        val docCharBudget = (charBudget - userTextLen - PROMPT_FRAMING_CHARS).coerceAtLeast(0)

        // RAG path: retrieve chunks then pack as many as fit.
        val ragChunks = if (text.isNotBlank() && vectors.isEmbedderReady) {
            runCatching { vectors.retrieveRelevant(text, conversationId, topK = 8) }
                .getOrDefault(emptyList())
        } else emptyList()

        if (ragChunks.isNotEmpty()) {
            val ctx = StringBuilder()
            ctx.append("[CONTEXTO RECUPERADO DE DOCUMENTOS]\n")
            var used = 0
            var includedAny = false
            var skipped = 0
            for (chunk in ragChunks) {
                val header = "\n--- ${chunk.documentName} (fragmento ${chunk.chunkIndex + 1}) ---\n"
                val piece = header + chunk.text + "\n"
                if (used + piece.length > docCharBudget) {
                    // First chunk doesn't fit at all → can't even start; user
                    // needs a larger window. RAG selection of later chunks
                    // (when there's enough room for at least one) is fine.
                    if (!includedAny) {
                        val firstChunk = ragChunks.first()
                        return PromptBudgetResult.DocumentTooLarge(
                            documentName = firstChunk.documentName,
                            documentChars = chunk.text.length,
                            currentMaxTokens = maxNumTokens,
                            recommendedMaxTokens = recommendedMaxTokensFor(chunk.text.length, userTextLen),
                            modelDisplayName = modelDisplayName,
                        )
                    }
                    skipped++
                    continue
                }
                ctx.append(piece)
                used += piece.length
                includedAny = true
            }
            ctx.append("[FIN DE CONTEXTO]\n\n")
            if (text.isNotBlank()) ctx.append(text)
            val notice = if (skipped > 0)
                "Se incluyeron solo los fragmentos más relevantes ($skipped omitidos por límite de contexto)."
            else null
            return PromptBudgetResult.Ok(ctx.toString(), notice = notice)
        }

        // Fallback: no embedder. Inject document text inline. Documents that
        // would push past the budget become hard errors — we refuse to silently
        // truncate because half-a-document yields confidently wrong answers.
        if (attachedDocuments.isEmpty()) {
            return PromptBudgetResult.Ok(text)
        }
        val perDocBudget = (docCharBudget / attachedDocuments.size).coerceAtLeast(256)
        val ctx = StringBuilder()
        ctx.append("[CONTEXTO DE DOCUMENTOS ADJUNTOS]\n")
        for (doc in attachedDocuments) {
            val name = doc.displayName ?: doc.path.substringAfterLast('/')
            val full = attachments.readText(doc.path).getOrElse {
                "(no se pudo leer el documento: ${it.message})"
            }
            if (full.length > perDocBudget) {
                return PromptBudgetResult.DocumentTooLarge(
                    documentName = name,
                    documentChars = full.length,
                    currentMaxTokens = maxNumTokens,
                    recommendedMaxTokens = recommendedMaxTokensFor(
                        docChars = full.length * attachedDocuments.size,
                        userTextChars = userTextLen,
                    ),
                    modelDisplayName = modelDisplayName,
                )
            }
            ctx.append("\n--- $name ---\n")
            ctx.append(full)
            ctx.append('\n')
        }
        ctx.append("[FIN DE CONTEXTO]\n\n")
        if (text.isNotBlank()) ctx.append(text)
        return PromptBudgetResult.Ok(ctx.toString())
    }


    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            engine.unload()
        }
    }

    /** Lee la memoria del proceso y del dispositivo para la barra de métricas. */
    fun refreshMemoryMetrics() {
        val snap = runCatching { memoryMonitor?.snapshot() }.getOrNull() ?: return
        _liveMetrics.update {
            it.copy(
                appMemoryBytes = snap.appUsedBytes,
                deviceMemoryBytes = snap.deviceTotalBytes,
                deviceAvailableBytes = snap.deviceAvailableBytes,
            )
        }
    }

    fun setShowLiveMetrics(show: Boolean) {
        viewModelScope.launch {
            settings.setShowLiveMetrics(show)
            settings.setLiveMetricsHintShown(true)
            analytics.logEvent(
                name = AnalyticsEvents.LIVE_METRICS_TOGGLED,
                params = mapOf(AnalyticsParams.ENABLED to show),
            )
        }
    }

    fun dismissLiveMetricsHint() {
        viewModelScope.launch { settings.setLiveMetricsHintShown(true) }
    }

    /**
     * «Comprimir y continuar» del aviso de contexto casi lleno: rehace ya la
     * conversación del motor con el historial reciente. Con [always] deja la
     * compactación automática activada para las próximas veces.
     */
    fun compactContextNow(always: Boolean) {
        viewModelScope.launch {
            if (always) settings.setAutoCompactContext(true)
            val convoId = activeConversationId.value ?: return@launch
            val last = chatRepo.observeMessages(convoId).first().lastOrNull()
            primeEngineForConversation(convoId, force = true)
            if (last != null) markCompacted(convoId, afterMessageId = last.id)
            transient.update { it.copy(contextNearlyFull = false) }
            analytics.logEvent(
                name = AnalyticsEvents.CONTEXT_COMPACTED,
                params = mapOf(AnalyticsParams.ENABLED to always),
            )
        }
    }

    /** «Nuevo chat» del aviso de contexto casi lleno. */
    fun startNewChatFromContextLimit(always: Boolean) {
        viewModelScope.launch {
            if (always) settings.setAutoCompactContext(true)
            transient.update { it.copy(contextNearlyFull = false) }
            newConversation()
        }
    }

    fun dismissContextLimit() {
        transient.update { it.copy(contextNearlyFull = false) }
    }

    /** Texto de un documento adjunto, para verlo desde el chat. */
    suspend fun readDocumentText(att: MediaAttachment): String? =
        attachments.readText(att.path, maxBytes = MAX_DOCUMENT_BYTES).getOrNull()

    /**
     * Anota dónde se compactó el contexto para pintar la raya «Contexto
     * compactado» en el chat: después de [afterMessageId], o justo antes de
     * [beforeMessageId] (el mensaje que se está enviando).
     */
    private suspend fun markCompacted(
        conversationId: String,
        afterMessageId: String? = null,
        beforeMessageId: String? = null,
    ) {
        val anchor = afterMessageId ?: run {
            val msgs = chatRepo.observeMessages(conversationId).first()
            val idx = msgs.indexOfFirst { it.id == beforeMessageId }
            if (idx > 0) msgs[idx - 1].id else null
        } ?: return
        transient.update {
            val current = it.compactedAfter[conversationId].orEmpty()
            it.copy(compactedAfter = it.compactedAfter + (conversationId to (current + anchor)))
        }
    }

    private data class TransientUi(
        val streamingText: String = "",
        val streamingThinking: String = "",
        val streamingMessageId: String? = null,
        val isGenerating: Boolean = false,
        val isRecordingAudio: Boolean = false,
        val isIndexingDocument: Boolean = false,
        val pendingAssistantStatus: String? = null,
        val pendingAttachments: List<MediaAttachment> = emptyList(),
        val errorMessage: String? = null,
        val reportingMessageId: String? = null,
        val reportFlash: String? = null,
        val contextNearlyFull: Boolean = false,
        /** Por conversación: ids de los mensajes tras los que se compactó el contexto. */
        val compactedAfter: Map<String, Set<String>> = emptyMap(),
    )
}

/**
 * Extensión del documento para analítica (p. ej. "pdf"), nunca el nombre: el
 * nombre de un archivo puede contener datos personales.
 */
internal fun documentExtension(fileName: String?): String {
    val ext = fileName?.substringAfterLast('.', missingDelimiterValue = "")?.lowercase().orEmpty()
    return if (ext.isNotEmpty() && ext.length <= 8 && ext.all { it.isLetterOrDigit() }) ext else "none"
}
