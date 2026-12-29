 package fr.geotower.utils

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.os.SystemClock
import android.view.View
import androidx.annotation.StringRes
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import fr.geotower.R
import java.util.Locale

object AppLocale {
    const val LANGUAGE_SYSTEM = "Système"
    const val LANGUAGE_FRENCH = "Français"
    const val LANGUAGE_ENGLISH = "English"
    const val LANGUAGE_PORTUGUESE = "Português"
    const val LANGUAGE_ITALIAN = "Italiano"
    const val LANGUAGE_GERMAN = "Deutsch"
    const val LANGUAGE_SPANISH = "Español"

    private const val PREF_SYSTEM_LANGUAGE_CHANGE_OLD = "system_language_change_old"
    private const val PREF_SYSTEM_LANGUAGE_CHANGE_NEW = "system_language_change_new"
    private const val PENDING_LANGUAGE_GRACE_MS = 2_000L

    @Volatile
    private var pendingUserLanguage: String? = null

    @Volatile
    private var pendingUserLanguageSetAtMs: Long = 0L

    fun languageTagForPreference(language: String): String? = when {
        language.equals(LANGUAGE_FRENCH, ignoreCase = true) || language.equals("fr", ignoreCase = true) -> "fr"
        language.equals(LANGUAGE_ENGLISH, ignoreCase = true) || language.equals("en", ignoreCase = true) -> "en"
        language.equals(LANGUAGE_PORTUGUESE, ignoreCase = true) || language.equals("pt", ignoreCase = true) -> "pt"
        language.equals(LANGUAGE_ITALIAN, ignoreCase = true) || language.equals("it", ignoreCase = true) -> "it"
        language.equals(LANGUAGE_GERMAN, ignoreCase = true) || language.equals("de", ignoreCase = true) -> "de"
        language.equals(LANGUAGE_SPANISH, ignoreCase = true) || language.equals("es", ignoreCase = true) -> "es"
        else -> null
    }

    fun preferenceForLanguageTag(languageTag: String?): String {
        val normalized = languageTag?.trim()?.takeIf { it.isNotEmpty() } ?: return LANGUAGE_SYSTEM
        val language = Locale.forLanguageTag(normalized.replace('_', '-')).language.lowercase(Locale.ROOT)
        return when (language) {
            "fr" -> LANGUAGE_FRENCH
            "en" -> LANGUAGE_ENGLISH
            "pt" -> LANGUAGE_PORTUGUESE
            "it" -> LANGUAGE_ITALIAN
            "de" -> LANGUAGE_GERMAN
            "es" -> LANGUAGE_SPANISH
            else -> LANGUAGE_SYSTEM
        }
    }

