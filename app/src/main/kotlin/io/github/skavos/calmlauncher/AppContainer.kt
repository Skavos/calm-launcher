package io.github.skavos.calmlauncher

import android.content.Context
import android.text.format.DateFormat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.skavos.calmlauncher.core.time.minuteTicks
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.apps.LauncherAppsRepository
import io.github.skavos.calmlauncher.data.settings.DataStoreSettingsRepository
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.AndroidSystemActions
import io.github.skavos.calmlauncher.data.system.SystemActions
import io.github.skavos.calmlauncher.feature.home.HomeViewModel
import io.github.skavos.calmlauncher.feature.search.SearchViewModel
import io.github.skavos.calmlauncher.feature.settings.SettingsViewModel
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Manual dependency injection: one instance per process, owned by [CalmApplication]. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val appsRepository: AppsRepository = LauncherAppsRepository(appContext, appScope)
    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(appContext.settingsDataStore)
    val systemActions: SystemActions = AndroidSystemActions(appContext)

    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            HomeViewModel(
                apps = appsRepository,
                settings = settingsRepository,
                systemActions = systemActions,
                ticks = minuteTicks { LocalDateTime.now() },
                is24Hour = { DateFormat.is24HourFormat(appContext) },
            )
        }
        initializer {
            SettingsViewModel(apps = appsRepository, settings = settingsRepository)
        }
        initializer {
            SearchViewModel(apps = appsRepository)
        }
    }
}
