package com.example.overlay

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.di.AppContainer
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.MidnightBlack
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassChatBubble
import com.example.core.ui.GlassFloatingPanel
import com.example.core.ui.GlassTextField
import com.example.core.ui.LiquidGlassCard
import com.example.core.ui.MarkdownText
import com.example.domain.model.AiContextAction
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatMessage
import com.example.domain.model.FloatingTool
import com.example.domain.model.MessageSource
import com.example.presentation.settings.GestureControlView
import com.example.presentation.settings.QuickToolsManagerView
import com.example.presentation.settings.ThemeStudioView
import com.example.presentation.tools.AppLauncherView
import com.example.presentation.tools.DocumentReaderView
import com.example.presentation.tools.FloatingCalculatorView
import com.example.presentation.tools.QuickNotesView
import com.example.presentation.tools.SmartClipboardView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FloatingPanelContent(
    container: AppContainer,
    activeTool: FloatingTool,
    onSelectTool: (FloatingTool) -> Unit,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onMinimize: () -> Unit,
    onRequestAutoSolve: () -> Unit,
    onRequestCropOverlay: () -> Unit,
    onOpenMainApp: () -> Unit,
    onEmergencyStop: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settingsDataStore.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
    val autoSolveState by container.autoSolveController.state.collectAsStateWithLifecycle()
    val hasAccessibility by container.accessibilityScanManager.isConnected.collectAsStateWithLifecycle()
    val isAccessibilityReady = hasAccessibility || container.accessibilityScanManager.isAccessibilityReady()
    val cropText by container.lastCropOcrText.collectAsStateWithLifecycle()
    val isCropBusy by container.isCropProcessing.collectAsStateWithLifecycle()
    val galleryUris by container.pickedGalleryUris.collectAsStateWithLifecycle()

    val currentUserId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()
    val uid = currentUserId.orEmpty()
    val activeConvId by container.chatRepository.activeConversationId.collectAsStateWithLifecycle()
    val isGenerating by container.chatRepository.isGenerating.collectAsStateWithLifecycle()
    val streamingText by container.chatRepository.streamingAssistantText.collectAsStateWithLifecycle()
    val chatError by container.chatRepository.chatError.collectAsStateWithLifecycle()

    val messages by remember(uid, activeConvId) {
        if (uid.isNotBlank() && !activeConvId.isNullOrBlank()) {
            container.chatRepository.observeMessages(uid, activeConvId!!)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val translationHistory by remember(uid) {
        if (uid.isNotBlank()) container.translatorRepository.observeTranslations(uid)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var browserUrl by remember { mutableStateOf("https://www.google.com") }

    val quickTools = remember(settings.quickToolsConfig) { settings.quickToolsConfig.validated() }
    val stripTools = remember(quickTools, activeTool) {
        val visible = quickTools.visibleToolIds.mapNotNull { FloatingTool.fromName(it) }
        val pinnedFirst = visible.sortedByDescending { it.name in quickTools.pinnedToolIds }
        if (activeTool in pinnedFirst) pinnedFirst else (listOf(activeTool) + pinnedFirst)
    }

    fun selectAndTrack(tool: FloatingTool) {
        onSelectTool(tool)
        scope.launch { container.settingsDataStore.recordRecentTool(tool.name) }
    }

    fun sendToAiAndOpenChat(text: String, source: MessageSource, action: AiContextAction) {
        container.chatRepository.sendMessage(
            promptText = action.instructionPrefix,
            source = source,
            sourceContext = text,
            settings = settings
        )
        selectAndTrack(FloatingTool.AI_CHAT)
    }

    GlassFloatingPanel(
        opacityPercent = settings.opacityPercent,
        modifier = Modifier.fillMaxSize()
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (settings.incognitoMode) CyanAccent else ElectricPurple)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Floating Bubble AI",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (settings.incognitoMode) "Incognito Aktif • ${settings.activeModel}" else settings.activeModel,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectAndTrack(FloatingTool.QUICK_TOOLS) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Atur Quick Tools",
                        tint = CyanAccent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onToggleExpand, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isExpanded) "Perkecil panel" else "Perbesar panel",
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onEmergencyStop, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Emergency Stop",
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onMinimize, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Minimize,
                        contentDescription = "Minimize ke bubble",
                        tint = SoftGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Horizontal Quick Tools Strip (pinned first, respects compact vs expanded layout)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            stripTools.forEach { tool ->
                val selected = tool == activeTool
                val pinned = tool.name in quickTools.pinnedToolIds
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ElectricPurple.copy(alpha = 0.36f) else DeepNavy.copy(alpha = 0.7f),
                    border = BorderStroke(
                        1.dp,
                        when {
                            selected -> CyanAccent
                            pinned -> ElectricPurple.copy(alpha = 0.55f)
                            else -> GlassBorderSubtle
                        }
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectAndTrack(tool) }
                        .testTag("panel_tool_${tool.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (quickTools.isCompactPanel) 9.dp else 10.dp,
                            vertical = if (quickTools.isCompactPanel) 6.dp else 7.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = toolIcon(tool),
                            contentDescription = tool.label,
                            tint = if (selected) CyanAccent else if (pinned) PureWhite else SoftGray,
                            modifier = Modifier.size(15.dp)
                        )
                        if (!quickTools.isCompactPanel || selected) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) PureWhite else SoftGray
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Active Tool Content
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTool) {
                FloatingTool.AI_CHAT -> {
                    FloatingAiChatTab(
                        uid = uid,
                        messages = messages,
                        streamingText = streamingText,
                        isGenerating = isGenerating,
                        chatError = chatError,
                        onSendMessage = { text ->
                            container.chatRepository.sendMessage(
                                promptText = text,
                                source = MessageSource.USER_INPUT,
                                settings = settings
                            )
                        },
                        onStopGeneration = { container.chatRepository.stopGeneration() },
                        onRegenerate = { container.chatRepository.regenerateLastAssistantMessage(settings) },
                        onClearConversation = {
                            scope.launch {
                                activeConvId?.let { container.chatRepository.clearConversationMessages(it) }
                            }
                        },
                        onOpenMainApp = onOpenMainApp
                    )
                }

                FloatingTool.AUTO_SOLVE -> {
                    AutoSolvePanelTab(
                        autoSolveState = autoSolveState,
                        hasAccessibility = isAccessibilityReady,
                        onRequestConsentAndStart = onRequestAutoSolve,
                        onPause = { container.autoSolveController.pauseScanning() },
                        onResume = { container.autoSolveController.resumeScanning() },
                        onStop = { container.autoSolveController.stopScanning() },
                        onResetCache = { container.autoSolveController.resetFingerprintCache() },
                        onAskAiExplanation = { extracted ->
                            sendToAiAndOpenChat(extracted, MessageSource.OCR_AUTO, AiContextAction.STEP_BY_STEP)
                        }
                    )
                }

                FloatingTool.CROP_SCAN -> {
                    CropScanPanelTab(
                        extractedText = cropText,
                        isProcessing = isCropBusy,
                        onLaunchCropOverlay = onRequestCropOverlay,
                        onGoogleSearch = { query ->
                            browserUrl = "https://www.google.com/search?q=${Uri.encode(query)}"
                            selectAndTrack(FloatingTool.BROWSER)
                        },
                        onSendToAiChat = { text, action ->
                            sendToAiAndOpenChat(text, MessageSource.CROP_SCAN, action)
                        }
                    )
                }

                FloatingTool.SMART_CLIPBOARD -> {
                    SmartClipboardView(
                        container = container,
                        settings = settings,
                        onSendToAiChat = ::sendToAiAndOpenChat
                    )
                }

                FloatingTool.QUICK_NOTES -> {
                    QuickNotesView(
                        container = container,
                        onSendToAiChat = ::sendToAiAndOpenChat
                    )
                }

                FloatingTool.CALCULATOR -> {
                    FloatingCalculatorView(
                        container = container,
                        defaultCompact = quickTools.isCompactPanel
                    )
                }

                FloatingTool.DOCUMENT_READER -> {
                    DocumentReaderView(
                        container = container,
                        isFloatingOverlay = true,
                        onSendToAiChat = ::sendToAiAndOpenChat
                    )
                }

                FloatingTool.APP_LAUNCHER -> {
                    AppLauncherView(
                        container = container,
                        isCompact = true,
                        onLaunchedApp = onMinimize
                    )
                }

                FloatingTool.OPEN_AI -> {
                    BukaAiPanelTab()
                }

                FloatingTool.TRANSLATOR -> {
                    TranslatorPanelTab(
                        container = container,
                        settings = settings,
                        history = translationHistory,
                        onSendToAiChat = { text ->
                            container.chatRepository.sendMessage(
                                promptText = "Jelaskan konteks atau tata bahasa dari terjemahan ini:",
                                source = MessageSource.TRANSLATOR,
                                sourceContext = text,
                                settings = settings
                            )
                            selectAndTrack(FloatingTool.AI_CHAT)
                        }
                    )
                }

                FloatingTool.GALLERY -> {
                    FloatingGalleryTab(
                        uris = galleryUris,
                        onPickImages = { PhotoPickerBridgeActivity.launch(context, reopenFloatingPanel = true) },
                        onAskAiAboutImage = { uri ->
                            scope.launch {
                                val bmp = loadBitmapFromUri(context, uri)
                                if (bmp != null) {
                                    container.chatRepository.sendMessage(
                                        promptText = "Analisis gambar ini secara detail dan jelaskan isinya.",
                                        source = MessageSource.GALLERY_VISION,
                                        sourceContext = "Gambar dipilih dari Galeri",
                                        attachedBitmap = bmp,
                                        settings = settings
                                    )
                                    selectAndTrack(FloatingTool.AI_CHAT)
                                }
                            }
                        }
                    )
                }

                FloatingTool.BROWSER -> {
                    BrowserPanelTab(
                        initialUrl = browserUrl,
                        onToggleFullscreen = onToggleExpand
                    )
                }

                FloatingTool.GESTURE_CONTROL -> {
                    GestureControlView(container = container, settings = settings)
                }

                FloatingTool.THEME_STUDIO -> {
                    ThemeStudioView(container = container, settings = settings)
                }

                FloatingTool.QUICK_TOOLS -> {
                    QuickToolsManagerView(container = container, settings = settings)
                }

                FloatingTool.CUSTOMIZE, FloatingTool.SETTINGS -> {
                    BubbleAndQuickSettingsPanelTab(
                        settings = settings,
                        onSelectTheme = { theme -> scope.launch { container.settingsDataStore.updateBubbleTheme(theme) } },
                        onChangeOpacity = { pct -> scope.launch { container.settingsDataStore.updateOpacity(pct) } },
                        onResetOpacity = { scope.launch { container.settingsDataStore.resetOpacity() } },
                        onChangeSize = { dp -> scope.launch { container.settingsDataStore.updateBubbleSize(dp) } },
                        onToggleIncognito = { enabled -> scope.launch { container.settingsDataStore.setIncognitoMode(enabled) } },
                        onEmergencyStop = onEmergencyStop
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingAiChatTab(
    uid: String,
    messages: List<ChatMessage>,
    streamingText: String?,
    isGenerating: Boolean,
    chatError: String?,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerate: () -> Unit,
    onClearConversation: () -> Unit,
    onOpenMainApp: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + if (streamingText != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (uid.isBlank()) "Login dibutuhkan untuk sinkronisasi" else "Tersinkron dengan Aplikasi Utama",
                style = MaterialTheme.typography.labelSmall,
                color = if (uid.isBlank()) Color(0xFFF59E0B) else CyanAccent
            )
            Row {
                IconButton(onClick = onClearConversation, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Bersihkan chat", tint = SoftGray, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onOpenMainApp, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Buka aplikasi utama", tint = CyanAccent, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (uid.isBlank()) {
            LiquidGlassCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Silakan masuk dengan username dan password Anda di aplikasi utama terlebih dahulu untuk menyinkronkan riwayat AI Chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite
                )
                Spacer(Modifier.height(8.dp))
                GlassButton(text = "Buka Aplikasi Utama", onClick = onOpenMainApp, modifier = Modifier.fillMaxWidth())
            }
            return
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                        Text(
                            text = "Mulai percakapan AI. Semua pesan di sini otomatis tersinkronisasi dengan halaman AI Assistant di aplikasi utama.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftGray
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                GlassChatBubble(
                    message = msg,
                    onCopy = { clipboard.setText(AnnotatedString(it)) },
                    onRegenerate = if (msg.role == "assistant") onRegenerate else null
                )
            }

            if (streamingText != null) {
                item(key = "streaming_bubble") {
                    LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = CyanAccent, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("AI sedang mengetik...", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                        }
                        if (streamingText.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            MarkdownText(markdown = streamingText)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = chatError != null) {
            Text(
                text = chatError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFF87171),
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                GlassTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = "Tanya AI...",
                    singleLine = false,
                    maxLines = 3
                )
            }
            if (isGenerating) {
                IconButton(
                    onClick = onStopGeneration,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop AI", tint = PureWhite)
                }
            } else {
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElectricPurple)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim", tint = PureWhite)
                }
            }
        }
    }
}

@Composable
private fun FloatingGalleryTab(
    uris: List<Uri>,
    onPickImages: () -> Unit,
    onAskAiAboutImage: (Uri) -> Unit
) {
    var previewIndex by remember { mutableIntStateOf(-1) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    if (previewIndex in uris.indices) {
        val currentUri = uris[previewIndex]
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { previewIndex = -1; zoomScale = 1f }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup preview", tint = PureWhite)
                }
                Row {
                    IconButton(
                        enabled = previewIndex > 0,
                        onClick = { previewIndex--; zoomScale = 1f }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sebelumnya", tint = PureWhite)
                    }
                    IconButton(
                        enabled = previewIndex < uris.lastIndex,
                        onClick = { previewIndex++; zoomScale = 1f }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Berikutnya", tint = PureWhite)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightBlack)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = currentUri,
                    contentDescription = "Preview gambar",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                )
            }
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Analisis Gambar dengan AI",
                icon = Icons.Rounded.AutoAwesome,
                onClick = { onAskAiAboutImage(currentUri) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(
                text = "Pilih Gambar (Android Photo Picker)",
                icon = Icons.Rounded.AddPhotoAlternate,
                onClick = onPickImages,
                modifier = Modifier.fillMaxWidth(),
                testTag = "panel_pick_photo_button"
            )
            if (uris.isEmpty()) {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Belum ada gambar dipilih. Gunakan Photo Picker yang aman tanpa izin penyimpanan menyeluruh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(uris) { idx, uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Gambar galeri $idx",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                                .clickable { previewIndex = idx; zoomScale = 1f }
                        )
                    }
                }
            }
        }
    }
}

suspend fun loadBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.isMutableRequired = false
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            val maxDim = 1280
            if (raw.width > maxDim || raw.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
                Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt(), (raw.height * ratio).toInt(), true)
            } else {
                raw
            }
        }.getOrNull()
    }

