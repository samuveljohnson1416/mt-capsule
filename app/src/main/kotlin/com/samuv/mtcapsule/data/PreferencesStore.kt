package com.samuv.mtcapsule.data

import android.content.Context
import android.content.SharedPreferences
import com.samuv.mtcapsule.model.BounceIntensity
import com.samuv.mtcapsule.model.CapsuleMode
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardKind
import com.samuv.mtcapsule.model.CollapsedStyle
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.model.GestureAction
import com.samuv.mtcapsule.model.GestureType
import com.samuv.mtcapsule.model.ThemeMode
import androidx.core.content.edit

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CapsuleSettings {
        val default = CapsuleSettings()
        val enabledCardsRaw = prefs.getString(KEY_ENABLED_CARDS, null)
        val enabledCards = if (enabledCardsRaw != null) {
            enabledCardsRaw.split(',')
                .mapNotNull { runCatching { CardKind.valueOf(it) }.getOrNull() }
                .toSet()
        } else {
            default.enabledDynamicCards
        }

        val priorityRaw = prefs.getString(KEY_PRIORITY_ORDER, null)
        val priorityOrder = if (priorityRaw != null) {
            val parsed = priorityRaw.split(',')
                .mapNotNull { runCatching { CardKind.valueOf(it) }.getOrNull() }
            val missing = default.cardPriorityOrder.filterNot { it in parsed }
            parsed + missing
        } else {
            default.cardPriorityOrder
        }

        val eventsRaw = prefs.getString(KEY_ENABLED_EVENTS, null)
        val enabledEvents = if (eventsRaw != null) {
            eventsRaw.split(',')
                .mapNotNull { runCatching { EventKind.valueOf(it) }.getOrNull() }
                .toSet()
        } else {
            default.enabledEvents
        }

        val gestures = GestureType.entries.associateWith { type ->
            val saved = prefs.getString("gesture_${type.name}", null)
            saved?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: default.gestureBindings.getValue(type)
        }

        val shortcutsRaw = prefs.getString(KEY_SHORTCUT_PACKAGES, null)
        val shortcuts = shortcutsRaw
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: default.shortcutPackages

        return CapsuleSettings(
            capsuleEnabled = prefs.getBoolean(KEY_ENABLED, default.capsuleEnabled),
            capsuleMode = enumValueOrDefault(prefs.getString(KEY_MODE, null), default.capsuleMode),
            collapsedStyle = enumValueOrDefault(prefs.getString(KEY_COLLAPSED_STYLE, null), default.collapsedStyle),
            collapsedAlpha = prefs.getFloat(KEY_COLLAPSED_ALPHA, default.collapsedAlpha),
            collapsedBorderDp = prefs.getFloat(KEY_COLLAPSED_BORDER, default.collapsedBorderDp),
            autoDetectCutout = prefs.getBoolean(KEY_AUTO_CUTOUT, default.autoDetectCutout),
            offsetXDp = prefs.getFloat(KEY_OFFSET_X, default.offsetXDp),
            offsetYDp = prefs.getFloat(KEY_OFFSET_Y, default.offsetYDp),
            miniWidthDp = prefs.getFloat(KEY_MINI_WIDTH, default.miniWidthDp),
            miniHeightDp = prefs.getFloat(KEY_MINI_HEIGHT, default.miniHeightDp),
            expandedWidthDp = prefs.getFloat(KEY_EXPANDED_WIDTH, default.expandedWidthDp),
            cornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, default.cornerRadiusDp),
            bounceIntensity = enumValueOrDefault(prefs.getString(KEY_BOUNCE, null), default.bounceIntensity),
            animationSpeed = prefs.getFloat(KEY_ANIM_SPEED, default.animationSpeed),
            themeMode = enumValueOrDefault(prefs.getString(KEY_THEME_MODE, null), default.themeMode),
            useMonetColors = prefs.getBoolean(KEY_MONET, default.useMonetColors),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, default.hapticsEnabled),
            showSideBubbles = prefs.getBoolean(KEY_SIDE_BUBBLES, default.showSideBubbles),
            notificationAutoHideSec = prefs.getInt(KEY_NOTIF_HIDE_SEC, default.notificationAutoHideSec),
            enabledDynamicCards = enabledCards,
            cardPriorityOrder = priorityOrder,
            enabledEvents = enabledEvents,
            gestureBindings = gestures,
            shortcutPackages = shortcuts,
        )
    }

    fun save(settings: CapsuleSettings) {
        prefs.edit {
            putBoolean(KEY_ENABLED, settings.capsuleEnabled)
            putString(KEY_MODE, settings.capsuleMode.name)
            putString(KEY_COLLAPSED_STYLE, settings.collapsedStyle.name)
            putFloat(KEY_COLLAPSED_ALPHA, settings.collapsedAlpha)
            putFloat(KEY_COLLAPSED_BORDER, settings.collapsedBorderDp)
            putBoolean(KEY_AUTO_CUTOUT, settings.autoDetectCutout)
            putFloat(KEY_OFFSET_X, settings.offsetXDp)
            putFloat(KEY_OFFSET_Y, settings.offsetYDp)
            putFloat(KEY_MINI_WIDTH, settings.miniWidthDp)
            putFloat(KEY_MINI_HEIGHT, settings.miniHeightDp)
            putFloat(KEY_EXPANDED_WIDTH, settings.expandedWidthDp)
            putFloat(KEY_CORNER_RADIUS, settings.cornerRadiusDp)
            putString(KEY_BOUNCE, settings.bounceIntensity.name)
            putFloat(KEY_ANIM_SPEED, settings.animationSpeed)
            putString(KEY_THEME_MODE, settings.themeMode.name)
            putBoolean(KEY_MONET, settings.useMonetColors)
            putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            putBoolean(KEY_SIDE_BUBBLES, settings.showSideBubbles)
            putInt(KEY_NOTIF_HIDE_SEC, settings.notificationAutoHideSec)
            putString(KEY_ENABLED_CARDS, settings.enabledDynamicCards.joinToString(",") { it.name })
            putString(KEY_PRIORITY_ORDER, settings.cardPriorityOrder.joinToString(",") { it.name })
            putString(KEY_ENABLED_EVENTS, settings.enabledEvents.joinToString(",") { it.name })
            settings.gestureBindings.forEach { (type, action) ->
                putString("gesture_${type.name}", action.name)
            }
            putString(KEY_SHORTCUT_PACKAGES, settings.shortcutPackages.joinToString(","))
        }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private companion object {
        const val PREFS_NAME = "mt_capsule_settings"
        const val KEY_ENABLED = "capsule_enabled"
        const val KEY_MODE = "capsule_mode"
        const val KEY_COLLAPSED_STYLE = "collapsed_style"
        const val KEY_COLLAPSED_ALPHA = "collapsed_alpha"
        const val KEY_COLLAPSED_BORDER = "collapsed_border"
        const val KEY_AUTO_CUTOUT = "auto_cutout"
        const val KEY_OFFSET_X = "offset_x"
        const val KEY_OFFSET_Y = "offset_y"
        const val KEY_MINI_WIDTH = "mini_width"
        const val KEY_MINI_HEIGHT = "mini_height"
        const val KEY_EXPANDED_WIDTH = "expanded_width"
        const val KEY_CORNER_RADIUS = "corner_radius"
        const val KEY_BOUNCE = "bounce"
        const val KEY_ANIM_SPEED = "anim_speed"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_MONET = "monet"
        const val KEY_HAPTICS = "haptics"
        const val KEY_SIDE_BUBBLES = "side_bubbles"
        const val KEY_NOTIF_HIDE_SEC = "notif_hide_sec"
        const val KEY_ENABLED_CARDS = "enabled_cards"
        const val KEY_PRIORITY_ORDER = "priority_order"
        const val KEY_ENABLED_EVENTS = "enabled_events"
        const val KEY_SHORTCUT_PACKAGES = "shortcut_packages"
    }
}
