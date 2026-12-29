package fr.geotower.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import fr.geotower.data.EnbRepository
import fr.geotower.utils.PreferenceStores
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Nombre d'identifiants eNB et gNB distincts, regroupes par operateur. */
data class EnbOperatorCount(
    val operator: String,
    val enbCount: Int,
    val gnbCount: Int,
)

/** Date de version des donnees par operateur issues de la base eNB. */
data class EnbOperatorDateInfo(
    val plmn: String,
    val operator: String,
    val sourceDate: String?
)

/**
 * Lit la repartition des identifiants de la base eNB installee.
 *
 * Le comptage est conserve avec la version de la base : la requete parcourt l'index de
 * `enb_cell`, et ne doit donc pas etre relancee a chaque retour sur la page des reglages.
 */
object EnbDatabaseOperatorCounts {

    fun readOperatorDates(context: Context, dbPath: File = context.getDatabasePath(EnbDatabaseValidator.DB_NAME)): List<EnbOperatorDateInfo>? {
        if (!dbPath.isFile) return null
        return try {
            SQLiteDatabase.openDatabase(dbPath.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                readOperatorDates(db)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun readOperatorDates(db: SQLiteDatabase): List<EnbOperatorDateInfo> {
        val list = ArrayList<EnbOperatorDateInfo>()
        db.rawQuery(
            "SELECT plmn, operator, source_date FROM enb_source ORDER BY mnc",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list += EnbOperatorDateInfo(
                    plmn = cursor.getString(0).orEmpty(),
                    operator = cursor.getString(1).orEmpty(),
                    sourceDate = if (cursor.isNull(2)) null else cursor.getString(2)
                )
            }
        }
        return list
    }

    private const val CACHE_VERSION_KEY = "db_enb_operator_counts_version"
    private const val CACHE_VALUE_KEY = "db_enb_operator_counts"

    fun read(context: Context, dbPath: File, versionRaw: String?): List<EnbOperatorCount>? {
        if (!dbPath.isFile) return null

        val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        if (versionRaw != null && prefs.getString(CACHE_VERSION_KEY, null) == versionRaw) {
            decode(prefs.getString(CACHE_VALUE_KEY, null))?.let { return it }
        }

        return try {
            SQLiteDatabase.openDatabase(dbPath.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val sourceRows = readSourceRows(db)
                val countsByPlmn = readCountsByMccMnc(db)
                aggregateOperatorCounts(sourceRows, countsByPlmn).also { counts ->
                    if (versionRaw != null) {
                        prefs.edit()
                            .putString(CACHE_VERSION_KEY, versionRaw)
                            .putString(CACHE_VALUE_KEY, encode(counts))
                            .apply()
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readSourceRows(db: SQLiteDatabase): List<EnbSourceOperatorRow> {
        val rows = ArrayList<EnbSourceOperatorRow>()
        db.rawQuery(
            "SELECT plmn, operator, mnc_list FROM enb_source ORDER BY plmn",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val mcc = cursor.getString(0).orEmpty().take(3).toIntOrNull() ?: 208
                rows += EnbSourceOperatorRow(
                    mcc = mcc,
                    operator = cursor.getString(1).orEmpty(),
                    mncs = parseMncList(cursor.getString(2)),
                )
            }
        }
        return rows
    }

    private fun readCountsByMccMnc(db: SQLiteDatabase): Map<Pair<Int, Int>, EnbMncTechnologyCounts> {
        val counts = HashMap<Pair<Int, Int>, EnbMncTechnologyCounts>()
        db.rawQuery(
            "SELECT mcc, mnc, techno, COUNT(DISTINCT enb) FROM enb_cell " +
                "WHERE techno IN (?, ?) GROUP BY mcc, mnc, techno",
            arrayOf(EnbRepository.TECHNO_LTE.toString(), EnbRepository.TECHNO_NR.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val key = cursor.getInt(0) to cursor.getInt(1)
                val value = cursor.getInt(3)
                val previous = counts[key] ?: EnbMncTechnologyCounts()
                counts[key] = when (cursor.getInt(2)) {
                    EnbRepository.TECHNO_LTE -> previous.copy(enbCount = value)
                    EnbRepository.TECHNO_NR -> previous.copy(gnbCount = value)
                    else -> previous
                }
            }
        }
        return counts
    }

    private fun parseMncList(raw: String?): List<Int> =
        raw.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.distinct()

    private fun encode(counts: List<EnbOperatorCount>): String = JSONArray().apply {
        counts.forEach { count ->
            put(
                JSONObject()
                    .put("operator", count.operator)
                    .put("enb", count.enbCount)
                    .put("gnb", count.gnbCount),
            )
        }
    }.toString()

    private fun decode(raw: String?): List<EnbOperatorCount>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val operator = item.optString("operator").trim()
                    if (operator.isNotEmpty()) {
                        add(
                            EnbOperatorCount(
                                operator = operator,
                                enbCount = item.optInt("enb", 0),
                                gnbCount = item.optInt("gnb", 0),
                            ),
                        )
                    }
                }
            }
        }.getOrNull()
    }

    internal fun aggregateOperatorCounts(
        sourceRows: List<EnbSourceOperatorRow>,
        countsByMccMnc: Map<Pair<Int, Int>, EnbMncTechnologyCounts>,
    ): List<EnbOperatorCount> {
        val plmnsByOperator = LinkedHashMap<String, LinkedHashSet<Pair<Int, Int>>>()
        sourceRows.forEach { source ->
            val operator = source.operator.trim()
            if (operator.isNotEmpty()) {
                val bucket = plmnsByOperator.getOrPut(operator) { LinkedHashSet() }
                source.mncs.forEach { mnc -> bucket.add(source.mcc to mnc) }
            }
        }
        return plmnsByOperator.map { (operator, plmns) ->
            val totals = plmns.fold(EnbMncTechnologyCounts()) { total, key ->
                val current = countsByMccMnc[key] ?: EnbMncTechnologyCounts()
                EnbMncTechnologyCounts(
                    enbCount = total.enbCount + current.enbCount,
                    gnbCount = total.gnbCount + current.gnbCount,
                )
            }
            EnbOperatorCount(operator, totals.enbCount, totals.gnbCount)
        }.filter { it.enbCount > 0 || it.gnbCount > 0 }
    }

    internal data class EnbSourceOperatorRow(
        val mcc: Int,
        val operator: String,
        val mncs: List<Int>,
    )

    internal data class EnbMncTechnologyCounts(
        val enbCount: Int = 0,
        val gnbCount: Int = 0,
    )

}
