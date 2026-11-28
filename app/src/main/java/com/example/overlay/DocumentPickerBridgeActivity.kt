package com.example.overlay

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.core.di.AppContainer
import com.example.service.FloatingBubbleService

class DocumentPickerBridgeActivity : ComponentActivity() {
    private val documentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            AppContainer.getInstance(this).pendingDocumentUri.value = uri
        }
        val reopen = intent.getBooleanExtra(EXTRA_REOPEN_PANEL, false)
        if (reopen) {
            startService(
                Intent(this, FloatingBubbleService::class.java).apply {
                    action = FloatingBubbleService.ACTION_OPEN_PANEL
                }
            )
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        documentLauncher.launch(
            arrayOf(
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "text/*"
            )
        )
    }

    companion object {
        private const val EXTRA_REOPEN_PANEL = "extra_reopen_panel"

        fun launch(context: Context, reopenFloatingPanel: Boolean = true) {
            val intent = Intent(context, DocumentPickerBridgeActivity::class.java).apply {
                putExtra(EXTRA_REOPEN_PANEL, reopenFloatingPanel)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
