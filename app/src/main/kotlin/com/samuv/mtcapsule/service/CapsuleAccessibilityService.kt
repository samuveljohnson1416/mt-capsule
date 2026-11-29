package com.samuv.mtcapsule.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.overlay.CapsuleOverlayController

/**
 * Hosts the Dynamic Island overlay window via TYPE_ACCESSIBILITY_OVERLAY, tracks foreground
 * app visibility rules, and executes system accessibility actions.
 */
class CapsuleAccessibilityService : AccessibilityService() {

    private var overlayController: CapsuleOverlayController? = null
    private var systemEventMonitor: SystemEventMonitor? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        CapsuleHub.init(applicationContext)
        CapsuleHub.setLandscape(
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )

        systemEventMonitor = SystemEventMonitor(applicationContext).also { it.start() }
        overlayController = CapsuleOverlayController(this).also { it.attach() }

        CapsuleHub.accessibilityDelegate = object : CapsuleHub.AccessibilityActionDelegate {
            override fun lockScreen() {
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            }

            override fun takeScreenshot() {
                performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            }

            override fun scrollToTop() {
                dispatchScrollToTopGesture()
            }

            override fun navigateBack() {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }

            override fun navigateHome() {
                performGlobalAction(GLOBAL_ACTION_HOME)
            }

            override fun openRecents() {
                performGlobalAction(GLOBAL_ACTION_RECENTS)
            }

            override fun openNotifications() {
                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            }

            override fun openQuickSettings() {
                performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            }
        }

        CapsuleHub.refreshServiceStatus(applicationContext)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        CapsuleHub.setLandscape(newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE)
        overlayController?.detectCutoutMetrics()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (!pkg.isNullOrBlank() && pkg != packageName) {
                CapsuleHub.setForegroundPackage(pkg)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    private fun teardown() {
        CapsuleHub.accessibilityDelegate = null
        systemEventMonitor?.stop()
        systemEventMonitor = null
        overlayController?.detach()
        overlayController = null
        CapsuleHub.refreshServiceStatus(applicationContext)
    }

    private fun dispatchScrollToTopGesture() {
        val dm = resources.displayMetrics
        val x = dm.widthPixels * 0.5f
        val startY = dm.heightPixels * 0.25f
        val endY = dm.heightPixels * 0.85f
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 120L)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }
}
