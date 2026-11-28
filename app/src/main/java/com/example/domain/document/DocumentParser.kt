package com.example.domain.document

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.model.DocumentPageSlice
import com.example.ocr.OcrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ParsedDocumentResult(
    val title: String,
    val formatLabel: String,
    val pages: List<DocumentPageSlice>
)

class DocumentParser(
    private val context: Context,
    private val ocrEngine: OcrEngine
) {
    suspend fun parseDocument(
        uri: Uri,
        onProgress: (currentPage: Int, totalPages: Int) -> Unit = { _, _ -> }
    ): Result<ParsedDocumentResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri).orEmpty().lowercase()
            val title = queryDisplayName(uri) ?: "Dokumen"
            val lowerTitle = title.lowercase()

            when {
                mime == "application/pdf" || lowerTitle.endsWith(".pdf") -> {
                    parsePdfDocument(uri, title, onProgress)
                }
                mime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ||
                    lowerTitle.endsWith(".docx") -> {
                    resolver.openInputStream(uri)?.use { stream ->
                        parseDocxDocument(stream, title, onProgress)
                    } ?: error("Tidak dapat membuka file DOCX.")
                }
                else -> {
                    resolver.openInputStream(uri)?.use { stream ->
                        parsePlainTextDocument(stream, title, lowerTitle, onProgress)
                    } ?: error("Tidak dapat membuka file dokumen.")
                }
            }
        }
    }

    private suspend fun parsePdfDocument(
        uri: Uri,
        title: String,
        onProgress: (Int, Int) -> Unit
    ): ParsedDocumentResult {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("File PDF tidak dapat diakses melalui Storage Access Framework.")
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val total = renderer.pageCount
                if (total == 0) error("Dokumen PDF kosong (0 halaman).")

                val maxPages = total.coerceAtMost(MAX_LOCAL_PDF_PAGES)
                val pages = mutableListOf<DocumentPageSlice>()
                for (index in 0 until maxPages) {
                    onProgress(index + 1, maxPages)
                    renderer.openPage(index).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceIn(480, 1800)
                        val height = (page.height * scale).coerceIn(640, 2400)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val text = ocrEngine.recognizeText(bitmap).trim()
                            pages += DocumentPageSlice(
                                pageNumber = index + 1,
                                text = text.ifBlank { "[Halaman ${index + 1}: tidak ada teks terbaca]" }
                            )
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                if (total > MAX_LOCAL_PDF_PAGES) {
                    pages += DocumentPageSlice(
                        pageNumber = MAX_LOCAL_PDF_PAGES + 1,
                        text = "[Catatan: PDF memiliki $total halaman. Untuk menjaga performa perangkat, $MAX_LOCAL_PDF_PAGES halaman pertama telah diekstrak.]"
                    )
                }
                return ParsedDocumentResult(
                    title = title,
                    formatLabel = "PDF ($total hal)",
                    pages = pages
                )
            }
        }
    }

    private fun parseDocxDocument(
        stream: InputStream,
        title: String,
        onProgress: (Int, Int) -> Unit
    ): ParsedDocumentResult {
        val rawParagraphs = extractDocxParagraphs(stream)
        val combined = rawParagraphs.joinToString("\n\n").trim()
        if (combined.isBlank()) error("Tidak ada teks yang dapat diekstrak dari dokumen DOCX ini.")
        val chunks = paginateText(combined, CHARS_PER_VIRTUAL_PAGE)
        onProgress(chunks.size, chunks.size)
        return ParsedDocumentResult(
            title = title,
            formatLabel = "DOCX",
            pages = chunks
        )
    }

    private fun parsePlainTextDocument(
        stream: InputStream,
        title: String,
        lowerTitle: String,
        onProgress: (Int, Int) -> Unit
    ): ParsedDocumentResult {
        val text = stream.bufferedReader(Charsets.UTF_8).use { reader ->
            val buf = CharArray(MAX_TEXT_CHARS_READ)
            val count = reader.read(buf)
            if (count <= 0) "" else String(buf, 0, count)
        }.trim()
        if (text.isBlank()) error("Dokumen teks kosong atau format biner tidak didukung.")
        val extLabel = lowerTitle.substringAfterLast('.', "TXT").uppercase().take(8)
        val chunks = paginateText(text, CHARS_PER_VIRTUAL_PAGE)
        onProgress(chunks.size, chunks.size)
        return ParsedDocumentResult(
            title = title,
            formatLabel = extLabel,
            pages = chunks
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    companion object {
        private const val MAX_LOCAL_PDF_PAGES = 25
        private const val CHARS_PER_VIRTUAL_PAGE = 2200
        private const val MAX_TEXT_CHARS_READ = 180_000
        const val AI_CONTEXT_MAX_CHARS = 5500

        fun paginateText(text: String, pageCharLimit: Int = CHARS_PER_VIRTUAL_PAGE): List<DocumentPageSlice> {
            val clean = text.trim()
            if (clean.isEmpty()) return emptyList()
            val pages = mutableListOf<DocumentPageSlice>()
            var cursor = 0
            var pageNo = 1
            while (cursor < clean.length) {
                var end = (cursor + pageCharLimit).coerceAtMost(clean.length)
                if (end < clean.length) {
                    val breakIdx = clean.lastIndexOf('\n', end)
                    if (breakIdx > cursor + pageCharLimit / 2) {
                        end = breakIdx
                    }
                }
                val slice = clean.substring(cursor, end).trim()
                if (slice.isNotEmpty()) {
                    pages += DocumentPageSlice(pageNo++, slice)
                }
                cursor = end
            }
            return pages
        }

        fun extractDocxParagraphs(stream: InputStream): List<String> {
            ZipInputStream(stream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val factory = XmlPullParserFactory.newInstance()
                        factory.isNamespaceAware = true
                        val parser = factory.newPullParser()
                        parser.setInput(zip, "UTF-8")

                        val paragraphs = mutableListOf<String>()
                        val currentParagraph = StringBuilder()
                        var event = parser.eventType
                        while (event != XmlPullParser.END_DOCUMENT) {
                            when (event) {
                                XmlPullParser.START_TAG -> {
                                    when (parser.name) {
                                        "p" -> currentParagraph.clear()
                                        "tab" -> currentParagraph.append("\t")
                                        "br" -> currentParagraph.append("\n")
                                        "t" -> currentParagraph.append(parser.nextText())
                                    }
                                }
                                XmlPullParser.END_TAG -> {
                                    if (parser.name == "p") {
                                        val line = currentParagraph.toString().trim()
                                        if (line.isNotEmpty()) paragraphs += line
                                    }
                                }
                            }
                            event = parser.next()
                        }
                        return paragraphs
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            return emptyList()
        }

        fun buildAiContextSlice(
            pages: List<DocumentPageSlice>,
            selectedPages: Set<Int>,
            maxChars: Int = AI_CONTEXT_MAX_CHARS
        ): String {
            val chosen = if (selectedPages.isEmpty()) pages else pages.filter { it.pageNumber in selectedPages }
            val combined = chosen.joinToString("\n\n") { "[Halaman ${it.pageNumber}]\n${it.text}" }.trim()
            return if (combined.length > maxChars) {
                combined.take(maxChars) + "\n\n[...Dipotong pada $maxChars karakter sesuai batas konteks AI...]"
            } else {
                combined
            }
        }
    }
}
