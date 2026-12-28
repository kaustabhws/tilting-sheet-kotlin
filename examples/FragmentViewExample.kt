package com.example.myapp

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.tiltingsheet.TiltSheetPresets
import com.tiltingsheet.view.TiltBottomSheetDialogFragment
import com.tiltingsheet.view.TiltSheetAnimator
import com.tiltingsheet.view.TiltSheetContainerFragment
import com.tiltingsheet.view.TiltableHost

/**
 * Classic Android View / Fragment example (no Jetpack Compose required).
 *
 * Where things go:
 * 1. Your screen Fragment (or BaseFragment) implements TiltableHost and attaches TiltSheetAnimator.
 * 2. Any sheet shown via TiltSheetContainerFragment or TiltBottomSheetDialogFragment
 *    automatically finds the nearest visible TiltableHost behind it and scales/tilts it!
 */
class HomeFragment : Fragment(), TiltableHost {
    private val tiltAnimator = TiltSheetAnimator(TiltSheetPresets.RecessedSheet)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tiltAnimator.attach(view, savedInstanceState)
    }

    fun openOffersUsingWrapper(offersFragment: Fragment) {
        // Option A: Wrap any existing Fragment
        TiltSheetContainerFragment.newInstance(
            contentFragment = offersFragment,
            config = TiltSheetPresets.PerspectiveTilt,
            minHeightFraction = 0.45f,
            maxHeightFraction = 0.80f,
        ).show(parentFragmentManager, "offers_sheet")
    }

    fun openOffersUsingSubclass() {
        // Option B: Show your own subclass of TiltBottomSheetDialogFragment
        CustomOffersSheet().show(parentFragmentManager, "custom_offers")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        tiltAnimator.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        tiltAnimator.detach()
        super.onDestroyView()
    }

    override fun onSheetScaleImmediate(scale: Float) = tiltAnimator.onSheetScaleImmediate(scale)
    override fun animateSheetScale(targetScale: Float) = tiltAnimator.animateSheetScale(targetScale)
}

class CustomOffersSheet : TiltBottomSheetDialogFragment() {
    override val tiltConfig = TiltSheetPresets.custom(
        targetScale = 0.88f,
        tiltAngleDegrees = 7f,
        animationDurationMs = 380L,
        animationDelayMs = 40L,
    )
    override val minHeightFraction = 0.50f
    override val maxHeightFraction = 0.85f
}
