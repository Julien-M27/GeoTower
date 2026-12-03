package fr.geotower.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLocaleTest {

    @Test
    fun preferenceForLanguageTagMapsSupportedLanguagesAndRegionalVariants() {
        assertEquals(AppLocale.LANGUAGE_FRENCH, AppLocale.preferenceForLanguageTag("fr"))
        assertEquals(AppLocale.LANGUAGE_FRENCH, AppLocale.preferenceForLanguageTag("fr-FR"))
        assertEquals(AppLocale.LANGUAGE_ENGLISH, AppLocale.preferenceForLanguageTag("en"))
        assertEquals(AppLocale.LANGUAGE_ENGLISH, AppLocale.preferenceForLanguageTag("en-US"))
        assertEquals(AppLocale.LANGUAGE_PORTUGUESE, AppLocale.preferenceForLanguageTag("pt"))
        assertEquals(AppLocale.LANGUAGE_PORTUGUESE, AppLocale.preferenceForLanguageTag("pt_BR"))
        assertEquals(AppLocale.LANGUAGE_ITALIAN, AppLocale.preferenceForLanguageTag("it-IT"))
        assertEquals(AppLocale.LANGUAGE_GERMAN, AppLocale.preferenceForLanguageTag("de-DE"))
        assertEquals(AppLocale.LANGUAGE_SPANISH, AppLocale.preferenceForLanguageTag("es-ES"))
    }

    @Test
    fun preferenceForLanguageTagFallsBackToSystemForEmptyOrUnsupported() {
        assertEquals(AppLocale.LANGUAGE_SYSTEM, AppLocale.preferenceForLanguageTag(null))
        assertEquals(AppLocale.LANGUAGE_SYSTEM, AppLocale.preferenceForLanguageTag(""))
        assertEquals(AppLocale.LANGUAGE_SYSTEM, AppLocale.preferenceForLanguageTag("   "))
        assertEquals(AppLocale.LANGUAGE_SYSTEM, AppLocale.preferenceForLanguageTag("ja-JP"))
    }

    @Test
    fun languageTagRoundTripsAllSupportedLanguages() {
        val supported = listOf(
            AppLocale.LANGUAGE_FRENCH,
            AppLocale.LANGUAGE_ENGLISH,
            AppLocale.LANGUAGE_PORTUGUESE,
            AppLocale.LANGUAGE_ITALIAN,
            AppLocale.LANGUAGE_GERMAN,
            AppLocale.LANGUAGE_SPANISH
        )
        supported.forEach { language ->
            val tag = AppLocale.languageTagForPreference(language)
            assertEquals(language, AppLocale.preferenceForLanguageTag(tag))
        }
        assertNull(AppLocale.languageTagForPreference(AppLocale.LANGUAGE_SYSTEM))
    }
}
