package com.tiltingsheet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltSheetMathTest {

    @Test
    fun slideOffsetMapsToExpectedScaleRange() {
        assertEquals(1.0f, TiltSheetMath.slideOffsetToScale(-1.0f, 0.92f), 1e-4f)
        assertEquals(0.96f, TiltSheetMath.slideOffsetToScale(-0.5f, 0.92f), 1e-4f)
        assertEquals(0.92f, TiltSheetMath.slideOffsetToScale(0.0f, 0.92f), 1e-4f)
        assertEquals(0.92f, TiltSheetMath.slideOffsetToScale(0.6f, 0.92f), 1e-4f)
        assertEquals(1.0f, TiltSheetMath.slideOffsetToScale(-1.5f, 0.92f), 1e-4f)
    }

    @Test
    fun scaleMapsToCornerRadiusLinearly() {
        assertEquals(0f, TiltSheetMath.scaleToCornerRadiusDp(1.0f, 0.92f, 0f, 32f), 1e-3f)
        assertEquals(16f, TiltSheetMath.scaleToCornerRadiusDp(0.96f, 0.92f, 0f, 32f), 1e-3f)
        assertEquals(32f, TiltSheetMath.scaleToCornerRadiusDp(0.92f, 0.92f, 0f, 32f), 1e-3f)
    }

    @Test
    fun hapticTriggersOnlyWhenCrossingThresholdDownward() {
        assertTrue(TiltSheetMath.shouldTriggerHaptic(-0.45f, -0.52f, -0.5f))
        assertTrue(TiltSheetMath.shouldTriggerHaptic(-0.50f, -0.51f, -0.5f))
        assertFalse(TiltSheetMath.shouldTriggerHaptic(-0.52f, -0.60f, -0.5f))
        assertFalse(TiltSheetMath.shouldTriggerHaptic(-0.60f, -0.40f, -0.5f))
    }

    @Test
    fun computeTransformHandlesNestedStackingAndTilt() {
        val cfg = TiltSheetPresets.PerspectiveTilt
        val resting = TiltSheetMath.computeTransform(0f, cfg, isRootScreen = true)
        assertEquals(1.0f, resting.scale, 1e-4f)
        assertEquals(0f, resting.rotationXDegrees, 1e-4f)
        assertEquals(0f, resting.cornerRadiusDp, 1e-4f)

        val single = TiltSheetMath.computeTransform(1f, cfg, isRootScreen = true)
        assertEquals(cfg.targetScale, single.scale, 1e-4f)
        assertEquals(cfg.openCornerRadiusDp, single.cornerRadiusDp, 1e-4f)
        assertEquals(cfg.tiltAngleDegrees, single.rotationXDegrees, 1e-4f)

        val doubleStacked = TiltSheetMath.computeTransform(2f, cfg, isRootScreen = true)
        assertTrue(doubleStacked.scale < single.scale)
        assertTrue(doubleStacked.rotationXDegrees > single.rotationXDegrees)
        assertTrue(doubleStacked.scrimAlpha > single.scrimAlpha)
    }

    @Test
    fun fallbackModeDisablesScaleAndTilt() {
        val fallback = TiltSheetMath.computeTransform(1f, TiltSheetPresets.DimFallback)
        assertEquals(1.0f, fallback.scale, 1e-4f)
        assertEquals(0f, fallback.rotationXDegrees, 1e-4f)
        assertEquals(0f, fallback.cornerRadiusDp, 1e-4f)
        assertTrue(fallback.scrimAlpha > 0f)
    }

    @Test
    fun customPresetBuilderOverridesEveryFieldCleanly() {
        val cfg = TiltSheetPresets.custom(
            targetScale = 0.85f,
            openCornerRadiusDp = 40f,
            tiltAngleDegrees = 11f,
            animationDurationMs = 450L,
            animationDelayMs = 80L,
            translateYDp = 24f,
            scrimMaxAlpha = 0.55f,
            hapticThreshold = -0.4f,
            enableHaptics = false,
            minHeightFraction = 0.35f,
            maxHeightFraction = 0.90f,
        )
        assertEquals(0.85f, cfg.targetScale, 1e-4f)
        assertEquals(40f, cfg.openCornerRadiusDp, 1e-4f)
        assertEquals(11f, cfg.tiltAngleDegrees, 1e-4f)
        assertEquals(450L, cfg.animationDurationMs)
        assertEquals(80L, cfg.animationDelayMs)
        assertEquals(24f, cfg.translateYDp, 1e-4f)
        assertEquals(0.55f, cfg.scrimMaxAlpha, 1e-4f)
        assertEquals(-0.4f, cfg.hapticThreshold, 1e-4f)
        assertFalse(cfg.enableHaptics)
        assertEquals(0.35f, cfg.minHeightFraction, 1e-4f)
        assertEquals(0.90f, cfg.maxHeightFraction, 1e-4f)

        // All 6 curated presets are accessible and valid
        assertEquals(0f, TiltSheetPresets.RecessedSheet.tiltAngleDegrees, 1e-4f)
        assertTrue(TiltSheetPresets.PerspectiveTilt.tiltAngleDegrees > 0f)
        assertTrue(TiltSheetPresets.SubtleCard.targetScale > TiltSheetPresets.DeepStack.targetScale)
        assertEquals(0L, TiltSheetPresets.Custom.animationDelayMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeAnimationDelayIsRejected() {
        TiltSheetPresets.custom(animationDelayMs = -10L)
    }
}
