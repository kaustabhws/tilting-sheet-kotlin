package com.tiltingsheet.view

import android.app.Dialog
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.view.WindowCompat
import androidx.fragment.app.Fragment
import com.google.android.material.R as MaterialR
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.tiltingsheet.TiltSheetConfig
import com.tiltingsheet.TiltSheetMath
import com.tiltingsheet.TiltSheetPresets

/**
 * Drop-in `BottomSheetDialogFragment` base class implementing cooperative
 * parent-scaling and tilting for classic Android View & Fragment apps.
 *
 * Automatically:
 * 1. Finds the nearest visible [TiltableHost] behind this sheet (either a host screen
 *    Fragment OR another open [TiltBottomSheetDialogFragment] for recursive nesting).
 * 2. Animates the parent to [TiltSheetConfig.targetScale] on open and `1.0f` on close/destroy.
 * 3. Tracks drag gestures frame-by-frame and fires a haptic tick when dragging past `hapticThreshold`.
 * 4. Falls back to window dim + API 31+ blur when [TiltSheetConfig.useFallbackOnly] is true.
 */
abstract class TiltBottomSheetDialogFragment : BottomSheetDialogFragment(), TiltableHost {

    protected open val tiltConfig: TiltSheetConfig = TiltSheetPresets.RecessedSheet
    protected open val isSheetDraggable: Boolean = true
    protected open val minHeightFraction: Float = 0.45f
    protected open val maxHeightFraction: Float = 0.85f

    private val selfAnimator by lazy { TiltSheetAnimator(tiltConfig, isNestedSheet = true) }
    private var lastSlideOffset: Float = 0f

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return object : BottomSheetDialog(requireContext(), theme) {
            override fun onAttachedToWindow() {
                super.onAttachedToWindow()
                window?.let { WindowCompat.setDecorFitsSystemWindows(it, false) }
                findViewById<View>(MaterialR.id.container)?.fitsSystemWindows = false
                findViewById<View>(MaterialR.id.coordinator)?.fitsSystemWindows = false
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sheetView = dialog?.findViewById<FrameLayout>(MaterialR.id.design_bottom_sheet)
        if (sheetView != null) {
            selfAnimator.attach(sheetView, savedInstanceState)
            val screenHeight = resources.displayMetrics.heightPixels
            sheetView.minimumHeight = (screenHeight * minHeightFraction).toInt()
            val behavior = BottomSheetBehavior.from(sheetView)
            behavior.isDraggable = isSheetDraggable
            behavior.skipCollapsed = true
            behavior.maxHeight = (screenHeight * maxHeightFraction).toInt()
            behavior.state = BottomSheetBehavior.STATE_EXPANDED

            if (tiltConfig.useFallbackOnly) {
                dialog?.window?.let { applyWindowDimAndBlur(it, tiltConfig) }
            } else {
                behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
                    override fun onStateChanged(bottomSheet: View, newState: Int) {
                        if (newState == BottomSheetBehavior.STATE_HIDDEN) {
                            findParentTiltHost()?.animateSheetScale(1f)
                        }
                    }

                    override fun onSlide(bottomSheet: View, slideOffset: Float) {
                        val scale = TiltSheetMath.slideOffsetToScale(slideOffset, tiltConfig.targetScale)
                        findParentTiltHost()?.onSheetScaleImmediate(scale)
                        if (tiltConfig.enableHaptics &&
                            TiltSheetMath.shouldTriggerHaptic(
                                lastSlideOffset,
                                slideOffset,
                                tiltConfig.hapticThreshold,
                            )
                        ) {
                            bottomSheet.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        }
                        lastSlideOffset = slideOffset
                    }
                })
                findParentTiltHost()?.animateSheetScale(tiltConfig.targetScale)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selfAnimator.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (!tiltConfig.useFallbackOnly) {
            findParentTiltHost()?.animateSheetScale(1f)
        }
        selfAnimator.detach()
    }

    override fun onSheetScaleImmediate(scale: Float) {
        selfAnimator.onSheetScaleImmediate(scale)
    }

    override fun animateSheetScale(targetScale: Float) {
        selfAnimator.animateSheetScale(targetScale)
    }

    /**
     * Walks backwards through `parentFragmentManager.fragments` before this sheet to find
     * the nearest added & visible/resumed [TiltableHost], falling back to `parentFragment`.
     */
    protected open fun findParentTiltHost(): TiltableHost? {
        val fragments = parentFragmentManager.fragments
        val myIndex = fragments.indexOf(this)
        val searchRange = if (myIndex >= 0) fragments.subList(0, myIndex) else fragments
        for (i in searchRange.lastIndex downTo 0) {
            val candidate = searchRange[i]
            if (candidate !== this &&
                candidate is TiltableHost &&
                candidate.isAdded &&
                (candidate.isResumed || candidate.isVisible)
            ) {
                return candidate
            }
        }
        val parent = parentFragment
        if (parent is TiltableHost && parent.isVisible) {
            return parent
        }
        val activity = activity
        if (activity is TiltableHost) {
            return activity
        }
        return null
    }

    private fun applyWindowDimAndBlur(window: Window, config: TiltSheetConfig) {
        runCatching {
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.attributes = window.attributes.apply {
                dimAmount = config.fallbackDimAmount
                if (config.enableFallbackBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.setBackgroundBlurRadius(config.fallbackBlurRadiusPx)
                    blurBehindRadius = config.fallbackBlurRadiusPx
                }
            }
        }
    }
}
