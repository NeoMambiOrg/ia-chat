// SPDX-License-Identifier: Apache-2.0
// Copyright 2025-2026 Neo Mambi, LLC

package com.neomambi.iachat.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.neomambi.iachat.app.rememberAudioFilePicker
import com.neomambi.iachat.app.rememberAudioPermissionLauncher
import com.neomambi.iachat.app.rememberCameraPicker
import com.neomambi.iachat.app.rememberClipboardCopier
import com.neomambi.iachat.app.rememberDocumentFilePicker
import com.neomambi.iachat.app.rememberImagePicker
import com.neomambi.iachat.ui.common.AudioPlayer
import androidx.compose.foundation.Image
import org.jetbrains.compose.resources.painterResource
import neomambiiachat.composeapp.generated.resources.Res
import neomambiiachat.composeapp.generated.resources.neo_mambi_report_logo_ia_chat
import com.neomambi.iachat.domain.model.AttachmentType
import com.neomambi.iachat.domain.model.ChatMessage
import com.neomambi.iachat.domain.model.MediaAttachment
import com.neomambi.iachat.domain.model.MessageRole
import com.neomambi.freedom.offlineai.model.ModelInfo
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.Icon
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import com.neomambi.iachat.app.adaptive.LocalWindowLayout
import com.neomambi.iachat.app.rememberSpeechPermissionLauncher
import com.neomambi.iachat.domain.speech.DictationState
import com.neomambi.iachat.domain.speech.SpeechRecognizer
import com.neomambi.iachat.domain.speech.SpeechSynthesizer
import com.neomambi.iachat.domain.speech.toggle
import com.neomambi.iachat.ui.design.AppSection
import com.neomambi.iachat.ui.design.ChatColumnWidth
import com.neomambi.iachat.ui.design.LocalRailMode
import com.neomambi.iachat.ui.design.NmIconButton
import com.neomambi.iachat.ui.design.centeredContent
import com.neomambi.iachat.ui.design.hairlineColor
import com.neomambi.iachat.ui.icons.Activity
import com.neomambi.iachat.ui.icons.Check
import com.neomambi.iachat.ui.icons.ChevronLeft
import com.neomambi.iachat.ui.icons.ChevronRight
import com.neomambi.iachat.ui.icons.Copy
import com.neomambi.iachat.ui.icons.File
import com.neomambi.iachat.ui.icons.Flag
import com.neomambi.iachat.ui.icons.IconTile
import com.neomambi.iachat.ui.icons.IconTone
import com.neomambi.iachat.ui.icons.NmIcons
import com.neomambi.iachat.ui.icons.Pdf
import com.neomambi.iachat.ui.icons.Refresh
import com.neomambi.iachat.ui.icons.Stop
import com.neomambi.iachat.ui.icons.Volume
import org.koin.compose.koinInject
import com.neomambi.iachat.app.DemoHooks
import com.neomambi.iachat.app.demoReadFile
import kotlinx.coroutines.flow.first

