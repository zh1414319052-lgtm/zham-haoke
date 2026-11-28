package io.github.haykh.zham

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

data class CityCatalogEntry(
    val zoneIdName: String,
    val zhName: String,
    val enName: String,
    val zhCountry: String,
    val enCountry: String,
    val aliases: List<String> = emptyList(),
    val popular: Boolean = false,
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.ZH_CN) zhName else enName

    fun localizedCountry(language: AppLanguage): String =
        if (language == AppLanguage.ZH_CN) zhCountry else enCountry
}

data class PickerCityItem(
    val zoneIdName: String,
    val displayName: String,
    val subtitle: String,
    val utcOffset: String,
    val isPopular: Boolean,
)

/**
 * Bilingual city & timezone catalog enabling instant Chinese/English search,
 * space-tolerant matching ("New York" -> "America/New_York"), alias search ("Beijing" -> "Asia/Shanghai"),
 * and UTC offset lookup ("UTC+8", "-5", "+5:30").
 */
object CityCatalog {
    val entries: List<CityCatalogEntry> =
        listOf(
            // East Asia
            CityCatalogEntry("Asia/Shanghai", "北京", "Beijing", "中国", "China", listOf("上海", "Shanghai", "中国", "中国标准时间", "CST", "BJ", "SH", "Peking", "深圳", "广州", "杭州", "成都"), popular = true),
            CityCatalogEntry("Asia/Hong_Kong", "香港", "Hong Kong", "中国香港", "Hong Kong", listOf("HK", "HKT"), popular = true),
            CityCatalogEntry("Asia/Taipei", "台北", "Taipei", "中国台湾", "Taiwan", listOf("台湾", "TW", "TPE"), popular = true),
            CityCatalogEntry("Asia/Macau", "澳门", "Macao", "中国澳门", "Macao", listOf("Macau", "MO")),
            CityCatalogEntry("Asia/Tokyo", "东京", "Tokyo", "日本", "Japan", listOf("大阪", "Osaka", "JST", "JP"), popular = true),
            CityCatalogEntry("Asia/Seoul", "首尔", "Seoul", "韩国", "South Korea", listOf("釜山", "Korea", "KST", "KR", "SEO"), popular = true),
            CityCatalogEntry("Asia/Singapore", "新加坡", "Singapore", "新加坡", "Singapore", listOf("SG", "SGT"), popular = true),
            // Southeast & South Asia
            CityCatalogEntry("Asia/Bangkok", "曼谷", "Bangkok", "泰国", "Thailand", listOf("TH", "BKK"), popular = true),
            CityCatalogEntry("Asia/Kuala_Lumpur", "吉隆坡", "Kuala Lumpur", "马来西亚", "Malaysia", listOf("MY", "KL")),
            CityCatalogEntry("Asia/Ho_Chi_Minh", "胡志明市", "Ho Chi Minh City", "越南", "Vietnam", listOf("河内", "Saigon", "VN")),
            CityCatalogEntry("Asia/Jakarta", "雅加达", "Jakarta", "印度尼西亚", "Indonesia", listOf("印尼", "ID", "WIB")),
            CityCatalogEntry("Asia/Manila", "马尼拉", "Manila", "菲律宾", "Philippines", listOf("PH")),
            CityCatalogEntry("Asia/Kolkata", "新德里", "New Delhi", "印度", "India", listOf("孟买", "Mumbai", "加尔各答", "Calcutta", "IST", "IN"), popular = true),
            CityCatalogEntry("Asia/Kathmandu", "加德满都", "Kathmandu", "尼泊尔", "Nepal", listOf("NP")),
            CityCatalogEntry("Asia/Dhaka", "达卡", "Dhaka", "孟加拉国", "Bangladesh", listOf("BD")),
            CityCatalogEntry("Asia/Karachi", "卡拉奇", "Karachi", "巴基斯坦", "Pakistan", listOf("PK")),
            // Middle East & Caucasus
            CityCatalogEntry("Asia/Yerevan", "埃里温", "Yerevan", "亚美尼亚", "Armenia", listOf("AM", "AMT"), popular = true),
            CityCatalogEntry("Asia/Dubai", "迪拜", "Dubai", "阿联酋", "UAE", listOf("阿布扎比", "Abu Dhabi", "GST", "AE"), popular = true),
            CityCatalogEntry("Asia/Riyadh", "利雅得", "Riyadh", "沙特阿拉伯", "Saudi Arabia", listOf("SA")),
            CityCatalogEntry("Asia/Tehran", "德黑兰", "Tehran", "伊朗", "Iran", listOf("IR")),
            CityCatalogEntry("Asia/Jerusalem", "耶路撒冷", "Jerusalem", "以色列", "Israel", listOf("特拉维夫", "Tel Aviv", "IL")),
            CityCatalogEntry("Europe/Istanbul", "伊斯坦布尔", "Istanbul", "土耳其", "Turkey", listOf("TR")),
            // Europe
            CityCatalogEntry("Europe/London", "伦敦", "London", "英国", "United Kingdom", listOf("UK", "GMT", "BST", "GB", "England"), popular = true),
            CityCatalogEntry("Europe/Paris", "巴黎", "Paris", "法国", "France", listOf("CET", "CEST", "FR"), popular = true),
            CityCatalogEntry("Europe/Berlin", "柏林", "Berlin", "德国", "Germany", listOf("法兰克福", "慕尼黑", "Frankfurt", "Munich", "DE"), popular = true),
            CityCatalogEntry("Europe/Zurich", "苏黎世", "Zurich", "瑞士", "Switzerland", listOf("日内瓦", "Geneva", "CH")),
            CityCatalogEntry("Europe/Amsterdam", "阿姆斯特丹", "Amsterdam", "荷兰", "Netherlands", listOf("NL")),
            CityCatalogEntry("Europe/Rome", "罗马", "Rome", "意大利", "Italy", listOf("米兰", "Milan", "IT")),
            CityCatalogEntry("Europe/Madrid", "马德里", "Madrid", "西班牙", "Spain", listOf("巴塞罗那", "Barcelona", "ES")),
            CityCatalogEntry("Europe/Lisbon", "里斯本", "Lisbon", "葡萄牙", "Portugal", listOf("PT")),
            CityCatalogEntry("Europe/Dublin", "都柏林", "Dublin", "爱尔兰", "Ireland", listOf("IE")),
            CityCatalogEntry("Europe/Stockholm", "斯德哥尔摩", "Stockholm", "瑞典", "Sweden", listOf("SE")),
            CityCatalogEntry("Europe/Warsaw", "华沙", "Warsaw", "波兰", "Poland", listOf("PL")),
            CityCatalogEntry("Europe/Prague", "布拉格", "Prague", "捷克", "Czechia", listOf("CZ")),
            CityCatalogEntry("Europe/Vienna", "维也纳", "Vienna", "奥地利", "Austria", listOf("AT")),
            CityCatalogEntry("Europe/Athens", "雅典", "Athens", "希腊", "Greece", listOf("GR")),
            CityCatalogEntry("Europe/Moscow", "莫斯科", "Moscow", "俄罗斯", "Russia", listOf("MSK", "RU"), popular = true),
            CityCatalogEntry("Atlantic/Reykjavik", "雷克雅未克", "Reykjavik", "冰岛", "Iceland", listOf("IS")),
            // Americas
            CityCatalogEntry("America/New_York", "纽约", "New York", "美国", "United States", listOf("NYC", "华盛顿", "波士顿", "美东", "EST", "EDT", "US", "USA"), popular = true),
            CityCatalogEntry("America/Los_Angeles", "洛杉矶", "Los Angeles", "美国", "United States", listOf("旧金山", "硅谷", "西雅图", "San Francisco", "Seattle", "LA", "LAX", "SF", "PST", "PDT", "美西", "US", "USA"), popular = true),
            CityCatalogEntry("America/Chicago", "芝加哥", "Chicago", "美国", "United States", listOf("美中", "CST", "CDT", "US", "USA"), popular = true),
            CityCatalogEntry("America/Denver", "丹佛", "Denver", "美国", "United States", listOf("MST", "MDT", "US")),
            CityCatalogEntry("America/Phoenix", "菲尼克斯", "Phoenix", "美国", "United States", listOf("凤凰城", "US")),
            CityCatalogEntry("America/Anchorage", "安克雷奇", "Anchorage", "美国", "United States", listOf("阿拉斯加", "Alaska", "US")),
            CityCatalogEntry("Pacific/Honolulu", "火奴鲁鲁", "Honolulu", "美国", "United States", listOf("夏威夷", "Hawaii", "US")),
            CityCatalogEntry("America/Toronto", "多伦多", "Toronto", "加拿大", "Canada", listOf("蒙特利尔", "渥太华", "CA"), popular = true),
            CityCatalogEntry("America/Vancouver", "温哥华", "Vancouver", "加拿大", "Canada", listOf("CA")),
            CityCatalogEntry("America/Mexico_City", "墨西哥城", "Mexico City", "墨西哥", "Mexico", listOf("MX")),
            CityCatalogEntry("America/Sao_Paulo", "圣保罗", "São Paulo", "巴西", "Brazil", listOf("里约", "Sao Paulo", "BR")),
            CityCatalogEntry("America/Argentina/Buenos_Aires", "布宜诺斯艾利斯", "Buenos Aires", "阿根廷", "Argentina", listOf("AR")),
            CityCatalogEntry("America/Santiago", "圣地亚哥", "Santiago", "智利", "Chile", listOf("CL")),
            // Oceania
            CityCatalogEntry("Australia/Sydney", "悉尼", "Sydney", "澳大利亚", "Australia", listOf("澳洲", "AEST", "AEDT", "AU", "SYD"), popular = true),
            CityCatalogEntry("Australia/Melbourne", "墨尔本", "Melbourne", "澳大利亚", "Australia", listOf("澳洲", "AU")),
            CityCatalogEntry("Australia/Perth", "珀斯", "Perth", "澳大利亚", "Australia", listOf("澳洲", "AU")),
            CityCatalogEntry("Pacific/Auckland", "奥克兰", "Auckland", "新西兰", "New Zealand", listOf("NZ", "NZST")),
            // Africa
            CityCatalogEntry("Africa/Cairo", "开罗", "Cairo", "埃及", "Egypt", listOf("EG")),
            CityCatalogEntry("Africa/Johannesburg", "约翰内斯堡", "Johannesburg", "南非", "South Africa", listOf("开普敦", "Cape Town", "ZA")),
            CityCatalogEntry("Africa/Lagos", "拉各斯", "Lagos", "尼日利亚", "Nigeria", listOf("NG")),
            CityCatalogEntry("Africa/Nairobi", "内罗毕", "Nairobi", "肯尼亚", "Kenya", listOf("KE")),
            // Coordinated Universal Time
            CityCatalogEntry("UTC", "世界协调时 (UTC)", "UTC", "标准时间", "Universal Time", listOf("GMT", "格林威治", "零时区", "UTC+0"), popular = true),
        )

