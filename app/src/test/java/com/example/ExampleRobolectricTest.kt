package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.document.DocumentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app metadata and branding strings match configuration`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val developer = context.getString(R.string.developer_credit)
        assertEquals("Floating Bubble AI", appName)
        assertTrue(developer.contains("Yansz"))
    }

    @Test
    fun `document parser extracts paragraphs cleanly from docx zip xml`() {
        val docXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>Ringkasan Materi Fisika</w:t></w:r></w:p>
                <w:p><w:r><w:t>Hukum Newton kedua menyatakan F = m × a.</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(docXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val paragraphs = DocumentParser.extractDocxParagraphs(ByteArrayInputStream(baos.toByteArray()))
        assertEquals(2, paragraphs.size)
        assertEquals("Ringkasan Materi Fisika", paragraphs[0])
        assertTrue(paragraphs[1].contains("F = m"))
    }
}
