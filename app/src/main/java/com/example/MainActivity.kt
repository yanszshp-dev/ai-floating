package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.core.di.AppContainer
import com.example.core.security.configureAppCheck
import com.example.core.theme.FloatingBubbleAITheme
import com.example.navigation.AppNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val container = AppContainer.getInstance(this)
        setContent {
            FloatingBubbleAITheme {
                AppNavigation(container = container)
            }
        }
    }
}
