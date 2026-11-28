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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "floating_bubble_settings"
)

class SettingsDataStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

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
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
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
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "id"
        )
    }

    val activeConversationIdFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_CONVERSATION_ID]?.takeIf { it.isNotBlank() }
    }

    val loggedInUserIdFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.LOGGED_IN_USER_ID]?.takeIf { it.isNotBlank() }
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

    suspend fun clearAllUserCredentials() {
        dataStore.edit {
            it.remove(Keys.CUSTOM_API_KEY)
            it.remove(Keys.ACTIVE_CONVERSATION_ID)
        }
    }
}
