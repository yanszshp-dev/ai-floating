package com.example.domain.model

import androidx.compose.ui.graphics.Color

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class BubbleTheme(
    val displayName: String,
    val subtitle: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    UFO("UFO", "Saucer hover pulse", Color(0xFF8B5CF6), Color(0xFF06B6D4)),
    ROBOT("Robot", "Cyber optic visor", Color(0xFF3B82F6), Color(0xFF22D3EE)),
    ALIEN("Alien", "Xenon bio-glow", Color(0xFF10B981), Color(0xFF06B6D4)),
    CAT("Cat", "Neon feline ears", Color(0xFFA78BFA), Color(0xFFF472B6)),
    PLANET("Planet", "Orbital ring system", Color(0xFF6366F1), Color(0xFF22D3EE)),
    NEON_ORB("Neon Orb", "Liquid plasma core", Color(0xFF8B5CF6), Color(0xFF3B82F6)),
    CRYSTAL("Crystal", "Prismatic shard", Color(0xFF06B6D4), Color(0xFFA78BFA)),
    ENERGY_BALL("Energy Ball", "Arc lightning aura", Color(0xFF3B82F6), Color(0xFF60A5FA)),
    GHOST("Ghost", "Spectral glass drift", Color(0xFFE2E8F0), Color(0xFF8B5CF6)),
    HOLOGRAM("Hologram", "Scanline projection", Color(0xFF22D3EE), Color(0xFF8B5CF6)),
    CYBER_CORE("Cyber Core", "Hexagonal reactor", Color(0xFFEC4899), Color(0xFF8B5CF6)),
    MINIMAL_CIRCLE("Minimal Circle", "Pure frosted lens", Color(0xFFF8FAFC), Color(0xFF94A3B8));

    companion object {
        fun fromName(raw: String?): BubbleTheme =
            entries.firstOrNull { it.name == raw } ?: NEON_ORB
    }
}

enum class AiProvider(
    val id: String,
    val displayName: String,
    val requiresUserApiKey: Boolean,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val description: String
) {
    FREE_INTERNET(
        id = "FREE_INTERNET",
        displayName = "AI Gratis (Internet Langsung)",
        requiresUserApiKey = false,
        defaultBaseUrl = "https://text.pollinations.ai/",
        defaultModel = "openai",
        description = "Gratis langsung via internet tanpa server pribadi dan tanpa API key."
    ),
    GEMINI(
        id = "GEMINI",
        displayName = "Gemini (Firebase AI Logic)",
        requiresUserApiKey = false,
        defaultBaseUrl = "firebase-ai-logic",
        defaultModel = "gemini-3.8-flash",
        description = "Menggunakan Firebase AI Logic & App Check tanpa server pribadi."
    ),
    OPENAI(
        id = "OPENAI",
        displayName = "OpenAI API",
        requiresUserApiKey = true,
        defaultBaseUrl = "https://api.openai.com/v1/",
        defaultModel = "gpt-4o-mini",
        description = "Memerlukan API key atau endpoint proxy OpenAI Anda di Pengaturan."
    ),
    ANTHROPIC(
        id = "ANTHROPIC",
        displayName = "Anthropic Claude API",
        requiresUserApiKey = true,
        defaultBaseUrl = "https://api.anthropic.com/v1/",
        defaultModel = "claude-3-5-sonnet-latest",
        description = "Memerlukan API key atau endpoint proxy Anthropic Anda di Pengaturan."
    ),
    DEEPSEEK(
        id = "DEEPSEEK",
        displayName = "DeepSeek API",
        requiresUserApiKey = true,
        defaultBaseUrl = "https://api.deepseek.com/v1/",
        defaultModel = "deepseek-chat",
        description = "Memerlukan API key atau endpoint proxy DeepSeek Anda di Pengaturan."
    ),
    CUSTOM(
        id = "CUSTOM",
        displayName = "Custom Backend Proxy",
        requiresUserApiKey = true,
        defaultBaseUrl = "",
        defaultModel = "default",
        description = "Hubungkan ke endpoint pribadi yang kompatibel dengan OpenAI Chat Completions."
    );

    companion object {
        fun fromId(raw: String?): AiProvider =
            entries.firstOrNull { it.id == raw } ?: FREE_INTERNET
    }
}

