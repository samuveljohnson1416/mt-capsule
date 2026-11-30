package com.samuv.mtcapsule.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleDisplayState
import com.samuv.mtcapsule.model.CapsuleMode
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CollapsedStyle
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.DynamicCard
import com.samuv.mtcapsule.model.TransientEvent
import com.samuv.mtcapsule.ui.theme.MTCapsuleTheme
import com.samuv.mtcapsule.util.DisplayRefreshHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Manages the WindowManager TYPE_ACCESSIBILITY_OVERLAY hosting the Compose Dynamic Island.
 * Uses fixed per-state surface bounds with delayed shrink so 120 Hz spring animations run
 * strictly on GPU RenderThread without per-frame WindowManager relayouts.
 */
class CapsuleOverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rootContainer: FrameLayout? = null
    private var lifecycleOwner: CapsuleOverlayLifecycleOwner? = null
    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE
    private var lastW = Int.MIN_VALUE
    private var lastH = Int.MIN_VALUE
    private var lastFlags = Int.MIN_VALUE
    private var lastModeId = Int.MIN_VALUE
    private var lastVisible = true
    private var observerJob: Job? = null
    private var shrinkJob: Job? = null

    fun attach() {
        if (rootContainer != null) return

        detectCutoutMetrics()

        val owner = CapsuleOverlayLifecycleOwner().apply { onCreate() }
        lifecycleOwner = owner

        val container = object : FrameLayout(context) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (ev.action == MotionEvent.ACTION_OUTSIDE &&
                    CapsuleHub.displayState.value == CapsuleDisplayState.EXPANDED
                ) {
                    CapsuleHub.collapse()
                    return true
                }
                return super.dispatchTouchEvent(ev)
            }
        }
        container.setViewTreeLifecycleOwner(owner)
        container.setViewTreeViewModelStoreOwner(owner)
        container.setViewTreeSavedStateRegistryOwner(owner)

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val settings by CapsuleHub.settings.collectAsState()
                val displayState by CapsuleHub.displayState.collectAsState()
                val activeCard by CapsuleHub.activeCard.collectAsState()
                val orderedCards by CapsuleHub.orderedCards.collectAsState()
                val transientEvent by CapsuleHub.transientEvent.collectAsState()
                val cutout by CapsuleHub.cutoutMetrics.collectAsState()
                val hidden by CapsuleHub.isOverlayHidden.collectAsState()
                val isScreenOn by CapsuleHub.isScreenOn.collectAsState()
                val isLocked by CapsuleHub.isDeviceLocked.collectAsState()
                val isTucked by CapsuleHub.isTucked.collectAsState()

                if (!hidden) {
                    MTCapsuleTheme(
                        themeMode = settings.themeMode,
                        dynamicColor = settings.useMonetColors,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            DynamicCapsuleOverlay(
                                settings = settings,
                                displayState = displayState,
                                activeCard = activeCard,
                                orderedCards = orderedCards,
                                transientEvent = transientEvent,
                                cutoutMetrics = cutout,
                                animationsActive = isScreenOn && !settings.reducedMotionMode,
                                maskSensitiveContent = settings.hideMessageContentOnLockScreen && isLocked,
                                isTucked = isTucked && activeCard != null,
                                isOverlayWindow = true,
                            )
                        }
                    }
                }
            }
        }
        container.addView(composeView)

        val initialSpec = OverlayLayoutSpec(
            settings = CapsuleHub.settings.value,
            state = CapsuleHub.displayState.value,
            cutout = CapsuleHub.cutoutMetrics.value,
            hidden = CapsuleHub.isOverlayHidden.value,
            inputFocused = CapsuleHub.overlayInputFocused.value,
            tuckedWithCard = CapsuleHub.isTucked.value && CapsuleHub.activeCard.value != null,
            activeCard = CapsuleHub.activeCard.value,
            transientEvent = CapsuleHub.transientEvent.value,
        )
        val params = createLayoutParams(initialSpec, forceMinBounds = null)
        lastX = params.x
        lastY = params.y
        lastW = params.width
        lastH = params.height
        lastFlags = params.flags
        lastModeId = params.preferredDisplayModeId
        rootContainer = container

        runCatching {
            windowManager?.addView(container, params)
        }

        val liveContentFlow = combine(
            CapsuleHub.isTucked,
            CapsuleHub.activeCard,
            CapsuleHub.transientEvent,
        ) { tucked, card, event ->
            Triple(tucked, card, event)
        }

        observerJob = scope.launch {
            combine(
                CapsuleHub.settings,
                CapsuleHub.displayState,
                CapsuleHub.cutoutMetrics,
                combine(CapsuleHub.isOverlayHidden, CapsuleHub.overlayInputFocused) { hidden, focused ->
                    hidden to focused
                },
                liveContentFlow,
            ) { settings, state, cutout, (hidden, inputFocused), (tucked, card, event) ->
                OverlayLayoutSpec(
                    settings = settings,
                    state = state,
                    cutout = cutout,
                    hidden = hidden,
                    inputFocused = inputFocused,
                    tuckedWithCard = tucked && card != null,
                    activeCard = card,
                    transientEvent = event,
                )
            }.collect { spec ->
                updateWindowLayout(spec)
            }
        }
    }

    fun detectCutoutMetrics() {
        val wm = windowManager ?: return
        val metrics = wm.currentWindowMetrics
        val bounds = metrics.bounds
        val cutout = metrics.windowInsets.displayCutout
        val rect = cutout?.boundingRects?.firstOrNull()
        val detected = if (rect != null) {
            CutoutMetrics(
                detected = true,
                centerXFraction = rect.exactCenterX() / bounds.width().coerceAtLeast(1),
                topPx = rect.top,
                widthPx = rect.width(),
                heightPx = rect.height(),
                screenWidthPx = bounds.width(),
            )
        } else {
            CutoutMetrics(
                detected = false,
                centerXFraction = 0.5f,
                topPx = 0,
                widthPx = 116,
                heightPx = 96,
                screenWidthPx = bounds.width(),
            )
        }
        CapsuleHub.setCutoutMetrics(detected)
    }

    fun detach() {
        shrinkJob?.cancel()
        shrinkJob = null
        observerJob?.cancel()
        observerJob = null
        rootContainer?.let { view ->
            runCatching { windowManager?.removeViewImmediate(view) }
        }
        rootContainer = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        scope.cancel()
    }

    private fun updateWindowLayout(spec: OverlayLayoutSpec) {
        val view = rootContainer ?: return
        val shouldBeVisible = !spec.hidden
        if (shouldBeVisible != lastVisible) {
            lastVisible = shouldBeVisible
            view.visibility = if (shouldBeVisible) View.VISIBLE else View.GONE
        }

        val targetParams = createLayoutParams(spec, forceMinBounds = null)
        val isShrinking = (targetParams.width < lastW || targetParams.height < lastH) &&
            lastW > 0 && lastH > 0

        if (isShrinking) {
            // Keep the larger surface while the spring shrink settles at 120 Hz so the card isn't clipped.
            val heldParams = createLayoutParams(spec, forceMinBounds = Pair(lastW, lastH))
            applyParamsIfChanged(view, heldParams)
            shrinkJob?.cancel()
            shrinkJob = scope.launch {
                val delayMs = (360f / spec.settings.animationSpeed.coerceIn(0.6f, 1.8f)).toLong()
                delay(delayMs)
                val finalParams = createLayoutParams(spec, forceMinBounds = null)
                applyParamsIfChanged(view, finalParams)
            }
        } else {
            shrinkJob?.cancel()
            applyParamsIfChanged(view, targetParams)
        }
    }

    private fun applyParamsIfChanged(view: View, updated: WindowManager.LayoutParams) {
        if (updated.x == lastX &&
            updated.y == lastY &&
            updated.width == lastW &&
            updated.height == lastH &&
            updated.flags == lastFlags &&
            updated.preferredDisplayModeId == lastModeId
        ) {
            return
        }
        lastX = updated.x
        lastY = updated.y
        lastW = updated.width
        lastH = updated.height
        lastFlags = updated.flags
        lastModeId = updated.preferredDisplayModeId
        runCatching {
            windowManager?.updateViewLayout(view, updated)
        }
    }

    private fun createLayoutParams(
        spec: OverlayLayoutSpec,
        forceMinBounds: Pair<Int, Int>?,
    ): WindowManager.LayoutParams {
        val settings = spec.settings
        val state = spec.state
        val cutout = spec.cutout
        val hidden = spec.hidden
        val inputFocused = spec.inputFocused
        val showCollapsedRing = state == CapsuleDisplayState.COLLAPSED &&
            (settings.calibrateCutout || settings.collapsedStyle != CollapsedStyle.NONE || spec.tuckedWithCard)

        val isInteractive = !hidden && settings.capsuleEnabled &&
            (state != CapsuleDisplayState.COLLAPSED || showCollapsedRing)

        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

        if (!inputFocused || state != CapsuleDisplayState.EXPANDED) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (!isInteractive) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        val cameraCenterY = if (settings.autoDetectCutout && cutout.detected) {
            if (cutout.topPx == 0 && cutout.heightPx >= dpToPx(24f)) {
                // Punch-hole devices starting at y=0 include upper bezel margin inside DisplayCutout bounds.
                cutout.heightPx * 0.64f
            } else {
                cutout.topPx + cutout.heightPx / 2f
            }
        } else {
            dpToPx(20.5f).toFloat()
        }

        val topPadPx = dpToPx(WINDOW_TOP_PAD_DP)
        val miniHeightPx = dpToPx(settings.miniHeightDp)
        val holeDeltaPx = dpToPx(settings.holeSizeDeltaDp)
        val ringHeightPx = (dpToPx((settings.miniHeightDp - 2f).coerceIn(24f, 34f)) + holeDeltaPx)
            .coerceAtLeast(dpToPx(16f))

        val yPx = when (settings.capsuleMode) {
            CapsuleMode.PART_OF_CAMERA -> {
                val visualHeightPx = if (state == CapsuleDisplayState.COLLAPSED) ringHeightPx else miniHeightPx
                val visualTopPx = (cameraCenterY - visualHeightPx / 2f + dpToPx(settings.offsetYDp))
                    .roundToInt()
                    .coerceAtLeast(topPadPx)
                (visualTopPx - topPadPx).coerceAtLeast(0)
            }
            CapsuleMode.INDEPENDENT -> (dpToPx(38f + settings.offsetYDp) - topPadPx).coerceAtLeast(0)
        }

        val cutoutOffsetXPx = if (settings.capsuleMode == CapsuleMode.PART_OF_CAMERA &&
            settings.autoDetectCutout &&
            cutout.detected &&
            cutout.screenWidthPx > 0
        ) {
            ((cutout.centerXFraction - 0.5f) * cutout.screenWidthPx).roundToInt()
        } else {
            0
        }

        val (targetW, targetH) = when (state) {
            CapsuleDisplayState.COLLAPSED -> {
                if (!showCollapsedRing) {
                    2 to 2
                } else {
                    val w = ((cutout.widthPx.coerceIn(dpToPx(28f), dpToPx(56f)) + holeDeltaPx) + dpToPx(24f))
                        .coerceAtLeast(dpToPx(32f))
                    val h = ringHeightPx + dpToPx(16f)
                    w to h
                }
            }
            CapsuleDisplayState.MINI -> {
                // Symmetric reserve keeps the primary pill camera-centered even with +N detached bubble.
                val compactWidthDp = CapsuleOverlayDimensions.compactWidthFor(
                    settings = settings,
                    card = spec.activeCard,
                    transientEvent = spec.transientEvent,
                )
                val sideBubbleEachSide = if (settings.showSideBubbles) dpToPx(settings.miniHeightDp + 18f) else 0
                val w = dpToPx(compactWidthDp + 24f) + sideBubbleEachSide * 2
                val h = miniHeightPx + dpToPx(24f)
                w to h
            }
            CapsuleDisplayState.EXPANDED -> {
                val cardHeightDp = CapsuleOverlayDimensions.expandedHeightFor(
                    card = spec.activeCard,
                    reserveCameraTopGap = settings.capsuleMode == CapsuleMode.PART_OF_CAMERA,
                )
                val w = dpToPx(settings.expandedWidthDp + 16f)
                val h = dpToPx(cardHeightDp + 22f)
                w to h
            }
        }

        val finalW = forceMinBounds?.first?.coerceAtLeast(targetW) ?: targetW
        val finalH = forceMinBounds?.second?.coerceAtLeast(targetH) ?: targetH

        return WindowManager.LayoutParams(
            finalW,
            finalH,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = cutoutOffsetXPx + dpToPx(settings.offsetXDp)
            y = yPx
            fitInsetsTypes = 0
            fitInsetsSides = 0
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            val boostHz = settings.highRefreshRate120Hz &&
                !hidden &&
                (state != CapsuleDisplayState.COLLAPSED || forceMinBounds != null)
            DisplayRefreshHelper.applyToOverlayParams(context, this, boostHz)
        }
    }

    private fun dpToPx(dp: Float): Int = (dp * context.resources.displayMetrics.density).roundToInt()

    private data class OverlayLayoutSpec(
        val settings: CapsuleSettings,
        val state: CapsuleDisplayState,
        val cutout: CutoutMetrics,
        val hidden: Boolean,
        val inputFocused: Boolean,
        val tuckedWithCard: Boolean,
        val activeCard: DynamicCard?,
        val transientEvent: TransientEvent?,
    )

    companion object {
        const val WINDOW_TOP_PAD_DP = 4f
    }
}
