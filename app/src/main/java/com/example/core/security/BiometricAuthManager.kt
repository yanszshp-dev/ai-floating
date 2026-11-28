package com.example.core.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.domain.model.BiometricHardwareStatus
import com.example.domain.model.BiometricStateSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.security.SecureRandom

data class BiometricUnlockPayload(
    val userId: String,
    val username: String,
    val unlockToken: String,
    val passwordVersionMillis: Long
)

class BiometricAuthManager(context: Context) {
    private val appContext = context.applicationContext
    private val biometricManager = BiometricManager.from(appContext)
    private val keyguardManager = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager

    private val encryptedPrefs by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _stateSummary = MutableStateFlow(computeSummary())
    val stateSummary: StateFlow<BiometricStateSummary> = _stateSummary.asStateFlow()

    private val _failedAttemptsInSession = MutableStateFlow(0)
    val failedAttemptsInSession: StateFlow<Int> = _failedAttemptsInSession.asStateFlow()

    fun refreshState(): BiometricStateSummary {
        val summary = computeSummary()
        _stateSummary.value = summary
        return summary
    }

    fun checkHardwareSecurity(): BiometricHardwareStatus {
        if (isDeviceRooted()) {
            return BiometricHardwareStatus.DEVICE_COMPROMISED_ROOTED
        }
        if (keyguardManager?.isDeviceSecure != true) {
            return BiometricHardwareStatus.DEVICE_INSECURE_NO_LOCK
        }
        return when (biometricManager.canAuthenticate(BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricHardwareStatus.READY
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricHardwareStatus.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricHardwareStatus.HARDWARE_UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricHardwareStatus.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricHardwareStatus.SECURITY_UPDATE_REQUIRED
            else -> BiometricHardwareStatus.HARDWARE_UNAVAILABLE
        }
    }

    private fun computeSummary(): BiometricStateSummary {
        val hw = checkHardwareSecurity()
        val storedUserId = runCatching { encryptedPrefs.getString(KEY_USER_ID, null) }.getOrNull()
        val storedUsername = runCatching { encryptedPrefs.getString(KEY_USERNAME, null) }.getOrNull()
        val hasEnrollment = !storedUserId.isNullOrBlank() &&
            !runCatching { encryptedPrefs.getString(KEY_UNLOCK_TOKEN, null) }.getOrNull().isNullOrBlank()

        // Mandatory auto-disable if device is rooted or lock screen was disabled
        if (hasEnrollment && (hw == BiometricHardwareStatus.DEVICE_COMPROMISED_ROOTED || hw == BiometricHardwareStatus.DEVICE_INSECURE_NO_LOCK)) {
            clearEnrollment()
        }

        val activeNow = hasEnrollment && hw == BiometricHardwareStatus.READY

        val (statusLabel, detail) = when (hw) {
            BiometricHardwareStatus.DEVICE_COMPROMISED_ROOTED ->
                "Dinonaktifkan (Keamanan)" to "Perangkat terdeteksi memiliki akses root. Login sidik jari otomatis dinonaktifkan demi keamanan."
            BiometricHardwareStatus.DEVICE_INSECURE_NO_LOCK ->
                "Kunci Layar Tidak Aktif" to "Aktifkan PIN, Pola, atau Sandi sistem terlebih dahulu agar sidik jari dapat digunakan."
            BiometricHardwareStatus.NO_HARDWARE ->
                "Perangkat Tidak Mendukung" to "Perangkat ini tidak memiliki sensor biometrik yang kompatibel."
            BiometricHardwareStatus.HARDWARE_UNAVAILABLE ->
                "Sensor Tidak Tersedia" to "Sensor sidik jari sedang sibuk atau sementara tidak tersedia."
            BiometricHardwareStatus.NONE_ENROLLED ->
                "Sidik Jari Belum Terdaftar" to "Tambahkan sidik jari di Pengaturan Sistem perangkat Anda terlebih dahulu."
            BiometricHardwareStatus.SECURITY_UPDATE_REQUIRED ->
                "Pembaruan Keamanan Diperlukan" to "Perangkat memerlukan pembaruan keamanan sistem untuk biometrik."
            BiometricHardwareStatus.READY -> {
                if (activeNow) {
                    "Aktif (@${storedUsername.orEmpty()})" to "Login cepat sidik jari aktif menggunakan token terenkripsi Android Keystore."
                } else {
                    "Tersedia (Belum Diaktifkan)" to "Sensor siap. Aktifkan dengan konfirmasi password untuk login cepat."
                }
            }
        }

        return BiometricStateSummary(
            hardwareStatus = hw,
            isDeviceSupported = hw == BiometricHardwareStatus.READY || hw == BiometricHardwareStatus.NONE_ENROLLED,
            isBiometricEnabled = activeNow,
            enrolledUsername = if (activeNow) storedUsername else null,
            statusLabel = statusLabel,
            detailMessage = detail
        )
    }

    fun isFastLoginAvailable(): Boolean {
        val summary = refreshState()
        return summary.isBiometricEnabled && _failedAttemptsInSession.value < MAX_FAILED_ATTEMPTS
    }

    fun enrollUnlockToken(
        userId: String,
        username: String,
        passwordVersionMillis: Long
    ) {
        val randomBytes = ByteArray(32)
        SecureRandom().nextBytes(randomBytes)
        val token = Base64.encodeToString(randomBytes, Base64.NO_WRAP)

        encryptedPrefs.edit()
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username)
            .putString(KEY_UNLOCK_TOKEN, token)
            .putLong(KEY_PASSWORD_VERSION, passwordVersionMillis)
            .apply()
        _failedAttemptsInSession.value = 0
        refreshState()
    }

