package com.formicarium.app.i18n

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

enum class AppLanguage(val isoCode: String) {
    TR("tr"),
    EN("en");

    companion object {
        fun fromIso(code: String): AppLanguage = if (code.equals("tr", ignoreCase = true)) TR else EN

        /** "system" seçiliyse cihaz diline bakar; desteklenen tek diller Türkçe ve İngilizce. */
        fun resolve(tag: String, systemLocale: Locale): AppLanguage = when (tag) {
            "tr" -> TR
            "en" -> EN
            else -> if (systemLocale.language.equals("tr", ignoreCase = true)) TR else EN
        }
    }
}

fun systemLocale(context: Context): Locale = context.resources.configuration.locales[0]

fun resolveAppLanguage(tag: String, context: Context): AppLanguage =
    AppLanguage.resolve(tag, systemLocale(context))

/**
 * Seçilen uygulama dili için kaynakları çözen Context. "system" seçiliyse dokunulmaz.
 */
fun localizedContext(context: Context, tag: String): Context {
    if (tag != "tr" && tag != "en") return context
    val locale = Locale.forLanguageTag(tag)
    val config = Configuration(context.resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    return context.createConfigurationContext(config)
}
