package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalUserDao {
    @Query("SELECT * FROM local_users WHERE usernameLower = :usernameLower LIMIT 1")
    suspend fun findByUsername(usernameLower: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE userId = :userId LIMIT 1")
    suspend fun findById(userId: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE userId = :userId LIMIT 1")
    fun observeById(userId: String): Flow<LocalUserEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: LocalUserEntity)

    @Query("UPDATE local_users SET displayName = :displayName, studyFocus = :studyFocus, updatedAtMillis = :updatedAtMillis WHERE userId = :userId")
    suspend fun updateProfile(userId: String, displayName: String, studyFocus: String, updatedAtMillis: Long)

    @Query("UPDATE local_users SET passwordSalt = :passwordSalt, passwordHash = :passwordHash, securityAnswerHash = :securityAnswerHash, updatedAtMillis = :updatedAtMillis WHERE userId = :userId")
    suspend fun updatePassword(userId: String, passwordSalt: String, passwordHash: String, securityAnswerHash: String, updatedAtMillis: Long)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM conversations WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeConversations(userId: String): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(entity: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(entities: List<ConversationEntity>)

    @Query("UPDATE conversations SET title = :title, updatedAtMillis = :updatedAt WHERE id = :conversationId AND userId = :userId")
    suspend fun renameConversation(userId: String, conversationId: String, title: String, updatedAt: Long)

    @Query("DELETE FROM conversations WHERE id = :conversationId AND userId = :userId")
    suspend fun deleteConversation(userId: String, conversationId: String)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId AND userId = :userId ORDER BY createdAtMillis ASC")
    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId AND userId = :userId ORDER BY createdAtMillis ASC")
    suspend fun getMessagesOnce(userId: String, conversationId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(entity: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(entities: List<ChatMessageEntity>)

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId AND userId = :userId")
    suspend fun deleteMessagesForConversation(userId: String, conversationId: String)

    @Query("DELETE FROM chat_messages WHERE id = :messageId AND userId = :userId")
    suspend fun deleteMessageById(userId: String, messageId: String)

    @Query("DELETE FROM conversations WHERE userId = :userId")
    suspend fun clearAllConversations(userId: String)

    @Query("DELETE FROM chat_messages WHERE userId = :userId")
    suspend fun clearAllMessages(userId: String)
}

@Dao
interface ScanDao {
    @Query("SELECT * FROM scan_history WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeScans(userId: String): Flow<List<ScanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScan(entity: ScanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScans(entities: List<ScanEntity>)

    @Query("DELETE FROM scan_history WHERE id = :scanId AND userId = :userId")
    suspend fun deleteScan(userId: String, scanId: String)

    @Query("DELETE FROM scan_history WHERE userId = :userId")
    suspend fun clearScans(userId: String)
}

@Dao
interface TranslationDao {
    @Query("SELECT * FROM translation_history WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeTranslations(userId: String): Flow<List<TranslationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslation(entity: TranslationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslations(entities: List<TranslationEntity>)

    @Query("DELETE FROM translation_history WHERE id = :translationId AND userId = :userId")
    suspend fun deleteTranslation(userId: String, translationId: String)

    @Query("DELETE FROM translation_history WHERE userId = :userId")
    suspend fun clearTranslations(userId: String)
}
