package io.github.skavos.calmlauncher.feature.hub

import android.app.PendingIntent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.skavos.calmlauncher.MainActivity
import io.github.skavos.calmlauncher.R

/**
 * Quick Settings tile "Gesammelt": opens the silent notification hub from the place where
 * notifications are looked for anyway. Deliberately without a count (no badge, no pull).
 */
class HubTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            subtitle = getString(R.string.tile_hub_subtitle)
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = MainActivity.intent(this, MainActivity.Destination.Hub)
        val pending = PendingIntent.getActivity(this, 2, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (isLocked) unlockAndRun { startActivityAndCollapse(pending) } else startActivityAndCollapse(pending)
    }
}
