package com.example.presentation.authentication

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.database.LocalUserEntity
import com.example.core.di.AppContainer
import com.example.core.security.BiometricAuthManager
import com.example.core.theme.AmberWarning
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.EmeraldSuccess
import com.example.core.theme.GlassBorderSubtle
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassButton
import com.example.core.ui.GlassDialog
import com.example.core.ui.GlassTextField
import com.example.core.ui.LiquidGlassBackground
import com.example.core.ui.LiquidGlassCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class AuthScreenMode {
    LOGIN,
    REGISTER,
    FORGOT_PASSWORD
}

@Composable
fun SplashScreen(
    container: AppContainer,
    onFinished: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "splash_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    LaunchedEffect(Unit) {
        delay(1200)
        container.localAuthRepository.sessionInitialized.first { it }
        onFinished()
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .scale(pulse)
                    .clip(CircleShape)
                    .border(2.dp, Brush.linearGradient(listOf(ElectricPurple, CyanAccent)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_splash_orb),
                    contentDescription = "Splash Logo Floating Bubble AI",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Floating Bubble AI",
                style = MaterialTheme.typography.headlineLarge,
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Asisten Produktivitas & Belajar Mengambang",
                style = MaterialTheme.typography.bodyMedium,
                color = CyanAccent,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                color = CyanAccent,
                strokeWidth = 2.5.dp
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Developed by Yansz",
                style = MaterialTheme.typography.labelMedium,
                color = SoftGray
            )
        }
    }
}

