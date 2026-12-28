package com.tiltingsheet

/**
 * Configuration for the depth-scaling and 3D tilting bottom sheet transition.
 *
 * Every visual, timing, gesture, haptic, and sheet-sizing property can be customized
 * directly or via [TiltSheetPresets.custom].
 */
data class TiltSheetConfig(
    /** Uniform scale applied to the host screen (or parent sheet) when a sheet is open. Range (0.5, 1.0]. */
    val targetScale: Float = 0.92f,
    /** Corner radius (dp) of the host screen when resting (no sheet open). */
    val restingCornerRadiusDp: Float = 0f,
    /** Corner radius (dp) of the host screen when fully scaled back. */
    val openCornerRadiusDp: Float = 32f,
    /** Optional 3D rotation around the X axis in degrees (positive tilts the top edge away). */
    val tiltAngleDegrees: Float = 0f,
    /** Additional scale multiplier applied per nested sheet level stacked above a layer. */
    val nestedStackScaleStep: Float = 0.95f,
    /** Vertical pivot fraction for scale & 3D tilt (0.0 = top, 0.5 = center, 1.0 = bottom). */
    val pivotYFraction: Float = 0.5f,
    /** Camera distance multiplier (scaled by display density) when [tiltAngleDegrees] != 0f. */
    val cameraDistanceMultiplier: Float = 14f,
    /** Optional downward vertical shift (dp) when open so the top rounded edge stays framed. */
    val translateYDp: Float = 0f,
    /** ARGB background color revealed behind the scaled/tilted host screen. */
    val backdropColorArgb: Long = 0xFF2C2C2E,
    /** Maximum dark scrim opacity drawn over the background content while a sheet is open. */
    val scrimMaxAlpha: Float = 0.34f,
    /** Duration (ms) for open and close transitions. */
    val animationDurationMs: Long = 350L,
    /** Optional start delay (ms) before open/close transitions begin. */
    val animationDelayMs: Long = 0L,
    /** Downward slide progress threshold in [-1, 0] at which haptic feedback fires once. */
    val hapticThreshold: Float = -0.5f,
    /** Enables haptic feedback when crossing [hapticThreshold] while dragging down. */
    val enableHaptics: Boolean = true,
    /** Enables Android 12+ (API 31+) window blur behind View-based sheets in fallback mode. */
    val enableFallbackBlur: Boolean = true,
    /** Fallback window dim amount when scaling is disabled. */
    val fallbackDimAmount: Float = 0.8f,
    /** Fallback blur radius in pixels on API 31+. */
    val fallbackBlurRadiusPx: Int = 30,
    /** If true, disables scale/tilt/corner transforms and uses dim (+ optional blur) fallback instead. */
    val useFallbackOnly: Boolean = false,
    /** Default corner radius (dp) for the sliding sheet surface itself. */
    val sheetCornerRadiusDp: Float = 28f,
    /** Default sheet minimum height as a fraction of viewport height. */
    val minHeightFraction: Float = 0.45f,
    /** Default sheet maximum height as a fraction of viewport height. */
    val maxHeightFraction: Float = 0.85f,
) {
    init {
        require(targetScale in 0.5f..1.0f) { "targetScale must be in 0.5..1.0, was $targetScale" }
        require(openCornerRadiusDp >= 0f) { "openCornerRadiusDp must be >= 0" }
        require(restingCornerRadiusDp >= 0f) { "restingCornerRadiusDp must be >= 0" }
        require(pivotYFraction in 0f..1f) { "pivotYFraction must be in 0..1" }
        require(nestedStackScaleStep in 0.5f..1.0f) { "nestedStackScaleStep must be in 0.5..1.0" }
        require(cameraDistanceMultiplier > 0f) { "cameraDistanceMultiplier must be > 0" }
        require(scrimMaxAlpha in 0f..1f) { "scrimMaxAlpha must be in 0..1" }
        require(animationDurationMs >= 0L) { "animationDurationMs must be >= 0" }
        require(animationDelayMs >= 0L) { "animationDelayMs must be >= 0" }
        require(hapticThreshold in -1f..0f) { "hapticThreshold must be in -1..0" }
        require(fallbackDimAmount in 0f..1f) { "fallbackDimAmount must be in 0..1" }
        require(fallbackBlurRadiusPx >= 0) { "fallbackBlurRadiusPx must be >= 0" }
        require(sheetCornerRadiusDp >= 0f) { "sheetCornerRadiusDp must be >= 0" }
        require(minHeightFraction in 0.1f..1f) { "minHeightFraction must be in 0.1..1.0" }
        require(maxHeightFraction in minHeightFraction..1f) {
            "maxHeightFraction ($maxHeightFraction) must be in $minHeightFraction..1.0"
        }
    }
}

/**
 * Curated, brand-neutral presets plus the [custom] builder for full control over every parameter.
 */
object TiltSheetPresets {
    /** Crisp flat recession: uniform 0.92 scale, 32dp rounded corners, 350ms, #2C2C2E backdrop. */
    val RecessedSheet = TiltSheetConfig(
        targetScale = 0.92f,
        restingCornerRadiusDp = 0f,
        openCornerRadiusDp = 32f,
        tiltAngleDegrees = 0f,
        translateYDp = 0f,
        backdropColorArgb = 0xFF2C2C2E,
        scrimMaxAlpha = 0.34f,
        animationDurationMs = 350L,
        animationDelayMs = 0L,
        hapticThreshold = -0.5f,
        pivotYFraction = 0.5f,
    )

