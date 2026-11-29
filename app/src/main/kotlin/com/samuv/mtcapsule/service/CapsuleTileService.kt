package com.samuv.mtcapsule.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.samuv.mtcapsule.data.CapsuleHub

/**
 * Quick Settings tile allowing instant toggling of Material Capsule from the notification shade.
 */
class CapsuleTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        CapsuleHub.init(applicationContext)
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        CapsuleHub.updateSettings { it.copy(capsuleEnabled = !it.capsuleEnabled) }
        syncTileState()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val enabled = CapsuleHub.settings.value.capsuleEnabled
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (enabled) "On" else "Paused"
        tile.updateTile()
    }
}
