package com.example.core.di

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.ai.AiOrchestrator
import com.example.core.database.AppDatabase
import com.example.core.network.ExternalAiApiClient
import com.example.core.security.BiometricAuthManager
import com.example.data.preferences.SettingsDataStore
import com.example.domain.document.DocumentParser
import com.example.domain.model.ServiceStatusState
import com.example.domain.repository.AppLauncherRepository
import com.example.domain.repository.CalculatorRepository
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.ClipboardRepository
import com.example.domain.repository.DocumentRepository
import com.example.domain.repository.LocalAuthRepository
import com.example.domain.repository.QuickNotesRepository
import com.example.domain.repository.ScanRepository
import com.example.domain.repository.TranslatorRepository
import com.example.domain.repository.UserProfileRepository
import com.example.ocr.OcrEngine
import com.example.scanner.AccessibilityScanManager
import com.example.scanner.AutoSolveController
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow

class AppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }

    val appDatabase: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val biometricAuthManager: BiometricAuthManager by lazy {
        BiometricAuthManager(appContext)
    }

    val localAuthRepository: LocalAuthRepository by lazy {
        LocalAuthRepository(
            localUserDao = appDatabase.localUserDao(),
            settingsDataStore = settingsDataStore,
            biometricAuthManager = biometricAuthManager
        )
    }

    val ocrEngine: OcrEngine by lazy {
        OcrEngine()
    }

    val externalAiApiClient: ExternalAiApiClient by lazy {
        ExternalAiApiClient()
    }

    val aiOrchestrator: AiOrchestrator by lazy {
        AiOrchestrator(
            externalAiClient = externalAiApiClient,
            ocrEngine = ocrEngine
        )
    }

    val userProfileRepository: UserProfileRepository by lazy {
        UserProfileRepository(firestore)
    }

    val chatRepository: ChatRepository by lazy {
        ChatRepository(
            chatDao = appDatabase.chatDao(),
            db = firestore,
            settingsDataStore = settingsDataStore,
            aiOrchestrator = aiOrchestrator,
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val scanRepository: ScanRepository by lazy {
        ScanRepository(
            scanDao = appDatabase.scanDao(),
            db = firestore,
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val translatorRepository: TranslatorRepository by lazy {
        TranslatorRepository(
            translationDao = appDatabase.translationDao(),
            db = firestore,
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val clipboardRepository: ClipboardRepository by lazy {
        ClipboardRepository(
            clipboardDao = appDatabase.clipboardDao(),
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val quickNotesRepository: QuickNotesRepository by lazy {
        QuickNotesRepository(
            quickNoteDao = appDatabase.quickNoteDao(),
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val calculatorRepository: CalculatorRepository by lazy {
        CalculatorRepository(
            calculatorDao = appDatabase.calculatorDao(),
            settingsDataStore = settingsDataStore,
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val documentParser: DocumentParser by lazy {
        DocumentParser(
            context = appContext,
            ocrEngine = ocrEngine
        )
    }

    val documentRepository: DocumentRepository by lazy {
        DocumentRepository(
            documentDao = appDatabase.documentDao(),
            documentParser = documentParser,
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val appLauncherRepository: AppLauncherRepository by lazy {
        AppLauncherRepository(
            context = appContext,
            pinnedAppDao = appDatabase.pinnedAppDao(),
            activeUserIdProvider = { localAuthRepository.currentUserId.value }
        )
    }

    val accessibilityScanManager: AccessibilityScanManager by lazy {
        AccessibilityScanManager(appContext)
    }

    val autoSolveController: AutoSolveController by lazy {
        AutoSolveController(
            accessibilityScanManager = accessibilityScanManager,
            ocrEngine = ocrEngine,
            aiOrchestrator = aiOrchestrator,
            scanRepository = scanRepository,
            settingsDataStore = settingsDataStore
        )
    }

    val serviceStatus = MutableStateFlow(ServiceStatusState())
    val pickedGalleryUris = MutableStateFlow<List<Uri>>(emptyList())
    val pendingDocumentUri = MutableStateFlow<Uri?>(null)
    val lastCropOcrText = MutableStateFlow("")
    val isCropProcessing = MutableStateFlow(false)

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppContainer(context).also { INSTANCE = it }
            }
        }
    }
}
