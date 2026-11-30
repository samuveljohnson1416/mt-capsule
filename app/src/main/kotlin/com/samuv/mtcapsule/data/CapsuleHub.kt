package com.samuv.mtcapsule.data

import android.Manifest
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import androidx.core.content.ContextCompat
import com.samuv.mtcapsule.model.CapsuleDisplayState
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardActionButton
import com.samuv.mtcapsule.model.CardKind
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.DynamicCard
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.model.GestureAction
import com.samuv.mtcapsule.model.GestureType
import com.samuv.mtcapsule.model.ServiceStatus
import com.samuv.mtcapsule.model.ShortcutAppInfo
import com.samuv.mtcapsule.model.TransientEvent
import com.samuv.mtcapsule.service.CapsuleAccessibilityService
import com.samuv.mtcapsule.service.CapsuleNotificationListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Central state coordinator bridging system monitors, notification/media listeners,
 * the accessibility overlay, and the Material You configuration UI.
 */
object CapsuleHub {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var store: PreferencesStore? = null
    private var appContext: Context? = null
    private var eventJob: Job? = null
    private var demoAutoHideJob: Job? = null
    private val notifAutoHideJobs = mutableMapOf<String, Job>()
    private val progressStaleJobs = mutableMapOf<String, Job>()

    interface MediaControlDelegate {
        fun playPause()
        fun next()
        fun previous()
        fun seekTo(positionMs: Long)
    }

    interface AccessibilityActionDelegate {
        fun lockScreen()
        fun takeScreenshot()
        fun scrollToTop()
        fun navigateBack()
        fun navigateHome()
        fun openRecents()
        fun openNotifications()
        fun openQuickSettings()
    }

    var mediaDelegate: MediaControlDelegate? = null
    var accessibilityDelegate: AccessibilityActionDelegate? = null

    private val _settings = MutableStateFlow(CapsuleSettings())
    val settings: StateFlow<CapsuleSettings> = _settings.asStateFlow()

    private val _serviceStatus = MutableStateFlow(ServiceStatus())
    val serviceStatus: StateFlow<ServiceStatus> = _serviceStatus.asStateFlow()

    private val _cutoutMetrics = MutableStateFlow(CutoutMetrics())
    val cutoutMetrics: StateFlow<CutoutMetrics> = _cutoutMetrics.asStateFlow()

    private val _isScreenOn = MutableStateFlow(true)
    val isScreenOn: StateFlow<Boolean> = _isScreenOn.asStateFlow()

    private val _isDeviceLocked = MutableStateFlow(false)
    val isDeviceLocked: StateFlow<Boolean> = _isDeviceLocked.asStateFlow()

    private val _isLandscape = MutableStateFlow(false)
    val isLandscape: StateFlow<Boolean> = _isLandscape.asStateFlow()

    private val _foregroundPackage = MutableStateFlow<String?>(null)
    val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

    private val _overlayInputFocused = MutableStateFlow(false)
    val overlayInputFocused: StateFlow<Boolean> = _overlayInputFocused.asStateFlow()

    private val _rawCards = MutableStateFlow<Map<String, DynamicCard>>(emptyMap())
    private val _pinnedOverlayCard = MutableStateFlow<DynamicCard?>(null)
    private val _selectedCardIndex = MutableStateFlow(0)
    private val _isExpanded = MutableStateFlow(false)
    private val _isTucked = MutableStateFlow(false)
    val isTucked: StateFlow<Boolean> = _isTucked.asStateFlow()
    private val _transientEvent = MutableStateFlow<TransientEvent?>(null)
    val transientEvent: StateFlow<TransientEvent?> = _transientEvent.asStateFlow()

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    private val _notificationListenerBound = MutableStateFlow(false)
    val notificationListenerBound: StateFlow<Boolean> = _notificationListenerBound.asStateFlow()

    private val _pinnedNote = MutableStateFlow("")
    val pinnedNote: StateFlow<String> = _pinnedNote.asStateFlow()

    private val _lastNotificationLog = MutableStateFlow("None captured yet")
    val lastNotificationLog: StateFlow<String> = _lastNotificationLog.asStateFlow()