@Composable
fun ChatScreen(
    onOpenSettings: () -> Unit = {},
    onOpenModels: () -> Unit = {},
    onOpenCatalog: () -> Unit = {},
    viewModel: ChatViewModel = koinViewModel(),
) {
    com.neomambi.iachat.domain.analytics.TrackScreen(screenName = "chat", screenClass = "ChatScreen")
    val state by viewModel.state.collectAsState()
    val metrics by viewModel.liveMetrics.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var pendingDelete by remember { mutableStateOf<com.neomambi.iachat.domain.model.Conversation?>(null) }
    var unsupportedAlert by remember { mutableStateOf<String?>(null) }
    var confirmNewConversation by remember { mutableStateOf(false) }
    var documentTarget by remember { mutableStateOf<MediaAttachment?>(null) }
    var input by rememberSaveable { mutableStateOf("") }

    // Voz: leer respuestas en voz alta y dictar en la caja de texto, en el dispositivo.
    val speech: SpeechSynthesizer = koinInject()
    val recognizer: SpeechRecognizer = koinInject()
    val speakingId by speech.speakingId.collectAsState()
    val dictationState by recognizer.state.collectAsState()
    val requestSpeechPermission = rememberSpeechPermissionLauncher { granted ->
        if (granted) recognizer.start()
        else unsupportedAlert = "Para dictar, permite el micrófono y el reconocimiento de voz en los ajustes del sistema."
    }
    LaunchedEffect(dictationState) {
        val result = dictationState as? DictationState.Result ?: return@LaunchedEffect
        if (result.text.isNotBlank()) {
            input = listOf(input.trimEnd(), result.text.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        }
        recognizer.consumeResult()
    }
    LaunchedEffect(dictationState) {
        (dictationState as? DictationState.Error)?.let {
            unsupportedAlert = it.message
            recognizer.cancel()
        }
    }
    // Al salir del chat se calla la voz y se corta el dictado.
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            speech.stop()
            recognizer.cancel()
        }
    }

    // Ganchos de depuración para pruebas y capturas (ver DemoHooks): elige el modelo, espera a
    // que cargue, adjunta y envía un mensaje real al modelo.
    var demoDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.models.size) {
        if (!DemoHooks.enabled || demoDone) return@LaunchedEffect
        if (DemoHooks.drawer) {
            demoDone = true
            drawerState.open()
        }
        val wanted = DemoHooks.model ?: return@LaunchedEffect
        val target = state.models.firstOrNull {
            wanted == "auto" || it.id.contains(wanted, ignoreCase = true) || it.name.contains(wanted, ignoreCase = true)
        } ?: return@LaunchedEffect
        demoDone = true
        DemoHooks.metrics?.let(viewModel::setShowLiveMetrics)
        if (state.activeModel?.id != target.id) viewModel.setActiveModel(target.id)
        viewModel.state.first { it.activeModel?.id == target.id && !it.isPreparing }
        DemoHooks.imagePath?.let { path ->
            demoReadFile(path)?.let { bytes ->
                viewModel.queueImage(bytes)
                viewModel.state.first { it.pendingAttachments.isNotEmpty() }
            }
        }
        DemoHooks.documentPath?.let { path ->
            demoReadFile(path)?.let { bytes ->
                val name = path.substringAfterLast('/')
                viewModel.queueDocument(bytes, name, if (name.endsWith(".pdf", true)) "application/pdf" else "text/plain")
                viewModel.state.first { it.pendingAttachments.isNotEmpty() && !it.isIndexingDocument }
            }
        }
        val prompt = DemoHooks.prompt
        if (prompt != null) {
            if (DemoHooks.send) viewModel.send(prompt) else input = prompt
        }
    }

    // La memoria se lee una vez por segundo sólo mientras la barra de métricas se ve.
    LaunchedEffect(state.showLiveMetrics) {
        while (state.showLiveMetrics) {
            viewModel.refreshMemoryMetrics()
            kotlinx.coroutines.delay(1_000)
        }
    }

    val reportingId = state.reportingMessageId
    if (reportingId != null) {
        ReportMessageDialog(
            onDismiss = viewModel::closeReportSheet,
            onSubmit = { category, reason, contact ->
                viewModel.submitReport(reportingId, category, reason, contact)
            },
        )
    }

    if (confirmNewConversation) {
        AlertDialog(
            onDismissRequest = { confirmNewConversation = false },
            title = { Text("Nueva conversación") },
            text = {
                Text(
                    "¿Quieres iniciar una nueva conversación? La actual se mantendrá guardada en la lista de conversaciones.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmNewConversation = false
                    viewModel.newConversation()
                }) { Text("Crear", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmNewConversation = false }) { Text("Cancelar") }
            },
        )
    }

    val alertMessage = unsupportedAlert
    if (alertMessage != null) {
        AlertDialog(
            onDismissRequest = { unsupportedAlert = null },
            title = { Text("No disponible") },
            text = { Text(alertMessage) },
            confirmButton = {
                TextButton(onClick = { unsupportedAlert = null }) { Text("Entendido") }
            },
        )
    }

    val deleting = pendingDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar conversación") },
            text = {
                Text(
                    "¿Eliminar la conversación \"${deleting.title.ifBlank { "Sin título" }}\"? Esta acción no se puede deshacer.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteConversation(deleting.id)
                    pendingDelete = null
                }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            },
        )
    }

    documentTarget?.let { doc: MediaAttachment ->
        DocumentViewerDialog(
            attachment = doc,
            load = { viewModel.readDocumentText(doc) },
            onDismiss = { documentTarget = null },
        )
    }

    val pickFromGallery = rememberImagePicker { bytes -> viewModel.queueImage(bytes) }
    val pickFromCamera = rememberCameraPicker { bytes -> viewModel.queueImage(bytes) }
    val pickAudioFile = rememberAudioFilePicker { bytes, name, mime ->
        viewModel.queueAudioFile(bytes, name, mime)
    }
    val pickDocument = rememberDocumentFilePicker { bytes, name, mime ->
        viewModel.queueDocument(bytes, name, mime)
    }
    val requestMicPermission = rememberAudioPermissionLauncher { granted ->
        if (granted) viewModel.startAudioRecording()
    }

    // SAF "save to file" wiring. We can't launch the system picker from the
    // ViewModel (composition required), so we hold the prepared export here
    // and trigger the picker via [launchSavePicker]. When the user picks a
    // URI, the callback streams the zip bytes into it through the VM.
    var pendingExport by remember {
        mutableStateOf<com.neomambi.iachat.domain.share.ExportPackage?>(null)
    }
    val launchSavePicker = com.neomambi.iachat.app.rememberIacnmSavePicker { destinationUri ->
        val pkg = pendingExport
        pendingExport = null
        if (pkg != null) viewModel.saveConversationToUri(pkg, destinationUri)
    }
    val saveToFile: (com.neomambi.iachat.domain.model.Conversation) -> Unit = { conv ->
        coroutineScope.launch {
            val pkg = viewModel.buildConversationExport(conv.id)
            if (pkg != null) {
                pendingExport = pkg
                val safeName = conv.title
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    .trim()
                    .ifBlank { "conversacion" }
                    .take(80)
                launchSavePicker("$safeName.iacnm")
            }
        }
    }

    // Tracks "we just initiated a model switch from the picker". When this
    // is non-null we suppress the global LoadingOverlay (the picker shows
    // its own loading body inline) and auto-close once isPreparing flips
    // back to false.
    var modelPickerOpen by remember { mutableStateOf(false) }
    var loadingTargetId by remember { mutableStateOf<String?>(null) }
    // Single entry point for every "pick a model" affordance (empty state,
    // disabled input pill, top-bar chip). On a fresh install there are no
    // models on disk yet, so the only useful destination is the catalog.
    val requestModel: () -> Unit = {
        if (state.models.isEmpty()) onOpenCatalog() else modelPickerOpen = true
    }
    LaunchedEffect(state.isPreparing, loadingTargetId) {
        if (loadingTargetId != null && !state.isPreparing) {
            modelPickerOpen = false
            loadingTargetId = null
        }
    }
    if (modelPickerOpen) {
        ModelPickerDialog(
            models = state.models,
            activeModel = state.activeModel,
            isLoading = state.isPreparing,
            loadingTargetId = loadingTargetId,
            onSelect = { id ->
                if (id == state.activeModel?.id) {
                    modelPickerOpen = false
                } else {
                    loadingTargetId = id
                    viewModel.setActiveModel(id)
                }
            },
            onCancelLoading = {
                viewModel.cancelModelLoading()
                loadingTargetId = null
                modelPickerOpen = false
            },
            onDownloadModel = {
                modelPickerOpen = false
                onOpenCatalog()
            },
            onDismiss = {
                if (loadingTargetId == null) modelPickerOpen = false
            },
        )
    }

    val openSection: (AppSection) -> Unit = { section ->
        coroutineScope.launch { drawerState.close() }
        when (section) {
            AppSection.Models -> onOpenModels()
            AppSection.Catalog -> onOpenCatalog()
            AppSection.Settings -> onOpenSettings()
            AppSection.Chat -> Unit
        }
    }

    // Panel fijo de conversaciones a partir de ~700 dp de ancho; con un plegable a medio abrir
    // y la bisagra vertical, el panel ocupa la mitad izquierda y el chat la derecha.
    val window = LocalWindowLayout.current
    val railOffset = if (LocalRailMode.current) RailTotalWidth else 0.dp
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val hinge = window.hinge?.takeIf { it.isVertical && it.isSeparating }
        val hingeLeft = hinge?.let { it.left - railOffset }
        val split: Pair<Dp, Dp>? = when {
            hingeLeft != null && hingeLeft > 220.dp && hingeLeft < maxWidth - 280.dp ->
                hingeLeft to (hinge.right - hinge.left)
            maxWidth >= 700.dp -> (if (maxWidth >= 1100.dp) 320.dp else 288.dp) to 0.dp
            else -> null
        }

        val panel: @Composable (showSections: Boolean) -> Unit = { showSections ->
            ConversationPanel(
                conversations = state.conversations,
                activeId = state.activeConversation?.id,
                showSections = showSections,
                onSelect = { id ->
                    viewModel.selectConversation(id)
                    coroutineScope.launch { drawerState.close() }
                },
                onNew = {
                    viewModel.newConversation()
                    coroutineScope.launch { drawerState.close() }
                },
                onRequestDelete = { conv -> pendingDelete = conv },
                onShare = { conv -> viewModel.shareConversation(conv.id) },
                onSaveToFile = saveToFile,
                onOpenSection = openSection,
            )
        }

        val chat: @Composable (showMenu: Boolean) -> Unit = { showMenu ->
            ChatPane(
                state = state,
                metrics = metrics,
                input = input,
                onInputChange = { input = it },
                showMenu = showMenu,
                onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                onRequestModel = requestModel,
                onConfirmNewConversation = { confirmNewConversation = true },
                onUnsupported = { unsupportedAlert = it },
                onOpenDocument = { documentTarget = it },
                speakingId = speakingId,
                onSpeak = { msg ->
                    if (!speech.isAvailable) {
                        unsupportedAlert = "Este dispositivo no tiene una voz instalada para leer en español."
                    } else {
                        speech.toggle(msg.id, msg.content)
                    }
                },
                dictation = when (val d = dictationState) {
                    is DictationState.Listening -> DictationUi(listening = true, partial = d.partialText, level = d.level)
                    else -> DictationUi(listening = false)
                },
                onToggleDictation = if (!recognizer.isAvailable) null else {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (dictationState is DictationState.Listening) recognizer.stop() else requestSpeechPermission()
                    }
                },
                onPickFromGallery = pickFromGallery,
                onPickFromCamera = pickFromCamera,
                onPickAudioFile = pickAudioFile,
                onPickDocument = pickDocument,
                onRecordAudio = requestMicPermission,
                viewModel = viewModel,
            )
        }

        if (split != null) {
            Row(Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.width(split.first).fillMaxHeight(),
                ) {
                    Row {
                        Box(Modifier.weight(1f)) { panel(false) }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(hairlineColor()))
                    }
                }
                if (split.second > 0.dp) Spacer(Modifier.width(split.second))
                Box(Modifier.weight(1f).fillMaxHeight()) { chat(false) }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        drawerContentColor = MaterialTheme.colorScheme.onSurface,
                        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                        windowInsets = WindowInsets.statusBars,
                        modifier = Modifier.width(300.dp),
                    ) { panel(true) }
                },
            ) { chat(true) }
        }

        if (state.isPreparing && !modelPickerOpen && !state.isGenerating) {
            // The full-screen overlay is for "real" model loads (cold start
            // from the picker or from selecting a conversation). It should NOT
            // appear during send / regenerate flows.
            LoadingOverlay(
                modelName = state.activeModel?.name?.stripFileExtension() ?: "modelo",
                onCancel = viewModel::cancelModelLoading,
            )
        }
    }
}

