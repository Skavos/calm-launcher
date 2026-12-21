package io.github.skavos.calmlauncher.feature.hub

import android.app.PendingIntent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.skavos.calmlauncher.CalmApplication
import io.github.skavos.calmlauncher.MainActivity
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.data.settings.LauncherSettings

/**
 * Quick Settings tile "Gesammelt": opens the silent notification hub from the place where
 * notifications are looked for anyway. Deliberately without a count (no badge, no pull).
 */
class HubTileService : TileService() {

    private val container get() = (application as CalmApplication).container

    override fun onStartListening() {
        super.onStartListening()
        // Also covers a tile added before Calm remembered it.
        container.markTile(LauncherSettings.TILE_HUB, added = true)
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            subtitle = getString(R.string.tile_hub_subtitle)
            updateTile()
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        container.markTile(LauncherSettings.TILE_HUB, added = true)
    }

    override fun onTileRemoved() {
        container.markTile(LauncherSettings.TILE_HUB, added = false)
        super.onTileRemoved()
    }

    override fun onClick() {
        super.onClick()
        val intent = MainActivity.intent(this, MainActivity.Destination.Hub)
        val pending = PendingIntent.getActivity(this, 2, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (isLocked) unlockAndRun { startActivityAndCollapse(pending) } else startActivityAndCollapse(pending)
    }
}
