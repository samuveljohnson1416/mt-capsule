package com.samuv.mtcapsule.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.samuv.mtcapsule.model.BounceIntensity
import com.samuv.mtcapsule.model.CapsuleMode
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardKind
import com.samuv.mtcapsule.model.CollapsedStyle
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.model.GestureAction
import com.samuv.mtcapsule.model.GestureType
import com.samuv.mtcapsule.model.IslandTheme
import com.samuv.mtcapsule.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CapsuleSettings {
        val default = CapsuleSettings()
        val storedVersion = prefs.getInt(KEY_SCHEMA_VERSION, 1)
        val migrateV3 = storedVersion < 3
        val migrateV4 = storedVersion < 4
        val migrateV5 = storedVersion < 5
        val migrateV6 = storedVersion < CURRENT_SCHEMA_VERSION

        val enabledCards = decodeEnumSet(prefs.getString(KEY_ENABLED_CARDS, null), default.enabledDynamicCards)
        val priorityParsed = decodeEnumList<CardKind>(prefs.getString(KEY_PRIORITY_ORDER, null))
        val priorityOrder = if (priorityParsed.isEmpty()) {
            default.cardPriorityOrder
        } else {
            priorityParsed + default.cardPriorityOrder.filterNot { it in priorityParsed }
        }
        val enabledEvents = decodeEnumSet(prefs.getString(KEY_ENABLED_EVENTS, null), default.enabledEvents)
        val gestures = GestureType.entries.associateWith { type ->
            val saved = prefs.getString("gesture_${type.name}", null)
            enumValueOrDefault(saved, default.gestureBindings.getValue(type))
        }

        val loaded = CapsuleSettings(
            capsuleEnabled = prefs.getBoolean(KEY_ENABLED, default.capsuleEnabled),
            capsuleMode = enumValueOrDefault(prefs.getString(KEY_MODE, null), default.capsuleMode),
            collapsedStyle = if (migrateV3) {
                default.collapsedStyle
            } else {
                enumValueOrDefault(prefs.getString(KEY_COLLAPSED_STYLE, null), default.collapsedStyle)
            },
            collapsedAlpha = prefs.getFloat(KEY_COLLAPSED_ALPHA, default.collapsedAlpha),
            collapsedBorderDp = prefs.getFloat(KEY_COLLAPSED_BORDER, default.collapsedBorderDp),
            autoDetectCutout = prefs.getBoolean(KEY_AUTO_CUTOUT, default.autoDetectCutout),
            offsetXDp = if (migrateV6) default.offsetXDp else prefs.getFloat(KEY_OFFSET_X, default.offsetXDp),
            offsetYDp = if (migrateV6) default.offsetYDp else prefs.getFloat(KEY_OFFSET_Y, default.offsetYDp),
            miniWidthDp = if (migrateV6) default.miniWidthDp else prefs.getFloat(KEY_MINI_WIDTH, default.miniWidthDp),
            miniHeightDp = if (migrateV6) default.miniHeightDp else prefs.getFloat(KEY_MINI_HEIGHT, default.miniHeightDp),
            expandedWidthDp = if (migrateV6) default.expandedWidthDp else prefs.getFloat(KEY_EXPANDED_WIDTH, default.expandedWidthDp),
            cornerRadiusDp = if (migrateV5) default.cornerRadiusDp else prefs.getFloat(KEY_CORNER_RADIUS, default.cornerRadiusDp),
            bounceIntensity = if (migrateV6) default.bounceIntensity else enumValueOrDefault(prefs.getString(KEY_BOUNCE, null), default.bounceIntensity),
            animationSpeed = if (migrateV6) default.animationSpeed else prefs.getFloat(KEY_ANIM_SPEED, default.animationSpeed),
            themeMode = enumValueOrDefault(prefs.getString(KEY_THEME_MODE, null), default.themeMode),
            islandTheme = if (migrateV6) {
                default.islandTheme
            } else {
                enumValueOrDefault(prefs.getString(KEY_ISLAND_THEME, null), default.islandTheme)
            },
            calibrateCutout = false,
            holeSizeDeltaDp = if (migrateV6) default.holeSizeDeltaDp else prefs.getFloat(KEY_HOLE_DELTA, default.holeSizeDeltaDp),
            useMonetColors = prefs.getBoolean(KEY_MONET, default.useMonetColors),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, default.hapticsEnabled),
            showSideBubbles = prefs.getBoolean(KEY_SIDE_BUBBLES, default.showSideBubbles),
            notificationAutoHideSec = if (migrateV6) default.notificationAutoHideSec else prefs.getInt(KEY_NOTIF_HIDE_SEC, default.notificationAutoHideSec),
            hideInLandscape = prefs.getBoolean(KEY_HIDE_LANDSCAPE, default.hideInLandscape),
            hideOnLockScreen = prefs.getBoolean(KEY_HIDE_LOCKSCREEN, default.hideOnLockScreen),
            hideMessageContentOnLockScreen = prefs.getBoolean(KEY_HIDE_MSG_LOCK, default.hideMessageContentOnLockScreen),
            hideOwnAppActivity = prefs.getBoolean(KEY_HIDE_OWN_APP, default.hideOwnAppActivity),
            rotateAlbumCover = prefs.getBoolean(KEY_ROTATE_COVER, default.rotateAlbumCover),
            useVinylStyle = if (migrateV5) default.useVinylStyle else prefs.getBoolean(KEY_VINYL_STYLE, default.useVinylStyle),
            neonBorderEnabled = if (migrateV6) default.neonBorderEnabled else prefs.getBoolean(KEY_NEON_BORDER, default.neonBorderEnabled),
            keylineTintEnabled = if (migrateV6) default.keylineTintEnabled else prefs.getBoolean(KEY_KEYLINE_TINT, default.keylineTintEnabled),
            reducedMotionMode = if (migrateV6) default.reducedMotionMode else prefs.getBoolean(KEY_REDUCED_MOTION, default.reducedMotionMode),
            highRefreshRate120Hz = prefs.getBoolean(KEY_HIGH_REFRESH_120HZ, default.highRefreshRate120Hz),
            persistentChargingPill = if (migrateV3) {
                default.persistentChargingPill
            } else {
                prefs.getBoolean(KEY_PERSISTENT_CHARGING, default.persistentChargingPill)
            },
            keepPausedMediaMinutes = if (migrateV6) default.keepPausedMediaMinutes else prefs.getInt(KEY_KEEP_PAUSED_MIN, default.keepPausedMediaMinutes),
            hiddenAppPackages = decodeStringSet(prefs.getString(KEY_HIDDEN_APPS, null)),
            mutedNotificationPackages = decodeStringSet(prefs.getString(KEY_MUTED_NOTIFS, null)),
            enabledDynamicCards = enabledCards,
            cardPriorityOrder = priorityOrder,
            enabledEvents = enabledEvents,
            gestureBindings = gestures,
            shortcutPackages = decodeStringList(prefs.getString(KEY_SHORTCUT_PACKAGES, null)),
        )
        if (migrateV6) {
            save(loaded)
        }
        return loaded
    }

    fun save(settings: CapsuleSettings) {
        prefs.edit {
            putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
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
            putString(KEY_ISLAND_THEME, settings.islandTheme.name)
            putFloat(KEY_HOLE_DELTA, settings.holeSizeDeltaDp)
            putBoolean(KEY_MONET, settings.useMonetColors)
            putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            putBoolean(KEY_SIDE_BUBBLES, settings.showSideBubbles)
            putInt(KEY_NOTIF_HIDE_SEC, settings.notificationAutoHideSec)
            putBoolean(KEY_HIDE_LANDSCAPE, settings.hideInLandscape)
            putBoolean(KEY_HIDE_LOCKSCREEN, settings.hideOnLockScreen)
            putBoolean(KEY_HIDE_MSG_LOCK, settings.hideMessageContentOnLockScreen)
            putBoolean(KEY_HIDE_OWN_APP, settings.hideOwnAppActivity)
            putBoolean(KEY_ROTATE_COVER, settings.rotateAlbumCover)
            putBoolean(KEY_VINYL_STYLE, settings.useVinylStyle)
            putBoolean(KEY_NEON_BORDER, settings.neonBorderEnabled)
            putBoolean(KEY_KEYLINE_TINT, settings.keylineTintEnabled)
            putBoolean(KEY_REDUCED_MOTION, settings.reducedMotionMode)
            putBoolean(KEY_HIGH_REFRESH_120HZ, settings.highRefreshRate120Hz)
            putBoolean(KEY_PERSISTENT_CHARGING, settings.persistentChargingPill)
            putInt(KEY_KEEP_PAUSED_MIN, settings.keepPausedMediaMinutes)
            putString(KEY_HIDDEN_APPS, settings.hiddenAppPackages.joinToString(","))
            putString(KEY_MUTED_NOTIFS, settings.mutedNotificationPackages.joinToString(","))
            putString(KEY_ENABLED_CARDS, settings.enabledDynamicCards.joinToString(",") { it.name })
            putString(KEY_PRIORITY_ORDER, settings.cardPriorityOrder.joinToString(",") { it.name })
            putString(KEY_ENABLED_EVENTS, settings.enabledEvents.joinToString(",") { it.name })
            settings.gestureBindings.forEach { (type, action) ->
                putString("gesture_${type.name}", action.name)
            }
            putString(KEY_SHORTCUT_PACKAGES, settings.shortcutPackages.joinToString(","))
        }
    }

    companion object {
        fun exportJson(settings: CapsuleSettings): String {
            val root = JSONObject()
            root.put("version", 2)
            root.put(KEY_ENABLED, settings.capsuleEnabled)
            root.put(KEY_MODE, settings.capsuleMode.name)
            root.put(KEY_COLLAPSED_STYLE, settings.collapsedStyle.name)
            root.put(KEY_COLLAPSED_ALPHA, settings.collapsedAlpha.toDouble())
            root.put(KEY_COLLAPSED_BORDER, settings.collapsedBorderDp.toDouble())
            root.put(KEY_AUTO_CUTOUT, settings.autoDetectCutout)
            root.put(KEY_OFFSET_X, settings.offsetXDp.toDouble())
            root.put(KEY_OFFSET_Y, settings.offsetYDp.toDouble())
            root.put(KEY_MINI_WIDTH, settings.miniWidthDp.toDouble())
            root.put(KEY_MINI_HEIGHT, settings.miniHeightDp.toDouble())
            root.put(KEY_EXPANDED_WIDTH, settings.expandedWidthDp.toDouble())
            root.put(KEY_CORNER_RADIUS, settings.cornerRadiusDp.toDouble())
            root.put(KEY_BOUNCE, settings.bounceIntensity.name)
            root.put(KEY_ANIM_SPEED, settings.animationSpeed.toDouble())
            root.put(KEY_THEME_MODE, settings.themeMode.name)
            root.put(KEY_ISLAND_THEME, settings.islandTheme.name)
            root.put(KEY_HOLE_DELTA, settings.holeSizeDeltaDp.toDouble())
            root.put(KEY_MONET, settings.useMonetColors)
            root.put(KEY_HAPTICS, settings.hapticsEnabled)
            root.put(KEY_SIDE_BUBBLES, settings.showSideBubbles)
            root.put(KEY_NOTIF_HIDE_SEC, settings.notificationAutoHideSec)
            root.put(KEY_HIDE_LANDSCAPE, settings.hideInLandscape)
            root.put(KEY_HIDE_LOCKSCREEN, settings.hideOnLockScreen)
            root.put(KEY_HIDE_MSG_LOCK, settings.hideMessageContentOnLockScreen)
            root.put(KEY_HIDE_OWN_APP, settings.hideOwnAppActivity)
            root.put(KEY_ROTATE_COVER, settings.rotateAlbumCover)
            root.put(KEY_VINYL_STYLE, settings.useVinylStyle)
            root.put(KEY_NEON_BORDER, settings.neonBorderEnabled)
            root.put(KEY_KEYLINE_TINT, settings.keylineTintEnabled)
            root.put(KEY_REDUCED_MOTION, settings.reducedMotionMode)
            root.put(KEY_HIGH_REFRESH_120HZ, settings.highRefreshRate120Hz)
            root.put(KEY_PERSISTENT_CHARGING, settings.persistentChargingPill)
            root.put(KEY_KEEP_PAUSED_MIN, settings.keepPausedMediaMinutes)
            root.put(KEY_HIDDEN_APPS, JSONArray(settings.hiddenAppPackages.toList()))
            root.put(KEY_MUTED_NOTIFS, JSONArray(settings.mutedNotificationPackages.toList()))
            root.put(KEY_ENABLED_CARDS, JSONArray(settings.enabledDynamicCards.map { it.name }))
            root.put(KEY_PRIORITY_ORDER, JSONArray(settings.cardPriorityOrder.map { it.name }))
            root.put(KEY_ENABLED_EVENTS, JSONArray(settings.enabledEvents.map { it.name }))
            root.put(KEY_SHORTCUT_PACKAGES, JSONArray(settings.shortcutPackages))
            val gesturesObj = JSONObject()
            settings.gestureBindings.forEach { (type, action) -> gesturesObj.put(type.name, action.name) }
            root.put("gestures", gesturesObj)
            return root.toString(2)
        }

        fun importJson(jsonText: String): CapsuleSettings? = runCatching {
            val default = CapsuleSettings()
            val obj = JSONObject(jsonText)
            val priorityList = jsonEnumList<CardKind>(obj.optJSONArray(KEY_PRIORITY_ORDER)).let { parsed ->
                if (parsed.isEmpty()) default.cardPriorityOrder else parsed + default.cardPriorityOrder.filterNot { it in parsed }
            }
            val gesturesObj = obj.optJSONObject("gestures")
            val gestures = GestureType.entries.associateWith { type ->
                enumOrDefault(gesturesObj?.optString(type.name), default.gestureBindings.getValue(type))
            }
            CapsuleSettings(
                capsuleEnabled = obj.optBoolean(KEY_ENABLED, default.capsuleEnabled),
                capsuleMode = enumOrDefault(obj.optString(KEY_MODE), default.capsuleMode),
                collapsedStyle = enumOrDefault(obj.optString(KEY_COLLAPSED_STYLE), default.collapsedStyle),
                collapsedAlpha = obj.optDouble(KEY_COLLAPSED_ALPHA, default.collapsedAlpha.toDouble()).toFloat(),
                collapsedBorderDp = obj.optDouble(KEY_COLLAPSED_BORDER, default.collapsedBorderDp.toDouble()).toFloat(),
                autoDetectCutout = obj.optBoolean(KEY_AUTO_CUTOUT, default.autoDetectCutout),
                offsetXDp = obj.optDouble(KEY_OFFSET_X, default.offsetXDp.toDouble()).toFloat(),
                offsetYDp = obj.optDouble(KEY_OFFSET_Y, default.offsetYDp.toDouble()).toFloat(),
                miniWidthDp = obj.optDouble(KEY_MINI_WIDTH, default.miniWidthDp.toDouble()).toFloat(),
                miniHeightDp = obj.optDouble(KEY_MINI_HEIGHT, default.miniHeightDp.toDouble()).toFloat(),
                expandedWidthDp = obj.optDouble(KEY_EXPANDED_WIDTH, default.expandedWidthDp.toDouble()).toFloat(),
                cornerRadiusDp = obj.optDouble(KEY_CORNER_RADIUS, default.cornerRadiusDp.toDouble()).toFloat(),
                bounceIntensity = enumOrDefault(obj.optString(KEY_BOUNCE), default.bounceIntensity),
                animationSpeed = obj.optDouble(KEY_ANIM_SPEED, default.animationSpeed.toDouble()).toFloat(),
                themeMode = enumOrDefault(obj.optString(KEY_THEME_MODE), default.themeMode),
                islandTheme = enumOrDefault(obj.optString(KEY_ISLAND_THEME), default.islandTheme),
                holeSizeDeltaDp = obj.optDouble(KEY_HOLE_DELTA, default.holeSizeDeltaDp.toDouble()).toFloat(),
                useMonetColors = obj.optBoolean(KEY_MONET, default.useMonetColors),
                hapticsEnabled = obj.optBoolean(KEY_HAPTICS, default.hapticsEnabled),
                showSideBubbles = obj.optBoolean(KEY_SIDE_BUBBLES, default.showSideBubbles),
                notificationAutoHideSec = obj.optInt(KEY_NOTIF_HIDE_SEC, default.notificationAutoHideSec),
                hideInLandscape = obj.optBoolean(KEY_HIDE_LANDSCAPE, default.hideInLandscape),
                hideOnLockScreen = obj.optBoolean(KEY_HIDE_LOCKSCREEN, default.hideOnLockScreen),
                hideMessageContentOnLockScreen = obj.optBoolean(KEY_HIDE_MSG_LOCK, default.hideMessageContentOnLockScreen),
                hideOwnAppActivity = obj.optBoolean(KEY_HIDE_OWN_APP, default.hideOwnAppActivity),
                rotateAlbumCover = obj.optBoolean(KEY_ROTATE_COVER, default.rotateAlbumCover),
                useVinylStyle = obj.optBoolean(KEY_VINYL_STYLE, default.useVinylStyle),
                neonBorderEnabled = obj.optBoolean(KEY_NEON_BORDER, default.neonBorderEnabled),
                keylineTintEnabled = obj.optBoolean(KEY_KEYLINE_TINT, default.keylineTintEnabled),
                reducedMotionMode = obj.optBoolean(KEY_REDUCED_MOTION, default.reducedMotionMode),
                highRefreshRate120Hz = obj.optBoolean(KEY_HIGH_REFRESH_120HZ, default.highRefreshRate120Hz),
                persistentChargingPill = obj.optBoolean(KEY_PERSISTENT_CHARGING, default.persistentChargingPill),
                keepPausedMediaMinutes = obj.optInt(KEY_KEEP_PAUSED_MIN, default.keepPausedMediaMinutes),
                hiddenAppPackages = jsonStringList(obj.optJSONArray(KEY_HIDDEN_APPS)).toSet(),
                mutedNotificationPackages = jsonStringList(obj.optJSONArray(KEY_MUTED_NOTIFS)).toSet(),
                enabledDynamicCards = jsonEnumList<CardKind>(obj.optJSONArray(KEY_ENABLED_CARDS)).toSet()
                    .ifEmpty { default.enabledDynamicCards },
                cardPriorityOrder = priorityList,
                enabledEvents = jsonEnumList<EventKind>(obj.optJSONArray(KEY_ENABLED_EVENTS)).toSet()
                    .ifEmpty { default.enabledEvents },
                gestureBindings = gestures,
                shortcutPackages = jsonStringList(obj.optJSONArray(KEY_SHORTCUT_PACKAGES)),
            )
        }.getOrNull()

        private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
            if (raw.isNullOrBlank()) return default
            return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
        }

        private inline fun <reified T : Enum<T>> jsonEnumList(array: JSONArray?): List<T> {
            array ?: return emptyList()
            return buildList {
                for (i in 0 until array.length()) {
                    runCatching { enumValueOf<T>(array.getString(i)) }.getOrNull()?.let(::add)
                }
            }
        }

        private fun jsonStringList(array: JSONArray?): List<String> {
            array ?: return emptyList()
            return buildList {
                for (i in 0 until array.length()) {
                    array.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }

        const val CURRENT_SCHEMA_VERSION = 6
        const val PREFS_NAME = "mt_capsule_settings"
        const val KEY_SCHEMA_VERSION = "schema_version"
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
        const val KEY_ISLAND_THEME = "island_theme"
        const val KEY_HOLE_DELTA = "hole_size_delta"
        const val KEY_MONET = "monet"
        const val KEY_HAPTICS = "haptics"
        const val KEY_SIDE_BUBBLES = "side_bubbles"
        const val KEY_NOTIF_HIDE_SEC = "notif_hide_sec"
        const val KEY_HIDE_LANDSCAPE = "hide_landscape"
        const val KEY_HIDE_LOCKSCREEN = "hide_lockscreen"
        const val KEY_HIDE_MSG_LOCK = "hide_msg_lock"
        const val KEY_HIDE_OWN_APP = "hide_own_app"
        const val KEY_ROTATE_COVER = "rotate_cover"
        const val KEY_VINYL_STYLE = "use_vinyl_style"
        const val KEY_NEON_BORDER = "neon_border"
        const val KEY_KEYLINE_TINT = "keyline_tint"
        const val KEY_REDUCED_MOTION = "reduced_motion"
        const val KEY_HIGH_REFRESH_120HZ = "high_refresh_120hz"
        const val KEY_PERSISTENT_CHARGING = "persistent_charging_pill"
        const val KEY_KEEP_PAUSED_MIN = "keep_paused_min"
        const val KEY_HIDDEN_APPS = "hidden_apps"
        const val KEY_MUTED_NOTIFS = "muted_notifs"
        const val KEY_ENABLED_CARDS = "enabled_cards"
        const val KEY_PRIORITY_ORDER = "priority_order"
        const val KEY_ENABLED_EVENTS = "enabled_events"
        const val KEY_SHORTCUT_PACKAGES = "shortcut_packages"
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private inline fun <reified T : Enum<T>> decodeEnumSet(raw: String?, default: Set<T>): Set<T> {
        if (raw == null) return default
        return raw.split(',')
            .mapNotNull { runCatching { enumValueOf<T>(it) }.getOrNull() }
            .toSet()
    }

    private inline fun <reified T : Enum<T>> decodeEnumList(raw: String?): List<T> {
        if (raw == null) return emptyList()
        return raw.split(',').mapNotNull { runCatching { enumValueOf<T>(it) }.getOrNull() }
    }

    private fun decodeStringSet(raw: String?): Set<String> = decodeStringList(raw).toSet()

    private fun decodeStringList(raw: String?): List<String> =
        raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
}
