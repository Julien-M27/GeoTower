package fr.geotower.utils

import android.content.Context
import android.os.Build
import fr.geotower.R
import java.text.DateFormat
import java.text.DateFormatSymbols
import java.text.Normalizer
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object LocalizedDateLabels {
    fun monthName(context: Context, monthIndex: String): String {
        val month = monthIndex.toIntOrNull()?.takeIf { it in 1..12 } ?: return ""
        val locale = context.currentLocale()
        return DateFormatSymbols.getInstance(locale)
            .months
            .getOrNull(month - 1)
            .orEmpty()
            .localizedTitlecase(locale)
    }

    fun formatMonthlyVersion(context: Context, rawName: String): String {
        if (
            rawName.isBlank() ||
            rawName == "-" ||
            rawName == context.getString(R.string.appstrings_about_download_new_database)
        ) {
            return rawName
        }

        return formatMonthlyVersionLabel(
            rawName = rawName,
            locale = context.currentLocale(),
            formattedDateProvider = { yyyymmdd -> formatVersionDate(context, yyyymmdd) }
        )
    }

    internal fun formatMonthlyVersionLabel(
        rawName: String,
        locale: Locale,
        formattedDateProvider: (String) -> String = { yyyymmdd ->
            formatVersionDate(rawValue = yyyymmdd, languagePreference = locale.language)
        }
    ): String {
        val cleanName = rawName.trim()
        val ymdMatch = Regex("""^(\d{4})(\d{2})(\d{2}).*""").find(cleanName)
            ?: Regex("""^(\d{4})-(\d{2})-(\d{2})(?:\D.*)?$""").find(cleanName)
        val dmyMatch = if (ymdMatch == null) {
            Regex("""^(\d{2})/(\d{2})/(\d{4})(?:\D.*)?$""").find(cleanName)
        } else {
            null
        }
        if (ymdMatch != null || dmyMatch != null) {
            val year = ymdMatch?.groupValues?.get(1) ?: dmyMatch!!.groupValues[3]
            val month = ymdMatch?.groupValues?.get(2) ?: dmyMatch!!.groupValues[2]
            val day = ymdMatch?.groupValues?.get(3) ?: dmyMatch!!.groupValues[1]
            val monthInt = month.toIntOrNull()?.takeIf { it in 1..12 }
            val monthLabel = monthInt?.let {
                DateFormatSymbols.getInstance(locale)
                    .months
                    .getOrNull(it - 1)
                    .orEmpty()
                    .localizedTitlecase(locale)
            }.orEmpty()
            if (monthLabel.isNotEmpty()) {
                val compactDate = "$year$month$day"
                val formattedDate = formattedDateProvider(compactDate)
                return if (formattedDate.isNotBlank() && formattedDate != compactDate) {
                    "$monthLabel $year\n$formattedDate"
                } else {
                    "$monthLabel $year"
                }
            }
        }
        return rawName
    }

    fun formatVersionDate(
        context: Context? = null,
        rawValue: String,
        languagePreference: String? = null
    ): String {
        val cleanValue = rawValue.trim()
        if (cleanValue.isBlank() || cleanValue == "-") return cleanValue.ifBlank { "-" }

        val parsedDate = versionDatePatterns.firstNotNullOfOrNull { pattern ->
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
            }.parseFull(cleanValue)
        }

        return if (parsedDate != null) {
            val locale = localeFor(context, languagePreference)
            if (locale.language == Locale.FRENCH.language) {
                SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(parsedDate)
            } else {
                DateFormat.getDateInstance(DateFormat.SHORT, locale).format(parsedDate)
            }
        } else {
            rawValue
        }
    }

    /**
     * Horodatage (ms) d'une donnée produite sur l'appareil -> « date\n<à> heure », même mise en forme
     * que les versions de bases. On connaît alors la minute exacte, pas seulement le jour.
     */
    fun formatVersionDateTime(context: Context, millis: Long, timeAtLabel: String): String {
        val locale = context.currentLocale()
        val moment = java.util.Date(millis)
        val date = DateFormat.getDateInstance(DateFormat.SHORT, locale).format(moment)
        val time = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(moment)
        return "$date\n$timeAtLabel $time"
    }

    /** Format court date + heure dans la langue choisie dans GeoTower, pas celle du système. */
    fun formatShortDateTime(
        context: Context? = null,
        millis: Long,
        languagePreference: String? = null
    ): String {
        val locale = localeFor(context, languagePreference)

        // Sur Android 7, les données ICU de certaines images système peuvent conserver un
        // indicateur AM/PM même pour la locale française (selon le réglage 12/24 h du téléphone).
        // La convention française attendue par l'application est toujours une heure sur 24 h.
        if (locale.language == Locale.FRENCH.language) {
            return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
                .format(java.util.Date(millis))
        }

        return DateFormat.getDateTimeInstance(
            DateFormat.SHORT,
            DateFormat.SHORT,
            locale
        ).format(java.util.Date(millis))
    }

    /** Format court d'une date dans la langue choisie dans GeoTower, pas celle du système. */
    fun formatShortDate(
        context: Context? = null,
        millis: Long,
        languagePreference: String? = null
    ): String {
        val locale = localeFor(context, languagePreference)
        return if (locale.language == Locale.FRENCH.language) {
            SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(java.util.Date(millis))
        } else {
            DateFormat.getDateInstance(DateFormat.SHORT, locale).format(java.util.Date(millis))
        }
    }

    /** Format long d'une date, avec le nom complet du mois. */
    fun formatLongDate(
        context: Context,
        millis: Long,
        languagePreference: String? = null
    ): String {
        val locale = localeFor(context, languagePreference)
        return if (locale.language == Locale.FRENCH.language) {
            SimpleDateFormat("d MMMM yyyy", Locale.FRANCE).format(java.util.Date(millis))
        } else {
            DateFormat.getDateInstance(DateFormat.LONG, locale).format(java.util.Date(millis))
        }
    }

    /** Format long d'une date et d'une heure, avec le nom complet du mois. */
    fun formatLongDateTime(
        context: Context,
        millis: Long,
        languagePreference: String? = null
    ): String {
        val locale = localeFor(context, languagePreference)
        return if (locale.language == Locale.FRENCH.language) {
            SimpleDateFormat("d MMMM yyyy HH:mm", Locale.FRANCE).format(java.util.Date(millis))
        } else {
            DateFormat.getDateTimeInstance(
                DateFormat.LONG,
                DateFormat.SHORT,
                locale
            ).format(java.util.Date(millis))
        }
    }

    private fun localeFor(context: Context?, languagePreference: String?): Locale {
        return languagePreference
            ?.let(AppLocale::languageTagForPreference)
            ?.let(Locale::forLanguageTag)
            ?: context?.currentLocale()
            ?: Locale.getDefault()
    }

    /**
     * Horodatage ISO 8601 produit par le serveur (« 2026-08-02T04:15:00Z » pour les sites HS,
     * « 2026-07-24T02:15:00+00:00 » pour la base eNB) -> millisecondes, 0 si absent ou illisible.
     * Volontairement séparé de [versionDatePatterns] : une date seule n'est pas un instant, la
     * convertir donnerait minuit et un faux « à 00:00 ».
     */
    fun isoInstantMillis(rawValue: String?): Long {
        val value = rawValue?.trim().orEmpty()
        if (value.isBlank()) return 0L

        val normalized = withMillisecondPrecision(value)
        return instantPatterns.firstNotNullOfOrNull { pattern ->
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                // Pour SimpleDateFormat, le « Z » de ce motif est une lettre littérale : sans ce
                // forçage l'instant serait lu dans le fuseau du téléphone, donc décalé.
                if (pattern.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
            }.parseFull(normalized)?.time
        } ?: 0L
    }

    /**
     * `datetime.isoformat()` publie des MICROsecondes (« 2026-08-02T18:00:02.123456+00:00 », cf. le
     * `generated_at` de la base en ligne). Aucun motif SimpleDateFormat ne les décrit : `SSS`
     * lirait 123 456 millisecondes, valeur hors plage donc refusée, et l'instant serait perdu. On
     * ramène la fraction à trois chiffres avant d'essayer les motifs.
     */
    private fun withMillisecondPrecision(value: String): String {
        val fraction = Regex("""\.(\d{4,})""").find(value) ?: return value
        return value.replaceRange(fraction.range, "." + fraction.groupValues[1].take(3))
    }

    fun formatQuarterlyVersion(context: Context, rawValue: String): String {
        val cleanValue = rawValue.trim()
        if (cleanValue.isBlank() || cleanValue == "-") return cleanValue.ifBlank { "-" }

        val normalized = cleanValue.uppercase(Locale.ROOT)
        val match = Regex("""(20\d{2})[\s_-]*(?:T|Q)[\s_-]*([1-4])""").find(normalized)
            ?: Regex("""(?:T|Q)[\s_-]*([1-4])[\s_-]*(20\d{2})""").find(normalized)
        if (match == null) return rawValue

        val values = match.groupValues.drop(1)
        val year = values.firstOrNull { it.startsWith("20") } ?: return rawValue
        val quarter = values.firstOrNull { it.length == 1 && it[0] in '1'..'4' } ?: return rawValue
        val quarterPrefix = when (context.currentLocale().language.lowercase(Locale.ROOT)) {
            "fr", "es", "it", "pt" -> "T"
            else -> "Q"
        }
        return "$quarterPrefix$quarter $year"
    }

    fun formatWeeklyVersionWithWeekNumber(context: Context, dateStr: String): String {
        if (dateStr.isBlank() || dateStr == "-" || !dateStr.contains("/")) return dateStr

        val locale = context.currentLocale()
        return try {
            val date = SimpleDateFormat("dd/MM/yyyy", locale).parse(dateStr)
            if (date == null) {
                dateStr
            } else {
                val calendar = Calendar.getInstance(locale).apply {
                    firstDayOfWeek = Calendar.MONDAY
                    minimalDaysInFirstWeek = 4
                    time = date
                }
                context.getString(
                    R.string.version_week_number_with_date,
                    calendar.get(Calendar.WEEK_OF_YEAR),
                    dateStr
                )
            }
        } catch (_: Exception) {
            dateStr
        }
    }

    fun formatPhotoExifMonth(context: Context, rawValue: String): String {
        val cleanValue = rawValue.trim().replace(Regex("\\s+"), " ")
        if (cleanValue.isEmpty()) return cleanValue

        val year = Regex("""\b(\d{4})\b""").find(cleanValue)?.groupValues?.get(1)
        val monthIndex = photoExifMonthIndex(cleanValue)

        return if (year != null && monthIndex != null) {
            "${monthName(context, monthIndex)} $year"
        } else {
            cleanValue.localizedTitlecase(context.currentLocale())
        }
    }

    fun formatPhotoExifDate(context: Context, rawValue: String): String {
        val cleanValue = rawValue.trim().replace(Regex("\\s+"), " ")
        if (cleanValue.isEmpty()) return cleanValue

        val parsedDate = photoExifDatePatterns.firstNotNullOfOrNull { pattern ->
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
            }.parseFull(cleanValue)
        }

        return if (parsedDate != null) {
            SimpleDateFormat("d MMMM yyyy", context.currentLocale()).format(parsedDate)
        } else {
            cleanValue.localizedTitlecase(context.currentLocale())
        }
    }

    private fun photoExifMonthIndex(rawValue: String): String? {
        Regex("""\b(\d{4})[-_/](\d{1,2})\b""").find(rawValue)
            ?.groupValues
            ?.getOrNull(2)
            ?.toPhotoExifMonthIndexOrNull()
            ?.let { return it }

        Regex("""\b(\d{1,2})[-_/](\d{4})\b""").find(rawValue)
            ?.groupValues
            ?.getOrNull(1)
            ?.toPhotoExifMonthIndexOrNull()
            ?.let { return it }

        Regex("""\b(\d{4})(\d{2})(?:\d{2})?\b""").find(rawValue)
            ?.groupValues
            ?.getOrNull(2)
            ?.toPhotoExifMonthIndexOrNull()
            ?.let { return it }

        val normalizedValue = rawValue.normalizedMonthSearchText()
        return photoExifMonthNamesByIndex.firstNotNullOfOrNull { (index, names) ->
            index.takeIf { names.any { monthName -> normalizedValue.contains(monthName) } }
        }
    }

    private fun Context.currentLocale(): Locale {
        val configuration = resources.configuration
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.locales[0]
        } else {
            @Suppress("DEPRECATION")
            configuration.locale
        }
    }

    private fun String.toPhotoExifMonthIndexOrNull(): String? {
        val month = toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        return month.toString().padStart(2, '0')
    }

    private fun String.normalizedMonthSearchText(): String {
        return Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
    }

    private fun String.localizedTitlecase(locale: Locale): String {
        return replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
        }
    }

    private fun SimpleDateFormat.parseFull(value: String): java.util.Date? {
        val position = ParsePosition(0)
        val date = parse(value, position) ?: return null
        return date.takeIf { position.index == value.length }
    }

    private val photoExifDatePatterns = listOf(
        "yyyy-MM-dd",
        "yyyy/MM/dd",
        "yyyy_MM_dd",
        "yyyyMMdd",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )

    /** Date + heure uniquement : « XXX » couvre aussi bien « Z » que « +02:00 ». */
    private val instantPatterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd HH:mm:ss"
    )

    private val versionDatePatterns = listOf(
        "yyyy-MM-dd",
        "yyyy/MM/dd",
        "yyyy_MM_dd",
        "yyyyMMdd",
        "dd/MM/yyyy",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )

    private val photoExifMonthNamesByIndex = mapOf(
        "01" to listOf("janvier", "january", "janeiro", "gennaio", "januar", "enero"),
        "02" to listOf("fevrier", "february", "fevereiro", "febbraio", "februar"),
        "03" to listOf("mars", "march", "marco", "marzo", "marz"),
        "04" to listOf("avril", "april", "abril", "aprile"),
        "05" to listOf("mai", "may", "maio", "maggio", "mayo"),
        "06" to listOf("juin", "june", "junho", "giugno", "juni", "junio"),
        "07" to listOf("juillet", "july", "julho", "luglio", "juli", "julio"),
        "08" to listOf("aout", "august", "agosto"),
        "09" to listOf("septembre", "september", "setembro", "settembre", "septiembre"),
        "10" to listOf("octobre", "october", "outubro", "ottobre", "oktober", "octubre"),
        "11" to listOf("novembre", "november", "novembro", "noviembre"),
        "12" to listOf("decembre", "december", "dezembro", "dicembre", "dezember", "diciembre")
    )
}