data class AiModelOption(
    val id: String,
    val label: String,
    val provider: AiProvider,
    val badge: String
)

object SupportedAiModels {
    val all = listOf(
        AiModelOption("openai", "Free AI General", AiProvider.FREE_INTERNET, "Gratis"),
        AiModelOption("mistral", "Free AI Mistral", AiProvider.FREE_INTERNET, "Gratis"),
        AiModelOption("deepseek", "Free AI DeepSeek", AiProvider.FREE_INTERNET, "Gratis"),
        AiModelOption("searchgpt", "Free AI Search", AiProvider.FREE_INTERNET, "Web"),
        AiModelOption("gemini-3.8-flash", "Gemini 3.8 Flash", AiProvider.GEMINI, "Firebase"),
        AiModelOption("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", AiProvider.GEMINI, "Cepat"),
        AiModelOption("gemini-4-argon", "Gemini 4 Argon", AiProvider.GEMINI, "Reasoning"),
        AiModelOption("gpt-4o-mini", "GPT-4o Mini", AiProvider.OPENAI, "Key"),
        AiModelOption("claude-3-5-sonnet-latest", "Claude 3.5 Sonnet", AiProvider.ANTHROPIC, "Key"),
        AiModelOption("deepseek-chat", "DeepSeek Chat", AiProvider.DEEPSEEK, "Key")
    )

    fun modelsFor(provider: AiProvider): List<AiModelOption> =
        all.filter { it.provider == provider }.ifEmpty {
            listOf(AiModelOption(provider.defaultModel, provider.defaultModel, provider, "Custom"))
        }
}

enum class ExternalAiWebProvider(
    val displayName: String,
    val url: String,
    val accentColor: Color,
    val subtitle: String
) {
    CHATGPT("ChatGPT", "https://chatgpt.com", Color(0xFF10B981), "OpenAI Web Assistant"),
    GEMINI("Gemini", "https://gemini.google.com", Color(0xFF3B82F6), "Google Gemini Web"),
    CLAUDE("Claude", "https://claude.ai", Color(0xFFF59E0B), "Anthropic Claude Web"),
    PERPLEXITY("Perplexity", "https://www.perplexity.ai", Color(0xFF06B6D4), "AI Search Engine"),
    DEEPSEEK("DeepSeek", "https://chat.deepseek.com", Color(0xFF6366F1), "DeepSeek Web Chat"),
    COPILOT("Microsoft Copilot", "https://copilot.microsoft.com", Color(0xFF8B5CF6), "Microsoft AI Companion")
}

enum class MessageSource(val tag: String, val label: String) {
    USER_INPUT("USER_INPUT", "Input Pengguna"),
    OCR_AUTO("OCR_AUTO", "Auto Kerjakan Aksesibilitas"),
    CROP_SCAN("CROP_SCAN", "Crop Area Scan"),
    TRANSLATOR("TRANSLATOR", "Translator"),
    GALLERY_VISION("GALLERY_VISION", "Galeri Gambar"),
    CLIPBOARD("CLIPBOARD", "Smart Clipboard"),
    QUICK_NOTE("QUICK_NOTE", "Quick Notes"),
    DOCUMENT_READER("DOCUMENT_READER", "AI Document Reader");

    companion object {
        fun fromTag(tag: String?): MessageSource =
            entries.firstOrNull { it.tag == tag } ?: USER_INPUT
    }
}

enum class FloatingTool(val label: String, val shortDesc: String) {
    AI_CHAT("AI Chat", "Percakapan AI tersinkron"),
    AUTO_SOLVE("Auto Kerjakan", "Scan soal Aksesibilitas"),
    CROP_SCAN("Crop Scan", "Pilih area layar OCR"),
    SMART_CLIPBOARD("Clipboard", "Asisten clipboard pintar"),
    QUICK_NOTES("Notes", "Catatan & checklist cepat"),
    CALCULATOR("Kalkulator", "Kalkulator ilmiah mengambang"),
    DOCUMENT_READER("Dokumen AI", "Baca & ringkas PDF/DOCX/TXT"),
    APP_LAUNCHER("Launcher", "Pintasan aplikasi cepat"),
    OPEN_AI("Buka AI", "Web ChatGPT/Gemini/Claude"),
    TRANSLATOR("Translator", "Terjemahan multi-bahasa"),
    GALLERY("Gallery", "Galeri & analisis foto"),
    BROWSER("Browser", "WebView aman bawaan"),
    GESTURE_CONTROL("Gestur", "Kontrol ketuk & geser bubble"),
    THEME_STUDIO("Theme Studio", "Kustomisasi tema liquid glass"),
    QUICK_TOOLS("Atur Alat", "Kelola urutan alat panel"),
    CUSTOMIZE("Bubble", "12 desain & ukuran bubble"),
    SETTINGS("Settings", "Pengaturan AI, privasi & keamanan");

