package com.samuv.mtcapsule.service

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.DynamicCard
import com.samuv.mtcapsule.model.EventKind

/**
 * Monitors charging (as a sleek 3.2s transient iPhone-style alert by default, or persistent if opted in),
 * battery, Bluetooth ACL, Wi-Fi connectivity, sound/DND modes, screen state, and torch state.
 */
class SystemEventMonitor(private val context: Context) {

    private var registered = false
    private var lastChargingState: Boolean? = null
    private var lastBatteryPct: Int = -1
    private var fullChargeAnnounced = false
    private var lowBatteryWarned = false
    private var lastRingerMode: Int? = null
    private var lastDndState: Int? = null
    private var wifiConnected: Boolean? = null

    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            CapsuleHub.setTorchState(enabled)
        }
    }

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (wifiConnected == false) {
                CapsuleHub.emitEvent(
                    kind = EventKind.WIFI,
                    title = "Wi-Fi",
                    detail = "Connected",
                    accentArgb = 0xFF4CAF50,
                )
            }
            wifiConnected = true
        }

        override fun onLost(network: Network) {
            if (wifiConnected == true) {
                CapsuleHub.emitEvent(
                    kind = EventKind.WIFI,
                    title = "Wi-Fi",
                    detail = "Offline",
                    accentArgb = 0xFFEF5350,
                )
            }
            wifiConnected = false
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> CapsuleHub.setScreenOn(true)
                Intent.ACTION_SCREEN_OFF -> CapsuleHub.setScreenOn(false)
                Intent.ACTION_USER_PRESENT -> CapsuleHub.refreshDeviceLockState(ctx)
                Intent.ACTION_BATTERY_CHANGED -> handleBattery(intent)
                Intent.ACTION_POWER_CONNECTED -> handlePowerEvent(connected = true)
                Intent.ACTION_POWER_DISCONNECTED -> handlePowerEvent(connected = false)
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetooth(intent, connected = true)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetooth(intent, connected = false)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerMode(intent)
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> handleDndChanged()
            }
        }
    }

    fun start() {
        if (registered) return
        registered = true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        runCatching { cameraManager?.registerTorchCallback(torchCallback, null) }
        runCatching {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(request, wifiCallback)
        }
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { context.unregisterReceiver(receiver) }
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        runCatching { connectivityManager?.unregisterNetworkCallback(wifiCallback) }
    }

    private fun handleBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
        lastBatteryPct = pct
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val chargeSource = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "SuperDart AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB Power"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (status == BatteryManager.BATTERY_STATUS_FULL) "Charged" else "Battery"
        }
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300)

        val wasCharging = lastChargingState
        lastChargingState = isCharging

        if (isCharging) {
            lowBatteryWarned = false
            if (CapsuleHub.settings.value.persistentChargingPill) {
                CapsuleHub.upsertCard(
                    DynamicCard.ChargingCard(
                        level = pct,
                        isCharging = true,
                        chargeSource = chargeSource,
                        temperatureC = tempTenths / 10f,
                    ),
                )
            } else {
                CapsuleHub.removeCard("charging")
                if (wasCharging == false) {
                    CapsuleHub.emitEvent(
                        kind = EventKind.CHARGING,
                        title = "Charging",
                        detail = "$pct%",
                        accentArgb = 0xFF34C759,
                        durationMs = 3200L,
                        progressPercent = pct,
                    )
                } else if (status == BatteryManager.BATTERY_STATUS_FULL && !fullChargeAnnounced) {
                    fullChargeAnnounced = true
                    CapsuleHub.emitEvent(
                        kind = EventKind.CHARGING,
                        title = "Charged",
                        detail = "100%",
                        accentArgb = 0xFF34C759,
                        durationMs = 3200L,
                        progressPercent = 100,
                    )
                }
            }
        } else {
            fullChargeAnnounced = false
            CapsuleHub.removeCard("charging")
            if (pct <= 15 && !lowBatteryWarned) {
                lowBatteryWarned = true
                CapsuleHub.emitEvent(
                    kind = EventKind.LOW_BATTERY,
                    title = "Low Battery",
                    detail = "$pct%",
                    accentArgb = 0xFFFF453A,
                    progressPercent = pct,
                )
            } else if (pct > 20) {
                lowBatteryWarned = false
            }
        }
    }

    private fun handlePowerEvent(connected: Boolean) {
        if (lastChargingState == connected) return
        lastChargingState = connected
        val pct = lastBatteryPct.takeIf { it in 0..100 }
        CapsuleHub.emitEvent(
            kind = EventKind.CHARGING,
            title = if (connected) "Charging" else "Unplugged",
            detail = if (pct != null) "$pct%" else if (connected) "Connected" else "Battery",
            accentArgb = if (connected) 0xFF34C759 else 0xFFFF9F0A,
            durationMs = 3000L,
            progressPercent = pct,
        )
    }

    private fun handleBluetooth(intent: Intent, connected: Boolean) {
        val deviceName = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            try {
                @Suppress("DEPRECATION")
                val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
                device?.name?.takeIf { it.isNotBlank() }
            } catch (_: SecurityException) {
                null
            }
        } else {
            null
        } ?: "Audio"

        CapsuleHub.emitEvent(
            kind = EventKind.BLUETOOTH,
            title = deviceName,
            detail = if (connected) "Connected" else "Disconnected",
            accentArgb = if (connected) 0xFF0A84FF else 0xFF8E8E93,
        )
    }

    private fun handleRingerMode(intent: Intent) {
        val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)
        if (lastRingerMode == null) {
            lastRingerMode = mode
            return
        }
        if (lastRingerMode == mode) return
        lastRingerMode = mode
        val label = when (mode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Ring"
        }
        CapsuleHub.emitEvent(
            kind = EventKind.SOUND_MODE,
            title = label,
            detail = "Sound",
            accentArgb = 0xFFBF5AF2,
        )
        CapsuleHub.refreshSlidersIfVisible()
    }

    private fun handleDndChanged() {
        val filter = notificationManager?.currentInterruptionFilter ?: return
        if (lastDndState == null) {
            lastDndState = filter
            return
        }
        if (lastDndState == filter) return
        lastDndState = filter
        val dndOn = filter != NotificationManager.INTERRUPTION_FILTER_ALL
        CapsuleHub.emitEvent(
            kind = EventKind.DND,
            title = if (dndOn) "Focus On" else "Focus Off",
            detail = if (dndOn) "DND" else "Alerts",
            accentArgb = if (dndOn) 0xFF5E5CE6 else 0xFF8E8E93,
        )
    }
}
