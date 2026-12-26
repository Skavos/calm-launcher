package io.github.skavos.calmlauncher.feature.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.skavos.calmlauncher.data.apps.AppsRepository
import io.github.skavos.calmlauncher.data.gate.AppOpener
import io.github.skavos.calmlauncher.data.gate.OpenedFrom
import io.github.skavos.calmlauncher.data.notifications.NotificationHub
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn

class HubViewModel(
    private val hub: NotificationHub,
    private val apps: AppsRepository,
    private val opener: AppOpener,
    private val isDistracting: (String) -> Boolean,
    ticks: Flow<LocalDateTime>,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {

    val uiState: StateFlow<HubUiState> =
        combine(hub.notifications, apps.apps, ticks) { notifications, appList, now ->
            HubUiState.from(notifications, appList, now, zone())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), HubUiState.Initial)

    /**
     * Opens what the notification points to and removes it from the hub. Distracting apps never
     * get the deep link: they open through the opener and therefore through the breathing pause.
     */
    suspend fun open(key: String, packageName: String): Boolean {
        val action = hub.take(key)
        if (!isDistracting(packageName) && action?.invoke() == true) return true
        val app = apps.apps.first().filter { it.key.packageName == packageName }.minByOrNull { it.isWorkProfile }
        return app != null && opener.open(app.key, OpenedFrom.Collected)
    }

    fun dismiss(key: String) = hub.remove(key)

    fun clearApp(packageName: String) = hub.clearPackage(packageName)

    fun clearAll() = hub.clear()

    /** "Rückgängig" right after a delete: brings back what it removed. */
    fun undoClear(): Boolean = hub.undoLastRemoval()
}
