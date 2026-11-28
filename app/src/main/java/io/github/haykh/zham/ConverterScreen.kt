package io.github.haykh.zham

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

internal fun applyPickedTime(
    currentInstant: Instant,
    anchorZone: ZoneId,
    hour: Int,
    minute: Int,
): Instant {
    val anchorDate = currentInstant.atZone(anchorZone).toLocalDate()
    return ZonedDateTime.of(anchorDate, LocalTime.of(hour, minute, 0), anchorZone).toInstant()
}

internal fun applyPickedDate(
    currentInstant: Instant,
    anchorZone: ZoneId,
    pickedDate: LocalDate,
): Instant {
    val anchorTime = currentInstant.atZone(anchorZone).toLocalTime()
    return ZonedDateTime.of(pickedDate, anchorTime, anchorZone).toInstant()
}

internal fun is24HourFormat(pattern: String): Boolean {
    val unquoted = pattern.replace(Regex("'[^']*'"), "")
    return !unquoted.contains('h') && !unquoted.contains('K') && !unquoted.contains('a')
}

internal fun defaultConverterPair(
    cities: List<City>,
    localZoneId: ZoneId,
    language: AppLanguage,
): Pair<City, City> {
    val localZoneName = localZoneId.id
    val localCity =
        cities.firstOrNull { it.zoneIdName == localZoneName }
            ?: City(CityCatalog.defaultLabelForZone(localZoneName, language), localZoneName)

    val source = cities.firstOrNull() ?: localCity
    val target =
        if (source.zoneIdName != localZoneName) {
            localCity
        } else {
            cities.firstOrNull { it.zoneIdName != source.zoneIdName }
                ?: if (source.zoneIdName != "America/New_York") {
                    City(CityCatalog.defaultLabelForZone("America/New_York", language), "America/New_York")
                } else {
                    City(CityCatalog.defaultLabelForZone("UTC", language), "UTC")
                }
        }
    return source to target
}

