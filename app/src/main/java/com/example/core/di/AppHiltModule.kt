package com.example.core.di

import android.content.Context
import com.example.core.database.AppDatabase
import com.example.core.security.BiometricAuthManager
import com.example.data.preferences.SettingsDataStore
import com.example.domain.repository.AppLauncherRepository
import com.example.domain.repository.CalculatorRepository
import com.example.domain.repository.ChatRepository
import com.example.domain.repository.ClipboardRepository
import com.example.domain.repository.DocumentRepository
import com.example.domain.repository.LocalAuthRepository
import com.example.domain.repository.QuickNotesRepository
import com.example.domain.repository.ScanRepository
import com.example.domain.repository.TranslatorRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppHiltModule {

    @Provides
    @Singleton
    fun provideAppContainer(@ApplicationContext context: Context): AppContainer =
        AppContainer.getInstance(context)

    @Provides
    @Singleton
    fun provideAppDatabase(container: AppContainer): AppDatabase = container.appDatabase

    @Provides
    @Singleton
    fun provideSettingsDataStore(container: AppContainer): SettingsDataStore = container.settingsDataStore

    @Provides
    @Singleton
    fun provideBiometricAuthManager(container: AppContainer): BiometricAuthManager = container.biometricAuthManager

    @Provides
    @Singleton
    fun provideLocalAuthRepository(container: AppContainer): LocalAuthRepository = container.localAuthRepository

    @Provides
    @Singleton
    fun provideChatRepository(container: AppContainer): ChatRepository = container.chatRepository

    @Provides
    @Singleton
    fun provideScanRepository(container: AppContainer): ScanRepository = container.scanRepository

    @Provides
    @Singleton
    fun provideTranslatorRepository(container: AppContainer): TranslatorRepository = container.translatorRepository

    @Provides
    @Singleton
    fun provideClipboardRepository(container: AppContainer): ClipboardRepository = container.clipboardRepository

    @Provides
    @Singleton
    fun provideQuickNotesRepository(container: AppContainer): QuickNotesRepository = container.quickNotesRepository

    @Provides
    @Singleton
    fun provideCalculatorRepository(container: AppContainer): CalculatorRepository = container.calculatorRepository

    @Provides
    @Singleton
    fun provideDocumentRepository(container: AppContainer): DocumentRepository = container.documentRepository

    @Provides
    @Singleton
    fun provideAppLauncherRepository(container: AppContainer): AppLauncherRepository = container.appLauncherRepository
}
