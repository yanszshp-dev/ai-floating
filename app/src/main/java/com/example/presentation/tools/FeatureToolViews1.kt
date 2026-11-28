package com.example.presentation.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.domain.model.AiContextAction
import com.example.domain.model.AppSettings
import com.example.domain.model.ClipboardCategory
import com.example.domain.model.ClipboardEntryItem
import com.example.domain.model.MessageSource
import com.example.domain.model.NoteCategory
import com.example.domain.model.QuickNoteItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmartClipboardView(
    container: AppContainer,
    settings: AppSettings,
    onSendToAiChat: (text: String, source: MessageSource, action: AiContextAction) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val userId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()
    val uid = userId.orEmpty()

    val entries by remember(uid) {
        if (uid.isNotBlank()) container.clipboardRepository.observeEntries(uid)
        else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ClipboardCategory.ALL) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isErrorBanner by remember { mutableStateOf(false) }

    var editingEntry by remember { mutableStateOf<ClipboardEntryItem?>(null) }
    var editDraftText by remember { mutableStateOf("") }
    var editDraftCategory by remember { mutableStateOf(ClipboardCategory.GENERAL) }
    var showAddManualDialog by remember { mutableStateOf(false) }
    var manualDraftText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, searchQuery, selectedCategory) {
        entries.filter { item ->
            val catOk = selectedCategory == ClipboardCategory.ALL || item.category == selectedCategory.name
            val qOk = searchQuery.isBlank() || item.content.contains(searchQuery.trim(), ignoreCase = true)
            catOk && qOk
        }
    }

    if (editingEntry != null) {
        val target = editingEntry!!
        GlassDialog(
            onDismissRequest = { editingEntry = null },
            title = "Edit Entri Clipboard",
            confirmText = "Simpan",
            onConfirm = {
                val updatedText = editDraftText
                val updatedCat = editDraftCategory.name
                editingEntry = null
                scope.launch {
                    container.clipboardRepository.saveEntry(
                        content = updatedText,
                        category = updatedCat,
                        existingId = target.id,
                        isPinned = target.isPinned,
                        createdAtMillis = target.createdAtMillis
                    )
                }
            }
        ) {
            GlassTextField(
                value = editDraftText,
                onValueChange = { editDraftText = it },
                label = "Teks Clipboard",
                singleLine = false,
                maxLines = 6
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClipboardCategory.entries.filter { it != ClipboardCategory.ALL }.forEach { cat ->
                    FilterChip(
                        selected = editDraftCategory == cat,
                        onClick = { editDraftCategory = cat },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }

    if (showAddManualDialog) {
        GlassDialog(
            onDismissRequest = { showAddManualDialog = false },
            title = "Tambah Klip Baru",
            confirmText = "Simpan",
            onConfirm = {
                val text = manualDraftText
                showAddManualDialog = false
                manualDraftText = ""
                scope.launch { container.clipboardRepository.saveEntry(text) }
            }
        ) {
            GlassTextField(
                value = manualDraftText,
                onValueChange = { manualDraftText = it },
                label = "Teks atau catatan cepat",
                singleLine = false,
                maxLines = 5
            )
        }
    }

    if (showClearConfirm) {
        GlassDialog(
            onDismissRequest = { showClearConfirm = false },
            title = "Hapus Semua Riwayat Clipboard?",
            confirmText = "Hapus Semua",
            isDanger = true,
            onConfirm = {
                showClearConfirm = false
                scope.launch {
                    container.clipboardRepository.clearAll()
                    statusBanner = "Seluruh riwayat clipboard lokal telah dihapus."
                    isErrorBanner = false
                }
            }
        ) {
            Text(
                text = "Semua teks clipboard yang tersimpan (termasuk yang disematkan) akan dihapus permanen dari perangkat.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Explicit Privacy & Consent Card
        item {
            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Smart Clipboard Privat", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = "Hanya membaca clipboard saat Anda menekan tombol. Tidak pernah memantau di latar belakang.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftGray
                            )
                        }
                    }
                    Switch(
                        checked = settings.clipboardConsentGranted,
                        onCheckedChange = { granted ->
                            scope.launch { container.settingsDataStore.setClipboardConsentGranted(granted) }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple),
                        modifier = Modifier.testTag("clipboard_consent_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassButton(
                        text = if (settings.clipboardConsentGranted) "Baca Clipboard" else "Setujui & Baca",
                        icon = Icons.Rounded.ContentPaste,
                        onClick = {
                            scope.launch {
                                if (!settings.clipboardConsentGranted) {
                                    container.settingsDataStore.setClipboardConsentGranted(true)
                                }
                                val res = container.clipboardRepository.captureSystemClipboardOnce(context)
                                res.onSuccess {
                                    statusBanner = "Teks clipboard berhasil ditangkap!"
                                    isErrorBanner = false
                                }.onFailure { err ->
                                    statusBanner = err.message ?: "Gagal membaca clipboard."
                                    isErrorBanner = true
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "clipboard_read_btn"
                    )
                    GlassButton(
                        text = "Tambah",
                        icon = Icons.Rounded.Add,
                        onClick = { showAddManualDialog = true },
                        isPrimary = false,
                        modifier = Modifier.weight(0.55f),
                        testTag = "clipboard_add_manual_btn"
                    )
                }

                if (entries.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Bersihkan Riwayat Clipboard (${entries.size})",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = { showClearConfirm = true },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "clipboard_clear_all_btn"
                    )
                }
            }
        }

        if (statusBanner != null) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(10.dp)) {
                    Text(
                        text = statusBanner!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErrorBanner) AmberWarning else EmeraldSuccess
                    )
                }
            }
        }

        item {
            GlassTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Cari clipboard...",
                leadingIcon = Icons.Rounded.Search,
                testTag = "clipboard_search_input"
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClipboardCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple.copy(alpha = 0.35f),
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = if (entries.isEmpty()) "Belum ada klip tersimpan. Salin teks di aplikasi lain lalu tekan 'Baca Clipboard'." else "Tidak ada klip yang cocok dengan pencarian.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray
                    )
                }
            }
        } else {
            items(filteredEntries, key = { it.id }) { item ->
                LiquidGlassCard(
                    highlightBorder = item.isPinned,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.testTag("clipboard_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ElectricPurple.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = ClipboardCategory.entries.firstOrNull { it.name == item.category }?.label ?: "Umum",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    scope.launch { container.clipboardRepository.togglePin(item.id, !item.isPinned) }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = if (item.isPinned) "Lepas pin" else "Sematkan",
                                    tint = if (item.isPinned) CyanAccent else SoftGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(item.content))
                                    statusBanner = "Disalin ulang ke clipboard."
                                    isErrorBanner = false
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin lagi", tint = PureWhite, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    editDraftText = item.content
                                    editDraftCategory = ClipboardCategory.entries.firstOrNull { it.name == item.category }
                                        ?: ClipboardCategory.GENERAL
                                    editingEntry = item
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit klip", tint = SoftGray, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { scope.launch { container.clipboardRepository.deleteEntry(item.id) } },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus klip", tint = CrimsonGlow, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))

                    val actions = listOf(
                        AiContextAction.SUMMARIZE,
                        AiContextAction.EXPLAIN,
                        AiContextAction.TRANSLATE,
                        AiContextAction.REWRITE,
                        AiContextAction.ASK_AI
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        actions.forEach { action ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DeepNavy.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                                modifier = Modifier.clickable {
                                    onSendToAiChat(item.content, MessageSource.CLIPBOARD, action)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(action.label, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickNotesView(
    container: AppContainer,
    onSendToAiChat: (text: String, source: MessageSource, action: AiContextAction) -> Unit
) {
    val scope = rememberCoroutineScope()
    val userId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()
    val uid = userId.orEmpty()

    val notes by remember(uid) {
        if (uid.isNotBlank()) container.quickNotesRepository.observeNotes(uid)
        else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(NoteCategory.ALL) }
    var activeNoteId by remember { mutableStateOf<String?>(null) }
    var isEditing by remember { mutableStateOf(false) }

    var editorTitle by remember { mutableStateOf("") }
    var editorContent by remember { mutableStateOf("") }
    var editorCategory by remember { mutableStateOf(NoteCategory.GENERAL) }
    var editorChecklist by remember { mutableStateOf(false) }
    var editorPinned by remember { mutableStateOf(false) }
    var editorCreatedAt by remember { mutableStateOf<Long?>(null) }
    var newChecklistItem by remember { mutableStateOf("") }
    var savedIndicator by remember { mutableStateOf("Tersimpan") }
    var pendingDeleteNote by remember { mutableStateOf<QuickNoteItem?>(null) }

    fun openNoteEditor(note: QuickNoteItem?) {
        if (note == null) {
            activeNoteId = null
            editorTitle = ""
            editorContent = ""
            editorCategory = NoteCategory.GENERAL
            editorChecklist = false
            editorPinned = false
            editorCreatedAt = null
        } else {
            activeNoteId = note.id
            editorTitle = note.title
            editorContent = note.content
            editorCategory = NoteCategory.entries.firstOrNull { it.name == note.category } ?: NoteCategory.GENERAL
            editorChecklist = note.isChecklist
            editorPinned = note.isPinned
            editorCreatedAt = note.createdAtMillis
        }
        isEditing = true
        savedIndicator = "Siap"
    }

    // Autosave debounced effect
    LaunchedEffect(isEditing, editorTitle, editorContent, editorCategory, editorChecklist, editorPinned) {
        if (!isEditing) return@LaunchedEffect
        if (editorTitle.isBlank() && editorContent.isBlank()) return@LaunchedEffect
        savedIndicator = "Menyimpan..."
        delay(450)
        val savedId = container.quickNotesRepository.saveNote(
            id = activeNoteId,
            title = editorTitle,
            content = editorContent,
            category = editorCategory.name,
            isChecklist = editorChecklist,
            isPinned = editorPinned,
            createdAtMillis = editorCreatedAt
        )
        if (savedId != null) {
            activeNoteId = savedId
            if (editorCreatedAt == null) editorCreatedAt = System.currentTimeMillis()
            savedIndicator = "Tersimpan otomatis"
        }
    }

    if (pendingDeleteNote != null) {
        val target = pendingDeleteNote!!
        GlassDialog(
            onDismissRequest = { pendingDeleteNote = null },
            title = "Hapus Catatan?",
            confirmText = "Hapus",
            isDanger = true,
            onConfirm = {
                pendingDeleteNote = null
                if (activeNoteId == target.id) {
                    isEditing = false
                    activeNoteId = null
                }
                scope.launch { container.quickNotesRepository.deleteNote(target.id) }
            }
        ) {
            Text(
                text = "Catatan '${target.title}' akan dihapus permanen dari penyimpanan lokal.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    if (isEditing) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isEditing = false }, modifier = Modifier.testTag("notes_back_list_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Daftar catatan", tint = PureWhite)
                    }
                    Column {
                        Text("Editor Catatan", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(savedIndicator, style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { editorPinned = !editorPinned }) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Sematkan",
                            tint = if (editorPinned) CyanAccent else SoftGray
                        )
                    }
                    IconButton(onClick = { editorChecklist = !editorChecklist }) {
                        Icon(
                            Icons.Rounded.CheckBox,
                            contentDescription = "Mode Checklist",
                            tint = if (editorChecklist) CyanAccent else SoftGray
                        )
                    }
                }
            }

            GlassTextField(
                value = editorTitle,
                onValueChange = { editorTitle = it },
                label = "Judul Catatan",
                testTag = "note_title_input"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NoteCategory.entries.filter { it != NoteCategory.ALL }.forEach { cat ->
                    FilterChip(
                        selected = editorCategory == cat,
                        onClick = { editorCategory = cat },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple.copy(alpha = 0.36f),
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }

            if (editorChecklist) {
                val lines = editorContent.lines().filter { it.isNotBlank() }
                LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                    Text("Checklist Tugas", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                    Spacer(Modifier.height(6.dp))
                    lines.forEachIndexed { idx, rawLine ->
                        val checked = rawLine.startsWith("[x] ")
                        val label = rawLine.removePrefix("[x] ").removePrefix("[ ] ")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { next ->
                                    val mutable = lines.toMutableList()
                                    mutable[idx] = (if (next) "[x] " else "[ ] ") + label
                                    editorContent = mutable.joinToString("\n")
                                },
                                colors = CheckboxDefaults.colors(checkedColor = CyanAccent)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (checked) SoftGray else PureWhite,
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val mutable = lines.toMutableList()
                                    mutable.removeAt(idx)
                                    editorContent = mutable.joinToString("\n")
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus item", tint = CrimsonGlow, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            GlassTextField(
                                value = newChecklistItem,
                                onValueChange = { newChecklistItem = it },
                                label = "Tambah item checklist..."
                            )
                        }
                        GlassButton(
                            text = "+",
                            onClick = {
                                val itemText = newChecklistItem.trim()
                                if (itemText.isNotEmpty()) {
                                    val prefix = if (editorContent.isBlank()) "" else "\n"
                                    editorContent = "$editorContent$prefix[ ] $itemText"
                                    newChecklistItem = ""
                                }
                            },
                            modifier = Modifier.width(56.dp)
                        )
                    }
                }
            } else {
                GlassTextField(
                    value = editorContent,
                    onValueChange = { editorContent = it },
                    label = "Isi Catatan",
                    placeholder = "Tulis catatan, ide, atau rangkuman...",
                    singleLine = false,
                    maxLines = 9,
                    testTag = "note_content_input"
                )
            }

            if (editorTitle.isNotBlank() || editorContent.isNotBlank()) {
                Text("Aksi AI untuk Catatan Ini", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AiContextAction.ASK_AI,
                        AiContextAction.SUMMARIZE,
                        AiContextAction.EXPLAIN,
                        AiContextAction.REWRITE,
                        AiContextAction.TRANSLATE,
                        AiContextAction.ORGANIZE
                    ).forEach { action ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricPurple.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable {
                                val fullText = "${editorTitle.ifBlank { "Catatan" }}\n\n$editorContent"
                                onSendToAiChat(fullText, MessageSource.QUICK_NOTE, action)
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
        return
    }

    val filtered = remember(notes, searchQuery, selectedCategory) {
        notes.filter { n ->
            val catOk = selectedCategory == NoteCategory.ALL || n.category == selectedCategory.name
            val qOk = searchQuery.isBlank() ||
                n.title.contains(searchQuery.trim(), ignoreCase = true) ||
                n.content.contains(searchQuery.trim(), ignoreCase = true)
            catOk && qOk
        }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            GlassButton(
                text = "Buat Catatan Baru",
                icon = Icons.Rounded.Add,
                onClick = { openNoteEditor(null) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "notes_new_btn"
            )
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Cari catatan...",
                leadingIcon = Icons.Rounded.Search,
                testTag = "notes_search_input"
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NoteCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple.copy(alpha = 0.35f),
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Belum ada catatan cepat. Tekan 'Buat Catatan Baru' untuk mulai menulis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { note ->
                LiquidGlassCard(
                    highlightBorder = note.isPinned,
                    onClick = { openNoteEditor(note) },
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.testTag("note_card_${note.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${NoteCategory.entries.firstOrNull { it.name == note.category }?.label ?: "Umum"} • ${dateFmt.format(Date(note.updatedAtMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { scope.launch { container.quickNotesRepository.togglePin(note.id, !note.isPinned) } },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = "Pin catatan",
                                    tint = if (note.isPinned) CyanAccent else SoftGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingDeleteNote = note },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus catatan", tint = CrimsonGlow, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (note.content.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftGray,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingCalculatorView(
    container: AppContainer,
    defaultCompact: Boolean = false
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val userId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()
    val uid = userId.orEmpty()

    val expression by container.calculatorRepository.expression.collectAsStateWithLifecycle()
    val resultPreview by container.calculatorRepository.resultPreview.collectAsStateWithLifecycle()
    val errorMsg by container.calculatorRepository.errorMessage.collectAsStateWithLifecycle()
    val history by remember(uid) {
        if (uid.isNotBlank()) container.calculatorRepository.observeHistory(uid)
        else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var isScientificExpanded by remember(defaultCompact) { mutableStateOf(!defaultCompact) }
    var showHistory by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top mode controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = isScientificExpanded,
                    onClick = { isScientificExpanded = !isScientificExpanded },
                    leadingIcon = { Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text(if (isScientificExpanded) "Ilmiah" else "Ringkas", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = showHistory,
                    onClick = { showHistory = !showHistory },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Riwayat (${history.size})", style = MaterialTheme.typography.labelSmall) }
                )
            }
            if (resultPreview.isNotBlank() || expression.isNotBlank()) {
                IconButton(
                    onClick = {
                        val copyText = resultPreview.ifBlank { expression }
                        clipboard.setText(AnnotatedString(copyText))
                        copiedBanner = true
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin hasil", tint = CyanAccent, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Display Card
        LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(14.dp)) {
            Text(
                text = expression.ifBlank { "0" },
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth().testTag("calc_expression_display")
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    errorMsg != null -> errorMsg!!
                    resultPreview.isNotBlank() -> "= $resultPreview"
                    copiedBanner -> "Tersalin ke clipboard"
                    else -> ""
                },
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    errorMsg != null -> CrimsonGlow
                    copiedBanner -> EmeraldSuccess
                    else -> CyanAccent
                },
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth().testTag("calc_result_display")
            )
        }

        if (showHistory) {
            LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Perhitungan", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    if (history.isNotEmpty()) {
                        Text(
                            text = "Bersihkan",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonGlow,
                            modifier = Modifier.clickable {
                                scope.launch { container.calculatorRepository.clearHistory() }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (history.isEmpty()) {
                    Text("Belum ada riwayat perhitungan.", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                } else {
                    history.take(10).forEach { h ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    container.calculatorRepository.updateExpression(h.expression)
                                    showHistory = false
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(h.expression, style = MaterialTheme.typography.bodySmall, color = SoftGray, modifier = Modifier.weight(1f))
                            Text("= ${h.result}", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                        }
                    }
                }
            }
            return
        }

        if (isScientificExpanded) {
            val sciRows = listOf(
                listOf("sin(" to "sin", "cos(" to "cos", "tan(" to "tan", "sqrt(" to "√"),
                listOf("log(" to "log", "ln(" to "ln", "^" to "^", "pi" to "π")
            )
            sciRows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (token, label) ->
                        CalcKey(
                            label = label,
                            isAccent = true,
                            onClick = {
                                copiedBanner = false
                                container.calculatorRepository.appendToken(token)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Standard + Action rows
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKey("C", isDanger = true, onClick = { copiedBanner = false; container.calculatorRepository.clearExpression() }, modifier = Modifier.weight(1f))
            CalcKey("(", isAccent = true, onClick = { container.calculatorRepository.appendToken("(") }, modifier = Modifier.weight(1f))
            CalcKey(")", isAccent = true, onClick = { container.calculatorRepository.appendToken(")") }, modifier = Modifier.weight(1f))
            CalcKey("÷", isAccent = true, onClick = { container.calculatorRepository.appendToken("/") }, modifier = Modifier.weight(1f))
        }

        val numRows = listOf(
            listOf("7" to "7", "8" to "8", "9" to "9", "×" to "*"),
            listOf("4" to "4", "5" to "5", "6" to "6", "−" to "-"),
            listOf("1" to "1", "2" to "2", "3" to "3", "+" to "+")
        )
        numRows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEachIndexed { idx, (label, token) ->
                    CalcKey(
                        label = label,
                        isAccent = idx == 3,
                        onClick = {
                            copiedBanner = false
                            container.calculatorRepository.appendToken(token)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKey("0", onClick = { container.calculatorRepository.appendToken("0") }, modifier = Modifier.weight(1f))
            CalcKey(".", onClick = { container.calculatorRepository.appendToken(".") }, modifier = Modifier.weight(1f))
            CalcKey("%", isAccent = true, onClick = { container.calculatorRepository.appendToken("%") }, modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElectricPurple.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, CyanAccent),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        copiedBanner = false
                        scope.launch { container.calculatorRepository.evaluateAndSave() }
                    }
                    .testTag("calc_equals_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("=", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PureWhite)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DeepNavy.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, GlassBorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { container.calculatorRepository.undo() }
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = CyanAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DeepNavy.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, GlassBorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { container.calculatorRepository.backspace() }
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Hapus karakter", tint = AmberWarning, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    isAccent: Boolean = false,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isDanger -> Color(0xFFDC2626).copy(alpha = 0.25f)
        isAccent -> ElectricPurple.copy(alpha = 0.24f)
        else -> DeepNavy.copy(alpha = 0.72f)
    }
    val border = when {
        isDanger -> Color(0xFFF87171).copy(alpha = 0.55f)
        isAccent -> CyanAccent.copy(alpha = 0.45f)
        else -> GlassBorderSubtle
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isDanger) CrimsonGlow else if (isAccent) CyanAccent else PureWhite
            )
        }
    }
}
