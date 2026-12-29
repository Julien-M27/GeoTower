package fr.geotower.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import fr.geotower.data.db.EnbDatabaseValidator
import fr.geotower.utils.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lecture de `geotower_fr_enb.db` (identifiants reseau eNB/gNB, source partenaire eNB-Analytics).
 *
 * Comme [RadioRepository], la base n'est pas geree par Room : elle est ouverte en lecture seule a
 * la requete. Elle est optionnelle - si elle n'est pas installee, tout renvoie un resultat vide et
 * l'appelant n'affiche simplement rien.
 *
 * Le rattachement se fait par `id_support` **et** operateur : un pylone mutualise porte les
 * stations de plusieurs operateurs, seul le MNC permet de choisir la bonne. Les MNC d'un operateur
 * sont lus dans `enb_source.mnc_list` et non deduits : Free apporte 208-15 **et** 208-16, s'en
 * tenir au MNC principal ferait disparaitre ses identifiants secondaires.
 */
class EnbRepository(private val context: Context) {

    /** Identifiants d'un site, par technologie. Une station peut en porter plusieurs. */
    data class SiteNetworkIds(
        val lte: List<Long> = emptyList(),
        val nr: List<Long> = emptyList(),
        val isEstimated: Boolean = false
    ) {
        val isEmpty: Boolean get() = lte.isEmpty() && nr.isEmpty()
    }

    fun isInstalled(): Boolean = databaseFile().isFile

