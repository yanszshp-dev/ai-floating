package com.example.scanner

import com.example.ai.AiOrchestrator
import com.example.data.preferences.SettingsDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.AutoSolveState
import com.example.domain.repository.ScanRepository
import com.example.ocr.OcrEngine
import com.example.ocr.QuestionDetector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AutoSolveController(
    private val accessibilityScanManager: AccessibilityScanManager,
    private val ocrEngine: OcrEngine,
    private val aiOrchestrator: AiOrchestrator,
    private val scanRepository: ScanRepository,
    private val settingsDataStore: SettingsDataStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var scanJob: Job? = null
    private val seenFingerprints = LinkedHashSet<String>()

    private val _state = MutableStateFlow(AutoSolveState())
    val state: StateFlow<AutoSolveState> = _state.asStateFlow()

    fun startScanning() {
        if (!accessibilityScanManager.isAccessibilityReady()) {
            _state.update {
                it.copy(
                    isRunning = false,
                    statusText = "Aktifkan Layanan Aksesibilitas 'Floating Bubble AI Scanner' terlebih dahulu (tanpa transmisi layar)."
                )
            }
            return
        }
        if (scanJob?.isActive == true) {
            resumeScanning()
            return
        }

        _state.update {
            it.copy(
                isRunning = true,
                isPaused = false,
                statusText = "Memantau layar via Layanan Aksesibilitas untuk mendeteksi soal..."
            )
        }

        scanJob = scope.launch {
            while (isActive) {
                val settings = settingsDataStore.settingsFlow.first()
                if (!_state.value.isPaused && accessibilityScanManager.isAccessibilityReady()) {
                    runSinglePass(settings)
                } else if (!accessibilityScanManager.isAccessibilityReady()) {
                    _state.update {
                        it.copy(
                            isRunning = false,
                            statusText = "Layanan Aksesibilitas tidak aktif. Aktifkan kembali di Pengaturan Aksesibilitas."
                        )
                    }
                    break
                }
                delay(settings.ocrIntervalSeconds * 1000L)
            }
        }
    }

    private suspend fun runSinglePass(settings: AppSettings) {
        try {
            val extracted = accessibilityScanManager.scanFullScreenText(ocrEngine)
            if (extracted.isBlank()) {
                _state.update { it.copy(statusText = "Menunggu teks atau soal baru di layar...") }
                return
            }

            if (!QuestionDetector.looksLikeQuestionOrStudyContent(extracted)) {
                _state.update { it.copy(statusText = "Menunggu soal baru (belum terdeteksi pertanyaan)...") }
                return
            }

            val fingerprint = QuestionDetector.computeFingerprint(extracted)
            if (fingerprint.isNotBlank() && seenFingerprints.contains(fingerprint)) {
                _state.update {
                    it.copy(
                        skippedDuplicateCount = it.skippedDuplicateCount + 1,
                        statusText = "Soal yang sama terdeteksi — dilewati. Menunggu soal baru..."
                    )
                }
                return
            }

            if (fingerprint.isNotBlank()) {
                if (seenFingerprints.size > 40) {
                    val oldest = seenFingerprints.firstOrNull()
                    if (oldest != null) seenFingerprints.remove(oldest)
                }
                seenFingerprints.add(fingerprint)
            }

            _state.update {
                it.copy(
                    isAnalyzing = true,
                    lastFingerprint = fingerprint,
                    lastExtractedText = extracted,
                    statusText = "Soal baru terdeteksi! Menyusun langkah penyelesaian..."
                )
            }

            val answer = aiOrchestrator.solveQuestionStepByStep(extracted, settings)
            scanRepository.saveScan(
                scanType = "AUTO_SOLVE",
                fingerprint = fingerprint,
                extractedText = extracted,
                aiAnswer = answer
            )

            _state.update {
                it.copy(
                    isAnalyzing = false,
                    lastAiAnswer = answer,
                    processedCount = it.processedCount + 1,
                    statusText = "Penjelasan siap. Menunggu soal berikutnya..."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isAnalyzing = false,
                    statusText = "Gagal menganalisis: ${e.localizedMessage ?: "Kesalahan tidak diketahui"}"
                )
            }
        }
    }

    fun pauseScanning() {
        _state.update {
            it.copy(
                isPaused = true,
                statusText = if (it.isRunning) "Pemindaian dijeda sementara." else it.statusText
            )
        }
    }

    fun resumeScanning() {
        _state.update {
            it.copy(
                isPaused = false,
                statusText = if (it.isRunning) "Melanjutkan pemindaian soal..." else it.statusText
            )
        }
    }

    fun resetFingerprintCache() {
        seenFingerprints.clear()
        _state.update {
            it.copy(
                lastFingerprint = "",
                lastExtractedText = "",
                lastAiAnswer = "",
                processedCount = 0,
                skippedDuplicateCount = 0,
                statusText = "Cache riwayat pemindaian direset."
            )
        }
    }

    fun stopScanning() {
        scanJob?.cancel()
        scanJob = null
        _state.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                isAnalyzing = false,
                statusText = "Pemindaian dihentikan."
            )
        }
    }
}
