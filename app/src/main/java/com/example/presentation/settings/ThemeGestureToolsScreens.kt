package com.example.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.di.AppContainer
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.EmeraldSuccess
import com.example.core.theme.FloatingBubbleAITheme
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.MidnightBlack
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassDialog
import com.example.core.ui.GlassSlider
import com.example.core.ui.LiquidGlassBackground
import com.example.core.ui.LiquidGlassCard
import com.example.domain.model.AppSettings
import com.example.domain.model.BubbleGestureAction
import com.example.domain.model.CustomThemeConfig
import com.example.domain.model.FloatingTool
import com.example.domain.model.GestureControlConfig
import com.example.domain.model.QuickToolsConfig
import com.example.domain.model.ThemePresets
import kotlinx.coroutines.launch
import kotlin.math.abs

private val STUDIO_COLOR_SWATCHES = listOf(
    0xFF8B5CF6L to "Electric Purple",
    0xFF06B6D4L to "Cyan",
    0xFF3B82F6L to "Neon Blue",
    0xFF10B981L to "Emerald",
    0xFF22D3EEL to "Aqua Teal",
    0xFFF59E0BL to "Amber Gold",
    0xFFEC4899L to "Magenta",
    0xFFFB7185L to "Rose Glow",
    0xFF6366F1L to "Indigo",
    0xFFE2E8F0L to "Titanium"
)

@Composable
fun ThemeStudioScreen(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit
) {
    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("theme_studio_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                }
                Column {
                    Text("Theme Studio", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    Text("Atur warna glow, kaca buram, refleksi & kontras global", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                }
            }
            Spacer(Modifier.height(10.dp))
            ThemeStudioView(container = container, settings = settings)
        }
    }
}