    private val entryByZone: Map<String, CityCatalogEntry> = entries.associateBy { it.zoneIdName }

    /**
     * Localized default label for [zoneIdName]. Used when creating a city or resetting to default.
     */
    fun defaultLabelForZone(
        zoneIdName: String,
        language: AppLanguage,
    ): String {
        val entry = entryByZone[zoneIdName]
        if (entry != null) {
            // Preserve "Shanghai" / "上海" when resetting Asia/Shanghai or default to Beijing?
            // Using entry.localizedName keeps picker & reset consistent.
            return entry.localizedName(language)
        }
        return City.defaultLabel(zoneIdName)
    }

    /**
     * Resolves the UI label for a persisted [City]:
     * - If the user has NOT customized the name (it matches the built-in English/Chinese default),
     *   return the active language's localized city name so language switches update cleanly.
     * - If the user entered a custom alias (e.g. "NYC", "公司", "老家"), keep it untouched.
     */
    fun displayLabel(
        city: City,
        language: AppLanguage,
    ): String {
        val entry = entryByZone[city.zoneIdName] ?: return city.label
        val rawDefault = City.defaultLabel(city.zoneIdName)
        // Special pair for Shanghai vs Beijing so either default localizes cleanly
        if (city.zoneIdName == "Asia/Shanghai") {
            return when (city.label) {
                "Shanghai", "上海" -> if (language == AppLanguage.ZH_CN) "上海" else "Shanghai"
                "Beijing", "北京" -> if (language == AppLanguage.ZH_CN) "北京" else "Beijing"
                else -> city.label
            }
        }
        val isBuiltInDefault =
            city.label.equals(rawDefault, ignoreCase = true) ||
                city.label.equals(entry.enName, ignoreCase = true) ||
                city.label == entry.zhName
        return if (isBuiltInDefault) entry.localizedName(language) else city.label
    }