    fun getUnlockPayload(): BiometricUnlockPayload? {
        val summary = refreshState()
        if (!summary.isBiometricEnabled) return null
        val userId = encryptedPrefs.getString(KEY_USER_ID, null) ?: return null
        val username = encryptedPrefs.getString(KEY_USERNAME, null) ?: return null
        val token = encryptedPrefs.getString(KEY_UNLOCK_TOKEN, null) ?: return null
        val version = encryptedPrefs.getLong(KEY_PASSWORD_VERSION, 0L)
        return BiometricUnlockPayload(userId, username, token, version)
    }

    fun invalidateIfPasswordChanged(userId: String, latestPasswordChangedAtMillis: Long) {
        val storedUser = runCatching { encryptedPrefs.getString(KEY_USER_ID, null) }.getOrNull()
        val storedVersion = runCatching { encryptedPrefs.getLong(KEY_PASSWORD_VERSION, -1L) }.getOrDefault(-1L)
        if (storedUser == userId && storedVersion != latestPasswordChangedAtMillis) {
            clearEnrollment()
        }
    }

    fun clearEnrollment() {
        runCatching {
            encryptedPrefs.edit().clear().apply()
        }
        _failedAttemptsInSession.value = 0
        refreshState()
    }

    fun resetSessionAttempts() {
        _failedAttemptsInSession.value = 0
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String = "Gunakan Password",
        onSuccess: () -> Unit,
        onFallbackToPassword: (String) -> Unit
    ) {
        val status = checkHardwareSecurity()
        if (status != BiometricHardwareStatus.READY) {
            refreshState()
            onFallbackToPassword(stateSummary.value.detailMessage)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    _failedAttemptsInSession.value = 0
                    onSuccess()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    val count = _failedAttemptsInSession.value + 1
                    _failedAttemptsInSession.value = count
                    if (count >= MAX_FAILED_ATTEMPTS) {
                        onFallbackToPassword(
                            "Verifikasi sidik jari gagal 3 kali. Silakan masuk secara manual dengan username dan password."
                        )
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
                            _failedAttemptsInSession.value = MAX_FAILED_ATTEMPTS
                            onFallbackToPassword("Terlalu banyak percobaan sidik jari. Gunakan username & password manual.")
                        }
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED -> {
                            onFallbackToPassword("Dibatalkan. Silakan masuk dengan username dan password.")
                        }
                        else -> {
                            onFallbackToPassword(errString.toString())
                        }
                    }
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .build()

        prompt.authenticate(promptInfo)
    }

    fun buildEnrollSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, BIOMETRIC_STRONG)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    private fun isDeviceRooted(): Boolean {
        val tags = Build.TAGS
        if (tags != null && tags.contains("test-keys")) return true
        val suPaths = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/su/bin/su"
        )
        return suPaths.any { runCatching { File(it).exists() }.getOrDefault(false) }
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 3
        private const val PREFS_FILE = "floating_bubble_biometric_keystore_prefs"
        private const val KEY_USER_ID = "bio_user_id"
        private const val KEY_USERNAME = "bio_username"
        private const val KEY_UNLOCK_TOKEN = "bio_unlock_token"
        private const val KEY_PASSWORD_VERSION = "bio_password_version"
    }
}