    val hiddenReason: StateFlow<String> = combine(
        _settings,
        _isScreenOn,
        _isDeviceLocked,
        _isLandscape,
        _foregroundPackage,
    ) { cfg, screenOn, locked, landscape, fgPkg ->
        when {
            !cfg.capsuleEnabled -> "Master switch is Off"
            !screenOn -> "Screen off"
            cfg.hideInLandscape && landscape -> "Landscape orientation"
            cfg.hideOnLockScreen && locked -> "Lock screen"
            fgPkg != null && fgPkg in cfg.hiddenAppPackages -> "Blocked app ($fgPkg)"
            else -> "Visible (none)"
        }
    }.stateIn(scope, SharingStarted.Eagerly, "Visible (none)")

    val isOverlayHidden: StateFlow<Boolean> = combine(
        _settings,
        _isScreenOn,
        _isDeviceLocked,
        _isLandscape,
        _foregroundPackage,
    ) { cfg, screenOn, locked, landscape, fgPkg ->
        !cfg.capsuleEnabled ||
            !screenOn ||
            (cfg.hideInLandscape && landscape) ||
            (cfg.hideOnLockScreen && locked) ||
            (fgPkg != null && fgPkg in cfg.hiddenAppPackages)
    }.stateIn(scope, SharingStarted.Eagerly, false)