    /**
     * Returns curated popular cities + remaining standard time zones when [query] is blank,
     * or ranked matches across Chinese/English names, countries, aliases, IANA IDs and UTC offsets.
     */
    fun search(
        query: String,
        allZoneIds: Collection<String>,
        language: AppLanguage,
        now: Instant = Instant.now(),
    ): List<PickerCityItem> {
        val trimmed = query.trim()
        val availableSet = allZoneIds.toSet()

        if (trimmed.isEmpty()) {
            val popularItems =
                entries
                    .filter { it.popular && it.zoneIdName in availableSet }
                    .map { toPickerItem(it, language, now, query = "") }
            val popularZones = popularItems.map { it.zoneIdName }.toSet()
            val otherItems =
                allZoneIds
                    .asSequence()
                    .filter { it !in popularZones && isBrowsableZone(it) }
                    .sorted()
                    .map { zoneId -> toGenericPickerItem(zoneId, language, now) }
                    .toList()
            return popularItems + otherItems
        }

        val qLower = trimmed.lowercase(Locale.ROOT)
        val qNormalized = normalizeSearchToken(trimmed)
        val results = LinkedHashMap<String, Pair<Int, PickerCityItem>>()

        // 1. Score curated entries first
        for (entry in entries) {
            if (entry.zoneIdName !in availableSet) continue
            val score = scoreEntry(entry, qLower, qNormalized, now)
            if (score > 0) {
                results[entry.zoneIdName] = score to toPickerItem(entry, language, now, query = qLower)
            }
        }

        // 2. Score all remaining IANA zones (space-tolerant + UTC offset)
        for (zoneId in allZoneIds) {
            if (zoneId in results) continue
            val zone = runCatching { ZoneId.of(zoneId) }.getOrNull() ?: continue
            val utcOffset = Clocks.formatUtcOffset(zone.rules.getOffset(now))
            val defaultName = City.defaultLabel(zoneId)
            val zoneLower = zoneId.lowercase(Locale.ROOT)
            val zoneNorm = normalizeSearchToken(zoneId)
            val nameNorm = normalizeSearchToken(defaultName)
            val offsetLower = utcOffset.lowercase(Locale.ROOT)
            val score =
                when {
                    nameNorm == qNormalized || zoneNorm == qNormalized -> 90
                    nameNorm.startsWith(qNormalized) -> 70
                    zoneLower.contains(qLower) || zoneNorm.contains(qNormalized) -> 50
                    matchesUtcQuery(offsetLower, qLower) -> 35
                    else -> 0
                }
            if (score > 0) {
                results[zoneId] = score to toGenericPickerItem(zoneId, language, now, utcOffset)
            }
        }

        return results.values
            .sortedWith(compareByDescending<Pair<Int, PickerCityItem>> { it.first }.thenBy { it.second.displayName })
            .map { it.second }
    }

