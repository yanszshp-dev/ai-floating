package com.example.data.firestore

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val studyFocus: String = "",
    val preferredProvider: String = "GEMINI",
    val preferredModel: String = "gemini-3.8-flash",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val provider: String = "GEMINI",
    val modelName: String = "gemini-3.8-flash",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val sourceTag: String = "USER_INPUT",
    val sourceContext: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreScanRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scanType: String = "AUTO_SOLVE",
    val fingerprint: String = "",
    val extractedText: String = "",
    val aiAnswer: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTranslationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sourceLanguage: String = "Auto",
    val targetLanguage: String = "Indonesian",
    val sourceText: String = "",
    val translatedText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
