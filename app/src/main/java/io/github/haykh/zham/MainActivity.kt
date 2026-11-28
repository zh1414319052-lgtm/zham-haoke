package io.github.haykh.zham

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val vm: WorldClockViewModel by viewModels()
    private var appLanguage by mutableStateOf(AppLanguage.EN)

    override fun attachBaseContext(newBase: Context) {
        val resolved = AppLanguageResolver.resolveSystemPrimaryLanguage()
        appLanguage = resolved
        super.attachBaseContext(AppLanguageResolver.wrapContext(newBase, resolved))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        appLanguage = AppLanguageResolver.resolveSystemPrimaryLanguage()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        vm.syncWidget()
        setContent {
            val cities by vm.cities.collectAsStateWithLifecycle()
            val timeFormat by vm.timeFormat.collectAsStateWithLifecycle()
            val showFlags by vm.showFlags.collectAsStateWithLifecycle()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val pureBlack by vm.pureBlack.collectAsStateWithLifecycle()
            val accent by vm.accent.collectAsStateWithLifecycle()
            val widgetStyle by vm.widgetStyle.collectAsStateWithLifecycle()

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
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = LocalBraunColors.current.chassisBg,
                    ) {
                        WorldClockApp(
                            cities = cities,
                            onAddCity = vm::addCity,
                            onRemoveCity = vm::removeCity,
                            onRestoreCity = vm::restoreCity,
                            onRenameCity = vm::renameCity,
                            onReorder = vm::saveOrder,
                            themeMode = themeMode,
                            pureBlack = pureBlack,
                            accent = accent,
                            onSetTheme = vm::setThemeMode,
                            onSetPureBlack = vm::setPureBlack,
                            onSetAccent = vm::setAccent,
                            showFlags = showFlags,
                            timeFormat = timeFormat,
                            onSetShowFlags = vm::setShowFlags,
                            onSetTimeFormat = vm::setTimeFormat,
                            widgetStyle = widgetStyle,
                            onSetWidgetStyle = vm::setWidgetStyle,
                            onRestoreDefaults = vm::restoreDefaults,
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val latest = AppLanguageResolver.resolveSystemPrimaryLanguage()
        if (latest != appLanguage) {
            appLanguage = latest
            recreate()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val latest = AppLanguageResolver.resolveSystemPrimaryLanguage()
        if (latest != appLanguage) {
            appLanguage = latest
            recreate()
        }
    }
}

/** Main app shell featuring Style C's tactile 2-keycap hardware bottom bar. */
@Composable
fun WorldClockApp(
    cities: List<City>,
    onAddCity: (City) -> Unit,
    onRemoveCity: (City, (Int, City) -> Unit) -> Unit,
    onRestoreCity: (Int, City) -> Unit,
    onRenameCity: (City, String) -> Unit,
    onReorder: (List<City>) -> Unit,
    themeMode: ThemeMode,
    pureBlack: Boolean,
    accent: Color,
    onSetTheme: (ThemeMode) -> Unit,
    onSetPureBlack: (Boolean) -> Unit,
    onSetAccent: (Color) -> Unit,
    showFlags: Boolean,
    timeFormat: String,
    onSetShowFlags: (Boolean) -> Unit,
    onSetTimeFormat: (String) -> Unit,
    widgetStyle: WidgetStyle,
    onSetWidgetStyle: (WidgetStyle) -> Unit,
    onRestoreDefaults: () -> Unit,
) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: "clocks"
    val showBottomBar = route == "clocks" || route == "convert"

    Scaffold(
        containerColor = LocalBraunColors.current.chassisBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                BraunHardwareBottomBar(
                    selectedRoute = route,
                    clocksLabel = stringResource(R.string.tab_clocks),
                    convertLabel = stringResource(R.string.tab_convert),
                    onSelectClocks = {
                        nav.navigate("clocks") {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onSelectConvert = {
                        nav.navigate("convert") {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "clocks",
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(140)) },
        ) {
            composable("clocks") {
                WorldClockScreen(
                    cities = cities,
                    onAddCity = onAddCity,
                    onRemoveCity = onRemoveCity,
                    onRestoreCity = onRestoreCity,
                    onRenameCity = onRenameCity,
                    onReorder = onReorder,
                    showFlags = showFlags,
                    timeFormat = timeFormat,
                    onOpenSettings = { nav.navigate("settings") { launchSingleTop = true } },
                )
            }
            composable("convert") {
                ConverterScreen(
                    cities = cities,
                    timeFormat = timeFormat,
                    showFlags = showFlags,
                    onAddCity = onAddCity,
                )
            }
            composable("settings") {
                SettingsScreen(
                    cities = cities,
                    themeMode = themeMode,
                    pureBlack = pureBlack,
                    accent = accent,
                    showFlags = showFlags,
                    timeFormat = timeFormat,
                    widgetStyle = widgetStyle,
                    onSetTheme = onSetTheme,
                    onSetPureBlack = onSetPureBlack,
                    onSetAccent = onSetAccent,
                    onSetShowFlags = onSetShowFlags,
                    onSetTimeFormat = onSetTimeFormat,
                    onSetWidgetStyle = onSetWidgetStyle,
                    onRestoreDefaults = onRestoreDefaults,
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}

/**
 * Style C Homepage ("世界时钟"):
 * - Industrial top bar with engraved date tag & two circular sculpted hardware buttons (+ / Settings)
 * - Upper Dual-GMT side-by-side large Braun analog dial cards for the top 2 cities
 * - Lower sculpted precision rows with day/night mini analog dials, swipe-to-delete + Undo, and drag reorder
 */
@Composable
fun WorldClockScreen(
    cities: List<City>,
    onAddCity: (City) -> Unit,
    onRemoveCity: (City, (Int, City) -> Unit) -> Unit,
    onRestoreCity: (Int, City) -> Unit,
    onRenameCity: (City, String) -> Unit,
    onReorder: (List<City>) -> Unit,
    showFlags: Boolean,
    timeFormat: String,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val locale = LocalAppLocale.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay((1000L - (System.currentTimeMillis() % 1000L)).coerceAtLeast(16L))
        }
    }

    var items by remember(cities) { mutableStateOf(cities) }
    val lazyListState = rememberLazyListState()
    val reorderableState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            val fromIndex = items.indexOfFirst { it.zoneIdName == from.key }
            val toIndex = items.indexOfFirst { it.zoneIdName == to.key }
            if (fromIndex != -1 && toIndex != -1) {
                items = items.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            }
        }

    val formatter = remember(timeFormat, locale) { Clocks.formatterOf(timeFormat, locale) }
    val datePattern = stringResource(R.string.date_pattern_converter)
    val dateFormatter = remember(datePattern, locale) { DateTimeFormatter.ofPattern(datePattern, locale) }
    var showPicker by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<City?>(null) }

    val triggerDeleteWithUndo: (City) -> Unit = { city ->
        onRemoveCity(city) { removedIndex, removedCity ->
            val displayName = CityCatalog.displayLabel(removedCity, language)
            val msg = context.getString(R.string.snackbar_city_removed, displayName)
            val undoLabel = context.getString(R.string.action_undo)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result =
                    snackbarHostState.showSnackbar(
                        message = msg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                if (result == SnackbarResult.ActionPerformed) {
                    onRestoreCity(removedIndex, removedCity)
                }
            }
        }
    }

    Scaffold(
        containerColor = LocalBraunColors.current.chassisBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding(),
        ) {
            // --- Style C Industrial Top Bar ---
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.title_world_clock),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BraunRecessedTray(cornerRadius = 50.dp) {
                        Text(
                            text = now.toLocalDate().format(dateFormatter),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BraunCircleButton(
                        onClick = { showPicker = true },
                        icon = ZhamIcons.Add,
                        contentDescription = stringResource(R.string.action_add_city),
                    )
                    BraunCircleButton(
                        onClick = onOpenSettings,
                        icon = ZhamIcons.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                    )
                }
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BraunPanel(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BraunAnalogDial(
                                hour24 = now.hour,
                                minute = now.minute,
                                second = now.second,
                                isDaytime = now.hour in 6..18,
                                showSecondHand = true,
                                modifier = Modifier.size(96.dp),
                            )
                            Text(
                                text = stringResource(R.string.empty_clocks_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.empty_clocks_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            BraunPillButton(
                                text = stringResource(R.string.action_add_city),
                                icon = ZhamIcons.Add,
                                emphasized = true,
                                onClick = { showPicker = true },
                            )
                        }
                    }
                }
            } else {
                val useDualGmtHero = items.size >= 2
                val heroCities = if (useDualGmtHero) items.take(2) else emptyList()
                val listCities = if (useDualGmtHero) items.drop(2) else items

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (useDualGmtHero) {
                        item(key = "dual_gmt_hero") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                heroCities.forEach { heroCity ->
                                    DualGmtDialCard(
                                        city = heroCity,
                                        now = now,
                                        formatter = formatter,
                                        showFlags = showFlags,
                                        onClick = { renaming = heroCity },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    items(listCities, key = { it.zoneIdName }) { city ->
                        ReorderableItem(reorderableState, key = city.zoneIdName) { _ ->
                            SwipeableClockRow(
                                city = city,
                                now = now,
                                formatter = formatter,
                                showFlags = showFlags,
                                onRemove = { triggerDeleteWithUndo(city) },
                                onEdit = { renaming = city },
                                handleModifier = Modifier.draggableHandle(onDragStopped = { onReorder(items) }),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        CityPickerDialog(
            title = stringResource(R.string.picker_title),
            existing = cities,
            showFlags = showFlags,
            onPick = { city ->
                onAddCity(city)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }

    renaming?.let { city ->
        RenameCityDialog(
            city = city,
            onRename = { label ->
                onRenameCity(city, label)
                renaming = null
            },
            onDelete = {
                triggerDeleteWithUndo(city)
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }
}

/**
 * Large Dual-GMT Sculpted Analog + Digital Card (top pair on Style C Homepage).
 */
@Composable
private fun DualGmtDialCard(
    city: City,
    now: ZonedDateTime,
    formatter: DateTimeFormatter,
    showFlags: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalAppLanguage.current
    val displayName = CityCatalog.displayLabel(city, language)
    val localZone = remember { ZoneId.systemDefault() }
    val cityZdt = now.withZoneSameInstant(city.zone)
    val rel = remember(city.zoneIdName, now.minute, now.hour, now.dayOfYear) {
        Clocks.relativeInfo(city.zone, localZone, now)
    }
    val dayText =
        when {
            rel.dayDiff > 0 -> stringResource(R.string.relative_tomorrow)
            rel.dayDiff < 0 -> stringResource(R.string.relative_yesterday)
            else -> stringResource(R.string.relative_today)
        }
    val subtitle =
        if (rel.deltaMinutes == 0) {
            "$dayText · ${rel.utcOffsetLabel}"
        } else {
            val sign = if (rel.deltaMinutes > 0) "+" else "-"
            "$dayText · ${sign}${Clocks.formatHourDeltaMagnitude(rel.deltaMinutes)}h · ${rel.utcOffsetLabel}"
        }
    val headerLabel =
        if (rel.deltaMinutes == 0) {
            "$displayName · ${stringResource(R.string.relative_local)}"
        } else {
            displayName
        }

    BraunPanel(
        modifier = modifier,
        cornerRadius = 20.dp,
        elevation = 5.dp,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (showFlags) {
                    val flag = remember(city.zoneIdName) { Flags.emojiFor(city.zoneIdName) }
                    Text(flag, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            BraunAnalogDial(
                hour24 = cityZdt.hour,
                minute = cityZdt.minute,
                second = cityZdt.second,
                isDaytime = rel.isDaytime,
                showSecondHand = true,
                modifier = Modifier.size(124.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = Clocks.format(city, now, formatter, language),
                style =
                    MaterialTheme.typography.headlineSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Style C Sculpted Precision City Row with day/night mini analog dial + tabular digital readout.
 */
@Composable
fun ClockRow(
    city: City,
    now: ZonedDateTime,
    formatter: DateTimeFormatter,
    showFlags: Boolean,
    onClick: () -> Unit,
    handleModifier: Modifier,
) {
    val language = LocalAppLanguage.current
    val displayName = CityCatalog.displayLabel(city, language)
    val localZone = remember { ZoneId.systemDefault() }
    val cityZdt = now.withZoneSameInstant(city.zone)
    val rel = remember(city.zoneIdName, now.minute, now.hour, now.dayOfYear) {
        Clocks.relativeInfo(city.zone, localZone, now)
    }
    val dayText =
        when {
            rel.dayDiff > 0 -> stringResource(R.string.relative_tomorrow)
            rel.dayDiff < 0 -> stringResource(R.string.relative_yesterday)
            else -> stringResource(R.string.relative_today)
        }
    val offsetText =
        if (rel.deltaMinutes == 0) {
            stringResource(R.string.relative_local)
        } else {
            val sign = if (rel.deltaMinutes > 0) "+" else "-"
            "${sign}${Clocks.formatHourDeltaMagnitude(rel.deltaMinutes)}h"
        }

    BraunPanel(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        elevation = 3.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Mini day/night Braun analog dial doubles as the drag-reorder handle
            Box(
                modifier = handleModifier.size(46.dp),
                contentAlignment = Alignment.Center,
            ) {
                BraunAnalogDial(
                    hour24 = cityZdt.hour,
                    minute = cityZdt.minute,
                    second = cityZdt.second,
                    isDaytime = rel.isDaytime,
                    showSecondHand = false,
                    modifier = Modifier.size(44.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showFlags) {
                        val flag = remember(city.zoneIdName) { Flags.emojiFor(city.zoneIdName) }
                        Text(flag, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$dayText · $offsetText · ${rel.utcOffsetLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = Clocks.format(city, now, formatter, language),
                style =
                    MaterialTheme.typography.headlineSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                    ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun SwipeableClockRow(
    city: City,
    now: ZonedDateTime,
    formatter: DateTimeFormatter,
    showFlags: Boolean,
    onRemove: () -> Unit,
    onEdit: () -> Unit,
    handleModifier: Modifier,
) {
    val language = LocalAppLanguage.current
    val displayName = CityCatalog.displayLabel(city, language)
    val density = LocalDensity.current
    val actionWidth = 88.dp
    val actionWidthPx = with(density) { actionWidth.toPx() }
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.errorContainer),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    onRemove()
                    scope.launch { offsetX.animateTo(0f) }
                },
                modifier = Modifier.width(actionWidth),
            ) {
                Icon(
                    ZhamIcons.Delete,
                    contentDescription = stringResource(R.string.cd_delete_city, displayName),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state =
                            rememberDraggableState { delta ->
                                scope.launch {
                                    offsetX.snapTo((offsetX.value + delta).coerceIn(-actionWidthPx, 0f))
                                }
                            },
                        onDragStopped = {
                            val target = if (offsetX.value <= -actionWidthPx / 2f) -actionWidthPx else 0f
                            scope.launch { offsetX.animateTo(target) }
                        },
                    ),
        ) {
            ClockRow(
                city = city,
                now = now,
                formatter = formatter,
                showFlags = showFlags,
                onClick = {
                    if (offsetX.value != 0f) scope.launch { offsetX.animateTo(0f) } else onEdit()
                },
                handleModifier = handleModifier,
            )
        }
    }
}

@Composable
fun CityPickerDialog(
    title: String,
    existing: List<City>,
    showFlags: Boolean = true,
    onPick: (City) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BraunPanel(
            modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 600.dp),
            cornerRadius = 24.dp,
            elevation = 10.dp,
        ) {
            CityPickerContent(
                title = title,
                existing = existing,
                showFlags = showFlags,
                onPick = onPick,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
fun CityPickerContent(
    title: String,
    existing: List<City>,
    showFlags: Boolean = true,
    onPick: (City) -> Unit,
    onDismiss: (() -> Unit)? = null,
) {
    val language = LocalAppLanguage.current
    val locale = LocalAppLocale.current
    val now = remember { ZonedDateTime.now() }
    val previewFormatter = remember(locale) { Clocks.formatterOf("HH:mm", locale) }

    var query by remember { mutableStateOf("") }
    val allZones = remember { ZoneId.getAvailableZoneIds() }
    val existingIds = remember(existing) { existing.map { it.zoneIdName }.toSet() }
    val items =
        remember(query, allZones, language) {
            CityCatalog.search(query, allZones, language, now.toInstant())
        }
    val popularItems = remember(items, query) { if (query.isBlank()) items.filter { it.isPopular } else emptyList() }
    val otherItems = remember(items, query) { if (query.isBlank()) items.filterNot { it.isPopular } else items }

    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (onDismiss != null) {
                BraunCircleButton(
                    onClick = onDismiss,
                    icon = ZhamIcons.Close,
                    contentDescription = stringResource(R.string.action_close),
                    size = 38.dp,
                    iconSize = 18.dp,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Style C Recessed Machined Search Input
        BraunRecessedTray(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    ZhamIcons.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.picker_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle =
                            MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            ZhamIcons.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.picker_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            ) {
                if (popularItems.isNotEmpty()) {
                    item(key = "header_popular") {
                        Text(
                            text = stringResource(R.string.picker_popular_section),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                        )
                    }
                    items(popularItems, key = { "pop_${it.zoneIdName}" }) { item ->
                        PickerCityRow(
                            item = item,
                            alreadyAdded = item.zoneIdName in existingIds,
                            showFlags = showFlags,
                            now = now,
                            formatter = previewFormatter,
                            onClick = { onPick(City(label = item.displayName, zoneIdName = item.zoneIdName)) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    }
                    item(key = "header_all") {
                        Text(
                            text = stringResource(R.string.picker_all_zones_section),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp, start = 4.dp),
                        )
                    }
                } else if (query.isNotBlank()) {
                    item(key = "header_results") {
                        Text(
                            text = stringResource(R.string.picker_search_results),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                        )
                    }
                }

                items(otherItems, key = { "zone_${it.zoneIdName}" }) { item ->
                    PickerCityRow(
                        item = item,
                        alreadyAdded = item.zoneIdName in existingIds,
                        showFlags = showFlags,
                        now = now,
                        formatter = previewFormatter,
                        onClick = { onPick(City(label = item.displayName, zoneIdName = item.zoneIdName)) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
private fun PickerCityRow(
    item: PickerCityItem,
    alreadyAdded: Boolean,
    showFlags: Boolean,
    now: ZonedDateTime,
    formatter: DateTimeFormatter,
    onClick: () -> Unit,
) {
    val language = LocalAppLanguage.current
    val zoneTime =
        remember(item.zoneIdName, now.minute) {
            val z = runCatching { ZoneId.of(item.zoneIdName) }.getOrNull()
            if (z != null) Clocks.formatInstant(z, now, formatter, language) else "--:--"
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !alreadyAdded, onClick = onClick)
                .alpha(if (alreadyAdded) 0.52f else 1f)
                .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showFlags) {
                val flag = remember(item.zoneIdName) { Flags.emojiFor(item.zoneIdName) }
                Text(flag, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        if (alreadyAdded) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    ZhamIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.picker_added_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = zoneTime,
                    style =
                        MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold,
                        ),
                    maxLines = 1,
                )
                Text(
                    text = item.utcOffset,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Style C Rename & Quick-Remove City Dialog. */
@Composable
fun RenameCityDialog(
    city: City,
    onRename: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val language = LocalAppLanguage.current
    val defaultLabel = remember(city.zoneIdName, language) {
        CityCatalog.defaultLabelForZone(city.zoneIdName, language)
    }
    val initialText = remember(city, language) { CityCatalog.displayLabel(city, language) }
    var name by remember { mutableStateOf(TextFieldValue(initialText, TextRange(0, initialText.length))) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Dialog(onDismissRequest = onDismiss) {
        BraunPanel(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            elevation = 10.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    text = stringResource(R.string.rename_city_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.rename_city_label)) },
                    placeholder = { Text(defaultLabel) },
                    supportingText = { Text(city.zoneIdName) },
                    trailingIcon = {
                        if (name.text != defaultLabel) {
                            IconButton(
                                onClick = { name = TextFieldValue(defaultLabel, TextRange(defaultLabel.length)) },
                            ) {
                                Icon(
                                    ZhamIcons.Restore,
                                    contentDescription = stringResource(R.string.cd_restore_default_name),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onRename(name.text) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Text(
                                text = stringResource(R.string.action_remove),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        BraunPillButton(
                            text = stringResource(R.string.action_save),
                            emphasized = true,
                            onClick = { onRename(name.text) },
                        )
                    }
                }
            }
        }
    }
}
