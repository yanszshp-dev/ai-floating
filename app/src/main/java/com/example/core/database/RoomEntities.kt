package com.example.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_users",
    indices = [Index(value = ["usernameLower"], unique = true)]
)
data class LocalUserEntity(
    @PrimaryKey val userId: String,
    val username: String,
    val usernameLower: String,
    val displayName: String,
    val studyFocus: String,
    val passwordSalt: String,
    val passwordHash: String,
    val securityQuestion: String,
    val securityAnswerHash: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val passwordChangedAtMillis: Long = createdAtMillis
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val provider: String,
    val modelName: String,
    val lastMessagePreview: String,
    val messageCount: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val userId: String,
    val role: String,
    val content: String,
    val sourceTag: String,
    val sourceContext: String?,
    val createdAtMillis: Long
)

@Entity(tableName = "scan_history")
data class ScanEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val scanType: String,
    val fingerprint: String,
    val extractedText: String,
    val aiAnswer: String,
    val createdAtMillis: Long
)

@Entity(tableName = "translation_history")
data class TranslationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val sourceText: String,
    val translatedText: String,
    val createdAtMillis: Long
)

@Entity(tableName = "clipboard_entries")
data class ClipboardEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val content: String,
    val category: String,
    val isPinned: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "quick_notes")
data class QuickNoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val content: String,
    val category: String,
    val isChecklist: Boolean,
    val isPinned: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val expression: String,
    val result: String,
    val createdAtMillis: Long
)

@Entity(tableName = "document_cache")
data class DocumentCacheEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val uriString: String,
    val title: String,
    val formatLabel: String,
    val pageCount: Int,
    val currentPage: Int,
    val pagesJson: String,
    val createdAtMillis: Long
)

@Entity(tableName = "pinned_apps")
data class PinnedAppEntity(
    @PrimaryKey val packageName: String,
    val userId: String,
    val appLabel: String,
    val sortOrder: Int,
    val pinnedAtMillis: Long
)
