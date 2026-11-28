package com.example.presentation.tools

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.di.AppContainer
import com.example.core.theme.AmberWarning
import com.example.core.theme.CrimsonGlow
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.EmeraldSuccess
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassDialog
import com.example.core.ui.GlassTextField
import com.example.core.ui.LiquidGlassCard
import com.example.domain.document.DocumentParser
import com.example.domain.model.AiContextAction
import com.example.domain.model.DocumentItem
import com.example.domain.model.LaunchableAppItem
import com.example.domain.model.MessageSource
import com.example.overlay.DocumentPickerBridgeActivity
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun DocumentReaderView(
    container: AppContainer,
    isFloatingOverlay: Boolean = false,
    onSendToAiChat: (text: String, source: MessageSource, action: AiContextAction) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()
    val uid = userId.orEmpty()

    val documents by remember(uid) {
        if (uid.isNotBlank()) container.documentRepository.observeDocuments(uid)
        else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val isParsing by container.documentRepository.isParsing.collectAsStateWithLifecycle()
    val parseFraction by container.documentRepository.parseProgressFraction.collectAsStateWithLifecycle()
    val parseText by container.documentRepository.parseProgressText.collectAsStateWithLifecycle()
    val parseError by container.documentRepository.parseError.collectAsStateWithLifecycle()
    val pendingDocUri by container.pendingDocumentUri.collectAsStateWithLifecycle()

    var activeDocId by remember { mutableStateOf<String?>(null) }
    val activeDoc = remember(documents, activeDocId) {
        documents.firstOrNull { it.id == activeDocId }
    }

    var consentPreviewPayload by remember { mutableStateOf<Pair<AiContextAction, String>?>(null) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    // Import pending URI selected via DocumentPickerBridgeActivity when inside Floating Panel
    LaunchedEffect(pendingDocUri) {
        val uri = pendingDocUri ?: return@LaunchedEffect
        container.pendingDocumentUri.value = null
        val job = scope.launch {
            val res = container.documentRepository.importAndParseUri(uri)
            res.onSuccess { doc -> activeDocId = doc.id }
        }
        container.documentRepository.registerParseJob(job)
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val job = scope.launch {
                val res = container.documentRepository.importAndParseUri(uri)
                res.onSuccess { doc -> activeDocId = doc.id }
            }
            container.documentRepository.registerParseJob(job)
        }
    }

    fun triggerPickDocument() {
        if (isFloatingOverlay) {
            DocumentPickerBridgeActivity.launch(context, reopenFloatingPanel = true)
        } else {
            openDocLauncher.launch(
                arrayOf(
                    "application/pdf",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "text/*"
                )
            )
        }
    }

    if (consentPreviewPayload != null) {
        val (action, chunkText) = consentPreviewPayload!!
        GlassDialog(
            onDismissRequest = { consentPreviewPayload = null },
            title = "Konfirmasi Kirim ke AI (${action.label})",
            confirmText = "Kirim Teks Terpilih",
            onConfirm = {
                consentPreviewPayload = null
                onSendToAiChat(chunkText, MessageSource.DOCUMENT_READER, action)
            }
        ) {
            Text(
                text = "Hanya potongan teks berikut (${chunkText.length} karakter) yang akan dikirim ke AI sesuai persetujuan Anda:",
                style = MaterialTheme.typography.bodySmall,
                color = CyanAccent
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepNavy.copy(alpha = 0.8f))
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Text(chunkText, style = MaterialTheme.typography.bodySmall, color = PureWhite)
            }
        }
    }

    if (showClearCacheConfirm) {
        GlassDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            title = "Hapus Cache Dokumen?",
            confirmText = "Hapus Semua",
            isDanger = true,
            onConfirm = {
                showClearCacheConfirm = false
                activeDocId = null
                scope.launch { container.documentRepository.clearCache() }
            }
        ) {
            Text(
                text = "Semua ekstrak teks dokumen yang di-cache secara lokal akan dihapus. File asli Anda di perangkat tetap aman.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    if (activeDoc != null) {
        ActiveDocumentPageView(
            doc = activeDoc,
            onBack = { activeDocId = null },
            onUpdatePage = { nextPage ->
                scope.launch { container.documentRepository.updateCurrentPage(activeDoc.id, nextPage) }
            },
            onRequestAiConsent = { action, chunk ->
                consentPreviewPayload = action to chunk
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(14.dp)) {
                Text("AI Document Reader (PDF / DOCX / TXT)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pilih file lewat Storage Access Framework (SAF) tanpa izin penyimpanan luas. Teks diekstrak secara lokal di perangkat sebelum Anda kirim ke AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftGray
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = "Pilih Dokumen (PDF / DOCX / TXT)",
                    icon = Icons.Rounded.FolderOpen,
                    isLoading = isParsing,
                    onClick = { triggerPickDocument() },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "doc_pick_button"
                )

                if (isParsing) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { parseFraction.coerceIn(0f, 1f) },
                        color = CyanAccent,
                        trackColor = DeepNavy,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(parseText, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                }

                if (documents.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Bersihkan Cache Dokumen (${documents.size})",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = { showClearCacheConfirm = true },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (parseError != null) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                    Text(parseError!!, style = MaterialTheme.typography.bodySmall, color = CrimsonGlow)
                }
            }
        }

        if (documents.isEmpty() && !isParsing) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Belum ada dokumen dibuka. Pilih file .pdf, .docx, .txt, .md, atau .json untuk dibaca dan dianalisis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray
                    )
                }
            }
        } else {
            items(documents, key = { it.id }) { doc ->
                LiquidGlassCard(
                    onClick = { activeDocId = doc.id },
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.testTag("doc_card_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${doc.formatLabel} • Hal ${doc.currentPage}/${doc.pageCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )
                            }
                        }
                        IconButton(
                            onClick = { scope.launch { container.documentRepository.deleteDocument(doc.id) } },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus cache dokumen", tint = CrimsonGlow, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveDocumentPageView(
    doc: DocumentItem,
    onBack: () -> Unit,
    onUpdatePage: (Int) -> Unit,
    onRequestAiConsent: (AiContextAction, String) -> Unit
) {
    var currentPage by remember(doc.id, doc.currentPage) {
        mutableIntStateOf(doc.currentPage.coerceIn(1, doc.pages.size.coerceAtLeast(1)))
    }
    var useAllPages by remember { mutableStateOf(false) }

    val activeSlice = doc.pages.getOrNull(currentPage - 1)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Daftar dokumen", tint = PureWhite)
                }
                Column {
                    Text(doc.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${doc.formatLabel} • Halaman $currentPage / ${doc.pages.size}", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    enabled = currentPage > 1,
                    onClick = {
                        currentPage--
                        onUpdatePage(currentPage)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Halaman sebelumnya", tint = PureWhite, modifier = Modifier.size(16.dp))
                }
                IconButton(
                    enabled = currentPage < doc.pages.size,
                    onClick = {
                        currentPage++
                        onUpdatePage(currentPage)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Halaman berikutnya", tint = PureWhite, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Scope toggle chip: Current Page vs Ringkas Semua Halaman
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (!useAllPages) ElectricPurple.copy(alpha = 0.35f) else DeepNavy,
                border = BorderStroke(1.dp, if (!useAllPages) CyanAccent else GlassBorderSubtle),
                modifier = Modifier.clickable { useAllPages = false }
            ) {
                Text("Halaman $currentPage Saja", style = MaterialTheme.typography.labelSmall, color = PureWhite, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (useAllPages) ElectricPurple.copy(alpha = 0.35f) else DeepNavy,
                border = BorderStroke(1.dp, if (useAllPages) CyanAccent else GlassBorderSubtle),
                modifier = Modifier.clickable { useAllPages = true }
            ) {
                Text("Seluruh Potongan (${doc.pages.size} Hal)", style = MaterialTheme.typography.labelSmall, color = PureWhite, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }

        LiquidGlassCard(
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Text(
                    text = activeSlice?.text ?: "Konten halaman tidak tersedia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite
                )
            }
        }

        val actions = listOf(
            AiContextAction.SUMMARIZE,
            AiContextAction.EXPLAIN,
            AiContextAction.ASK_AI,
            AiContextAction.TRANSLATE,
            AiContextAction.STUDY_NOTES
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            actions.forEach { action ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricPurple.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.clickable {
                        val slice = DocumentParser.buildAiContextSlice(
                            pages = doc.pages,
                            selectedPages = if (useAllPages) emptySet() else setOf(currentPage)
                        )
                        onRequestAiConsent(action, "Dokumen: ${doc.title}\n\n$slice")
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(action.label, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
fun AppLauncherView(
    container: AppContainer,
    isCompact: Boolean = false,
    onLaunchedApp: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()
    val uid = userId.orEmpty()

    val pinnedApps by remember(uid) {
        if (uid.isNotBlank()) container.appLauncherRepository.observePinnedApps(uid)
        else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var installedApps by remember { mutableStateOf<List<LaunchableAppItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var showAllApps by remember(isCompact) { mutableStateOf(!isCompact) }
    var launchError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        installedApps = container.appLauncherRepository.loadLaunchableApps()
    }

    val iconCache = remember { mutableMapOf<String, ImageBitmap>() }
    fun getAppIconBitmap(pkg: String): ImageBitmap? {
        return iconCache[pkg] ?: runCatching {
            val drawable = context.packageManager.getApplicationIcon(pkg)
            val bmp = drawable.toBitmap(width = 96, height = 96).asImageBitmap()
            iconCache[pkg] = bmp
            bmp
        }.getOrNull()
    }

    val pinnedPackages = remember(pinnedApps) { pinnedApps.map { it.packageName }.toSet() }
    val filteredAll = remember(installedApps, searchQuery, pinnedPackages) {
        installedApps.filter { app ->
            searchQuery.isBlank() || app.appLabel.contains(searchQuery.trim(), ignoreCase = true)
        }.map { it.copy(isPinned = it.packageName in pinnedPackages) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Quick App Launcher", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ElectricPurple.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                modifier = Modifier.clickable { showAllApps = !showAllApps }
            ) {
                Text(
                    text = if (showAllApps) "Hanya Favorit" else "Semua Aplikasi (${installedApps.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        if (launchError != null) {
            Text(launchError!!, style = MaterialTheme.typography.bodySmall, color = AmberWarning)
        }

        // Pinned Quick Grid
        if (pinnedApps.isNotEmpty()) {
            Text("Pintasan Favorit (${pinnedApps.size})", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isCompact) 3 else 4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = if (showAllApps) Modifier.height(160.dp) else Modifier.weight(1f)
            ) {
                items(pinnedApps, key = { it.packageName }) { app ->
                    val idx = pinnedApps.indexOfFirst { it.packageName == app.packageName }
                    val iconBmp = remember(app.packageName) { getAppIconBitmap(app.packageName) }
                    LiquidGlassCard(
                        highlightBorder = true,
                        onClick = {
                            val res = container.appLauncherRepository.launchApp(app.packageName)
                            res.onSuccess {
                                launchError = null
                                onLaunchedApp()
                            }.onFailure { err ->
                                launchError = err.message
                            }
                        },
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier.testTag("pinned_app_${app.packageName}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (iconBmp != null) {
                                Image(
                                    bitmap = iconBmp,
                                    contentDescription = app.appLabel,
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(Icons.Rounded.Apps, contentDescription = app.appLabel, tint = CyanAccent, modifier = Modifier.size(34.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.appLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                if (idx > 0) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        contentDescription = "Geser naik",
                                        tint = SoftGray,
                                        modifier = Modifier.size(14.dp).clickable {
                                            val mutable = pinnedApps.toMutableList()
                                            val swapped = mutable[idx - 1]
                                            mutable[idx - 1] = mutable[idx]
                                            mutable[idx] = swapped
                                            scope.launch { container.appLauncherRepository.savePinnedOrder(mutable) }
                                        }
                                    )
                                }
                                if (idx < pinnedApps.lastIndex) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        contentDescription = "Geser turun",
                                        tint = SoftGray,
                                        modifier = Modifier.size(14.dp).clickable {
                                            val mutable = pinnedApps.toMutableList()
                                            val swapped = mutable[idx + 1]
                                            mutable[idx + 1] = mutable[idx]
                                            mutable[idx] = swapped
                                            scope.launch { container.appLauncherRepository.savePinnedOrder(mutable) }
                                        }
                                    )
                                }
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus pintasan",
                                    tint = CrimsonGlow,
                                    modifier = Modifier.size(14.dp).clickable {
                                        scope.launch { container.appLauncherRepository.unpinApp(app.packageName) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else if (!showAllApps) {
            LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "Belum ada aplikasi favorit disematkan. Ketuk 'Semua Aplikasi' di atas untuk menyematkan aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftGray
                )
            }
        }

        if (showAllApps) {
            GlassTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Cari aplikasi terinstal...",
                leadingIcon = Icons.Rounded.Search,
                testTag = "launcher_search_input"
            )
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filteredAll, key = { it.packageName }) { app ->
                    val iconBmp = remember(app.packageName) { getAppIconBitmap(app.packageName) }
                    LiquidGlassCard(
                        onClick = {
                            val res = container.appLauncherRepository.launchApp(app.packageName)
                            res.onSuccess {
                                launchError = null
                                onLaunchedApp()
                            }.onFailure { err ->
                                launchError = err.message
                            }
                        },
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (iconBmp != null) {
                                    Image(
                                        bitmap = iconBmp,
                                        contentDescription = app.appLabel,
                                        modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(Icons.Rounded.Apps, contentDescription = app.appLabel, tint = CyanAccent, modifier = Modifier.size(32.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appLabel, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = SoftGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        if (app.isPinned) {
                                            container.appLauncherRepository.unpinApp(app.packageName)
                                        } else {
                                            container.appLauncherRepository.pinApp(app.packageName, app.appLabel, pinnedApps.size)
                                        }
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = if (app.isPinned) "Lepas dari favorit" else "Sematkan ke favorit",
                                    tint = if (app.isPinned) EmeraldSuccess else SoftGray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
