package com.tiltingsheet

import kotlin.math.abs

/**
 * Computed visual transform for a background surface (root screen or underlying sheet).
 */
data class TiltLayerTransform(
    val scale: Float,
    val cornerRadiusDp: Float,
    val rotationXDegrees: Float,
    val translateYDp: Float,
    val scrimAlpha: Float,
    val progress: Float,
)

/**
 * Pure math helpers for slide-to-scale mapping, linear corner-radius interpolation,
 * downward drag haptic detent detection, and multi-level nested sheet stacking.
 */
object TiltSheetMath {
    /**
     * Converts a BottomSheetBehavior-style [slideOffset] in `[-1f, 0f]` (where `-1f` is hidden
     * and `0f` is expanded/resting) into normalized open progress in `[0f, 1f]`.
     * Positive offsets (dragging upward past default resting state) clamp to `1f`.
     */
    fun slideOffsetToProgress(slideOffset: Float): Float {
        if (slideOffset.isNaN()) return 0f
        return (1f + slideOffset).coerceIn(0f, 1f)
    }

    /**
     * Maps normalized sheet open [progress] in `[0f, 1f]` to the target scale factor.
     */
    fun progressToScale(progress: Float, targetScale: Float = 0.92f): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f - p * (1f - targetScale)
    }

    /**
     * Maps BottomSheetBehavior [slideOffset] directly to a clamped scale factor.
     */
    fun slideOffsetToScale(slideOffset: Float, targetScale: Float = 0.92f): Float {
        return progressToScale(slideOffsetToProgress(slideOffset), targetScale)
    }

    /**
     * Inverse of [progressToScale]: maps a current [scale] back into normalized progress `[0f, 1f]`.
     */
    fun scaleToProgress(scale: Float, targetScale: Float = 0.92f): Float {
        val span = 1f - targetScale
        if (abs(span) < 1e-6f) return 0f
        return (1f - ((scale.coerceIn(targetScale, 1f) - targetScale) / span)).coerceIn(0f, 1f)
    }

    /**
     * Maps a current [scale] linearly between [restingCornerRadiusDp] and [openCornerRadiusDp].
     */
    fun scaleToCornerRadiusDp(
        scale: Float,
        targetScale: Float = 0.92f,
        restingCornerRadiusDp: Float = 0f,
        openCornerRadiusDp: Float = 32f,
    ): Float {
        val progress = scaleToProgress(scale, targetScale)
        return restingCornerRadiusDp + progress * (openCornerRadiusDp - restingCornerRadiusDp)
    }

    /**
     * Detects when a downward drag crosses [threshold] (e.g. `-0.5f`) to fire a single haptic detent.
     */
    fun shouldTriggerHaptic(
        previousSlideOffset: Float,
        currentSlideOffset: Float,
        threshold: Float = -0.5f,
    ): Boolean {
        return previousSlideOffset >= threshold && currentSlideOffset < threshold
    }

    /**
     * Computes the combined transform for a layer sitting beneath [depthAbove] open sheets
     * (where `depthAbove` is the fractional sum of progress values for every sheet above it).
     */
    fun computeTransform(
        depthAbove: Float,
        config: TiltSheetConfig,
        isRootScreen: Boolean = true,
    ): TiltLayerTransform {
        val clamped = depthAbove.coerceAtLeast(0f)
        val primary = clamped.coerceIn(0f, 1f)
        val extraLevels = (clamped - 1f).coerceAtLeast(0f)

        if (config.useFallbackOnly) {
            return TiltLayerTransform(
                scale = 1f,
                cornerRadiusDp = if (isRootScreen) 0f else config.sheetCornerRadiusDp,
                rotationXDegrees = 0f,
                translateYDp = 0f,
                scrimAlpha = primary * config.scrimMaxAlpha,
                progress = primary,
            )
        }

        // Base scale shrinks from 1.0 -> targetScale for the first sheet above,
        // then compounds gently for additional nested sheets above that.
        val baseScale = progressToScale(primary, config.targetScale)
        val stackedScale = if (extraLevels > 0f) {
            val stepMultiplier = 1f - extraLevels * (1f - config.nestedStackScaleStep)
            (baseScale * stepMultiplier.coerceAtLeast(0.76f)).coerceIn(0.68f, 1f)
        } else {
            baseScale
        }

        val restingRadius = if (isRootScreen) config.restingCornerRadiusDp else config.sheetCornerRadiusDp
        val openRadius = if (isRootScreen) {
            config.openCornerRadiusDp
        } else {
            maxOf(config.sheetCornerRadiusDp, config.openCornerRadiusDp)
        }
        val cornerRadius = restingRadius + primary * (openRadius - restingRadius)

        val tilt = (primary + extraLevels * 0.35f).coerceAtMost(1.5f) * config.tiltAngleDegrees
        val translateY = (primary * config.translateYDp) + (extraLevels * config.translateYDp * 0.5f)
        val scrimAlpha = (primary * config.scrimMaxAlpha + extraLevels * 0.12f).coerceIn(0f, 0.78f)

        return TiltLayerTransform(
            scale = stackedScale,
            cornerRadiusDp = cornerRadius,
            rotationXDegrees = tilt,
            translateYDp = translateY,
            scrimAlpha = scrimAlpha,
            progress = primary,
        )
    }
}