private fun toolIcon(tool: FloatingTool): ImageVector = when (tool) {
    FloatingTool.AI_CHAT -> Icons.Rounded.AutoAwesome
    FloatingTool.AUTO_SOLVE -> Icons.Rounded.Psychology
    FloatingTool.CROP_SCAN -> Icons.Rounded.Crop
    FloatingTool.SMART_CLIPBOARD -> Icons.Rounded.ContentPaste
    FloatingTool.QUICK_NOTES -> Icons.Rounded.EditNote
    FloatingTool.CALCULATOR -> Icons.Rounded.Calculate
    FloatingTool.DOCUMENT_READER -> Icons.Rounded.Description
    FloatingTool.APP_LAUNCHER -> Icons.Rounded.Apps
    FloatingTool.OPEN_AI -> Icons.Rounded.Public
    FloatingTool.TRANSLATOR -> Icons.Rounded.Translate
    FloatingTool.GALLERY -> Icons.Rounded.PhotoLibrary
    FloatingTool.BROWSER -> Icons.Rounded.OpenInBrowser
    FloatingTool.GESTURE_CONTROL -> Icons.Rounded.Gesture
    FloatingTool.THEME_STUDIO -> Icons.Rounded.Palette
    FloatingTool.QUICK_TOOLS -> Icons.Rounded.Tune
    FloatingTool.CUSTOMIZE -> Icons.Rounded.Style
    FloatingTool.SETTINGS -> Icons.Rounded.Settings
}
