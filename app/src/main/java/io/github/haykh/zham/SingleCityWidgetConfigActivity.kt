package io.github.haykh.zham

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/**
 * Configuration Activity launched when the user places or reconfigures a [SingleCityWidget].
 */
class SingleCityWidgetConfigActivity : ComponentActivity() {
    private var appLanguage: AppLanguage = AppLanguage.EN

    override fun attachBaseContext(newBase: Context) {
        val resolved = AppLanguageResolver.resolveSystemPrimaryLanguage()
        appLanguage = resolved
        super.attachBaseContext(AppLanguageResolver.wrapContext(newBase, resolved))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        appLanguage = AppLanguageResolver.resolveSystemPrimaryLanguage()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appWidgetId =
            intent?.extras?.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val repo = SettingsRepository(applicationContext)

        setContent {
            val themeMode by repo.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val pureBlack by repo.pureBlack.collectAsState(initial = false)
            val accent by repo.accent.collectAsState(initial = DefaultAccent)
            val showFlags by repo.showFlags.collectAsState(initial = true)
            val isDark = themeMode.isDark(isSystemInDarkTheme())

            LaunchedEffect(isDark) {
                val barStyle =
                    if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            CompositionLocalProvider(
                LocalAppLanguage provides appLanguage,
                LocalAppLocale provides appLanguage.locale,
            ) {
                WorldClockTheme(themeMode = themeMode, pureBlack = pureBlack, accent = accent) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Scaffold { innerPadding ->
                            Surface(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                CityPickerContent(
                                    title = stringResource(R.string.picker_single_widget_title),
                                    existing = emptyList(),
                                    showFlags = showFlags,
                                    onPick = { city ->
                                        lifecycleScope.launch {
                                            repo.setSingleWidgetCity(appWidgetId, city)
                                            runCatching { SingleCityWidget().updateAll(applicationContext) }
                                            setResult(
                                                RESULT_OK,
                                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                                            )
                                            finish()
                                        }
                                    },
                                    onDismiss = { finish() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
