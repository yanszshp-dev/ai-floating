package com.example.domain.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
data class CustomThemeConfig(
    val presetId: String = "midnight_liquid",
    val primaryGlowArgb: Long = 0xFF8B5CF6,
    val accentArgb: Long = 0xFF06B6D4,
    val secondaryArgb: Long = 0xFF3B82F6,
    val glassOpacity: Float = 0.80f,
    val blurIntensity: Float = 16f,
    val reflectionIntensity: Float = 0.18f,
    val borderBrightness: Float = 0.45f,
    val shadowStrength: Float = 10f,
    val highContrastText: Boolean = false
)

data class ThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val config: CustomThemeConfig
)

object ThemePresets {
    val all = listOf(
        ThemePreset(
            id = "midnight_liquid",
            name = "Midnight Liquid",
            subtitle = "Electric Purple & Cyan",
            config = CustomThemeConfig(
                presetId = "midnight_liquid",
                primaryGlowArgb = 0xFF8B5CF6,
                accentArgb = 0xFF06B6D4,
                secondaryArgb = 0xFF3B82F6,
                glassOpacity = 0.80f,
                blurIntensity = 16f,
                reflectionIntensity = 0.18f,
                borderBrightness = 0.45f,
                shadowStrength = 10f
            )
        ),
        ThemePreset(
            id = "cyber_aurora",
            name = "Cyber Aurora",
            subtitle = "Emerald & Neon Teal",
            config = CustomThemeConfig(
                presetId = "cyber_aurora",
                primaryGlowArgb = 0xFF10B981,
                accentArgb = 0xFF22D3EE,
                secondaryArgb = 0xFF14B8A6,
                glassOpacity = 0.82f,
                blurIntensity = 18f,
                reflectionIntensity = 0.22f,
                borderBrightness = 0.55f,
                shadowStrength = 12f
            )
        ),
        ThemePreset(
            id = "solar_flare",
            name = "Solar Flare",
            subtitle = "Amber Gold & Magenta",
            config = CustomThemeConfig(
                presetId = "solar_flare",
                primaryGlowArgb = 0xFFF59E0B,
                accentArgb = 0xFFFB7185,
                secondaryArgb = 0xFFEC4899,
                glassOpacity = 0.84f,
                blurIntensity = 14f,
                reflectionIntensity = 0.20f,
                borderBrightness = 0.50f,
                shadowStrength = 12f
            )
        ),
        ThemePreset(
            id = "crimson_nebula",
            name = "Crimson Nebula",
            subtitle = "Rose Violet Glow",
            config = CustomThemeConfig(
                presetId = "crimson_nebula",
                primaryGlowArgb = 0xFFEC4899,
                accentArgb = 0xFFA855F7,
                secondaryArgb = 0xFF6366F1,
                glassOpacity = 0.82f,
                blurIntensity = 16f,
                reflectionIntensity = 0.20f,
                borderBrightness = 0.48f,
                shadowStrength = 11f
            )
        ),
        ThemePreset(
            id = "arctic_frost",
            name = "Arctic Frost",
            subtitle = "Ice Cyan High Contrast",
            config = CustomThemeConfig(
                presetId = "arctic_frost",
                primaryGlowArgb = 0xFF38BDF8,
                accentArgb = 0xFF67E8F9,
                secondaryArgb = 0xFF818CF8,
                glassOpacity = 0.88f,
                blurIntensity = 20f,
                reflectionIntensity = 0.28f,
                borderBrightness = 0.65f,
                shadowStrength = 14f,
                highContrastText = true
            )
        ),
        ThemePreset(
            id = "monochrome_glass",
            name = "Monochrome Glass",
            subtitle = "Titanium Minimalist",
            config = CustomThemeConfig(
                presetId = "monochrome_glass",
                primaryGlowArgb = 0xFF94A3B8,
                accentArgb = 0xFFE2E8F0,
                secondaryArgb = 0xFF64748B,
                glassOpacity = 0.90f,
                blurIntensity = 12f,
                reflectionIntensity = 0.14f,
                borderBrightness = 0.52f,
                shadowStrength = 8f,
                highContrastText = true
            )
        )
    )

    fun byId(id: String): ThemePreset = all.firstOrNull { it.id == id } ?: all.first()
}

@Serializable
enum class BubbleGestureAction(val label: String, val description: String) {
    TOGGLE_PANEL("Buka / Tutup Panel", "Membuka atau meminimalkan panel mengambang"),
    OPEN_AI_CHAT("Buka AI Chat", "Langsung membuka tab AI Chat di panel"),
    OPEN_QUICK_MENU("Menu Cepat Bubble", "Menampilkan pintasan cepat di bawah bubble"),
    OPEN_GESTURE_SETTINGS("Atur Kontrol Gestur", "Membuka tab konfigurasi gestur"),
    AUTO_SOLVE("Mulai Auto Kerjakan", "Memindai soal di layar lewat Aksesibilitas"),
    CROP_SCAN("Buka Crop Area Scan", "Memilih kotak area layar untuk OCR"),
    OPEN_CLIPBOARD("Buka Smart Clipboard", "Membuka asisten clipboard"),
    OPEN_NOTES("Buka Quick Notes", "Membuka catatan cepat mengambang"),
    OPEN_CALCULATOR("Buka Kalkulator", "Membuka kalkulator mengambang"),
    OPEN_LAUNCHER("Buka App Launcher", "Membuka peluncur aplikasi favorit"),
    TOGGLE_INCOGNITO("Toggle Mode Incognito", "Mengaktifkan/mematikan tampilan incognito"),
    MINIMIZE_PANEL("Tutup / Minimize Panel", "Menutup panel kembali ke bubble"),
    NONE("Nonaktif", "Tidak melakukan aksi");

