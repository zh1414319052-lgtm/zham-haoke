package io.github.haykh.zham

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/** Preset patterns offered in the dropdown; the stored format can be any valid pattern string. */
val timeFormatPresets: List<String> =
    listOf(
        "HH:mm:ss",
        "HH:mm",
        "h:mm:ss a",
        "h:mm a",
    )

@Serializable
data class City(
    val label: String,
    val zoneIdName: String,
) {
    /** Safely resolves [ZoneId], falling back to UTC if a persisted zone disappears after OS updates. */
    val zone: ZoneId
        get() = runCatching { ZoneId.of(zoneIdName) }.getOrDefault(ZoneOffset.UTC)

    fun hasValidZone(): Boolean = runCatching { ZoneId.of(zoneIdName) }.isSuccess

    companion object {
        /** Name derived from the zone id, e.g. "America/New_York" -> "New York". */
        fun defaultLabel(zoneIdName: String): String = zoneIdName.substringAfterLast('/').replace('_', ' ')
    }
}

object Flags {
    /** Country flag emoji for a zone, or 🌐 for non-country zones (UTC, GMT, etc.). */
    fun emojiFor(zoneIdName: String): String {
        val region =
            runCatching {
                android.icu.util.TimeZone.getRegion(zoneIdName)
            }.getOrNull().orEmpty()
        if (region.length != 2 || !region.all { it in 'A'..'Z' } || region == "ZZ") return "🌐"
        return region
            .map { 0x1F1E6 + (it - 'A') }
            .joinToString("") { String(Character.toChars(it)) }
    }
}

data class RelativeTimeInfo(
    val dayDiff: Long,
    val deltaMinutes: Int,
    val utcOffsetLabel: String,
    val isDaytime: Boolean,
)

object Clocks {
    val cities: List<City> =
        listOf(
            City("New York", "America/New_York"),
            City("London", "Europe/London"),
            City("Yerevan", "Asia/Yerevan"),
            City("Tokyo", "Asia/Tokyo"),
            City("Sydney", "Australia/Sydney"),
        )

    fun format(
        city: City,
        now: ZonedDateTime,
        formatter: DateTimeFormatter,
        language: AppLanguage = AppLanguage.EN,
    ): String {
        val formatted =
            runCatching { now.withZoneSameInstant(city.zone).format(formatter) }
                .getOrElse { now.withZoneSameInstant(city.zone).format(DateTimeFormatter.ofPattern("HH:mm:ss", language.locale)) }
        return if (language == AppLanguage.EN) formatted.lowercase(Locale.ENGLISH) else formatted
    }

    fun formatInstant(
        zone: ZoneId,
        now: ZonedDateTime,
        formatter: DateTimeFormatter,
        language: AppLanguage = AppLanguage.EN,
    ): String {
        val formatted =
            runCatching { now.withZoneSameInstant(zone).format(formatter) }
                .getOrElse { now.withZoneSameInstant(zone).format(DateTimeFormatter.ofPattern("HH:mm:ss", language.locale)) }
        return if (language == AppLanguage.EN) formatted.lowercase(Locale.ENGLISH) else formatted
    }

    /** Build a formatter from a (possibly user-entered) pattern, falling back safely if invalid. */
    fun formatterOf(
        pattern: String,
        locale: Locale = Locale.ENGLISH,
    ): DateTimeFormatter =
        runCatching {
            require(pattern.isNotBlank())
            DateTimeFormatter.ofPattern(pattern, locale)
        }.getOrDefault(DateTimeFormatter.ofPattern("HH:mm:ss", locale))

    /** Checks both pattern syntax and sample formatting so broken custom patterns are never persisted. */
    fun isValidPattern(
        pattern: String,
        locale: Locale = Locale.ENGLISH,
    ): Boolean {
        if (pattern.isBlank()) return false
        return runCatching {
            val fmt = DateTimeFormatter.ofPattern(pattern, locale)
            ZonedDateTime.ofInstant(Instant.EPOCH, ZoneOffset.UTC).format(fmt).isNotBlank()
        }.getOrDefault(false)
    }

    /**
     * Converts an app time pattern into a safe minute-level TextClock pattern for home-screen widgets
     * (TextClock updates once per minute, not per second).
     */
    fun sanitizeWidgetMinutePattern(pattern: String): String {
        if (!isValidPattern(pattern)) return "HH:mm"
        val stripped =
            pattern
                .replace(Regex("[:.\\s]?s+"), "")
                .trim()
                .trim(':', '.')
                .replace(Regex("\\s{2,}"), " ")
        return if (stripped.isNotBlank() && isValidPattern(stripped)) stripped else "HH:mm"
    }

    /** Formats a ZoneOffset as concise "UTC", "UTC+8", "UTC-5", or "UTC+5:30". */
    fun formatUtcOffset(offset: ZoneOffset): String {
        val totalSeconds = offset.totalSeconds
        if (totalSeconds == 0) return "UTC"
        val sign = if (totalSeconds > 0) "+" else "-"
        val absSeconds = abs(totalSeconds)
        val hours = absSeconds / 3600
        val minutes = (absSeconds % 3600) / 60
        return if (minutes == 0) {
            "UTC$sign$hours"
        } else {
            "UTC$sign$hours:${minutes.toString().padStart(2, '0')}"
        }
    }

    /**
     * Computes day difference (-1/0/+1), hour/minute delta relative to [localZone],
     * formatted UTC offset, and simple daytime flag (06:00–18:59 local city hour).
     */
    fun relativeInfo(
        targetZone: ZoneId,
        localZone: ZoneId,
        now: ZonedDateTime,
    ): RelativeTimeInfo {
        val localZdt = now.withZoneSameInstant(localZone)
        val targetZdt = now.withZoneSameInstant(targetZone)
        val dayDiff = ChronoUnit.DAYS.between(localZdt.toLocalDate(), targetZdt.toLocalDate())
        val deltaMinutes = (targetZdt.offset.totalSeconds - localZdt.offset.totalSeconds) / 60
        val isDaytime = targetZdt.hour in 6..18
        return RelativeTimeInfo(
            dayDiff = dayDiff,
            deltaMinutes = deltaMinutes,
            utcOffsetLabel = formatUtcOffset(targetZdt.offset),
            isDaytime = isDaytime,
        )
    }

    /** Formats a non-zero minute delta as compact hours string, e.g. 60 -> "1", 330 -> "5.5", 345 -> "5:45". */
    fun formatHourDeltaMagnitude(deltaMinutes: Int): String {
        val absMinutes = abs(deltaMinutes)
        val hours = absMinutes / 60
        val remMinutes = absMinutes % 60
        return when (remMinutes) {
            0 -> hours.toString()
            30 -> "$hours.5"
            else -> "$hours:${remMinutes.toString().padStart(2, '0')}"
        }
    }
}
