package com.example

import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.BubbleTheme
import com.example.domain.model.SupportedAiModels
import com.example.domain.repository.PasswordHasher
import com.example.ocr.QuestionDetector
import com.example.overlay.normalizeUrlOrSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `bubble themes include all 12 custom designs`() {
        assertEquals(12, BubbleTheme.entries.size)
        assertEquals(BubbleTheme.NEON_ORB, BubbleTheme.fromName("UNKNOWN"))
        assertEquals(BubbleTheme.CYBER_CORE, BubbleTheme.fromName("CYBER_CORE"))
    }

    @Test
    fun `question detector detects Indonesian and English questions and deduplicates fingerprints`() {
        val q1 = "1. Hitunglah nilai x dari persamaan 2x + 4 = 12?"
        val q1Whitespace = "1.   hitunglah nilai x dari persamaan   2x + 4 = 12? "
        val q2 = "2. Jelaskan mengapa fotosintesis membutuhkan cahaya matahari."
        val noise = "12:45 WIB"

        assertTrue(QuestionDetector.looksLikeQuestionOrStudyContent(q1))
        assertTrue(QuestionDetector.looksLikeQuestionOrStudyContent(q2))
        assertFalse(QuestionDetector.looksLikeQuestionOrStudyContent(noise))

        val fp1 = QuestionDetector.computeFingerprint(q1)
        val fp1Same = QuestionDetector.computeFingerprint(q1Whitespace)
        val fp2 = QuestionDetector.computeFingerprint(q2)

        assertTrue(fp1.isNotBlank())
        assertEquals(fp1, fp1Same)
        assertNotEquals(fp1, fp2)
    }

    @Test
    fun `browser url normalizer handles domains and search queries`() {
        assertEquals("https://www.google.com", normalizeUrlOrSearch(""))
        assertEquals("https://openai.com", normalizeUrlOrSearch("openai.com"))
        assertEquals("https://example.org/docs", normalizeUrlOrSearch("https://example.org/docs"))
        assertTrue(normalizeUrlOrSearch("hukum newton 2").startsWith("https://www.google.com/search?q="))
    }

    @Test
    fun `default free internet ai requires no server or user api key`() {
        val defaults = AppSettings()
        assertEquals(AiProvider.FREE_INTERNET, defaults.activeProvider)
        assertEquals("openai", defaults.activeModel)
        assertFalse(AiProvider.FREE_INTERNET.requiresUserApiKey)
        assertFalse(AiProvider.GEMINI.requiresUserApiKey)
        assertTrue(SupportedAiModels.modelsFor(AiProvider.FREE_INTERNET).isNotEmpty())
        assertTrue(ApiKeyRequiredCheck())
    }

    @Test
    fun `password hasher uses unique random salts and verifies secrets accurately`() {
        val saltA = PasswordHasher.generateSaltBase64()
        val saltB = PasswordHasher.generateSaltBase64()
        assertNotEquals(saltA, saltB)

        val hashA = PasswordHasher.hashSecret("Rahasia123!", saltA)
        val hashB = PasswordHasher.hashSecret("Rahasia123!", saltB)
        assertNotEquals(hashA, hashB)

        assertTrue(PasswordHasher.verifySecret("Rahasia123!", saltA, hashA))
        assertFalse(PasswordHasher.verifySecret("Salah123!", saltA, hashA))
    }

    private fun ApiKeyRequiredCheck(): Boolean = AiProvider.OPENAI.requiresUserApiKey
}