/** Ancho que ocupa el riel lateral (con su loma) a la izquierda del chat. */
private val RailTotalWidth = 98.dp

@Composable
private fun ChatPane(
    state: ChatUiState,
    metrics: LiveMetrics,
    input: String,
    onInputChange: (String) -> Unit,
    showMenu: Boolean,
    onOpenDrawer: () -> Unit,
    onRequestModel: () -> Unit,
    onConfirmNewConversation: () -> Unit,
    onUnsupported: (String) -> Unit,
    onOpenDocument: (MediaAttachment) -> Unit,
    speakingId: String?,
    onSpeak: (ChatMessage) -> Unit,
    dictation: DictationUi,
    onToggleDictation: (() -> Unit)?,
    onPickFromGallery: () -> Unit,
    onPickFromCamera: () -> Unit,
    onPickAudioFile: () -> Unit,
    onPickDocument: () -> Unit,
    onRecordAudio: () -> Unit,
    viewModel: ChatViewModel,
) {
    // Share shows up only once the conversation has real content — at least
    // one user message AND one finished assistant message.
    val canShare = remember(state.messages) {
        val hasUser = state.messages.any { it.role == MessageRole.USER && it.content.isNotBlank() }
        val hasAssistant = state.messages.any { it.role == MessageRole.ASSISTANT && !it.isPartial && it.content.isNotBlank() }
        hasUser && hasAssistant
    }

    // Menú «+»: abre con un resorte suave (rebote leve) y cierra más seco, como «Más» en Neo Mambí.
    var menuOpen by remember { mutableStateOf(false) }
    val menuProgress = remember { Animatable(0f) }
    LaunchedEffect(menuOpen) {
        if (menuOpen) menuProgress.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 380f))
        else menuProgress.animateTo(0f, tween(170, easing = FastOutSlowInEasing))
    }
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var plusAnchor by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(state.activeModel?.id) {
        if (DemoHooks.attachMenu && state.activeModel != null) {
            kotlinx.coroutines.delay(600)
            menuOpen = true
        }
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { root = it }) {
        Column(Modifier.fillMaxSize()) {
            ChatTopBar(
                title = state.activeConversation?.title ?: "Nueva conversación",
                activeModel = state.activeModel,
                isLoadingModel = state.isPreparing,
                showMenu = showMenu,
                showNewConversation = state.messages.isNotEmpty(),
                showShare = canShare,
                metricsOn = state.showLiveMetrics,
                showMetricsHint = state.showLiveMetricsHint,
                onOpenModelPicker = onRequestModel,
                onOpenDrawer = onOpenDrawer,
                onNewConversation = onConfirmNewConversation,
                onShare = { state.activeConversation?.id?.let(viewModel::shareConversation) },
                onToggleMetrics = { viewModel.setShowLiveMetrics(!state.showLiveMetrics) },
                onDismissMetricsHint = viewModel::dismissLiveMetricsHint,
            )
            LiveMetricsBar(metrics, visible = state.showLiveMetrics && state.activeModel != null)
            if (state.isIndexingDocument) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Preparando el documento para que el modelo lo consulte…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (state.engineLoadFailed) {
                    ModelLoadErrorPanel(
                        message = state.errorMessage,
                        onRetry = viewModel::retryActiveModelLoad,
                        onPickModel = onRequestModel,
                    )
                } else {
                    MessageList(
                        messages = state.messages,
                        streamingText = state.streamingText,
                        streamingThinking = state.streamingThinking,
                        streamingMessageId = state.streamingMessageId,
                        isGenerating = state.isGenerating,
                        activeModel = state.activeModel,
                        pendingAssistantStatus = state.pendingAssistantStatus,
                        compactedAfter = state.compactedAfter,
                        onRegenerate = viewModel::regenerate,
                        onSelectVariant = viewModel::selectVariant,
                        onReport = viewModel::openReportSheet,
                        speakingId = speakingId,
                        onSpeak = onSpeak,
                        onOpenDocument = onOpenDocument,
                        hasModels = state.models.isNotEmpty(),
                        onRequestModel = onRequestModel,
                        onSuggestion = { prompt -> viewModel.send(prompt) },
                    )
                }
            }
            if (state.errorMessage != null && !state.engineLoadFailed) {
                ErrorBanner(message = state.errorMessage!!, onClose = viewModel::clearError)
            }
            if (state.reportFlash != null) {
                ReportFlashBanner(
                    message = state.reportFlash!!,
                    onClose = viewModel::clearReportFlash,
                )
            }
            AnimatedVisibility(
                visible = state.contextNearlyFull && !state.isGenerating,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                ContextLimitBanner(
                    onCompress = viewModel::compactContextNow,
                    onNewChat = viewModel::startNewChatFromContextLimit,
                    onDismiss = viewModel::dismissContextLimit,
                )
            }
            ChatComposer(
                text = input,
                onTextChange = onInputChange,
                pendingAttachments = state.pendingAttachments,
                onRemoveAttachment = viewModel::removeAttachment,
                isGenerating = state.isGenerating,
                isRecordingAudio = state.isRecordingAudio,
                activeModel = state.activeModel,
                menuOpen = menuOpen,
                menuProgress = menuProgress.value,
                onToggleMenu = { menuOpen = !menuOpen },
                onPlusAnchor = { c ->
                    val r = root ?: return@ChatComposer
                    if (c.isAttached && r.isAttached) {
                        plusAnchor = r.localPositionOf(c, Offset(c.size.width / 2f, c.size.height / 2f))
                    }
                },
                onSend = viewModel::send,
                onStop = viewModel::stop,
                onStopAudio = viewModel::stopAudioRecording,
                onRequestModel = onRequestModel,
                dictation = dictation,
                onToggleDictation = onToggleDictation,
            )
        }
        BackHandlerCompat(enabled = menuOpen) { menuOpen = false }
        AttachMenuOverlay(
            options = attachOptions(
                activeModel = state.activeModel,
                onPickFromGallery = onPickFromGallery,
                onPickFromCamera = onPickFromCamera,
                onRecordAudio = onRecordAudio,
                onPickAudioFile = onPickAudioFile,
                onPickDocument = onPickDocument,
                onUnsupported = onUnsupported,
            ),
            anchor = plusAnchor,
            progress = menuProgress.value,
            onDismiss = { menuOpen = false },
        )
    }
}

