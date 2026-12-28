package com.tiltingsheet.view

/**
 * Cooperative host contract implemented by screens and parent bottom sheets that should
 * scale and tilt backwards when a child modal sheet opens above them.
 */
interface TiltableHost {
    /**
     * Immediately applies a scale factor (typically in `[targetScale, 1.0f]`) during drag.
     * Implementations should ignore calls while an animated transition is in flight.
     */
    fun onSheetScaleImmediate(scale: Float)

    /**
     * Smoothly animates to [targetScale] (e.g. `0.92f` when a sheet opens, `1.0f` when it closes).
     */
    fun animateSheetScale(targetScale: Float)
}
