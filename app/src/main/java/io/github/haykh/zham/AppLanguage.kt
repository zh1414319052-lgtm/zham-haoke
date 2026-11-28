package io.github.haykh.zham

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/**
 * Supported UI languages for Zham / 极简世界时钟.
 *
 * Resolution strictly inspects ONLY the first item of the system language priority list:
 * - Any `zh` variant (`zh`, `zh-CN`, `zh-SG`, `zh-TW`, `zh-HK`, `zh-Hans`, `zh-Hant`, ...) -> [ZH_CN]
 * - Any `en` variant -> [EN]
 * - Any other primary language or unavailable locale -> [EN]
 */
enum class AppLanguage(
    val locale: Locale,
) {
    ZH_CN(Locale.SIMPLIFIED_CHINESE),
    EN(Locale.ENGLISH),
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }
val LocalAppLocale = staticCompositionLocalOf { Locale.ENGLISH }

object AppLanguageResolver {
    /**
     * Pure JVM-testable resolver operating on BCP-47 / Java locale tags in priority order.
     * Only the FIRST non-empty entry determines the result; secondary candidates are never scanned.
     */
    fun resolveFromTags(localeTags: List<String>): AppLanguage {
        val primary = localeTags.firstOrNull()?.trim().orEmpty()
        if (primary.isEmpty()) return AppLanguage.EN
        val normalized = primary.replace('_', '-')
        val primarySubtag = normalized.substringBefore('-').lowercase(Locale.ROOT)
        return if (primarySubtag == "zh") AppLanguage.ZH_CN else AppLanguage.EN
    }

    fun resolveFromLocale(primaryLocale: Locale?): AppLanguage {
        if (primaryLocale == null) return AppLanguage.EN
        val tag = primaryLocale.toLanguageTag().ifBlank { primaryLocale.language }
        return resolveFromTags(listOf(tag))
    }

    /**
     * Reads the OS system primary locale directly from [Resources.getSystem],
     * avoiding any app-overridden locale or secondary fallback locale.
     */
    fun resolveSystemPrimaryLanguage(): AppLanguage {
        val systemLocales =
            runCatching { Resources.getSystem()?.configuration?.locales }.getOrNull()
        val primaryLocale =
            if (systemLocales != null && !systemLocales.isEmpty) {
                systemLocales[0]
            } else {
                null
            }
        return resolveFromLocale(primaryLocale)
    }

    /**
     * Wraps [base] with a configuration pinned to the single resolved [Locale],
     * preventing Android's resource loader from matching secondary Chinese entries
     * when the system primary language is English or another non-Chinese language.
     */
    fun wrapContext(
        base: Context,
        language: AppLanguage = resolveSystemPrimaryLanguage(),
    ): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(language.locale))
        return base.createConfigurationContext(config)
    }
}