@Composable
private fun LoadingOverlay(
    modelName: String,
    onCancel: () -> Unit,
) {
    // Simulated asymptotic progress: never quite reaches 1.0 while the engine
    // is still loading. The native init has no progress callback, so this
    // gives the user visible motion while we wait. Tau (~14s) is tuned to
    // typical 2-3B local-model loads — large enough that the bar doesn't
    // saturate too quickly, small enough that it moves noticeably.
    var progress by remember { mutableFloatStateOf(0f) }
    var cancelRequested by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val tauMs = 14_000.0
        var startMs = -1L
        while (true) {
            withFrameMillis { nowMs ->
                if (startMs < 0L) startMs = nowMs
                val elapsed = (nowMs - startMs).toDouble()
                // 1 - exp(-t/tau): smooth approach. Cap to 0.95 so the bar
                // never hits 100% unless the engine actually finishes (at
                // which point isPreparing flips and the overlay vanishes).
                val raw = (1.0 - kotlin.math.exp(-elapsed / tauMs)).toFloat()
                progress = raw.coerceIn(0f, 0.95f)
            }
        }
    }
    val pct = (progress * 100f).toInt()

    val gradient = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
        ),
    )

    // Full-screen scrim that blocks underlying touches.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
            .clickable(
                enabled = true,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = { /* consume taps — chat is blocked */ },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 280.dp, max = 360.dp)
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
                Text(
                    text = if (cancelRequested) "Cancelando…" else "Cargando modelo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = modelName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(18.dp))
                // Big percentage number with brand gradient on the fill bar.
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(12.dp))
                // Custom progress track to apply the brand gradient.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = progress.coerceAtLeast(0.01f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(gradient),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (cancelRequested) "Liberando recursos cuando la inicialización nativa termine…"
                    else "Esto puede tardar unos segundos según el tamaño del modelo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
                OutlinedButton(
                    onClick = {
                        if (!cancelRequested) {
                            cancelRequested = true
                            onCancel()
                        }
                    },
                    enabled = !cancelRequested,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (cancelRequested) "Cancelando…" else "Cancelar",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Modal dialog used to switch the active inference model. Three reasons it's a
 * dialog rather than the previous DropdownMenu:
 *  - More room to surface per-model metadata (backend, context size, etc).
 *  - Lets us render the loading state right inside the picker, so the user
 *    doesn't lose the surface they just tapped while the model spins up.
 *  - Easier to dismiss precisely: tap outside (when idle) closes, but during
 *    load we route exit through an explicit Cancel button.
 */
@Composable
private fun ModelPickerDialog(
    models: List<ModelInfo>,
    activeModel: ModelInfo?,
    isLoading: Boolean,
    loadingTargetId: String?,
    onSelect: (String) -> Unit,
    onCancelLoading: () -> Unit,
    onDownloadModel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val loadingTarget = models.firstOrNull { it.id == loadingTargetId }
    val pickerLoading = isLoading && loadingTargetId != null
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = !pickerLoading,
            dismissOnClickOutside = !pickerLoading,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 420.dp)
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Text(
                    if (pickerLoading) "Cargando modelo" else "Seleccionar modelo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                if (pickerLoading) {
                    Text(
                        loadingTarget?.name?.stripFileExtension() ?: "modelo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    PickerInlineLoader()
                    Spacer(Modifier.height(20.dp))
                    OutlinedButton(
                        onClick = onCancelLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                } else if (models.isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Todavía no tienes modelos. Descarga uno del catálogo para empezar a conversar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onDownloadModel,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Descargar un modelo", fontWeight = FontWeight.SemiBold) }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cerrar") }
                    }
                } else {
                    Text(
                        "${models.size} modelo${if (models.size == 1) "" else "s"} disponible${if (models.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(models, key = { it.id }) { model ->
                            ModelPickerItem(
                                model = model,
                                isActive = model.id == activeModel?.id,
                                onClick = { onSelect(model.id) },
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cerrar") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelPickerItem(
    model: ModelInfo,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (isActive) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainer
    val accent = if (isActive) MaterialTheme.colorScheme.primary
    else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                model.name.stripFileExtension(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                "${model.maxNumTokens} tokens • ${model.backend}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isActive) {
            Text(
                "✓",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Inline progress used inside the picker. Mirrors the simulated asymptotic
 * curve from [LoadingOverlay] so users see the same kind of motion regardless
 * of where the load fires from. Tuned slightly shorter (~12s) because picks
 * usually happen against models we don't have warm yet — keeping the bar
 * moving avoids the "is it stuck?" feeling.
 */
@Composable
private fun PickerInlineLoader() {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val tauMs = 12_000.0
        var startMs = -1L
        while (true) {
            withFrameMillis { nowMs ->
                if (startMs < 0L) startMs = nowMs
                val elapsed = (nowMs - startMs).toDouble()
                val raw = (1.0 - kotlin.math.exp(-elapsed / tauMs)).toFloat()
                progress = raw.coerceIn(0f, 0.95f)
            }
        }
    }
    val pct = (progress * 100f).toInt()
    val gradient = Brush.linearGradient(
        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$pct%",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = progress.coerceAtLeast(0.01f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(gradient),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Cargando el modelo en memoria…",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MessageList(
    messages: List<ChatMessage>,
    streamingText: String,
    streamingThinking: String,
    streamingMessageId: String?,
    isGenerating: Boolean,
    activeModel: ModelInfo?,
    pendingAssistantStatus: String?,
    compactedAfter: Set<String>,
    onRegenerate: (messageId: String) -> Unit,
    onSelectVariant: (messageId: String, delta: Int) -> Unit,
    onReport: (messageId: String) -> Unit,
    speakingId: String?,
    onSpeak: (ChatMessage) -> Unit,
    onOpenDocument: (MediaAttachment) -> Unit,
    hasModels: Boolean,
    onRequestModel: () -> Unit,
    onSuggestion: (String) -> Unit,
) {
    val clipboardCopy = rememberClipboardCopier()
    val lastAssistantId = remember(messages) {
        messages.lastOrNull { it.role == MessageRole.ASSISTANT && !it.isPartial }?.id
    }
    val listState = rememberLazyListState()

    // The user is "at the bottom" if the last visible item is the last item in the
    // list and no significant offset is left. We use this to decide whether to
    // auto-follow the streaming text.
    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            if (total == 0) return@derivedStateOf true
            val lastVisible = info.visibleItemsInfo.lastOrNull()
            lastVisible != null && lastVisible.index >= total - 1 &&
                lastVisible.offset + lastVisible.size <= info.viewportEndOffset + 32
        }
    }

    // Auto-follow only on *growth* events: new messages appended, or the
    // streaming text getting longer. Shrink/reset events (regenerate clearing
    // the bubble, switching to a shorter variant, end-of-stream wiping
    // streamingText) leave the user where they are — LazyColumn natively
    // keeps the firstVisibleItem anchored, so the chat doesn't jump.
    var previousMessageCount by rememberSaveable { mutableStateOf(0) }
    var previousStreamLength by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(messages.size, streamingText.length) {
        val sizeGrew = messages.size > previousMessageCount
        val streamGrew = streamingText.length > previousStreamLength
        previousMessageCount = messages.size
        previousStreamLength = streamingText.length
        if (messages.isEmpty()) return@LaunchedEffect
        if (!sizeGrew && !streamGrew) return@LaunchedEffect
        if (isAtBottom) {
            // scrollOffset = MAX_VALUE keeps the BOTTOM of the growing message in view
            // (otherwise scrollToItem aligns the item's top to the viewport).
            listState.scrollToItem(messages.lastIndex, scrollOffset = Int.MAX_VALUE)
        }
    }

    // When an action rewrites the content of an existing bubble (variant
    // navigation ‹/›, Repetir wiping the bubble), LazyColumn would otherwise
    // auto-scroll to fill empty space at the bottom — pulling older messages
    // into view. We snapshot the scroll position right before triggering the
    // action and restore it after the recompose to keep the user fixed.
    var pendingRestore by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(messages) {
        val restore = pendingRestore ?: return@LaunchedEffect
        pendingRestore = null
        listState.scrollToItem(restore.first, restore.second)
    }
    val captureScroll: () -> Unit = {
        pendingRestore = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
    }

    // Long-pressing an assistant bubble opens a stats inspector. The selected
    // message lives here in the list so the dialog can be shown on top of the
    // whole chat surface, not just inside one bubble.
    var statsTarget by remember { mutableStateOf<ChatMessage?>(null) }
    val targetForDialog = statsTarget
    if (targetForDialog != null) {
        MessageStatsDialog(
            message = targetForDialog,
            onDismiss = { statsTarget = null },
        )
    }

    // Tapping an image attachment swaps to a fullscreen viewer (own Dialog
    // window so it overlays the whole app, not just the message list).
    var imageViewerTarget by remember { mutableStateOf<MediaAttachment?>(null) }
    val viewerTarget = imageViewerTarget
    if (viewerTarget != null) {
        FullscreenImageViewer(
            attachment = viewerTarget,
            onClose = { imageViewerTarget = null },
        )
    }

    // Tapping "Debug" on a finished assistant message opens a modal that
    // breaks down exactly what the model received to produce that answer:
    // SYSTEM prompt, prior HISTORY turns, and the USER turn (with the
    // repeat-template substitutions already applied for Regenerar).
    var debugTarget by remember { mutableStateOf<ChatMessage?>(null) }
    val debugForDialog = debugTarget
    if (debugForDialog != null) {
        PromptDebugDialog(
            message = debugForDialog,
            onDismiss = { debugTarget = null },
        )
    }

    if (messages.isEmpty() && !isGenerating) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            ChatWelcome(
                activeModel = activeModel,
                hasModels = hasModels,
                columns = if (maxWidth >= 640.dp) 4 else 2,
                suggestions = chatSuggestions(activeModel),
                onSuggestion = { onSuggestion(it.prompt) },
                onRequestModel = onRequestModel,
            )
        }
    } else BoxWithConstraints(Modifier.fillMaxSize()) {
        // Las burbujas ocupan como mucho el 82 % de la columna (560 dp en tablet).
        val bubbleMax = (maxWidth.coerceAtMost(ChatColumnWidth) * 0.82f).coerceAtMost(560.dp)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().centeredContent(ChatColumnWidth).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isStreamingThis = msg.id == streamingMessageId &&
                    msg.role == MessageRole.ASSISTANT && msg.isPartial
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (isStreamingThis) {
                        // While the assistant is preparing (no tokens yet) display the
                        // live status; once tokens arrive the streaming text takes over.
                        val displayContent = when {
                            streamingText.isNotEmpty() -> streamingText
                            msg.content.isNotEmpty() -> msg.content
                            pendingAssistantStatus != null -> pendingAssistantStatus
                            else -> ""
                        }
                        MessageBubble(
                            message = msg.copy(content = displayContent),
                            thinking = streamingThinking.takeIf { it.isNotEmpty() },
                            onLongClick = null,
                            onImageClick = { imageViewerTarget = it },
                            onDocumentClick = onOpenDocument,
                            maxWidth = bubbleMax,
                        )
                    } else {
                        // Only finalized assistant bubbles offer the stats inspector.
                        // User messages and partials get no long-press.
                        val canShowStats = msg.role == MessageRole.ASSISTANT && !msg.isPartial
                        MessageBubble(
                            message = msg,
                            thinking = null,
                            onLongClick = if (canShowStats) {
                                { statsTarget = msg }
                            } else null,
                            onImageClick = { imageViewerTarget = it },
                            onDocumentClick = onOpenDocument,
                            maxWidth = bubbleMax,
                        )
                    }
                    // Action row below finished assistant messages. We render it
                    // for EVERY finalized assistant bubble (not just the last)
                    // because Google Play's generative-AI policy requires that
                    // any AI response be reportable from the chat surface
                    // itself, not just the most recent one. Non-last rows show
                    // only Copy + Report; Regenerate and variant arrows stay
                    // gated on `isLast` to keep their semantics intact.
                    if (msg.role == MessageRole.ASSISTANT && !msg.isPartial) {
                        val isLast = msg.id == lastAssistantId
                        AssistantActionRow(
                            message = msg,
                            isLast = isLast,
                            onCopy = { clipboardCopy(msg.content) },
                            onRegenerate = {
                                captureScroll()
                                onRegenerate(msg.id)
                            },
                            onPrev = {
                                captureScroll()
                                onSelectVariant(msg.id, -1)
                            },
                            onNext = {
                                captureScroll()
                                onSelectVariant(msg.id, +1)
                            },
                            onShowDebug = { debugTarget = msg },
                            onReport = { onReport(msg.id) },
                            speaking = speakingId == msg.id,
                            onSpeak = { onSpeak(msg) },
                            onShowStats = if (msg.stats != null) {
                                { statsTarget = msg }
                            } else null,
                        )
                    }
                    if (msg.id in compactedAfter) CompactionDivider()
                }
            }
            if (isGenerating && messages.lastOrNull()?.role != MessageRole.ASSISTANT) {
                item { TypingIndicator() }
            }
        }
    }
}