    suspend fun getIdentifiersForSupport(
        idSupport: String?,
        operator: String?,
        latitude: Double? = null,
        longitude: Double? = null
    ): SiteNetworkIds = withContext(Dispatchers.IO) {
        val plmns = plmnsForOperator(operator, latitude, longitude)
        if (plmns.isEmpty()) return@withContext SiteNetworkIds()
        if (!databaseFile().isFile) return@withContext SiteNetworkIds()

        val mcc = plmns.first().take(3).toIntOrNull() ?: return@withContext SiteNetworkIds()
        val supportId = idSupport?.trim()?.toLongOrNull()

        try {
            withReadableDatabase { db ->
                val mncs = plmns.flatMap { readMncList(db, it) }.distinct()
                if (mncs.isEmpty()) return@withReadableDatabase SiteNetworkIds()

                val placeholders = mncs.joinToString(",") { "?" }

                // 1. Recherche prioritaire directe par id_support officiel si disponible
                if (supportId != null && supportId > 0L) {
                    val args = (listOf(mcc.toString()) + mncs.map { it.toString() } + supportId.toString()).toTypedArray()
                    val lte = mutableListOf<Long>()
                    val nr = mutableListOf<Long>()

                    db.rawQuery(
                        "SELECT techno, enb FROM enb_cell " +
                            "WHERE mcc = ? AND mnc IN ($placeholders) AND id_support = ? " +
                            "ORDER BY techno, enb",
                        args
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            when (cursor.getInt(0)) {
                                TECHNO_LTE -> lte += cursor.getLong(1)
                                TECHNO_NR -> nr += cursor.getLong(1)
                            }
                        }
                    }

                    if (lte.isNotEmpty() || nr.isNotEmpty()) {
                        return@withReadableDatabase SiteNetworkIds(lte = lte, nr = nr, isEstimated = false)
                    }
                }

                // 2. Recherche par proximité géographique (fallback) si coordonnées valides
                if (latitude != null && longitude != null && latitude != 0.0 && longitude != 0.0) {
                    val latE6 = Math.round(latitude * 1_000_000.0)
                    val lonE6 = Math.round(longitude * 1_000_000.0)
                    val cosLat = Math.cos(Math.toRadians(latitude)).coerceAtLeast(0.01)

                    val deltaLatE6 = 500L
                    val deltaLonE6 = Math.round(500L / cosLat).coerceAtLeast(deltaLatE6)

                    val minLat = latE6 - deltaLatE6
                    val maxLat = latE6 + deltaLatE6
                    val minLon = lonE6 - deltaLonE6
                    val maxLon = lonE6 + deltaLonE6

                    val geoArgs = (listOf(mcc.toString()) + mncs.map { it.toString() } + arrayOf(
                        minLat.toString(), maxLat.toString(), minLon.toString(), maxLon.toString()
                    )).toTypedArray()

                    val lte = mutableListOf<Long>()
                    val nr = mutableListOf<Long>()

                    db.rawQuery(
                        "SELECT techno, enb, lat_e6, lon_e6 FROM enb_cell " +
                            "WHERE mcc = ? AND mnc IN ($placeholders) " +
                            "  AND (id_support IS NULL OR id_support <= 0) " +
                            "  AND lat_e6 BETWEEN ? AND ? " +
                            "  AND lon_e6 BETWEEN ? AND ? " +
                            "ORDER BY techno, enb",
                        geoArgs
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            val cellLatE6 = cursor.getLong(2)
                            val cellLonE6 = cursor.getLong(3)
                            val dist = distanceMetersE6(latE6, lonE6, cellLatE6, cellLonE6, cosLat)
                            if (dist <= MAX_ESTIMATION_DISTANCE_METERS) {
                                when (cursor.getInt(0)) {
                                    TECHNO_LTE -> lte += cursor.getLong(1)
                                    TECHNO_NR -> nr += cursor.getLong(1)
                                }
                            }
                        }
                    }

                    if (lte.isNotEmpty() || nr.isNotEmpty()) {
                        return@withReadableDatabase SiteNetworkIds(
                            lte = lte.distinct(),
                            nr = nr.distinct(),
                            isEstimated = true
                        )
                    }
                }

                SiteNetworkIds()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "eNB identifiers lookup failed", e)
            SiteNetworkIds()
        }
    }

    private fun readMncList(db: SQLiteDatabase, plmn: String): List<Int> {
        db.rawQuery("SELECT mnc_list FROM enb_source WHERE plmn = ? LIMIT 1", arrayOf(plmn)).use { cursor ->
            if (!cursor.moveToFirst()) return emptyList()
            return cursor.getString(0).orEmpty()
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
        }
    }

    private fun <T> withReadableDatabase(block: (SQLiteDatabase) -> T): T {
        val file = databaseFile()
        val db = getOrOpenCachedDatabase(file)
        return block(db)
    }

    private fun databaseFile(): File = context.getDatabasePath(EnbDatabaseValidator.DB_NAME)

    companion object {
        private val dbLock = Any()
        private var cachedDb: SQLiteDatabase? = null
        private var cachedPath: String? = null
        private var cachedSignature: Long = -1L

        private fun getOrOpenCachedDatabase(file: File): SQLiteDatabase {
            val signature = file.lastModified() xor (file.length() shl 1)
            val path = file.absolutePath
            synchronized(dbLock) {
                val existing = cachedDb
                if (existing != null && existing.isOpen && cachedPath == path && cachedSignature == signature) {
                    return existing
                }
                runCatching { existing?.close() }
                val opened = SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY)
                cachedDb = opened
                cachedPath = path
                cachedSignature = signature
                return opened
            }
        }

        fun closeCachedDatabase() {
            synchronized(dbLock) {
                runCatching { cachedDb?.close() }
                cachedDb = null
                cachedPath = null
                cachedSignature = -1L
            }
        }
        const val TECHNO_LTE = 4
        const val TECHNO_NR = 5
        const val MAX_ESTIMATION_DISTANCE_METERS = 40.0
        private const val TAG = "GeoTowerEnbDb"

        fun distanceMetersE6(
            lat1E6: Long,
            lon1E6: Long,
            lat2E6: Long,
            lon2E6: Long,
            cosLat: Double = Math.cos(Math.toRadians((lat1E6 + lat2E6) / 2_000_000.0))
        ): Double {
            val dy = (lat2E6 - lat1E6) * 0.111139
            val dx = (lon2E6 - lon1E6) * 0.111139 * cosLat
            return Math.hypot(dx, dy)
        }

        /**
         * Resolves all PLMNs (MCC + MNC) for an operator in Métropole (208) or French Outre-mer
         * (340 Antilles/Guyane, 546 Nouvelle-Calédonie, 547 Polynésie, 647 Réunion/Mayotte).
         * Labels match `ref_operateur` in the official ANFR `geotower_fr.db`.
         * Monaco (MCC 212) is intentionally excluded.
         */
        fun plmnsForOperator(
            operator: String?,
            latitude: Double? = null,
            longitude: Double? = null
        ): List<String> {
            if (operator == null) return emptyList()
            if (latitude != null && longitude != null) {
                when {
                    // Antilles / Guyane (MCC 340)
                    latitude in -6.0..20.0 && longitude in -66.0..-50.0 -> return when {
                        operator.contains("ORANGE", ignoreCase = true) -> listOf("34001")
                        operator.contains("OUTREMER", ignoreCase = true) ||
                            operator.contains("SFR", ignoreCase = true) -> listOf("34002")
                        operator.contains("FREE", ignoreCase = true) -> listOf("34004")
                        operator.contains("DAUPHIN", ignoreCase = true) -> listOf("34008")
                        operator.contains("DIGICEL", ignoreCase = true) -> listOf("34020")
                        else -> emptyList()
                    }
                    // Nouvelle-Calédonie (MCC 546)
                    latitude in -24.0..-18.0 && longitude in 162.0..169.0 -> return when {
                        operator.contains("OPT", ignoreCase = true) -> listOf("54601")
                        else -> emptyList()
                    }
                    // Polynésie française (MCC 547)
                    latitude in -28.0..-6.0 && longitude in -155.0..-134.0 -> return when {
                        operator.contains("VITI", ignoreCase = true) -> listOf("54705")
                        operator.contains("PMT", ignoreCase = true) ||
                            operator.contains("VODAFONE", ignoreCase = true) -> listOf("54715")
                        operator.contains("ONATI", ignoreCase = true) ||
                            operator.contains("VINI", ignoreCase = true) -> listOf("54720")
                        else -> emptyList()
                    }
                    // La Réunion / Mayotte (MCC 647)
                    latitude in -22.0..-12.0 && longitude in 44.0..56.5 -> return when {
                        operator.contains("ORANGE", ignoreCase = true) -> listOf("64700")
                        operator.contains("ZEOP", ignoreCase = true) -> listOf("64704")
                        operator.contains("SRR", ignoreCase = true) ||
                            operator.contains("SFR", ignoreCase = true) -> listOf("64710")
                        operator.contains("TELCO", ignoreCase = true) ||
                            operator.contains("ONLY", ignoreCase = true) ||
                            operator.contains("FREE", ignoreCase = true) -> listOf("64702", "64703", "64715")
                        else -> emptyList()
                    }
                }
            }
            return when {
                operator.contains("ORANGE", ignoreCase = true) -> listOf("20801")
                operator.contains("FREE", ignoreCase = true) -> listOf("20815")
                operator.contains("BOUYGUES", ignoreCase = true) -> listOf("20820")
                operator.contains("SFR", ignoreCase = true) -> listOf("20810")
                else -> emptyList()
            }
        }

        fun plmnForOperator(
            operator: String?,
            latitude: Double? = null,
            longitude: Double? = null
        ): String? = plmnsForOperator(operator, latitude, longitude).firstOrNull()
    }
}
