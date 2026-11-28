package io.github.haykh.zham

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.max
import kotlin.math.min

enum class ThemeMode(
    @StringRes val labelRes: Int,
) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark),
}

fun ThemeMode.next(): ThemeMode =
    when (this) {
        ThemeMode.SYSTEM -> ThemeMode.LIGHT
        ThemeMode.LIGHT -> ThemeMode.DARK
        ThemeMode.DARK -> ThemeMode.SYSTEM
    }

fun ThemeMode.icon(): ImageVector =
    when (this) {
        ThemeMode.SYSTEM -> ZhamIcons.ThemeSystem
        ThemeMode.LIGHT -> ZhamIcons.ThemeLight
        ThemeMode.DARK -> ZhamIcons.ThemeDark
    }

fun ThemeMode.isDark(systemDark: Boolean): Boolean =
    when (this) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

/**
 * Preset accent swatches; leads with Style C's signature Braun Signal Orange (#FF5A1F)
 * while preserving the complete classic palette.
 */
val accentPresets: List<Color> =
    listOf(
        Color(0xFFFF5A1F), // Braun signal orange (Style C default)
        Color(0xFF5C6BC0), // indigo
        Color(0xFF1E88E5), // blue
        Color(0xFF00897B), // teal
        Color(0xFF43A047), // green
        Color(0xFFFFB300), // amber
        Color(0xFFE91E63), // rose
        Color(0xFF8E24AA), // violet
        Color.White,
        Color(0xFF1C1F24), // precision charcoal
    )

val DefaultAccent: Color = accentPresets.first()

enum class WidgetTextColor(
    @StringRes val labelRes: Int,
) {
    AUTO(R.string.widget_color_auto),
    WHITE(R.string.widget_color_white),
    BLACK(R.string.widget_color_black),
    ACCENT(R.string.widget_color_accent),
    ;

    fun resolve(
        themed: Color,
        accent: Color,
    ): Color =
        when (this) {
            AUTO -> themed
            WHITE -> Color.White
            BLACK -> Color.Black
            ACCENT -> accent
        }
}

data class WidgetStyle(
    val backgroundColor: Color? = null,
    val backgroundAlpha: Float = 1f,
    val frost: Float = 0f,
    val labelColor: WidgetTextColor = WidgetTextColor.AUTO,
    val timeColor: WidgetTextColor = WidgetTextColor.ACCENT,
)

/** Style C widget auto surface: Braun sculpted ivory in light mode, matte charcoal or pure black in dark mode. */
fun widgetThemeSurface(
    dark: Boolean,
    pureBlack: Boolean,
): Color =
    when {
        !dark -> Color(0xFFF6F7F8)
        pureBlack -> Color.Black
        else -> Color(0xFF1C1F24)
    }

fun textColorOn(background: Color): Color {
    val darkText = Color(0xFF1C1F24)
    val lightText = Color(0xFFF2F4F7)
    return if (contrastRatio(darkText, background) >= contrastRatio(lightText, background)) darkText else lightText
}

fun contrastRatio(
    a: Color,
    b: Color,
): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

fun readableAccent(
    accent: Color,
    surface: Color,
    onSurface: Color,
): Color = if (contrastRatio(accent, surface) < 1.5f) onSurface else accent

fun Color.toHex(): String =
    Integer
        .toHexString(toArgb() and 0xFFFFFF)
        .padStart(6, '0')
        .uppercase()

fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

fun parseHexColor(input: String): Color? {
    val hex = input.removePrefix("#")
    if (hex.length != 6 || !hex.all { it.isHexDigit() }) return null
    return Color(0xFF000000L or hex.toLong(16))
}

@Immutable
data class BraunPalette(
    val chassisBg: Color,
    val bottomBarBg: Color,
    val panelTop: Color,
    val panelBottom: Color,
    val bevelHighlight: Color,
    val bevelShadow: Color,
    val recessedSurface: Color,
    val recessedBorderTop: Color,
    val recessedBorderBottom: Color,
    val inactiveKeycap: Color,
    val inactiveKeycapText: Color,
    val steelGray: Color,
    val shadowColor: Color,
)

