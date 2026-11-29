package com.samuv.mtcapsule.service

import android.app.Notification
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.ColorUtils
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.DynamicCard
import com.samuv.mtcapsule.model.InlineReplySpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Listens to active MediaSessions and system notifications to power Media Player,
 * Navigation, Notifications (with inline RemoteInput reply), Progress, Timer, and Call cards.
 */
class CapsuleNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var progressTickJob: Job? = null
    private var pausedTimeoutJob: Job? = null

    private var cachedTrackKey: String? = null
    private var cachedArt: Bitmap? = null
    private var cachedAccent: Int? = null
    private val callStartTimes = mutableMapOf<String, Long>()

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishMediaCard()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishMediaCard()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindPrimaryController(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        CapsuleHub.init(applicationContext)
        CapsuleHub.setNotificationListenerBound(true)

        CapsuleHub.mediaDelegate = object : CapsuleHub.MediaControlDelegate {
            override fun playPause() {
                val controller = activeController ?: return
                val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
            }

            override fun next() {
                activeController?.transportControls?.skipToNext()
            }

            override fun previous() {
                activeController?.transportControls?.skipToPrevious()
            }

            override fun seekTo(positionMs: Long) {
                activeController?.transportControls?.seekTo(positionMs)
            }
        }

        mediaSessionManager = getSystemService(MediaSessionManager::class.java)
        val component = ComponentName(this, CapsuleNotificationListener::class.java)
        runCatching {
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, component)
            bindPrimaryController(mediaSessionManager?.getActiveSessions(component))
        }
        runCatching {
            activeNotifications?.forEach { processPostedNotification(it) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        CapsuleHub.setNotificationListenerBound(false)
        CapsuleHub.mediaDelegate = null
        progressTickJob?.cancel()
        pausedTimeoutJob?.cancel()
        activeController?.unregisterCallback(mediaCallback)
        activeController = null
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        processPostedNotification(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        val key = sbn.key
        callStartTimes.remove(key)
        CapsuleHub.removeCard("notif_$key")
        CapsuleHub.removeCard("nav_$key")
        CapsuleHub.removeCard("progress_$key")
        CapsuleHub.removeCard("timer_$key")
        CapsuleHub.removeCard("call_$key")
    }

    private fun bindPrimaryController(controllers: List<MediaController>?) {
        val chosen = controllers
            ?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers?.firstOrNull {
                val s = it.playbackState?.state
                s == PlaybackState.STATE_PAUSED || s == PlaybackState.STATE_BUFFERING
            }

        if (chosen?.sessionToken != activeController?.sessionToken) {
            activeController?.unregisterCallback(mediaCallback)
            activeController = chosen
            chosen?.registerCallback(mediaCallback)
        }
        publishMediaCard()
    }

    private fun publishMediaCard() {
        val controller = activeController
        val playbackState = controller?.playbackState
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE
        if (controller == null ||
            (stateCode != PlaybackState.STATE_PLAYING &&
                stateCode != PlaybackState.STATE_PAUSED &&
                stateCode != PlaybackState.STATE_BUFFERING)
        ) {
            progressTickJob?.cancel()
            pausedTimeoutJob?.cancel()
            CapsuleHub.removeCard("media")
            return
        }

        val isPlaying = stateCode == PlaybackState.STATE_PLAYING
        val keepMinutes = CapsuleHub.settings.value.keepPausedMediaMinutes
        if (!isPlaying && keepMinutes == 0) {
            progressTickJob?.cancel()
            pausedTimeoutJob?.cancel()
            CapsuleHub.removeCard("media")
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Playing Media"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: resolveAppName(controller.packageName)
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L

        val trackKey = "${controller.packageName}|$title|$artist"
        if (trackKey != cachedTrackKey || cachedArt == null) {
            cachedTrackKey = trackKey
            @Suppress("DEPRECATION")
            val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            cachedArt = rawArt?.let { downscaleArt(it) }
            cachedAccent = cachedArt?.let { extractDominantAccent(it) }
        }

        CapsuleHub.upsertCard(
            DynamicCard.MediaCard(
                packageName = controller.packageName,
                appName = resolveAppName(controller.packageName),
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                positionMs = playbackState?.position?.coerceAtLeast(0L) ?: 0L,
                durationMs = duration.coerceAtLeast(0L),
                albumArt = cachedArt,
                accentArgb = cachedAccent,
            ),
        )

        pausedTimeoutJob?.cancel()
        if (!isPlaying && keepMinutes > 0) {
            pausedTimeoutJob = scope.launch {
                delay(keepMinutes * 60_000L)
                if (activeController?.playbackState?.state != PlaybackState.STATE_PLAYING) {
                    CapsuleHub.removeCard("media")
                }
            }
        }

        progressTickJob?.cancel()
        if (isPlaying && duration > 0L) {
            progressTickJob = scope.launch {
                while (isActive && activeController?.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    delay(1000L)
                    if (!CapsuleHub.isScreenOn.value) continue
                    val cur = activeController?.playbackState ?: break
                    val elapsed = (SystemClock.elapsedRealtime() - cur.lastPositionUpdateTime).coerceAtLeast(0L)
                    val estimatedPos = (cur.position + (elapsed * cur.playbackSpeed).toLong())
                        .coerceIn(0L, duration)
                    val currentCard = CapsuleHub.orderedCards.value
                        .filterIsInstance<DynamicCard.MediaCard>()
                        .firstOrNull()
                    if (currentCard != null && currentCard.positionMs != estimatedPos) {
                        CapsuleHub.upsertCard(currentCard.copy(positionMs = estimatedPos))
                    }
                }
            }
        }
    }

    private fun processPostedNotification(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val appName = resolveAppName(sbn.packageName)
        val key = sbn.key

        if (notification.category == Notification.CATEGORY_CALL) {
            val started = callStartTimes.getOrPut(key) { SystemClock.elapsedRealtime() }
            CapsuleHub.upsertCard(
                DynamicCard.CallCard(
                    id = "call_$key",
                    callerName = title.ifEmpty { appName },
                    statusText = text.ifEmpty { "Call in progress" },
                    isIncoming = !sbn.isOngoing,
                    startedAtElapsedMs = started,
                    contentIntent = notification.contentIntent,
                ),
            )
            return
        }

        if (notification.category == Notification.CATEGORY_NAVIGATION ||
            (sbn.isOngoing && sbn.packageName == MAPS_PACKAGE && (title.isNotEmpty() || text.isNotEmpty()))
        ) {
            CapsuleHub.upsertCard(
                DynamicCard.NavigationCard(
                    id = "nav_$key",
                    packageName = sbn.packageName,
                    appName = appName,
                    instruction = title.ifEmpty { text },
                    etaOrDistance = listOf(text, subText).firstOrNull { it.isNotEmpty() && it != title }.orEmpty(),
                    contentIntent = notification.contentIntent,
                ),
            )
            return
        }

        val maxProgress = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        if (maxProgress > 0 || indeterminate) {
            CapsuleHub.upsertCard(
                DynamicCard.ProgressCard(
                    id = "progress_$key",
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title.ifEmpty { appName },
                    subtitle = text,
                    progress = progress,
                    maxProgress = maxProgress.coerceAtLeast(1),
                    indeterminate = indeterminate,
                ),
            )
            return
        }

        if (notification.category == Notification.CATEGORY_ALARM ||
            (sbn.isOngoing && extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false))
        ) {
            CapsuleHub.upsertCard(
                DynamicCard.TimerCard(
                    id = "timer_$key",
                    appName = appName,
                    label = title.ifEmpty { "Timer" },
                    remainingText = text.ifEmpty { "Running" },
                    isPaused = false,
                ),
            )
            return
        }

        if (notification.category == Notification.CATEGORY_TRANSPORT) {
            return
        }

        if (!sbn.isOngoing && (title.isNotEmpty() || text.isNotEmpty())) {
            val replySpec = extractInlineReply(notification)
            CapsuleHub.upsertCard(
                DynamicCard.NotificationCard(
                    id = "notif_$key",
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title.ifEmpty { appName },
                    text = text,
                    timestampMs = sbn.postTime,
                    contentIntent = notification.contentIntent,
                    inlineReply = replySpec,
                ),
            )
        }
    }

    private fun extractInlineReply(notification: Notification): InlineReplySpec? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val inputs = action.remoteInputs ?: continue
            val input = inputs.firstOrNull { it.allowFreeFormInput } ?: continue
            val pending = action.actionIntent ?: continue
            val choices = input.choices?.map { it.toString() }.orEmpty().take(3)
            return InlineReplySpec(
                actionTitle = action.title?.toString() ?: "Reply",
                pendingIntent = pending,
                remoteInput = input,
                choices = choices,
            )
        }
        return null
    }

    private fun resolveAppName(pkg: String): String {
        return try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            pkg.substringAfterLast('.')
        }
    }

    private fun downscaleArt(bitmap: Bitmap): Bitmap {
        val target = 160
        if (bitmap.width <= target && bitmap.height <= target) return bitmap
        return Bitmap.createScaledBitmap(bitmap, target, target, true)
    }

    private fun extractDominantAccent(bitmap: Bitmap): Int {
        val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        for (x in 0 until 16) {
            for (y in 0 until 16) {
                val px = scaled.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                if (r + g + b > 60 && r + g + b < 700) {
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                }
            }
        }
        if (count == 0) return 0xFF6750A4.toInt()
        val avg = (0xFF shl 24) or
            (((rSum / count).toInt() and 0xFF) shl 16) or
            (((gSum / count).toInt() and 0xFF) shl 8) or
            ((bSum / count).toInt() and 0xFF)
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(avg, hsl)
        hsl[1] = hsl[1].coerceAtLeast(0.45f)
        hsl[2] = hsl[2].coerceIn(0.45f, 0.72f)
        return ColorUtils.HSLToColor(hsl)
    }

    private companion object {
        const val MAPS_PACKAGE = "com.google.android.apps.maps"
    }
}