    companion object {
        fun fromName(raw: String?): BubbleGestureAction? =
            entries.firstOrNull { it.name == raw }
    }
}

@Serializable
data class GestureControlConfig(
    val singleTap: BubbleGestureAction = BubbleGestureAction.TOGGLE_PANEL,
    val doubleTap: BubbleGestureAction = BubbleGestureAction.OPEN_AI_CHAT,
    val longPress: BubbleGestureAction = BubbleGestureAction.OPEN_QUICK_MENU,
    val swipeUp: BubbleGestureAction = BubbleGestureAction.AUTO_SOLVE,
    val swipeDown: BubbleGestureAction = BubbleGestureAction.MINIMIZE_PANEL,
    val swipeLeft: BubbleGestureAction = BubbleGestureAction.CROP_SCAN,
    val swipeRight: BubbleGestureAction = BubbleGestureAction.OPEN_NOTES,
    val doubleTapTimeoutMs: Int = 280,
    val longPressTimeoutMs: Int = 550,
    val swipeThresholdDp: Int = 48
)

@Serializable
data class QuickToolsConfig(
    val visibleToolIds: List<String> = defaultVisibleTools(),
    val pinnedToolIds: List<String> = listOf(
        FloatingTool.AI_CHAT.name,
        FloatingTool.SMART_CLIPBOARD.name,
        FloatingTool.QUICK_NOTES.name,
        FloatingTool.CALCULATOR.name
    ),
    val recentToolIds: List<String> = emptyList(),
    val isCompactPanel: Boolean = false
) {
    fun validated(): QuickToolsConfig {
        val validNames = FloatingTool.entries.map { it.name }.toSet()
        val dedupedVisible = visibleToolIds.filter { it in validNames }.distinct()
            .ifEmpty { defaultVisibleTools() }
        val dedupedPinned = pinnedToolIds.filter { it in validNames }.distinct()
        val dedupedRecent = recentToolIds.filter { it in validNames }.distinct().take(4)
        return copy(
            visibleToolIds = dedupedVisible,
            pinnedToolIds = dedupedPinned,
            recentToolIds = dedupedRecent
        )
    }

    companion object {
        fun defaultVisibleTools(): List<String> = listOf(
            FloatingTool.AI_CHAT.name,
            FloatingTool.AUTO_SOLVE.name,
            FloatingTool.CROP_SCAN.name,
            FloatingTool.SMART_CLIPBOARD.name,
            FloatingTool.QUICK_NOTES.name,
            FloatingTool.CALCULATOR.name,
            FloatingTool.DOCUMENT_READER.name,
            FloatingTool.APP_LAUNCHER.name,
            FloatingTool.TRANSLATOR.name,
            FloatingTool.GALLERY.name,
            FloatingTool.BROWSER.name,
            FloatingTool.OPEN_AI.name,
            FloatingTool.GESTURE_CONTROL.name,
            FloatingTool.THEME_STUDIO.name,
            FloatingTool.QUICK_TOOLS.name,
            FloatingTool.CUSTOMIZE.name,
            FloatingTool.SETTINGS.name
        )
    }
}

enum class ClipboardCategory(val label: String) {
    ALL("Semua"),
    GENERAL("Umum"),
    LINK("Tautan"),
    CODE("Kode"),
    STUDY("Belajar")
}

data class ClipboardEntryItem(
    val id: String,
    val content: String,
    val category: String,
    val isPinned: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

enum class NoteCategory(val label: String) {
    ALL("Semua"),
    STUDY("Belajar"),
    WORK("Kerja"),
    IDEA("Ide"),
    TASK("Tugas"),
    GENERAL("Umum")
}

data class QuickNoteItem(
    val id: String,
    val title: String,
    val content: String,
    val category: String,
    val isChecklist: Boolean,
    val isPinned: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class CalculationHistoryItem(
    val id: String,
    val expression: String,
    val result: String,
    val createdAtMillis: Long
)

@Serializable
data class DocumentPageSlice(
    val pageNumber: Int,
    val text: String
)

data class DocumentItem(
    val id: String,
    val uriString: String,
    val title: String,
    val formatLabel: String,
    val pageCount: Int,
    val currentPage: Int,
    val pages: List<DocumentPageSlice>,
    val createdAtMillis: Long
)

data class LaunchableAppItem(
    val packageName: String,
    val appLabel: String,
    val isPinned: Boolean = false,
    val sortOrder: Int = Int.MAX_VALUE
)

enum class BiometricHardwareStatus {
    READY,
    NO_HARDWARE,
    HARDWARE_UNAVAILABLE,
    NONE_ENROLLED,
    SECURITY_UPDATE_REQUIRED,
    DEVICE_INSECURE_NO_LOCK,
    DEVICE_COMPROMISED_ROOTED
}

data class BiometricStateSummary(
    val hardwareStatus: BiometricHardwareStatus,
    val isDeviceSupported: Boolean,
    val isBiometricEnabled: Boolean,
    val enrolledUsername: String?,
    val statusLabel: String,
    val detailMessage: String
)
