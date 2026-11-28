package io.github.haykh.zham

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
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
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

class WorldClockWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val repo = SettingsRepository(context)
        val initial = repo.widgetState.first()
        provideContent {
            val state by repo.widgetState.collectAsState(initial)
            WidgetContent(state)
        }
    }
}

@Composable
private fun WidgetContent(state: WidgetState) {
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

    val openApp = actionStartActivity<MainActivity>()

    Box(modifier = GlanceModifier.fillMaxSize().clickable(openApp)) {
        AndroidRemoteViews(
            modifier = GlanceModifier.fillMaxSize(),
            remoteViews = widgetFrame(rawContext, background.copy(alpha = state.style.backgroundAlpha), state.style.frost),
        )
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(12.dp),
            contentAlignment = if (state.cities.isEmpty()) Alignment.Center else Alignment.TopStart,
        ) {
            if (state.cities.isEmpty()) {
                Text(
                    text = localizedContext.getString(R.string.widget_empty_hint),
                    style = TextStyle(color = ColorProvider(labelColor), fontSize = 14.sp),
                )
            } else {
                LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                    items(state.cities) { city ->
                        val displayName = CityCatalog.displayLabel(city, language)
                        val label =
                            if (state.showFlags) "${Flags.emojiFor(city.zoneIdName)} $displayName" else displayName
                        AndroidRemoteViews(
                            modifier = GlanceModifier.fillMaxWidth().clickable(openApp),
                            remoteViews =
                                RemoteViews(rawContext.packageName, R.layout.widget_row).apply {
                                    setTextViewText(R.id.row_label, label)
                                    setTextColor(R.id.row_label, labelColor.toArgb())
                                    setString(R.id.row_clock, "setTimeZone", city.zone.id)
                                    setCharSequence(R.id.row_clock, "setFormat12Hour", minutePattern)
                                    setCharSequence(R.id.row_clock, "setFormat24Hour", minutePattern)
                                    setTextColor(R.id.row_clock, clockColor.toArgb())
                                },
                        )
                    }
                }
            }
        }
    }
}

/**
 * The widget's rounded background (see widget_frame.xml): [tint] fill, plus the frosted-glass
 * layers (sheen, grain, rim) with their opacity scaled by [frost] (0..1; 0 hides them).
 */
internal fun widgetFrame(
    context: Context,
    tint: Color,
    frost: Float,
): RemoteViews =
    RemoteViews(context.packageName, R.layout.widget_frame).apply {
        setInt(R.id.frame_tint, "setBackgroundColor", tint.toArgb())
        val glass = if (frost > 0f) View.VISIBLE else View.GONE
        val alpha = (frost.coerceIn(0f, 1f) * 255).roundToInt()
        for (layer in intArrayOf(R.id.glass_sheen, R.id.glass_grain, R.id.glass_edge)) {
            setViewVisibility(layer, glass)
            setInt(layer, "setImageAlpha", alpha)
        }
    }
