package com.tiltingsheet.compose

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import android.view.HapticFeedbackConstants
import com.tiltingsheet.TiltSheetConfig
import com.tiltingsheet.TiltSheetMath
import com.tiltingsheet.TiltSheetPresets
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Smooth ease-in-out curve matching Android's AccelerateDecelerateInterpolator.
 */
private val SheetEaseInOut = CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)

/**
 * Imperative state holder for a single [TiltSheet].
 */
@Stable
class TiltSheetState(initialVisible: Boolean = false) {
    var isVisible by mutableStateOf(initialVisible)
        private set

    var progress by mutableFloatStateOf(if (initialVisible) 1f else 0f)
        internal set

    fun show() {
        isVisible = true
    }

    fun hide() {
        isVisible = false
    }

    fun toggle() {
        isVisible = !isVisible
    }
}

@Composable
fun rememberTiltSheetState(initialVisible: Boolean = false): TiltSheetState {
    return remember { TiltSheetState(initialVisible) }
}

internal class TiltSheetPortalEntry(
    val id: Int,
    val config: TiltSheetConfig,
    val content: @Composable () -> Unit,
) {
    var progress by mutableFloatStateOf(0f)
    var isDismissable by mutableStateOf(true)
    var onBackDismiss: (() -> Unit)? = null
}

/**
 * Coordinates the root screen and any number of nested [TiltSheet] overlays.
 * Exposed via [LocalTiltSheetController].
 */
@Stable
class TiltSheetController internal constructor(
    internal val defaultConfig: TiltSheetConfig,
) {
    private var nextId = 1
    internal val entries = mutableStateListOf<TiltSheetPortalEntry>()

    fun allocateId(): Int = nextId++

    /** Total fractional progress of all sheets sitting above [id] (or all sheets if `id == -1`). */
    fun totalDepthAbove(id: Int): Float {
        if (id == -1) {
            var sum = 0f
            for (i in entries.indices) {
                sum += entries[i].progress
            }
            return sum
        }
        val idx = entries.indexOfFirst { it.id == id }
        if (idx < 0 || idx == entries.lastIndex) return 0f
        var sum = 0f
        for (i in idx + 1 until entries.size) {
            sum += entries[i].progress
        }
        return sum
    }

    fun topmostEntryId(): Int? = entries.lastOrNull()?.id

    fun activeSheetCount(): Int = entries.count { it.progress > 0.001f }

    internal fun registerOrUpdate(
        id: Int,
        config: TiltSheetConfig,
        dismissOnBack: Boolean,
        onBack: () -> Unit,
        content: @Composable () -> Unit,
    ): TiltSheetPortalEntry {
        val existing = entries.firstOrNull { it.id == id }
        if (existing != null) {
            existing.isDismissable = dismissOnBack
            existing.onBackDismiss = onBack
            return existing
        }
        val created = TiltSheetPortalEntry(id = id, config = config, content = content).apply {
            isDismissable = dismissOnBack
            onBackDismiss = onBack
        }
        entries.add(created)
        return created
    }

    internal fun remove(id: Int) {
        entries.removeAll { it.id == id }
    }
}

val LocalTiltSheetController = compositionLocalOf<TiltSheetController> {
    error("No TiltSheetController found. Wrap your root screen inside TiltSheetHost { ... }.")
}

/**
 * Root wrapper that enables the receding and 3D tilting depth effect for
 * any [TiltSheet] declared anywhere inside [content] — including nested sheets inside sheets.
 */
