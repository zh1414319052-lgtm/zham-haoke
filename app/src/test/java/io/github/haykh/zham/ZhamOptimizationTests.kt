package io.github.haykh.zham

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

class ZhamOptimizationTests {
    @Test
    fun primaryLanguageResolver_strictlyInspectsOnlyFirstLocale() {
        // Any zh variant -> Simplified Chinese
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromTags(listOf("zh")))
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromTags(listOf("zh-CN")))
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromTags(listOf("zh-SG")))
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromTags(listOf("zh-Hans-CN")))
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromTags(listOf("zh-Hant-TW")))
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromTags(listOf("zh-TW", "en-US")))
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromTags(listOf("zh_HK", "en_GB")))

        // Any en variant -> English even if zh is secondary
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(listOf("en")))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(listOf("en-US", "zh-CN")))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(listOf("en-GB", "zh-Hans")))

        // Any non-zh, non-en primary -> English even if zh is secondary!
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(listOf("ja-JP", "zh-CN")))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(listOf("ja-JP", "zh-TW")))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(listOf("ko-KR", "zh-CN")))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(listOf("fr-FR")))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromTags(emptyList()))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromLocale(null))
        assertEquals(AppLanguage.ZH_CN, AppLanguageResolver.resolveFromLocale(Locale.TRADITIONAL_CHINESE))
        assertEquals(AppLanguage.EN, AppLanguageResolver.resolveFromLocale(Locale.JAPAN))
    }

    @Test
    fun stringResources_haveMatchingKeysAndCorrectDisplayNames() {
        val resRoot = File("src/main/res").takeIf { it.exists() } ?: File("app/src/main/res")
        assertTrue("Expected res dir at ${resRoot.absolutePath}", resRoot.exists())

        val defaultXml = File(resRoot, "values/strings.xml").readText()
        val enXml = File(resRoot, "values-en/strings.xml").readText()
        val zhXml = File(resRoot, "values-zh/strings.xml").readText()
        val zhTwXml = File(resRoot, "values-zh-rTW/strings.xml").readText()
        val zhHkXml = File(resRoot, "values-zh-rHK/strings.xml").readText()
        val zhHantXml = File(resRoot, "values-b+zh+Hant/strings.xml").readText()

        assertTrue(defaultXml.contains("<string name=\"app_name\">Zham</string>"))
        assertTrue(enXml.contains("<string name=\"app_name\">Zham</string>"))
        assertTrue(zhXml.contains("<string name=\"app_name\">极简世界时钟</string>"))
        assertEquals(zhXml, zhTwXml)
        assertEquals(zhXml, zhHkXml)
        assertEquals(zhXml, zhHantXml)

        val keyRegex = Regex("""<string\s+name="([^"]+)">""")
        val defaultKeys = keyRegex.findAll(defaultXml).map { it.groupValues[1] }.toSet()
        val enKeys = keyRegex.findAll(enXml).map { it.groupValues[1] }.toSet()
        val zhKeys = keyRegex.findAll(zhXml).map { it.groupValues[1] }.toSet()

        assertEquals(defaultKeys, enKeys)
        assertEquals(defaultKeys, zhKeys)
    }

    @Test
    fun clocks_patternValidationAndWidgetSanitization() {
        assertTrue(Clocks.isValidPattern("HH:mm:ss"))
        assertTrue(Clocks.isValidPattern("h:mm a"))
        assertTrue(Clocks.isValidPattern("EEE HH:mm"))
        assertFalse(Clocks.isValidPattern(""))
        assertFalse(Clocks.isValidPattern("   "))
        assertFalse(Clocks.isValidPattern("invalid_pattern_xyz"))

        assertEquals("HH:mm", Clocks.sanitizeWidgetMinutePattern("HH:mm:ss"))
        assertEquals("h:mm a", Clocks.sanitizeWidgetMinutePattern("h:mm:ss a"))
        assertEquals("HH:mm", Clocks.sanitizeWidgetMinutePattern("ss"))
        assertEquals("HH:mm", Clocks.sanitizeWidgetMinutePattern("not_a_valid_pattern"))
    }

    @Test
    fun clocks_relativeDayOffsetAndUtcFormatting() {
        // Fixed instant: 2026-11-28T02:30:00Z -> Beijing 10:30 (Nov 28), New York 21:30 (Nov 27)
        val instant = Instant.parse("2026-11-28T02:30:00Z")
        val shanghai = ZoneId.of("Asia/Shanghai")
        val newYork = ZoneId.of("America/New_York")
        val kolkata = ZoneId.of("Asia/Kolkata")
        val now = ZonedDateTime.ofInstant(instant, shanghai)

        val nyRel = Clocks.relativeInfo(newYork, shanghai, now)
        assertEquals(-1L, nyRel.dayDiff)
        assertEquals(-13 * 60, nyRel.deltaMinutes)
        assertEquals("UTC-5", nyRel.utcOffsetLabel)
        assertFalse(nyRel.isDaytime)

        val shRel = Clocks.relativeInfo(shanghai, shanghai, now)
        assertEquals(0L, shRel.dayDiff)
        assertEquals(0, shRel.deltaMinutes)
        assertEquals("UTC+8", shRel.utcOffsetLabel)
        assertTrue(shRel.isDaytime)

        val inRel = Clocks.relativeInfo(kolkata, shanghai, now)
        assertEquals("UTC+5:30", inRel.utcOffsetLabel)
        assertEquals("-2.5", "-${Clocks.formatHourDeltaMagnitude(inRel.deltaMinutes)}")

        assertEquals("UTC", Clocks.formatUtcOffset(ZoneOffset.UTC))
        assertEquals("5:45", Clocks.formatHourDeltaMagnitude(345))
    }

    @Test
    fun cityCatalog_bilingualSearchAndCustomNamePreservation() {
        val allZones = ZoneId.getAvailableZoneIds()
        val fixedNow = Instant.parse("2026-11-28T02:30:00Z")

        // Every curated catalog entry must map to a valid JVM ZoneId
        CityCatalog.entries.forEach { entry ->
            assertTrue("Invalid zone in catalog: ${entry.zoneIdName}", entry.zoneIdName in allZones)
        }

        // Chinese search for Beijing / Shanghai / New York / Japan
        val bjResults = CityCatalog.search("北京", allZones, AppLanguage.ZH_CN, fixedNow)
        assertTrue(bjResults.isNotEmpty())
        assertEquals("Asia/Shanghai", bjResults.first().zoneIdName)
        assertEquals("北京", bjResults.first().displayName)

        val shResults = CityCatalog.search("上海", allZones, AppLanguage.ZH_CN, fixedNow)
        assertEquals("Asia/Shanghai", shResults.first().zoneIdName)
        assertEquals("上海", shResults.first().displayName)

        // Space-tolerant English search ("New York" matches "America/New_York")
        val nyResults = CityCatalog.search("New York", allZones, AppLanguage.EN, fixedNow)
        assertEquals("America/New_York", nyResults.first().zoneIdName)

        // UTC offset search
        val utc8Results = CityCatalog.search("UTC+8", allZones, AppLanguage.ZH_CN, fixedNow)
        assertTrue(utc8Results.any { it.zoneIdName == "Asia/Shanghai" })

        // Default names localize dynamically; custom aliases are strictly preserved
        val defaultNy = City("New York", "America/New_York")
        assertEquals("纽约", CityCatalog.displayLabel(defaultNy, AppLanguage.ZH_CN))
        assertEquals("New York", CityCatalog.displayLabel(defaultNy, AppLanguage.EN))

        val customNy = City("NYC HQ", "America/New_York")
        assertEquals("NYC HQ", CityCatalog.displayLabel(customNy, AppLanguage.ZH_CN))
        assertEquals("NYC HQ", CityCatalog.displayLabel(customNy, AppLanguage.EN))
    }

    @Test
    fun settingsDecoding_isResilientToCorruptedJsonAndInvalidZones() {
        // Corrupted JSON falls back cleanly instead of throwing
        assertEquals(Clocks.cities, decodeCitiesSafely("{not-valid-json"))
        assertEquals(Clocks.cities, decodeCitiesSafely(null))

        // Invalid zone entries are filtered out while valid ones survive
        val mixed = """[{"label":"Tokyo","zoneIdName":"Asia/Tokyo"},{"label":"Broken","zoneIdName":"Mars/Olympus"}]"""
        val decoded = decodeCitiesSafely(mixed)
        assertEquals(1, decoded.size)
        assertEquals("Asia/Tokyo", decoded.first().zoneIdName)

        // Single-city widget map roundtrip & corruption fallback
        val encoded = encodeSingleWidgetCities(mapOf(42 to City("北京", "Asia/Shanghai")))
        val decodedMap = decodeSingleWidgetCitiesSafely(encoded)
        assertEquals(City("北京", "Asia/Shanghai"), decodedMap[42])
        assertTrue(decodeSingleWidgetCitiesSafely("corrupt").isEmpty())
    }

    @Test
    fun themeHelpers_hexParsingAndContrast() {
        val parsed = parseHexColor("#5C6BC0")
        assertNotNull(parsed)
        assertEquals("5C6BC0", parsed!!.toHex())
        assertNull(parseHexColor("12345"))
        assertNull(parseHexColor("GGGGGG"))

        // Low-contrast accent on black falls back to readable onSurface
        val fallback = readableAccent(Color.Black, Color.Black, Color.White)
        assertEquals(Color.White, fallback)
        assertEquals(Color(0xFF1C1F24), textColorOn(Color.White))
        assertEquals(Color(0xFFF2F4F7), textColorOn(Color.Black))
        // Style C default accent is Braun signal orange #FF5A1F
        assertEquals("FF5A1F", DefaultAccent.toHex())
    }

    @Test
    fun analogClockAngles_matchExactHorologyGeometry() {
        // 14:30:25 (Beijing) -> hour 75.21°, minute 182.5°, second 150°
        assertEquals(75.0f, AnalogClockAngles.hourDegrees(14, 30, 0), 0.01f)
        assertEquals(150.0f, AnalogClockAngles.secondDegrees(25), 0.01f)
        // 22:30 (Los Angeles) -> hour 315°
        assertEquals(315.0f, AnalogClockAngles.hourDegrees(22, 30, 0), 0.01f)
        // 01:30 (New York) -> hour 45°
        assertEquals(45.0f, AnalogClockAngles.hourDegrees(1, 30, 0), 0.01f)
        // 06:30 (London) -> hour 195°
        assertEquals(195.0f, AnalogClockAngles.hourDegrees(6, 30, 0), 0.01f)
        // 15:30 (Tokyo) -> hour 105°
        assertEquals(105.0f, AnalogClockAngles.hourDegrees(15, 30, 0), 0.01f)
        // 17:30 (Sydney) -> hour 165° (exact mirror of London 6:30)
        assertEquals(165.0f, AnalogClockAngles.hourDegrees(17, 30, 0), 0.01f)
        // Converter 07:00 & 23:00 -> 210° & 330°, minute 0°
        assertEquals(210.0f, AnalogClockAngles.hourDegrees(7, 0, 0), 0.01f)
        assertEquals(330.0f, AnalogClockAngles.hourDegrees(23, 0, 0), 0.01f)
        assertEquals(0.0f, AnalogClockAngles.minuteDegrees(0, 0), 0.01f)
    }

    @Test
    fun converterHelpers_setTimeAndDateAcrossTimeZonesAndDst() {
        val la = ZoneId.of("America/Los_Angeles")
        val shanghai = ZoneId.of("Asia/Shanghai")
        // Initial moment: 2026-11-27 21:31:28 PST (UTC-8) -> 2026-11-28 05:31:28Z
        val start = ZonedDateTime.of(2026, 11, 27, 21, 31, 28, 0, la).toInstant()

        // Setting LA to 09:30 snaps seconds to :00 and converts Shanghai to 01:30 (+1 day, Nov 28)
        val pickedTime = applyPickedTime(start, la, 9, 30)
        val laAfter = pickedTime.atZone(la)
        val shAfter = pickedTime.atZone(shanghai)
        assertEquals(2026, laAfter.year)
        assertEquals(11, laAfter.monthValue)
        assertEquals(27, laAfter.dayOfMonth)
        assertEquals(9, laAfter.hour)
        assertEquals(30, laAfter.minute)
        assertEquals(0, laAfter.second)
        assertEquals(28, shAfter.dayOfMonth)
        assertEquals(1, shAfter.hour)
        assertEquals(30, shAfter.minute)

        // Picking a summer date (PDT, UTC-7) keeps LA local wall-clock time 09:30:00 despite DST shift
        val pickedSummer = applyPickedDate(pickedTime, la, LocalDate.of(2026, 7, 15))
        val laSummer = pickedSummer.atZone(la)
        val shSummer = pickedSummer.atZone(shanghai)
        assertEquals(7, laSummer.monthValue)
        assertEquals(15, laSummer.dayOfMonth)
        assertEquals(9, laSummer.hour)
        assertEquals(30, laSummer.minute)
        // PDT (UTC-7) to Shanghai (UTC+8) is +15h -> 00:30 next day (July 16)
        assertEquals(16, shSummer.dayOfMonth)
        assertEquals(0, shSummer.hour)
        assertEquals(30, shSummer.minute)

        // 24h vs 12h detection
        assertTrue(is24HourFormat("HH:mm:ss"))
        assertTrue(is24HourFormat("HH:mm"))
        assertFalse(is24HourFormat("h:mm a"))
        assertFalse(is24HourFormat("h:mm:ss a"))
    }

    @Test
    fun converterDefaultPair_targetsDeviceLocalCityAndAvoidsSelfPairing() {
        val shanghaiZone = ZoneId.of("Asia/Shanghai")
        val laCity = City("洛杉矶", "America/Los_Angeles")
        val tokyoCity = City("Tokyo", "Asia/Tokyo")

        // When source is Los Angeles on a China device, default target is automatically Beijing!
        val (src1, dst1) = defaultConverterPair(listOf(laCity, tokyoCity), shanghaiZone, AppLanguage.ZH_CN)
        assertEquals("America/Los_Angeles", src1.zoneIdName)
        assertEquals("Asia/Shanghai", dst1.zoneIdName)
        assertEquals("北京", dst1.label)

        // Setting LA 2026-11-28 07:00 PST converts directly to Beijing 2026-11-28 23:00 CST (+16h)
        val laMorning = ZonedDateTime.of(2026, 11, 28, 7, 0, 0, 0, ZoneId.of("America/Los_Angeles")).toInstant()
        val bjResult = laMorning.atZone(shanghaiZone)
        assertEquals(2026, bjResult.year)
        assertEquals(11, bjResult.monthValue)
        assertEquals(28, bjResult.dayOfMonth)
        assertEquals(23, bjResult.hour)
        assertEquals(0, bjResult.minute)

        // When source is already local (Beijing), target falls back to another distinct city
        val bjCity = City("北京", "Asia/Shanghai")
        val (src2, dst2) = defaultConverterPair(listOf(bjCity, laCity), shanghaiZone, AppLanguage.ZH_CN)
        assertEquals("Asia/Shanghai", src2.zoneIdName)
        assertEquals("America/Los_Angeles", dst2.zoneIdName)

        // When saved city list is empty, still produces a valid distinct pair
        val (src3, dst3) = defaultConverterPair(emptyList(), shanghaiZone, AppLanguage.ZH_CN)
        assertEquals("Asia/Shanghai", src3.zoneIdName)
        assertEquals("America/New_York", dst3.zoneIdName)
    }
}
