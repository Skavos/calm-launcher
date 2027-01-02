package io.github.skavos.calmlauncher.feature.gate

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.skavos.calmlauncher.AppContainer
import io.github.skavos.calmlauncher.CalmApplication
import io.github.skavos.calmlauncher.core.designsystem.HideStatusBar
import io.github.skavos.calmlauncher.core.designsystem.LocalScenery
import io.github.skavos.calmlauncher.core.designsystem.SystemBarSymbols
import io.github.skavos.calmlauncher.core.time.ClockFormatter
import io.github.skavos.calmlauncher.core.time.minuteTicks
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.journal.PauseOutcome
import io.github.skavos.calmlauncher.feature.stage.CalmScreen
import io.github.skavos.calmlauncher.feature.stage.PauseStage
import io.github.skavos.calmlauncher.feature.stage.Place
import io.github.skavos.calmlauncher.feature.stage.StageActions
import io.github.skavos.calmlauncher.feature.stage.StageState
import java.time.LocalDateTime
import kotlinx.coroutines.flow.map

/**
 * The breathing pause in front of an app that was opened past Calm (notification, recents, link),
 * started by the accessibility service. Calm's own screen shows the pause itself, without this
 * activity; only if Calm is not in front does it come from here, with the [AppKey] to open.
 */
class GateActivity : ComponentActivity() {

    /** Outlives a changed font size, so that nobody has to breathe twice. */
    class Holder : ViewModel() {
        var pause by mutableStateOf<Pause?>(null)
    }

    private val holder: Holder by viewModels()
    private val container: AppContainer get() = (application as CalmApplication).container
    private val isFromForeground: Boolean get() = intent.getBooleanExtra(EXTRA_FROM_FOREGROUND, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // The same picture stays when the home screen takes over, and the app below is simply there.
        overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)

        if (holder.pause == null && !startPause()) {
            finish()
            return
        }
        setContent {
            val settings by container.currentSettings.collectAsStateWithLifecycle()
            CalmScreen(settings) {
                val pause = holder.pause ?: return@CalmScreen
                val time by remember { minuteTicks(LocalDateTime::now).map(::clockText) }
                    .collectAsStateWithLifecycle(initialValue = clockText(LocalDateTime.now()))
                LaunchedEffect(pause) { pause.loadUsage(container.usageRepository) }
                HideStatusBar(hidden = true)
                SystemBarSymbols(isTopLight = LocalScenery.current.isSkyLight, isBottomLight = true)
                PauseStage(
                    stage = remember(pause) { StageState(Place.Gate) },
                    pause = pause,
                    time = time,
                    actions = StageActions(
                        onPauseLeft = { leave(pause, putAway = true) },
                        onPauseBack = { leave(pause, putAway = false) },
                        onOpenAnyway = { openAnyway(pause) },
                    ),
                )
            }
        }
    }

    private fun clockText(now: LocalDateTime): String =
        ClockFormatter().time(now.toLocalTime(), is24Hour = DateFormat.is24HourFormat(this))

    private fun startPause(): Boolean {
        val target = intent.getStringExtra(EXTRA_PACKAGE) ?: return false
        val pause = container.newPause(target, key())
        holder.pause = pause
        if (isFromForeground) container.journal.opened(pause.label, OpenedFrom.Outside, paused = true)
        return true
    }

    private fun key(): AppKey? = intent.getStringExtra(EXTRA_KEY)?.let(::AppKey)

    /** singleTask: a second request for the same app keeps the running pause, another app gets a fresh one. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val isSame = intent.getStringExtra(EXTRA_PACKAGE) == this.intent.getStringExtra(EXTRA_PACKAGE)
        setIntent(intent)
        if (!isSame) startPause()
    }

    /** "Zurück zum Alltag": leaves the app, if it is already open, for the home screen. */
    private fun leave(pause: Pause, putAway: Boolean) {
        if (isFinishing) return // a second tap while the window goes away
        container.journal.pauseEnded(pause.label, PauseOutcome.Back)
        if (isFromForeground) {
            container.handOver(pause)
            startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            )
        }
        finish()
        // "Handy weglegen": locks too, if the accessibility service is on.
        if (putAway && pause.reason == GateReason.Night) container.systemActions.lockScreen()
    }

    private fun openAnyway(pause: Pause) {
        if (isFinishing || !pause.proceed()) return
        container.journal.pauseEnded(pause.label, PauseOutcome.OpenedAnyway)
        key()?.let(container.appsRepository::launch)
        finish()
    }

    companion object {
        private const val EXTRA_PACKAGE = "package"
        private const val EXTRA_KEY = "key"
        private const val EXTRA_FROM_FOREGROUND = "fromForeground"

        fun intent(context: Context, packageName: String, key: AppKey?, fromForeground: Boolean): Intent =
            Intent(context, GateActivity::class.java)
                .putExtra(EXTRA_PACKAGE, packageName)
                .putExtra(EXTRA_KEY, key?.value)
                .putExtra(EXTRA_FROM_FOREGROUND, fromForeground)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