@Composable
fun TiltSheetHost(
    modifier: Modifier = Modifier,
    config: TiltSheetConfig = TiltSheetPresets.RecessedSheet,
    content: @Composable BoxScope.() -> Unit,
) {
    val controller = remember { TiltSheetController(config) }
    val updatedConfig by rememberUpdatedState(config)
    val density = LocalDensity.current

    // Keep controller default config synced when user switches presets live.
    val rootDepth = controller.totalDepthAbove(-1)
    val rootTransform = TiltSheetMath.computeTransform(
        depthAbove = rootDepth,
        config = updatedConfig,
        isRootScreen = true,
    )

    CompositionLocalProvider(
        LocalTiltSheetController provides controller,
        LocalTiltSheetConfig provides updatedConfig,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(updatedConfig.backdropColorArgb)),
        ) {
            // Root screen layer: scales down, rounds corners, and optionally tilts backwards in 3D.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = rootTransform.scale
                        scaleY = rootTransform.scale
                        rotationX = rootTransform.rotationXDegrees
                        translationY = rootTransform.translateYDp * density.density
                        transformOrigin = TransformOrigin(0.5f, updatedConfig.pivotYFraction)
                        cameraDistance = updatedConfig.cameraDistanceMultiplier * density.density
                        shape = RoundedCornerShape(rootTransform.cornerRadiusDp.dp)
                        clip = rootTransform.cornerRadiusDp > 0.1f
                    },
                content = content,
            )

            // Portal overlay layers for every mounted sheet in stacking order.
            for (index in controller.entries.indices) {
                val entry = controller.entries[index]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(10f + index),
                ) {
                    entry.content()
                }
            }
        }
    }
}

internal val LocalTiltSheetConfig = compositionLocalOf { TiltSheetPresets.RecessedSheet }

/**
 * Convenience overload driven by [TiltSheetState].
 */
@Composable
fun TiltSheet(
    state: TiltSheetState,
    config: TiltSheetConfig = LocalTiltSheetConfig.current,
    sheetBackgroundColor: Color = Color(0xFF1A1A1E),
    scrimColor: Color = Color.Black,
    showDragHandle: Boolean = true,
    showCloseButton: Boolean = true,
    dragHandleColor: Color = Color(0x66FFFFFF),
    closeButtonContainerColor: Color = Color(0x29FFFFFF),
    closeIconTint: Color = Color.White,
    isDraggable: Boolean = true,
    dismissOnScrimClick: Boolean = true,
    dismissOnBackPress: Boolean = true,
    minHeightFraction: Float = config.minHeightFraction,
    maxHeightFraction: Float = config.maxHeightFraction,
    onDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TiltSheet(
        visible = state.isVisible,
        onDismissRequest = {
            state.hide()
            onDismiss?.invoke()
        },
        config = config,
        sheetBackgroundColor = sheetBackgroundColor,
        scrimColor = scrimColor,
        showDragHandle = showDragHandle,
        showCloseButton = showCloseButton,
        dragHandleColor = dragHandleColor,
        closeButtonContainerColor = closeButtonContainerColor,
        closeIconTint = closeIconTint,
        isDraggable = isDraggable,
        dismissOnScrimClick = dismissOnScrimClick,
        dismissOnBackPress = dismissOnBackPress,
        minHeightFraction = minHeightFraction,
        maxHeightFraction = maxHeightFraction,
        onProgressChanged = { state.progress = it },
        content = content,
    )
}

/**
 * A draggable modal bottom sheet that automatically registers itself with the enclosing
 * [TiltSheetHost], scales/tilts the screen (or parent sheet!) behind it, supports nested
 * stacking, fires haptic feedback at the downward drag detent, and restores cleanly on dismiss.
 */
@Composable
fun TiltSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    config: TiltSheetConfig = LocalTiltSheetConfig.current,
    sheetBackgroundColor: Color = Color(0xFF1A1A1E),
    scrimColor: Color = Color.Black,
    showDragHandle: Boolean = true,
    showCloseButton: Boolean = true,
    dragHandleColor: Color = Color(0x66FFFFFF),
    closeButtonContainerColor: Color = Color(0x29FFFFFF),
    closeIconTint: Color = Color.White,
    isDraggable: Boolean = true,
    dismissOnScrimClick: Boolean = true,
    dismissOnBackPress: Boolean = true,
    minHeightFraction: Float = config.minHeightFraction,
    maxHeightFraction: Float = config.maxHeightFraction,
    onProgressChanged: ((Float) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val controller = LocalTiltSheetController.current
    val sheetId = remember { controller.allocateId() }
    val latestOnDismiss by rememberUpdatedState(onDismissRequest)
    val latestOnProgress by rememberUpdatedState(onProgressChanged)
    val latestContent by rememberUpdatedState(content)
    val latestConfig by rememberUpdatedState(config)
    val latestVisible by rememberUpdatedState(visible)

    var mounted by remember { mutableStateOf(visible) }

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
        }
    }

    if (mounted) {
        DisposableEffect(sheetId) {
            controller.registerOrUpdate(
                id = sheetId,
                config = latestConfig,
                dismissOnBack = dismissOnBackPress,
                onBack = { latestOnDismiss() },
            ) {
                TiltSheetOverlayContent(
                    sheetId = sheetId,
                    visible = latestVisible,
                    controller = controller,
                    config = latestConfig,
                    sheetBackgroundColor = sheetBackgroundColor,
                    scrimColor = scrimColor,
                    showDragHandle = showDragHandle,
                    showCloseButton = showCloseButton,
                    dragHandleColor = dragHandleColor,
                    closeButtonContainerColor = closeButtonContainerColor,
                    closeIconTint = closeIconTint,
                    isDraggable = isDraggable,
                    dismissOnScrimClick = dismissOnScrimClick,
                    dismissOnBackPress = dismissOnBackPress,
                    minHeightFraction = minHeightFraction,
                    maxHeightFraction = maxHeightFraction,
                    onProgressChanged = { p -> latestOnProgress?.invoke(p) },
                    onDismissRequest = { latestOnDismiss() },
                    onExitComplete = {
                        mounted = false
                        controller.remove(sheetId)
                    },
                    content = { latestContent(this) },
                )
            }
            onDispose {
                controller.remove(sheetId)
            }
        }
    }
}

