package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import com.example.ocr.OcrEngine
import kotlinx.coroutines.flow.StateFlow

private const val TAG = "AccessibilityScanMgr"

class AccessibilityScanManager(private val context: Context) {
    private val appContext = context.applicationContext

    val isConnected: StateFlow<Boolean> = BubbleAccessibilityService.isConnected

    fun isAccessibilityReady(): Boolean = BubbleAccessibilityService.isServiceEnabled(appContext)

    fun openAccessibilitySettings() {
        BubbleAccessibilityService.openAccessibilitySettings(appContext)
    }

    /**
     * Reads screen content for Auto Kerjakan without MediaProjection / screen casting:
     * 1. Extracts text directly from visible AccessibilityNodeInfo windows (fast, API 24+).
     * 2. On Android 11+ (API 30+), if node text is sparse (e.g. image/canvas/WebView),
     *    captures an Accessibility screenshot and runs ML Kit OCR.
     */
    suspend fun scanFullScreenText(ocrEngine: OcrEngine): String {
        val service = BubbleAccessibilityService.instance.value ?: return ""
        val nodeText = runCatching {
            service.extractVisibleText(cropRegionNormalized = null, excludePackage = appContext.packageName)
        }.getOrDefault("")

        if (nodeText.length >= 25) {
            return nodeText
        }

        val bitmap = service.captureAccessibilityBitmap() ?: return nodeText
        return try {
            val ocrText = ocrEngine.recognizeText(bitmap)
            ocrText.ifBlank { nodeText }
        } catch (e: Exception) {
            Log.w(TAG, "Full-screen accessibility OCR fallback failed", e)
            nodeText
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Extracts text inside a user-selected crop rectangle without screen casting:
     * 1. On Android 11+, captures an Accessibility screenshot, crops it, and runs ML Kit OCR.
     * 2. Always falls back to intersecting AccessibilityNodeInfo bounds on API 24-29 or if OCR is empty.
     */
    suspend fun scanCroppedRegionText(normalizedRect: RectF, ocrEngine: OcrEngine): String {
        val service = BubbleAccessibilityService.instance.value ?: return ""
        val fullBitmap = service.captureAccessibilityBitmap()
        if (fullBitmap != null) {
            val cropped = cropBitmapSafely(fullBitmap, normalizedRect)
            try {
                val ocrText = ocrEngine.recognizeText(cropped)
                if (ocrText.isNotBlank()) return ocrText
            } catch (e: Exception) {
                Log.w(TAG, "Crop OCR failed, falling back to Accessibility node bounds", e)
            } finally {
                if (cropped != fullBitmap) cropped.recycle()
                fullBitmap.recycle()
            }
        }

        return runCatching {
            service.extractVisibleText(
                cropRegionNormalized = normalizedRect,
                excludePackage = appContext.packageName
            )
        }.getOrDefault("")
    }

    private fun cropBitmapSafely(full: Bitmap, normalizedRect: RectF): Bitmap {
        return try {
            val left = (normalizedRect.left.coerceIn(0f, 0.95f) * full.width).toInt()
            val top = (normalizedRect.top.coerceIn(0f, 0.95f) * full.height).toInt()
            val right = (normalizedRect.right.coerceIn(0.05f, 1f) * full.width).toInt()
            val bottom = (normalizedRect.bottom.coerceIn(0.05f, 1f) * full.height).toInt()
            val width = (right - left).coerceAtLeast(32).coerceAtMost(full.width - left)
            val height = (bottom - top).coerceAtLeast(32).coerceAtMost(full.height - top)
            Bitmap.createBitmap(full, left, top, width, height)
        } catch (e: Exception) {
            Log.w(TAG, "Bitmap crop fallback to full bitmap", e)
            full
        }
    }
}
