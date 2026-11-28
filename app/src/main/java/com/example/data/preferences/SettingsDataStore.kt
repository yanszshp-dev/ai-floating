package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.BubbleTheme
import com.example.domain.model.CustomThemeConfig
import com.example.domain.model.GestureControlConfig
import com.example.domain.model.QuickToolsConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "floating_bubble_settings"
)

class SettingsDataStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val BUBBLE_THEME = stringPreferencesKey("bubble_theme")
        val BUBBLE_SIZE_DP = intPreferencesKey("bubble_size_dp")
        val OPACITY_PERCENT = intPreferencesKey("opacity_percent")
        val BUBBLE_X = intPreferencesKey("bubble_x")
        val BUBBLE_Y = intPreferencesKey("bubble_y")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val ANIMATION_ENABLED = booleanPreferencesKey("animation_enabled")
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val ACTIVE_MODEL = stringPreferencesKey("active_model")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val OCR_INTERVAL_SEC = intPreferencesKey("ocr_interval_sec")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_CONVERSATION_ID = stringPreferencesKey("active_conversation_id")
        val LOGGED_IN_USER_ID = stringPreferencesKey("logged_in_user_id")
        val CLIPBOARD_CONSENT_GRANTED = booleanPreferencesKey("clipboard_consent_granted")
        val THEME_CONFIG_JSON = stringPreferencesKey("theme_config_json")
        val GESTURE_CONFIG_JSON = stringPreferencesKey("gesture_config_json")
        val QUICK_TOOLS_CONFIG_JSON = stringPreferencesKey("quick_tools_config_json")
        val CALCULATOR_EXPRESSION = stringPreferencesKey("calculator_expression")
        val BIOMETRIC_ENABLED_FLAG = booleanPreferencesKey("biometric_enabled_flag")
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
        val themeConfig = prefs[Keys.THEME_CONFIG_JSON]?.let { raw ->
            runCatching { json.decodeFromString<CustomThemeConfig>(raw) }.getOrNull()
        } ?: CustomThemeConfig()

        val gestureConfig = prefs[Keys.GESTURE_CONFIG_JSON]?.let { raw ->
            runCatching { json.decodeFromString<GestureControlConfig>(raw) }.getOrNull()
        } ?: GestureControlConfig()

        val quickToolsConfig = (prefs[Keys.QUICK_TOOLS_CONFIG_JSON]?.let { raw ->
            runCatching { json.decodeFromString<QuickToolsConfig>(raw) }.getOrNull()
        } ?: QuickToolsConfig()).validated()

        AppSettings(
            bubbleTheme = BubbleTheme.fromName(prefs[Keys.BUBBLE_THEME]),
            bubbleSizeDp = (prefs[Keys.BUBBLE_SIZE_DP] ?: 62).coerceIn(48, 88),
            opacityPercent = (prefs[Keys.OPACITY_PERCENT] ?: 90).coerceIn(10, 100),
            bubbleX = prefs[Keys.BUBBLE_X] ?: 24,
            bubbleY = prefs[Keys.BUBBLE_Y] ?: 280,
            incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
            animationEnabled = prefs[Keys.ANIMATION_ENABLED] ?: true,
            activeProvider = AiProvider.fromId(prefs[Keys.ACTIVE_PROVIDER]),
            activeModel = prefs[Keys.ACTIVE_MODEL] ?: "openai",
            customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: "",
            customBaseUrl = prefs[Keys.CUSTOM_BASE_URL] ?: "",
            ocrIntervalSeconds = (prefs[Keys.OCR_INTERVAL_SEC] ?: 3).coerceIn(2, 10),
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "id",
            clipboardConsentGranted = prefs[Keys.CLIPBOARD_CONSENT_GRANTED] ?: false,
            themeConfig = themeConfig,
            gestureConfig = gestureConfig,
            quickToolsConfig = quickToolsConfig,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED_FLAG] ?: false
        )
    }

    val activeConversationIdFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_CONVERSATION_ID]?.takeIf { it.isNotBlank() }
    }

    val loggedInUserIdFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.LOGGED_IN_USER_ID]?.takeIf { it.isNotBlank() }
    }

    val calculatorExpressionFlow: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.CALCULATOR_EXPRESSION] ?: ""
    }

    suspend fun setLoggedInUserId(userId: String?) {
        dataStore.edit { prefs ->
            if (userId.isNullOrBlank()) prefs.remove(Keys.LOGGED_IN_USER_ID)
            else prefs[Keys.LOGGED_IN_USER_ID] = userId
        }
    }

    suspend fun setActiveConversationId(id: String?) {
        dataStore.edit { prefs ->
            if (id.isNullOrBlank()) prefs.remove(Keys.ACTIVE_CONVERSATION_ID)
            else prefs[Keys.ACTIVE_CONVERSATION_ID] = id
        }
    }

    suspend fun updateBubbleTheme(theme: BubbleTheme) {
        dataStore.edit { it[Keys.BUBBLE_THEME] = theme.name }
    }

    suspend fun updateBubbleSize(sizeDp: Int) {
        dataStore.edit { it[Keys.BUBBLE_SIZE_DP] = sizeDp.coerceIn(48, 88) }
    }

    suspend fun updateOpacity(percent: Int) {
        dataStore.edit { it[Keys.OPACITY_PERCENT] = percent.coerceIn(10, 100) }
    }

    suspend fun resetOpacity() {
        dataStore.edit { it[Keys.OPACITY_PERCENT] = 90 }
    }

    suspend fun updateBubblePosition(x: Int, y: Int) {
        dataStore.edit {
            it[Keys.BUBBLE_X] = x
            it[Keys.BUBBLE_Y] = y
        }
    }

    suspend fun setIncognitoMode(enabled: Boolean) {
        dataStore.edit { it[Keys.INCOGNITO_MODE] = enabled }
    }

    suspend fun setAnimationEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ANIMATION_ENABLED] = enabled }
    }

    suspend fun updateAiConfig(provider: AiProvider, model: String) {
        dataStore.edit {
            it[Keys.ACTIVE_PROVIDER] = provider.id
            it[Keys.ACTIVE_MODEL] = model
        }
    }

    suspend fun updateCustomCredentials(baseUrl: String, apiKey: String) {
        dataStore.edit {
            it[Keys.CUSTOM_BASE_URL] = baseUrl.trim()
            it[Keys.CUSTOM_API_KEY] = apiKey.trim()
        }
    }

    suspend fun updateOcrInterval(seconds: Int) {
        dataStore.edit { it[Keys.OCR_INTERVAL_SEC] = seconds.coerceIn(2, 10) }
    }

    suspend fun updateAppLanguage(lang: String) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = lang }
    }

    suspend fun setClipboardConsentGranted(granted: Boolean) {
        dataStore.edit { it[Keys.CLIPBOARD_CONSENT_GRANTED] = granted }
    }

    suspend fun updateThemeConfig(config: CustomThemeConfig) {
        dataStore.edit { it[Keys.THEME_CONFIG_JSON] = json.encodeToString(CustomThemeConfig.serializer(), config) }
    }

    suspend fun resetThemeConfig() {
        updateThemeConfig(CustomThemeConfig())
    }

    suspend fun updateGestureConfig(config: GestureControlConfig) {
        dataStore.edit { it[Keys.GESTURE_CONFIG_JSON] = json.encodeToString(GestureControlConfig.serializer(), config) }
    }

    suspend fun resetGestureConfig() {
        updateGestureConfig(GestureControlConfig())
    }

    suspend fun updateQuickToolsConfig(config: QuickToolsConfig) {
        val validated = config.validated()
        dataStore.edit { it[Keys.QUICK_TOOLS_CONFIG_JSON] = json.encodeToString(QuickToolsConfig.serializer(), validated) }
    }

    suspend fun recordRecentTool(toolId: String) {
        dataStore.edit { prefs ->
            val current = (prefs[Keys.QUICK_TOOLS_CONFIG_JSON]?.let { raw ->
                runCatching { json.decodeFromString<QuickToolsConfig>(raw) }.getOrNull()
            } ?: QuickToolsConfig()).validated()
            val updatedRecent = (listOf(toolId) + current.recentToolIds.filter { it != toolId }).take(4)
            val next = current.copy(recentToolIds = updatedRecent).validated()
            prefs[Keys.QUICK_TOOLS_CONFIG_JSON] = json.encodeToString(QuickToolsConfig.serializer(), next)
        }
    }

    suspend fun resetQuickToolsConfig() {
        updateQuickToolsConfig(QuickToolsConfig())
    }

    suspend fun updateCalculatorExpression(expr: String) {
        dataStore.edit { it[Keys.CALCULATOR_EXPRESSION] = expr.take(120) }
    }

    suspend fun setBiometricEnabledFlag(enabled: Boolean) {
        dataStore.edit { it[Keys.BIOMETRIC_ENABLED_FLAG] = enabled }
    }

    suspend fun clearAllUserCredentials() {
        dataStore.edit {
            it.remove(Keys.CUSTOM_API_KEY)
            it.remove(Keys.ACTIVE_CONVERSATION_ID)
        }
    }
}