/**
 * Inspector for what was sent to the model when this assistant message was
 * produced. Three logical blocks:
 *  - SYSTEM (persistent system instruction set at engine load)
 *  - HISTORIAL (the prior turns primed into the engine before this generation)
 *  - USER (the actual text fed to engine.generate, with repeat-template
 *    substitutions already applied for Regenerar)
 * Title flips between "Prompt enviado" and "Prompt enviado (Regenerar)" so
 * the user knows whether this was a normal send or a regenerate.
 */
@Composable
private fun PromptDebugDialog(message: ChatMessage, onDismiss: () -> Unit) {
    val debug = message.stats?.promptDebug
    val clipboardCopy = rememberClipboardCopier()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (debug?.isRegenerate == true) "Prompt enviado (Regenerar)"
                else "Prompt enviado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            if (debug == null) {
                Text(
                    "No hay snapshot disponible para esta respuesta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                // The dialog body can grow long (system prompt + N history
                // turns + rendered user turn). Scroll it inside a bounded
                // height so the modal doesn't push off-screen on phones.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DebugSection(
                        label = "SYSTEM",
                        body = debug.systemPrompt?.takeIf { it.isNotBlank() }
                            ?: "(sin system prompt)",
                    )
                    if (debug.historyTurns.isEmpty()) {
                        DebugSection(label = "HISTORIAL", body = "(sin historial previo)")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "HISTORIAL (${debug.historyTurns.size} turno${if (debug.historyTurns.size == 1) "" else "s"})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    debug.historyTurns.forEach { turn ->
                                        Column {
                                            Text(
                                                "[${turn.role}]",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (turn.role == "USER")
                                                    MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.tertiary,
                                            )
                                            Text(
                                                turn.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    DebugSection(
                        label = if (debug.isRegenerate) "USER (REGENERATE)" else "USER",
                        body = debug.userTurn,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
            ) { Text("Cerrar") }
        },
        dismissButton = {
            // Copy-all so the user can paste the whole snapshot into a bug
            // report or share it for debugging without retyping.
            if (debug != null) {
                TextButton(
                    onClick = {
                        clipboardCopy(formatDebugForClipboard(debug))
                    },
                ) { Text("Copiar todo") }
            }
        },
    )
}

@Composable
private fun DebugSection(label: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                body,
                modifier = Modifier.padding(10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun formatDebugForClipboard(debug: com.neomambi.iachat.domain.model.MessagePromptDebug): String =
    buildString {
        appendLine("=== SYSTEM ===")
        appendLine(debug.systemPrompt ?: "(empty)")
        appendLine()
        appendLine("=== HISTORIAL (${debug.historyTurns.size} turns) ===")
        debug.historyTurns.forEach { turn ->
            appendLine("[${turn.role}]")
            appendLine(turn.content)
            appendLine()
        }
        appendLine("=== USER ${if (debug.isRegenerate) "(REGENERATE)" else ""} ===")
        appendLine(debug.userTurn)
    }

@Composable
private fun MessageStatsDialog(message: ChatMessage, onDismiss: () -> Unit) {
    val stats = message.stats
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Detalle de la respuesta",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stats == null) {
                    Text(
                        "No hay estadísticas disponibles para esta respuesta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    StatRow("Modelo", stats.modelName ?: stats.modelId ?: "—")
                    if (stats.backend != null) StatRow("Backend", stats.backend)
                    if (stats.firstTokenLatencyMs != null) {
                        StatRow("Primer token (TTFT)", formatMillis(stats.firstTokenLatencyMs))
                    }
                    if (stats.totalDurationMs != null) {
                        StatRow("Duración total", formatMillis(stats.totalDurationMs))
                    }
                    if (stats.tokensGenerated != null) {
                        StatRow("Tokens generados", "~${stats.tokensGenerated}")
                    }
                    if (stats.tokensPerSecond != null) {
                        StatRow("Velocidad", "${stats.tokensPerSecond} tok/s")
                    }
                }
                if (message.attachments.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StatRow("Adjuntos", "${message.attachments.size}")
                }
                if (message.errorMessage != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        message.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun formatMillis(ms: Long): String {
    if (ms < 1000) return "${ms} ms"
    val seconds = ms / 1000.0
    if (seconds < 60) return "${kotlin.math.round(seconds * 10) / 10} s"
    val minutes = (seconds / 60).toInt()
    val remSeconds = (seconds - minutes * 60).toInt()
    return "${minutes}m ${remSeconds}s"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    thinking: String?,
    onLongClick: (() -> Unit)? = null,
    onImageClick: ((MediaAttachment) -> Unit)? = null,
    onDocumentClick: ((MediaAttachment) -> Unit)? = null,
    maxWidth: Dp = 320.dp,
) {
    val isUser = message.role == MessageRole.USER
    val onContainer = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val userGradient = Brush.linearGradient(
        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
    )
    val assistantContainer = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isUser) 18.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 18.dp,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isUser) {
            // Circular avatar with the app logo so the user can tell
            // visually that the response is coming from Neo Mambí.
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(Res.drawable.neo_mambi_report_logo_ia_chat),
                    contentDescription = "Neo Mambí IA Chat",
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape),
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        val bubbleModifier = Modifier
            .padding(vertical = 2.dp)
            .widthIn(max = maxWidth)
            .shadow(elevation = if (isUser) 4.dp else 0.dp, shape = shape, clip = false)
            .clip(shape)
            .then(
                if (isUser) Modifier.background(userGradient)
                else Modifier
                    .background(assistantContainer)
                    .border(1.dp, outline, shape),
            )
            .then(
                if (onLongClick != null) Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = onLongClick,
                ) else Modifier,
            )
        Box(modifier = bubbleModifier) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.attachments.isNotEmpty()) {
                    MessageAttachments(message.attachments, onImageClick = onImageClick, onDocumentClick = onDocumentClick)
                    if (message.content.isNotEmpty()) Spacer(Modifier.height(8.dp))
                }
                if (message.content.isNotEmpty()) {
                    // Plain text while the assistant is still typing (avoid the markdown
                    // re-parse flicker on every token), then upgrade to Markdown once the
                    // message is finalized.
                    val renderAsMarkdown = !isUser && !message.isPartial
                    if (renderAsMarkdown) {
                        Markdown(
                            content = message.content,
                            colors = markdownColor(
                                text = onContainer,
                                codeBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                                inlineCodeBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                                dividerColor = MaterialTheme.colorScheme.outline,
                            ),
                            typography = markdownTypography(
                                h1 = MaterialTheme.typography.titleLarge,
                                h2 = MaterialTheme.typography.titleMedium,
                                h3 = MaterialTheme.typography.titleSmall,
                                h4 = MaterialTheme.typography.bodyLarge,
                                h5 = MaterialTheme.typography.bodyMedium,
                                h6 = MaterialTheme.typography.bodySmall,
                                text = MaterialTheme.typography.bodyMedium,
                                code = MaterialTheme.typography.bodySmall,
                                inlineCode = MaterialTheme.typography.bodyMedium,
                                quote = MaterialTheme.typography.bodyMedium,
                                paragraph = MaterialTheme.typography.bodyMedium,
                                ordered = MaterialTheme.typography.bodyMedium,
                                bullet = MaterialTheme.typography.bodyMedium,
                                list = MaterialTheme.typography.bodyMedium,
                            ),
                        )
                    } else {
                        Text(
                            text = message.content,
                            color = onContainer,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (!isUser &&
                    message.isPartial &&
                    message.content.isEmpty() &&
                    message.errorMessage == null &&
                    thinking == null
                ) {
                    // Pre-first-token state: the assistant bubble exists but no
                    // text has streamed in yet. Animated dots reassure the user
                    // that the model is working rather than stuck.
                    TypingDots(color = MaterialTheme.colorScheme.primary)
                }
                if (message.errorMessage != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        message.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (thinking != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "Pensando…",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            // While streaming, "thinking" updates token-by-token so we keep
                            // it as plain Text to avoid markdown re-parse flicker.
                            Text(thinking, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageAttachments(
    attachments: List<MediaAttachment>,
    onImageClick: ((MediaAttachment) -> Unit)? = null,
    onDocumentClick: ((MediaAttachment) -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        attachments.forEach { att ->
            when (att.type) {
                AttachmentType.IMAGE -> ImagePreview(att, onClick = onImageClick)
                AttachmentType.AUDIO -> AudioAttachmentCard(att)
                AttachmentType.DOCUMENT -> DocumentAttachmentCard(att, onClick = onDocumentClick?.let { cb -> { cb(att) } })
            }
        }
    }
}

@Composable
private fun ImagePreview(
    att: MediaAttachment,
    onClick: ((MediaAttachment) -> Unit)? = null,
) {
    val tap = onClick
    AsyncImage(
        model = att.path,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .widthIn(max = 280.dp)
            .heightIn(max = 240.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                if (tap != null) Modifier.clickable { tap(att) } else Modifier,
            ),
    )
}

/**
 * Full-screen image viewer with pinch-to-zoom + double-tap zoom. Rendered in
 * its own Dialog window so it sits above the whole app (top bar + input bar
 * + drawer scrim all included). Tap anywhere to close, or use the X.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullscreenImageViewer(
    attachment: MediaAttachment,
    onClose: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offsetX by remember { mutableFloatStateOf(0f) }
        var offsetY by remember { mutableFloatStateOf(0f) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                // Tap-to-close on the scrim. Long-press / scale gestures on
                // the image itself bubble up to the transform handler below.
                .combinedClickable(
                    onClick = {
                        // Reset zoom on a quick tap when zoomed in; otherwise close.
                        if (scale > 1.05f) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            onClose()
                        }
                    },
                    onDoubleClick = {
                        // Double-tap zoom toggle.
                        if (scale > 1.05f) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            scale = 2.5f
                        }
                    },
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = attachment.path,
                contentDescription = attachment.displayName ?: "Imagen",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            // Only allow panning when zoomed in past 1x.
                            if (scale > 1.05f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY,
                    ),
            )
            // Top bar: file name + close button. Sits over the scrim so it's
            // visible even when the image is zoomed beyond the viewport.
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    attachment.displayName ?: attachment.path.substringAfterLast('/'),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                IconButton(onClick = onClose) {
                    Text(
                        "✕",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioAttachmentCard(att: MediaAttachment) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.widthIn(max = 280.dp),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = att.displayName?.takeIf { it.isNotBlank() } ?: "Audio",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
            AudioPlayer(
                path = att.path,
                durationMs = att.durationMs,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DocumentAttachmentCard(att: MediaAttachment, onClick: (() -> Unit)? = null) {
    val isPdf = att.mime.contains("pdf", ignoreCase = true) ||
        (att.displayName ?: att.path).endsWith(".pdf", ignoreCase = true)
    Row(
        modifier = Modifier
            .widthIn(min = 200.dp, max = 300.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconTile(if (isPdf) NmIcons.Pdf else NmIcons.File, if (isPdf) IconTone.Red else IconTone.Teal, size = 38.dp, iconSize = 20.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = att.displayName ?: att.path.substringAfterLast('/'),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val size = att.sizeBytes
            Text(
                text = listOfNotNull(
                    if (isPdf) "PDF" else "Texto",
                    size?.takeIf { it > 0 }?.let { formatAttachmentBytes(it) },
                    if (onClick != null) "Toca para ver" else null,
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatAttachmentBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${(kb * 10).toLong() / 10.0} KB"
    val mb = kb / 1024.0
    return "${(mb * 10).toLong() / 10.0} MB"
}

/**
 * Removes a trailing file extension from a model display name (e.g. ".litertlm",
 * ".task", ".tflite"). Only strips when the suffix actually looks like an
 * extension (no spaces, ≤ 8 chars) so multi-dot names like "model.v1" stay intact
 * unless the trailing segment is clearly a file extension.
 */
private fun String.stripFileExtension(): String {
    val dot = lastIndexOf('.')
    if (dot <= 0 || dot == lastIndex) return this
    val ext = substring(dot + 1)
    val isLikelyExtension = ext.length in 1..8 &&
        ext.all { it.isLetterOrDigit() }
    return if (isLikelyExtension) substring(0, dot) else this
}

@Composable
private fun AssistantActionRow(
    message: ChatMessage,
    isLast: Boolean,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onShowDebug: () -> Unit,
    onReport: () -> Unit,
    speaking: Boolean,
    onSpeak: () -> Unit,
    onShowStats: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(1_400)
            copied = false
        }
    }
    @Suppress("UNUSED_EXPRESSION") onShowDebug // Debug oculto por decisión de producto.
    Row(
        modifier = Modifier.padding(start = 34.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        NmIconButton(
            if (copied) NmIcons.Check else NmIcons.Copy,
            if (copied) "Copiado" else "Copiar",
            {
                onCopy()
                copied = true
            },
            size = 34.dp, iconSize = 18.dp,
            tint = if (copied) IconTone.Green.tint() else colors.onSurfaceVariant,
        )
        NmIconButton(
            if (speaking) NmIcons.Stop else NmIcons.Volume,
            if (speaking) "Dejar de leer" else "Leer en voz alta",
            onSpeak,
            size = 34.dp, iconSize = 18.dp,
            tint = if (speaking) colors.primary else colors.onSurfaceVariant,
        )
        if (isLast) {
            NmIconButton(NmIcons.Refresh, "Repetir respuesta", onRegenerate, size = 34.dp, iconSize = 18.dp, tint = colors.onSurfaceVariant)
        }
        if (onShowStats != null) {
            NmIconButton(NmIcons.Activity, "Estadísticas de la respuesta", onShowStats, size = 34.dp, iconSize = 18.dp, tint = colors.onSurfaceVariant)
        }
        // Reportar siempre con texto: la política de IA generativa de Google Play pide que
        // cualquier respuesta se pueda denunciar desde el propio chat.
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onReport)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(NmIcons.Flag, null, tint = colors.error, modifier = Modifier.size(15.dp))
            Text("Reportar", style = MaterialTheme.typography.labelMedium, color = colors.error)
        }
        if (isLast && message.variants.size > 1) {
            Spacer(Modifier.width(4.dp))
            NmIconButton(
                NmIcons.ChevronLeft, "Respuesta anterior", onPrev,
                enabled = message.selectedVariantIndex > 0, size = 30.dp, iconSize = 16.dp, tint = colors.onSurfaceVariant,
            )
            Text(
                text = "${message.selectedVariantIndex + 1}/${message.variants.size}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            NmIconButton(
                NmIcons.ChevronRight, "Respuesta siguiente", onNext,
                enabled = message.selectedVariantIndex < message.variants.lastIndex, size = 30.dp, iconSize = 16.dp, tint = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TypingDots(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "typing-dots")
    Row(
        modifier = modifier.height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                    // Staggered start per dot creates the classic left-to-right
                    // wave instead of all three pulsing in unison.
                    initialStartOffset = StartOffset(offsetMillis = index * 160),
                ),
                label = "typing-dot-$index",
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(alpha)
                    .background(color, CircleShape),
            )
        }
    }
}

@Composable
private fun TypingIndicator() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            shadowElevation = 1.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
            Text(
                "Pensando…",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ModelLoadErrorPanel(
    message: String?,
    onRetry: () -> Unit,
    onPickModel: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text("!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                "No se pudo cargar el modelo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                message ?: "Ocurrió un error al iniciar el modelo activo. Esto puede pasar si el archivo se descargó parcialmente, si el dispositivo no tiene memoria suficiente, o si el modelo no es compatible con tu hardware.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Reintentar carga", fontWeight = FontWeight.SemiBold) }
            OutlinedButton(
                onClick = onPickModel,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) { Text("Elegir otro modelo") }
        }
    }
}

@Composable
private fun ReportFlashBanner(message: String, onClose: () -> Unit) {
    // Auto-dismiss after a few seconds so the banner behaves like a snackbar:
    // user gets the confirmation, then it disappears on its own without
    // forcing them to tap "Cerrar". The keyed LaunchedEffect restarts the
    // timer if a new flash arrives while the previous one is still on
    // screen (e.g. user reports twice quickly).
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(4_000)
        onClose()
    }
    // Dedicated blue palette so the banner reads as "informative" rather
    // than the previous pink (tertiaryContainer), which felt error-ish.
    // Hard-coded blue tones because the app's brand stack (violet/fuchsia/
    // pink) has no neutral-info slot — adding one would be over-engineering.
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) Color(0xFF1E3A8A) else Color(0xFFDBEAFE) // blue-900 / blue-100
    val onContainerColor = if (isDark) Color(0xFFBFDBFE) else Color(0xFF1E40AF) // blue-200 / blue-800
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = onContainerColor,
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
            )
            TextButton(onClick = onClose) {
                Text("Cerrar", color = onContainerColor, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ReportMessageDialog(
    onDismiss: () -> Unit,
    onSubmit: (category: String?, reason: String, contact: String?) -> Unit,
) {
    val categories = remember {
        listOf(
            "offensive" to "Ofensivo",
            "false_info" to "Información falsa",
            "dangerous" to "Peligroso",
            "other" to "Otro",
        )
    }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var reason by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reportar respuesta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Cuéntanos qué problema tiene esta respuesta. Tu reporte nos ayuda a mejorar el modelo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it.first }) { (key, label) ->
                        val selected = selectedCategory == key
                        OutlinedButton(
                            onClick = { selectedCategory = if (selected) null else key },
                            colors = if (selected) ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ) else ButtonDefaults.outlinedButtonColors(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(2000) },
                    label = { Text("¿Qué pasa con esta respuesta?") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                    minLines = 3,
                    maxLines = 6,
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it.take(200) },
                    label = { Text("Tu email (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(selectedCategory, reason, contact.ifBlank { null }) },
                enabled = selectedCategory != null || reason.isNotBlank(),
            ) {
                Text("Enviar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun ErrorBanner(message: String, onClose: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Medium,
            )
            TextButton(onClick = onClose) {
                Text("Cerrar", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun PendingAttachmentsRow(
    attachments: List<MediaAttachment>,
    onRemove: (MediaAttachment) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(attachments, key = { it.path }) { att ->
            AttachmentThumbnail(att = att, onRemove = { onRemove(att) })
        }
    }
}

@Composable
private fun AttachmentThumbnail(att: MediaAttachment, onRemove: () -> Unit) {
    Box(modifier = Modifier.size(72.dp)) {
        when (att.type) {
            AttachmentType.IMAGE -> {
                AsyncImage(
                    model = att.path,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
            }
            AttachmentType.AUDIO -> {
                FileBadge(
                    kind = "Audio",
                    label = att.durationMs?.let { "${it / 1000}s" }
                        ?: att.displayName?.takeIf { it.isNotBlank() }
                        ?: "audio",
                )
            }
            AttachmentType.DOCUMENT -> {
                FileBadge(
                    kind = "Doc",
                    label = att.displayName?.takeIf { it.isNotBlank() }
                        ?: att.path.substringAfterLast('/'),
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable { onRemove() },
            contentAlignment = Alignment.Center,
        ) {
            Text("✕", color = Color.White, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun FileBadge(kind: String, label: String) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Text(
                text = kind,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
