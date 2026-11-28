package com.example.presentation.chat

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.di.AppContainer
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassBottomSheet
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassChatBubble
import com.example.core.ui.GlassDialog
import com.example.core.ui.GlassTextField
import com.example.core.ui.LiquidGlassCard
import com.example.core.ui.MarkdownText
import com.example.domain.model.AiContextAction
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatConversation
import com.example.domain.model.MessageSource
import com.example.domain.model.SupportedAiModels
import com.example.overlay.loadBitmapFromUri
import kotlinx.coroutines.launch

@Composable
fun MainChatScreen(
    container: AppContainer,
    userId: String,
    settings: AppSettings,
    conversations: List<ChatConversation>,
    initialConversationId: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(initialConversationId) {
        if (!initialConversationId.isNullOrBlank()) {
            container.chatRepository.selectConversation(initialConversationId)
        }
    }

    val activeConvId by container.chatRepository.activeConversationId.collectAsStateWithLifecycle()
    val isGenerating by container.chatRepository.isGenerating.collectAsStateWithLifecycle()
    val streamingText by container.chatRepository.streamingAssistantText.collectAsStateWithLifecycle()
    val chatError by container.chatRepository.chatError.collectAsStateWithLifecycle()

    val messages by remember(userId, activeConvId) {
        if (userId.isNotBlank() && !activeConvId.isNullOrBlank()) {
            container.chatRepository.observeMessages(userId, activeConvId!!)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var inputText by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf<AiContextAction?>(null) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var renamingConv by remember { mutableStateOf<ChatConversation?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + if (streamingText != null) 1 else 0
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                attachedBitmap = loadBitmapFromUri(context, uri)
            }
        }
    }

    if (showHistorySheet) {
        GlassBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            title = "Riwayat Percakapan (Tersinkron)"
        ) {
            GlassButton(
                text = "Percakapan Baru",
                icon = Icons.Rounded.Add,
                onClick = {
                    scope.launch {
                        container.chatRepository.createNewConversation("Percakapan Baru", settings)
                        showHistorySheet = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(conversations, key = { it.id }) { conv ->
                    val selected = conv.id == activeConvId
                    LiquidGlassCard(
                        highlightBorder = selected,
                        onClick = {
                            scope.launch {
                                container.chatRepository.selectConversation(conv.id)
                                showHistorySheet = false
                            }
                        },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(conv.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(conv.lastMessagePreview.ifBlank { "${conv.messageCount} pesan" }, style = MaterialTheme.typography.bodySmall, color = SoftGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Row {
                                IconButton(onClick = {
                                    renamingConv = conv
                                    renameInput = conv.title
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Ubah nama", tint = CyanAccent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    scope.launch { container.chatRepository.deleteConversation(conv.id) }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showModelSheet) {
        GlassBottomSheet(
            onDismissRequest = { showModelSheet = false },
            title = "Pilih Model AI"
        ) {
            SupportedAiModels.all.forEach { option ->
                val active = settings.activeModel == option.id
                LiquidGlassCard(
                    highlightBorder = active,
                    onClick = {
                        scope.launch {
                            container.settingsDataStore.updateAiConfig(option.provider, option.id)
                            showModelSheet = false
                        }
                    },
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(option.label, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(option.provider.displayName, style = MaterialTheme.typography.bodySmall, color = SoftGray)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (option.provider.requiresUserApiKey) Color(0xFFF59E0B).copy(alpha = 0.2f) else CyanAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = option.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (option.provider.requiresUserApiKey) Color(0xFFF59E0B) else CyanAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (renamingConv != null) {
        GlassDialog(
            onDismissRequest = { renamingConv = null },
            title = "Ubah Nama Percakapan",
            confirmText = "Simpan",
            onConfirm = {
                val target = renamingConv ?: return@GlassDialog
                renamingConv = null
                scope.launch { container.chatRepository.renameConversation(target.id, renameInput) }
            }
        ) {
            GlassTextField(
                value = renameInput,
                onValueChange = { renameInput = it },
                label = "Judul Percakapan"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp)
    ) {
        // Top Chat Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Assistant", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showModelSheet = true }
                ) {
                    Text(
                        text = "${settings.activeProvider.displayName} • ${settings.activeModel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.Tune, contentDescription = "Pilih Model", tint = CyanAccent, modifier = Modifier.size(14.dp))
                }
            }
            Row {
                IconButton(onClick = { showHistorySheet = true }, modifier = Modifier.testTag("chat_history_btn")) {
                    Icon(Icons.Rounded.History, contentDescription = "Riwayat Chat", tint = PureWhite)
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            container.chatRepository.createNewConversation("Percakapan Baru", settings)
                        }
                    },
                    modifier = Modifier.testTag("chat_new_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Chat Baru", tint = CyanAccent)
                }
            }
        }

        // Context Integration Action Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiContextAction.entries.forEach { action ->
                val selected = selectedAction == action
                FilterChip(
                    selected = selected,
                    onClick = { selectedAction = if (selected) null else action },
                    label = { Text(action.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricPurple.copy(alpha = 0.35f),
                        selectedLabelColor = PureWhite
                    )
                )
            }
        }

        // Chat Message List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanAccent)
                            Spacer(Modifier.width(10.dp))
                            Text("Percakapan Tersinkronisasi", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Semua pesan di halaman ini terhubung dengan Floating Panel menggunakan database dan Conversation ID yang sama. Anda juga dapat melampirkan gambar melalui Photo Picker.",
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
                    onRegenerate = if (msg.role == "assistant") {
                        { container.chatRepository.regenerateLastAssistantMessage(settings) }
                    } else null
                )
            }

            if (streamingText != null) {
                item(key = "main_streaming") {
                    LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyanAccent, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("AI sedang menyusun jawaban...", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                        }
                        if (streamingText!!.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            MarkdownText(markdown = streamingText!!)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = chatError != null) {
            LiquidGlassCard(contentPadding = PaddingValues(10.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = chatError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFF87171)
                )
            }
        }

        if (attachedBitmap != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CyanAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .clickable { attachedBitmap = null }
            ) {
                Text(
                    text = "1 Gambar terlampir (ketuk untuk lepas)",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Input Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DeepNavy)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Lampirkan gambar", tint = CyanAccent)
            }

            Box(modifier = Modifier.weight(1f)) {
                GlassTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = selectedAction?.let { "${it.label}: masukkan teks..." } ?: "Tulis pesan untuk AI...",
                    singleLine = false,
                    maxLines = 4,
                    testTag = "main_chat_input"
                )
            }

            if (isGenerating) {
                IconButton(
                    onClick = { container.chatRepository.stopGeneration() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                        .testTag("main_chat_stop_btn")
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Hentikan", tint = PureWhite)
                }
            } else {
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            val prompt = if (selectedAction != null) {
                                "${selectedAction!!.instructionPrefix}\n\n${inputText.trim()}"
                            } else {
                                inputText.trim()
                            }
                            container.chatRepository.sendMessage(
                                promptText = prompt,
                                source = if (attachedBitmap != null) MessageSource.GALLERY_VISION else MessageSource.USER_INPUT,
                                attachedBitmap = attachedBitmap,
                                settings = settings
                            )
                            inputText = ""
                            attachedBitmap = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElectricPurple)
                        .testTag("main_chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim pesan", tint = PureWhite)
                }
            }
        }
    }
}
