package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.network.ExternalAiApiClient
import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatMessage
import com.example.ocr.OcrEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiOrchestrator"
private const val DEFAULT_TIMEOUT_MS = 60_000L

class AiOrchestrator(
    private val externalAiClient: ExternalAiApiClient = ExternalAiApiClient(),
    private val ocrEngine: OcrEngine = OcrEngine()
) {
    private val flashModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    private val flashLiteModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite")
    }

    private val argonModel by lazy {
        Firebase.ai.generativeModel("gemini-4-argon")
    }

    private fun resolveGeminiModel(modelName: String): GenerativeModel = when (modelName) {
        "gemini-3.5-flash-lite" -> flashLiteModel
        "gemini-4-argon" -> argonModel
        else -> flashModel
    }

    fun streamChatReply(
        settings: AppSettings,
        history: List<ChatMessage>,
        userPrompt: String,
        attachedBitmap: Bitmap? = null
    ): Flow<String> = flow {
        when (settings.activeProvider) {
            AiProvider.FREE_INTERNET -> {
                val reply = withTimeout(DEFAULT_TIMEOUT_MS) {
                    if (attachedBitmap != null) {
                        runCatching {
                            externalAiClient.generateFreeInternetCompletion(
                                model = settings.activeModel,
                                history = history,
                                userPrompt = userPrompt,
                                attachedBitmap = attachedBitmap
                            )
                        }.getOrElse {
                            val ocrExtracted = runCatching { ocrEngine.recognizeText(attachedBitmap) }.getOrDefault("")
                            val enrichedPrompt = if (ocrExtracted.isNotBlank()) {
                                "$userPrompt\n\n[Teks yang terbaca dari gambar]:\n$ocrExtracted"
                            } else {
                                userPrompt
                            }
                            externalAiClient.generateFreeInternetCompletion(
                                model = settings.activeModel,
                                history = history,
                                userPrompt = enrichedPrompt,
                                attachedBitmap = null
                            )
                        }
                    } else {
                        externalAiClient.generateFreeInternetCompletion(
                            model = settings.activeModel,
                            history = history,
                            userPrompt = userPrompt
                        )
                    }
                }
                emit(reply)
            }

            AiProvider.GEMINI -> {
                val model = resolveGeminiModel(settings.activeModel)
                val accumulated = StringBuilder()

                try {
                    withTimeout(DEFAULT_TIMEOUT_MS) {
                        if (attachedBitmap != null) {
                            val promptContent = content {
                                image(attachedBitmap)
                                text(userPrompt)
                            }
                            model.generateContentStream(promptContent).collect { chunk ->
                                val piece = chunk.text.orEmpty()
                                if (piece.isNotEmpty()) {
                                    accumulated.append(piece)
                                    emit(accumulated.toString())
                                }
                            }
                        } else {
                            val pastTurns = history.takeLast(14).map { msg ->
                                content(if (msg.role == "assistant") "model" else "user") {
                                    text(msg.content)
                                }
                            }
                            val chat = model.startChat(history = pastTurns)
                            chat.sendMessageStream(userPrompt).collect { chunk ->
                                val piece = chunk.text.orEmpty()
                                if (piece.isNotEmpty()) {
                                    accumulated.append(piece)
                                    emit(accumulated.toString())
                                }
                            }
                        }
                    }
                    if (accumulated.isBlank()) {
                        throw IllegalStateException("Model AI mengembalikan respons kosong.")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Gemini AI chat generation failed", e)
                    throw e
                }
            }

            else -> {
                val finalPrompt = if (attachedBitmap != null) {
                    val ocrExtracted = runCatching { ocrEngine.recognizeText(attachedBitmap) }.getOrDefault("")
                    if (ocrExtracted.isNotBlank()) "$userPrompt\n\n[Teks Gambar]:\n$ocrExtracted" else userPrompt
                } else {
                    userPrompt
                }
                val fullReply = withTimeout(DEFAULT_TIMEOUT_MS) {
                    externalAiClient.generateChatCompletion(
                        provider = settings.activeProvider,
                        model = settings.activeModel,
                        apiKey = settings.customApiKey,
                        customBaseUrl = settings.customBaseUrl,
                        history = history,
                        userPrompt = finalPrompt
                    )
                }
                emit(fullReply)
            }
        }
    }

    suspend fun solveQuestionStepByStep(
        ocrText: String,
        settings: AppSettings = AppSettings()
    ): String {
        val prompt = """
            Kamu adalah Asisten Belajar AI yang edukatif.
            Analisis teks layar berikut. Jika berisi soal atau pertanyaan belajar, berikan:
            1. **Ringkasan Soal**
            2. **Jawaban Singkat**
            3. **Penjelasan Langkah demi Langkah** yang mudah dipahami.
            Jika bukan soal, rangkum poin penting dari teks tersebut dengan jelas.

            Teks Layar:
            $ocrText
        """.trimIndent()

        return generateSingleTurnReply(settings = settings, prompt = prompt)
    }

    suspend fun translateText(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
        settings: AppSettings = AppSettings()
    ): Pair<String, String> {
        val sourceHint = if (sourceLanguage.equals("Auto", ignoreCase = true)) {
            "Deteksi otomatis bahasa sumber"
        } else {
            "Bahasa sumber: $sourceLanguage"
        }
        val prompt = """
            Tugas: Terjemahkan teks di bawah ini ke bahasa $targetLanguage.
            $sourceHint.
            Balas dalam format tepat dua baris:
            DETECTED: <nama bahasa sumber terdeteksi>
            TRANSLATION: <hasil terjemahan alami dan akurat>

            Teks:
            $text
        """.trimIndent()

        val raw = generateSingleTurnReply(settings = settings, prompt = prompt)
        val detectedLine = raw.lines().firstOrNull { it.startsWith("DETECTED:", ignoreCase = true) }
        val detected = detectedLine?.substringAfter(":")?.trim().orEmpty().ifBlank { sourceLanguage }
        val translationIdx = raw.indexOf("TRANSLATION:", ignoreCase = true)
        val translated = if (translationIdx >= 0) {
            raw.substring(translationIdx + "TRANSLATION:".length).trim()
        } else {
            raw
        }
        return detected to translated
    }

    private suspend fun generateSingleTurnReply(
        settings: AppSettings,
        prompt: String
    ): String = withTimeout(DEFAULT_TIMEOUT_MS) {
        when (settings.activeProvider) {
            AiProvider.FREE_INTERNET -> externalAiClient.generateFreeInternetCompletion(
                model = settings.activeModel,
                history = emptyList(),
                userPrompt = prompt
            )

            AiProvider.GEMINI -> {
                val response = resolveGeminiModel(settings.activeModel).generateContent(prompt)
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("AI tidak mengembalikan jawaban.")
            }

            else -> externalAiClient.generateChatCompletion(
                provider = settings.activeProvider,
                model = settings.activeModel,
                apiKey = settings.customApiKey,
                customBaseUrl = settings.customBaseUrl,
                history = emptyList(),
                userPrompt = prompt
            )
        }
    }
}
