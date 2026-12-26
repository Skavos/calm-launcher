package io.github.skavos.calmlauncher.data.moments

import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.calendar.CalendarRepository
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first

/** Remembers which line is settled for tonight, however its app was opened. */
class MomentKeeper(
    private val settings: SettingsRepository,
    private val apps: AppsRepository,
    private val calendar: CalendarRepository,
    private val clock: () -> LocalDateTime = LocalDateTime::now,
) {
    suspend fun onOpened(app: AppKey, byLine: Boolean) {
        val now = clock()
        val installed = apps.apps.first()
        if (Moment.entries.none { it.app.findIn(installed)?.key == app }) return
        val current = settings.settings.first()
        Moments.settledBy(app, byLine, now, current, calendar.today(), installed)
            .forEach { settings.settleMoment(it, Moments.dayOf(now)) }
    }
}
