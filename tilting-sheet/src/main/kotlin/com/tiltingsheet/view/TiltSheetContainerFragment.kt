package com.tiltingsheet.view

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.tiltingsheet.TiltSheetConfig
import com.tiltingsheet.TiltSheetPresets

/**
 * Drop-in container `BottomSheetDialogFragment` that wraps any child [Fragment] with:
 * - Rounded top corners
 * - Optional drag handle pill
 * - Optional circular close button
 * - Automatic parent scaling/tilting & nested sheet stacking
 * - Configurable `minHeightFraction` (0.45) / `maxHeightFraction` (0.75) / `isDraggable`
 */
class TiltSheetContainerFragment : TiltBottomSheetDialogFragment() {

    private var childFragment: Fragment? = null
    private var customConfig: TiltSheetConfig = TiltSheetPresets.RecessedSheet

    override val tiltConfig: TiltSheetConfig
        get() = customConfig

    override val isSheetDraggable: Boolean
        get() = arguments?.getBoolean(ARG_DRAGGABLE, true) ?: true

    override val minHeightFraction: Float
        get() = arguments?.getFloat(ARG_MIN_HEIGHT, 0.45f) ?: 0.45f

    override val maxHeightFraction: Float
        get() = arguments?.getFloat(ARG_MAX_HEIGHT, 0.75f) ?: 0.75f

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val cornerPx = customConfig.sheetCornerRadiusDp * density

        val root = FrameLayout(ctx).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1A1A1E"))
                cornerRadii = floatArrayOf(cornerPx, cornerPx, cornerPx, cornerPx, 0f, 0f, 0f, 0f)
            }
        }

        val column = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        if (arguments?.getBoolean(ARG_SHOW_GRABBER, true) != false) {
            val grabberWrap = FrameLayout(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (22 * density).toInt(),
                )
            }
            val pill = View(ctx).apply {
                background = GradientDrawable().apply {
                    setColor(0x66FFFFFF)
                    cornerRadius = 2 * density
                }
                layoutParams = FrameLayout.LayoutParams(
                    (40 * density).toInt(),
                    (4 * density).toInt(),
                    Gravity.CENTER,
                )
            }
            grabberWrap.addView(pill)
            column.addView(grabberWrap)
        }

        val fragmentHost = FrameLayout(ctx).apply {
            id = View.generateViewId()
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            tag = TAG_HOST_FRAME
        }
        column.addView(fragmentHost)
        root.addView(column)

        if (arguments?.getBoolean(ARG_SHOW_CLOSE, true) != false) {
            val closeSize = (32 * density).toInt()
            val closeBtn = TextView(ctx).apply {
                text = "×"
                textSize = 18f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                contentDescription = "Close sheet"
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0x29FFFFFF)
                }
                layoutParams = FrameLayout.LayoutParams(closeSize, closeSize, Gravity.TOP or Gravity.END).apply {
                    topMargin = (14 * density).toInt()
                    marginEnd = (16 * density).toInt()
                }
                setOnClickListener { dismiss() }
            }
            root.addView(closeBtn)
        }

        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = view.findViewWithTag<FrameLayout>(TAG_HOST_FRAME) ?: return
        val fragment = childFragment
        if (fragment != null && childFragmentManager.findFragmentByTag(TAG_INNER_FRAGMENT) == null) {
            childFragmentManager.beginTransaction()
                .replace(host.id, fragment, TAG_INNER_FRAGMENT)
                .commitNowAllowingStateLoss()
        }
    }

    companion object {
        private const val ARG_MIN_HEIGHT = "arg_min_height"
        private const val ARG_MAX_HEIGHT = "arg_max_height"
        private const val ARG_DRAGGABLE = "arg_draggable"
        private const val ARG_SHOW_GRABBER = "arg_show_grabber"
        private const val ARG_SHOW_CLOSE = "arg_show_close"
        private const val TAG_HOST_FRAME = "tiltsheet_host_frame"
        private const val TAG_INNER_FRAGMENT = "tiltsheet_inner_fragment"

        fun newInstance(
            contentFragment: Fragment,
            config: TiltSheetConfig = TiltSheetPresets.RecessedSheet,
            minHeightFraction: Float = 0.45f,
            maxHeightFraction: Float = 0.75f,
            isDraggable: Boolean = true,
            showGrabber: Boolean = true,
            showCloseButton: Boolean = true,
        ): TiltSheetContainerFragment {
            return TiltSheetContainerFragment().apply {
                childFragment = contentFragment
                customConfig = config
                arguments = Bundle().apply {
                    putFloat(ARG_MIN_HEIGHT, minHeightFraction)
                    putFloat(ARG_MAX_HEIGHT, maxHeightFraction)
                    putBoolean(ARG_DRAGGABLE, isDraggable)
                    putBoolean(ARG_SHOW_GRABBER, showGrabber)
                    putBoolean(ARG_SHOW_CLOSE, showCloseButton)
                }
            }
        }
    }
}