    private fun scoreEntry(
        entry: CityCatalogEntry,
        qLower: String,
        qNormalized: String,
        now: Instant,
    ): Int {
        val zone = runCatching { ZoneId.of(entry.zoneIdName) }.getOrNull() ?: return 0
        val utcOffset = Clocks.formatUtcOffset(zone.rules.getOffset(now))
        val candidates =
            listOf(
                entry.zhName,
                entry.enName,
                entry.zhCountry,
                entry.enCountry,
                City.defaultLabel(entry.zoneIdName),
                entry.zoneIdName,
            ) + entry.aliases

        var best = 0
        for ((index, candidate) in candidates.withIndex()) {
            val cLower = candidate.lowercase(Locale.ROOT)
            val cNorm = normalizeSearchToken(candidate)
            val candidateScore =
                when {
                    cLower == qLower || cNorm == qNormalized -> if (index < 2) 120 else 105
                    cLower.startsWith(qLower) || cNorm.startsWith(qNormalized) -> if (index < 2) 100 else 85
                    cLower.contains(qLower) || cNorm.contains(qNormalized) -> if (index < 2) 80 else 65
                    else -> 0
                }
            if (candidateScore > best) best = candidateScore
        }
        if (best == 0 && matchesUtcQuery(utcOffset.lowercase(Locale.ROOT), qLower)) {
            best = 55
        }
        if (best > 0 && entry.popular) best += 5
        return best
    }