    val orderedCards: StateFlow<List<DynamicCard>> = combine(
        _rawCards,
        _settings,
        _foregroundPackage,
    ) { cards, cfg, fgPkg ->
        val priority = cfg.cardPriorityOrder
        cards.values
            .filter { card ->
                card.kind in cfg.enabledDynamicCards &&
                    (!cfg.hideOwnAppActivity || fgPkg == null || cardPackageName(card) != fgPkg || card.isDemoCard())
            }
            .sortedWith(
                compareBy<DynamicCard> { card ->
                    val idx = priority.indexOf(card.kind)
                    if (idx >= 0) idx else Int.MAX_VALUE
                }.thenBy { it.id },
            )
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val activeCard: StateFlow<DynamicCard?> = combine(
        orderedCards,
        _pinnedOverlayCard,
        _selectedCardIndex,
    ) { cards, pinned, idx ->
        pinned ?: cards.getOrNull(idx.coerceIn(0, (cards.size - 1).coerceAtLeast(0)))
    }.stateIn(scope, SharingStarted.Eagerly, null)

    val displayState: StateFlow<CapsuleDisplayState> = combine(
        _isExpanded,
        activeCard,
        _transientEvent,
        isOverlayHidden,
        _isTucked,
    ) { expanded, card, event, hidden, tucked ->
        when {
            hidden -> CapsuleDisplayState.COLLAPSED
            expanded && card != null -> CapsuleDisplayState.EXPANDED
            event != null -> CapsuleDisplayState.MINI
            !tucked && card != null -> CapsuleDisplayState.MINI
            else -> CapsuleDisplayState.COLLAPSED
        }
    }.stateIn(scope, SharingStarted.Eagerly, CapsuleDisplayState.COLLAPSED)

    fun init(context: Context) {
        if (appContext != null) return
        val ctx = context.applicationContext
        appContext = ctx
        val prefs = PreferencesStore(ctx)
        store = prefs
        val loaded = prefs.load()
        _settings.value = if (loaded.shortcutPackages.isEmpty()) {
            val defaults = discoverLauncherPackages(ctx, limit = 4).map { it.packageName }
            loaded.copy(shortcutPackages = defaults).also { prefs.save(it) }
        } else {
            loaded
        }
        refreshDeviceEnvironment(ctx)
        refreshServiceStatus(ctx)
    }

    fun updateSettings(transform: (CapsuleSettings) -> CapsuleSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        store?.save(updated)
        if (!updated.persistentChargingPill) {
            removeCard("charging")
        }
    }

    fun exportSettingsJson(): String = PreferencesStore.exportJson(_settings.value)

    fun importSettingsJson(jsonText: String): Boolean {
        val parsed = PreferencesStore.importJson(jsonText) ?: return false
        _settings.value = parsed
        store?.save(parsed)
        return true
    }

    fun setCutoutMetrics(metrics: CutoutMetrics) {
        _cutoutMetrics.value = metrics
    }

    fun setScreenOn(screenOn: Boolean) {
        _isScreenOn.value = screenOn
        if (!screenOn) {
            collapse()
        }
        appContext?.let { refreshDeviceLockState(it) }
    }

    fun refreshDeviceLockState(context: Context? = appContext) {
        context ?: return
        val km = context.getSystemService(KeyguardManager::class.java)
        _isDeviceLocked.value = km?.isKeyguardLocked == true
    }

    fun setLandscape(landscape: Boolean) {
        _isLandscape.value = landscape
        if (landscape && _settings.value.hideInLandscape) {
            collapse()
        }
    }

    fun setForegroundPackage(packageName: String?) {
        _foregroundPackage.value = packageName
        if (packageName != null && packageName in _settings.value.hiddenAppPackages) {
            collapse()
        }
    }

    fun setOverlayInputFocused(focused: Boolean) {
        _overlayInputFocused.value = focused
    }

    fun setNotificationListenerBound(bound: Boolean) {
        _notificationListenerBound.value = bound
        appContext?.let { refreshServiceStatus(it) }
    }

    fun refreshDeviceEnvironment(context: Context) {
        val pm = context.getSystemService(PowerManager::class.java)
        _isScreenOn.value = pm?.isInteractive ?: true
        refreshDeviceLockState(context)
    }

    fun refreshServiceStatus(context: Context? = appContext) {
        context ?: return
        val accessibilityEnabled = isAccessibilityServiceEnabled(context)
        val notificationEnabled = _notificationListenerBound.value || isNotificationListenerEnabled(context)
        val writeSettings = Settings.System.canWrite(context)
        val pm = context.getSystemService(PowerManager::class.java)
        val batteryIgnored = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

        _serviceStatus.value = ServiceStatus(
            accessibilityEnabled = accessibilityEnabled,
            notificationAccessEnabled = notificationEnabled,
            writeSettingsGranted = writeSettings,
            batteryOptimizationIgnored = batteryIgnored,
            bluetoothPermissionGranted = btGranted,
            cameraPermissionGranted = camGranted,
        )
    }

    fun upsertCard(card: DynamicCard) {
        if (card is DynamicCard.NotificationCard &&
            card.packageName in _settings.value.mutedNotificationPackages
        ) {
            return
        }
        if (card is DynamicCard.NotificationCard ||
            card is DynamicCard.CallCard ||
            card is DynamicCard.NavigationCard
        ) {
            _isTucked.value = false
        }
        _rawCards.update { current -> current + (card.id to card) }
        when (card) {
            is DynamicCard.NotificationCard -> {
                if (card.id != "pinned_note") {
                    scheduleNotificationAutoHide(card.id)
                }
            }
            is DynamicCard.ProgressCard -> scheduleProgressAutoHide(card)
            else -> Unit
        }
    }

    fun removeCard(id: String) {
        notifAutoHideJobs.remove(id)?.cancel()
        progressStaleJobs.remove(id)?.cancel()
        _rawCards.update { current -> current - id }
        val remaining = orderedCards.value
        if (remaining.isEmpty() && _pinnedOverlayCard.value == null) {
            _isExpanded.value = false
            _overlayInputFocused.value = false
            _selectedCardIndex.value = 0
        } else if (_selectedCardIndex.value >= remaining.size) {
            _selectedCardIndex.value = 0
        }
    }

    fun setTorchState(enabled: Boolean) {
        val changed = _torchEnabled.value != enabled
        _torchEnabled.value = enabled
        if (enabled) {
            upsertCard(DynamicCard.FlashlightCard(isEnabled = true))
        } else {
            removeCard("flashlight")
        }
        if (changed) {
            emitEvent(
                kind = EventKind.FLASHLIGHT,
                title = if (enabled) "Flashlight On" else "Flashlight Off",
                detail = if (enabled) "Torch active" else "Torch turned off",
                accentArgb = if (enabled) 0xFFFFB74D else 0xFF90A4AE,
            )
        }
    }

    fun emitEvent(
        kind: EventKind,
        title: String,
        detail: String,
        accentArgb: Long,
        durationMs: Long = 3200L,
        progressPercent: Int? = null,
    ) {
        val cfg = _settings.value
        if (!cfg.capsuleEnabled || kind !in cfg.enabledEvents || isOverlayHidden.value) return
        val event = TransientEvent(
            kind = kind,
            title = title,
            detail = detail,
            accentArgb = accentArgb,
            progressPercent = progressPercent,
        )
        _transientEvent.value = event
        eventJob?.cancel()
        eventJob = scope.launch {
            delay(durationMs)
            if (_transientEvent.value?.id == event.id) {
                _transientEvent.value = null
            }
        }
    }

    fun tuckMiniPill() {
        eventJob?.cancel()
        eventJob = null
        _transientEvent.value = null
        _isExpanded.value = false
        _overlayInputFocused.value = false
        _pinnedOverlayCard.value = null
        _isTucked.value = true
    }

    fun clearTransientEvent() {
        eventJob?.cancel()
        eventJob = null
        _transientEvent.value = null
    }

    fun untuck() {
        _isTucked.value = false
    }

    fun expand() {
        _isTucked.value = false
        if (activeCard.value == null) {
            openSlidersCard()
        } else {
            _isExpanded.value = true
        }
    }

    fun collapse() {
        _isExpanded.value = false
        _overlayInputFocused.value = false
        _pinnedOverlayCard.value = null
    }

    fun toggleExpand() {
        if (_isTucked.value && activeCard.value != null) {
            _isTucked.value = false
            return
        }
        if (_isExpanded.value) collapse() else expand()
    }

    fun selectCardById(id: String) {
        _pinnedOverlayCard.value = null
        val index = orderedCards.value.indexOfFirst { it.id == id }
        if (index >= 0) {
            _selectedCardIndex.value = index
        }
    }

    fun switchNextCard() {
        _pinnedOverlayCard.value = null
        val cards = orderedCards.value
        if (cards.size > 1) {
            _selectedCardIndex.value = (_selectedCardIndex.value + 1) % cards.size
        }
    }

    fun openSlidersCard() {
        val ctx = appContext ?: return
        _pinnedOverlayCard.value = buildSlidersSnapshot(ctx)
        _isExpanded.value = true
    }

    fun refreshSlidersIfVisible() {
        val ctx = appContext ?: return
        if (_pinnedOverlayCard.value is DynamicCard.SlidersCard) {
            _pinnedOverlayCard.value = buildSlidersSnapshot(ctx)
        }
    }

    fun openShortcutsCard() {
        val ctx = appContext ?: return
        val installed = discoverLauncherPackages(ctx, limit = 150).associateBy { it.packageName }
        val pinned = _settings.value.shortcutPackages.mapNotNull { pkg -> installed[pkg] }
        val apps = if (pinned.isNotEmpty()) pinned else installed.values.take(6)
        _pinnedOverlayCard.value = DynamicCard.ShortcutsCard(apps = apps)
        _isExpanded.value = true
    }

    fun openStackCard() {
        val cards = orderedCards.value
        if (cards.isEmpty()) return
        _pinnedOverlayCard.value = DynamicCard.StackCard(cards = cards)
        _isExpanded.value = true
    }

    fun recordLastNotification(summary: String) {
        _lastNotificationLog.value = summary
    }

    fun setPinnedNote(note: String) {
        val trimmed = note.trim()
        _pinnedNote.value = trimmed
        if (trimmed.isEmpty()) {
            removeCard("pinned_note")
        } else {
            upsertCard(
                DynamicCard.NotificationCard(
                    id = "pinned_note",
                    packageName = appContext?.packageName ?: "com.samuv.mtcapsule",
                    appName = "Pinned Note",
                    title = "Pinned Note",
                    text = trimmed,
                    timestampMs = System.currentTimeMillis(),
                    isDemo = true,
                ),
            )
        }
    }

    fun performCardAction(action: CardActionButton) {
        openPendingIntent(action.pendingIntent)
    }

    fun openPendingIntent(intent: PendingIntent?) {
        intent ?: return
        runCatching { intent.send() }
        collapse()
    }

    fun handleGesture(gesture: GestureType) {
        val action = _settings.value.gestureBindings[gesture] ?: GestureAction.NONE
        executeAction(action)
    }

    fun executeAction(action: GestureAction) {
        when (action) {
            GestureAction.OPEN_ACTIVE_CARD -> toggleExpand()
            GestureAction.SWITCH_NEXT_CARD -> switchNextCard()
            GestureAction.OPEN_SLIDERS -> openSlidersCard()
            GestureAction.OPEN_SHORTCUTS -> openShortcutsCard()
            GestureAction.MEDIA_PLAY_PAUSE -> mediaDelegate?.playPause()
            GestureAction.MEDIA_NEXT -> mediaDelegate?.next()
            GestureAction.TOGGLE_FLASHLIGHT -> toggleFlashlight()
            GestureAction.TOGGLE_AUTO_ROTATE -> toggleAutoRotate()
            GestureAction.SCROLL_TO_TOP -> accessibilityDelegate?.scrollToTop()
            GestureAction.NAV_BACK -> accessibilityDelegate?.navigateBack()
            GestureAction.NAV_HOME -> accessibilityDelegate?.navigateHome()
            GestureAction.NAV_RECENTS -> accessibilityDelegate?.openRecents()
            GestureAction.OPEN_NOTIFICATIONS -> accessibilityDelegate?.openNotifications()
            GestureAction.OPEN_QUICK_SETTINGS -> accessibilityDelegate?.openQuickSettings()
            GestureAction.LOCK_SCREEN -> accessibilityDelegate?.lockScreen()
            GestureAction.TAKE_SCREENSHOT -> accessibilityDelegate?.takeScreenshot()
            GestureAction.NONE -> Unit
        }
    }

    fun sendInlineReply(card: DynamicCard.NotificationCard, replyText: String): Boolean {
        val spec = card.inlineReply ?: return false
        val ctx = appContext ?: return false
        if (replyText.isBlank()) return false
        val intent = Intent()
        val bundle = Bundle().apply {
            putCharSequence(spec.remoteInput.resultKey, replyText)
        }
        RemoteInput.addResultsToIntent(arrayOf(spec.remoteInput), intent, bundle)
        return runCatching {
            spec.pendingIntent.send(ctx, 0, intent)
            removeCard(card.id)
            collapse()
            true
        }.getOrDefault(false)
    }

    fun toggleFlashlight() {
        val ctx = appContext ?: return
        val camManager = ctx.getSystemService(CameraManager::class.java) ?: return
        runCatching {
            val backCameraId = camManager.cameraIdList.firstOrNull { id ->
                val chars = camManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: camManager.cameraIdList.firstOrNull { id ->
                camManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (backCameraId != null) {
                camManager.setTorchMode(backCameraId, !_torchEnabled.value)
            }
        }
    }

    fun toggleAutoRotate() {
        val ctx = appContext ?: return
        if (!Settings.System.canWrite(ctx)) return
        runCatching {
            val current = Settings.System.getInt(
                ctx.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                0,
            )
            val next = if (current == 1) 0 else 1
            Settings.System.putInt(
                ctx.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                next,
            )
        }
    }

    fun setMediaVolumePercent(percent: Int) {
        val ctx = appContext ?: return
        val audio = ctx.getSystemService(AudioManager::class.java) ?: return
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).roundToInt()
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        refreshSlidersIfVisible()
    }

    fun cycleRingerMode() {
        val ctx = appContext ?: return
        val audio = ctx.getSystemService(AudioManager::class.java) ?: return
        val next = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { audio.ringerMode = next }
        refreshSlidersIfVisible()
    }

    fun setScreenBrightnessPercent(percent: Int) {
        val ctx = appContext ?: return
        if (!Settings.System.canWrite(ctx)) return
        runCatching {
            Settings.System.putInt(
                ctx.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            val value = ((percent.coerceIn(2, 100) / 100f) * 255f).roundToInt().coerceIn(5, 255)
            Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
        }
        refreshSlidersIfVisible()
    }

    fun launchApp(packageName: String) {
        val ctx = appContext ?: return
        val launchIntent = ctx.packageManager.getLaunchIntentForPackage(packageName) ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(launchIntent) }
        collapse()
    }

    fun triggerDemoCard(kind: CardKind) {
        when (kind) {
            CardKind.MEDIA -> upsertCard(
                DynamicCard.MediaCard(
                    packageName = "com.example.music",
                    appName = "Music",
                    title = "Midnight Telemetry",
                    artist = "Synthwave Collective",
                    isPlaying = true,
                    positionMs = 68_000L,
                    durationMs = 214_000L,
                    accentArgb = 0xFF7C4DFF.toInt(),
                ),
            )
            CardKind.NAVIGATION -> upsertCard(
                DynamicCard.NavigationCard(
                    id = "demo_nav",
                    packageName = "com.google.android.apps.maps",
                    appName = "Maps",
                    instruction = "Turn right onto Outer Ring Rd",
                    etaOrDistance = "350 m • 12 min",
                ),
            )
            CardKind.NOTIFICATION -> upsertCard(
                DynamicCard.NotificationCard(
                    id = "demo_notif",
                    packageName = appContext?.packageName ?: "com.samuv.mtcapsule",
                    appName = "Messages",
                    title = "Alex",
                    text = "Meet at 7 near the tech park?",
                    timestampMs = System.currentTimeMillis(),
                    isDemo = true,
                ),
            )
            CardKind.CHARGING -> upsertCard(
                DynamicCard.ChargingCard(
                    level = 84,
                    isCharging = true,
                    chargeSource = "SuperDart AC",
                    temperatureC = 32.4f,
                ),
            )
            CardKind.PROGRESS -> upsertCard(
                DynamicCard.ProgressCard(
                    id = "demo_progress",
                    packageName = appContext?.packageName ?: "com.samuv.mtcapsule",
                    appName = "Downloads",
                    title = "System Update 15.2",
                    subtitle = "1.4 GB / 2.1 GB",
                    progress = 67,
                    maxProgress = 100,
                    indeterminate = false,
                ),
            )
            CardKind.TIMER -> upsertCard(
                DynamicCard.TimerCard(
                    id = "demo_timer",
                    appName = "Clock",
                    label = "Focus Sprint",
                    remainingText = "00:30",
                    isPaused = false,
                    chronoBaseElapsedMs = safeElapsedRealtime() + 30_000L,
                    isCountdown = true,
                ),
            )
            CardKind.CALL -> upsertCard(
                DynamicCard.CallCard(
                    id = "demo_call",
                    callerName = "Sam",
                    statusText = "Ongoing call",
                    isIncoming = false,
                    startedAtElapsedMs = safeElapsedRealtime() - 134_000L,
                ),
            )
            CardKind.FLASHLIGHT -> setTorchState(!_torchEnabled.value)
            CardKind.SLIDERS -> openSlidersCard()
            CardKind.SHORTCUTS -> openShortcutsCard()
        }
        if (kind != CardKind.SLIDERS && kind != CardKind.SHORTCUTS && kind != CardKind.FLASHLIGHT) {
            scheduleDemoAutoHide()
        }
    }

    fun triggerThreeAtOnceDemo() {
        triggerDemoCard(CardKind.MEDIA)
        triggerDemoCard(CardKind.TIMER)
        triggerDemoCard(CardKind.NAVIGATION)
        _isTucked.value = false
        scheduleDemoAutoHide()
    }

    fun clearDemoCards() {
        demoAutoHideJob?.cancel()
        demoAutoHideJob = null
        removeCard("demo_notif")
        removeCard("demo_nav")
        removeCard("demo_progress")
        removeCard("demo_timer")
        removeCard("demo_call")
        removeCard("pinned_note")
        _pinnedNote.value = ""
        if (_rawCards.value["media"]?.let { (it as? DynamicCard.MediaCard)?.packageName == "com.example.music" } == true) {
            removeCard("media")
        }
        collapse()
    }

    fun discoverLauncherPackages(context: Context, limit: Int = Int.MAX_VALUE): List<ShortcutAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                ShortcutAppInfo(
                    packageName = info.activityInfo.packageName,
                    label = info.loadLabel(pm).toString(),
                )
            }
            .sortedBy { it.label.lowercase() }
            .take(limit)
            .toList()
    }