    companion object {
        fun fromName(raw: String?): FloatingTool? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class AiContextAction(val label: String, val instructionPrefix: String) {
    ASK_AI("Tanya AI", "Jawab pertanyaan atau analisis teks berikut secara jelas dan akurat:"),
    EXPLAIN("Jelaskan", "Jelaskan konsep dan maksud dari konten berikut dengan bahasa yang mudah dipahami:"),
    SIMPLIFY("Sederhanakan", "Sederhanakan penjelasan konten berikut menjadi poin-poin ringkas:"),
    SUMMARIZE("Ringkas", "Buat ringkasan terstruktur dari konten berikut:"),
    TRANSLATE("Terjemahkan", "Terjemahkan teks berikut ke Bahasa Indonesia secara alami dan akurat:"),
    REWRITE("Tulis Ulang", "Tulis ulang teks berikut agar lebih rapi, jelas, dan profesional:"),
    ORGANIZE("Rapikan", "Susun dan kelompokkan poin-poin berikut menjadi struktur yang rapi:"),
    STUDY_NOTES("Catatan Belajar", "Ubah materi berikut menjadi catatan belajar dengan poin penting dan ringkasan:"),
    STEP_BY_STEP("Langkah demi Langkah", "Berikan penyelesaian langkah demi langkah yang edukatif dan mudah diikuti untuk soal berikut:")
}

data class AppSettings(
    val bubbleTheme: BubbleTheme = BubbleTheme.NEON_ORB,
    val bubbleSizeDp: Int = 62,
    val opacityPercent: Int = 90,
    val bubbleX: Int = 24,
    val bubbleY: Int = 280,
    val incognitoMode: Boolean = false,
    val animationEnabled: Boolean = true,
    val activeProvider: AiProvider = AiProvider.FREE_INTERNET,
    val activeModel: String = "openai",
    val customApiKey: String = "",
    val customBaseUrl: String = "",
    val ocrIntervalSeconds: Int = 3,
    val appLanguage: String = "id",
    val clipboardConsentGranted: Boolean = false,
    val themeConfig: CustomThemeConfig = CustomThemeConfig(),
    val gestureConfig: GestureControlConfig = GestureControlConfig(),
    val quickToolsConfig: QuickToolsConfig = QuickToolsConfig(),
    val biometricEnabled: Boolean = false
)

data class ChatConversation(
    val id: String,
    val title: String,
    val provider: String,
    val modelName: String,
    val lastMessagePreview: String,
    val messageCount: Int,
    val updatedAtMillis: Long
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val role: String, // "user" | "assistant"
    val content: String,
    val source: MessageSource = MessageSource.USER_INPUT,
    val sourceContext: String? = null,
    val createdAtMillis: Long
)

data class ScanHistoryItem(
    val id: String,
    val scanType: String, // "AUTO_SOLVE" | "CROP_SCAN"
    val fingerprint: String,
    val extractedText: String,
    val aiAnswer: String,
    val createdAtMillis: Long
)

data class TranslationHistoryItem(
    val id: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val sourceText: String,
    val translatedText: String,
    val createdAtMillis: Long
)

data class AutoSolveState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isAnalyzing: Boolean = false,
    val statusText: String = "Siap memindai layar melalui Layanan Aksesibilitas.",
    val lastFingerprint: String = "",
    val lastExtractedText: String = "",
    val lastAiAnswer: String = "",
    val processedCount: Int = 0,
    val skippedDuplicateCount: Int = 0
)

data class ServiceStatusState(
    val bubbleRunning: Boolean = false,
    val panelOpen: Boolean = false,
    val cropOverlayActive: Boolean = false,
    val accessibilityActive: Boolean = false,
    val incognitoActive: Boolean = false,
    val pendingExternalUrl: String? = null
)
