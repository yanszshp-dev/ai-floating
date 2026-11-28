package com.example

import com.example.domain.calculator.MathExpressionParser
import com.example.domain.document.DocumentParser
import com.example.domain.model.AiProvider
import com.example.domain.model.AppSettings
import com.example.domain.model.BubbleGestureAction
import com.example.domain.model.BubbleTheme
import com.example.domain.model.DocumentPageSlice
import com.example.domain.model.FloatingTool
import com.example.domain.model.GestureControlConfig
import com.example.domain.model.QuickToolsConfig
import com.example.domain.model.SupportedAiModels
import com.example.domain.model.ThemePresets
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
        assertTrue(AiProvider.OPENAI.requiresUserApiKey)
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

    @Test
    fun `math parser evaluates arithmetic precedence, decimals, and scientific operations safely`() {
        val precedence = MathExpressionParser.evaluate("2 + 3 * 4 - (6 / 2)")
        assertTrue(precedence is MathExpressionParser.EvalResult.Success)
        assertEquals("11", (precedence as MathExpressionParser.EvalResult.Success).formatted)

        val commaDecimal = MathExpressionParser.evaluate("1,5 × 4 + 2^3")
        assertTrue(commaDecimal is MathExpressionParser.EvalResult.Success)
        assertEquals("14", (commaDecimal as MathExpressionParser.EvalResult.Success).formatted)

        val scientific = MathExpressionParser.evaluate("sqrt(144) + log(100) + sin(90)")
        assertTrue(scientific is MathExpressionParser.EvalResult.Success)
        assertEquals(15.0, (scientific as MathExpressionParser.EvalResult.Success).value, 1e-6)

        val modulo = MathExpressionParser.evaluate("17 % 5")
        assertEquals("2", (modulo as MathExpressionParser.EvalResult.Success).formatted)

        val lnRes = MathExpressionParser.evaluate("ln(e)")
        assertTrue(lnRes is MathExpressionParser.EvalResult.Success)
        assertEquals(1.0, (lnRes as MathExpressionParser.EvalResult.Success).value, 1e-6)
    }

    @Test
    fun `math parser returns descriptive errors for invalid or dangerous inputs`() {
        assertTrue(MathExpressionParser.evaluate("") is MathExpressionParser.EvalResult.Error)
        assertTrue(MathExpressionParser.evaluate("10 / 0") is MathExpressionParser.EvalResult.Error)
        assertTrue(MathExpressionParser.evaluate("10 % 0") is MathExpressionParser.EvalResult.Error)
        assertTrue(MathExpressionParser.evaluate("(2 + 3") is MathExpressionParser.EvalResult.Error)
        assertTrue(MathExpressionParser.evaluate("sqrt(-9)") is MathExpressionParser.EvalResult.Error)
        assertTrue(MathExpressionParser.evaluate("unknownFunc(5)") is MathExpressionParser.EvalResult.Error)
    }

    @Test
    fun `document parser paginates text and builds truncated AI context slices`() {
        val longParagraph = buildString {
            repeat(30) { idx ->
                append("Paragraf ke-${idx + 1} tentang pembelajaran kecerdasan buatan.\n")
            }
        }
        val pages = DocumentParser.paginateText(longParagraph, pageCharLimit = 250)
        assertTrue(pages.size > 1)
        assertEquals(1, pages.first().pageNumber)

        val sliceSpecific = DocumentParser.buildAiContextSlice(
            pages = listOf(
                DocumentPageSlice(1, "Halaman pertama"),
                DocumentPageSlice(2, "Halaman kedua"),
                DocumentPageSlice(3, "Halaman ketiga")
            ),
            selectedPages = setOf(2),
            maxChars = 500
        )
        assertTrue(sliceSpecific.contains("[Halaman 2]"))
        assertFalse(sliceSpecific.contains("[Halaman 1]"))

        val truncated = DocumentParser.buildAiContextSlice(
            pages = listOf(DocumentPageSlice(1, "A".repeat(400))),
            selectedPages = emptySet(),
            maxChars = 100
        )
        assertTrue(truncated.contains("Dipotong pada 100 karakter"))
    }

    @Test
    fun `quick tools config validates visible fallback, deduplication, and recent tool cap`() {
        val invalidAndEmpty = QuickToolsConfig(
            visibleToolIds = listOf("NON_EXISTENT"),
            pinnedToolIds = listOf(FloatingTool.AI_CHAT.name, FloatingTool.AI_CHAT.name, "FAKE"),
            recentToolIds = listOf(
                FloatingTool.CALCULATOR.name,
                FloatingTool.QUICK_NOTES.name,
                FloatingTool.SMART_CLIPBOARD.name,
                FloatingTool.APP_LAUNCHER.name,
                FloatingTool.DOCUMENT_READER.name
            )
        ).validated()

        assertEquals(QuickToolsConfig.defaultVisibleTools(), invalidAndEmpty.visibleToolIds)
        assertEquals(listOf(FloatingTool.AI_CHAT.name), invalidAndEmpty.pinnedToolIds)
        assertEquals(4, invalidAndEmpty.recentToolIds.size)
        assertEquals(FloatingTool.entries.size, QuickToolsConfig.defaultVisibleTools().size)
    }

    @Test
    fun `theme studio presets and gesture config defaults are well-formed`() {
        assertEquals(6, ThemePresets.all.size)
        assertEquals(6, ThemePresets.all.map { it.id }.distinct().size)
        assertEquals("midnight_liquid", ThemePresets.byId("missing_id").id)

        val defaultGestures = GestureControlConfig()
        assertEquals(BubbleGestureAction.TOGGLE_PANEL, defaultGestures.singleTap)
        assertEquals(BubbleGestureAction.OPEN_AI_CHAT, defaultGestures.doubleTap)
        assertEquals(BubbleGestureAction.OPEN_QUICK_MENU, defaultGestures.longPress)
        assertEquals(BubbleGestureAction.AUTO_SOLVE, defaultGestures.swipeUp)
    }
}
