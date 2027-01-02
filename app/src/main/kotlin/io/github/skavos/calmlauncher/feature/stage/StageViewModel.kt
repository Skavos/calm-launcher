package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.journal.PauseOutcome
import io.github.skavos.calmlauncher.feature.gate.Pause

/** What stands in the sea instead of apps. */
enum class Page { Settings, Favorites, Focus, Hub, Tools }

/** What the stage needs from the rest of Calm. */
interface StageHost {
    fun newPause(key: AppKey): Pause
    fun launch(key: AppKey): Boolean
    fun onPauseEnded(pause: Pause, outcome: PauseOutcome)

    /** "Trotzdem öffnen" led nowhere. */
    fun onNotOpened(pause: Pause)
    fun lockScreen()
}

/** Where one is in Calm. Outlives a changed font size or language, but not the process. */
class StageViewModel(private val host: StageHost) : ViewModel() {

    val stage = StageState()

    /** Stays while the page slides away. */
    var page by mutableStateOf(Page.Settings)
        private set

    /** The favourite whose related apps are being chosen. */
    var toolsFor by mutableStateOf<AppKey?>(null)
        private set

    /** Stays while the pause closes. */
    var pause by mutableStateOf<Pause?>(null)
        private set

    /** Calm took over from the pause in front of another app and shows the same picture once. */
    var isArriving by mutableStateOf(false)
        private set

    private var target: AppKey? = null

    fun open(page: Page, toolsFor: AppKey? = null) {
        this.page = page
        this.toolsFor = toolsFor
        stage.openPage()
    }

    /** After an app was opened from Calm, or the pause came up instead. */
    fun onOpened() {
        if (stage.place != Place.Gate) stage.onAppStarted()
    }

    fun pauseBefore(key: AppKey) {
        target = key
        pause = host.newPause(key)
        stage.openGate()
    }

    /** "Zurück zum Alltag", or "Handy weglegen" ([putAway]) at night. */
    fun leavePause(putAway: Boolean) {
        val pause = pause?.takeIf { stage.place == Place.Gate } ?: return
        host.onPauseEnded(pause, PauseOutcome.Back)
        stage.goHome()
        if (putAway && pause.reason == GateReason.Night) host.lockScreen()
    }

    fun openAnyway() {
        val pause = pause?.takeIf { stage.place == Place.Gate && !stage.isLeaving } ?: return
        val key = target ?: return
        if (!pause.proceed()) return
        host.onPauseEnded(pause, PauseOutcome.OpenedAnyway)
        if (host.launch(key)) {
            stage.onAppStarted()
        } else {
            host.onNotOpened(pause)
            stage.goHome()
        }
    }

    /** Home was pressed: a movement if one is looking, otherwise home is simply there. */
    fun onHomePressed(isInSight: Boolean) {
        leavePause(putAway = false)
        if (isInSight) stage.goHome() else stage.snapTo(Place.Home)
    }

    /** "Zurück zum Alltag" in front of another app: Calm goes on with the picture that was there. */
    fun arriveFrom(pause: Pause) {
        target = null
        this.pause = pause
        stage.snapTo(Place.Gate)
        isArriving = true
    }

    fun onArrived() {
        isArriving = false
        stage.goHome()
    }

    /**
     * Covered by another app or by the lock screen: the next look begins at home. Pages stay,
     * because granting a permission leads away from them and back.
     */
    fun onOutOfSight(isScreenOff: Boolean) {
        val isOver = stage.isLeaving || stage.place == Place.Gate || (isScreenOff && stage.place == Place.Search)
        if (isOver) stage.snapTo(Place.Home)
    }
}