    private fun toPickerItem(
        entry: CityCatalogEntry,
        language: AppLanguage,
        now: Instant,
        query: String,
    ): PickerCityItem {
        val zone = runCatching { ZoneId.of(entry.zoneIdName) }.getOrNull()
        val utcOffset = zone?.let { Clocks.formatUtcOffset(it.rules.getOffset(now)) } ?: "UTC"
        // If user explicitly searched Shanghai / 上海, show Shanghai / 上海 directly!
        val displayName =
            if (entry.zoneIdName == "Asia/Shanghai" && (query.contains("上海") || query.contains("shanghai"))) {
                if (language == AppLanguage.ZH_CN) "上海" else "Shanghai"
            } else {
                entry.localizedName(language)
            }
        val subtitle = "${entry.localizedCountry(language)} · ${entry.zoneIdName}"
        return PickerCityItem(
            zoneIdName = entry.zoneIdName,
            displayName = displayName,
            subtitle = subtitle,
            utcOffset = utcOffset,
            isPopular = entry.popular,
        )
    }

    private fun toGenericPickerItem(
        zoneIdName: String,
        language: AppLanguage,
        now: Instant,
        precomputedOffset: String? = null,
    ): PickerCityItem {
        val entry = entryByZone[zoneIdName]
        val utcOffset =
            precomputedOffset
                ?: runCatching { ZoneId.of(zoneIdName) }
                    .getOrNull()
                    ?.let { Clocks.formatUtcOffset(it.rules.getOffset(now)) }
                ?: "UTC"
        val displayName = entry?.localizedName(language) ?: City.defaultLabel(zoneIdName)
        val subtitle =
            if (entry != null) {
                "${entry.localizedCountry(language)} · $zoneIdName"
            } else {
                zoneIdName
            }
        return PickerCityItem(
            zoneIdName = zoneIdName,
            displayName = displayName,
            subtitle = subtitle,
            utcOffset = utcOffset,
            isPopular = false,
        )
    }

    private fun isBrowsableZone(zoneId: String): Boolean {
        if (zoneId == "UTC") return true
        if (!zoneId.contains('/')) return false
        return !zoneId.startsWith("Etc/") && !zoneId.startsWith("SystemV/")
    }

    private fun normalizeSearchToken(text: String): String =
        text
            .lowercase(Locale.ROOT)
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun matchesUtcQuery(
        utcOffsetLower: String,
        qLower: String,
    ): Boolean {
        val compactQ = qLower.replace(" ", "")
        if (compactQ == "utc" || compactQ == "gmt") return utcOffsetLower == "utc"
        val normalizedQ = compactQ.removePrefix("utc").removePrefix("gmt")
        if (normalizedQ.isEmpty()) return false
        val sign = normalizedQ.first()
        if (sign != '+' && sign != '-') return false
        val offsetPart = utcOffsetLower.removePrefix("utc")
        return offsetPart == normalizedQ ||
            offsetPart == "$sign${normalizedQ.drop(1).trimStart('0').ifEmpty { "0" }}"
    }
}
