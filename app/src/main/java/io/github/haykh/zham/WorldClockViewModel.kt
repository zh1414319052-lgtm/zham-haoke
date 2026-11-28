package io.github.haykh.zham

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WorldClockViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val repo = SettingsRepository(application)

    val cities: StateFlow<List<City>> =
        repo.cities.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Clocks.cities)

    val timeFormat: StateFlow<String> =
        repo.timeFormat.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "HH:mm:ss")

    val showFlags: StateFlow<Boolean> =
        repo.showFlags.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val themeMode: StateFlow<ThemeMode> =
        repo.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val pureBlack: StateFlow<Boolean> =
        repo.pureBlack.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val accent: StateFlow<Color> =
        repo.accent.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DefaultAccent)

    val widgetStyle: StateFlow<WidgetStyle> =
        repo.widgetStyle.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WidgetStyle())

    fun addCity(city: City) =
        viewModelScope.launch {
            repo.addCity(city)
            refreshWidgets()
        }

    fun removeCity(
        city: City,
        onRemoved: (Int, City) -> Unit = { _, _ -> },
    ) = viewModelScope.launch {
        val removed = repo.removeCity(city.zoneIdName)
        refreshWidgets()
        if (removed != null) {
            onRemoved(removed.first, removed.second)
        }
    }

    fun restoreCity(
        index: Int,
        city: City,
    ) = viewModelScope.launch {
        repo.insertCityAt(index, city)
        refreshWidgets()
    }

    /** Rename a city; a blank name restores the default derived from its zone id. */
    fun renameCity(
        city: City,
        label: String,
    ) = viewModelScope.launch {
        repo.renameCity(city.zoneIdName, label)
        refreshWidgets()
    }

    fun saveOrder(reordered: List<City>) =
        viewModelScope.launch {
            repo.setCities(reordered)
            refreshWidgets()
        }

    fun setTimeFormat(pattern: String) =
        viewModelScope.launch {
            if (Clocks.isValidPattern(pattern)) {
                repo.setTimeFormat(pattern)
                refreshWidgets()
            }
        }

    fun setShowFlags(enabled: Boolean) =
        viewModelScope.launch {
            repo.setShowFlags(enabled)
            refreshWidgets()
        }

    /** Re-render all placed widgets so settings changes show up immediately. */
    private suspend fun refreshWidgets() {
        val app = getApplication<Application>()
        runCatching { WorldClockWidget().updateAll(app) }
        runCatching { SingleCityWidget().updateAll(app) }
    }

    /** Reconcile placed widgets with persisted state on launch. */
    fun syncWidget() = viewModelScope.launch { refreshWidgets() }

    fun setThemeMode(mode: ThemeMode) =
        viewModelScope.launch {
            repo.setThemeMode(mode)
            refreshWidgets()
        }

    fun setPureBlack(enabled: Boolean) =
        viewModelScope.launch {
            repo.setPureBlack(enabled)
            refreshWidgets()
        }

    fun setAccent(color: Color) =
        viewModelScope.launch {
            repo.setAccent(color)
            refreshWidgets()
        }

    fun restoreDefaults() =
        viewModelScope.launch {
            repo.resetToDefaults()
            refreshWidgets()
        }

    fun setWidgetStyle(style: WidgetStyle) =
        viewModelScope.launch {
            repo.setWidgetStyle(style)
            refreshWidgets()
        }
}
