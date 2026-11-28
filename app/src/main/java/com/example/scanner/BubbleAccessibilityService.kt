package com.example.scanner

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val TAG = "BubbleAccessibility"

class BubbleAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        _instance.value = this
        _isConnected.value = true
        Log.d(TAG, "BubbleAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen reading is triggered explicitly by Auto Kerjakan or Crop Area Scan.
    }

    override fun onInterrupt() {
        Log.w(TAG, "BubbleAccessibilityService interrupted")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        _instance.value = null
        _isConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _instance.value = null
        _isConnected.value = false
        super.onDestroy()
    }

    suspend fun captureAccessibilityBitmap(): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return withTimeoutOrNull(3500L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val executor = ContextCompat.getMainExecutor(this@BubbleAccessibilityService)
                    takeScreenshot(
                        Display.DEFAULT_DISPLAY,
                        executor,
                        object : TakeScreenshotCallback {
                            override fun onSuccess(screenshot: ScreenshotResult) {
                                var hardwareBitmap: Bitmap? = null
                                try {
                                    val buffer = screenshot.hardwareBuffer
                                    hardwareBitmap = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                                    val softwareBitmap = hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                                    buffer.close()
                                    if (cont.isActive) cont.resume(softwareBitmap)
                                } catch (e: Exception) {
                                    Log.w(TAG, "Failed converting accessibility screenshot", e)
                                    if (cont.isActive) cont.resume(null)
                                } finally {
                                    hardwareBitmap?.recycle()
                                }
                            }

                            override fun onFailure(errorCode: Int) {
                                Log.w(TAG, "Accessibility takeScreenshot failed with code=$errorCode")
                                if (cont.isActive) cont.resume(null)
                            }
                        }
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "takeScreenshot exception", e)
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    suspend fun extractVisibleText(
        cropRegionNormalized: RectF? = null,
        excludePackage: String = packageName
    ): String = withContext(Dispatchers.Default) {
        val cropPixelRect = cropRegionNormalized?.let { computeScreenCropRect(it) }
        val entries = LinkedHashSet<Pair<Int, String>>()

        val windowList = runCatching { windows }.getOrNull().orEmpty()
        if (windowList.isNotEmpty()) {
            for (window in windowList) {
                val root = runCatching { window.root }.getOrNull() ?: continue
                val pkg = root.packageName?.toString().orEmpty()
                if (pkg == excludePackage || pkg == "com.android.systemui") {
                    safeRecycle(root)
                    continue
                }
                collectNodeText(root, cropPixelRect, entries)
                safeRecycle(root)
            }
        } else {
            val root = runCatching { rootInActiveWindow }.getOrNull()
            if (root != null) {
                val pkg = root.packageName?.toString().orEmpty()
                if (pkg != excludePackage) {
                    collectNodeText(root, cropPixelRect, entries)
                }
                safeRecycle(root)
            }
        }

        entries
            .sortedBy { it.first }
            .map { it.second }
            .distinct()
            .joinToString("\n")
            .trim()
    }

    private fun computeScreenCropRect(normalized: RectF): Rect {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val w = metrics.widthPixels.coerceAtLeast(1)
        val h = metrics.heightPixels.coerceAtLeast(1)
        return Rect(
            (normalized.left.coerceIn(0f, 1f) * w).toInt(),
            (normalized.top.coerceIn(0f, 1f) * h).toInt(),
            (normalized.right.coerceIn(0f, 1f) * w).toInt(),
            (normalized.bottom.coerceIn(0f, 1f) * h).toInt()
        )
    }

    private fun collectNodeText(
        node: AccessibilityNodeInfo,
        cropRect: Rect?,
        out: MutableSet<Pair<Int, String>>,
        depth: Int = 0
    ) {
        if (depth > 40) return
        if (!node.isVisibleToUser) return

        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        val intersectsCrop = cropRect == null || Rect.intersects(bounds, cropRect)

        if (intersectsCrop) {
            val rawText = node.text?.toString()?.trim().orEmpty()
            val descText = if (rawText.isBlank()) node.contentDescription?.toString()?.trim().orEmpty() else ""
            val candidate = rawText.ifBlank { descText }
            if (candidate.isNotBlank() && candidate.length > 1) {
                out.add(bounds.top to candidate)
            }
        }

        val count = node.childCount
        for (i in 0 until count) {
            val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
            collectNodeText(child, cropRect, out, depth + 1)
            safeRecycle(child)
        }
    }

    private fun safeRecycle(node: AccessibilityNodeInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            runCatching { node.recycle() }
        }
    }

    companion object {
        private val _instance = MutableStateFlow<BubbleAccessibilityService?>(null)
        val instance: StateFlow<BubbleAccessibilityService?> = _instance.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun isServiceEnabled(context: Context): Boolean {
            if (_instance.value != null) return true
            val expectedComponent = ComponentName(context, BubbleAccessibilityService::class.java)
            val enabledSetting = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledSetting)
            while (splitter.hasNext()) {
                val componentName = ComponentName.unflattenFromString(splitter.next())
                if (componentName == expectedComponent) return true
            }
            return false
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
