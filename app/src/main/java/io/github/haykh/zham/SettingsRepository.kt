package io.github.haykh.zham

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// One DataStore instance for the whole app, attached to the application Context.
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

internal val SettingsJson =
    Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

private object Keys {
    val CITIES = stringPreferencesKey("cities_json")
    val TIME_FORMAT = stringPreferencesKey("time_format")
    val SHOW_FLAGS = booleanPreferencesKey("show_flags")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PURE_BLACK = booleanPreferencesKey("pure_black")
    val ACCENT = stringPreferencesKey("accent")
    val WIDGET_BG_COLOR = intPreferencesKey("widget_bg_color")
    val WIDGET_BG_ALPHA = floatPreferencesKey("widget_bg_alpha")
    val WIDGET_FROST = floatPreferencesKey("widget_frost")
    val WIDGET_LABEL_COLOR = stringPreferencesKey("widget_label_color")
    val WIDGET_TIME_COLOR = stringPreferencesKey("widget_time_color")
    val SINGLE_WIDGET_CITIES = stringPreferencesKey("single_widget_cities_json")
}

private inline fun <reified E : Enum<E>> enumOrDefault(
    name: String?,
    default: E,
): E = name?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: default

internal fun decodeCitiesSafely(rawJson: String?): List<City> {
    if (rawJson == null) return Clocks.cities
    return runCatching {
        SettingsJson
            .decodeFromString<List<City>>(rawJson)
            .filter { it.zoneIdName.isNotBlank() && it.hasValidZone() }
    }.getOrElse { Clocks.cities }
}

internal fun decodeSingleWidgetCitiesSafely(rawJson: String?): Map<Int, City> {
    if (rawJson.isNullOrBlank()) return emptyMap()
    return runCatching {
        SettingsJson
            .decodeFromString<Map<String, City>>(rawJson)
            .mapNotNull { (key, value) ->
                val id = key.toIntOrNull()
                if (id != null && value.zoneIdName.isNotBlank() && value.hasValidZone()) id to value else null
            }.toMap()
    }.getOrDefault(emptyMap())
}

internal fun encodeSingleWidgetCities(map: Map<Int, City>): String =
    SettingsJson.encodeToString(map.mapKeys { it.key.toString() })

private fun Preferences.cities(): List<City> = decodeCitiesSafely(this[Keys.CITIES])

private fun Preferences.timeFormat(): String =
    this[Keys.TIME_FORMAT]?.takeIf { Clocks.isValidPattern(it) } ?: "HH:mm:ss"

private fun Preferences.showFlags(): Boolean = this[Keys.SHOW_FLAGS] ?: true

private fun Preferences.themeMode(): ThemeMode = enumOrDefault(this[Keys.THEME_MODE], ThemeMode.SYSTEM)

private fun Preferences.pureBlack(): Boolean = this[Keys.PURE_BLACK] ?: false

private fun Preferences.accent(): Color = this[Keys.ACCENT]?.toIntOrNull()?.let { Color(it) } ?: DefaultAccent

private fun Preferences.widgetStyle(): WidgetStyle {
    val defaults = WidgetStyle()
    return WidgetStyle(
        backgroundColor = this[Keys.WIDGET_BG_COLOR]?.let { Color(it) } ?: defaults.backgroundColor,
        backgroundAlpha = (this[Keys.WIDGET_BG_ALPHA] ?: defaults.backgroundAlpha).coerceIn(0f, 1f),
        frost = (this[Keys.WIDGET_FROST] ?: defaults.frost).coerceIn(0f, 1f),
        labelColor = enumOrDefault(this[Keys.WIDGET_LABEL_COLOR], defaults.labelColor),
        timeColor = enumOrDefault(this[Keys.WIDGET_TIME_COLOR], defaults.timeColor),
    )
}

private fun Preferences.singleWidgetCities(): Map<Int, City> =
    decodeSingleWidgetCitiesSafely(this[Keys.SINGLE_WIDGET_CITIES])

/** Everything the home-screen widget renders, decoded from a single DataStore snapshot. */
data class WidgetState(
    val cities: List<City>,
    val showFlags: Boolean,
    val timeFormat: String,
    val themeMode: ThemeMode,
    val pureBlack: Boolean,
    val accent: Color,
    val style: WidgetStyle,
)

/** Everything a single-city compact widget renders for its assigned [appWidgetId]. */
data class SingleCityWidgetState(
    val city: City?,
    val showFlags: Boolean,
    val timeFormat: String,
    val themeMode: ThemeMode,
    val pureBlack: Boolean,
    val accent: Color,
    val style: WidgetStyle,
)

/**
 * Persisted app settings with atomic DataStore mutations to avoid stale-snapshot race conditions.
 */