@Composable
fun WelcomeAndAuthScreen(
    container: AppContainer,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    val biometricSummary by container.biometricAuthManager.stateSummary.collectAsStateWithLifecycle()
    val failedBiometricAttempts by container.biometricAuthManager.failedAttemptsInSession.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        container.biometricAuthManager.refreshState()
        container.biometricAuthManager.resetSessionAttempts()
    }

    var mode by remember { mutableStateOf(AuthScreenMode.LOGIN) }

    // Shared / Login state
    var loginUsername by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }
    var rememberSession by remember { mutableStateOf(true) }

    // Register state
    var regDisplayName by remember { mutableStateOf("") }
    var regUsername by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var showRegPassword by remember { mutableStateOf(false) }
    var showRegConfirmPassword by remember { mutableStateOf(false) }
    var regSecurityQuestion by remember { mutableStateOf("Apa warna favorit Anda?") }
    var regSecurityAnswer by remember { mutableStateOf("") }

    // Forgot password state
    var forgotUsername by remember { mutableStateOf("") }
    var loadedQuestion by remember { mutableStateOf<String?>(null) }
    var forgotAnswer by remember { mutableStateOf("") }
    var forgotNewPassword by remember { mutableStateOf("") }
    var forgotConfirmPassword by remember { mutableStateOf("") }
    var showForgotNewPassword by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    fun switchMode(next: AuthScreenMode) {
        mode = next
        errorMessage = null
        successMessage = null
    }

    fun triggerBiometricLogin() {
        if (activity == null) {
            errorMessage = "Activity FragmentActivity diperlukan untuk membuka BiometricPrompt."
            return
        }
        errorMessage = null
        container.biometricAuthManager.authenticate(
            activity = activity,
            title = "Login Cepat Sidik Jari",
            subtitle = "Masuk sebagai @${biometricSummary.enrolledUsername.orEmpty()}",
            negativeButtonText = "Masuk Manual",
            onSuccess = {
                isLoading = true
                scope.launch {
                    val res = container.localAuthRepository.loginWithBiometricUnlock(rememberSession)
                    isLoading = false
                    res.onSuccess {
                        onAuthSuccess()
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Autentikasi sidik jari tidak valid. Masuk secara manual."
                    }
                }
            },
            onFallbackToPassword = { reason ->
                errorMessage = reason
            }
        )
    }

    LiquidGlassBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Liquid Glass Banner
                LiquidGlassCard(
                    highlightBorder = true,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_nebula),
                            contentDescription = "Banner Liquid Glass",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().alpha(0.8f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, DeepNavy.copy(alpha = 0.92f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_app_icon_foreground),
                                    contentDescription = "Ikon Floating Bubble AI",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, CyanAccent, RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Floating Bubble AI",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "Dark Liquid Glass Assistant • by Yansz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanAccent
                                    )
                                }
                            }
                        }
                    }
                }

                // Auth Card
                LiquidGlassCard(
                    highlightBorder = true,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuthModeTabChip(
                            label = "Masuk",
                            selected = mode == AuthScreenMode.LOGIN,
                            onClick = { switchMode(AuthScreenMode.LOGIN) },
                            modifier = Modifier.weight(1f).testTag("auth_tab_login")
                        )
                        AuthModeTabChip(
                            label = "Daftar",
                            selected = mode == AuthScreenMode.REGISTER,
                            onClick = { switchMode(AuthScreenMode.REGISTER) },
                            modifier = Modifier.weight(1f).testTag("auth_tab_register")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    if (errorMessage != null) {
                        LiquidGlassCard(
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF87171)
                            )
                        }
                    }

                    if (successMessage != null) {
                        LiquidGlassCard(
                            highlightBorder = true,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = successMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    }

                    AnimatedContent(targetState = mode, label = "auth_mode_content") { currentMode ->
                        when (currentMode) {
                            AuthScreenMode.LOGIN -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Masuk ke Akun Anda",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "Gunakan username dan password untuk mengakses Floating Bubble AI dan riwayat lokal Anda.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftGray
                                    )
                                    GlassTextField(
                                        value = loginUsername,
                                        onValueChange = { loginUsername = it },
                                        label = "Username",
                                        placeholder = "contoh: yansz_dev",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        testTag = "login_username_input"
                                    )
                                    GlassTextField(
                                        value = loginPassword,
                                        onValueChange = { loginPassword = it },
                                        label = "Password",
                                        placeholder = "Masukkan password",
                                        visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        trailingContent = {
                                            IconButton(
                                                onClick = { showLoginPassword = !showLoginPassword },
                                                modifier = Modifier.testTag("login_password_toggle")
                                            ) {
                                                Icon(
                                                    imageVector = if (showLoginPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (showLoginPassword) "Sembunyikan password" else "Lihat password",
                                                    tint = CyanAccent
                                                )
                                            }
                                        },
                                        testTag = "login_password_input"
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = rememberSession,
                                                onCheckedChange = { rememberSession = it },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = CyanAccent,
                                                    checkedTrackColor = ElectricPurple
                                                ),
                                                modifier = Modifier.testTag("login_remember_switch")
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Ingat sesi login", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                                        }
                                        TextButton(
                                            onClick = {
                                                forgotUsername = loginUsername
                                                loadedQuestion = null
                                                switchMode(AuthScreenMode.FORGOT_PASSWORD)
                                            },
                                            modifier = Modifier.testTag("login_forgot_password_btn")
                                        ) {
                                            Text("Lupa Password?", color = CyanAccent, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    GlassButton(
                                        text = if (isLoading) "Memverifikasi..." else "Masuk",
                                        icon = Icons.AutoMirrored.Rounded.Login,
                                        isLoading = isLoading,
                                        onClick = {
                                            isLoading = true
                                            errorMessage = null
                                            successMessage = null
                                            scope.launch {
                                                val result = container.localAuthRepository.login(
                                                    username = loginUsername,
                                                    password = loginPassword,
                                                    rememberSession = rememberSession
                                                )
                                                isLoading = false
                                                result.onSuccess {
                                                    onAuthSuccess()
                                                }.onFailure { err ->
                                                    errorMessage = err.message ?: "Gagal masuk."
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "login_submit_button"
                                    )

                                    // Fast Fingerprint Login Button (ONLY visible if previously enabled & under 3 failures)
                                    if (biometricSummary.isBiometricEnabled) {
                                        val lockedOut = failedBiometricAttempts >= BiometricAuthManager.MAX_FAILED_ATTEMPTS
                                        if (lockedOut) {
                                            Text(
                                                text = "Login sidik jari diblokir sementara setelah 3 percobaan gagal. Gunakan username & password manual.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberWarning,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            GlassButton(
                                                text = "Login Cepat Sidik Jari (@${biometricSummary.enrolledUsername.orEmpty()})",
                                                icon = Icons.Rounded.Fingerprint,
                                                isPrimary = false,
                                                enabled = !isLoading,
                                                onClick = { triggerBiometricLogin() },
                                                modifier = Modifier.fillMaxWidth(),
                                                testTag = "login_biometric_button"
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Belum punya akun? ", style = MaterialTheme.typography.bodySmall, color = SoftGray)
                                        Text(
                                            text = "Daftar sekarang",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CyanAccent,
                                            modifier = Modifier
                                                .clickable { switchMode(AuthScreenMode.REGISTER) }
                                                .padding(vertical = 4.dp)
                                                .testTag("login_go_register_link")
                                        )
                                    }
                                }
                            }

                            AuthScreenMode.REGISTER -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Daftar Akun Baru",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "Buat username dan password Anda. Password diamankan dengan hash terenkripsi PBKDF2 di perangkat.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftGray
                                    )
                                    GlassTextField(
                                        value = regDisplayName,
                                        onValueChange = { regDisplayName = it },
                                        label = "Nama Tampilan",
                                        placeholder = "contoh: Yansz",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        testTag = "register_name_input"
                                    )
                                    GlassTextField(
                                        value = regUsername,
                                        onValueChange = { regUsername = it },
                                        label = "Username",
                                        placeholder = "3–32 karakter (huruf/angka/_)",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        testTag = "register_username_input"
                                    )
                                    GlassTextField(
                                        value = regPassword,
                                        onValueChange = { regPassword = it },
                                        label = "Password (min. 6 karakter)",
                                        visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Next
                                        ),
                                        trailingContent = {
                                            IconButton(onClick = { showRegPassword = !showRegPassword }) {
                                                Icon(
                                                    imageVector = if (showRegPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Lihat/sembunyikan password",
                                                    tint = CyanAccent
                                                )
                                            }
                                        },
                                        testTag = "register_password_input"
                                    )
                                    GlassTextField(
                                        value = regConfirmPassword,
                                        onValueChange = { regConfirmPassword = it },
                                        label = "Konfirmasi Password",
                                        visualTransformation = if (showRegConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Next
                                        ),
                                        trailingContent = {
                                            IconButton(onClick = { showRegConfirmPassword = !showRegConfirmPassword }) {
                                                Icon(
                                                    imageVector = if (showRegConfirmPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Lihat/sembunyikan konfirmasi password",
                                                    tint = CyanAccent
                                                )
                                            }
                                        },
                                        testTag = "register_confirm_password_input"
                                    )
                                    GlassTextField(
                                        value = regSecurityQuestion,
                                        onValueChange = { regSecurityQuestion = it },
                                        label = "Pertanyaan Pemulihan Password",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        testTag = "register_question_input"
                                    )
                                    GlassTextField(
                                        value = regSecurityAnswer,
                                        onValueChange = { regSecurityAnswer = it },
                                        label = "Jawaban Pemulihan",
                                        placeholder = "Digunakan jika lupa password",
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        testTag = "register_answer_input"
                                    )

                                    GlassButton(
                                        text = if (isLoading) "Mendaftarkan..." else "Daftar & Masuk",
                                        icon = Icons.Rounded.PersonAdd,
                                        isLoading = isLoading,
                                        onClick = {
                                            isLoading = true
                                            errorMessage = null
                                            successMessage = null
                                            scope.launch {
                                                val result = container.localAuthRepository.register(
                                                    displayName = regDisplayName,
                                                    username = regUsername,
                                                    password = regPassword,
                                                    confirmPassword = regConfirmPassword,
                                                    securityQuestion = regSecurityQuestion,
                                                    securityAnswer = regSecurityAnswer,
                                                    rememberSession = true
                                                )
                                                isLoading = false
                                                result.onSuccess {
                                                    onAuthSuccess()
                                                }.onFailure { err ->
                                                    errorMessage = err.message ?: "Gagal mendaftarkan akun."
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "register_submit_button"
                                    )
                                }
                            }

                            AuthScreenMode.FORGOT_PASSWORD -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { switchMode(AuthScreenMode.LOGIN) }) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali ke Login", tint = PureWhite)
                                        }
                                        Text("Reset Password", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                    }

                                    GlassTextField(
                                        value = forgotUsername,
                                        onValueChange = {
                                            forgotUsername = it
                                            loadedQuestion = null
                                        },
                                        label = "Username Akun",
                                        placeholder = "Masukkan username terdaftar",
                                        testTag = "forgot_username_input"
                                    )

                                    if (loadedQuestion == null) {
                                        GlassButton(
                                            text = "Cari Pertanyaan Pemulihan",
                                            icon = Icons.Rounded.LockReset,
                                            isLoading = isLoading,
                                            onClick = {
                                                isLoading = true
                                                errorMessage = null
                                                scope.launch {
                                                    val qRes = container.localAuthRepository.getSecurityQuestion(forgotUsername)
                                                    isLoading = false
                                                    qRes.onSuccess { q ->
                                                        loadedQuestion = q
                                                    }.onFailure { err ->
                                                        errorMessage = err.message ?: "Akun tidak ditemukan."
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "forgot_lookup_button"
                                        )
                                    } else {
                                        LiquidGlassCard(contentPadding = PaddingValues(12.dp)) {
                                            Text("Pertanyaan Keamanan:", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                                            Text(loadedQuestion!!, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                        }
                                        GlassTextField(
                                            value = forgotAnswer,
                                            onValueChange = { forgotAnswer = it },
                                            label = "Jawaban Keamanan",
                                            testTag = "forgot_answer_input"
                                        )
                                        GlassTextField(
                                            value = forgotNewPassword,
                                            onValueChange = { forgotNewPassword = it },
                                            label = "Password Baru (min. 6 karakter)",
                                            visualTransformation = if (showForgotNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            trailingContent = {
                                                IconButton(onClick = { showForgotNewPassword = !showForgotNewPassword }) {
                                                    Icon(
                                                        imageVector = if (showForgotNewPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                        contentDescription = "Lihat/sembunyikan password baru",
                                                        tint = CyanAccent
                                                    )
                                                }
                                            },
                                            testTag = "forgot_new_password_input"
                                        )
                                        GlassTextField(
                                            value = forgotConfirmPassword,
                                            onValueChange = { forgotConfirmPassword = it },
                                            label = "Konfirmasi Password Baru",
                                            visualTransformation = if (showForgotNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            testTag = "forgot_confirm_password_input"
                                        )
                                        GlassButton(
                                            text = if (isLoading) "Menyimpan..." else "Simpan Password Baru",
                                            icon = Icons.Rounded.LockReset,
                                            isLoading = isLoading,
                                            onClick = {
                                                isLoading = true
                                                errorMessage = null
                                                scope.launch {
                                                    val res = container.localAuthRepository.resetPassword(
                                                        username = forgotUsername,
                                                        securityAnswer = forgotAnswer,
                                                        newPassword = forgotNewPassword,
                                                        confirmPassword = forgotConfirmPassword
                                                    )
                                                    isLoading = false
                                                    res.onSuccess {
                                                        loginUsername = forgotUsername.trim()
                                                        loginPassword = ""
                                                        mode = AuthScreenMode.LOGIN
                                                        successMessage = "Password berhasil direset. Sidik jari dinonaktifkan untuk keamanan—silakan aktifkan ulang setelah masuk."
                                                    }.onFailure { err ->
                                                        errorMessage = err.message ?: "Gagal mereset password."
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "forgot_reset_submit_button"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Feature highlights
                LiquidGlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Satu Bubble Mengambang, Semua Alat Produktivitas",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Spacer(Modifier.height(10.dp))
                    FeatureHighlightRow(
                        Icons.Rounded.AutoAwesome,
                        "AI Chat Gratis & Tersinkron",
                        "Panel mengambang & aplikasi utama terhubung ke AI gratis via internet tanpa API key."
                    )
                    FeatureHighlightRow(
                        Icons.Rounded.Psychology,
                        "Auto Kerjakan Aksesibilitas",
                        "Deteksi soal di layar melalui Layanan Aksesibilitas tanpa transmisi layar."
                    )
                    FeatureHighlightRow(
                        Icons.Rounded.Crop,
                        "Crop Area Scan, Notes & Dokumen AI",
                        "OCR area, Smart Clipboard privat, Quick Notes, Kalkulator & PDF/DOCX Reader."
                    )
                    FeatureHighlightRow(
                        Icons.Rounded.BubbleChart,
                        "12 Desain Bubble, Theme Studio & Sidik Jari",
                        "Kustomisasi warna liquid glass, kontrol gestur, launcher & login biometrik Keystore."
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthModeTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ElectricPurple.copy(alpha = 0.4f) else DeepNavy.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (selected) CyanAccent else GlassBorderSubtle),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) PureWhite else SoftGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 11.dp)
        )
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ElectricPurple.copy(alpha = 0.22f))
                .border(1.dp, CyanAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SoftGray)
        }
    }
}

@Composable
fun UserProfileScreen(
    container: AppContainer,
    user: LocalUserEntity?,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val biometricSummary by container.biometricAuthManager.stateSummary.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        container.biometricAuthManager.refreshState()
    }

    var displayName by remember(user?.displayName) { mutableStateOf(user?.displayName.orEmpty()) }
    var studyFocus by remember(user?.studyFocus) { mutableStateOf(user?.studyFocus ?: "Produktivitas & Belajar") }
    var isSaving by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmNewPwd by remember { mutableStateOf("") }
    var pwdError by remember { mutableStateOf<String?>(null) }

    if (showChangePasswordDialog && user != null) {
        GlassDialog(
            onDismissRequest = {
                showChangePasswordDialog = false
                pwdError = null
            },
            title = "Ubah Password Akun",
            confirmText = "Simpan Password",
            onConfirm = {
                scope.launch {
                    val res = container.localAuthRepository.changePassword(
                        userId = user.userId,
                        currentPassword = currentPwd,
                        newPassword = newPwd,
                        confirmPassword = confirmNewPwd
                    )
                    res.onSuccess {
                        showChangePasswordDialog = false
                        currentPwd = ""
                        newPwd = ""
                        confirmNewPwd = ""
                        pwdError = null
                        statusMsg = "Password diperbarui. Jika login sidik jari aktif, silakan aktifkan ulang di Pengaturan Keamanan."
                    }.onFailure { err ->
                        pwdError = err.message ?: "Gagal mengubah password."
                    }
                }
            }
        ) {
            Text(
                text = "Mengubah password akan otomatis menonaktifkan sidik jari yang tersimpan demi keamanan.",
                style = MaterialTheme.typography.bodySmall,
                color = AmberWarning
            )
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = currentPwd,
                onValueChange = { currentPwd = it },
                label = "Password Saat Ini",
                visualTransformation = PasswordVisualTransformation()
            )
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = newPwd,
                onValueChange = { newPwd = it },
                label = "Password Baru (min. 6 karakter)",
                visualTransformation = PasswordVisualTransformation()
            )
            Spacer(Modifier.height(8.dp))
            GlassTextField(
                value = confirmNewPwd,
                onValueChange = { confirmNewPwd = it },
                label = "Konfirmasi Password Baru",
                visualTransformation = PasswordVisualTransformation()
            )
            if (pwdError != null) {
                Spacer(Modifier.height(6.dp))
                Text(pwdError!!, style = MaterialTheme.typography.bodySmall, color = Color(0xFFF87171))
            }
        }
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                }
                Text("Profil & Keamanan Akun", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
            }

            LiquidGlassCard(highlightBorder = true, contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(ElectricPurple.copy(alpha = 0.3f))
                            .border(1.5.dp, CyanAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = PureWhite, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(displayName.ifBlank { "Pengguna" }, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        Text(
                            text = if (!user?.username.isNullOrBlank()) "@${user?.username}" else "Akun Lokal Terenkripsi",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanAccent
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                GlassTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = "Nama Tampilan",
                    testTag = "profile_name_input"
                )
                Spacer(Modifier.height(12.dp))
                GlassTextField(
                    value = studyFocus,
                    onValueChange = { studyFocus = it },
                    label = "Fokus Belajar / Produktivitas",
                    testTag = "profile_focus_input"
                )
                Spacer(Modifier.height(16.dp))
                GlassButton(
                    text = "Simpan Perubahan Profil",
                    icon = Icons.Rounded.Save,
                    isLoading = isSaving,
                    onClick = {
                        val uid = user?.userId ?: return@GlassButton
                        isSaving = true
                        statusMsg = null
                        scope.launch {
                            val res = container.localAuthRepository.updateProfile(
                                userId = uid,
                                displayName = displayName,
                                studyFocus = studyFocus
                            )
                            isSaving = false
                            statusMsg = if (res.isSuccess) "Profil berhasil diperbarui." else (res.exceptionOrNull()?.message ?: "Gagal memperbarui profil.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "profile_save_button"
                )
                if (statusMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(statusMsg!!, style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                    }
                }
            }

            // Biometric & Password Status Card
            LiquidGlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = CyanAccent)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Status Login Sidik Jari", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(
                            text = biometricSummary.statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (biometricSummary.isBiometricEnabled) EmeraldSuccess else CyanAccent
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(biometricSummary.detailMessage, style = MaterialTheme.typography.bodySmall, color = SoftGray)
                Spacer(Modifier.height(12.dp))
                GlassButton(
                    text = "Ubah Password Akun",
                    icon = Icons.Rounded.Lock,
                    isPrimary = false,
                    onClick = { showChangePasswordDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "profile_change_password_btn"
                )
            }
        }
    }
}
