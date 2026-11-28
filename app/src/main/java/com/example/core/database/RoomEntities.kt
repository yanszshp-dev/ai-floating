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
    val updatedAtMillis: Long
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
