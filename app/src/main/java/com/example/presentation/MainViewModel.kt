package com.example.presentation

import androidx.lifecycle.ViewModel
import com.example.core.di.AppContainer
import com.example.core.security.BiometricAuthManager
import com.example.data.preferences.SettingsDataStore
import com.example.domain.model.AppSettings
import com.example.domain.repository.AppLauncherRepository
import com.example.domain.repository.CalculatorRepository
import com.example.domain.repository.ClipboardRepository
import com.example.domain.repository.DocumentRepository
import com.example.domain.repository.LocalAuthRepository
import com.example.domain.repository.QuickNotesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    val container: AppContainer,
    val settingsDataStore: SettingsDataStore,
    val localAuthRepository: LocalAuthRepository,
    val biometricAuthManager: BiometricAuthManager,
    val clipboardRepository: ClipboardRepository,
    val quickNotesRepository: QuickNotesRepository,
    val calculatorRepository: CalculatorRepository,
    val documentRepository: DocumentRepository,
    val appLauncherRepository: AppLauncherRepository
) : ViewModel() {
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow
}
