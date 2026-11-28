package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.security.configureAppCheck
import com.example.core.theme.FloatingBubbleAITheme
import com.example.domain.model.AppSettings
import com.example.navigation.AppNavigation
import com.example.presentation.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val settings by mainViewModel.settingsFlow
                .collectAsStateWithLifecycle(initialValue = AppSettings())

            FloatingBubbleAITheme(themeConfig = settings.themeConfig) {
                AppNavigation(container = mainViewModel.container)
            }
        }
    }
}
