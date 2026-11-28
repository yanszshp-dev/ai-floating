package com.example.domain.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.core.database.CalculationHistoryEntity
import com.example.core.database.CalculatorDao
import com.example.core.database.DocumentCacheEntity
import com.example.core.database.DocumentDao
import com.example.core.database.PinnedAppDao
import com.example.core.database.PinnedAppEntity
import com.example.data.preferences.SettingsDataStore
import com.example.domain.calculator.MathExpressionParser
import com.example.domain.document.DocumentParser
import com.example.domain.model.CalculationHistoryItem
import com.example.domain.model.DocumentItem
import com.example.domain.model.DocumentPageSlice
import com.example.domain.model.LaunchableAppItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

class CalculatorRepository(
    private val calculatorDao: CalculatorDao,
    private val settingsDataStore: SettingsDataStore,
    private val activeUserIdProvider: () -> String?
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _expression = MutableStateFlow("")
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _resultPreview = MutableStateFlow("")
    val resultPreview: StateFlow<String> = _resultPreview.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val undoStack = ArrayDeque<String>()

    init {
        scope.launch {
            val saved = settingsDataStore.calculatorExpressionFlow.first()
            if (saved.isNotBlank()) {
                _expression.value = saved
                refreshPreview(saved)
            }
        }
    }

    fun observeHistory(userId: String): Flow<List<CalculationHistoryItem>> =
        calculatorDao.observeHistory(userId).map { list ->
            list.map { e ->
                CalculationHistoryItem(
                    id = e.id,
                    expression = e.expression,
                    result = e.result,
                    createdAtMillis = e.createdAtMillis
                )
            }
        }

    fun updateExpression(next: String) {
        if (next == _expression.value) return
        undoStack.addLast(_expression.value)
        if (undoStack.size > 40) undoStack.removeFirst()
        _expression.value = next
        _errorMessage.value = null
        refreshPreview(next)
        scope.launch { settingsDataStore.updateCalculatorExpression(next) }
    }

    fun appendToken(token: String) {
        updateExpression(_expression.value + token)
    }

    fun backspace() {
        val current = _expression.value
        if (current.isNotEmpty()) {
            updateExpression(current.dropLast(1))
        }
    }

    fun clearExpression() {
        updateExpression("")
        _resultPreview.value = ""
        _errorMessage.value = null
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val prev = undoStack.removeLast()
            _expression.value = prev
            _errorMessage.value = null
            refreshPreview(prev)
            scope.launch { settingsDataStore.updateCalculatorExpression(prev) }
        }
    }

    suspend fun evaluateAndSave(): String? {
        val raw = _expression.value.trim()
        if (raw.isBlank()) return null
        return when (val eval = MathExpressionParser.evaluate(raw)) {
            is MathExpressionParser.EvalResult.Success -> {
                _resultPreview.value = eval.formatted
                _errorMessage.value = null
                val uid = activeUserIdProvider()
                if (!uid.isNullOrBlank()) {
                    calculatorDao.insert(
                        CalculationHistoryEntity(
                            id = "calc_${UUID.randomUUID()}",
                            userId = uid,
                            expression = raw,
                            result = eval.formatted,
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                }
                updateExpression(eval.formatted)
                eval.formatted
            }
            is MathExpressionParser.EvalResult.Error -> {
                _errorMessage.value = eval.message
                null
            }
        }
    }

    suspend fun deleteHistoryItem(id: String) {
        val uid = activeUserIdProvider() ?: return
        calculatorDao.delete(uid, id)
    }

    suspend fun clearHistory() {
        val uid = activeUserIdProvider() ?: return
        calculatorDao.clearAll(uid)
    }

    private fun refreshPreview(raw: String) {
        if (raw.isBlank()) {
            _resultPreview.value = ""
            return
        }
        when (val res = MathExpressionParser.evaluate(raw)) {
            is MathExpressionParser.EvalResult.Success -> _resultPreview.value = res.formatted
            is MathExpressionParser.EvalResult.Error -> _resultPreview.value = ""
        }
    }
}

class DocumentRepository(
    private val documentDao: DocumentDao,
    private val documentParser: DocumentParser,
    private val activeUserIdProvider: () -> String?
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var activeParseJob: Job? = null

    private val _isParsing = MutableStateFlow(false)
    val isParsing: StateFlow<Boolean> = _isParsing.asStateFlow()

    private val _parseProgressFraction = MutableStateFlow(0f)
    val parseProgressFraction: StateFlow<Float> = _parseProgressFraction.asStateFlow()

    private val _parseProgressText = MutableStateFlow("")
    val parseProgressText: StateFlow<String> = _parseProgressText.asStateFlow()

    private val _parseError = MutableStateFlow<String?>(null)
    val parseError: StateFlow<String?> = _parseError.asStateFlow()

    fun observeDocuments(userId: String): Flow<List<DocumentItem>> =
        documentDao.observeDocuments(userId).map { list ->
            list.map { e ->
                val pages = runCatching {
                    json.decodeFromString(ListSerializer(DocumentPageSlice.serializer()), e.pagesJson)
                }.getOrDefault(emptyList())
                DocumentItem(
                    id = e.id,
                    uriString = e.uriString,
                    title = e.title,
                    formatLabel = e.formatLabel,
                    pageCount = e.pageCount,
                    currentPage = e.currentPage,
                    pages = pages,
                    createdAtMillis = e.createdAtMillis
                )
            }
        }

    suspend fun importAndParseUri(uri: Uri): Result<DocumentItem> {
        val uid = activeUserIdProvider()
            ?: return Result.failure(IllegalStateException("Masuk ke akun terlebih dahulu."))
        _isParsing.value = true
        _parseError.value = null
        _parseProgressFraction.value = 0.05f
        _parseProgressText.value = "Membaca dokumen..."

        return try {
            val parseRes = documentParser.parseDocument(uri) { current, total ->
                val safeTotal = total.coerceAtLeast(1)
                _parseProgressFraction.value = current.toFloat() / safeTotal.toFloat()
                _parseProgressText.value = "Mengekstrak halaman $current dari $safeTotal..."
            }
            parseRes.fold(
                onSuccess = { parsed ->
                    val now = System.currentTimeMillis()
                    val docId = "doc_${UUID.randomUUID()}"
                    val entity = DocumentCacheEntity(
                        id = docId,
                        userId = uid,
                        uriString = uri.toString(),
                        title = parsed.title,
                        formatLabel = parsed.formatLabel,
                        pageCount = parsed.pages.size,
                        currentPage = 1,
                        pagesJson = json.encodeToString(ListSerializer(DocumentPageSlice.serializer()), parsed.pages),
                        createdAtMillis = now
                    )
                    documentDao.upsert(entity)
                    Result.success(
                        DocumentItem(
                            id = docId,
                            uriString = entity.uriString,
                            title = entity.title,
                            formatLabel = entity.formatLabel,
                            pageCount = entity.pageCount,
                            currentPage = 1,
                            pages = parsed.pages,
                            createdAtMillis = now
                        )
                    )
                },
                onFailure = { err ->
                    _parseError.value = err.message ?: "Gagal membaca dokumen."
                    Result.failure(err)
                }
            )
        } finally {
            _isParsing.value = false
            _parseProgressFraction.value = 0f
            _parseProgressText.value = ""
        }
    }

    fun registerParseJob(job: Job) {
        activeParseJob = job
    }

    fun cancelParsing() {
        activeParseJob?.cancel()
        activeParseJob = null
        _isParsing.value = false
        _parseProgressFraction.value = 0f
        _parseProgressText.value = ""
    }

    suspend fun updateCurrentPage(docId: String, page: Int) {
        val uid = activeUserIdProvider() ?: return
        documentDao.updateCurrentPage(uid, docId, page)
    }

    suspend fun deleteDocument(docId: String) {
        val uid = activeUserIdProvider() ?: return
        documentDao.delete(uid, docId)
    }

    suspend fun clearCache() {
        val uid = activeUserIdProvider() ?: return
        documentDao.clearAll(uid)
    }
}

class AppLauncherRepository(
    private val context: Context,
    private val pinnedAppDao: PinnedAppDao,
    private val activeUserIdProvider: () -> String?
) {
    private val appContext = context.applicationContext

    fun observePinnedApps(userId: String): Flow<List<LaunchableAppItem>> =
        pinnedAppDao.observePinnedApps(userId).map { list ->
            list.map { e ->
                LaunchableAppItem(
                    packageName = e.packageName,
                    appLabel = e.appLabel,
                    isPinned = true,
                    sortOrder = e.sortOrder
                )
            }
        }

    suspend fun loadLaunchableApps(): List<LaunchableAppItem> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == appContext.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
                LaunchableAppItem(packageName = pkg, appLabel = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appLabel.lowercase() }
    }

    suspend fun pinApp(packageName: String, appLabel: String, currentPinnedCount: Int) {
        val uid = activeUserIdProvider() ?: return
        pinnedAppDao.upsert(
            PinnedAppEntity(
                packageName = packageName,
                userId = uid,
                appLabel = appLabel,
                sortOrder = currentPinnedCount,
                pinnedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun unpinApp(packageName: String) {
        val uid = activeUserIdProvider() ?: return
        pinnedAppDao.delete(uid, packageName)
    }

    suspend fun savePinnedOrder(orderedApps: List<LaunchableAppItem>) {
        val uid = activeUserIdProvider() ?: return
        val now = System.currentTimeMillis()
        val entities = orderedApps.mapIndexed { index, item ->
            PinnedAppEntity(
                packageName = item.packageName,
                userId = uid,
                appLabel = item.appLabel,
                sortOrder = index,
                pinnedAtMillis = now
            )
        }
        pinnedAppDao.upsertAll(entities)
    }

    suspend fun clearPinnedApps() {
        val uid = activeUserIdProvider() ?: return
        pinnedAppDao.clearAll(uid)
    }

    fun launchApp(packageName: String): Result<Unit> {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)
            ?: return Result.failure(IllegalStateException("Aplikasi tidak dapat dibuka atau sudah dihapus."))
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            appContext.startActivity(launchIntent)
        }
    }
}
