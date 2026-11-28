package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.core.di.AppContainer
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.FloatingBubbleAITheme
import com.example.core.theme.GlassBorderBright
import com.example.core.theme.PureWhite
import com.example.core.ui.LiquidFloatingBubble
import com.example.domain.model.AppSettings
import com.example.domain.model.BubbleGestureAction
import com.example.domain.model.FloatingTool
import com.example.domain.model.ServiceStatusState
import com.example.ocr.QuestionDetector
import com.example.overlay.CropSelectionOverlay
import com.example.overlay.FloatingPanelContent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@AndroidEntryPoint
class FloatingBubbleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var container: AppContainer
    private val lifecycleOwner = ServiceLifecycleOwner()

    private var bubbleView: ComposeView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panelView: ComposeView? = null
    private var cropView: ComposeView? = null

    private var activeToolState by mutableStateOf(FloatingTool.AI_CHAT)
    private var isPanelExpanded by mutableStateOf(false)
    private var showBubbleQuickMenu by mutableStateOf(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.getInstance(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        lifecycleOwner.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_EMERGENCY_STOP -> {
                performEmergencyStop()
                return START_NOT_STICKY
            }
            ACTION_START_AUTO_SOLVE -> {
                startForegroundBase()
                ensureBubbleAttached()
                requestAutoSolveFlow()
                return START_STICKY
            }
            ACTION_OPEN_PANEL -> {
                startForegroundBase()
                ensureBubbleAttached()
                openPanel()
                return START_STICKY
            }
            ACTION_OPEN_CROP -> {
                startForegroundBase()
                ensureBubbleAttached()
                requestCropFlow()
                return START_STICKY
            }
            else -> {
                startForegroundBase()
                ensureBubbleAttached()
                return START_STICKY
            }
        }
    }

    private fun startForegroundBase() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val openPanelIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, FloatingBubbleService::class.java).apply { action = ACTION_OPEN_PANEL },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val emergencyIntent = PendingIntent.getService(
            this,
            103,
            Intent(this, FloatingBubbleService::class.java).apply { action = ACTION_EMERGENCY_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_body))
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Buka Panel", openPanelIntent)
            .addAction(0, getString(R.string.emergency_stop), emergencyIntent)
            .build()
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun attachLifecycleOwners(view: ComposeView) {
        view.setViewTreeLifecycleOwner(lifecycleOwner)
        view.setViewTreeViewModelStoreOwner(lifecycleOwner)
        view.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
    }

    private fun ensureBubbleAttached() {
        if (!Settings.canDrawOverlays(this)) return
        if (bubbleView != null) return

        serviceScope.launch {
            val initialSettings = container.settingsDataStore.settingsFlow.first()
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = initialSettings.bubbleX
                y = initialSettings.bubbleY
            }

            val composeView = ComposeView(this@FloatingBubbleService).apply {
                attachLifecycleOwners(this)
                setContent {
                    val settings by container.settingsDataStore.settingsFlow
                        .collectAsStateWithLifecycle(initialValue = initialSettings)
                    FloatingBubbleAITheme(themeConfig = settings.themeConfig) {
                        BubbleOverlayComposable(settings = settings)
                    }
                }
            }

            bubbleParams = params
            bubbleView = composeView
            runCatching {
                windowManager.addView(composeView, params)
                container.serviceStatus.update {
                    it.copy(
                        bubbleRunning = true,
                        accessibilityActive = container.accessibilityScanManager.isAccessibilityReady()
                    )
                }
            }
        }
    }

    private fun selectPanelTool(tool: FloatingTool) {
        activeToolState = tool
        serviceScope.launch {
            container.settingsDataStore.recordRecentTool(tool.name)
        }
    }

    private fun executeGestureAction(action: BubbleGestureAction, settings: AppSettings) {
        when (action) {
            BubbleGestureAction.TOGGLE_PANEL -> {
                if (panelView != null) {
                    closePanel()
                } else {
                    openPanel()
                }
            }
            BubbleGestureAction.OPEN_AI_CHAT -> {
                selectPanelTool(FloatingTool.AI_CHAT)
                openPanel()
            }
            BubbleGestureAction.OPEN_QUICK_MENU -> {
                showBubbleQuickMenu = !showBubbleQuickMenu
            }
            BubbleGestureAction.OPEN_GESTURE_SETTINGS -> {
                selectPanelTool(FloatingTool.GESTURE_CONTROL)
                openPanel()
            }
            BubbleGestureAction.AUTO_SOLVE -> requestAutoSolveFlow()
            BubbleGestureAction.CROP_SCAN -> requestCropFlow()
            BubbleGestureAction.OPEN_CLIPBOARD -> {
                selectPanelTool(FloatingTool.SMART_CLIPBOARD)
                openPanel()
            }
            BubbleGestureAction.OPEN_NOTES -> {
                selectPanelTool(FloatingTool.QUICK_NOTES)
                openPanel()
            }
            BubbleGestureAction.OPEN_CALCULATOR -> {
                selectPanelTool(FloatingTool.CALCULATOR)
                openPanel()
            }
            BubbleGestureAction.OPEN_LAUNCHER -> {
                selectPanelTool(FloatingTool.APP_LAUNCHER)
                openPanel()
            }
            BubbleGestureAction.TOGGLE_INCOGNITO -> {
                serviceScope.launch {
                    container.settingsDataStore.setIncognitoMode(!settings.incognitoMode)
                }
            }
            BubbleGestureAction.MINIMIZE_PANEL -> {
                showBubbleQuickMenu = false
                closePanel()
            }
            BubbleGestureAction.NONE -> Unit
        }
    }

    @Composable
    private fun BubbleOverlayComposable(settings: AppSettings) {
        val autoSolve by container.autoSolveController.state.collectAsStateWithLifecycle()
        val density = LocalDensity.current
        val gestureConfig = settings.gestureConfig
        val swipeThresholdPx = with(density) { gestureConfig.swipeThresholdDp.dp.toPx() }

        Column(horizontalAlignment = Alignment.Start) {
            Box(
                modifier = Modifier
                    .pointerInput(gestureConfig) {
                        detectTapGestures(
                            onTap = {
                                if (showBubbleQuickMenu) {
                                    showBubbleQuickMenu = false
                                } else {
                                    executeGestureAction(gestureConfig.singleTap, settings)
                                }
                            },
                            onDoubleTap = {
                                executeGestureAction(gestureConfig.doubleTap, settings)
                            },
                            onLongPress = {
                                executeGestureAction(gestureConfig.longPress, settings)
                            }
                        )
                    }
                    .pointerInput(gestureConfig) {
                        var startX = 0
                        var startY = 0
                        var dragSumX = 0f
                        var dragSumY = 0f
                        var dragStartMillis = 0L

                        detectDragGestures(
                            onDragStart = {
                                val params = bubbleParams
                                startX = params?.x ?: 0
                                startY = params?.y ?: 0
                                dragSumX = 0f
                                dragSumY = 0f
                                dragStartMillis = System.currentTimeMillis()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragSumX += dragAmount.x
                                dragSumY += dragAmount.y
                                val params = bubbleParams ?: return@detectDragGestures
                                params.x += dragAmount.x.roundToInt()
                                params.y += dragAmount.y.roundToInt()
                                bubbleView?.let { view ->
                                    runCatching { windowManager.updateViewLayout(view, params) }
                                }
                            },
                            onDragEnd = {
                                val params = bubbleParams ?: return@detectDragGestures
                                val elapsed = System.currentTimeMillis() - dragStartMillis
                                val maxDelta = max(abs(dragSumX), abs(dragSumY))
                                if (elapsed <= 320L && maxDelta >= swipeThresholdPx) {
                                    // Flick swipe detected: snap bubble back cleanly and trigger swipe action
                                    params.x = startX
                                    params.y = startY
                                    bubbleView?.let { view ->
                                        runCatching { windowManager.updateViewLayout(view, params) }
                                    }
                                    val swipeAction = if (abs(dragSumX) > abs(dragSumY)) {
                                        if (dragSumX > 0f) gestureConfig.swipeRight else gestureConfig.swipeLeft
                                    } else {
                                        if (dragSumY > 0f) gestureConfig.swipeDown else gestureConfig.swipeUp
                                    }
                                    executeGestureAction(swipeAction, settings)
                                } else {
                                    serviceScope.launch {
                                        container.settingsDataStore.updateBubblePosition(params.x, params.y)
                                    }
                                }
                            }
                        )
                    }
            ) {
                LiquidFloatingBubble(
                    theme = settings.bubbleTheme,
                    sizeDp = settings.bubbleSizeDp.dp,
                    opacityPercent = settings.opacityPercent,
                    incognitoMode = settings.incognitoMode,
                    animationEnabled = settings.animationEnabled,
                    isAutoSolving = autoSolve.isRunning && !autoSolve.isPaused
                )
            }

            if (showBubbleQuickMenu) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(DeepNavy.copy(alpha = 0.94f))
                        .border(1.dp, GlassBorderBright.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuickMenuRow(Icons.Rounded.Psychology, "Auto Kerjakan") {
                        showBubbleQuickMenu = false
                        requestAutoSolveFlow()
                    }
                    QuickMenuRow(Icons.Rounded.Crop, "Crop Area Scan") {
                        showBubbleQuickMenu = false
                        requestCropFlow()
                    }
                    QuickMenuRow(
                        Icons.Rounded.VisibilityOff,
                        if (settings.incognitoMode) "Matikan Incognito" else "Mode Incognito"
                    ) {
                        showBubbleQuickMenu = false
                        serviceScope.launch {
                            container.settingsDataStore.setIncognitoMode(!settings.incognitoMode)
                        }
                    }
                    QuickMenuRow(Icons.Rounded.PowerSettingsNew, "Emergency Stop", Color(0xFFF87171)) {
                        showBubbleQuickMenu = false
                        performEmergencyStop()
                    }
                }
            }
        }
    }

    @Composable
    private fun QuickMenuRow(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        label: String,
        tint: Color = PureWhite,
        onClick: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = CyanAccent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }

    private fun openPanel() {
        if (!Settings.canDrawOverlays(this)) return
        showBubbleQuickMenu = false
        if (panelView != null) {
            updatePanelDimensions()
            return
        }

        val params = createPanelLayoutParams()
        val view = ComposeView(this).apply {
            attachLifecycleOwners(this)
            setContent {
                val settings by container.settingsDataStore.settingsFlow
                    .collectAsStateWithLifecycle(initialValue = AppSettings())
                FloatingBubbleAITheme(themeConfig = settings.themeConfig) {
                    FloatingPanelContent(
                        container = container,
                        activeTool = activeToolState,
                        onSelectTool = { selectPanelTool(it) },
                        isExpanded = isPanelExpanded,
                        onToggleExpand = {
                            isPanelExpanded = !isPanelExpanded
                            updatePanelDimensions()
                        },
                        onMinimize = { closePanel() },
                        onRequestAutoSolve = { requestAutoSolveFlow() },
                        onRequestCropOverlay = { requestCropFlow() },
                        onOpenMainApp = {
                            closePanel()
                            startActivity(
                                Intent(this@FloatingBubbleService, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                }
                            )
                        },
                        onEmergencyStop = { performEmergencyStop() }
                    )
                }
            }
        }

        panelView = view
        runCatching {
            windowManager.addView(view, params)
            container.serviceStatus.update { it.copy(panelOpen = true) }
        }
    }

    private fun createPanelLayoutParams(): WindowManager.LayoutParams {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getMetrics(metrics)
        val width = if (isPanelExpanded) (metrics.widthPixels * 0.95f).toInt() else (metrics.widthPixels * 0.88f).toInt()
        val height = if (isPanelExpanded) (metrics.heightPixels * 0.82f).toInt() else (metrics.heightPixels * 0.62f).toInt()

        return WindowManager.LayoutParams(
            width,
            height,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
    }

    private fun updatePanelDimensions() {
        val view = panelView ?: return
        runCatching { windowManager.updateViewLayout(view, createPanelLayoutParams()) }
    }

    private fun closePanel() {
        removeViewSafely(panelView)
        panelView = null
        container.serviceStatus.update { it.copy(panelOpen = false) }
    }

    private fun requestAutoSolveFlow() {
        if (container.accessibilityScanManager.isAccessibilityReady()) {
            container.autoSolveController.startScanning()
            selectPanelTool(FloatingTool.AUTO_SOLVE)
            openPanel()
        } else {
            selectPanelTool(FloatingTool.AUTO_SOLVE)
            openPanel()
            container.accessibilityScanManager.openAccessibilitySettings()
        }
    }

    private fun requestCropFlow() {
        if (container.accessibilityScanManager.isAccessibilityReady()) {
            openCropOverlay()
        } else {
            selectPanelTool(FloatingTool.CROP_SCAN)
            openPanel()
            container.accessibilityScanManager.openAccessibilitySettings()
        }
    }

    private fun openCropOverlay() {
        if (!Settings.canDrawOverlays(this)) return
        closePanel()
        if (cropView != null) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        val view = ComposeView(this).apply {
            attachLifecycleOwners(this)
            setContent {
                val settings by container.settingsDataStore.settingsFlow
                    .collectAsStateWithLifecycle(initialValue = AppSettings())
                FloatingBubbleAITheme(themeConfig = settings.themeConfig) {
                    CropSelectionOverlay(
                        onCancel = {
                            closeCropOverlay()
                            selectPanelTool(FloatingTool.CROP_SCAN)
                            openPanel()
                        },
                        onConfirm = { rect ->
                            processCropCapture(rect)
                        }
                    )
                }
            }
        }

        cropView = view
        runCatching {
            windowManager.addView(view, params)
            container.serviceStatus.update { it.copy(cropOverlayActive = true) }
        }
    }

    private fun processCropCapture(normalizedRect: RectF) {
        closeCropOverlay()
        container.isCropProcessing.value = true
        serviceScope.launch {
            delay(180)
            val extracted = container.accessibilityScanManager.scanCroppedRegionText(
                normalizedRect = normalizedRect,
                ocrEngine = container.ocrEngine
            )
            if (extracted.isNotBlank()) {
                container.lastCropOcrText.value = extracted
                container.scanRepository.saveScan(
                    scanType = "CROP_SCAN",
                    fingerprint = QuestionDetector.computeFingerprint(extracted),
                    extractedText = extracted,
                    aiAnswer = ""
                )
            } else {
                container.lastCropOcrText.value =
                    "Tidak ada teks terbaca di area tersebut. Pastikan Layanan Aksesibilitas aktif."
            }
            container.isCropProcessing.value = false
            selectPanelTool(FloatingTool.CROP_SCAN)
            openPanel()
        }
    }

    private fun closeCropOverlay() {
        removeViewSafely(cropView)
        cropView = null
        container.serviceStatus.update { it.copy(cropOverlayActive = false) }
    }

    private fun performEmergencyStop() {
        container.autoSolveController.stopScanning()
        container.chatRepository.stopGeneration()
        container.documentRepository.cancelParsing()
        closeCropOverlay()
        closePanel()
        removeViewSafely(bubbleView)
        bubbleView = null
        container.serviceStatus.value = ServiceStatusState()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeViewSafely(view: View?) {
        if (view != null) {
            runCatching { windowManager.removeView(view) }
        }
    }

    override fun onDestroy() {
        container.autoSolveController.stopScanning()
        closeCropOverlay()
        closePanel()
        removeViewSafely(bubbleView)
        bubbleView = null
        container.serviceStatus.value = ServiceStatusState()
        lifecycleOwner.onDestroy()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "floating_bubble_ai_channel"
        private const val NOTIFICATION_ID = 2026

        const val ACTION_START_BUBBLE = "com.example.action.START_BUBBLE"
        const val ACTION_OPEN_PANEL = "com.example.action.OPEN_PANEL"
        const val ACTION_OPEN_CROP = "com.example.action.OPEN_CROP"
        const val ACTION_START_AUTO_SOLVE = "com.example.action.START_AUTO_SOLVE"
        const val ACTION_EMERGENCY_STOP = "com.example.action.EMERGENCY_STOP"

        fun startBubble(context: Context) {
            val intent = Intent(context, FloatingBubbleService::class.java).apply {
                action = ACTION_START_BUBBLE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun startAutoSolve(context: Context) {
            val intent = Intent(context, FloatingBubbleService::class.java).apply {
                action = ACTION_START_AUTO_SOLVE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun openCropScan(context: Context) {
            val intent = Intent(context, FloatingBubbleService::class.java).apply {
                action = ACTION_OPEN_CROP
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun emergencyStop(context: Context) {
            val intent = Intent(context, FloatingBubbleService::class.java).apply {
                action = ACTION_EMERGENCY_STOP
            }
            context.startService(intent)
        }
    }
}
