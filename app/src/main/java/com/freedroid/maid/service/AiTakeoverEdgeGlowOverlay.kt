package com.freedroid.maid.service

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Luminous blue perimeter edge-glow overlay displayed via TYPE_ACCESSIBILITY_OVERLAY
 * strictly while AppCleanerAccessibilityService is actively clearing app caches.
 *
 * Clearly signals to the user that automated control is active ("AI takeover") without
 * requiring SYSTEM_ALERT_WINDOW or intercepting any touch events.
 * Zero idle CPU: animators are created on show() and fully stopped/detached on hide().
 */
class AiTakeoverEdgeGlowOverlay(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private var glowView: EdgeGlowView? = null
    private var isShowing = false

    fun show() {
        mainHandler.post {
            if (isShowing || windowManager == null) return@post
            try {
                val view = EdgeGlowView(context)
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                }
                windowManager.addView(view, params)
                glowView = view
                isShowing = true
                view.startGlow()
            } catch (_: Exception) {
                glowView = null
                isShowing = false
            }
        }
    }

    fun hide(immediate: Boolean = false) {
        mainHandler.post {
            val view = glowView ?: return@post
            if (immediate) {
                detachSafely(view)
                return@post
            }
            view.stopGlow {
                detachSafely(view)
            }
        }
    }

    private fun detachSafely(view: View) {
        try {
            if (view is EdgeGlowView) {
                view.releaseAnimators()
            }
            if (view.isAttachedToWindow) {
                windowManager?.removeViewImmediate(view)
            }
        } catch (_: Exception) {
        } finally {
            if (glowView === view) {
                glowView = null
                isShowing = false
            }
        }
    }

    private class EdgeGlowView(context: Context) : View(context) {

        private val density = context.resources.displayMetrics.density
        private val baseEdgeDepthPx = 40f * density
        private val rimStrokePx = 3f * density

        private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimStrokePx
        }

        private var pulseValue = 0.72f
        private var fadeValue = 0f
        private var pulseAnimator: ValueAnimator? = null
        private var fadeAnimator: ValueAnimator? = null

        private var cachedW = 0
        private var cachedH = 0
        private var topShader: LinearGradient? = null
        private var bottomShader: LinearGradient? = null
        private var leftShader: LinearGradient? = null
        private var rightShader: LinearGradient? = null

        // Vibrant Siri / AI-takeover sapphire-to-cyan blue gradient stops
        private val glowOuter = Color.argb(210, 37, 99, 235)   // Electric Royal Blue (#2563EB)
        private val glowMid = Color.argb(120, 56, 189, 248)    // Luminous Sky Cyan (#38BDF8)
        private val glowClear = Color.argb(0, 56, 189, 248)

        private fun rebuildShadersIfNeeded(w: Int, h: Int) {
            if (w <= 0 || h <= 0 || (w == cachedW && h == cachedH && topShader != null)) return
            cachedW = w
            cachedH = h
            val d = baseEdgeDepthPx

            topShader = LinearGradient(
                0f, 0f, 0f, d,
                intArrayOf(glowOuter, glowMid, glowClear),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
            bottomShader = LinearGradient(
                0f, h.toFloat(), 0f, h - d,
                intArrayOf(glowOuter, glowMid, glowClear),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
            leftShader = LinearGradient(
                0f, 0f, d, 0f,
                intArrayOf(glowOuter, glowMid, glowClear),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
            rightShader = LinearGradient(
                w.toFloat(), 0f, w - d, 0f,
                intArrayOf(glowOuter, glowMid, glowClear),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        fun startGlow() {
            fadeAnimator?.cancel()
            fadeAnimator = ValueAnimator.ofFloat(fadeValue, 1f).apply {
                duration = 240L
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener {
                    fadeValue = it.animatedValue as Float
                    invalidate()
                }
                start()
            }

            pulseAnimator?.cancel()
            pulseAnimator = ValueAnimator.ofFloat(0.62f, 1.0f).apply {
                duration = 1200L
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener {
                    pulseValue = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun stopGlow(onComplete: () -> Unit) {
            pulseAnimator?.cancel()
            pulseAnimator = null
            fadeAnimator?.cancel()
            fadeAnimator = ValueAnimator.ofFloat(fadeValue, 0f).apply {
                duration = 220L
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener {
                    fadeValue = it.animatedValue as Float
                    invalidate()
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        onComplete()
                    }

                    override fun onAnimationCancel(animation: Animator) {
                        onComplete()
                    }
                })
                start()
            }
        }

        fun releaseAnimators() {
            pulseAnimator?.cancel()
            pulseAnimator = null
            fadeAnimator?.cancel()
            fadeAnimator = null
        }

        override fun onDraw(canvas: Canvas) {
            val w = width
            val h = height
            if (w <= 0 || h <= 0) return
            val combinedAlpha = (fadeValue * pulseValue).coerceIn(0f, 1f)
            if (combinedAlpha <= 0.01f) return

            rebuildShadersIfNeeded(w, h)
            val d = baseEdgeDepthPx
            val alphaInt = (combinedAlpha * 255f).toInt().coerceIn(0, 255)
            edgePaint.alpha = alphaInt

            // Top luminous edge
            edgePaint.shader = topShader
            canvas.drawRect(0f, 0f, w.toFloat(), d, edgePaint)

            // Bottom luminous edge
            edgePaint.shader = bottomShader
            canvas.drawRect(0f, h - d, w.toFloat(), h.toFloat(), edgePaint)

            // Left luminous edge
            edgePaint.shader = leftShader
            canvas.drawRect(0f, 0f, d, h.toFloat(), edgePaint)

            // Right luminous edge
            edgePaint.shader = rightShader
            canvas.drawRect(w - d, 0f, w.toFloat(), h.toFloat(), edgePaint)

            // Razor-crisp bright cyan inner perimeter hairline
            rimPaint.color = Color.argb((combinedAlpha * 235f).toInt().coerceIn(0, 255), 96, 165, 250)
            val half = rimStrokePx / 2f
            canvas.drawRect(half, half, w - half, h - half, rimPaint)
        }
    }
}
