package com.example.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class OcrEngine {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeText(bitmap: Bitmap): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizer.process(image).await()
        return result.text.trim()
    }
}

object QuestionDetector {
    private val questionKeywords = listOf(
        "?", "tentukan", "hitunglah", "hitung", "jelaskan", "mengapa", "bagaimana",
        "apakah", "sebutkan", "analisis", "carilah", "selesaikan", "nilai dari",
        "berapakah", "berapa", "manakah", "pilihan", "soal", "pertanyaan",
        "calculate", "solve", "find the", "what is", "why", "how", "explain",
        "determine", "evaluate", "simplify", "choose", "which of the"
    )

    private val optionRegex = Regex("""(?m)^\s*([A-Ea-e][.)]|\d+[.)])\s+\S+""")
    private val equationRegex = Regex("""[0-9xXyYnN]\s*[=+\-*/÷×^]\s*[0-9xXyYnN]""")

    fun normalizeForFingerprint(text: String): String {
        return text.lowercase()
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""[^\p{L}\p{N}\s?+=/*-]"""), "")
            .trim()
    }

    fun computeFingerprint(text: String): String {
        val normalized = normalizeForFingerprint(text)
        if (normalized.isBlank()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun looksLikeQuestionOrStudyContent(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length < 12) return false
        val lower = trimmed.lowercase()
        if (questionKeywords.any { lower.contains(it) }) return true
        if (optionRegex.containsMatchIn(trimmed)) return true
        if (equationRegex.containsMatchIn(trimmed)) return true
        return false
    }
}