    fun resolveEffectiveLanguage(context: Context, fallbackLanguage: String): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return fallbackLanguage
        }
        val localeManager = context.getSystemService(LocaleManager::class.java) ?: return fallbackLanguage
        val appLocales = localeManager.applicationLocales
        if (appLocales.isEmpty) {
            return LANGUAGE_SYSTEM
        }
        return preferenceForLanguageTag(appLocales[0]?.toLanguageTag())
    }

    fun syncApplicationLanguage(context: Context): String {
        val appPrefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        val hasStoredLanguage = appPrefs.contains("app_language")
        val storedLanguage = appPrefs.getString("app_language", LANGUAGE_SYSTEM) ?: LANGUAGE_SYSTEM
        val effectiveLanguage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Sur Android 13+, LocaleManager fait foi : l'utilisateur peut changer la langue
            // depuis les paramètres système sans passer par l'app.
            val resolved = resolveEffectiveLanguage(context, storedLanguage)
            val pending = pendingUserLanguage
            val withinGrace = pending != null &&
                (SystemClock.elapsedRealtime() - pendingUserLanguageSetAtMs) < PENDING_LANGUAGE_GRACE_MS
            if (pending != null && resolved == pending) {
                pendingUserLanguage = null
                pendingUserLanguageSetAtMs = 0L
            }
            if (withinGrace && pending != null && resolved != pending) {
                // LocaleManager.applicationLocales s'applique de façon asynchrone : ne pas
                // écraser le choix utilisateur ni afficher la bannière de changement système.
                pending
            } else {
                if (pending != null && !withinGrace) {
                    pendingUserLanguage = null
                    pendingUserLanguageSetAtMs = 0L
                }
                if (hasStoredLanguage && storedLanguage != resolved) {
                    saveSystemLanguageChangeNotice(appPrefs, storedLanguage, resolved)
                } else {
                    AppConfig.systemLanguageChangeNotice.value = loadSystemLanguageChangeNotice(appPrefs)
                }
                if (!hasStoredLanguage || storedLanguage != resolved) {
                    appPrefs.edit().putString("app_language", resolved).apply()
                }
                resolved
            }
        } else {
            if (!hasStoredLanguage) {
                appPrefs.edit().putString("app_language", LANGUAGE_SYSTEM).apply()
            }
            AppConfig.systemLanguageChangeNotice.value = null
            storedLanguage
        }
        AppConfig.appLanguage.value = effectiveLanguage
        updateDefaultLocale(context, effectiveLanguage)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            applyApplicationLocale(context, effectiveLanguage)
        }
        return effectiveLanguage
    }

    fun setUserSelectedLanguage(context: Context, language: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingUserLanguage = language
            pendingUserLanguageSetAtMs = SystemClock.elapsedRealtime()
        }
        val appPrefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        appPrefs.edit()
            .putString("app_language", language)
            .remove(PREF_SYSTEM_LANGUAGE_CHANGE_OLD)
            .remove(PREF_SYSTEM_LANGUAGE_CHANGE_NEW)
            .apply()
        AppConfig.systemLanguageChangeNotice.value = null
        AppConfig.appLanguage.value = language
        applyApplicationLocale(context, language)
    }

    fun clearSystemLanguageChangeNotice(context: Context) {
        val appPrefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        appPrefs.edit()
            .remove(PREF_SYSTEM_LANGUAGE_CHANGE_OLD)
            .remove(PREF_SYSTEM_LANGUAGE_CHANGE_NEW)
            .apply()
        AppConfig.systemLanguageChangeNotice.value = null
    }

    private fun saveSystemLanguageChangeNotice(
        appPrefs: SharedPreferences,
        previousLanguage: String,
        newLanguage: String
    ) {
        appPrefs.edit()
            .putString(PREF_SYSTEM_LANGUAGE_CHANGE_OLD, previousLanguage)
            .putString(PREF_SYSTEM_LANGUAGE_CHANGE_NEW, newLanguage)
            .apply()
        AppConfig.systemLanguageChangeNotice.value = AppConfig.SystemLanguageChangeNotice(
            previousLanguage = previousLanguage,
            newLanguage = newLanguage
        )
    }

    private fun loadSystemLanguageChangeNotice(
        appPrefs: SharedPreferences
    ): AppConfig.SystemLanguageChangeNotice? {
        val oldLang = appPrefs.getString(PREF_SYSTEM_LANGUAGE_CHANGE_OLD, null) ?: return null
        val newLang = appPrefs.getString(PREF_SYSTEM_LANGUAGE_CHANGE_NEW, null) ?: return null
        return AppConfig.SystemLanguageChangeNotice(
            previousLanguage = oldLang,
            newLanguage = newLang
        )
    }

    private fun systemLocaleList(context: Context?): LocaleList {
        if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val systemLocales = context.getSystemService(LocaleManager::class.java)?.systemLocales
            if (systemLocales != null && !systemLocales.isEmpty) {
                return systemLocales
            }
        }
        return Resources.getSystem().configuration.locales
    }

    fun getStringForDisplayLanguage(context: Context, language: String, @StringRes resId: Int): String {
        val tag = languageTagForPreference(language)
        if (tag != null) {
            return getString(context, language, resId)
        }
        val sysLocales = systemLocaleList(context)
        if (sysLocales.isEmpty) return context.getString(resId)
        val config = Configuration(context.resources.configuration).apply {
            setLocales(sysLocales)
            sysLocales[0]?.let(::setLayoutDirection)
        }
        return context.createConfigurationContext(config).getString(resId)
    }

    @StringRes
    fun languageDisplayNameRes(language: String): Int = when {
        language.equals(LANGUAGE_FRENCH, ignoreCase = true) || language.equals("fr", ignoreCase = true) -> R.string.language_french_name
        language.equals(LANGUAGE_ENGLISH, ignoreCase = true) || language.equals("en", ignoreCase = true) -> R.string.language_english_name
        language.equals(LANGUAGE_PORTUGUESE, ignoreCase = true) || language.equals("pt", ignoreCase = true) -> R.string.language_portuguese_name
        language.equals(LANGUAGE_ITALIAN, ignoreCase = true) || language.equals("it", ignoreCase = true) -> R.string.language_italian_name
        language.equals(LANGUAGE_GERMAN, ignoreCase = true) || language.equals("de", ignoreCase = true) -> R.string.language_german_name
        language.equals(LANGUAGE_SPANISH, ignoreCase = true) || language.equals("es", ignoreCase = true) -> R.string.language_spanish_name
        else -> R.string.language_system
    }

    fun languageFlag(language: String): String = when {
        language.equals(LANGUAGE_FRENCH, ignoreCase = true) || language.equals("fr", ignoreCase = true) -> "\uD83C\uDDEB\uD83C\uDDF7"
        language.equals(LANGUAGE_ENGLISH, ignoreCase = true) || language.equals("en", ignoreCase = true) -> "\uD83C\uDDEC\uD83C\uDDE7"
        language.equals(LANGUAGE_PORTUGUESE, ignoreCase = true) || language.equals("pt", ignoreCase = true) -> "\uD83C\uDDF5\uD83C\uDDF9"
        language.equals(LANGUAGE_ITALIAN, ignoreCase = true) || language.equals("it", ignoreCase = true) -> "\uD83C\uDDEE\uD83C\uDDF9"
        language.equals(LANGUAGE_GERMAN, ignoreCase = true) || language.equals("de", ignoreCase = true) -> "\uD83C\uDDE9\uD83C\uDDEA"
        language.equals(LANGUAGE_SPANISH, ignoreCase = true) || language.equals("es", ignoreCase = true) -> "\uD83C\uDDEA\uD83C\uDDF8"
        language.equals(LANGUAGE_SYSTEM, ignoreCase = true) -> "\uD83D\uDCF1"
        else -> "\uD83C\uDF10"
    }

    fun localizedConfiguration(
        base: Configuration,
        language: String,
        context: Context? = null
    ): Configuration {
        val languageTag = languageTagForPreference(language)
        val locales = if (languageTag != null) {
            LocaleList(Locale.forLanguageTag(languageTag))
        } else {
            systemLocaleList(context)
        }
        if (locales.isEmpty) return Configuration(base)
        return Configuration(base).apply {
            setLocales(locales)
            locales[0]?.let(::setLayoutDirection)
        }
    }

    fun localizedContext(
        context: Context,
        language: String,
        baseConfiguration: Configuration = context.resources.configuration
    ): Context {
        return context.createConfigurationContext(
            localizedConfiguration(baseConfiguration, language, context)
        )
    }

    internal fun updateDefaultLocale(locale: Locale?) {
        if (locale != null && Locale.getDefault() != locale) {
            Locale.setDefault(locale)
        }
    }

    private fun updateDefaultLocale(context: Context?, language: String) {
        val languageTag = languageTagForPreference(language)
        val targetLocale = if (languageTag != null) {
            Locale.forLanguageTag(languageTag)
        } else {
            systemLocaleList(context)[0]
        }
        updateDefaultLocale(targetLocale)
    }

    fun getString(context: Context, language: String, @StringRes resId: Int, vararg formatArgs: Any): String {
        val localizedContext = localizedContext(context, language)
        return if (formatArgs.isEmpty()) {
            localizedContext.getString(resId)
        } else {
            localizedContext.getString(resId, *formatArgs)
        }
    }

    fun applyApplicationLocale(context: Context, language: String) {
        val languageTag = languageTagForPreference(language)
        updateDefaultLocale(context, language)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // Android 7-12 ne connaissent pas les locales par application. Mettre à jour les
            // ressources de l'Activity est indispensable ici : les Dialog/ModalBottomSheet
            // créent une fenêtre avec ce contexte et sinon retombent sur values/ (anglais).
            val configuration = Configuration(context.resources.configuration).apply {
                val locales = languageTag?.let(LocaleList::forLanguageTags) ?: LocaleList.getDefault()
                setLocales(locales)
                setLayoutDirection(locales[0] ?: Locale.getDefault())
            }

            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(configuration, context.resources.displayMetrics)

            // Les services qui construisent une fenêtre à partir de l'application peuvent
            // conserver ses Resources plutôt que celles de l'Activity.
            val applicationContext = context.applicationContext
            if (applicationContext !== context) {
                @Suppress("DEPRECATION")
                applicationContext.resources.updateConfiguration(
                    configuration,
                    applicationContext.resources.displayMetrics
                )
            }
            return
        }

        val locales = if (languageTag == null) {
            LocaleList.getEmptyLocaleList()
        } else {
            LocaleList.forLanguageTags(languageTag)
        }
        context.getSystemService(LocaleManager::class.java).applicationLocales = locales
    }
}

