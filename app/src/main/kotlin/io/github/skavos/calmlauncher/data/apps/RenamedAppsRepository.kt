package io.github.skavos.calmlauncher.data.apps

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Shows the names the user gave apps, so search, A–Z list, favourites and tools all agree.
 * Re-sorts after renaming: "kilo" → "Kilo" must not change its place, "Mail" → "Post" must.
 */
class RenamedAppsRepository(
    private val base: AppsRepository,
    customLabels: Flow<Map<AppKey, String>>,
) : AppsRepository by base {

    override val apps: Flow<List<AppEntry>> =
        combine(base.apps, customLabels.distinctUntilChanged()) { list, labels -> rename(list, labels) }

    companion object {
        fun rename(apps: List<AppEntry>, labels: Map<AppKey, String>): List<AppEntry> {
            if (labels.isEmpty()) return apps
            return AppSorting.byLabel(apps.map { app -> labels[app.key]?.let { app.copy(label = it) } ?: app })
        }
    }
}
