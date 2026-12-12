package com.touchbubble.fx

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * View responsável por desenhar e animar uma bolha de toque individual.
 * Nasce pequena (scale = 0.2f), expande até 1.4f enquanto desaparece suavemente
 * usando DecelerateInterpolator, e dispara o callback ao concluir.
 */
class BubbleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var baseDiameterPx: Float = 0f
    private var animationStarted = false
    private var finishedNotified = false

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(235, 165, 243, 252) // Ciano claro brilhante (#A5F3FC)
    }

    private val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(120, 34, 211, 238) // Ciano (#22D3EE)
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun configureSize(diameterPx: Float) {
        baseDiameterPx = diameterPx
        val density = resources.displayMetrics.density
        strokePaint.strokeWidth = (1.75f * density).coerceAtLeast(2f)
        outerGlowPaint.strokeWidth = (3.5f * density).coerceAtLeast(4f)
        updateShader(width.coerceAtLeast(diameterPx.toInt()), height.coerceAtLeast(diameterPx.toInt()))
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShader(w, h)
    }

    private fun updateShader(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val cx = w / 2f
        val cy = h / 2f
        val radius = (if (baseDiameterPx > 0f) baseDiameterPx else minOf(w, h).toFloat()) / 2f
        if (radius <= 0f) return

        fillPaint.shader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                Color.argb(65, 255, 255, 255),
                Color.argb(110, 34, 211, 238),
                Color.argb(150, 165, 243, 252)
            ),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val targetDiameter = if (baseDiameterPx > 0f) baseDiameterPx else minOf(width, height).toFloat()
        val radius = (targetDiameter / 2f) - outerGlowPaint.strokeWidth
        if (radius <= 0f) return

        canvas.drawCircle(cx, cy, radius, fillPaint)
        canvas.drawCircle(cx, cy, radius, outerGlowPaint)
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }

    fun startBubbleAnimation(
        durationMs: Long,
        initialOpacityPercent: Int,
        onAnimationFinished: () -> Unit
    ) {
        if (animationStarted) return
        animationStarted = true

        val startAlpha = (initialOpacityPercent.coerceIn(20, 90) / 100f)

        scaleX = 0.2f
        scaleY = 0.2f
        alpha = startAlpha
        setLayerType(LAYER_TYPE_HARDWARE, null)

        animate()
            .scaleX(1.4f)
            .scaleY(1.4f)
            .alpha(0f)
            .setDuration(durationMs.coerceIn(150L, 700L))
            .setInterpolator(DecelerateInterpolator())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    notifyFinished(onAnimationFinished)
                }

                override fun onAnimationCancel(animation: Animator) {
                    notifyFinished(onAnimationFinished)
                }
            })
            .start()
    }

    private fun notifyFinished(callback: () -> Unit) {
        if (finishedNotified) return
        finishedNotified = true
        setLayerType(LAYER_TYPE_NONE, null)
        callback()
    }
}