    private fun cardPackageName(card: DynamicCard): String? = when (card) {
        is DynamicCard.MediaCard -> card.packageName
        is DynamicCard.NotificationCard -> card.packageName
        is DynamicCard.NavigationCard -> card.packageName
        is DynamicCard.ProgressCard -> card.packageName
        is DynamicCard.CallCard -> card.packageName.ifBlank { null }
        else -> null
    }

    private fun DynamicCard.isDemoCard(): Boolean = when (this) {
        is DynamicCard.NotificationCard -> isDemo
        is DynamicCard.MediaCard -> packageName == "com.example.music"
        is DynamicCard.SlidersCard, is DynamicCard.ShortcutsCard, is DynamicCard.StackCard -> true
        else -> id.startsWith("demo_")
    }

    private fun safeElapsedRealtime(): Long =
        runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }

    private fun buildSlidersSnapshot(ctx: Context): DynamicCard.SlidersCard {
        val audio = ctx.getSystemService(AudioManager::class.java)
        val volMax = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val volCur = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
        val volPct = ((volCur.toFloat() / volMax.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        val ringerLabel = when (audio?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Ring"
        }
        val rawBrightness = runCatching {
            Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128)
        val brightPct = ((rawBrightness / 255f) * 100f).roundToInt().coerceIn(1, 100)

        return DynamicCard.SlidersCard(
            brightnessPercent = brightPct,
            volumePercent = volPct,
            ringerModeLabel = ringerLabel,
            torchEnabled = _torchEnabled.value,
        )
    }

    private fun scheduleNotificationAutoHide(cardId: String) {
        notifAutoHideJobs.remove(cardId)?.cancel()
        val delaySec = _settings.value.notificationAutoHideSec
        if (delaySec <= 0) return
        notifAutoHideJobs[cardId] = scope.launch {
            delay(delaySec * 1000L)
            while (_isExpanded.value && (activeCard.value?.id == cardId || _overlayInputFocused.value)) {
                delay(1000L)
            }
            removeCard(cardId)
        }
    }

    private fun scheduleProgressAutoHide(card: DynamicCard.ProgressCard) {
        progressStaleJobs.remove(card.id)?.cancel()
        val completed = !card.indeterminate && card.progress >= card.maxProgress
        val timeoutMs = if (completed) 2500L else 6000L
        progressStaleJobs[card.id] = scope.launch {
            delay(timeoutMs)
            while (_isExpanded.value && activeCard.value?.id == card.id) {
                delay(1000L)
            }
            removeCard(card.id)
        }
    }

    private fun scheduleDemoAutoHide() {
        demoAutoHideJob?.cancel()
        demoAutoHideJob = scope.launch {
            delay(9000L)
            while (_isExpanded.value) {
                delay(1000L)
            }
            removeCard("demo_notif")
            removeCard("demo_nav")
            removeCard("demo_progress")
            removeCard("demo_timer")
            removeCard("demo_call")
            if (_rawCards.value["media"]?.let { (it as? DynamicCard.MediaCard)?.packageName == "com.example.music" } == true) {
                removeCard("media")
            }
            if (!_settings.value.persistentChargingPill) {
                removeCard("charging")
            }
        }
    }

    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, CapsuleAccessibilityService::class.java).flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun isNotificationListenerEnabled(context: Context): Boolean {
        val expected = ComponentName(context, CapsuleNotificationListener::class.java).flattenToString()
        val listeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ) ?: return false
        return listeners.split(':').any { it.equals(expected, ignoreCase = true) }
    }
}
