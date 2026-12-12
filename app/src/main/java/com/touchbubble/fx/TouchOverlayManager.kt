package com.touchbubble.fx

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import java.util.Collections
import kotlin.math.roundToInt

/**
 * Gerenciador de overlay responsável por exibir bolhas animadas sobre qualquer aplicativo
 * usando WindowManager com flags não-bloqueantes (FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE).
 * Suporta múltiplos toques rápidos simultâneos e remoção automática em onAnimationEnd.
 */
object TouchOverlayManager {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeWindowBubbles: MutableSet<BubbleView> =
        Collections.synchronizedSet(HashSet())

    /**
     * Dispara uma bolha global na posição absoluta (screenX, screenY) sobre qualquer app.
     */
    fun showGlobalBubble(context: Context, screenX: Float, screenY: Float) {
        val appContext = context.applicationContext
        if (!PrefsManager.isEnabled(appContext)) return
        if (!Settings.canDrawOverlays(appContext)) return

        val runOnMain = Runnable {
            val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                ?: return@Runnable

            val sizeDp = PrefsManager.getBubbleSizeDp(appContext).toFloat()
            val durationMs = PrefsManager.getDurationMs(appContext).toLong()
            val opacityPercent = PrefsManager.getInitialOpacityPercent(appContext)

            val bubbleSizePx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                sizeDp,
                appContext.resources.displayMetrics
            )
            // Contêiner ligeiramente maior para comportar a expansão de até 1.4x sem corte nas bordas
            val containerPx = (bubbleSizePx * 1.55f).roundToInt().coerceAtLeast(1)

            val bubbleView = BubbleView(appContext).apply {
                configureSize(bubbleSizePx)
            }

            val params = WindowManager.LayoutParams(
                containerPx,
                containerPx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (screenX - containerPx / 2f).roundToInt()
                y = (screenY - containerPx / 2f).roundToInt()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            try {
                windowManager.addView(bubbleView, params)
                activeWindowBubbles.add(bubbleView)
            } catch (_: Exception) {
                return@Runnable
            }

            bubbleView.startBubbleAnimation(
                durationMs = durationMs,
                initialOpacityPercent = opacityPercent
            ) {
                removeBubbleFromWindow(windowManager, bubbleView)
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            runOnMain.run()
        } else {
            mainHandler.post(runOnMain)
        }
    }

    /**
     * Dispara uma bolha dentro de um FrameLayout local (Área de Teste Rápido da MainActivity).
     * Funciona imediatamente mesmo antes das permissões globais estarem ativas.
     */
    fun showLocalBubble(container: FrameLayout, localX: Float, localY: Float) {
        val context = container.context
        val sizeDp = PrefsManager.getBubbleSizeDp(context).toFloat()
        val durationMs = PrefsManager.getDurationMs(context).toLong()
        val opacityPercent = PrefsManager.getInitialOpacityPercent(context)

        val bubbleSizePx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            sizeDp,
            context.resources.displayMetrics
        )
        val containerPx = (bubbleSizePx * 1.55f).roundToInt().coerceAtLeast(1)

        val bubbleView = BubbleView(context).apply {
            configureSize(bubbleSizePx)
        }

        val layoutParams = FrameLayout.LayoutParams(containerPx, containerPx).apply {
            leftMargin = (localX - containerPx / 2f).roundToInt()
            topMargin = (localY - containerPx / 2f).roundToInt()
        }

        container.addView(bubbleView, layoutParams)
        bubbleView.startBubbleAnimation(
            durationMs = durationMs,
            initialOpacityPercent = opacityPercent
        ) {
            (bubbleView.parent as? ViewGroup)?.removeView(bubbleView)
        }
    }

    /**
     * Remove todas as bolhas ativas caso o serviço ou interruptor seja desativado.
     */
    fun clearAllGlobalBubbles(context: Context) {
        val appContext = context.applicationContext
        val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: return

        val snapshot = synchronized(activeWindowBubbles) {
            activeWindowBubbles.toList()
        }
        snapshot.forEach { bubble ->
            bubble.animate().cancel()
            removeBubbleFromWindow(windowManager, bubble)
        }
    }

    private fun removeBubbleFromWindow(windowManager: WindowManager, bubbleView: BubbleView) {
        activeWindowBubbles.remove(bubbleView)
        try {
            if (bubbleView.isAttachedToWindow) {
                windowManager.removeViewImmediate(bubbleView)
            }
        } catch (_: IllegalArgumentException) {
            // View já removida com segurança
        } catch (_: Exception) {
            // Ignora falhas de janela já destruída
        }
    }
}
