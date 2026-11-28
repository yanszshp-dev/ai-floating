package com.example.domain.repository

import android.graphics.Bitmap
import com.example.ai.AiOrchestrator
import com.example.core.database.ChatDao
import com.example.core.database.ChatMessageEntity
import com.example.core.database.ConversationEntity
import com.example.data.firestore.FirestoreChatMessage
import com.example.data.firestore.FirestoreConversation
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.preferences.SettingsDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.ChatConversation
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Shared AI Chat Repository used identically by both the Main App Chat Screen
 * and the Floating Bubble Overlay Panel so conversations, messages, active
 * conversation ID, and streaming generation state remain 100% synchronized.
 */
class ChatRepository(
    private val chatDao: ChatDao,
    private val db: FirebaseFirestore,
    private val settingsDataStore: SettingsDataStore,
    private val aiOrchestrator: AiOrchestrator,
    private val auth: FirebaseAuth = Firebase.auth,
    private val activeUserIdProvider: () -> String? = { auth.currentUser?.uid }
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _streamingAssistantText = MutableStateFlow<String?>(null)
    val streamingAssistantText: StateFlow<String?> = _streamingAssistantText.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var firestoreSyncJob: Job? = null
    private var messagesSyncJob: Job? = null

    init {
        repoScope.launch {
            val savedId = settingsDataStore.activeConversationIdFlow.first()
            if (!savedId.isNullOrBlank()) {
                _activeConversationId.value = savedId
            }
        }
    }

    private fun currentUid(): String? = activeUserIdProvider()?.takeIf { it.isNotBlank() }

    private fun isCloudSyncAuthorized(userId: String): Boolean {
        val firebaseUid = auth.currentUser?.uid
        return !firebaseUid.isNullOrBlank() && firebaseUid == userId
    }

    fun observeConversations(userId: String): Flow<List<ChatConversation>> {
        startConversationSync(userId)
        return chatDao.observeConversations(userId).map { list ->
            list.map { entity ->
                ChatConversation(
                    id = entity.id,
                    title = entity.title,
                    provider = entity.provider,
                    modelName = entity.modelName,
                    lastMessagePreview = entity.lastMessagePreview,
                    messageCount = entity.messageCount,
                    updatedAtMillis = entity.updatedAtMillis
                )
            }
        }
    }

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> {
        startMessageSync(userId, conversationId)
        return chatDao.observeMessages(userId, conversationId).map { list ->
            list.map { entity ->
                ChatMessage(
                    id = entity.id,
                    conversationId = entity.conversationId,
                    role = entity.role,
                    content = entity.content,
                    source = MessageSource.fromTag(entity.sourceTag),
                    sourceContext = entity.sourceContext,
                    createdAtMillis = entity.createdAtMillis
                )
            }
        }
    }

    private fun startConversationSync(userId: String) {
        if (userId.isBlank() || !isCloudSyncAuthorized(userId)) return
        if (firestoreSyncJob?.isActive == true) return
        val path = "users/$userId/conversations"
        firestoreSyncJob = repoScope.launch {
            db.collection("users").document(userId).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (isCloudSyncAuthorized(userId)) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                }
                .collect { snapshot ->
                    val entities = snapshot.toObjects(
                        FirestoreConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { conv ->
                        ConversationEntity(
                            id = conv.id,
                            userId = conv.userId,
                            title = conv.title,
                            provider = conv.provider,
                            modelName = conv.modelName,
                            lastMessagePreview = conv.lastMessagePreview,
                            messageCount = conv.messageCount.toInt(),
                            updatedAtMillis = conv.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                    chatDao.upsertConversations(entities)
                    if (_activeConversationId.value == null && entities.isNotEmpty()) {
                        selectConversation(entities.first().id)
                    }
                }
        }
    }

    private fun startMessageSync(userId: String, conversationId: String) {
        if (userId.isBlank() || conversationId.isBlank() || !isCloudSyncAuthorized(userId)) return
        messagesSyncJob?.cancel()
        val path = "users/$userId/conversations/$conversationId/messages"
        messagesSyncJob = repoScope.launch {
            db.collection("users").document(userId)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (isCloudSyncAuthorized(userId)) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                }
                .collect { snapshot ->
                    val entities = snapshot.toObjects(
                        FirestoreChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { msg ->
                        ChatMessageEntity(
                            id = msg.id,
                            conversationId = msg.conversationId,
                            userId = msg.userId,
                            role = msg.role,
                            content = msg.content,
                            sourceTag = msg.sourceTag,
                            sourceContext = msg.sourceContext,
                            createdAtMillis = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                    chatDao.upsertMessages(entities)
                }
        }
    }

    suspend fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
        settingsDataStore.setActiveConversationId(conversationId)
    }

    suspend fun createNewConversation(
        title: String = "Percakapan Baru",
        settings: AppSettings
    ): Result<String> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        val convId = UUID.randomUUID().toString()
        val cleanTitle = title.trim().ifBlank { "Percakapan Baru" }.take(120)
        val now = System.currentTimeMillis()
        val entity = ConversationEntity(
            id = convId,
            userId = uid,
            title = cleanTitle,
            provider = settings.activeProvider.id,
            modelName = settings.activeModel,
            lastMessagePreview = "",
            messageCount = 0,
            updatedAtMillis = now
        )
        chatDao.upsertConversation(entity)
        selectConversation(convId)

        if (!isCloudSyncAuthorized(uid)) return Result.success(convId)

        val path = "users/$uid/conversations/$convId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "provider" to settings.activeProvider.id.take(32),
                "modelName" to settings.activeModel.take(64),
                "lastMessagePreview" to "",
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("conversations").document(convId)
                .set(payload).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameConversation(conversationId: String, newTitle: String): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        val clean = newTitle.trim().take(120)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Judul tidak boleh kosong."))
        val now = System.currentTimeMillis()
        chatDao.renameConversation(uid, conversationId, clean, now)

        if (!isCloudSyncAuthorized(uid)) return Result.success(Unit)

        val path = "users/$uid/conversations/$conversationId"
        return try {
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .update(
                    mapOf(
                        "title" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        chatDao.deleteMessagesForConversation(uid, conversationId)
        chatDao.deleteConversation(uid, conversationId)
        if (_activeConversationId.value == conversationId) {
            selectConversation(null)
        }

        if (!isCloudSyncAuthorized(uid)) return Result.success(Unit)

        val path = "users/$uid/conversations/$conversationId"
        return try {
            val msgsSnap = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").get().await()
            for (doc in msgsSnap.documents) {
                doc.reference.delete().await()
            }
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearConversationMessages(conversationId: String): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        chatDao.deleteMessagesForConversation(uid, conversationId)
        if (!isCloudSyncAuthorized(uid)) return Result.success(Unit)

        val path = "users/$uid/conversations/$conversationId"
        return try {
            val msgsSnap = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").get().await()
            for (doc in msgsSnap.documents) {
                doc.reference.delete().await()
            }
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .update(
                    mapOf(
                        "lastMessagePreview" to "",
                        "messageCount" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun sendMessage(
        promptText: String,
        source: MessageSource = MessageSource.USER_INPUT,
        sourceContext: String? = null,
        attachedBitmap: Bitmap? = null,
        settings: AppSettings
    ) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isBlank()) return
        val uid = currentUid() ?: run {
            _chatError.value = "Silakan masuk dengan akun Anda terlebih dahulu."
            return
        }

        activeGenerationJob?.cancel()
        _chatError.value = null

        activeGenerationJob = repoScope.launch {
            _isGenerating.value = true
            _streamingAssistantText.value = ""

            try {
                var convId = _activeConversationId.value
                if (convId.isNullOrBlank()) {
                    val autoTitle = cleanPrompt.lines().firstOrNull().orEmpty().take(48).ifBlank { "Percakapan AI" }
                    val res = createNewConversation(autoTitle, settings)
                    convId = res.getOrNull() ?: _activeConversationId.value
                }
                val finalConvId = convId ?: return@launch

                val existingHistory = chatDao.getMessagesOnce(uid, finalConvId).map {
                    ChatMessage(
                        id = it.id,
                        conversationId = it.conversationId,
                        role = it.role,
                        content = it.content,
                        source = MessageSource.fromTag(it.sourceTag),
                        sourceContext = it.sourceContext,
                        createdAtMillis = it.createdAtMillis
                    )
                }

                val userMsgId = UUID.randomUUID().toString()
                val userNow = System.currentTimeMillis()
                val userEntity = ChatMessageEntity(
                    id = userMsgId,
                    conversationId = finalConvId,
                    userId = uid,
                    role = "user",
                    content = cleanPrompt.take(32000),
                    sourceTag = source.tag,
                    sourceContext = sourceContext?.take(8000),
                    createdAtMillis = userNow
                )
                chatDao.upsertMessage(userEntity)
                persistMessageToFirestore(uid, userEntity)

                var latestReply = ""
                aiOrchestrator.streamChatReply(
                    settings = settings,
                    history = existingHistory,
                    userPrompt = if (!sourceContext.isNullOrBlank()) {
                        "[Sumber: ${source.label}]\nKonteks:\n$sourceContext\n\nPermintaan:\n$cleanPrompt"
                    } else {
                        cleanPrompt
                    },
                    attachedBitmap = attachedBitmap
                ).collect { partial ->
                    latestReply = partial
                    _streamingAssistantText.value = partial
                }

                if (latestReply.isNotBlank()) {
                    val assistantMsgId = UUID.randomUUID().toString()
                    val assistantNow = System.currentTimeMillis()
                    val assistantEntity = ChatMessageEntity(
                        id = assistantMsgId,
                        conversationId = finalConvId,
                        userId = uid,
                        role = "assistant",
                        content = latestReply.take(32000),
                        sourceTag = source.tag,
                        sourceContext = null,
                        createdAtMillis = assistantNow
                    )
                    chatDao.upsertMessage(assistantEntity)
                    persistMessageToFirestore(uid, assistantEntity)

                    val totalCount = chatDao.getMessagesOnce(uid, finalConvId).size
                    updateConversationMetadata(
                        uid = uid,
                        conversationId = finalConvId,
                        title = if (existingHistory.isEmpty()) cleanPrompt.take(48) else null,
                        preview = latestReply.take(280),
                        count = totalCount,
                        settings = settings
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatError.value = e.localizedMessage ?: "Terjadi kesalahan saat memanggil AI."
            } finally {
                _streamingAssistantText.value = null
                _isGenerating.value = false
            }
        }
    }

    fun regenerateLastAssistantMessage(settings: AppSettings) {
        val uid = currentUid() ?: return
        val convId = _activeConversationId.value ?: return
        repoScope.launch {
            val msgs = chatDao.getMessagesOnce(uid, convId)
            val lastUser = msgs.lastOrNull { it.role == "user" } ?: return@launch
            val lastAssistant = msgs.lastOrNull { it.role == "assistant" }
            if (lastAssistant != null && lastAssistant.createdAtMillis >= lastUser.createdAtMillis) {
                chatDao.deleteMessageById(uid, lastAssistant.id)
                if (isCloudSyncAuthorized(uid)) {
                    try {
                        db.collection("users").document(uid)
                            .collection("conversations").document(convId)
                            .collection("messages").document(lastAssistant.id)
                            .delete().await()
                    } catch (_: Exception) {
                    }
                }
            }
            sendMessage(
                promptText = lastUser.content,
                source = MessageSource.fromTag(lastUser.sourceTag),
                sourceContext = lastUser.sourceContext,
                settings = settings
            )
        }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _streamingAssistantText.value = null
        _isGenerating.value = false
    }

    fun clearError() {
        _chatError.value = null
    }

    suspend fun clearAllUserData() {
        val uid = currentUid() ?: return
        stopGeneration()
        firestoreSyncJob?.cancel()
        messagesSyncJob?.cancel()
        chatDao.clearAllMessages(uid)
        chatDao.clearAllConversations(uid)
        _activeConversationId.value = null
    }

    private suspend fun persistMessageToFirestore(uid: String, entity: ChatMessageEntity) {
        if (!isCloudSyncAuthorized(uid)) return
        val path = "users/$uid/conversations/${entity.conversationId}/messages/${entity.id}"
        try {
            val payload = mapOf(
                "userId" to uid,
                "conversationId" to entity.conversationId,
                "role" to entity.role,
                "content" to entity.content,
                "sourceTag" to entity.sourceTag.take(64),
                "sourceContext" to entity.sourceContext?.take(8000),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid)
                .collection("conversations").document(entity.conversationId)
                .collection("messages").document(entity.id)
                .set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    private suspend fun updateConversationMetadata(
        uid: String,
        conversationId: String,
        title: String?,
        preview: String,
        count: Int,
        settings: AppSettings
    ) {
        val localExisting = chatDao.observeConversations(uid).first().firstOrNull { it.id == conversationId }
        val resolvedTitle = (title ?: localExisting?.title ?: "Percakapan AI").take(120)
        chatDao.upsertConversation(
            ConversationEntity(
                id = conversationId,
                userId = uid,
                title = resolvedTitle,
                provider = settings.activeProvider.id,
                modelName = settings.activeModel,
                lastMessagePreview = preview.take(300),
                messageCount = count,
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        if (!isCloudSyncAuthorized(uid)) return

        val path = "users/$uid/conversations/$conversationId"
        try {
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            val snap = docRef.get().await()
            val currentTitle = snap.getString("title") ?: resolvedTitle
            val finalTitle = (title ?: currentTitle).take(120)
            docRef.update(
                mapOf(
                    "title" to finalTitle,
                    "provider" to settings.activeProvider.id.take(32),
                    "modelName" to settings.activeModel.take(64),
                    "lastMessagePreview" to preview.take(300),
                    "messageCount" to count.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }
}