@Composable
private fun TiltSheetOverlayContent(
    sheetId: Int,
    visible: Boolean,
    controller: TiltSheetController,
    config: TiltSheetConfig,
    sheetBackgroundColor: Color,
    scrimColor: Color,
    showDragHandle: Boolean,
    showCloseButton: Boolean,
    dragHandleColor: Color,
    closeButtonContainerColor: Color,
    closeIconTint: Color,
    isDraggable: Boolean,
    dismissOnScrimClick: Boolean,
    dismissOnBackPress: Boolean,
    minHeightFraction: Float,
    maxHeightFraction: Float,
    onProgressChanged: (Float) -> Unit,
    onDismissRequest: () -> Unit,
    onExitComplete: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val view = LocalView.current
    val progressAnim = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(1f) }
    var lastSlideOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val entry = controller.entries.firstOrNull { it.id == sheetId }
    val currentProgress = progressAnim.value

    // Keep controller stack entry synced every frame.
    LaunchedEffect(currentProgress) {
        entry?.progress = currentProgress
        onProgressChanged(currentProgress)
    }

    // Drive open / close transitions with configurable duration and start delay.
    LaunchedEffect(visible) {
        if (visible) {
            lastSlideOffset = 0f
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = config.animationDurationMs.toInt(),
                    delayMillis = config.animationDelayMs.toInt(),
                    easing = SheetEaseInOut,
                ),
            )
        } else {
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = config.animationDurationMs.toInt(),
                    delayMillis = config.animationDelayMs.toInt(),
                    easing = SheetEaseInOut,
                ),
            )
            entry?.progress = 0f
            onProgressChanged(0f)
            onExitComplete()
        }
    }

    val isTopmost = controller.topmostEntryId() == sheetId
    BackHandler(enabled = visible && dismissOnBackPress && isTopmost) {
        onDismissRequest()
    }

    // If another sheet opens above THIS sheet, scale & tilt this sheet backwards too!
    val depthAbove = controller.totalDepthAbove(sheetId)
    val nestedTransform = TiltSheetMath.computeTransform(
        depthAbove = depthAbove,
        config = config,
        isRootScreen = false,
    )

    val applyDragDelta: (Float) -> Unit = { deltaY ->
        if (isDraggable && sheetHeightPx > 1f) {
            val newProgress = (progressAnim.value - (deltaY / sheetHeightPx)).coerceIn(0f, 1f)
            val slideOffset = newProgress - 1f // maps [0,1] -> [-1,0]
            if (config.enableHaptics &&
                TiltSheetMath.shouldTriggerHaptic(
                    previousSlideOffset = lastSlideOffset,
                    currentSlideOffset = slideOffset,
                    threshold = config.hapticThreshold,
                )
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
            lastSlideOffset = slideOffset
            entry?.progress = newProgress
            onProgressChanged(newProgress)
            scope.launch { progressAnim.snapTo(newProgress) }
        }
    }

    val settleAfterDrag: (Float) -> Unit = { velocityY ->
        val shouldDismiss = progressAnim.value < 0.5f || velocityY > 1100f
        if (shouldDismiss) {
            onDismissRequest()
        } else {
            lastSlideOffset = 0f
            scope.launch {
                progressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = (config.animationDurationMs * 0.7f).toInt().coerceAtLeast(150),
                        easing = SheetEaseInOut,
                    ),
                )
            }
        }
    }

    val draggableState = rememberDraggableState { deltaY ->
        applyDragDelta(deltaY)
    }

    val latestApplyDrag by rememberUpdatedState(applyDragDelta)
    val latestSettle by rememberUpdatedState(settleAfterDrag)

    val nestedScrollConnection = remember(isDraggable) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!isDraggable) return Offset.Zero
                // If sheet is already partially dragged down, pulling back up restores it first.
                return if (available.y < 0f && progressAnim.value < 0.999f) {
                    latestApplyDrag(available.y)
                    Offset(0f, available.y)
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!isDraggable || source != NestedScrollSource.UserInput) return Offset.Zero
                return if (available.y > 0f) {
                    latestApplyDrag(available.y)
                    Offset(0f, available.y)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!isDraggable || progressAnim.value >= 0.999f) return Velocity.Zero
                latestSettle(available.y)
                return available
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val minSheetHeight = viewportHeight * minHeightFraction
        val maxSheetHeight = viewportHeight * maxHeightFraction

        // Scrim overlay tied synchronously to sheet progress.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor.copy(alpha = config.scrimMaxAlpha * currentProgress))
                .then(
                    if (dismissOnScrimClick && visible && isTopmost) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismissRequest,
                        )
                    } else {
                        Modifier
                    },
                ),
        )

        // Sliding sheet surface.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .offset {
                    val hiddenOffset = sheetHeightPx.roundToInt()
                    IntOffset(0, ((1f - currentProgress) * hiddenOffset).roundToInt())
                }
                .graphicsLayer {
                    scaleX = nestedTransform.scale
                    scaleY = nestedTransform.scale
                    rotationX = nestedTransform.rotationXDegrees
                    translationY = nestedTransform.translateYDp * density.density
                    transformOrigin = TransformOrigin(0.5f, config.pivotYFraction)
                    cameraDistance = config.cameraDistanceMultiplier * density.density
                    shape = RoundedCornerShape(
                        topStart = config.sheetCornerRadiusDp.dp,
                        topEnd = config.sheetCornerRadiusDp.dp,
                        bottomStart = if (depthAbove > 0.01f) nestedTransform.cornerRadiusDp.dp else 0.dp,
                        bottomEnd = if (depthAbove > 0.01f) nestedTransform.cornerRadiusDp.dp else 0.dp,
                    )
                    clip = true
                }
                .onSizeChanged { size ->
                    if (size.height > 0) {
                        sheetHeightPx = size.height.toFloat()
                    }
                }
                .heightIn(min = minSheetHeight, max = maxSheetHeight)
                .background(sheetBackgroundColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}, // absorb clicks so scrim doesn't trigger through sheet body
                )
                .nestedScroll(nestedScrollConnection)
                .draggable(
                    enabled = isDraggable,
                    orientation = Orientation.Vertical,
                    state = draggableState,
                    onDragStarted = { isDragging = true },
                    onDragStopped = { velocity ->
                        isDragging = false
                        settleAfterDrag(velocity)
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                if (showDragHandle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Spacer(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(dragHandleColor),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                content()
            }

            if (showCloseButton) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 16.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(closeButtonContainerColor)
                        .semantics { contentDescription = "Close sheet" }
                        .clickable(role = Role.Button, onClick = onDismissRequest),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyph(tint = closeIconTint, size = 12.dp)
                }
            }

            // Optional nested scrim drawn over this sheet if another sheet opened above it.
            if (depthAbove > 0.001f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(scrimColor.copy(alpha = (nestedTransform.scrimAlpha * 0.7f).coerceIn(0f, 0.55f))),
                )
            }
        }
    }
}

@Composable
private fun CloseGlyph(tint: Color, size: Dp) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
        val stroke = 2.dp.toPx()
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(this.size.width, this.size.height),
            strokeWidth = stroke,
            cap = cap,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(this.size.width, 0f),
            end = androidx.compose.ui.geometry.Offset(0f, this.size.height),
            strokeWidth = stroke,
            cap = cap,
        )
    }
}
