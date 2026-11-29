package com.samuv.mtcapsule.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.samuv.mtcapsule.ui.theme.MTCapsuleTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Manages the WindowManager TYPE_ACCESSIBILITY_OVERLAY hosting the Compose Dynamic Island,
 * diffing LayoutParams to avoid redundant IPC calls and dynamically toggling focusability for inline reply.
 */
class CapsuleOverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rootContainer: FrameLayout? = null
    private var lifecycleOwner: CapsuleOverlayLifecycleOwner? = null
    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE
    private var lastFlags = Int.MIN_VALUE
    private var lastVisible = true
    private var observerJob: Job? = null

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

                if (!hidden) {
                    MTCapsuleTheme(
                        themeMode = settings.themeMode,
                        dynamicColor = settings.useMonetColors,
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
                        )
                    }
                }
            }
        }
        container.addView(composeView)

        val params = createLayoutParams(
            CapsuleHub.settings.value,
            CapsuleHub.displayState.value,
            CapsuleHub.cutoutMetrics.value,
            CapsuleHub.isOverlayHidden.value,
            CapsuleHub.overlayInputFocused.value,
        )
        lastX = params.x
        lastY = params.y
        lastFlags = params.flags
        rootContainer = container

        runCatching {
            windowManager?.addView(container, params)
        }

        observerJob = scope.launch {
            combine(
                CapsuleHub.settings,
                CapsuleHub.displayState,
                CapsuleHub.cutoutMetrics,
                CapsuleHub.isOverlayHidden,
                CapsuleHub.overlayInputFocused,
            ) { settings, state, cutout, hidden, inputFocused ->
                OverlayLayoutSpec(settings, state, cutout, hidden, inputFocused)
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

        val updated = createLayoutParams(
            spec.settings,
            spec.state,
            spec.cutout,
            spec.hidden,
            spec.inputFocused,
        )
        if (updated.x == lastX && updated.y == lastY && updated.flags == lastFlags) {
            return
        }
        lastX = updated.x
        lastY = updated.y
        lastFlags = updated.flags
        runCatching {
            windowManager?.updateViewLayout(view, updated)
        }
    }

    private fun createLayoutParams(
        settings: CapsuleSettings,
        state: CapsuleDisplayState,
        cutout: CutoutMetrics,
        hidden: Boolean,
        inputFocused: Boolean,
    ): WindowManager.LayoutParams {
        val isInteractive = !hidden && settings.capsuleEnabled &&
            (state != CapsuleDisplayState.COLLAPSED || settings.collapsedStyle != CollapsedStyle.NONE)

        var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

        if (!inputFocused || state != CapsuleDisplayState.EXPANDED) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (!isInteractive) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        val yPx = when (settings.capsuleMode) {
            CapsuleMode.PART_OF_CAMERA -> {
                if (settings.autoDetectCutout && cutout.detected) {
                    (cutout.topPx - dpToPx(2f)).coerceAtLeast(0)
                } else {
                    dpToPx(settings.offsetYDp)
                }
            }
            CapsuleMode.INDEPENDENT -> dpToPx(settings.offsetYDp + 34f)
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dpToPx(settings.offsetXDp)
            y = yPx
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    private fun dpToPx(dp: Float): Int = (dp * context.resources.displayMetrics.density).roundToInt()

    private data class OverlayLayoutSpec(
        val settings: CapsuleSettings,
        val state: CapsuleDisplayState,
        val cutout: CutoutMetrics,
        val hidden: Boolean,
        val inputFocused: Boolean,
    )
}
