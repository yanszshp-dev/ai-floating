package com.example.domain.repository

import com.example.core.database.LocalUserDao
import com.example.core.database.LocalUserEntity
import com.example.core.security.BiometricAuthManager
import com.example.data.preferences.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ITERATIONS = 15_000
    private const val KEY_LENGTH_BITS = 256
    private val random = SecureRandom()

    fun generateSaltBase64(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashSecret(secret: String, saltHex: String): String {
        val salt = hexToBytes(saltHex)
        val chars = secret.toCharArray()
        val algorithms = listOf("PBKDF2WithHmacSHA256", "PBKDF2WithHmacSHA1")
        for (alg in algorithms) {
            val encoded = runCatching {
                val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
                SecretKeyFactory.getInstance(alg).generateSecret(spec).encoded
            }.getOrNull()
            if (encoded != null) {
                return encoded.toHexString()
            }
        }
        val digest = MessageDigest.getInstance("SHA-256").apply {
            update(salt)
            update(secret.toByteArray(Charsets.UTF_8))
        }.digest()
        return digest.toHexString()
    }

    fun verifySecret(secret: String, saltHex: String, expectedHashHex: String): Boolean {
        val candidate = hashSecret(secret, saltHex)
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            expectedHashHex.toByteArray(Charsets.UTF_8)
        )
    }

    private fun ByteArray.toHexString(): String {
        val chars = CharArray(size * 2)
        val hexChars = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            chars[i * 2] = hexChars[v ushr 4]
            chars[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(chars)
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}

class LocalAuthRepository(
    private val localUserDao: LocalUserDao,
    private val settingsDataStore: SettingsDataStore,
    private val biometricAuthManager: BiometricAuthManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    private val _sessionInitialized = MutableStateFlow(false)
    val sessionInitialized: StateFlow<Boolean> = _sessionInitialized.asStateFlow()

    init {
        scope.launch {
            val savedId = settingsDataStore.loggedInUserIdFlow.first()
            if (!savedId.isNullOrBlank()) {
                val user = localUserDao.findById(savedId)
                if (user != null) {
                    _currentUserId.value = savedId
                    biometricAuthManager.invalidateIfPasswordChanged(user.userId, user.passwordChangedAtMillis)
                } else {
                    _currentUserId.value = null
                    settingsDataStore.setLoggedInUserId(null)
                }
            }
            _sessionInitialized.value = true
        }
    }

    fun observeUser(userId: String?): Flow<LocalUserEntity?> {
        if (userId.isNullOrBlank()) return flowOf(null)
        return localUserDao.observeById(userId)
    }

    suspend fun register(
        displayName: String,
        username: String,
        password: String,
        confirmPassword: String,
        securityQuestion: String,
        securityAnswer: String,
        rememberSession: Boolean = true
    ): Result<LocalUserEntity> = withContext(Dispatchers.Default) {
        val cleanName = displayName.trim()
        val cleanUsername = username.trim()
        val normalizedUsername = cleanUsername.lowercase()
        val cleanQuestion = securityQuestion.trim().ifBlank { "Apa hobi favorit Anda?" }
        val cleanAnswer = securityAnswer.trim().lowercase()

        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Nama pengguna minimal 2 karakter."))
        }
        if (!USERNAME_REGEX.matches(cleanUsername)) {
            return@withContext Result.failure(
                IllegalArgumentException("Username harus 3–32 karakter (huruf, angka, titik, atau garis bawah).")
            )
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password minimal 6 karakter."))
        }
        if (password != confirmPassword) {
            return@withContext Result.failure(IllegalArgumentException("Konfirmasi password tidak cocok."))
        }
        if (cleanAnswer.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Jawaban pemulihan minimal 2 karakter."))
        }

        if (localUserDao.findByUsername(normalizedUsername) != null) {
            return@withContext Result.failure(IllegalStateException("Username '$cleanUsername' sudah terdaftar."))
        }

        val now = System.currentTimeMillis()
        val salt = PasswordHasher.generateSaltBase64()
        val passwordHash = PasswordHasher.hashSecret(password, salt)
        val answerHash = PasswordHasher.hashSecret(cleanAnswer, salt)
        val user = LocalUserEntity(
            userId = "usr_${UUID.randomUUID()}",
            username = cleanUsername,
            usernameLower = normalizedUsername,
            displayName = cleanName.take(60),
            studyFocus = "Produktivitas & Belajar",
            passwordSalt = salt,
            passwordHash = passwordHash,
            securityQuestion = cleanQuestion.take(140),
            securityAnswerHash = answerHash,
            createdAtMillis = now,
            updatedAtMillis = now,
            passwordChangedAtMillis = now
        )

        localUserDao.insertUser(user)
        _currentUserId.value = user.userId
        settingsDataStore.setLoggedInUserId(if (rememberSession) user.userId else null)
        Result.success(user)
    }

    suspend fun login(
        username: String,
        password: String,
        rememberSession: Boolean = true
    ): Result<LocalUserEntity> = withContext(Dispatchers.Default) {
        val cleanUsername = username.trim()
        if (cleanUsername.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Username dan password wajib diisi."))
        }
        val user = localUserDao.findByUsername(cleanUsername.lowercase())
            ?: return@withContext Result.failure(IllegalStateException("Username belum terdaftar."))

        val valid = PasswordHasher.verifySecret(password, user.passwordSalt, user.passwordHash)
        if (!valid) {
            return@withContext Result.failure(IllegalStateException("Password salah. Periksa kembali password Anda."))
        }

        biometricAuthManager.invalidateIfPasswordChanged(user.userId, user.passwordChangedAtMillis)
        _currentUserId.value = user.userId
        settingsDataStore.setLoggedInUserId(if (rememberSession) user.userId else null)
        Result.success(user)
    }

    suspend fun verifyCurrentPassword(userId: String, password: String): Result<LocalUserEntity> =
        withContext(Dispatchers.Default) {
            if (password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Password wajib diisi untuk verifikasi."))
            }
            val user = localUserDao.findById(userId)
                ?: return@withContext Result.failure(IllegalStateException("Akun tidak ditemukan."))
            val valid = PasswordHasher.verifySecret(password, user.passwordSalt, user.passwordHash)
            if (!valid) {
                return@withContext Result.failure(IllegalStateException("Password konfirmasi salah."))
            }
            Result.success(user)
        }

    suspend fun loginWithBiometricUnlock(rememberSession: Boolean = true): Result<LocalUserEntity> =
        withContext(Dispatchers.IO) {
            val payload = biometricAuthManager.getUnlockPayload()
                ?: return@withContext Result.failure(IllegalStateException("Token sidik jari tidak tersedia. Masuk secara manual."))
            val user = localUserDao.findById(payload.userId)
                ?: run {
                    biometricAuthManager.clearEnrollment()
                    settingsDataStore.setBiometricEnabledFlag(false)
                    return@withContext Result.failure(IllegalStateException("Akun tidak ditemukan."))
                }

            if (user.passwordChangedAtMillis != payload.passwordVersionMillis) {
                biometricAuthManager.clearEnrollment()
                settingsDataStore.setBiometricEnabledFlag(false)
                return@withContext Result.failure(
                    IllegalStateException("Password akun telah berubah. Silakan masuk manual dan aktifkan ulang sidik jari.")
                )
            }

            _currentUserId.value = user.userId
            settingsDataStore.setLoggedInUserId(if (rememberSession) user.userId else null)
            Result.success(user)
        }

    suspend fun getSecurityQuestion(username: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = username.trim().lowercase()
        if (clean.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Masukkan username terlebih dahulu."))
        }
        val user = localUserDao.findByUsername(clean)
            ?: return@withContext Result.failure(IllegalStateException("Username tidak ditemukan."))
        Result.success(user.securityQuestion)
    }

    suspend fun resetPassword(
        username: String,
        securityAnswer: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> = withContext(Dispatchers.Default) {
        val cleanUsername = username.trim().lowercase()
        val user = localUserDao.findByUsername(cleanUsername)
            ?: return@withContext Result.failure(IllegalStateException("Username tidak ditemukan."))

        val answerOk = PasswordHasher.verifySecret(
            secret = securityAnswer.trim().lowercase(),
            saltHex = user.passwordSalt,
            expectedHashHex = user.securityAnswerHash
        )
        if (!answerOk) {
            return@withContext Result.failure(IllegalStateException("Jawaban keamanan tidak sesuai."))
        }
        if (newPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password baru minimal 6 karakter."))
        }
        if (newPassword != confirmPassword) {
            return@withContext Result.failure(IllegalArgumentException("Konfirmasi password baru tidak cocok."))
        }

        val now = System.currentTimeMillis()
        val newSalt = PasswordHasher.generateSaltBase64()
        val newHash = PasswordHasher.hashSecret(newPassword, newSalt)
        val newAnswerHash = PasswordHasher.hashSecret(securityAnswer.trim().lowercase(), newSalt)
        localUserDao.updatePassword(user.userId, newSalt, newHash, newAnswerHash, now, now)
        biometricAuthManager.clearEnrollment()
        settingsDataStore.setBiometricEnabledFlag(false)
        Result.success(Unit)
    }

    suspend fun changePassword(
        userId: String,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> = withContext(Dispatchers.Default) {
        val user = localUserDao.findById(userId)
            ?: return@withContext Result.failure(IllegalStateException("Akun tidak ditemukan."))
        if (!PasswordHasher.verifySecret(currentPassword, user.passwordSalt, user.passwordHash)) {
            return@withContext Result.failure(IllegalStateException("Password saat ini salah."))
        }
        if (newPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password baru minimal 6 karakter."))
        }
        if (newPassword != confirmPassword) {
            return@withContext Result.failure(IllegalArgumentException("Konfirmasi password baru tidak cocok."))
        }
        val now = System.currentTimeMillis()
        val newSalt = PasswordHasher.generateSaltBase64()
        val newHash = PasswordHasher.hashSecret(newPassword, newSalt)
        localUserDao.updatePassword(user.userId, newSalt, newHash, user.securityAnswerHash, now, now)
        biometricAuthManager.clearEnrollment()
        settingsDataStore.setBiometricEnabledFlag(false)
        Result.success(Unit)
    }

    suspend fun updateProfile(userId: String, displayName: String, studyFocus: String): Result<Unit> {
        val cleanName = displayName.trim().take(60)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Nama tampilan minimal 2 karakter."))
        }
        localUserDao.updateProfile(
            userId = userId,
            displayName = cleanName,
            studyFocus = studyFocus.trim().take(80),
            updatedAtMillis = System.currentTimeMillis()
        )
        return Result.success(Unit)
    }

    suspend fun logout(keepBiometricEnabled: Boolean) {
        if (!keepBiometricEnabled) {
            biometricAuthManager.clearEnrollment()
            settingsDataStore.setBiometricEnabledFlag(false)
        }
        _currentUserId.value = null
        settingsDataStore.setLoggedInUserId(null)
    }

    companion object {
        private val USERNAME_REGEX = Regex("^[a-zA-Z0-9_.-]{3,32}$")
    }
}