private val BraunLightPalette =
    BraunPalette(
        chassisBg = Color(0xFFE6E8EB),
        bottomBarBg = Color(0xFFE2E4E8),
        panelTop = Color(0xFFFAFBFB),
        panelBottom = Color(0xFFF1F3F5),
        bevelHighlight = Color(0xFFFFFFFF),
        bevelShadow = Color(0xFFD0D5DC),
        recessedSurface = Color(0xFFE8EBEF),
        recessedBorderTop = Color(0xFFC8CED8),
        recessedBorderBottom = Color(0xFFFFFFFF),
        inactiveKeycap = Color(0xFFCFD4DC),
        inactiveKeycapText = Color(0xFF3A404A),
        steelGray = Color(0xFF5E6773),
        shadowColor = Color(0x331C1F24),
    )

private val BraunDarkPalette =
    BraunPalette(
        chassisBg = Color(0xFF14161A),
        bottomBarBg = Color(0xFF101216),
        panelTop = Color(0xFF23272F),
        panelBottom = Color(0xFF1B1E24),
        bevelHighlight = Color(0xFF343A46),
        bevelShadow = Color(0xFF0E1014),
        recessedSurface = Color(0xFF171A20),
        recessedBorderTop = Color(0xFF0C0E12),
        recessedBorderBottom = Color(0xFF2B303A),
        inactiveKeycap = Color(0xFF20242C),
        inactiveKeycapText = Color(0xFF9EA7B5),
        steelGray = Color(0xFF9AA3B2),
        shadowColor = Color(0x70000000),
    )

private val BraunPureBlackPalette =
    BraunDarkPalette.copy(
        chassisBg = Color.Black,
        bottomBarBg = Color.Black,
        panelTop = Color(0xFF17191E),
        panelBottom = Color(0xFF111317),
        recessedSurface = Color(0xFF0B0C0F),
        inactiveKeycap = Color(0xFF16181D),
    )

val LocalBraunColors = staticCompositionLocalOf { BraunLightPalette }

private val BraunLightColorScheme =
    lightColorScheme(
        background = Color(0xFFE6E8EB),
        surface = Color(0xFFE6E8EB),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6F7F8),
        surfaceContainer = Color(0xFFE2E4E8),
        surfaceContainerHigh = Color(0xFFF6F7F8),
        surfaceContainerHighest = Color(0xFFE8EBEF),
        onBackground = Color(0xFF1C1F24),
        onSurface = Color(0xFF1C1F24),
        onSurfaceVariant = Color(0xFF5E6773),
        outline = Color(0xFFC5CBD4),
        outlineVariant = Color(0xFFD5DAE2),
    )

private val BraunDarkColorScheme =
    darkColorScheme(
        background = Color(0xFF14161A),
        surface = Color(0xFF14161A),
        surfaceContainerLowest = Color(0xFF0E1014),
        surfaceContainerLow = Color(0xFF1E2128),
        surfaceContainer = Color(0xFF101216),
        surfaceContainerHigh = Color(0xFF22262E),
        surfaceContainerHighest = Color(0xFF282D36),
        onBackground = Color(0xFFF2F4F7),
        onSurface = Color(0xFFF2F4F7),
        onSurfaceVariant = Color(0xFF9AA3B2),
        outline = Color(0xFF3E4552),
        outlineVariant = Color(0xFF2B303A),
    )

private val PureBlackColorScheme =
    BraunDarkColorScheme.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF121418),
        surfaceContainer = Color.Black,
        surfaceContainerHigh = Color(0xFF16181D),
        surfaceContainerHighest = Color(0xFF1E2128),
    )

@Composable
fun WorldClockTheme(
    themeMode: ThemeMode,
    pureBlack: Boolean,
    accent: Color,
    content: @Composable () -> Unit,
) {
    val dark = themeMode.isDark(isSystemInDarkTheme())
    val braunPalette =
        when {
            dark && pureBlack -> BraunPureBlackPalette
            dark -> BraunDarkPalette
            else -> BraunLightPalette
        }
    val base =
        when {
            dark && pureBlack -> PureBlackColorScheme
            dark -> BraunDarkColorScheme
            else -> BraunLightColorScheme
        }
    val primary = readableAccent(accent, base.surface, base.onSurface)
    val onPrimary = if (contrastRatio(Color.White, primary) >= 3f) Color.White else Color.Black
    val colorScheme =
        base.copy(
            primary = primary,
            onPrimary = onPrimary,
            secondaryContainer = primary.copy(alpha = if (dark) 0.24f else 0.14f),
            onSecondaryContainer = if (dark) Color(0xFFF2F4F7) else Color(0xFF1C1F24),
            surfaceTint = if (dark && pureBlack) Color.Black else primary,
        )

    CompositionLocalProvider(LocalBraunColors provides braunPalette) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
