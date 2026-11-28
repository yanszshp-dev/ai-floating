package com.example.presentation.tools

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.core.ui.GlassDialog
import com.example.core.ui.LiquidGlassCard
import com.example.core.ui.MarkdownText
import com.example.domain.model.AiContextAction
import com.example.domain.model.AppSettings
import com.example.domain.model.MessageSource
import com.example.domain.model.ScanHistoryItem
import com.example.domain.model.TranslationHistoryItem
import com.example.overlay.AutoSolvePanelTab
import com.example.overlay.BrowserPanelTab
import com.example.overlay.BukaAiPanelTab
import com.example.overlay.TranslatorPanelTab
import com.example.overlay.loadBitmapFromUri
import com.example.service.FloatingBubbleService
import kotlinx.coroutines.launch

private enum class ToolsSection(
    val key: String,
    val label: String,
    val icon: ImageVector
) {
    AUTO_SOLVE("auto_solve", "Auto Scan", Icons.Rounded.Psychology),
    CLIPBOARD("clipboard", "Clipboard", Icons.Rounded.ContentPaste),
    NOTES("notes", "Quick Notes", Icons.Rounded.EditNote),
    CALCULATOR("calculator", "Kalkulator", Icons.Rounded.Calculate),
    DOCUMENTS("documents", "Dokumen AI", Icons.Rounded.Description),
    LAUNCHER("launcher", "Launcher", Icons.Rounded.Apps),
    OPEN_AI("open_ai", "Buka AI", Icons.Rounded.Public),
    TRANSLATOR("translator", "Translator", Icons.Rounded.Translate),
    GALLERY("gallery", "Gallery", Icons.Rounded.PhotoLibrary),
    BROWSER("browser", "Browser", Icons.Rounded.OpenInBrowser);

    companion object {
        fun fromKey(raw: String): ToolsSection =
            entries.firstOrNull { it.key == raw } ?: AUTO_SOLVE
    }
}

