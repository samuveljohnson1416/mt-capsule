package com.samuv.mtcapsule.util

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.WindowManager

/**
 * Resolves the highest native-resolution Display.Mode (e.g., 120 Hz on Realme GT Neo 3)
 * and applies refresh rate hints to Activity windows and the notch overlay WindowManager.
 */
object DisplayRefreshHelper {

    data class PeakModeInfo(
        val modeId: Int,
        val refreshRateHz: Float,
    )

    @Volatile
    private var cachedPeakMode: PeakModeInfo? = null

    fun resolvePeakMode(context: Context): PeakModeInfo {
        cachedPeakMode?.let { return it }
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val active = display?.mode
        val modes = display?.supportedModes.orEmpty()

        val best = modes
            .filter { mode ->
                active == null ||
                    (mode.physicalWidth == active.physicalWidth && mode.physicalHeight == active.physicalHeight)
            }
            .maxByOrNull { it.refreshRate }
            ?: active

        val info = PeakModeInfo(
            modeId = best?.modeId ?: 0,
            refreshRateHz = best?.refreshRate ?: 60f,
        )
        cachedPeakMode = info
        return info
    }

    fun applyToActivityWindow(activity: Activity, enableHighHz: Boolean) {
        val window = activity.window ?: return
        val peak = resolvePeakMode(activity)
        val attrs = window.attributes
        val targetModeId = if (enableHighHz) peak.modeId else 0
        val targetHz = if (enableHighHz) peak.refreshRateHz else 0f
        if (attrs.preferredDisplayModeId != targetModeId || attrs.preferredRefreshRate != targetHz) {
            attrs.preferredDisplayModeId = targetModeId
            attrs.preferredRefreshRate = targetHz
            window.attributes = attrs
        }
    }

    fun applyToOverlayParams(
        context: Context,
        params: WindowManager.LayoutParams,
        boostRefreshRate: Boolean,
    ) {
        if (boostRefreshRate) {
            val peak = resolvePeakMode(context)
            params.preferredDisplayModeId = peak.modeId
            params.preferredRefreshRate = peak.refreshRateHz
        } else {
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
        }
    }
}