@Composable
fun GeoTowerLocaleProvider(
    language: String = AppConfig.appLanguage.value,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val localizedConfiguration = remember(language, baseConfiguration, baseContext) {
        AppLocale.localizedConfiguration(baseConfiguration, language, baseContext)
    }
    val localizedContext = remember(baseContext, language, baseConfiguration) {
        AppLocale.localizedContext(baseContext, language, baseConfiguration)
    }
    val localizedResources = remember(localizedContext) { localizedContext.resources }
    val localizedLayoutDirection = if (localizedConfiguration.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
    SideEffect {
        AppLocale.updateDefaultLocale(localizedConfiguration.locales[0])
    }
    // On capture l'Activity AVANT que LocalContext ne soit remplacé par un createConfigurationContext()
    // (qui renvoie un ContextImpl ne contenant plus l'Activity dans sa chaîne). Sans ça, en aval,
    // LocalActivity.current et `LocalContext as? Activity` valent tous deux null dès qu'une langue est forcée.
    val activity = remember(baseContext) { baseContext.findActivity() }

    if (activityResultRegistryOwner != null && onBackPressedDispatcherOwner != null) {
        CompositionLocalProvider(
            LocalActivityResultRegistryOwner provides activityResultRegistryOwner,
            LocalOnBackPressedDispatcherOwner provides onBackPressedDispatcherOwner,
            LocalActivity provides activity,
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedConfiguration,
            LocalResources provides localizedResources,
            LocalLayoutDirection provides localizedLayoutDirection,
            content = content
        )
    } else {
        CompositionLocalProvider(
            LocalActivity provides activity,
            LocalContext provides localizedContext,
            LocalConfiguration provides localizedConfiguration,
            LocalResources provides localizedResources,
            LocalLayoutDirection provides localizedLayoutDirection,
            content = content
        )
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