class SettingsRepository(
    context: Context,
) {
    private val dataStore = context.dataStore

    val cities: Flow<List<City>> = dataStore.data.map { it.cities() }

    suspend fun setCities(cities: List<City>) {
        dataStore.edit { prefs ->
            prefs[Keys.CITIES] = SettingsJson.encodeToString(cities)
        }
    }

    suspend fun addCity(city: City) {
        dataStore.edit { prefs ->
            val current = prefs.cities()
            if (current.none { it.zoneIdName == city.zoneIdName }) {
                prefs[Keys.CITIES] = SettingsJson.encodeToString(current + city)
            }
        }
    }

    /** Atomically removes a city by zoneId and returns its former (index, City) for Undo support. */
    suspend fun removeCity(zoneIdName: String): Pair<Int, City>? {
        var removed: Pair<Int, City>? = null
        dataStore.edit { prefs ->
            val current = prefs.cities()
            val index = current.indexOfFirst { it.zoneIdName == zoneIdName }
            if (index != -1) {
                removed = index to current[index]
                val updated = current.toMutableList().apply { removeAt(index) }
                prefs[Keys.CITIES] = SettingsJson.encodeToString(updated)
            }
        }
        return removed
    }

    /** Atomically re-inserts a city at [index] (clamped) when Undo is clicked. */
    suspend fun insertCityAt(
        index: Int,
        city: City,
    ) {
        dataStore.edit { prefs ->
            val current = prefs.cities()
            if (current.none { it.zoneIdName == city.zoneIdName }) {
                val safeIndex = index.coerceIn(0, current.size)
                val updated = current.toMutableList().apply { add(safeIndex, city) }
                prefs[Keys.CITIES] = SettingsJson.encodeToString(updated)
            }
        }
    }

    suspend fun renameCity(
        zoneIdName: String,
        label: String,
    ) {
        dataStore.edit { prefs ->
            val current = prefs.cities()
            val name = label.trim().ifEmpty { City.defaultLabel(zoneIdName) }
            val updated = current.map { if (it.zoneIdName == zoneIdName) it.copy(label = name) else it }
            prefs[Keys.CITIES] = SettingsJson.encodeToString(updated)
        }
    }

    val timeFormat: Flow<String> = dataStore.data.map { it.timeFormat() }

    suspend fun setTimeFormat(pattern: String) {
        if (!Clocks.isValidPattern(pattern)) return
        dataStore.edit { prefs -> prefs[Keys.TIME_FORMAT] = pattern }
    }

    val showFlags: Flow<Boolean> = dataStore.data.map { it.showFlags() }

    suspend fun setShowFlags(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SHOW_FLAGS] = enabled }
    }

    val themeMode: Flow<ThemeMode> = dataStore.data.map { it.themeMode() }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    val pureBlack: Flow<Boolean> = dataStore.data.map { it.pureBlack() }

    suspend fun setPureBlack(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.PURE_BLACK] = enabled }
    }

    val accent: Flow<Color> = dataStore.data.map { it.accent() }

    suspend fun setAccent(color: Color) {
        dataStore.edit { prefs -> prefs[Keys.ACCENT] = color.toArgb().toString() }
    }

    val widgetStyle: Flow<WidgetStyle> = dataStore.data.map { it.widgetStyle() }

    suspend fun setWidgetStyle(style: WidgetStyle) {
        dataStore.edit { prefs ->
            val bg = style.backgroundColor
            if (bg == null) prefs.remove(Keys.WIDGET_BG_COLOR) else prefs[Keys.WIDGET_BG_COLOR] = bg.toArgb()
            prefs[Keys.WIDGET_BG_ALPHA] = style.backgroundAlpha.coerceIn(0f, 1f)
            prefs[Keys.WIDGET_FROST] = style.frost.coerceIn(0f, 1f)
            prefs[Keys.WIDGET_LABEL_COLOR] = style.labelColor.name
            prefs[Keys.WIDGET_TIME_COLOR] = style.timeColor.name
        }
    }

    suspend fun setSingleWidgetCity(
        appWidgetId: Int,
        city: City,
    ) {
        dataStore.edit { prefs ->
            val current = prefs.singleWidgetCities().toMutableMap()
            current[appWidgetId] = city
            prefs[Keys.SINGLE_WIDGET_CITIES] = encodeSingleWidgetCities(current)
        }
    }

    suspend fun removeSingleWidgetCities(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs.singleWidgetCities().toMutableMap()
            var changed = false
            for (id in appWidgetIds) {
                if (current.remove(id) != null) changed = true
            }
            if (changed) {
                prefs[Keys.SINGLE_WIDGET_CITIES] = encodeSingleWidgetCities(current)
            }
        }
    }

    /**
     * Put every setting back to its default and give each city its default name.
     * The cities themselves (and their order) and single-widget bindings are kept.
     */
    suspend fun resetToDefaults() {
        dataStore.edit { prefs ->
            val cities = prefs.cities().map { it.copy(label = City.defaultLabel(it.zoneIdName)) }
            val singleWidgets = prefs.singleWidgetCities()
            prefs.clear()
            prefs[Keys.CITIES] = SettingsJson.encodeToString(cities)
            if (singleWidgets.isNotEmpty()) {
                prefs[Keys.SINGLE_WIDGET_CITIES] = encodeSingleWidgetCities(singleWidgets)
            }
        }
    }

    val widgetState: Flow<WidgetState> =
        dataStore.data.map { prefs ->
            WidgetState(
                cities = prefs.cities(),
                showFlags = prefs.showFlags(),
                timeFormat = prefs.timeFormat(),
                themeMode = prefs.themeMode(),
                pureBlack = prefs.pureBlack(),
                accent = prefs.accent(),
                style = prefs.widgetStyle(),
            )
        }

    fun singleWidgetState(appWidgetId: Int): Flow<SingleCityWidgetState> =
        dataStore.data.map { prefs ->
            val assigned = prefs.singleWidgetCities()[appWidgetId]
            val syncedCity =
                assigned?.let { target ->
                    // If user renamed this zone in the main list, keep the single widget synced unless distinct
                    prefs.cities().firstOrNull { it.zoneIdName == target.zoneIdName } ?: target
                }
            SingleCityWidgetState(
                city = syncedCity,
                showFlags = prefs.showFlags(),
                timeFormat = prefs.timeFormat(),
                themeMode = prefs.themeMode(),
                pureBlack = prefs.pureBlack(),
                accent = prefs.accent(),
                style = prefs.widgetStyle(),
            )
        }
}
