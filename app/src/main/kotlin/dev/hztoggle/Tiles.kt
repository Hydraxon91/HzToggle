package dev.hztoggle

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class PsmHzTileService : TileService() {
    override fun onStartListening() = update()

    override fun onClick() {
        if (HzControl.hasPermission(this)) {
            HzControl.setKeepHighHz(this, !HzControl.isKeepEnabled(this))
        }
        update()
    }

    private fun update() {
        val tile = qsTile ?: return
        val on = HzControl.isKeepEnabled(this)
        tile.state = when {
            !HzControl.hasPermission(this) -> Tile.STATE_UNAVAILABLE
            on -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.subtitle = if (on) "120Hz" else "60Hz"
        tile.updateTile()
        HzWidget.updateAll(this)
    }
}

class ResolutionTileService : TileService() {
    override fun onStartListening() = update()

    override fun onClick() {
        if (HzControl.hasPermission(this)) {
            runCatching { HzControl.setResolution(HzControl.otherResolution()) }
        }
        update()
    }

    private fun update() {
        val tile = qsTile ?: return
        val current = runCatching { HzControl.currentResolution() }.getOrNull()
        tile.state = if (current == null || !HzControl.hasPermission(this)) Tile.STATE_UNAVAILABLE else Tile.STATE_ACTIVE
        tile.subtitle = current?.label ?: "Unavailable"
        tile.updateTile()
        HzWidget.updateAll(this)
    }
}
