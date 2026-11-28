package com.example.core.network

import android.graphics.Bitmap
import android.util.Base64
import com.example.domain.model.AiProvider
import com.example.domain.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ExternalAiApiClient {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Free, serverless, no-API-key internet AI call using Pollinations public OpenAI-compatible
     * endpoint with plain-text GET fallback so it only requires an active internet connection.
     */
    suspend fun generateFreeInternetCompletion(
        model: String,
        history: List<ChatMessage>,
        userPrompt: String,
        attachedBitmap: Bitmap? = null
    ): String = withContext(Dispatchers.IO) {
        val resolvedModel = model.ifBlank { "openai" }
        val messagesArray = JSONArray()
        messagesArray.put(
            JSONObject().apply {
                put("role", "system")
                put(
                    "content",
                    "You are Floating Bubble AI Assistant, a helpful, accurate, and concise study and productivity assistant. Respond in the same language as the user's request."
                )
            }
        )
        history.takeLast(10).forEach { msg ->
            messagesArray.put(
                JSONObject().apply {
                    put("role", if (msg.role == "assistant") "assistant" else "user")
                    put("content", msg.content)
                }
            )
        }

        if (attachedBitmap != null) {
            val dataUrl = encodeBitmapToDataUrl(attachedBitmap)
            val contentParts = JSONArray().apply {
                put(JSONObject().apply {
                    put("type", "text")
                    put("text", userPrompt)
                })
                put(JSONObject().apply {
                    put("type", "image_url")
                    put("image_url", JSONObject().apply {
                        put("url", dataUrl)
                    })
                })
            }
            messagesArray.put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", contentParts)
                }
            )
        } else {
            messagesArray.put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", userPrompt)
                }
            )
        }

        val payload = JSONObject().apply {
            put("model", resolvedModel)
            put("messages", messagesArray)
            put("temperature", 0.5)
        }

        val postRequest = Request.Builder()
            .url("https://text.pollinations.ai/openai")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val postResult = runCatching {
            httpClient.newCall(postRequest).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code}: ${body.take(180)}")
                }
                val json = JSONObject(body)
                val content = json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                    .trim()
                if (content.isBlank()) throw IllegalStateException("Empty response from free AI")
                content
            }
        }

        if (postResult.isSuccess) return@withContext postResult.getOrThrow()

        if (attachedBitmap != null) {
            throw postResult.exceptionOrNull()
                ?: IllegalStateException("Gagal menganalisis gambar melalui AI gratis.")
        }

        // Plain GET fallback over HTTPS (requires only internet, no API key or server)
        val compactPrompt = buildString {
            history.takeLast(4).forEach { msg ->
                append(if (msg.role == "assistant") "Assistant: " else "User: ")
                append(msg.content.take(400))
                append('\n')
            }
            append("User: ")
            append(userPrompt)
        }.take(2400)

        val encodedPrompt = URLEncoder.encode(compactPrompt, "UTF-8")
        val encodedModel = URLEncoder.encode(resolvedModel, "UTF-8")
        val getRequest = Request.Builder()
            .url("https://text.pollinations.ai/$encodedPrompt?model=$encodedModel")
            .get()
            .build()

        httpClient.newCall(getRequest).execute().use { response ->
            val body = response.body?.string().orEmpty().trim()
            if (!response.isSuccessful || body.isBlank()) {
                val postErr = postResult.exceptionOrNull()?.localizedMessage ?: "Koneksi gagal"
                throw IllegalStateException("Tidak dapat terhubung ke AI gratis ($postErr). Periksa koneksi internet Anda.")
            }
            body
        }
    }

    suspend fun generateChatCompletion(
        provider: AiProvider,
        model: String,
        apiKey: String,
        customBaseUrl: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        if (provider == AiProvider.FREE_INTERNET) {
            return@withContext generateFreeInternetCompletion(
                model = model,
                history = history,
                userPrompt = userPrompt,
                attachedBitmap = null
            )
        }

        if (apiKey.isBlank()) {
            throw IllegalStateException(
                "${provider.displayName} memerlukan API key. Silakan masukkan API key atau pilih 'AI Gratis (Internet Langsung)'."
            )
        }

        val resolvedBase = when (provider) {
            AiProvider.CUSTOM -> customBaseUrl.trim()
            else -> customBaseUrl.trim().ifBlank { provider.defaultBaseUrl }
        }
        if (resolvedBase.isBlank() || (!resolvedBase.startsWith("https://") && !resolvedBase.startsWith("http://"))) {
            throw IllegalStateException("URL endpoint untuk ${provider.displayName} tidak valid.")
        }

        val normalizedBase = if (resolvedBase.endsWith("/")) resolvedBase else "$resolvedBase/"

        when (provider) {
            AiProvider.ANTHROPIC -> callAnthropicMessages(normalizedBase, model, apiKey, history, userPrompt)
            else -> callOpenAiCompatible(normalizedBase, model, apiKey, history, userPrompt)
        }
    }

    private fun encodeBitmapToDataUrl(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
        val b64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun callOpenAiCompatible(
        baseUrl: String,
        model: String,
        apiKey: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): String {
        val messagesArray = JSONArray()
        messagesArray.put(
            JSONObject().apply {
                put("role", "system")
                put("content", "You are Floating Bubble AI Assistant, a helpful, concise, and educational assistant.")
            }
        )
        history.takeLast(12).forEach { msg ->
            messagesArray.put(
                JSONObject().apply {
                    put("role", if (msg.role == "assistant") "assistant" else "user")
                    put("content", msg.content)
                }
            )
        }
        messagesArray.put(
            JSONObject().apply {
                put("role", "user")
                put("content", userPrompt)
            }
        )

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messagesArray)
            put("temperature", 0.5)
        }

        val request = Request.Builder()
            .url("${baseUrl}chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("API Error (${response.code}): ${bodyString.take(240)}")
            }
            val json = JSONObject(bodyString)
            val choices = json.optJSONArray("choices")
            val content = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
            if (content.isBlank()) throw IllegalStateException("Provider mengembalikan respons kosong.")
            return content
        }
    }

    private fun callAnthropicMessages(
        baseUrl: String,
        model: String,
        apiKey: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): String {
        val messagesArray = JSONArray()
        history.takeLast(12).forEach { msg ->
            messagesArray.put(
                JSONObject().apply {
                    put("role", if (msg.role == "assistant") "assistant" else "user")
                    put("content", msg.content)
                }
            )
        }
        messagesArray.put(
            JSONObject().apply {
                put("role", "user")
                put("content", userPrompt)
            }
        )

        val payload = JSONObject().apply {
            put("model", model)
            put("max_tokens", 2048)
            put("messages", messagesArray)
        }

        val request = Request.Builder()
            .url("${baseUrl}messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Anthropic API Error (${response.code}): ${bodyString.take(240)}")
            }
            val json = JSONObject(bodyString)
            val contentArr = json.optJSONArray("content")
            val text = contentArr?.optJSONObject(0)?.optString("text").orEmpty()
            if (text.isBlank()) throw IllegalStateException("Anthropic mengembalikan respons kosong.")
            return text
        }
    }
}