    /** 3D backward tilt anchored near the bottom with subtle downward framing shift. */
    val PerspectiveTilt = TiltSheetConfig(
        targetScale = 0.90f,
        restingCornerRadiusDp = 0f,
        openCornerRadiusDp = 32f,
        tiltAngleDegrees = 6.5f,
        translateYDp = 16f,
        backdropColorArgb = 0xFF141416,
        scrimMaxAlpha = 0.42f,
        animationDurationMs = 360L,
        animationDelayMs = 0L,
        hapticThreshold = -0.5f,
        pivotYFraction = 0.85f,
        cameraDistanceMultiplier = 16f,
    )

    /** Gentle card lift suited for lightweight filters, sorting menus, and quick pickers. */
    val SubtleCard = TiltSheetConfig(
        targetScale = 0.95f,
        restingCornerRadiusDp = 0f,
        openCornerRadiusDp = 24f,
        tiltAngleDegrees = 2.5f,
        translateYDp = 8f,
        backdropColorArgb = 0xFF1C1C1E,
        scrimMaxAlpha = 0.28f,
        animationDurationMs = 300L,
        animationDelayMs = 0L,
        pivotYFraction = 0.75f,
    )

    /** Dramatic depth recession for full-height and multi-level stacked detail flows. */
    val DeepStack = TiltSheetConfig(
        targetScale = 0.88f,
        restingCornerRadiusDp = 0f,
        openCornerRadiusDp = 36f,
        tiltAngleDegrees = 9f,
        translateYDp = 22f,
        backdropColorArgb = 0xFF0E0E10,
        scrimMaxAlpha = 0.50f,
        animationDurationMs = 400L,
        animationDelayMs = 0L,
        pivotYFraction = 0.90f,
        cameraDistanceMultiplier = 15f,
    )

    /** Accessibility / reduced-motion fallback using dim scrim (and API 31+ blur in View mode). */
    val DimFallback = TiltSheetConfig(
        targetScale = 1.0f,
        openCornerRadiusDp = 0f,
        tiltAngleDegrees = 0f,
        useFallbackOnly = true,
        scrimMaxAlpha = 0.65f,
        animationDurationMs = 350L,
        animationDelayMs = 0L,
        fallbackDimAmount = 0.8f,
        fallbackBlurRadiusPx = 30,
        enableFallbackBlur = true,
    )

    /** Baseline configuration for the `Custom` preset. Use [custom] to override any field. */
    val Custom = TiltSheetConfig()

    /**
     * Creates a fully customized [TiltSheetConfig] starting from [base] (defaults to [Custom]).
     */
    fun custom(
        base: TiltSheetConfig = Custom,
        targetScale: Float = base.targetScale,
        restingCornerRadiusDp: Float = base.restingCornerRadiusDp,
        openCornerRadiusDp: Float = base.openCornerRadiusDp,
        tiltAngleDegrees: Float = base.tiltAngleDegrees,
        nestedStackScaleStep: Float = base.nestedStackScaleStep,
        pivotYFraction: Float = base.pivotYFraction,
        cameraDistanceMultiplier: Float = base.cameraDistanceMultiplier,
        translateYDp: Float = base.translateYDp,
        backdropColorArgb: Long = base.backdropColorArgb,
        scrimMaxAlpha: Float = base.scrimMaxAlpha,
        animationDurationMs: Long = base.animationDurationMs,
        animationDelayMs: Long = base.animationDelayMs,
        hapticThreshold: Float = base.hapticThreshold,
        enableHaptics: Boolean = base.enableHaptics,
        enableFallbackBlur: Boolean = base.enableFallbackBlur,
        fallbackDimAmount: Float = base.fallbackDimAmount,
        fallbackBlurRadiusPx: Int = base.fallbackBlurRadiusPx,
        useFallbackOnly: Boolean = base.useFallbackOnly,
        sheetCornerRadiusDp: Float = base.sheetCornerRadiusDp,
        minHeightFraction: Float = base.minHeightFraction,
        maxHeightFraction: Float = base.maxHeightFraction,
    ): TiltSheetConfig = TiltSheetConfig(
        targetScale = targetScale,
        restingCornerRadiusDp = restingCornerRadiusDp,
        openCornerRadiusDp = openCornerRadiusDp,
        tiltAngleDegrees = tiltAngleDegrees,
        nestedStackScaleStep = nestedStackScaleStep,
        pivotYFraction = pivotYFraction,
        cameraDistanceMultiplier = cameraDistanceMultiplier,
        translateYDp = translateYDp,
        backdropColorArgb = backdropColorArgb,
        scrimMaxAlpha = scrimMaxAlpha,
        animationDurationMs = animationDurationMs,
        animationDelayMs = animationDelayMs,
        hapticThreshold = hapticThreshold,
        enableHaptics = enableHaptics,
        enableFallbackBlur = enableFallbackBlur,
        fallbackDimAmount = fallbackDimAmount,
        fallbackBlurRadiusPx = fallbackBlurRadiusPx,
        useFallbackOnly = useFallbackOnly,
        sheetCornerRadiusDp = sheetCornerRadiusDp,
        minHeightFraction = minHeightFraction,
        maxHeightFraction = maxHeightFraction,
    )
}
