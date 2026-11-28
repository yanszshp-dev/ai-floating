package com.example.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.di.AppContainer
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.EmeraldSuccess
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.GlassWhiteLow
import com.example.core.theme.MidnightBlack
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassSlider
import com.example.core.ui.GlassTextField
import com.example.core.ui.LiquidFloatingBubble
import com.example.core.ui.LiquidGlassCard
import com.example.core.ui.MarkdownText
import com.example.domain.model.AiContextAction
import com.example.domain.model.AppSettings
import com.example.domain.model.AutoSolveState
import com.example.domain.model.BubbleTheme
import com.example.domain.model.ExternalAiWebProvider
import com.example.domain.model.MessageSource
import com.example.domain.model.TranslationHistoryItem
import kotlinx.coroutines.launch

@Composable
fun AutoSolvePanelTab(
    autoSolveState: AutoSolveState,
    hasAccessibility: Boolean,
    onRequestConsentAndStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onResetCache: () -> Unit,
    onAskAiExplanation: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LiquidGlassCard(
            highlightBorder = autoSolveState.isRunning,
            contentPadding = PaddingValues(12.dp)
        ) {
            Text(
                text = "Auto Kerjakan (Layanan Aksesibilitas)",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = autoSolveState.statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (autoSolveState.isRunning) CyanAccent else SoftGray
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Terproses: ${autoSolveState.processedCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess
                )
                Text(
                    text = "Duplikat dilewati: ${autoSolveState.skippedDuplicateCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftGray
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!autoSolveState.isRunning) {
                    GlassButton(
                        text = if (hasAccessibility) "Mulai Scan" else "Aktifkan Aksesibilitas",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onRequestConsentAndStart,
                        modifier = Modifier.weight(1f),
                        testTag = "panel_autosolve_start"
                    )
                } else {
                    GlassButton(
                        text = if (autoSolveState.isPaused) "Lanjutkan" else "Jeda",
                        icon = if (autoSolveState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        onClick = if (autoSolveState.isPaused) onResume else onPause,
                        isPrimary = false,
                        modifier = Modifier.weight(1f),
                        testTag = "panel_autosolve_pause"
                    )
                    GlassButton(
                        text = "Stop",
                        icon = Icons.Rounded.Stop,
                        onClick = onStop,
                        isDanger = true,
                        modifier = Modifier.weight(1f),
                        testTag = "panel_autosolve_stop"
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Reset Cache Duplikat",
                icon = Icons.Rounded.DeleteSweep,
                onClick = onResetCache,
                isPrimary = false,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (autoSolveState.isAnalyzing) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyanAccent, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Menyusun langkah penjelasan...", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
            }
        }

        if (autoSolveState.lastAiAnswer.isNotBlank()) {
            LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                Text("Hasil Terdeteksi", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = autoSolveState.lastExtractedText.take(260),
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftGray
                )
                Spacer(Modifier.height(8.dp))
                MarkdownText(markdown = autoSolveState.lastAiAnswer)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Salin",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = { clipboard.setText(AnnotatedString(autoSolveState.lastAiAnswer)) },
                        isPrimary = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlassButton(
                        text = "Tanya AI",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onAskAiExplanation(autoSolveState.lastExtractedText) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun CropScanPanelTab(
    extractedText: String,
    isProcessing: Boolean,
    onLaunchCropOverlay: () -> Unit,
    onGoogleSearch: (String) -> Unit,
    onSendToAiChat: (String, AiContextAction) -> Unit
) {
    var editableText by remember(extractedText) { mutableStateOf(extractedText) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
            Text("Crop Area Scan (Aksesibilitas)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pilih kotak area di layar mana saja untuk membaca teks langsung tanpa transmisi layar.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
            Spacer(Modifier.height(10.dp))
            GlassButton(
                text = "Pilih Area Layar",
                icon = Icons.Rounded.Crop,
                onClick = onLaunchCropOverlay,
                isLoading = isProcessing,
                modifier = Modifier.fillMaxWidth(),
                testTag = "panel_launch_crop_button"
            )
        }

        if (editableText.isNotBlank()) {
            LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                Text("Hasil OCR Area Terpilih", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                Spacer(Modifier.height(6.dp))
                GlassTextField(
                    value = editableText,
                    onValueChange = { editableText = it },
                    label = "Teks Hasil Crop",
                    singleLine = false,
                    maxLines = 6
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = "A. Google Search",
                    icon = Icons.Rounded.Search,
                    onClick = { onGoogleSearch(editableText) },
                    isPrimary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "crop_google_search"
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "B. Tanya AI",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onSendToAiChat(editableText, AiContextAction.ASK_AI) },
                        modifier = Modifier.weight(1f),
                        testTag = "crop_ask_ai"
                    )
                    GlassButton(
                        text = "C. Penjelasan",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onSendToAiChat(editableText, AiContextAction.STEP_BY_STEP) },
                        modifier = Modifier.weight(1f),
                        testTag = "crop_explain_ai"
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BukaAiPanelTab(
    onOpenInMainApp: ((ExternalAiWebProvider) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedProvider by remember { mutableStateOf<ExternalAiWebProvider?>(null) }

    if (selectedProvider == null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Pilih Layanan AI Eksternal",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(ExternalAiWebProvider.entries) { provider ->
                    LiquidGlassCard(
                        onClick = { selectedProvider = provider },
                        contentPadding = PaddingValues(12.dp),
                        highlightBorder = true
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(provider.accentColor.copy(alpha = 0.22f))
                                .border(1.dp, provider.accentColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = provider.displayName.take(2).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = provider.accentColor
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(provider.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(
                            provider.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    } else {
        val provider = selectedProvider!!
        var webViewRef by remember { mutableStateOf<WebView?>(null) }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                        else selectedProvider = null
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = provider.accentColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, provider.accentColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = provider.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = provider.accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Row {
                    IconButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(provider.url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka di Browser Eksternal",
                            tint = CyanAccent
                        )
                    }
                    IconButton(onClick = { selectedProvider = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup provider", tint = SoftGray)
                    }
                }
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                return false
                            }
                        }
                        loadUrl(provider.url)
                        webViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            )
        }
    }
}

@Composable
fun TranslatorPanelTab(
    container: AppContainer,
    settings: AppSettings,
    history: List<TranslationHistoryItem>,
    onSendToAiChat: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val languages = listOf("Auto", "Indonesian", "English", "Japanese", "Arabic", "Spanish", "Korean")
    var sourceLang by remember { mutableStateOf("Auto") }
    var targetLang by remember { mutableStateOf("Indonesian") }
    var inputText by remember { mutableStateOf("") }
    var outputText by remember { mutableStateOf("") }
    var detectedLang by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                languages.forEach { lang ->
                    FilterChip(
                        selected = sourceLang == lang,
                        onClick = { sourceLang = lang },
                        label = { Text(lang, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple.copy(alpha = 0.35f),
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
            IconButton(
                onClick = {
                    if (sourceLang != "Auto") {
                        val tmp = sourceLang
                        sourceLang = targetLang
                        targetLang = tmp
                    }
                }
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Tukar bahasa", tint = CyanAccent)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Ke:", style = MaterialTheme.typography.labelSmall, color = SoftGray, modifier = Modifier.align(Alignment.CenterVertically))
            languages.filter { it != "Auto" }.forEach { lang ->
                FilterChip(
                    selected = targetLang == lang,
                    onClick = { targetLang = lang },
                    label = { Text(lang, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanAccent.copy(alpha = 0.3f),
                        selectedLabelColor = PureWhite
                    )
                )
            }
        }

        GlassTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = "Teks Sumber",
            placeholder = "Ketik atau tempel teks...",
            singleLine = false,
            maxLines = 4,
            trailingContent = if (inputText.isNotEmpty()) {
                {
                    IconButton(onClick = { inputText = ""; outputText = ""; detectedLang = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Bersihkan teks", tint = SoftGray)
                    }
                }
            } else null
        )

        GlassButton(
            text = "Terjemahkan",
            icon = Icons.Rounded.Translate,
            isLoading = isLoading,
            onClick = {
                if (inputText.isBlank()) return@GlassButton
                isLoading = true
                errorMsg = null
                scope.launch {
                    try {
                        val (detected, translated) = container.aiOrchestrator.translateText(
                            text = inputText.trim(),
                            sourceLanguage = sourceLang,
                            targetLanguage = targetLang,
                            settings = settings
                        )
                        detectedLang = detected
                        outputText = translated
                        container.translatorRepository.saveTranslation(detected, targetLang, inputText, translated)
                    } catch (e: Exception) {
                        errorMsg = e.localizedMessage ?: "Terjemahan gagal."
                    } finally {
                        isLoading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "panel_translate_button"
        )

        if (errorMsg != null) {
            Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = Color(0xFFF87171))
        }

        if (outputText.isNotBlank()) {
            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(12.dp)) {
                Text(
                    text = if (detectedLang.isNotBlank()) "Terdeteksi: $detectedLang → $targetLang" else targetLang,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
                Spacer(Modifier.height(6.dp))
                Text(outputText, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Salin",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = { clipboard.setText(AnnotatedString(outputText)) },
                        isPrimary = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlassButton(
                        text = "Kirim ke AI",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onSendToAiChat("Terjemahan ($detectedLang -> $targetLang):\n$outputText") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (history.isNotEmpty()) {
            Text("Riwayat Terjemahan", style = MaterialTheme.typography.labelMedium, color = SoftGray)
            history.take(5).forEach { item ->
                LiquidGlassCard(
                    onClick = {
                        inputText = item.sourceText
                        outputText = item.translatedText
                    },
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text("${item.sourceLanguage} → ${item.targetLanguage}", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                    Text(item.translatedText, style = MaterialTheme.typography.bodySmall, color = PureWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserPanelTab(
    initialUrl: String = "https://www.google.com",
    onToggleFullscreen: () -> Unit
) {
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = PureWhite, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.reload() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = PureWhite, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = {
                urlInput = "https://www.google.com"
                webViewRef?.loadUrl("https://www.google.com")
            }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Home, contentDescription = "Home", tint = CyanAccent, modifier = Modifier.size(18.dp))
            }
        }

        GlassTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = "Cari atau masukkan URL",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = {
                val target = normalizeUrlOrSearch(urlInput)
                urlInput = target
                webViewRef?.loadUrl(target)
            }),
            trailingContent = {
                IconButton(onClick = {
                    val target = normalizeUrlOrSearch(urlInput)
                    urlInput = target
                    webViewRef?.loadUrl(target)
                }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Buka URL", tint = CyanAccent)
                }
            }
        )
        Spacer(Modifier.height(8.dp))

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) urlInput = url
                        }
                    }
                    loadUrl(normalizeUrlOrSearch(initialUrl))
                    webViewRef = this
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
        )
    }
}

fun normalizeUrlOrSearch(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return "https://www.google.com"
    if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) return trimmed
    if (trimmed.contains(".") && !trimmed.contains(" ")) return "https://$trimmed"
    return "https://www.google.com/search?q=${java.net.URLEncoder.encode(trimmed, "UTF-8")}"
}

@Composable
fun BubbleAndQuickSettingsPanelTab(
    settings: AppSettings,
    onSelectTheme: (BubbleTheme) -> Unit,
    onChangeOpacity: (Int) -> Unit,
    onResetOpacity: () -> Unit,
    onChangeSize: (Int) -> Unit,
    onToggleIncognito: (Boolean) -> Unit,
    onEmergencyStop: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = CyanAccent)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Incognito Mode", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text("Bubble mengecil & lebih transparan", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                    }
                }
                Switch(
                    checked = settings.incognitoMode,
                    onCheckedChange = onToggleIncognito,
                    colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple)
                )
            }
        }

        LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
            GlassSlider(
                label = "Transparansi Bubble & Panel",
                value = settings.opacityPercent.toFloat(),
                onValueChange = { onChangeOpacity(it.toInt()) },
                valueRange = 10f..100f,
                valueLabel = "${settings.opacityPercent}%"
            )
            Spacer(Modifier.height(6.dp))
            GlassButton(
                text = "Reset Transparansi (90%)",
                onClick = onResetOpacity,
                isPrimary = false,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            GlassSlider(
                label = "Ukuran Bubble",
                value = settings.bubbleSizeDp.toFloat(),
                onValueChange = { onChangeSize(it.toInt()) },
                valueRange = 48f..88f,
                valueLabel = "${settings.bubbleSizeDp} dp"
            )
        }

        Text("Pilih 12 Tema Bubble", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
        BubbleTheme.entries.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { theme ->
                    val selected = theme == settings.bubbleTheme
                    LiquidGlassCard(
                        highlightBorder = selected,
                        onClick = { onSelectTheme(theme) },
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LiquidFloatingBubble(
                                theme = theme,
                                sizeDp = 42.dp,
                                opacityPercent = 100,
                                incognitoMode = false,
                                animationEnabled = true
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = theme.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) CyanAccent else PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        GlassButton(
            text = "EMERGENCY STOP",
            icon = Icons.Rounded.PowerSettingsNew,
            onClick = onEmergencyStop,
            isDanger = true,
            modifier = Modifier.fillMaxWidth(),
            testTag = "panel_emergency_stop"
        )
    }
}
