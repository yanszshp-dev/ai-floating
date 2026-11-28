package com.example.overlay

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.core.di.AppContainer
import com.example.service.FloatingBubbleService

class PhotoPickerBridgeActivity : ComponentActivity() {
    private val pickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val container = AppContainer.getInstance(this)
            val merged = (uris + container.pickedGalleryUris.value).distinct()
            container.pickedGalleryUris.value = merged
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
        pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    companion object {
        private const val EXTRA_REOPEN_PANEL = "extra_reopen_panel"

        fun launch(context: Context, reopenFloatingPanel: Boolean = true) {
            val intent = Intent(context, PhotoPickerBridgeActivity::class.java).apply {
                putExtra(EXTRA_REOPEN_PANEL, reopenFloatingPanel)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
