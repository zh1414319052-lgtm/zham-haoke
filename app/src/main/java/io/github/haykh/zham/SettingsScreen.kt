package io.github.haykh.zham

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import java.time.ZonedDateTime
import kotlin.math.roundToInt

private const val HAOKE_TOOLS_URL = "https://haoke.org"
private const val UPSTREAM_GITHUB_URL = "https://github.com/haykh/zham"

/**
 * Style C Dedicated Settings Screen ("设置"):
 * Tactile sculpted Braun instrument section cards, mechanical switches, rocker segments,
 * precision color swatches, live miniature widget preview, and About / Haoke Tools attribution.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    cities: List<City>,
    themeMode: ThemeMode,
    pureBlack: Boolean,
    accent: Color,
    showFlags: Boolean,
    timeFormat: String,
    widgetStyle: WidgetStyle,
    onSetTheme: (ThemeMode) -> Unit,
    onSetPureBlack: (Boolean) -> Unit,
    onSetAccent: (Color) -> Unit,
    onSetShowFlags: (Boolean) -> Unit,
    onSetTimeFormat: (String) -> Unit,
    onSetWidgetStyle: (WidgetStyle) -> Unit,
    onRestoreDefaults: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val locale = LocalAppLocale.current
    val now = remember { ZonedDateTime.now() }

    var showLicense by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showBgPicker by remember { mutableStateOf(false) }

    val isDark = themeMode.isDark(isSystemInDarkTheme())
    val autoWidgetBackground = widgetThemeSurface(isDark, pureBlack)

    val isPreset = timeFormat in timeFormatPresets
    var customModeActive by remember(isPreset) { mutableStateOf(!isPreset) }
    var customDraft by remember(timeFormat) { mutableStateOf(timeFormat) }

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
            // --- Style C Top Header ---
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BraunCircleButton(
                    onClick = onBack,
                    icon = ZhamIcons.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                )
                Text(
                    text = stringResource(R.string.title_settings),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // --- Section 1: Display & Format ---
                BraunSectionCard(title = stringResource(R.string.settings_section_display)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_show_flags),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.settings_show_flags_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BraunToggleSwitch(checked = showFlags, onCheckedChange = onSetShowFlags)
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.settings_time_format),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))

                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                    ) {
                        val presetDisplay =
                            if (customModeActive) {
                                stringResource(R.string.settings_custom)
                            } else {
                                Clocks.formatInstant(
                                    now.zone,
                                    now,
                                    Clocks.formatterOf(timeFormat, locale),
                                    language,
                                )
                            }
                        OutlinedTextField(
                            value = presetDisplay,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.settings_preset)) },
                            trailingIcon = {
                                Icon(
                                    ZhamIcons.ChevronDown,
                                    contentDescription = null,
                                    modifier = Modifier.rotate(if (expanded) 180f else 0f),
                                )
                            },
                            modifier =
                                Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            timeFormatPresets.forEach { pattern ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            Clocks.formatInstant(
                                                now.zone,
                                                now,
                                                Clocks.formatterOf(pattern, locale),
                                                language,
                                            ),
                                        )
                                    },
                                    onClick = {
                                        customModeActive = false
                                        customDraft = pattern
                                        onSetTimeFormat(pattern)
                                        expanded = false
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_custom_ellipsis)) },
                                onClick = {
                                    customModeActive = true
                                    val seed = if (timeFormat in timeFormatPresets) "EEE HH:mm" else timeFormat
                                    customDraft = seed
                                    onSetTimeFormat(seed)
                                    expanded = false
                                },
                            )
                        }
                    }

                    if (customModeActive) {
                        Spacer(Modifier.height(8.dp))
                        val valid = remember(customDraft, locale) { Clocks.isValidPattern(customDraft, locale) }
                        OutlinedTextField(
                            value = customDraft,
                            onValueChange = { next ->
                                customDraft = next
                                if (Clocks.isValidPattern(next, locale)) {
                                    onSetTimeFormat(next)
                                }
                            },
                            label = { Text(stringResource(R.string.settings_custom_pattern)) },
                            singleLine = true,
                            isError = !valid,
                            supportingText = {
                                Text(
                                    if (valid) {
                                        val preview =
                                            Clocks.formatInstant(
                                                now.zone,
                                                now,
                                                Clocks.formatterOf(customDraft, locale),
                                                language,
                                            )
                                        stringResource(R.string.settings_custom_preview, preview)
                                    } else {
                                        stringResource(R.string.settings_invalid_pattern)
                                    },
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // --- Section 2: Appearance ---
                BraunSectionCard(title = stringResource(R.string.settings_section_appearance)) {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    BraunSegmentedRocker(
                        options = ThemeMode.entries,
                        selected = themeMode,
                        labelOf = { stringResource(it.labelRes) },
                        onSelect = onSetTheme,
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_pure_black),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.settings_pure_black_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BraunToggleSwitch(
                            checked = pureBlack,
                            onCheckedChange = onSetPureBlack,
                            enabled = themeMode != ThemeMode.LIGHT,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.settings_accent),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    ColorChooser(
                        selected = accent,
                        showPicker = showPicker,
                        onShowPickerChange = { showPicker = it },
                        onSelect = { it?.let(onSetAccent) },
                    )
                }

                // --- Section 3: Home-Screen Widget ---
                BraunSectionCard(title = stringResource(R.string.settings_section_widget)) {
                    WidgetLivePreview(
                        cities = cities,
                        showFlags = showFlags,
                        timeFormat = timeFormat,
                        autoBackground = autoWidgetBackground,
                        accent = accent,
                        style = widgetStyle,
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.settings_widget_bg_color),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    ColorChooser(
                        selected = widgetStyle.backgroundColor,
                        autoColor = autoWidgetBackground,
                        showPicker = showBgPicker,
                        onShowPickerChange = { showBgPicker = it },
                        onSelect = { onSetWidgetStyle(widgetStyle.copy(backgroundColor = it)) },
                    )

                    Spacer(Modifier.height(14.dp))
                    PercentSlider(
                        title = stringResource(R.string.settings_widget_bg_transparency),
                        value = 1f - widgetStyle.backgroundAlpha,
                        onValueChangeFinished = { onSetWidgetStyle(widgetStyle.copy(backgroundAlpha = 1f - it)) },
                    )
                    Spacer(Modifier.height(8.dp))
                    PercentSlider(
                        title = stringResource(R.string.settings_widget_frost),
                        subtitle = stringResource(R.string.settings_widget_frost_subtitle),
                        value = widgetStyle.frost,
                        onValueChangeFinished = { onSetWidgetStyle(widgetStyle.copy(frost = it)) },
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.settings_widget_city_names),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    BraunSegmentedRocker(
                        options = WidgetTextColor.entries,
                        selected = widgetStyle.labelColor,
                        labelOf = { stringResource(it.labelRes) },
                        onSelect = { onSetWidgetStyle(widgetStyle.copy(labelColor = it)) },
                    )

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.settings_widget_times),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    BraunSegmentedRocker(
                        options = WidgetTextColor.entries,
                        selected = widgetStyle.timeColor,
                        labelOf = { stringResource(it.labelRes) },
                        onSelect = { onSetWidgetStyle(widgetStyle.copy(timeColor = it)) },
                    )
                }

                // --- Section 4: About & Reset ---
                BraunSectionCard(title = stringResource(R.string.settings_section_about)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_community_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    AboutActionRow(
                        title = stringResource(R.string.about_haoke_tools),
                        subtitle = stringResource(R.string.about_haoke_tools_subtitle),
                        icon = ZhamIcons.OpenExternal,
                        onClick = { openExternalUrl(context, HAOKE_TOOLS_URL) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutActionRow(
                        title = stringResource(R.string.about_upstream_github),
                        subtitle = stringResource(R.string.about_upstream_github_subtitle),
                        icon = ZhamIcons.OpenExternal,
                        onClick = { openExternalUrl(context, UPSTREAM_GITHUB_URL) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutActionRow(
                        title = stringResource(R.string.about_license),
                        subtitle = "GNU General Public License v3.0",
                        icon = ZhamIcons.Info,
                        onClick = { showLicense = true },
                    )

                    Spacer(Modifier.height(12.dp))
                    BraunRecessedTray(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { confirmRestore = true },
                        cornerRadius = 12.dp,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(ZhamIcons.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_restore_defaults),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text(stringResource(R.string.restore_dialog_title)) },
            text = { Text(stringResource(R.string.restore_dialog_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showPicker = false
                    showBgPicker = false
                    customModeActive = false
                    onRestoreDefaults()
                    confirmRestore = false
                }) { Text(stringResource(R.string.action_restore)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showLicense) {
        AlertDialog(
            onDismissRequest = { showLicense = false },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
            title = { Text(stringResource(R.string.license_dialog_title)) },
            text = {
                Text(
                    text = LICENSE_TEXT,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
        )
    }
}

@Composable
private fun BraunSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
        )
        BraunPanel(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            elevation = 4.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun WidgetLivePreview(
    cities: List<City>,
    showFlags: Boolean,
    timeFormat: String,
    autoBackground: Color,
    accent: Color,
    style: WidgetStyle,
) {
    val language = LocalAppLanguage.current
    val locale = LocalAppLocale.current
    val now = remember { ZonedDateTime.now() }
    val previewCities = remember(cities) { cities.ifEmpty { Clocks.cities }.take(2) }
    val minutePattern = remember(timeFormat) { Clocks.sanitizeWidgetMinutePattern(timeFormat) }
    val formatter = remember(minutePattern, locale) { Clocks.formatterOf(minutePattern, locale) }

    val baseBg = style.backgroundColor ?: autoBackground
    val onBg = textColorOn(baseBg)
    val readable = readableAccent(accent, baseBg, onBg)
    val labelColor = style.labelColor.resolve(onBg, readable)
    val timeColor = style.timeColor.resolve(onBg, readable)
    val shape = RoundedCornerShape(12.dp)

    // Calm architectural slate backdrop matching Style C wallpaper aesthetic
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF5D6D7E), Color(0xFF7B8FA1), Color(0xFF566573)),
                    ),
                ).padding(14.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(baseBg.copy(alpha = style.backgroundAlpha))
                    .then(
                        if (style.frost > 0f) {
                            Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.22f * style.frost),
                                            Color.White.copy(alpha = 0.06f * style.frost),
                                        ),
                                    ),
                                ).border(1.dp, Color.White.copy(alpha = 0.45f * style.frost), shape)
                        } else {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), shape)
                        },
                    ).padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                previewCities.forEach { city ->
                    val name = CityCatalog.displayLabel(city, language)
                    val label = if (showFlags) "${Flags.emojiFor(city.zoneIdName)} $name" else name
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            color = labelColor,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                        )
                        Text(
                            text = Clocks.format(city, now, formatter, language),
                            color = timeColor,
                            style =
                                MaterialTheme.typography.titleMedium.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold,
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

private fun openExternalUrl(
    context: Context,
    url: String,
) {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        Toast.makeText(context, context.getString(R.string.about_open_link_failed), Toast.LENGTH_LONG).show()
    }
}

private val LICENSE_TEXT =
    "Zham — a world clock and time-zone converter for Android.\n" +
        "Copyright (C) 2026  @haykh\n" +
        "\n" +
        "This program is free software: you can redistribute it and/or modify " +
        "it under the terms of the GNU General Public License as published by " +
        "the Free Software Foundation, either version 3 of the License, or " +
        "(at your option) any later version.\n" +
        "\n" +
        "This program is distributed in the hope that it will be useful, " +
        "but WITHOUT ANY WARRANTY; without even the implied warranty of " +
        "MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the " +
        "GNU General Public License for more details.\n" +
        "\n" +
        "You should have received a copy of the GNU General Public License " +
        "along with this program.  If not, see <http://www.gnu.org/licenses/>."

@Composable
private fun PercentSlider(
    title: String,
    value: Float,
    onValueChangeFinished: (Float) -> Unit,
    subtitle: String? = null,
) {
    var current by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
                text = "${(current * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BraunVernierSlider(
            value = current,
            onValueChange = { current = it },
            onValueChangeFinished = { onValueChangeFinished(current) },
            steps = 9,
            tickCount = 21,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorChooser(
    selected: Color?,
    showPicker: Boolean,
    onShowPickerChange: (Boolean) -> Unit,
    onSelect: (Color?) -> Unit,
    autoColor: Color? = null,
) {
    val current = selected ?: autoColor ?: DefaultAccent
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (autoColor != null) {
            ColorSwatch(
                color = autoColor,
                selected = selected == null && !showPicker,
                onClick = {
                    onShowPickerChange(false)
                    onSelect(null)
                },
                icon = ZhamIcons.ThemeSystem,
                iconDescription = stringResource(R.string.cd_follow_theme),
            )
        }
        accentPresets.forEach { preset ->
            ColorSwatch(
                color = preset,
                selected = preset == selected && !showPicker,
                onClick = {
                    onShowPickerChange(false)
                    onSelect(preset)
                },
            )
        }
        ColorSwatch(
            color = current,
            selected = showPicker,
            onClick = { onShowPickerChange(!showPicker) },
            icon = ZhamIcons.Add,
            iconDescription = stringResource(R.string.cd_custom_color),
        )
    }
    if (showPicker) {
        Spacer(Modifier.height(12.dp))
        ColorSlidersPicker(color = current, onColorChange = onSelect)
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconDescription: String? = null,
) {
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .then(
                    if (selected) {
                        Modifier
                            .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .padding(3.dp)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    },
                ).clip(CircleShape)
                .background(color)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = iconDescription, tint = textColorOn(color), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ColorSlidersPicker(
    color: Color,
    onColorChange: (Color) -> Unit,
) {
    val controller = rememberColorPickerController()
    var hex by remember { mutableStateOf(color.toHex()) }
    Column {
        HsvColorPicker(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(180.dp),
            controller = controller,
            initialColor = color,
            onColorChanged = { envelope ->
                if (envelope.fromUser) {
                    hex = envelope.color.toHex()
                    onColorChange(envelope.color)
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        BrightnessSlider(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(28.dp),
            controller = controller,
        )
        Spacer(Modifier.height(8.dp))
        val parsed = parseHexColor(hex)
        OutlinedTextField(
            value = hex,
            onValueChange = { input ->
                hex = input.filter { it.isHexDigit() }.take(6).uppercase()
                parseHexColor(hex)?.let { validColor ->
                    controller.selectByColor(validColor, fromUser = false)
                    onColorChange(validColor)
                }
            },
            label = { Text(stringResource(R.string.settings_hex_label)) },
            prefix = { Text("#") },
            isError = parsed == null,
            supportingText =
                if (parsed == null) {
                    { Text(stringResource(R.string.settings_hex_invalid)) }
                } else {
                    null
                },
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
