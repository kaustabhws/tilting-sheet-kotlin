package com.tiltingsheet.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import com.tiltingsheet.TiltSheetConfig
import com.tiltingsheet.TiltSheetMath
import com.tiltingsheet.TiltSheetPresets
import kotlin.math.abs

/**
 * Reusable View-based controller that drives scale, dynamic rounded corners (`ViewOutlineProvider`),
 * optional 3D `rotationX` tilt, optional vertical shift, parent backdrop color swap/restore,
 * and configuration-change state restoration.
 *
 * Attach this inside any `Fragment.onViewCreated` (or `Activity`) implementing [TiltableHost].
 */
class TiltSheetAnimator(
    private val config: TiltSheetConfig = TiltSheetPresets.RecessedSheet,
    private val isNestedSheet: Boolean = false,
) : TiltableHost {
    private var targetView: View? = null
    private var parentSnapshotCaptured: Boolean = false
    private var originalParentBackground: Drawable? = null
    private var originalParentView: ViewGroup? = null
    private var currentBackdropColor: Int? = null
    private var isAnimating: Boolean = false
    private var radiusAnimator: ValueAnimator? = null

    var currentScale: Float = 1f
        private set
    var currentCornerRadiusPx: Float = 0f
        private set

    fun attach(view: View, savedInstanceState: Bundle? = null) {
        targetView = view
        val density = view.resources.displayMetrics.density
        view.cameraDistance = density * config.cameraDistanceMultiplier * 1000f * 0.1f
        if (!isNestedSheet) {
            view.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: Outline) {
                    outline.setRoundRect(0, 0, v.width, v.height, currentCornerRadiusPx)
                }
            }
            view.clipToOutline = true
        }
        view.post {
            view.pivotX = view.width * 0.5f
            view.pivotY = view.height * config.pivotYFraction
        }
        if (savedInstanceState != null) {
            val savedScale = savedInstanceState.getFloat(KEY_SAVED_SCALE, 1f)
            currentScale = savedScale
            if (savedScale != 1f) {
                onSheetScaleImmediate(savedScale)
            }
        }
    }

    fun onSaveInstanceState(outState: Bundle) {
        outState.putFloat(KEY_SAVED_SCALE, currentScale)
    }

    fun detach() {
        radiusAnimator?.cancel()
        radiusAnimator = null
        targetView?.animate()?.cancel()
        restoreParentBackground()
        originalParentView = null
        originalParentBackground = null
        parentSnapshotCaptured = false
        currentBackdropColor = null
        targetView = null
        isAnimating = false
    }

    override fun onSheetScaleImmediate(scale: Float) {
        val view = targetView ?: return
        currentScale = scale
        captureParentBackgroundIfNeeded(view)
        if (!isNestedSheet) {
            if (scale < 1f) {
                applyBackdropColor(config.backdropColorArgb.toInt())
            } else {
                restoreParentBackground()
            }
        }
        if (isAnimating || config.useFallbackOnly) return

        val density = view.resources.displayMetrics.density
        val progress = TiltSheetMath.scaleToProgress(scale, config.targetScale)
        applyVisualTransforms(view, scale, progress, density)

        if (!isNestedSheet) {
            currentCornerRadiusPx = TiltSheetMath.scaleToCornerRadiusDp(
                scale = scale,
                targetScale = config.targetScale,
                restingCornerRadiusDp = config.restingCornerRadiusDp,
                openCornerRadiusDp = config.openCornerRadiusDp,
            ) * density
            view.invalidateOutline()
        }
    }

    override fun animateSheetScale(targetScale: Float) {
        val view = targetView ?: return
        currentScale = targetScale
        captureParentBackgroundIfNeeded(view)
        if (!isNestedSheet && targetScale < 1f) {
            applyBackdropColor(config.backdropColorArgb.toInt())
        }
        if (config.useFallbackOnly) return

        if (isAnimating) {
            view.animate().cancel()
            radiusAnimator?.cancel()
        }
        isAnimating = true

        val density = view.resources.displayMetrics.density
        val targetProgress = TiltSheetMath.scaleToProgress(targetScale, config.targetScale)
        val interpolator = if (isNestedSheet) {
            DecelerateInterpolator()
        } else {
            AccelerateDecelerateInterpolator()
        }

        view.animate()
            .withLayer()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .rotationX(targetProgress * config.tiltAngleDegrees)
            .translationY(targetProgress * config.translateYDp * density)
            .setStartDelay(config.animationDelayMs)
            .setDuration(config.animationDurationMs)
            .setInterpolator(interpolator)
            .withEndAction {
                isAnimating = false
                if (!isNestedSheet && targetScale >= 1f) {
                    restoreParentBackground()
                }
            }
            .start()

        if (!isNestedSheet) {
            val targetRadiusPx = (if (targetScale >= 1f) {
                config.restingCornerRadiusDp
            } else {
                config.openCornerRadiusDp
            }) * density

            if (abs(currentCornerRadiusPx - targetRadiusPx) >= 0.01f) {
                radiusAnimator = ValueAnimator.ofFloat(currentCornerRadiusPx, targetRadiusPx).apply {
                    startDelay = config.animationDelayMs
                    duration = config.animationDurationMs
                    this.interpolator = interpolator
                    addUpdateListener { anim ->
                        currentCornerRadiusPx = anim.animatedValue as Float
                        view.invalidateOutline()
                    }
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            currentCornerRadiusPx = targetRadiusPx
                            view.invalidateOutline()
                        }
                    })
                    start()
                }
            } else {
                currentCornerRadiusPx = targetRadiusPx
                view.invalidateOutline()
            }
        }
    }

    private fun applyVisualTransforms(view: View, scale: Float, progress: Float, density: Float) {
        view.scaleX = scale
        view.scaleY = scale
        view.rotationX = progress * config.tiltAngleDegrees
        view.translationY = progress * config.translateYDp * density
    }

    private fun captureParentBackgroundIfNeeded(view: View) {
        if (parentSnapshotCaptured || isNestedSheet) return
        val parent = view.parent as? ViewGroup ?: return
        originalParentView = parent
        originalParentBackground = parent.background
        parentSnapshotCaptured = true
    }

    private fun applyBackdropColor(color: Int) {
        if (currentBackdropColor == color) return
        originalParentView?.setBackgroundColor(color)
        currentBackdropColor = color
    }

    private fun restoreParentBackground() {
        if (!parentSnapshotCaptured || currentBackdropColor == null) return
        originalParentView?.background = originalParentBackground ?: Color.TRANSPARENT.let { null }
        currentBackdropColor = null
    }

    companion object {
        const val KEY_SAVED_SCALE = "tiltingsheet_saved_scale_factor"
    }
}
