package com.samuv.mtcapsule.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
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
 * including automatic DisplayCutout calibration for Realme GT Neo 3.
 */
class CapsuleOverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var rootContainer: FrameLayout? = null
    private var lifecycleOwner: CapsuleOverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null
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
                    )
                }
            }
        }
        container.addView(composeView)

        val params = createLayoutParams(
            CapsuleHub.settings.value,
            CapsuleHub.displayState.value,
            CapsuleHub.cutoutMetrics.value,
        )
        layoutParams = params
        rootContainer = container

        runCatching {
            windowManager?.addView(container, params)
        }

        observerJob = scope.launch {
            combine(
                CapsuleHub.settings,
                CapsuleHub.displayState,
                CapsuleHub.cutoutMetrics,
            ) { settings, state, cutout ->
                Triple(settings, state, cutout)
            }.collect { (settings, state, cutout) ->
                updateWindowLayout(settings, state, cutout)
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
                topPx = dpToPx(8f),
                widthPx = dpToPx(34f),
                heightPx = dpToPx(34f),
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

    private fun updateWindowLayout(
        settings: CapsuleSettings,
        state: CapsuleDisplayState,
        cutout: CutoutMetrics,
    ) {
        val view = rootContainer ?: return
        val updated = createLayoutParams(settings, state, cutout)
        layoutParams = updated
        runCatching {
            windowManager?.updateViewLayout(view, updated)
        }
    }

    private fun createLayoutParams(
        settings: CapsuleSettings,
        state: CapsuleDisplayState,
        cutout: CutoutMetrics,
    ): WindowManager.LayoutParams {
        val isInteractive = settings.capsuleEnabled &&
            (state != CapsuleDisplayState.COLLAPSED || settings.collapsedStyle != CollapsedStyle.NONE)

        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

        val flags = if (isInteractive) {
            baseFlags
        } else {
            baseFlags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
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

    private fun dpToPx(dp: Float): Int {
        return (dp * context.resources.displayMetrics.density).roundToInt()
    }
}
