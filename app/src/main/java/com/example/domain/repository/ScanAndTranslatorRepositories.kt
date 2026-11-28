package com.example.domain.repository

import com.example.core.database.ScanDao
import com.example.core.database.ScanEntity
import com.example.core.database.TranslationDao
import com.example.core.database.TranslationEntity
import com.example.data.firestore.FirestoreScanRecord
import com.example.data.firestore.FirestoreTranslationRecord
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.domain.model.ScanHistoryItem
import com.example.domain.model.TranslationHistoryItem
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ScanRepository(
    private val scanDao: ScanDao,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val activeUserIdProvider: () -> String? = { auth.currentUser?.uid }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    private fun currentUid(): String? = activeUserIdProvider()?.takeIf { it.isNotBlank() }

    private fun isCloudSyncAuthorized(userId: String): Boolean {
        val firebaseUid = auth.currentUser?.uid
        return !firebaseUid.isNullOrBlank() && firebaseUid == userId
    }

    fun observeScans(userId: String): Flow<List<ScanHistoryItem>> {
        startSync(userId)
        return scanDao.observeScans(userId).map { entities ->
            entities.map {
                ScanHistoryItem(
                    id = it.id,
                    scanType = it.scanType,
                    fingerprint = it.fingerprint,
                    extractedText = it.extractedText,
                    aiAnswer = it.aiAnswer,
                    createdAtMillis = it.createdAtMillis
                )
            }
        }
    }

    private fun startSync(userId: String) {
        if (userId.isBlank() || !isCloudSyncAuthorized(userId) || syncJob?.isActive == true) return
        val path = "users/$userId/scans"
        syncJob = scope.launch {
            db.collection("users").document(userId).collection("scans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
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
                .collect { snap ->
                    val items = snap.toObjects(
                        FirestoreScanRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { rec ->
                        ScanEntity(
                            id = rec.id,
                            userId = rec.userId,
                            scanType = rec.scanType,
                            fingerprint = rec.fingerprint,
                            extractedText = rec.extractedText,
                            aiAnswer = rec.aiAnswer,
                            createdAtMillis = rec.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                    scanDao.upsertScans(items)
                }
        }
    }

    suspend fun saveScan(
        scanType: String,
        fingerprint: String,
        extractedText: String,
        aiAnswer: String
    ): Result<String> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        val scanId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val cleanText = extractedText.trim().take(16000)
        val cleanAnswer = aiAnswer.trim().take(32000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Teks OCR kosong."))

        val entity = ScanEntity(
            id = scanId,
            userId = uid,
            scanType = if (scanType == "CROP_SCAN") "CROP_SCAN" else "AUTO_SOLVE",
            fingerprint = fingerprint.take(128).ifBlank { scanId },
            extractedText = cleanText,
            aiAnswer = cleanAnswer,
            createdAtMillis = now
        )
        scanDao.upsertScan(entity)

        if (!isCloudSyncAuthorized(uid)) return Result.success(scanId)

        val path = "users/$uid/scans/$scanId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "scanType" to entity.scanType,
                "fingerprint" to entity.fingerprint,
                "extractedText" to entity.extractedText,
                "aiAnswer" to entity.aiAnswer,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("scans").document(scanId).set(payload).await()
            Result.success(scanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearScans(): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        scanDao.clearScans(uid)
        if (!isCloudSyncAuthorized(uid)) return Result.success(Unit)

        val path = "users/$uid/scans"
        return try {
            val docs = db.collection("users").document(uid).collection("scans").get().await()
            for (d in docs.documents) d.reference.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

class TranslatorRepository(
    private val translationDao: TranslationDao,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val activeUserIdProvider: () -> String? = { auth.currentUser?.uid }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    private fun currentUid(): String? = activeUserIdProvider()?.takeIf { it.isNotBlank() }

    private fun isCloudSyncAuthorized(userId: String): Boolean {
        val firebaseUid = auth.currentUser?.uid
        return !firebaseUid.isNullOrBlank() && firebaseUid == userId
    }

    fun observeTranslations(userId: String): Flow<List<TranslationHistoryItem>> {
        startSync(userId)
        return translationDao.observeTranslations(userId).map { list ->
            list.map {
                TranslationHistoryItem(
                    id = it.id,
                    sourceLanguage = it.sourceLanguage,
                    targetLanguage = it.targetLanguage,
                    sourceText = it.sourceText,
                    translatedText = it.translatedText,
                    createdAtMillis = it.createdAtMillis
                )
            }
        }
    }

    private fun startSync(userId: String) {
        if (userId.isBlank() || !isCloudSyncAuthorized(userId) || syncJob?.isActive == true) return
        val path = "users/$userId/translations"
        syncJob = scope.launch {
            db.collection("users").document(userId).collection("translations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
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
                .collect { snap ->
                    val entities = snap.toObjects(
                        FirestoreTranslationRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { rec ->
                        TranslationEntity(
                            id = rec.id,
                            userId = rec.userId,
                            sourceLanguage = rec.sourceLanguage,
                            targetLanguage = rec.targetLanguage,
                            sourceText = rec.sourceText,
                            translatedText = rec.translatedText,
                            createdAtMillis = rec.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                    translationDao.upsertTranslations(entities)
                }
        }
    }

    suspend fun saveTranslation(
        sourceLanguage: String,
        targetLanguage: String,
        sourceText: String,
        translatedText: String
    ): Result<String> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        val trId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val entity = TranslationEntity(
            id = trId,
            userId = uid,
            sourceLanguage = sourceLanguage.take(40).ifBlank { "Auto" },
            targetLanguage = targetLanguage.take(40).ifBlank { "Indonesian" },
            sourceText = sourceText.trim().take(8000),
            translatedText = translatedText.trim().take(16000),
            createdAtMillis = now
        )
        translationDao.upsertTranslation(entity)

        if (!isCloudSyncAuthorized(uid)) return Result.success(trId)

        val path = "users/$uid/translations/$trId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "sourceLanguage" to entity.sourceLanguage,
                "targetLanguage" to entity.targetLanguage,
                "sourceText" to entity.sourceText,
                "translatedText" to entity.translatedText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("translations").document(trId).set(payload).await()
            Result.success(trId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearTranslations(): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Belum login."))
        translationDao.clearTranslations(uid)
        if (!isCloudSyncAuthorized(uid)) return Result.success(Unit)

        val path = "users/$uid/translations"
        return try {
            val docs = db.collection("users").document(uid).collection("translations").get().await()
            for (d in docs.documents) d.reference.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
