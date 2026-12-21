package io.github.skavos.calmlauncher.testing

import io.github.skavos.calmlauncher.core.gesture.SwipeDirection
import io.github.skavos.calmlauncher.data.apps.AppEntry
import io.github.skavos.calmlauncher.data.apps.AppKey
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.settings.LauncherSettings
import io.github.skavos.calmlauncher.data.settings.SettingsRepository
import io.github.skavos.calmlauncher.data.system.SystemActions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

fun app(label: String, isWorkProfile: Boolean = false): AppEntry =
    AppEntry(AppKey.of("test.${label.lowercase()}", "Main", if (isWorkProfile) 10 else 0), label, isWorkProfile)

class FakeAppsRepository(initial: List<AppEntry> = emptyList()) : AppsRepository {
    override val apps = MutableStateFlow(initial)
    val launched = mutableListOf<AppKey>()

    override fun launch(key: AppKey): Boolean = launched.add(key)
}

class FakeSettingsRepository(initial: LauncherSettings = LauncherSettings()) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun setFavorites(favorites: List<AppKey>) {
        settings.update { it.copy(favorites = favorites) }
    }

    override suspend fun setSwipeTarget(direction: SwipeDirection, app: AppKey?) {
        settings.update {
            when (direction) {
                SwipeDirection.Left -> it.copy(swipeLeft = app)
                SwipeDirection.Right -> it.copy(swipeRight = app)
                else -> error("not configurable")
            }
        }
    }

    override suspend fun setTools(favorite: AppKey, tools: List<AppKey>) {
        settings.update { it.copy(tools = it.tools + (favorite to tools)) }
    }
}

class FakeSystemActions : SystemActions {
    var expandCount = 0
        private set

    override fun expandNotifications(): Boolean {
        expandCount++
        return true
    }
}
