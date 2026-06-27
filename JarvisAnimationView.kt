package com.godcutlate.jarvis

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class JarvisAnimationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var isAnimating = false
    private var rotationAngle = 0f
    private var pulseScale = 1f
    private var pulseGrowing = true
    private var glowAlpha = 180

    private val rotationAnimator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 6000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            rotationAngle = it.animatedValue as Float
            invalidate()
        }
    }

    private val pulseAnimator = ValueAnimator.ofFloat(0.95f, 1.05f).apply {
        duration = 2000
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        addUpdateListener {
            pulseScale = it.animatedValue as Float
            invalidate()
        }
    }

    private val glowAnimator = ValueAnimator.ofInt(80, 220).apply {
        duration = 1500
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        addUpdateListener {
            glowAlpha = it.animatedValue as Int
            invalidate()
        }
    }

    // Paint objects
    private val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#00D4FF")
    }

    private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#005577")
    }

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.parseColor("#00D4FF")
        strokeCap = Paint.Cap.ROUND
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 12f
        color = Color.parseColor("#00D4FF")
        maskFilter = BlurMaskFilter(20f, BlurMaskFilter.Blur.OUTER)
    }

    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#00D4FF")
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00D4FF")
        textAlign = Paint.Align.CENTER
        textSize = 48f
        typeface = Typeface.DEFAULT_BOLD
        letterSpacing = 0.3f
    }

    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#005577")
        textAlign = Paint.Align.CENTER
        textSize = 22f
        letterSpacing = 0.5f
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#00D4FF")
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxR = min(width, height) / 2f * 0.88f

        // Background subtle radial gradient for glow effect
        if (isAnimating) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, maxR * 0.6f,
                    intArrayOf(Color.parseColor("#0A1F30"), Color.parseColor("#050A0F")),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, maxR * 0.6f, bgPaint)
        }

        // Draw concentric rings
        val rings = if (isAnimating) {
            listOf(maxR, maxR * 0.82f, maxR * 0.65f, maxR * 0.48f)
        } else {
            listOf(maxR, maxR * 0.65f)
        }

        rings.forEachIndexed { i, r ->
            val p = if (i == 0) outerRingPaint else innerRingPaint
            p.alpha = if (isAnimating) 200 else 80
            canvas.drawCircle(cx, cy, r * pulseScale, p)
        }

        if (isAnimating) {
            // Rotating arc segments
            val arcRect1 = RectF(cx - maxR * pulseScale, cy - maxR * pulseScale,
                cx + maxR * pulseScale, cy + maxR * pulseScale)
            arcPaint.alpha = 230
            canvas.drawArc(arcRect1, rotationAngle, 80f, false, arcPaint)
            canvas.drawArc(arcRect1, rotationAngle + 180f, 80f, false, arcPaint)

            // Second arc at inner ring
            val arcRect2 = RectF(cx - maxR * 0.65f * pulseScale, cy - maxR * 0.65f * pulseScale,
                cx + maxR * 0.65f * pulseScale, cy + maxR * 0.65f * pulseScale)
            arcPaint.alpha = 150
            canvas.drawArc(arcRect2, -rotationAngle * 1.5f, 60f, false, arcPaint)
            canvas.drawArc(arcRect2, -rotationAngle * 1.5f + 120f, 60f, false, arcPaint)
            canvas.drawArc(arcRect2, -rotationAngle * 1.5f + 240f, 60f, false, arcPaint)

            // Glow on outer ring
            glowPaint.alpha = glowAlpha
            canvas.drawCircle(cx, cy, maxR * pulseScale, glowPaint)

            // Tick marks around outer circle
            for (i in 0 until 72) {
                val angle = Math.toRadians((i * 5 + rotationAngle * 0.1f).toDouble())
                val isMajor = i % 9 == 0
                val innerR = if (isMajor) maxR * 0.93f else maxR * 0.96f
                val outerR2 = maxR * 1.0f
                tickPaint.strokeWidth = if (isMajor) 3f else 1.5f
                tickPaint.alpha = if (isMajor) 200 else 80
                canvas.drawLine(
                    cx + (innerR * cos(angle)).toFloat(), cy + (innerR * sin(angle)).toFloat(),
                    cx + (outerR2 * cos(angle)).toFloat(), cy + (outerR2 * sin(angle)).toFloat(),
                    tickPaint
                )
            }

            // Moving dots on rings
            for (j in 0..2) {
                val dotAngle = Math.toRadians((rotationAngle + j * 120.0))
                val dotR = maxR * 0.82f
                dotPaint.alpha = 220
                canvas.drawCircle(
                    cx + (dotR * cos(dotAngle)).toFloat(),
                    cy + (dotR * sin(dotAngle)).toFloat(),
                    6f, dotPaint
                )
            }
        }

        // Core circle
        val coreR = maxR * 0.38f
        corePaint.shader = RadialGradient(
            cx, cy, coreR,
            intArrayOf(
                if (isAnimating) Color.parseColor("#0A2A3A") else Color.parseColor("#0A1520"),
                Color.parseColor("#050A0F")
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, coreR, corePaint)

        // Core ring
        val coreRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isAnimating) 3f else 2f
            color = if (isAnimating) Color.parseColor("#00D4FF") else Color.parseColor("#1A3A4A")
            alpha = if (isAnimating) 200 else 100
        }
        canvas.drawCircle(cx, cy, coreR, coreRingPaint)

        // Text
        textPaint.alpha = if (isAnimating) 255 else 120
        textPaint.textSize = maxR * 0.22f
        canvas.drawText("J.A.R.V.I.S", cx, cy + textPaint.textSize * 0.35f, textPaint)

        subTextPaint.textSize = maxR * 0.09f
        subTextPaint.alpha = if (isAnimating) 200 else 60
        canvas.drawText(
            if (isAnimating) "ACTIVE" else "OFFLINE",
            cx, cy + textPaint.textSize * 0.35f + subTextPaint.textSize * 1.5f,
            subTextPaint
        )
    }

    fun startAnimation() {
        isAnimating = true
        rotationAnimator.start()
        pulseAnimator.start()
        glowAnimator.start()
        invalidate()
    }

    fun stopAnimation() {
        isAnimating = false
        rotationAnimator.cancel()
        pulseAnimator.cancel()
        glowAnimator.cancel()
        pulseScale = 1f
        glowAlpha = 80
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        rotationAnimator.cancel()
        pulseAnimator.cancel()
        glowAnimator.cancel()
    }
}
