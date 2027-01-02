package io.github.skavos.calmlauncher.feature.stage

import androidx.compose.runtime.Composable
import io.github.skavos.calmlauncher.core.designsystem.CalmTheme
import io.github.skavos.calmlauncher.core.designsystem.DayBounds
import io.github.skavos.calmlauncher.core.designsystem.DayLight
import io.github.skavos.calmlauncher.core.designsystem.Scenery
import io.github.skavos.calmlauncher.core.designsystem.sceneryNow
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import java.time.LocalDateTime

/** Calm in the colours of this minute: day and night begin with the person's own sleep times. */
@Composable
fun CalmScreen(settings: LauncherSettings, content: @Composable () -> Unit) {
    CalmTheme(sceneryNow(key = settings) { settings.sceneryAt(it) }, content)
}

fun LauncherSettings.sceneryAt(now: LocalDateTime): Scenery {
    val times = forNight(now)
    return DayLight.at(now.toLocalTime(), DayBounds(times.wakeMinute, times.bedtimeMinute), alwaysDark)
}
