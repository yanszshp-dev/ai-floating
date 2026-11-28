package com.example.domain.repository

import android.content.ClipboardManager
import android.content.Context
import com.example.core.database.ClipboardDao
import com.example.core.database.ClipboardEntryEntity
import com.example.core.database.QuickNoteDao
import com.example.core.database.QuickNoteEntity
import com.example.domain.model.ClipboardCategory
import com.example.domain.model.ClipboardEntryItem
import com.example.domain.model.NoteCategory
import com.example.domain.model.QuickNoteItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ClipboardRepository(
    private val clipboardDao: ClipboardDao,
    private val activeUserIdProvider: () -> String?
) {
    fun observeEntries(userId: String): Flow<List<ClipboardEntryItem>> =
        clipboardDao.observeEntries(userId).map { list ->
            list.map { entity ->
                ClipboardEntryItem(
                    id = entity.id,
                    content = entity.content,
                    category = entity.category,
                    isPinned = entity.isPinned,
                    createdAtMillis = entity.createdAtMillis,
                    updatedAtMillis = entity.updatedAtMillis
                )
            }
        }

    suspend fun captureSystemClipboardOnce(context: Context): Result<ClipboardEntryItem> {
        val uid = activeUserIdProvider()
            ?: return Result.failure(IllegalStateException("Masuk ke akun terlebih dahulu."))
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return Result.failure(IllegalStateException("Layanan clipboard tidak tersedia."))
        val clip = cm.primaryClip
        val rawText = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
        } else ""

        if (rawText.isBlank()) {
            return Result.failure(
                IllegalStateException(
                    "Clipboard sistem kosong atau akses dibatasi oleh sistem saat aplikasi tidak fokus."
                )
            )
        }

        val now = System.currentTimeMillis()
        val category = inferCategory(rawText)
        val entry = ClipboardEntryEntity(
            id = "clip_${UUID.randomUUID()}",
            userId = uid,
            content = rawText,
            category = category.name,
            isPinned = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        clipboardDao.upsert(entry)
        return Result.success(
            ClipboardEntryItem(
                id = entry.id,
                content = entry.content,
                category = entry.category,
                isPinned = entry.isPinned,
                createdAtMillis = entry.createdAtMillis,
                updatedAtMillis = entry.updatedAtMillis
            )
        )
    }

    suspend fun saveEntry(
        content: String,
        category: String = ClipboardCategory.GENERAL.name,
        existingId: String? = null,
        isPinned: Boolean = false,
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        val uid = activeUserIdProvider() ?: return
        val clean = content.trim()
        if (clean.isBlank()) return
        val now = System.currentTimeMillis()
        clipboardDao.upsert(
            ClipboardEntryEntity(
                id = existingId ?: "clip_${UUID.randomUUID()}",
                userId = uid,
                content = clean,
                category = category,
                isPinned = isPinned,
                createdAtMillis = createdAtMillis,
                updatedAtMillis = now
            )
        )
    }

    suspend fun togglePin(id: String, pinned: Boolean) {
        val uid = activeUserIdProvider() ?: return
        clipboardDao.setPinned(uid, id, pinned, System.currentTimeMillis())
    }

    suspend fun deleteEntry(id: String) {
        val uid = activeUserIdProvider() ?: return
        clipboardDao.delete(uid, id)
    }

    suspend fun clearAll() {
        val uid = activeUserIdProvider() ?: return
        clipboardDao.clearAll(uid)
    }

    private fun inferCategory(text: String): ClipboardCategory {
        val lower = text.lowercase()
        return when {
            lower.startsWith("http://") || lower.startsWith("https://") -> ClipboardCategory.LINK
            text.contains("{") && text.contains("}") || lower.contains("fun ") || lower.contains("import ") ->
                ClipboardCategory.CODE
            lower.contains("soal") || lower.contains("rumus") || lower.contains("definisi") ->
                ClipboardCategory.STUDY
            else -> ClipboardCategory.GENERAL
        }
    }
}

class QuickNotesRepository(
    private val quickNoteDao: QuickNoteDao,
    private val activeUserIdProvider: () -> String?
) {
    fun observeNotes(userId: String): Flow<List<QuickNoteItem>> =
        quickNoteDao.observeNotes(userId).map { list ->
            list.map { e ->
                QuickNoteItem(
                    id = e.id,
                    title = e.title,
                    content = e.content,
                    category = e.category,
                    isChecklist = e.isChecklist,
                    isPinned = e.isPinned,
                    createdAtMillis = e.createdAtMillis,
                    updatedAtMillis = e.updatedAtMillis
                )
            }
        }

    suspend fun saveNote(
        id: String?,
        title: String,
        content: String,
        category: String = NoteCategory.GENERAL.name,
        isChecklist: Boolean = false,
        isPinned: Boolean = false,
        createdAtMillis: Long? = null
    ): String? {
        val uid = activeUserIdProvider() ?: return null
        val noteId = id ?: "note_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        quickNoteDao.upsert(
            QuickNoteEntity(
                id = noteId,
                userId = uid,
                title = title.trim().ifBlank { "Catatan Tanpa Judul" }.take(120),
                content = content,
                category = category,
                isChecklist = isChecklist,
                isPinned = isPinned,
                createdAtMillis = createdAtMillis ?: now,
                updatedAtMillis = now
            )
        )
        return noteId
    }

    suspend fun togglePin(id: String, pinned: Boolean) {
        val uid = activeUserIdProvider() ?: return
        quickNoteDao.setPinned(uid, id, pinned, System.currentTimeMillis())
    }

    suspend fun deleteNote(id: String) {
        val uid = activeUserIdProvider() ?: return
        quickNoteDao.delete(uid, id)
    }

    suspend fun clearAll() {
        val uid = activeUserIdProvider() ?: return
        quickNoteDao.clearAll(uid)
    }
}
