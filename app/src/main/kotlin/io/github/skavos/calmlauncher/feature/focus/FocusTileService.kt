package io.github.skavos.calmlauncher.feature.focus

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import io.github.skavos.calmlauncher.CalmApplication
import io.github.skavos.calmlauncher.MainActivity
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.focus.FocusPlan
import io.github.skavos.calmlauncher.data.rest.NightRest
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings tile "Fokus": one tap starts a session (the requested shortcut). While it
 * runs, the tile shows its end; a tap then opens Calm's focus settings instead of ending it,
 * so stopping early is a deliberate step, never a reflex.
 */
class FocusTileService : TileService() {

    private var scope: CoroutineScope? = null
    private val container get() = (application as CalmApplication).container

    override fun onStartListening() {
        super.onStartListening()
        // Also covers a tile added before Calm remembered it.
        container.markTile(LauncherSettings.TILE_FOCUS, added = true)
        render()
        // Picks up a session started in Curbox itself, then shows it.
        scope = MainScope().also { it.launch { container.focus.refresh(); render() } }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        container.markTile(LauncherSettings.TILE_FOCUS, added = true)
    }

    override fun onTileRemoved() {
        container.markTile(LauncherSettings.TILE_FOCUS, added = false)
        super.onTileRemoved()
    }

    override fun onClick() {
        super.onClick()
        val active = container.focus.isActive()
        Log.i(TAG, "click, focus active=$active")
        if (active) {
            val intent = MainActivity.intent(this, MainActivity.Destination.Focus)
            val pending = PendingIntent.getActivity(this, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            if (isLocked) unlockAndRun { startActivityAndCollapse(pending) } else startActivityAndCollapse(pending)
            return
        }
        // Starting focus is safe on the lock screen: it only adds restrictions.
        container.startFocusInBackground()
    }

    private fun render() {
        val tile = qsTile ?: return
        val now = LocalDateTime.now()
        val settings = container.currentSettings.value.forNight(now)
        val end = container.focus.session.value.until
        val active = end > System.currentTimeMillis()
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = when {
            active -> {
                val time = Instant.ofEpochMilli(end).atZone(ZoneId.systemDefault()).toLocalTime()
                getString(R.string.tile_focus_until, NightRest.format(time.hour * 60 + time.minute))
            }
            FocusPlan.isOvernight(now.hour * 60 + now.minute, settings) ->
                getString(R.string.tile_focus_until, NightRest.format(settings.wakeMinute + NightRest.MORNING_MINUTES))
            else -> getString(R.string.tile_focus_minutes, settings.focusMinutes)
        }
        tile.updateTile()
    }

    companion object {
        private const val TAG = "CalmTile"
        /** Asks the system to redraw the tile (focus started or ended elsewhere). */
        fun requestUpdate(context: Context) {
            runCatching { requestListeningState(context, ComponentName(context, FocusTileService::class.java)) }
        }
    }
}
