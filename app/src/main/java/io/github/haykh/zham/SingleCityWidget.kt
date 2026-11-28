package io.github.haykh.zham

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first

/**
 * Compact 1×1 / 2×1 single-city home-screen widget (upstream Issue #6).
 * Each placed widget stores its own selected timezone while inheriting the app's widget style.
 */
class SingleCityWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val repo = SettingsRepository(context)
        val initial = repo.singleWidgetState(appWidgetId).first()
        provideContent {
            val state by repo.singleWidgetState(appWidgetId).collectAsState(initial)
            SingleCityWidgetContent(appWidgetId = appWidgetId, state = state)
        }
    }
}

@Composable
private fun SingleCityWidgetContent(
    appWidgetId: Int,
    state: SingleCityWidgetState,
) {
    val rawContext = LocalContext.current
    val language = AppLanguageResolver.resolveSystemPrimaryLanguage()
    val localizedContext = AppLanguageResolver.wrapContext(rawContext, language)

    val systemDark =
        (rawContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val dark = state.themeMode.isDark(systemDark)
    val background = state.style.backgroundColor ?: widgetThemeSurface(dark, state.pureBlack)
    val onBackground = textColorOn(background)
    val accent = readableAccent(state.accent, background, onBackground)
    val labelColor = state.style.labelColor.resolve(onBackground, accent)
    val clockColor = state.style.timeColor.resolve(onBackground, accent)
    val minutePattern = Clocks.sanitizeWidgetMinutePattern(state.timeFormat)

    val city = state.city
    val tapAction =
        if (city != null) {
            actionStartActivity<MainActivity>()
        } else {
            val configIntent =
                Intent(rawContext, SingleCityWidgetConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            actionStartActivity(configIntent)
        }

    Box(
        modifier = GlanceModifier.fillMaxSize().clickable(tapAction),
        contentAlignment = Alignment.Center,
    ) {
        AndroidRemoteViews(
            modifier = GlanceModifier.fillMaxSize(),
            remoteViews = widgetFrame(rawContext, background.copy(alpha = state.style.backgroundAlpha), state.style.frost),
        )
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (city == null) {
                Text(
                    text = localizedContext.getString(R.string.widget_single_unconfigured),
                    style = TextStyle(color = ColorProvider(labelColor), fontSize = 13.sp),
                )
            } else {
                val displayName = CityCatalog.displayLabel(city, language)
                val label =
                    if (state.showFlags) "${Flags.emojiFor(city.zoneIdName)} $displayName" else displayName
                AndroidRemoteViews(
                    modifier = GlanceModifier.fillMaxSize().clickable(tapAction),
                    remoteViews =
                        RemoteViews(rawContext.packageName, R.layout.widget_single).apply {
                            setTextViewText(R.id.single_label, label)
                            setTextColor(R.id.single_label, labelColor.toArgb())
                            setString(R.id.single_clock, "setTimeZone", city.zone.id)
                            setCharSequence(R.id.single_clock, "setFormat12Hour", minutePattern)
                            setCharSequence(R.id.single_clock, "setFormat24Hour", minutePattern)
                            setTextColor(R.id.single_clock, clockColor.toArgb())
                            setInt(R.id.single_accent_bar, "setBackgroundColor", accent.toArgb())
                        },
                )
            }
        }
    }
}