@Composable
fun ToolsHubScreen(
    container: AppContainer,
    initialTab: String,
    settings: AppSettings,
    scans: List<ScanHistoryItem>,
    translations: List<TranslationHistoryItem>,
    onNavigateToChat: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var activeSection by remember(initialTab) { mutableStateOf(ToolsSection.fromKey(initialTab)) }
    var showOverlayRequiredDialog by remember { mutableStateOf(false) }
    var showAccessibilityRequiredDialog by remember { mutableStateOf(false) }

    val autoSolveState by container.autoSolveController.state.collectAsStateWithLifecycle()
    val hasAccessibility by container.accessibilityScanManager.isConnected.collectAsStateWithLifecycle()
    val isAccessibilityReady = hasAccessibility || container.accessibilityScanManager.isAccessibilityReady()
    val galleryUris by container.pickedGalleryUris.collectAsStateWithLifecycle()

    LaunchedEffect(initialTab) {
        activeSection = ToolsSection.fromKey(initialTab)
    }

    fun sendToAiChatAndNavigate(text: String, source: MessageSource, action: AiContextAction) {
        container.chatRepository.sendMessage(
            promptText = action.instructionPrefix,
            source = source,
            sourceContext = text,
            settings = settings
        )
        onNavigateToChat()
    }

    fun launchAccessibilityScan(startCrop: Boolean) {
        if (!Settings.canDrawOverlays(context)) {
            showOverlayRequiredDialog = true
            return
        }
        if (!container.accessibilityScanManager.isAccessibilityReady()) {
            showAccessibilityRequiredDialog = true
            return
        }
        if (startCrop) {
            FloatingBubbleService.openCropScan(context)
        } else {
            FloatingBubbleService.startAutoSolve(context)
        }
    }

    if (showOverlayRequiredDialog) {
        GlassDialog(
            onDismissRequest = { showOverlayRequiredDialog = false },
            title = "Izin Overlay Diperlukan",
            confirmText = "Buka Pengaturan",
            onConfirm = {
                showOverlayRequiredDialog = false
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        ) {
            Text(
                text = "Aktifkan izin 'Tampilkan di atas aplikasi lain' agar kotak seleksi Crop Scan dan hasil Auto Kerjakan dapat muncul di atas aplikasi lain.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    if (showAccessibilityRequiredDialog) {
        GlassDialog(
            onDismissRequest = { showAccessibilityRequiredDialog = false },
            title = "Aktifkan Layanan Aksesibilitas",
            confirmText = "Buka Aksesibilitas",
            onConfirm = {
                showAccessibilityRequiredDialog = false
                container.accessibilityScanManager.openAccessibilitySettings()
            }
        ) {
            Text(
                text = "Floating Bubble AI membaca teks layar dan area crop melalui Layanan Aksesibilitas 'Floating Bubble AI Scanner' tanpa mentransmisikan atau merekam layar Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp)
    ) {
        Text(
            text = "Pusat Alat Produktivitas",
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite
        )
        Text(
            text = "OCR, Smart Clipboard, Notes, Kalkulator, Dokumen AI, Launcher & Browser",
            style = MaterialTheme.typography.bodySmall,
            color = CyanAccent
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolsSection.entries.forEach { section ->
                val selected = section == activeSection
                FilterChip(
                    selected = selected,
                    onClick = { activeSection = section },
                    leadingIcon = {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(section.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricPurple.copy(alpha = 0.38f),
                        selectedLabelColor = PureWhite,
                        selectedLeadingIconColor = CyanAccent
                    ),
                    modifier = Modifier.testTag("tools_tab_${section.key}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSection) {
                ToolsSection.AUTO_SOLVE -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        item {
                            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(14.dp)) {
                                Text("Crop Area Scan Cepat", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Pilih area layar mana saja untuk membaca teks lewat Layanan Aksesibilitas (tanpa transmisi layar) lalu Google Search, Tanya AI, atau Penjelasan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftGray
                                )
                                Spacer(Modifier.height(10.dp))
                                GlassButton(
                                    text = "Buka Crop Area Scan",
                                    icon = Icons.Rounded.Crop,
                                    onClick = { launchAccessibilityScan(startCrop = true) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "tools_crop_scan_btn"
                                )
                            }
                        }

                        item {
                            Box(modifier = Modifier.height(420.dp)) {
                                AutoSolvePanelTab(
                                    autoSolveState = autoSolveState,
                                    hasAccessibility = isAccessibilityReady,
                                    onRequestConsentAndStart = {
                                        if (isAccessibilityReady) {
                                            container.autoSolveController.startScanning()
                                        } else {
                                            showAccessibilityRequiredDialog = true
                                        }
                                    },
                                    onPause = { container.autoSolveController.pauseScanning() },
                                    onResume = { container.autoSolveController.resumeScanning() },
                                    onStop = { container.autoSolveController.stopScanning() },
                                    onResetCache = { container.autoSolveController.resetFingerprintCache() },
                                    onAskAiExplanation = { extracted ->
                                        sendToAiChatAndNavigate(extracted, MessageSource.OCR_AUTO, AiContextAction.STEP_BY_STEP)
                                    }
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Riwayat Scan OCR (${scans.size})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                if (scans.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFDC2626).copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.4f)),
                                        modifier = Modifier.clickable {
                                            scope.launch { container.scanRepository.clearScans() }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Hapus riwayat scan", tint = Color(0xFFF87171), modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Bersihkan", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF87171))
                                        }
                                    }
                                }
                            }
                        }

                        if (scans.isEmpty()) {
                            item {
                                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                                    Text("Belum ada hasil pemindaian tersimpan.", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                                }
                            }
                        } else {
                            items(scans, key = { it.id }) { item ->
                                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (item.scanType == "CROP_SCAN") "Crop Area Scan" else "Auto Kerjakan OCR",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyanAccent
                                        )
                                        IconButton(
                                            onClick = { clipboard.setText(AnnotatedString("${item.extractedText}\n\n${item.aiAnswer}")) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin hasil scan", tint = SoftGray, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.extractedText, style = MaterialTheme.typography.bodySmall, color = PureWhite, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    if (item.aiAnswer.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        MarkdownText(markdown = item.aiAnswer)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    GlassButton(
                                        text = "Diskusikan di AI Chat",
                                        icon = Icons.Rounded.AutoAwesome,
                                        onClick = {
                                            sendToAiChatAndNavigate(
                                                item.extractedText,
                                                if (item.scanType == "CROP_SCAN") MessageSource.CROP_SCAN else MessageSource.OCR_AUTO,
                                                AiContextAction.EXPLAIN
                                            )
                                        },
                                        isPrimary = false,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                ToolsSection.CLIPBOARD -> {
                    SmartClipboardView(
                        container = container,
                        settings = settings,
                        onSendToAiChat = ::sendToAiChatAndNavigate
                    )
                }

                ToolsSection.NOTES -> {
                    QuickNotesView(
                        container = container,
                        onSendToAiChat = ::sendToAiChatAndNavigate
                    )
                }

                ToolsSection.CALCULATOR -> {
                    FloatingCalculatorView(
                        container = container,
                        defaultCompact = false
                    )
                }

                ToolsSection.DOCUMENTS -> {
                    DocumentReaderView(
                        container = container,
                        isFloatingOverlay = false,
                        onSendToAiChat = ::sendToAiChatAndNavigate
                    )
                }

                ToolsSection.LAUNCHER -> {
                    AppLauncherView(
                        container = container,
                        isCompact = false
                    )
                }

                ToolsSection.OPEN_AI -> {
                    BukaAiPanelTab()
                }

                ToolsSection.TRANSLATOR -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (translations.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFDC2626).copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.4f)),
                                    modifier = Modifier.clickable {
                                        scope.launch { container.translatorRepository.clearTranslations() }
                                    }
                                ) {
                                    Text(
                                        text = "Hapus Riwayat Terjemahan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF87171),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        TranslatorPanelTab(
                            container = container,
                            settings = settings,
                            history = translations,
                            onSendToAiChat = { translatedContext ->
                                container.chatRepository.sendMessage(
                                    promptText = "Jelaskan nuansa arti dan tata bahasa dari terjemahan ini:",
                                    source = MessageSource.TRANSLATOR,
                                    sourceContext = translatedContext,
                                    settings = settings
                                )
                                onNavigateToChat()
                            }
                        )
                    }
                }

                ToolsSection.GALLERY -> {
                    MainGalleryTab(
                        uris = galleryUris,
                        onAddUris = { newUris ->
                            container.pickedGalleryUris.value = (newUris + galleryUris).distinct()
                        },
                        onAnalyzeWithAi = { uri ->
                            scope.launch {
                                val bmp = loadBitmapFromUri(context, uri)
                                if (bmp != null) {
                                    container.chatRepository.sendMessage(
                                        promptText = "Analisis isi gambar ini secara detail, baca teks jika ada, dan beri penjelasan yang bermanfaat.",
                                        source = MessageSource.GALLERY_VISION,
                                        sourceContext = "Gambar dipilih dari Galeri Aplikasi",
                                        attachedBitmap = bmp,
                                        settings = settings
                                    )
                                    onNavigateToChat()
                                }
                            }
                        }
                    )
                }

                ToolsSection.BROWSER -> {
                    BrowserPanelTab(
                        initialUrl = "https://www.google.com",
                        onToggleFullscreen = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun MainGalleryTab(
    uris: List<Uri>,
    onAddUris: (List<Uri>) -> Unit,
    onAnalyzeWithAi: (Uri) -> Unit
) {
    var previewIndex by remember { mutableIntStateOf(-1) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { picked ->
        if (picked.isNotEmpty()) {
            onAddUris(picked)
        }
    }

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
                Text("Cubitan untuk Zoom (${String.format("%.1fx", zoomScale)})", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                Row {
                    IconButton(enabled = previewIndex > 0, onClick = { previewIndex--; zoomScale = 1f }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sebelumnya", tint = PureWhite)
                    }
                    IconButton(enabled = previewIndex < uris.lastIndex, onClick = { previewIndex++; zoomScale = 1f }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Berikutnya", tint = PureWhite)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MidnightBlack)
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(18.dp))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = currentUri,
                    contentDescription = "Preview gambar galeri",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                )
            }
            Spacer(Modifier.height(10.dp))
            GlassButton(
                text = "Analisis Gambar dengan AI Vision",
                icon = Icons.Rounded.AutoAwesome,
                onClick = { onAnalyzeWithAi(currentUri) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "gallery_analyze_ai_btn"
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                Text("Galeri Produktivitas (Zero-Permission Photo Picker)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pilih foto catatan, soal, atau tangkapan layar secara privat melalui Android Photo Picker untuk diperbesar atau dianalisis AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftGray
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = "Pilih Gambar dari Galeri",
                    icon = Icons.Rounded.AddPhotoAlternate,
                    onClick = {
                        pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "main_pick_gallery_btn"
                )
            }

            if (uris.isEmpty()) {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Belum ada gambar yang dipilih pada sesi ini.", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(uris) { idx, uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Gambar pilihan $idx",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(110.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(DeepNavy)
                                .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
                                .clickable { previewIndex = idx; zoomScale = 1f }
                        )
                    }
                }
            }
        }
    }
}
