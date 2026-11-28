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
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.di.AppContainer
import com.example.core.theme.AmberWarning
import com.example.core.theme.CrimsonGlow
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
import com.example.domain.model.BiometricHardwareStatus
import com.example.domain.model.BubbleTheme
import com.example.domain.model.SupportedAiModels
import com.example.service.FloatingBubbleService
import kotlinx.coroutines.launch

@Composable
fun BubbleCustomizationScreen(
    container: AppContainer,
    settings: AppSettings,
    onOpenThemeStudio: () -> Unit = {},
    onOpenGestureControl: () -> Unit = {},
    onOpenQuickTools: () -> Unit = {}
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
            Text("Kustomisasi Bubble & Studio", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
            Text("12 tema animasi liquid glass, Theme Studio, kontrol gestur, dan alat cepat", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
        }

        // Shortcuts to Theme Studio, Gesture Control & Quick Tools
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassCard(
                    highlightBorder = true,
                    onClick = onOpenThemeStudio,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.weight(1f).testTag("bubble_open_theme_studio")
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("Theme Studio", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    Text("Warna & Blur", style = MaterialTheme.typography.labelSmall, color = SoftGray)
                }
                LiquidGlassCard(
                    onClick = onOpenGestureControl,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.weight(1f).testTag("bubble_open_gestures")
                ) {
                    Icon(Icons.Rounded.Gesture, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("Gestur", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    Text("Tap & Swipe", style = MaterialTheme.typography.labelSmall, color = SoftGray)
                }
                LiquidGlassCard(
                    onClick = onOpenQuickTools,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.weight(1f).testTag("bubble_open_quick_tools")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("Quick Tools", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    Text("Urutan Panel", style = MaterialTheme.typography.labelSmall, color = SoftGray)
                }
            }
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
    onOpenThemeStudio: () -> Unit = {},
    onOpenGestureControl: () -> Unit = {},
    onOpenQuickTools: () -> Unit = {},
    onOpenAbout: () -> Unit,
    onSignOutComplete: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    val currentUserId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()
    val biometricSummary by container.biometricAuthManager.stateSummary.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        container.biometricAuthManager.refreshState()
    }

    var showCredentialDialog by remember { mutableStateOf(false) }
    var baseUrlInput by remember(settings.customBaseUrl, settings.activeProvider) {
        mutableStateOf(settings.customBaseUrl.ifBlank { settings.activeProvider.defaultBaseUrl })
    }
    var apiKeyInput by remember(settings.customApiKey) { mutableStateOf(settings.customApiKey) }
    var customModelInput by remember(settings.activeModel) { mutableStateOf(settings.activeModel) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    // Biometric Enable Dialog State (Requires one-time password + BiometricPrompt)
    var showBiometricEnableDialog by remember { mutableStateOf(false) }
    var bioConfirmPassword by remember { mutableStateOf("") }
    var bioDialogError by remember { mutableStateOf<String?>(null) }

    // Logout choice dialog when fingerprint is active
    var showLogoutChoiceDialog by remember { mutableStateOf(false) }

    fun performLogout(keepBiometric: Boolean) {
        FloatingBubbleService.emergencyStop(context)
        scope.launch {
            if (!keepBiometric) {
                container.chatRepository.clearAllUserData()
                container.settingsDataStore.clearAllUserCredentials()
            }
            container.localAuthRepository.logout(keepBiometricEnabled = keepBiometric)
            onSignOutComplete()
        }
    }

    if (showLogoutChoiceDialog) {
        GlassDialog(
            onDismissRequest = { showLogoutChoiceDialog = false },
            title = "Keluar Akun (Logout)",
            confirmText = "Tetap Aktifkan Sidik Jari",
            onConfirm = {
                showLogoutChoiceDialog = false
                performLogout(keepBiometric = true)
            },
            dismissText = "Batal"
        ) {
            Text(
                text = "Login sidik jari sedang aktif untuk akun ini. Pilih cara keluar Anda:",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
            Spacer(Modifier.height(10.dp))
            GlassButton(
                text = "Hapus Semua Data Login & Keluar",
                icon = Icons.Rounded.DeleteSweep,
                isDanger = true,
                onClick = {
                    showLogoutChoiceDialog = false
                    performLogout(keepBiometric = false)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "logout_wipe_all_btn"
            )
        }
    }

    if (showBiometricEnableDialog) {
        GlassDialog(
            onDismissRequest = {
                showBiometricEnableDialog = false
                bioConfirmPassword = ""
                bioDialogError = null
            },
            title = "Aktifkan Login Sidik Jari",
            confirmText = "Verifikasi & Lanjut",
            onConfirm = {
                val uid = currentUserId
                if (uid.isNullOrBlank()) {
                    bioDialogError = "Sesi pengguna tidak ditemukan."
                    return@GlassDialog
                }
                if (activity == null) {
                    bioDialogError = "FragmentActivity dibutuhkan untuk BiometricPrompt."
                    return@GlassDialog
                }
                scope.launch {
                    val verify = container.localAuthRepository.verifyCurrentPassword(uid, bioConfirmPassword)
                    verify.onFailure { err ->
                        bioDialogError = err.message ?: "Password konfirmasi salah."
                    }.onSuccess { verifiedUser ->
                        showBiometricEnableDialog = false
                        bioConfirmPassword = ""
                        bioDialogError = null
                        container.biometricAuthManager.authenticate(
                            activity = activity,
                            title = "Verifikasi Sidik Jari",
                            subtitle = "Konfirmasi biometrik untuk @${verifiedUser.username}",
                            negativeButtonText = "Batal",
                            onSuccess = {
                                scope.launch {
                                    container.biometricAuthManager.enrollUnlockToken(
                                        userId = verifiedUser.userId,
                                        username = verifiedUser.username,
                                        passwordVersionMillis = verifiedUser.passwordChangedAtMillis
                                    )
                                    container.settingsDataStore.setBiometricEnabledFlag(true)
                                    feedbackMessage = "Login Sidik Jari aktif menggunakan Android Keystore!"
                                }
                            },
                            onFallbackToPassword = { reason ->
                                feedbackMessage = reason
                            }
                        )
                    }
                }
            }
        ) {
            Text(
                text = "Masukkan password akun Anda satu kali untuk memvalidasi aktivasi login sidik jari. Password mentah tidak pernah disimpan.",
                style = MaterialTheme.typography.bodySmall,
                color = SoftGray
            )
            Spacer(Modifier.height(10.dp))
            GlassTextField(
                value = bioConfirmPassword,
                onValueChange = { bioConfirmPassword = it },
                label = "Konfirmasi Password Akun",
                visualTransformation = PasswordVisualTransformation(),
                testTag = "biometric_enable_password_input"
            )
            if (bioDialogError != null) {
                Spacer(Modifier.height(6.dp))
                Text(bioDialogError!!, style = MaterialTheme.typography.bodySmall, color = CrimsonGlow)
            }
        }
    }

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

            // Fingerprint / Biometric Login Security Settings (Feature 2)
            item {
                LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = CyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keamanan & Login Sidik Jari", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                text = biometricSummary.statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (biometricSummary.isBiometricEnabled) EmeraldSuccess else CyanAccent
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(biometricSummary.detailMessage, style = MaterialTheme.typography.bodySmall, color = SoftGray)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Login dengan Sidik Jari", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Switch(
                            checked = biometricSummary.isBiometricEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    val status = container.biometricAuthManager.checkHardwareSecurity()
                                    if (status == BiometricHardwareStatus.READY) {
                                        bioDialogError = null
                                        bioConfirmPassword = ""
                                        showBiometricEnableDialog = true
                                    } else {
                                        container.biometricAuthManager.refreshState()
                                        feedbackMessage = container.biometricAuthManager.stateSummary.value.detailMessage
                                    }
                                } else {
                                    scope.launch {
                                        container.biometricAuthManager.clearEnrollment()
                                        container.settingsDataStore.setBiometricEnabledFlag(false)
                                        feedbackMessage = "Login sidik jari dinonaktifkan."
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple),
                            modifier = Modifier.testTag("settings_biometric_switch")
                        )
                    }

                    if (biometricSummary.hardwareStatus == BiometricHardwareStatus.NONE_ENROLLED ||
                        biometricSummary.hardwareStatus == BiometricHardwareStatus.DEVICE_INSECURE_NO_LOCK
                    ) {
                        Spacer(Modifier.height(8.dp))
                        GlassButton(
                            text = "Buka Pengaturan Sidik Jari Sistem",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = {
                                runCatching {
                                    context.startActivity(container.biometricAuthManager.buildEnrollSettingsIntent())
                                }
                            },
                            isPrimary = false,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "settings_biometric_enroll_btn"
                        )
                    }

                    if (biometricSummary.isBiometricEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassButton(
                                text = "Nonaktifkan",
                                onClick = {
                                    scope.launch {
                                        container.biometricAuthManager.clearEnrollment()
                                        container.settingsDataStore.setBiometricEnabledFlag(false)
                                        feedbackMessage = "Sidik jari dinonaktifkan."
                                    }
                                },
                                isPrimary = false,
                                modifier = Modifier.weight(1f),
                                testTag = "settings_disable_biometric_btn"
                            )
                            GlassButton(
                                text = "Hapus Data Login",
                                isDanger = true,
                                onClick = {
                                    scope.launch {
                                        container.biometricAuthManager.clearEnrollment()
                                        container.settingsDataStore.setBiometricEnabledFlag(false)
                                        container.settingsDataStore.setLoggedInUserId(null)
                                        feedbackMessage = "Data login tersimpan & token sidik jari telah dihapus."
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "settings_delete_saved_login_btn"
                            )
                        }
                    }
                }
            }

            // Theme Studio, Gesture Control & Quick Tools Links (Features 6, 8, 9)
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Studio Tampilan, Gestur & Quick Tools", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        text = "Buka Theme Studio (Preset & Opasitas Kaca)",
                        icon = Icons.Rounded.Palette,
                        onClick = onOpenThemeStudio,
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_theme_studio_btn"
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Kontrol Gestur Floating Bubble",
                        icon = Icons.Rounded.Gesture,
                        onClick = onOpenGestureControl,
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_gesture_control_btn"
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Custom Quick Tools (Urutan & Pin Panel)",
                        icon = Icons.Rounded.Tune,
                        onClick = onOpenQuickTools,
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_quick_tools_btn"
                    )
                }
            }

            // AI Provider & Model
            item {
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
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
                        Text("Kontrol Privasi & Pembersihan Data", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassButton(
                        text = "Hapus Riwayat Smart Clipboard",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = {
                            scope.launch {
                                container.clipboardRepository.clearAll()
                                feedbackMessage = "Riwayat clipboard lokal telah dibersihkan."
                            }
                        },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Hapus Cache Dokumen AI Reader",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = {
                            scope.launch {
                                container.documentRepository.clearCache()
                                feedbackMessage = "Cache dokumen AI telah dibersihkan."
                            }
                        },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Hapus Riwayat Kalkulator & Scan OCR",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = {
                            scope.launch {
                                container.calculatorRepository.clearHistory()
                                container.scanRepository.clearScans()
                                container.translatorRepository.clearTranslations()
                                feedbackMessage = "Riwayat kalkulator, scan OCR, dan terjemahan dibersihkan."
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
                            feedbackMessage = "Semua overlay, OCR, pembacaan dokumen, dan layanan dihentikan."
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
                            if (biometricSummary.isBiometricEnabled) {
                                showLogoutChoiceDialog = true
                            } else {
                                performLogout(keepBiometric = false)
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
                    Text("Versi 2.0 Ultimate • Dark Liquid Glass Architecture", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Asisten produktivitas dan belajar mengambang berbasis Kotlin, Jetpack Compose, Hilt, Room, DataStore, Android Keystore Biometric, dan ML Kit OCR.",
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
                    text = "• Smart Clipboard hanya membaca clipboard atas permintaan eksplisit Anda tanpa pemantauan latar belakang.\n• Login Sidik Jari menggunakan BiometricPrompt resmi Android + EncryptedSharedPreferences Android Keystore tanpa menyimpan sidik jari atau password mentah.\n• AI Document Reader & Gallery masing-masing menggunakan Storage Access Framework (SAF) dan Photo Picker tanpa izin penyimpanan luas.\n• Quick App Launcher hanya meminta intent aplikasi peluncur standar (<queries>), bukan QUERY_ALL_PACKAGES.\n• Pembacaan layar Auto Kerjakan dan Crop Area Scan menggunakan Layanan Aksesibilitas atas persetujuan Anda tanpa mentransmisikan layar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftGray
                )
            }
        }
    }
}
