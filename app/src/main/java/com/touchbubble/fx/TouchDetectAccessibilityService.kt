package com.touchbubble.fx

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Serviço de Acessibilidade leve para detectar eventos de toque e clique em qualquer app.
 * Não utiliza flagRequestTouchExplorationMode, mantendo todos os gestos normais do sistema.
 */
class TouchDetectAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var pendingTouchFallbackRunnable: Runnable? = null
    private var lastSpawnTimeMs: Long = 0L
    private var lastSpawnX: Float = -1f
    private var lastSpawnY: Float = -1f

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!PrefsManager.isEnabled(this)) return
        if (!Settings.canDrawOverlays(this)) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                // Cancela eventual fallback pendente de touch start, pois temos o evento de clique exato
                pendingTouchFallbackRunnable?.let { handler.removeCallbacks(it) }
                pendingTouchFallbackRunnable = null

                val coordinates = extractNodeCenter(event.source) ?: resolveActiveWindowCenter()
                spawnWithDeduplication(coordinates.first, coordinates.second)
            }

            AccessibilityEvent.TYPE_TOUCH_INTERACTION_START -> {
                val nodeCoords = extractNodeCenter(event.source)
                if (nodeCoords != null) {
                    spawnWithDeduplication(nodeCoords.first, nodeCoords.second)
                } else {
                    // Aguarda um curto intervalo (45ms) para priorizar TYPE_VIEW_CLICKED se ele vier logo em seguida
                    pendingTouchFallbackRunnable?.let { handler.removeCallbacks(it) }
                    val fallback = Runnable {
                        val center = resolveActiveWindowCenter()
                        spawnWithDeduplication(center.first, center.second)
                    }
                    pendingTouchFallbackRunnable = fallback
                    handler.postDelayed(fallback, 45L)
                }
            }
        }
    }

    private fun extractNodeCenter(source: AccessibilityNodeInfo?): Pair<Float, Float>? {
        if (source == null) return null
        return try {
            val rect = Rect()
            source.getBoundsInScreen(rect)
            if (!rect.isEmpty && rect.width() > 0 && rect.height() > 0) {
                Pair(rect.centerX().toFloat(), rect.centerY().toFloat())
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                try {
                    source.recycle()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun resolveActiveWindowCenter(): Pair<Float, Float> {
        try {
            val root = rootInActiveWindow
            if (root != null) {
                val rect = Rect()
                root.getBoundsInScreen(rect)
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    try {
                        root.recycle()
                    } catch (_: Exception) {
                    }
                }
                if (!rect.isEmpty) {
                    return Pair(rect.centerX().toFloat(), rect.centerY().toFloat())
                }
            }
        } catch (_: Exception) {
        }

        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        return if (wm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            Pair(bounds.centerX().toFloat(), bounds.centerY().toFloat())
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.getRealMetrics(dm)
            Pair(dm.widthPixels / 2f, dm.heightPixels / 2f)
        }
    }

    private fun spawnWithDeduplication(x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        val isNearSamePoint = kotlin.math.abs(x - lastSpawnX) < 12f &&
            kotlin.math.abs(y - lastSpawnY) < 12f
        if (now - lastSpawnTimeMs < 35L && isNearSamePoint) {
            return
        }
        lastSpawnTimeMs = now
        lastSpawnX = x
        lastSpawnY = y
        TouchOverlayManager.showGlobalBubble(this, x, y)
    }

    override fun onInterrupt() {
        pendingTouchFallbackRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun onDestroy() {
        isServiceConnected = false
        pendingTouchFallbackRunnable?.let { handler.removeCallbacks(it) }
        TouchOverlayManager.clearAllGlobalBubbles(this)
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isServiceConnected: Boolean = false
            private set

        fun isAccessibilityEnabled(context: Context): Boolean {
            if (isServiceConnected) return true

            val expectedService = "${context.packageName}/${TouchDetectAccessibilityService::class.java.name}"
            val expectedShort = "${context.packageName}/.${TouchDetectAccessibilityService::class.java.simpleName}"

            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledByManager = am?.getEnabledAccessibilityServiceList(
                android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK
            )?.any {
                it.resolveInfo.serviceInfo.packageName == context.packageName &&
                    it.resolveInfo.serviceInfo.name == TouchDetectAccessibilityService::class.java.name
            } == true

            return enabledByManager ||
                enabledServices.contains(expectedService, ignoreCase = true) ||
                enabledServices.contains(expectedShort, ignoreCase = true)
        }
    }
}