/**
 * Style C Time Zone Converter ("时区换算"):
 * - Tactile Source ⇄ Target sculpted hardware selector bar (pick any global city) + 180° spin swap
 * - Unified Braun Dual-GMT Converter Instrument Card (day/night analog dials + date/time pickers + copy)
 * - Recessed Vernier ±12h tick slider
 * - Lower synchronized saved cities comparison rows with mini analog dials
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConverterScreen(
    cities: List<City>,
    timeFormat: String,
    showFlags: Boolean,
    onAddCity: (City) -> Unit = {},
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val locale = LocalAppLocale.current
    val localZone = remember { ZoneId.systemDefault() }

    val (defaultSource, defaultTarget) =
        remember(cities, localZone, language) {
            defaultConverterPair(cities, localZone, language)
        }

    var sourceZoneId by rememberSaveable { mutableStateOf<String?>(null) }
    var sourceLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var targetZoneId by rememberSaveable { mutableStateOf<String?>(null) }
    var targetLabel by rememberSaveable { mutableStateOf<String?>(null) }

    val sourceCity =
        remember(sourceZoneId, sourceLabel, cities, defaultSource) {
            val zId = sourceZoneId
            if (zId == null) {
                defaultSource
            } else {
                cities.firstOrNull { it.zoneIdName == zId }
                    ?: City(sourceLabel ?: City.defaultLabel(zId), zId)
            }
        }
    val targetCity =
        remember(targetZoneId, targetLabel, cities, defaultTarget) {
            val zId = targetZoneId
            if (zId == null) {
                defaultTarget
            } else {
                cities.firstOrNull { it.zoneIdName == zId }
                    ?: City(targetLabel ?: City.defaultLabel(zId), zId)
            }
        }

    var isLiveNow by rememberSaveable { mutableStateOf(true) }
    var anchorEpochSeconds by rememberSaveable { mutableLongStateOf(Instant.now().epochSecond) }
    var offsetMinutes by rememberSaveable { mutableFloatStateOf(0f) }
    var swapCount by remember { mutableIntStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapCount * 180f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "swapSpin",
    )

    LaunchedEffect(isLiveNow) {
        if (isLiveNow) {
            while (true) {
                anchorEpochSeconds = Instant.now().epochSecond
                delay((1000L - (System.currentTimeMillis() % 1000L)).coerceAtLeast(16L))
            }
        }
    }

    val displayedInstant = Instant.ofEpochSecond(anchorEpochSeconds).plusSeconds(offsetMinutes.toLong() * 60L)
    val scrubbed = ZonedDateTime.ofInstant(displayedInstant, localZone)
    val formatter = remember(timeFormat, locale) { Clocks.formatterOf(timeFormat, locale) }
    val datePattern = stringResource(R.string.date_pattern_converter)
    val dateFormatter = remember(datePattern, locale) { DateTimeFormatter.ofPattern(datePattern, locale) }

    val sourceZdt = scrubbed.withZoneSameInstant(sourceCity.zone)
    val targetZdt = scrubbed.withZoneSameInstant(targetCity.zone)
    val refDate = sourceZdt.toLocalDate()
    val targetDate = targetZdt.toLocalDate()
    val targetDayDiff = ChronoUnit.DAYS.between(refDate, targetDate)
    val pairDeltaMinutes = (targetZdt.offset.totalSeconds - sourceZdt.offset.totalSeconds) / 60

    val sourceDisplayName = CityCatalog.displayLabel(sourceCity, language)
    val targetDisplayName = CityCatalog.displayLabel(targetCity, language)
    val sourceUtc = Clocks.formatUtcOffset(sourceZdt.offset)
    val targetUtc = Clocks.formatUtcOffset(targetZdt.offset)
    val sourceFormattedTime = Clocks.format(sourceCity, scrubbed, formatter, language)
    val targetFormattedTime = Clocks.format(targetCity, scrubbed, formatter, language)
    val sourceFormattedDate = refDate.format(dateFormatter)
    val targetFormattedDate = targetDate.format(dateFormatter)

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showSourcePicker by remember { mutableStateOf(false) }
    var showTargetPicker by remember { mutableStateOf(false) }
    var showAddSavedPicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = LocalBraunColors.current.chassisBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding(),
        ) {
            // --- Style C Header ---
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.title_convert),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                BraunRecessedTray(cornerRadius = 50.dp) {
                    Text(
                        text =
                            stringResource(
                                if (isLiveNow) R.string.converter_tag_live else R.string.converter_tag_pinned,
                            ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Source ⇄ Target Hardware Selector Bar
                item(key = "city_pair_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CitySelectorKeycap(
                            caption = stringResource(R.string.converter_source_label),
                            city = sourceCity,
                            displayName = sourceDisplayName,
                            showFlags = showFlags,
                            onClick = { showSourcePicker = true },
                            modifier = Modifier.weight(1f),
                        )
                        BraunCircleButton(
                            onClick = {
                                swapCount += 1
                                val prevSource = sourceCity
                                val prevTarget = targetCity
                                sourceZoneId = prevTarget.zoneIdName
                                sourceLabel = prevTarget.label
                                targetZoneId = prevSource.zoneIdName
                                targetLabel = prevSource.label
                            },
                            icon = ZhamIcons.Convert,
                            contentDescription = stringResource(R.string.cd_swap_cities),
                            modifier = Modifier.rotate(swapRotation),
                        )
                        CitySelectorKeycap(
                            caption = stringResource(R.string.converter_target_label),
                            city = targetCity,
                            displayName = targetDisplayName,
                            showFlags = showFlags,
                            onClick = { showTargetPicker = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // 2. Unified Dual-GMT Precision Converter Instrument Card
                item(key = "conversion_card") {
                    val tapTimeDesc = stringResource(R.string.converter_tap_time_hint)
                    val deltaText =
                        if (pairDeltaMinutes == 0) {
                            stringResource(R.string.converter_same_time)
                        } else {
                            val sign = if (pairDeltaMinutes > 0) "+" else "-"
                            stringResource(
                                R.string.relative_hours_diff,
                                sign,
                                Clocks.formatHourDeltaMagnitude(pairDeltaMinutes),
                            )
                        }
                    val targetDayBadge =
                        when {
                            targetDayDiff > 0 -> stringResource(R.string.converter_day_plus, targetDayDiff)
                            targetDayDiff < 0 -> stringResource(R.string.converter_day_minus, targetDayDiff)
                            else -> null
                        }

                    BraunPanel(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        elevation = 5.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            // --- Upper Source Half ---
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                BraunAnalogDial(
                                    hour24 = sourceZdt.hour,
                                    minute = sourceZdt.minute,
                                    second = sourceZdt.second,
                                    isDaytime = sourceZdt.hour in 6..18,
                                    showSecondHand = false,
                                    modifier = Modifier.size(72.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.converter_source_prefix, "$sourceDisplayName · $sourceUtc"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 6.dp),
                                        )
                                        BraunPillButton(
                                            text = stringResource(R.string.action_now),
                                            enabled = !isLiveNow,
                                            onClick = {
                                                anchorEpochSeconds = Instant.now().epochSecond
                                                offsetMinutes = 0f
                                                isLiveNow = true
                                            },
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        modifier =
                                            Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(role = Role.Button) { showTimePicker = true }
                                                .semantics { contentDescription = tapTimeDesc }
                                                .padding(vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = sourceFormattedTime,
                                            style =
                                                MaterialTheme.typography.headlineLarge.copy(
                                                    fontFeatureSettings = "tnum",
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BraunPillButton(
                                    text = sourceFormattedDate,
                                    icon = ZhamIcons.Calendar,
                                    onClick = { showDatePicker = true },
                                )
                                BraunPillButton(
                                    text = stringResource(R.string.converter_set_time),
                                    icon = ZhamIcons.Clock,
                                    onClick = { showTimePicker = true },
                                )
                            }

                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(12.dp))

                            // --- Lower Recessed Converted Target Result Bay ---
                            BraunRecessedTray(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Signature Braun signal-orange vertical left accent bar
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(4.dp)
                                                .height(84.dp)
                                                .background(MaterialTheme.colorScheme.primary),
                                    )
                                    Row(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        BraunAnalogDial(
                                            hour24 = targetZdt.hour,
                                            minute = targetZdt.minute,
                                            second = targetZdt.second,
                                            isDaytime = targetZdt.hour in 6..18,
                                            showSecondHand = false,
                                            modifier = Modifier.size(62.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.converter_result_prefix, "$targetDisplayName · $targetUtc"),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = targetFormattedTime,
                                                style =
                                                    MaterialTheme.typography.headlineLarge.copy(
                                                        fontFeatureSettings = "tnum",
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = "$targetFormattedDate · $deltaText",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (targetDayBadge != null) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    ) {
                                                        Text(
                                                            text = targetDayBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        BraunCircleButton(
                                            onClick = {
                                                val summary =
                                                    "$sourceDisplayName $sourceFormattedDate $sourceFormattedTime → " +
                                                        "$targetDisplayName $targetFormattedDate $targetFormattedTime"
                                                copyConversionToClipboard(context, summary)
                                            },
                                            icon = ZhamIcons.Copy,
                                            contentDescription = stringResource(R.string.cd_copy_conversion),
                                            size = 38.dp,
                                            iconSize = 18.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Precision Vernier ±12h Slider
                item(key = "slider_block") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = formatScrubStatusLabel(isLiveNow = isLiveNow, offsetMin = offsetMinutes.toInt()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        BraunVernierSlider(
                            value = offsetMinutes,
                            onValueChange = {
                                isLiveNow = false
                                offsetMinutes = it
                            },
                            valueRange = -720f..720f,
                            steps = 95,
                        )
                    }
                }

                // 4. Synchronized Saved Cities Comparison List
                item(key = "saved_cities_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.converter_all_saved_cities),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { showAddSavedPicker = true }) {
                            Icon(ZhamIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_add_city))
                        }
                    }
                }

                items(cities, key = { it.zoneIdName }) { city ->
                    val cityZdt = scrubbed.withZoneSameInstant(city.zone)
                    val cityDate = cityZdt.toLocalDate()
                    val dayDiff = ChronoUnit.DAYS.between(refDate, cityDate)
                    val isSource = city.zoneIdName == sourceCity.zoneIdName
                    val isTarget = city.zoneIdName == targetCity.zoneIdName
                    val displayName = CityCatalog.displayLabel(city, language)
                    val utcLabel = Clocks.formatUtcOffset(cityZdt.offset)

                    BraunPanel(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        elevation = 3.dp,
                        onClick = {
                            sourceZoneId = city.zoneIdName
                            sourceLabel = city.label
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BraunAnalogDial(
                                hour24 = cityZdt.hour,
                                minute = cityZdt.minute,
                                second = cityZdt.second,
                                isDaytime = cityZdt.hour in 6..18,
                                showSecondHand = false,
                                modifier = Modifier.size(42.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (showFlags) {
                                        val flag = remember(city.zoneIdName) { Flags.emojiFor(city.zoneIdName) }
                                        Text(flag, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isSource) {
                                        RoleBadge(text = stringResource(R.string.converter_badge_source), primary = true)
                                    } else if (isTarget) {
                                        RoleBadge(text = stringResource(R.string.converter_badge_target), primary = false)
                                    }
                                }
                                Text(
                                    text = "${city.zone.id} · $utcLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                val badgeText =
                                    when {
                                        dayDiff > 0 -> stringResource(R.string.converter_day_plus, dayDiff)
                                        dayDiff < 0 -> stringResource(R.string.converter_day_minus, dayDiff)
                                        else -> " "
                                    }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = Clocks.format(city, scrubbed, formatter, language),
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
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = refDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        val updated = applyPickedDate(displayedInstant, sourceCity.zone, picked)
                        anchorEpochSeconds = updated.epochSecond
                        offsetMinutes = 0f
                        isLiveNow = false
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = dpState)
        }
    }

    if (showTimePicker) {
        ConverterTimePickerDialog(
            cityLabel = "$sourceDisplayName · $sourceFormattedDate",
            initialHour = sourceZdt.hour,
            initialMinute = sourceZdt.minute,
            is24Hour = is24HourFormat(timeFormat),
            onConfirm = { pickedHour, pickedMinute ->
                val updated = applyPickedTime(displayedInstant, sourceCity.zone, pickedHour, pickedMinute)
                anchorEpochSeconds = updated.epochSecond
                offsetMinutes = 0f
                isLiveNow = false
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }

    if (showSourcePicker) {
        CityPickerDialog(
            title = stringResource(R.string.converter_pick_source_title),
            existing = emptyList(),
            showFlags = showFlags,
            onPick = { picked ->
                sourceZoneId = picked.zoneIdName
                sourceLabel = picked.label
                showSourcePicker = false
            },
            onDismiss = { showSourcePicker = false },
        )
    }

    if (showTargetPicker) {
        CityPickerDialog(
            title = stringResource(R.string.converter_pick_target_title),
            existing = emptyList(),
            showFlags = showFlags,
            onPick = { picked ->
                targetZoneId = picked.zoneIdName
                targetLabel = picked.label
                showTargetPicker = false
            },
            onDismiss = { showTargetPicker = false },
        )
    }

    if (showAddSavedPicker) {
        CityPickerDialog(
            title = stringResource(R.string.picker_title),
            existing = cities,
            showFlags = showFlags,
            onPick = { picked ->
                onAddCity(picked)
                showAddSavedPicker = false
            },
            onDismiss = { showAddSavedPicker = false },
        )
    }
}

@Composable
private fun CitySelectorKeycap(
    caption: String,
    city: City,
    displayName: String,
    showFlags: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BraunPanel(
        modifier = modifier,
        cornerRadius = 16.dp,
        elevation = 3.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (showFlags) {
                        Text(
                            text = remember(city.zoneIdName) { Flags.emojiFor(city.zoneIdName) },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                ZhamIcons.ChevronDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun RoleBadge(
    text: String,
    primary: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color =
            if (primary) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color =
                if (primary) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

private fun copyConversionToClipboard(
    context: Context,
    summary: String,
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Zham Time Conversion", summary))
    Toast.makeText(context, context.getString(R.string.converter_copied_toast, summary), Toast.LENGTH_SHORT).show()
}

/** Style C Sculpted Braun Time Picker Modal Dialog (Clock Dial + Keyboard Input toggle). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConverterTimePickerDialog(
    cityLabel: String,
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val braun = LocalBraunColors.current
    val timePickerState =
        rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = is24Hour,
        )
    var useKeyboardInput by rememberSaveable { mutableStateOf(false) }

    val pickerColors =
        TimePickerDefaults.colors(
            clockDialColor = braun.recessedSurface,
            selectorColor = MaterialTheme.colorScheme.primary,
            containerColor = braun.panelTop,
            clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
            clockDialUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
            timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            timeSelectorUnselectedContainerColor = braun.recessedSurface,
            timeSelectorSelectedContentColor = MaterialTheme.colorScheme.primary,
            timeSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
        )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BraunPanel(
            modifier = Modifier.fillMaxWidth(0.90f),
            cornerRadius = 24.dp,
            elevation = 10.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = stringResource(R.string.converter_time_picker_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = cityLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BraunCircleButton(
                        onClick = { useKeyboardInput = !useKeyboardInput },
                        icon = if (useKeyboardInput) ZhamIcons.Clock else ZhamIcons.Keyboard,
                        contentDescription =
                            stringResource(
                                if (useKeyboardInput) {
                                    R.string.converter_switch_to_clock
                                } else {
                                    R.string.converter_switch_to_keyboard
                                },
                            ),
                        size = 40.dp,
                        iconSize = 19.dp,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (useKeyboardInput) {
                        TimeInput(state = timePickerState, colors = pickerColors)
                    } else {
                        TimePicker(state = timePickerState, colors = pickerColors)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    BraunPillButton(
                        text = stringResource(R.string.action_ok),
                        emphasized = true,
                        onClick = { onConfirm(timePickerState.hour, timePickerState.minute) },
                    )
                }
            }
        }
    }
}

@Composable
private fun formatScrubStatusLabel(
    isLiveNow: Boolean,
    offsetMin: Int,
): String {
    if (isLiveNow && offsetMin == 0) return stringResource(R.string.converter_now_live)
    if (offsetMin == 0) return stringResource(R.string.converter_custom_time_pinned)
    val sign = if (offsetMin < 0) "-" else "+"
    val a = abs(offsetMin)
    val h = a / 60
    val m = a % 60
    return when {
        h > 0 && m > 0 -> stringResource(R.string.converter_offset_hours_minutes, sign, h, m)
        h > 0 -> stringResource(R.string.converter_offset_hours_only, sign, h)
        else -> stringResource(R.string.converter_offset_minutes_only, sign, m)
    }
}
