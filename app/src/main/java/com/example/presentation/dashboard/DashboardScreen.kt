package com.example.presentation.dashboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.database.LocalUserEntity
import com.example.core.di.AppContainer
import com.example.core.theme.AmberWarning
import com.example.core.theme.CyanAccent
import com.example.core.theme.ElectricPurple
import com.example.core.theme.EmeraldSuccess
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassDialog
import com.example.core.ui.LiquidFloatingBubble
import com.example.core.ui.LiquidGlassCard
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatConversation
import com.example.domain.model.ScanHistoryItem
import com.example.domain.model.ServiceStatusState
import com.example.service.FloatingBubbleService
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    container: AppContainer,
    currentUser: LocalUserEntity?,
    settings: AppSettings,
    serviceStatus: ServiceStatusState,
    conversations: List<ChatConversation>,
    scans: List<ScanHistoryItem>,
    onOpenProfile: () -> Unit,
    onOpenChat: (String?) -> Unit,
    onOpenTools: (String) -> Unit,
    onOpenBubbleCustomization: () -> Unit,
    onOpenThemeStudio: () -> Unit = {},
    onOpenGestureControl: () -> Unit = {},
    onOpenQuickTools: () -> Unit = {},
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var showOverlayExplainDialog by remember { mutableStateOf(false) }
    var showAccessibilityExplainDialog by remember { mutableStateOf(false) }
    var showEmergencyConfirmDialog by remember { mutableStateOf(false) }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        hasOverlayPermission = Settings.canDrawOverlays(context)
        if (hasOverlayPermission) {
            FloatingBubbleService.startBubble(context)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        if (Settings.canDrawOverlays(context)) {
            FloatingBubbleService.startBubble(context)
        } else {
            showOverlayExplainDialog = true
        }
    }

    fun activateFloatingBubble() {
        hasOverlayPermission = Settings.canDrawOverlays(context)
        if (!hasOverlayPermission) {
            showOverlayExplainDialog = true
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        FloatingBubbleService.startBubble(context)
    }

    if (showOverlayExplainDialog) {
        GlassDialog(
            onDismissRequest = { showOverlayExplainDialog = false },
            title = "Izin Tampil di Atas Aplikasi Lain",
            confirmText = "Buka Pengaturan",
            onConfirm = {
                showOverlayExplainDialog = false
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                overlayPermissionLauncher.launch(intent)
            }
        ) {
            Text(
                text = "Floating Bubble AI membutuhkan izin 'Tampilkan di atas aplikasi lain' (SYSTEM_ALERT_WINDOW) agar bubble interaktif dan panel AI dapat digunakan tanpa berpindah aplikasi. Layanan berjalan secara transparan dengan notifikasi aktif.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    if (showAccessibilityExplainDialog) {
        GlassDialog(
            onDismissRequest = { showAccessibilityExplainDialog = false },
            title = "Aktifkan Layanan Aksesibilitas",
            confirmText = "Buka Aksesibilitas",
            onConfirm = {
                showAccessibilityExplainDialog = false
                container.accessibilityScanManager.openAccessibilitySettings()
            }
        ) {
            Text(
                text = "Agar pemindaian berjalan tanpa transmisi layar, aktifkan Layanan Aksesibilitas 'Floating Bubble AI Scanner'. Layanan ini hanya membaca teks soal atau area crop saat Anda menekan Auto Kerjakan atau Crop Scan.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    if (showEmergencyConfirmDialog) {
        GlassDialog(
            onDismissRequest = { showEmergencyConfirmDialog = false },
            title = "Aktifkan Emergency Stop?",
            confirmText = "Hentikan Semua",
            isDanger = true,
            onConfirm = {
                showEmergencyConfirmDialog = false
                FloatingBubbleService.emergencyStop(context)
            }
        ) {
            Text(
                text = "Tindakan ini akan langsung menghentikan Floating Service, menutup semua overlay, menghentikan pembacaan dokumen, dan membatalkan pemindaian layar.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Halo, ${currentUser?.displayName?.ifBlank { currentUser.username } ?: "Explorer"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${currentUser?.username ?: "user"} • AI: ${settings.activeModel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("dashboard_settings_btn")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan", tint = SoftGray)
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ElectricPurple.copy(alpha = 0.25f))
                            .border(1.5.dp, CyanAccent, CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("dashboard_profile_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "Profil Pengguna", tint = PureWhite)
                    }
                }
            }
        }

        // Hero Floating Bubble Control Card
        item {
            LiquidGlassCard(
                highlightBorder = true,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_nebula),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize().alpha(0.32f)
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    label = if (serviceStatus.bubbleRunning) "Floating Bubble Aktif" else "Layanan Siaga",
                                    color = if (serviceStatus.bubbleRunning) EmeraldSuccess else AmberWarning
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Pusat Kontrol Bubble", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                Text(
                                    text = "Tema: ${settings.bubbleTheme.displayName} • Opasitas ${settings.opacityPercent}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftGray
                                )
                            }
                            LiquidFloatingBubble(
                                theme = settings.bubbleTheme,
                                sizeDp = 64.dp,
                                opacityPercent = settings.opacityPercent,
                                incognitoMode = settings.incognitoMode,
                                animationEnabled = settings.animationEnabled
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassButton(
                                text = if (serviceStatus.bubbleRunning) "Buka Panel" else "Aktifkan Bubble",
                                icon = Icons.Rounded.BubbleChart,
                                onClick = {
                                    if (serviceStatus.bubbleRunning) {
                                        context.startService(
                                            Intent(context, FloatingBubbleService::class.java).apply {
                                                action = FloatingBubbleService.ACTION_OPEN_PANEL
                                            }
                                        )
                                    } else {
                                        activateFloatingBubble()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "activate_bubble_button"
                            )
                            GlassButton(
                                text = "Emergency Stop",
                                icon = Icons.Rounded.PowerSettingsNew,
                                onClick = { showEmergencyConfirmDialog = true },
                                isDanger = true,
                                modifier = Modifier.weight(1f),
                                testTag = "dashboard_emergency_stop_button"
                            )
                        }
                    }
                }
            }
        }

        // Quick Incognito Strip
        item {
            LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = CyanAccent)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Mode Incognito Bubble", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("Bubble mengecil & transparan tanpa menyembunyikan notifikasi sistem", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                        }
                    }
                    Switch(
                        checked = settings.incognitoMode,
                        onCheckedChange = { scope.launch { container.settingsDataStore.setIncognitoMode(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple),
                        modifier = Modifier.testTag("dashboard_incognito_switch")
                    )
                }
            }
        }

        // Full Productivity Tools Grid (Original + All 9 New Features)
        item {
            Text("Alat Produktivitas & Studio", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Spacer(Modifier.height(8.dp))
            val tools = listOf(
                Triple("AI Chat", Icons.Rounded.AutoAwesome) { onOpenChat(null) },
                Triple("Auto Kerjakan", Icons.Rounded.Psychology) {
                    if (!Settings.canDrawOverlays(context)) showOverlayExplainDialog = true
                    else if (!container.accessibilityScanManager.isAccessibilityReady()) showAccessibilityExplainDialog = true
                    else FloatingBubbleService.startAutoSolve(context)
                },
                Triple("Crop Scan", Icons.Rounded.Crop) {
                    if (!Settings.canDrawOverlays(context)) showOverlayExplainDialog = true
                    else if (!container.accessibilityScanManager.isAccessibilityReady()) showAccessibilityExplainDialog = true
                    else FloatingBubbleService.openCropScan(context)
                },
                Triple("Smart Clipboard", Icons.Rounded.ContentPaste) { onOpenTools("clipboard") },
                Triple("Quick Notes", Icons.Rounded.EditNote) { onOpenTools("notes") },
                Triple("Kalkulator", Icons.Rounded.Calculate) { onOpenTools("calculator") },
                Triple("Dokumen AI", Icons.Rounded.Description) { onOpenTools("documents") },
                Triple("App Launcher", Icons.Rounded.Apps) { onOpenTools("launcher") },
                Triple("Buka AI", Icons.Rounded.Public) { onOpenTools("open_ai") },
                Triple("Translator", Icons.Rounded.Translate) { onOpenTools("translator") },
                Triple("Gallery", Icons.Rounded.PhotoLibrary) { onOpenTools("gallery") },
                Triple("Browser", Icons.Rounded.OpenInBrowser) { onOpenTools("browser") },
                Triple("Theme Studio", Icons.Rounded.Palette) { onOpenThemeStudio() },
                Triple("Kontrol Gestur", Icons.Rounded.Gesture) { onOpenGestureControl() },
                Triple("Quick Tools", Icons.Rounded.Tune) { onOpenQuickTools() },
                Triple("12 Bubble", Icons.Rounded.Style) { onOpenBubbleCustomization() }
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tools.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (title, icon, action) ->
                            LiquidGlassCard(
                                onClick = action,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.weight(1f).testTag("tool_card_${title.lowercase().replace(" ", "_")}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(ElectricPurple.copy(alpha = 0.35f), CyanAccent.copy(alpha = 0.25f))
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = title, tint = CyanAccent, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Synchronized AI Chats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Riwayat AI Chat Tersinkron", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    modifier = Modifier.clickable { onOpenChat(null) }
                )
            }
        }

        if (conversations.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Belum ada percakapan AI. Mulai chat dari sini atau dari Floating Bubble—riwayat langsung tersinkron.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray
                    )
                }
            }
        } else {
            items(conversations.take(3), key = { it.id }) { conv ->
                LiquidGlassCard(
                    onClick = { onOpenChat(conv.id) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                conv.lastMessagePreview.ifBlank { "${conv.messageCount} pesan" },
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recent OCR Scans
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Riwayat Scan OCR Terbaru", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Text(
                    text = "Buka Scanner",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    modifier = Modifier.clickable { onOpenTools("auto_solve") }
                )
            }
        }

        if (scans.isEmpty()) {
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "Belum ada riwayat Auto Kerjakan atau Crop Area Scan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray
                    )
                }
            }
        } else {
            items(scans.take(3), key = { it.id }) { scan ->
                LiquidGlassCard(
                    onClick = { onOpenTools("auto_solve") },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (scan.scanType == "CROP_SCAN") "Crop Area Scan" else "Auto Kerjakan OCR",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                            Text(
                                scan.extractedText,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}
