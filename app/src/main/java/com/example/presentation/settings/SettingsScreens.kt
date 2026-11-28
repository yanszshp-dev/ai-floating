package com.example.presentation.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.di.AppContainer
import com.example.core.theme.AmberWarning
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.EmeraldSuccess
import com.example.core.theme.GlassBorderBright
import com.example.core.theme.MidnightBlack
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassDialog
import com.example.core.ui.GlassSlider
import com.example.core.ui.GlassTextField
import com.example.core.ui.LiquidFloatingBubble
import com.example.core.ui.LiquidGlassBackground
import com.example.core.ui.LiquidGlassCard
import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.BubbleTheme
import com.example.domain.model.SupportedAiModels
import com.example.service.FloatingBubbleService
import kotlinx.coroutines.launch

@Composable
fun BubbleCustomizationScreen(
    container: AppContainer,
    settings: AppSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showOverlayPrompt by remember { mutableStateOf(false) }

    if (showOverlayPrompt) {
        GlassDialog(
            onDismissRequest = { showOverlayPrompt = false },
            title = "Izin Overlay Diperlukan",
            confirmText = "Buka Pengaturan",
            onConfirm = {
                showOverlayPrompt = false
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        ) {
            Text(
                text = "Berikan izin tampil di atas aplikasi lain untuk menguji Floating Bubble langsung di layar Anda.",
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
            Text("Kustomisasi Bubble", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
            Text("12 tema animasi liquid glass, ukuran, transparansi, dan mode incognito", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
        }

        // Live Preview Card
        item {
            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pratinjau Langsung", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Spacer(Modifier.height(4.dp))
                        Text("Tema: ${settings.bubbleTheme.displayName}", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                        Text(settings.bubbleTheme.subtitle, style = MaterialTheme.typography.bodySmall, color = SoftGray)
                        Spacer(Modifier.height(10.dp))
                        GlassButton(
                            text = "Tampilkan Bubble di Layar",
                            icon = Icons.Rounded.BubbleChart,
                            onClick = {
                                if (Settings.canDrawOverlays(context)) {
                                    FloatingBubbleService.startBubble(context)
                                } else {
                                    showOverlayPrompt = true
                                }
                            },
                            testTag = "customize_test_bubble_btn"
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MidnightBlack.copy(alpha = 0.7f))
                            .border(1.dp, GlassBorderBright.copy(alpha = 0.3f), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidFloatingBubble(
                            theme = settings.bubbleTheme,
                            sizeDp = settings.bubbleSizeDp.dp,
                            opacityPercent = settings.opacityPercent,
                            incognitoMode = settings.incognitoMode,
                            animationEnabled = settings.animationEnabled
                        )
                    }
                }
            }
        }

        // Size, Opacity & Toggles
        item {
            LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                GlassSlider(
                    label = "Ukuran Floating Bubble",
                    value = settings.bubbleSizeDp.toFloat(),
                    onValueChange = { scope.launch { container.settingsDataStore.updateBubbleSize(it.toInt()) } },
                    valueRange = 48f..88f,
                    valueLabel = "${settings.bubbleSizeDp} dp",
                    testTag = "bubble_size_slider"
                )
                Spacer(Modifier.height(12.dp))
                GlassSlider(
                    label = "Transparansi Bubble & Panel",
                    value = settings.opacityPercent.toFloat(),
                    onValueChange = { scope.launch { container.settingsDataStore.updateOpacity(it.toInt()) } },
                    valueRange = 10f..100f,
                    valueLabel = "${settings.opacityPercent}%",
                    testTag = "bubble_opacity_slider"
                )
                Spacer(Modifier.height(8.dp))
                GlassButton(
                    text = "Reset Transparansi (90%)",
                    icon = Icons.Rounded.Refresh,
                    onClick = { scope.launch { container.settingsDataStore.resetOpacity() } },
                    isPrimary = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = CyanAccent)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Mode Incognito", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("Bubble mengecil, lebih transparan, animasi minimal", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                        }
                    }
                    Switch(
                        checked = settings.incognitoMode,
                        onCheckedChange = { scope.launch { container.settingsDataStore.setIncognitoMode(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple),
                        modifier = Modifier.testTag("customize_incognito_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Animation, contentDescription = null, tint = ElectricPurple)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Animasi Halus Bubble", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("Aktifkan denyut cahaya dan rotasi tema", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                        }
                    }
                    Switch(
                        checked = settings.animationEnabled,
                        onCheckedChange = { scope.launch { container.settingsDataStore.setAnimationEnabled(it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple),
                        modifier = Modifier.testTag("customize_animation_switch")
                    )
                }
            }
        }

        // 12 Bubble Themes Grid
        item {
            Text("Pilih 12 Tema Bubble", style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BubbleTheme.entries.chunked(3).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            val selected = settings.bubbleTheme == theme
                            LiquidGlassCard(
                                highlightBorder = selected,
                                onClick = { scope.launch { container.settingsDataStore.updateBubbleTheme(theme) } },
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bubble_theme_${theme.name}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    LiquidFloatingBubble(
                                        theme = theme,
                                        sizeDp = 52.dp,
                                        opacityPercent = 100,
                                        incognitoMode = false,
                                        animationEnabled = true
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = theme.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) CyanAccent else PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = theme.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftGray,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
fun SettingsScreen(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOutComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showCredentialDialog by remember { mutableStateOf(false) }
    var baseUrlInput by remember(settings.customBaseUrl, settings.activeProvider) {
        mutableStateOf(settings.customBaseUrl.ifBlank { settings.activeProvider.defaultBaseUrl })
    }
    var apiKeyInput by remember(settings.customApiKey) { mutableStateOf(settings.customApiKey) }
    var customModelInput by remember(settings.activeModel) { mutableStateOf(settings.activeModel) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    if (showCredentialDialog) {
        GlassDialog(
            onDismissRequest = { showCredentialDialog = false },
            title = "Konfigurasi API Provider Eksternal",
            confirmText = "Simpan",
            onConfirm = {
                showCredentialDialog = false
                scope.launch {
                    container.settingsDataStore.updateCustomCredentials(baseUrlInput, apiKeyInput)
                    if (customModelInput.isNotBlank()) {
                        container.settingsDataStore.updateAiConfig(settings.activeProvider, customModelInput.trim())
                    }
                    feedbackMessage = "Konfigurasi API disimpan secara lokal di DataStore."
                }
            }
        ) {
            Text(
                text = "Gunakan hanya jika Anda memilih provider pihak ketiga berbayar (OpenAI, Anthropic, DeepSeek, atau Backend Proxy). 'AI Gratis (Internet Langsung)' dan Gemini bawaan berjalan langsung tanpa API key atau server pribadi.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
            Spacer(Modifier.height(10.dp))
            GlassTextField(
                value = baseUrlInput,
                onValueChange = { baseUrlInput = it },
                label = "Base URL Endpoint",
                placeholder = settings.activeProvider.defaultBaseUrl
            )
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = customModelInput,
                onValueChange = { customModelInput = it },
                label = "Model ID",
                placeholder = settings.activeProvider.defaultModel
            )
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = "API Key Pribadi (Opsional)",
                visualTransformation = PasswordVisualTransformation()
            )
        }
    }

    LiquidGlassBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                    }
                    Text("Pengaturan Aplikasi", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                }
            }

            if (feedbackMessage != null) {
                item {
                    LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(feedbackMessage!!, style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                        }
                    }
                }
            }

            // AI Provider & Model
            item {
                LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Text("Provider & Model AI", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(Modifier.height(10.dp))

                    AiProvider.entries.forEach { provider ->
                        val selected = settings.activeProvider == provider
                        LiquidGlassCard(
                            highlightBorder = selected,
                            onClick = {
                                scope.launch {
                                    val defaultModel = SupportedAiModels.modelsFor(provider).first().id
                                    container.settingsDataStore.updateAiConfig(provider, defaultModel)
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(provider.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text(provider.description, style = MaterialTheme.typography.bodySmall, color = SoftGray)
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (provider.requiresUserApiKey) AmberWarning.copy(alpha = 0.2f) else EmeraldSuccess.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = when {
                                            provider == AiProvider.FREE_INTERNET -> "Gratis"
                                            provider.requiresUserApiKey -> "Kustom"
                                            else -> "Siap"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (provider.requiresUserApiKey) AmberWarning else EmeraldSuccess,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Model Aktif untuk ${settings.activeProvider.displayName}", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SupportedAiModels.modelsFor(settings.activeProvider).forEach { model ->
                            val active = settings.activeModel == model.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) ElectricPurple.copy(alpha = 0.38f) else DeepNavy,
                                border = BorderStroke(1.dp, if (active) CyanAccent else GlassBorderBright.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        container.settingsDataStore.updateAiConfig(settings.activeProvider, model.id)
                                    }
                                }
                            ) {
                                Text(
                                    text = model.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) PureWhite else SoftGray,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    GlassButton(
                        text = "Konfigurasi API Key / Proxy Eksternal",
                        icon = Icons.Rounded.Key,
                        onClick = { showCredentialDialog = true },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_api_config_btn"
                    )
                }
            }

            // OCR & Scanner settings
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    GlassSlider(
                        label = "Interval Pemindaian Auto Kerjakan OCR",
                        value = settings.ocrIntervalSeconds.toFloat(),
                        onValueChange = { scope.launch { container.settingsDataStore.updateOcrInterval(it.toInt()) } },
                        valueRange = 2f..10f,
                        valueLabel = "${settings.ocrIntervalSeconds} detik",
                        testTag = "settings_ocr_interval_slider"
                    )
                }
            }

            // Data & Privacy cleanup
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = CyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Text("Manajemen Data & Privasi", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        text = "Hapus Riwayat Scan OCR",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = {
                            scope.launch {
                                container.scanRepository.clearScans()
                                feedbackMessage = "Riwayat scan OCR telah dibersihkan."
                            }
                        },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Hapus Riwayat Terjemahan",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = {
                            scope.launch {
                                container.translatorRepository.clearTranslations()
                                feedbackMessage = "Riwayat terjemahan telah dibersihkan."
                            }
                        },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Emergency Stop Semua Layanan",
                        icon = Icons.Rounded.PowerSettingsNew,
                        onClick = {
                            FloatingBubbleService.emergencyStop(context)
                            feedbackMessage = "Semua overlay, OCR, dan layanan dihentikan."
                        },
                        isDanger = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_emergency_stop_btn"
                    )
                }
            }

            // Account & Developer
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    GlassButton(
                        text = "Profil Pengguna",
                        icon = Icons.Rounded.Person,
                        onClick = onOpenProfile,
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Tentang Developer (Yansz)",
                        icon = Icons.Rounded.Info,
                        onClick = onOpenAbout,
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_about_btn"
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        text = "Keluar Akun (Logout)",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = {
                            FloatingBubbleService.emergencyStop(context)
                            scope.launch {
                                container.chatRepository.clearAllUserData()
                                container.settingsDataStore.clearAllUserCredentials()
                                container.localAuthRepository.logout()
                                onSignOutComplete()
                            }
                        },
                        isDanger = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_logout_btn"
                    )
                }
            }
        }
    }
}

@Composable
fun AboutDeveloperScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    fun openExternalLink(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                }
                Text("Tentang Aplikasi & Developer", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
            }

            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(20.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_icon_foreground),
                        contentDescription = "Logo Floating Bubble AI Assistant",
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.5.dp, Brush.linearGradient(listOf(ElectricPurple, CyanAccent)), RoundedCornerShape(22.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Floating Bubble AI Assistant", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text("Versi 1.0 • Dark Liquid Glass Architecture", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Asisten produktivitas dan belajar mengambang berbasis Kotlin, Jetpack Compose, Firebase AI Logic, ML Kit OCR, dan Cloud Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftGray
                    )
                }
            }

            LiquidGlassCard(contentPadding = PaddingValues(18.dp)) {
                Text("Identitas Developer", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Spacer(Modifier.height(8.dp))
                Text("Developer: Yansz", style = MaterialTheme.typography.titleSmall, color = CyanAccent)
                Spacer(Modifier.height(12.dp))

                GlassButton(
                    text = "Instagram: @ysz_the_worker_dev",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = { openExternalLink("https://www.instagram.com/ysz_the_worker_dev/") },
                    isPrimary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "about_instagram_btn"
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = "TikTok: @newdevnlb",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = { openExternalLink("https://www.tiktok.com/@newdevnlb") },
                    isPrimary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "about_tiktok_btn"
                )
            }

            LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("Transparansi & Keamanan Sistem", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "• Pembacaan layar Auto Kerjakan dan Crop Area Scan menggunakan Layanan Aksesibilitas atas persetujuan Anda tanpa mentransmisikan layar.\n• AI default berjalan gratis langsung lewat koneksi internet tanpa memerlukan server pribadi atau API key.\n• Galeri menggunakan Android Photo Picker tanpa meminta akses penyimpanan luas.\n• Mode Incognito hanya mengecilkan dan memudarkan tampilan bubble tanpa menyembunyikan notifikasi layanan sistem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftGray
                )
            }
        }
    }
}