@Composable
fun ThemeStudioView(
    container: AppContainer,
    settings: AppSettings
) {
    val scope = rememberCoroutineScope()
    var draft by remember(settings.themeConfig) { mutableStateOf(settings.themeConfig) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Preview wrapped in draft theme!
        FloatingBubbleAITheme(themeConfig = draft) {
            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(14.dp)) {
                Text("Pratinjau Live Liquid Glass", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tema ini langsung diterapkan di Aplikasi Utama dan seluruh Panel Bubble Mengambang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Terapkan & Simpan",
                        icon = Icons.Rounded.Save,
                        onClick = {
                            scope.launch {
                                container.settingsDataStore.updateThemeConfig(draft)
                                feedback = "Tema berhasil diterapkan secara global!"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "theme_studio_save_btn"
                    )
                    GlassButton(
                        text = "Default",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            val def = CustomThemeConfig()
                            draft = def
                            scope.launch {
                                container.settingsDataStore.resetThemeConfig()
                                feedback = "Tema dikembalikan ke Midnight Liquid default."
                            }
                        },
                        isPrimary = false,
                        modifier = Modifier.weight(0.55f),
                        testTag = "theme_studio_reset_btn"
                    )
                }
            }
        }

        if (feedback != null) {
            Text(feedback!!, style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
        }

        // 6 Presets
        Text("6 Preset Liquid Glass", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemePresets.all.forEach { preset ->
                val selected = draft.presetId == preset.id
                LiquidGlassCard(
                    highlightBorder = selected,
                    onClick = {
                        draft = preset.config
                        feedback = null
                    },
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.width(150.dp).testTag("theme_preset_${preset.id}")
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(Color(preset.config.primaryGlowArgb)))
                        Box(Modifier.size(14.dp).clip(CircleShape).background(Color(preset.config.accentArgb)))
                        Box(Modifier.size(14.dp).clip(CircleShape).background(Color(preset.config.secondaryArgb)))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(preset.name, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = SoftGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Color Swatch Pickers
        LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Palet Warna Kustom", style = MaterialTheme.typography.titleSmall, color = PureWhite)
            }
            Spacer(Modifier.height(10.dp))
            ColorSwatchRow("Primary Glow", draft.primaryGlowArgb) {
                draft = draft.copy(presetId = "custom", primaryGlowArgb = it)
            }
            Spacer(Modifier.height(8.dp))
            ColorSwatchRow("Accent Color", draft.accentArgb) {
                draft = draft.copy(presetId = "custom", accentArgb = it)
            }
            Spacer(Modifier.height(8.dp))
            ColorSwatchRow("Secondary Glow", draft.secondaryArgb) {
                draft = draft.copy(presetId = "custom", secondaryArgb = it)
            }
        }

        // Optical & Glass Sliders
        LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
            GlassSlider(
                label = "Opasitas Kaca (Glass Opacity)",
                value = draft.glassOpacity,
                onValueChange = { draft = draft.copy(presetId = "custom", glassOpacity = it) },
                valueRange = 0.35f..0.98f,
                valueLabel = "${(draft.glassOpacity * 100).toInt()}%"
            )
            GlassSlider(
                label = "Intensitas Blur (Fallback otomatis < Android 12)",
                value = draft.blurIntensity,
                onValueChange = { draft = draft.copy(presetId = "custom", blurIntensity = it) },
                valueRange = 0f..28f,
                valueLabel = "${draft.blurIntensity.toInt()} dp"
            )
            GlassSlider(
                label = "Intensitas Refleksi Kaca",
                value = draft.reflectionIntensity,
                onValueChange = { draft = draft.copy(presetId = "custom", reflectionIntensity = it) },
                valueRange = 0.02f..0.42f,
                valueLabel = "${(draft.reflectionIntensity * 100).toInt()}%"
            )
            GlassSlider(
                label = "Kecerahan Garis Tepi (Border)",
                value = draft.borderBrightness,
                onValueChange = { draft = draft.copy(presetId = "custom", borderBrightness = it) },
                valueRange = 0.15f..0.95f,
                valueLabel = "${(draft.borderBrightness * 100).toInt()}%"
            )
            GlassSlider(
                label = "Kekuatan Bayangan Glow",
                value = draft.shadowStrength,
                onValueChange = { draft = draft.copy(presetId = "custom", shadowStrength = it) },
                valueRange = 0f..22f,
                valueLabel = "${draft.shadowStrength.toInt()} dp"
            )

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = CyanAccent)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Teks Kontras Tinggi", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text("Meningkatkan keterbacaan teks sekunder untuk aksesibilitas", style = MaterialTheme.typography.labelSmall, color = SoftGray)
                    }
                }
                Switch(
                    checked = draft.highContrastText,
                    onCheckedChange = { draft = draft.copy(highContrastText = it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple)
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedArgb: Long,
    onSelect: (Long) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SoftGray)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            STUDIO_COLOR_SWATCHES.forEach { (argb, name) ->
                val selected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) PureWhite else GlassBorderSubtle, CircleShape)
                        .clickable { onSelect(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = name, tint = MidnightBlack, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

private enum class GestureSlot(val label: String) {
    SINGLE_TAP("Ketuk Sekali (Single Tap)"),
    DOUBLE_TAP("Ketuk Ganda (Double Tap)"),
    LONG_PRESS("Tahan Lama (Long Press)"),
    SWIPE_UP("Geser Cepat ke Atas"),
    SWIPE_DOWN("Geser Cepat ke Bawah"),
    SWIPE_LEFT("Geser Cepat ke Kiri"),
    SWIPE_RIGHT("Geser Cepat ke Kanan")
}

@Composable
fun GestureControlScreen(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit
) {
    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("gesture_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                }
                Column {
                    Text("Kontrol Gestur Bubble", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    Text("Atur aksi ketuk, tahan, dan swipe cepat tanpa bentrok dengan geser posisi", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                }
            }
            Spacer(Modifier.height(10.dp))
            GestureControlView(container = container, settings = settings)
        }
    }
}

@Composable
fun GestureControlView(
    container: AppContainer,
    settings: AppSettings
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var config by remember(settings.gestureConfig) { mutableStateOf(settings.gestureConfig) }
    var editingSlot by remember { mutableStateOf<GestureSlot?>(null) }
    var previewLog by remember { mutableStateOf("Uji ketuk, ketuk ganda, tahan, atau geser cepat di area ini.") }

    fun saveConfig(next: GestureControlConfig) {
        config = next
        scope.launch { container.settingsDataStore.updateGestureConfig(next) }
    }

    fun actionFor(slot: GestureSlot): BubbleGestureAction = when (slot) {
        GestureSlot.SINGLE_TAP -> config.singleTap
        GestureSlot.DOUBLE_TAP -> config.doubleTap
        GestureSlot.LONG_PRESS -> config.longPress
        GestureSlot.SWIPE_UP -> config.swipeUp
        GestureSlot.SWIPE_DOWN -> config.swipeDown
        GestureSlot.SWIPE_LEFT -> config.swipeLeft
        GestureSlot.SWIPE_RIGHT -> config.swipeRight
    }

    if (editingSlot != null) {
        val slot = editingSlot!!
        GlassDialog(
            onDismissRequest = { editingSlot = null },
            title = slot.label,
            confirmText = "Tutup",
            onConfirm = { editingSlot = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BubbleGestureAction.entries.forEach { action ->
                    val selected = actionFor(slot) == action
                    LiquidGlassCard(
                        highlightBorder = selected,
                        onClick = {
                            val updated = when (slot) {
                                GestureSlot.SINGLE_TAP -> config.copy(singleTap = action)
                                GestureSlot.DOUBLE_TAP -> config.copy(doubleTap = action)
                                GestureSlot.LONG_PRESS -> config.copy(longPress = action)
                                GestureSlot.SWIPE_UP -> config.copy(swipeUp = action)
                                GestureSlot.SWIPE_DOWN -> config.copy(swipeDown = action)
                                GestureSlot.SWIPE_LEFT -> config.copy(swipeLeft = action)
                                GestureSlot.SWIPE_RIGHT -> config.copy(swipeRight = action)
                            }
                            saveConfig(updated)
                            editingSlot = null
                        },
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Text(action.label, style = MaterialTheme.typography.titleSmall, color = if (selected) CyanAccent else PureWhite)
                        Text(action.description, style = MaterialTheme.typography.labelSmall, color = SoftGray)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Interactive Live Preview Pad & Tutorial
        LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = CyanAccent)
                Spacer(Modifier.width(8.dp))
                Text("Pad Uji Gestur Langsung", style = MaterialTheme.typography.titleSmall, color = PureWhite)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tips Tutorial: Seret pelan memindahkan posisi bubble di layar, sedangkan jentikan cepat memicu Swipe. Hanya area bubble yang menangkap sentuhan.",
                style = MaterialTheme.typography.labelSmall,
                color = SoftGray
            )
            Spacer(Modifier.height(10.dp))

            val thresholdPx = with(density) { config.swipeThresholdDp.dp.toPx() }
            var dragSumX by remember { mutableFloatStateOf(0f) }
            var dragSumY by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(DeepNavy, MidnightBlack)))
                    .border(1.dp, CyanAccent.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .pointerInput(config) {
                        detectTapGestures(
                            onTap = { previewLog = "Single Tap → ${config.singleTap.label}" },
                            onDoubleTap = { previewLog = "Double Tap → ${config.doubleTap.label}" },
                            onLongPress = { previewLog = "Long Press → ${config.longPress.label}" }
                        )
                    }
                    .pointerInput(config) {
                        detectDragGestures(
                            onDragStart = { dragSumX = 0f; dragSumY = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragSumX += dragAmount.x
                                dragSumY += dragAmount.y
                            },
                            onDragEnd = {
                                previewLog = when {
                                    abs(dragSumX) >= thresholdPx && abs(dragSumX) > abs(dragSumY) -> {
                                        if (dragSumX > 0) "Swipe Kanan → ${config.swipeRight.label}"
                                        else "Swipe Kiri → ${config.swipeLeft.label}"
                                    }
                                    abs(dragSumY) >= thresholdPx -> {
                                        if (dragSumY > 0) "Swipe Bawah → ${config.swipeDown.label}"
                                        else "Swipe Atas → ${config.swipeUp.label}"
                                    }
                                    else -> "Geser Posisi Halus (tidak memicu swipe)"
                                }
                            }
                        )
                    }
                    .testTag("gesture_preview_pad"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Rounded.Gesture, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(previewLog, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                }
            }
        }

        // Gesture Action Mappings
        GestureSlot.entries.forEach { slot ->
            val current = actionFor(slot)
            LiquidGlassCard(
                onClick = { editingSlot = slot },
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.testTag("gesture_slot_${slot.name}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot.label, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(current.label, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    }
                    Text("Ubah", style = MaterialTheme.typography.labelMedium, color = ElectricPurple)
                }
            }
        }

        // Sensitivity & Timing Sliders
        LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
            GlassSlider(
                label = "Ambang Jarak Swipe",
                value = config.swipeThresholdDp.toFloat(),
                onValueChange = { saveConfig(config.copy(swipeThresholdDp = it.toInt())) },
                valueRange = 28f..96f,
                valueLabel = "${config.swipeThresholdDp} dp"
            )
            GlassSlider(
                label = "Jeda Ketuk Ganda",
                value = config.doubleTapTimeoutMs.toFloat(),
                onValueChange = { saveConfig(config.copy(doubleTapTimeoutMs = it.toInt())) },
                valueRange = 180f..450f,
                valueLabel = "${config.doubleTapTimeoutMs} ms"
            )
            GlassSlider(
                label = "Durasi Tahan Lama",
                value = config.longPressTimeoutMs.toFloat(),
                onValueChange = { saveConfig(config.copy(longPressTimeoutMs = it.toInt())) },
                valueRange = 350f..900f,
                valueLabel = "${config.longPressTimeoutMs} ms"
            )
            Spacer(Modifier.height(8.dp))
            GlassButton(
                text = "Kembalikan Pengaturan Gestur Default",
                icon = Icons.Rounded.Refresh,
                onClick = {
                    val def = GestureControlConfig()
                    saveConfig(def)
                    previewLog = "Gestur dikembalikan ke konfigurasi default."
                },
                isPrimary = false,
                modifier = Modifier.fillMaxWidth(),
                testTag = "gesture_reset_btn"
            )
        }
    }
}

@Composable
fun QuickToolsManagerScreen(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit
) {
    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("quick_tools_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                }
                Column {
                    Text("Custom Quick Tools", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    Text("Susun urutan, pin favorit, sembunyikan alat & pilih tata letak panel", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                }
            }
            Spacer(Modifier.height(10.dp))
            QuickToolsManagerView(container = container, settings = settings)
        }
    }
}

@Composable
fun QuickToolsManagerView(
    container: AppContainer,
    settings: AppSettings
) {
    val scope = rememberCoroutineScope()
    val qt = settings.quickToolsConfig.validated()
    val orderedTools = remember(qt) {
        val visible = qt.visibleToolIds.mapNotNull { FloatingTool.fromName(it) }
        val hidden = FloatingTool.entries.filter { it.name !in qt.visibleToolIds }
        visible + hidden
    }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    fun saveQuickTools(next: QuickToolsConfig) {
        val validated = next.validated()
        scope.launch { container.settingsDataStore.updateQuickToolsConfig(validated) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Tata Letak Panel Ringkas (Compact)", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("Tampilkan strip ikon ringkas di panel mengambang", style = MaterialTheme.typography.labelSmall, color = SoftGray)
                        }
                    }
                    Switch(
                        checked = qt.isCompactPanel,
                        onCheckedChange = { compact ->
                            saveQuickTools(qt.copy(isCompactPanel = compact))
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyanAccent, checkedTrackColor = ElectricPurple),
                        modifier = Modifier.testTag("quick_tools_compact_switch")
                    )
                }

                if (qt.recentToolIds.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Terakhir Digunakan", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        qt.recentToolIds.mapNotNull { FloatingTool.fromName(it) }.forEach { recent ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DeepNavy,
                                border = BorderStroke(1.dp, GlassBorderSubtle)
                            ) {
                                Text(recent.label, style = MaterialTheme.typography.labelSmall, color = PureWhite, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = "Kembalikan Alat Default",
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        validationMessage = "Susunan alat dikembalikan ke standar."
                        scope.launch { container.settingsDataStore.resetQuickToolsConfig() }
                    },
                    isPrimary = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "quick_tools_reset_btn"
                )
            }
        }

        if (validationMessage != null) {
            item {
                Text(validationMessage!!, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
            }
        }

        items(orderedTools.size, key = { orderedTools[it].name }) { idx ->
            val tool = orderedTools[idx]
            val isVisible = tool.name in qt.visibleToolIds
            val isPinned = tool.name in qt.pinnedToolIds
            val visibleIdx = qt.visibleToolIds.indexOf(tool.name)

            LiquidGlassCard(
                highlightBorder = isPinned && isVisible,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.testTag("quick_tool_row_${tool.name}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = "Urutan alat",
                            tint = SoftGray,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isVisible) PureWhite else SoftGray
                            )
                            Text(
                                text = if (isVisible) tool.shortDesc else "Disembunyikan dari panel mengambang",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isVisible && visibleIdx > 0) {
                            IconButton(
                                onClick = {
                                    val mutable = qt.visibleToolIds.toMutableList()
                                    val prev = mutable[visibleIdx - 1]
                                    mutable[visibleIdx - 1] = mutable[visibleIdx]
                                    mutable[visibleIdx] = prev
                                    saveQuickTools(qt.copy(visibleToolIds = mutable))
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Naikkan ${tool.label}", tint = PureWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (isVisible && visibleIdx >= 0 && visibleIdx < qt.visibleToolIds.lastIndex) {
                            IconButton(
                                onClick = {
                                    val mutable = qt.visibleToolIds.toMutableList()
                                    val nextItem = mutable[visibleIdx + 1]
                                    mutable[visibleIdx + 1] = mutable[visibleIdx]
                                    mutable[visibleIdx] = nextItem
                                    saveQuickTools(qt.copy(visibleToolIds = mutable))
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Turunkan ${tool.label}", tint = PureWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                val nextPinned = if (isPinned) qt.pinnedToolIds - tool.name else (qt.pinnedToolIds + tool.name).distinct()
                                saveQuickTools(qt.copy(pinnedToolIds = nextPinned))
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (isPinned) "Lepas favorit" else "Jadikan favorit",
                                tint = if (isPinned) CyanAccent else SoftGray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isVisible && qt.visibleToolIds.size <= 1) {
                                    validationMessage = "Minimal 1 alat harus tetap aktif di panel mengambang."
                                } else {
                                    validationMessage = null
                                    val nextVisible = if (isVisible) qt.visibleToolIds - tool.name else (qt.visibleToolIds + tool.name).distinct()
                                    saveQuickTools(qt.copy(visibleToolIds = nextVisible))
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (isVisible) "Sembunyikan" else "Tampilkan",
                                tint = if (isVisible) EmeraldSuccess else SoftGray,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
