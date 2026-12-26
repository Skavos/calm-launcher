package io.github.skavos.calmlauncher.feature.gate

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.skavos.calmlauncher.CalmApplication
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.gate.GateReason
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.journal.PauseOutcome

/**
 * Full-screen breathing pause before a distracting app. Started by Calm itself (with the
 * [AppKey] to launch afterwards) or by the accessibility service on top of an app that was
 * opened some other way (notification, recents, link).
 */
class GateActivity : ComponentActivity() {

    private var fromForeground = false
    private var label = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        val target = intent.getStringExtra(EXTRA_PACKAGE)
        if (target == null) {
            finish()
            return
        }
        val key = intent.getStringExtra(EXTRA_KEY)?.let(::AppKey)
        fromForeground = intent.getBooleanExtra(EXTRA_FROM_FOREGROUND, false)

        val container = (application as CalmApplication).container
        label = labelOf(target)
        if (fromForeground && savedInstanceState == null) container.journal.opened(label, OpenedFrom.Outside, paused = true)
        val (reason, until) = container.gateCopy(target)
        val factory = viewModelFactory {
            initializer {
                GateViewModel(target, label, container.usageRepository, container.gateGrace, reason, until)
            }
        }

        setContent {
            CalmTheme {
                // Keyed by package: a gate for another app must not reuse this pause.
                val viewModel: GateViewModel = viewModel(key = target, factory = factory)
                val state by viewModel.state.collectAsStateWithLifecycle()
                BackHandler(onBack = ::backToLife)
                GateScreen(
                    state = state,
                    onBack = if (reason == GateReason.Night) ::putPhoneAway else ::backToLife,
                    onOpenAnyway = {
                        if (viewModel.proceed()) {
                            container.journal.pauseEnded(label, PauseOutcome.OpenedAnyway)
                            if (key != null) container.appsRepository.launch(key)
                            finish()
                        }
                    },
                )
            }
        }
    }

    /**
     * singleTask: a second request while the pause is showing. The same app keeps the running
     * pause; another app gets a fresh one.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getStringExtra(EXTRA_PACKAGE) != this.intent.getStringExtra(EXTRA_PACKAGE)) {
            setIntent(intent)
            recreate()
        }
    }

    /** "Zurück zum Alltag": leave the distracting app (if it is already open) for the home screen. */
    private fun backToLife() {
        (application as CalmApplication).container.journal.pauseEnded(label, PauseOutcome.Back)
        if (fromForeground) {
            startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        finish()
    }

    /** "Handy weglegen" at night: leave for home and lock, if the accessibility service is on. */
    private fun putPhoneAway() {
        backToLife()
        (application as CalmApplication).container.systemActions.lockScreen()
    }

    private fun labelOf(packageName: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
    } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
        packageName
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
