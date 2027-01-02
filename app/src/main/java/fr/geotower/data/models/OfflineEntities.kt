package fr.geotower.data.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.InflaterInputStream

object RadioFilterMasks {
    const val TECH_2G = 1 shl 0
    const val TECH_3G = 1 shl 1
    const val TECH_4G = 1 shl 2
    const val TECH_5G = 1 shl 3
    const val TECH_FH = 1 shl 4

    const val BAND_2G_900 = 1 shl 0
    const val BAND_2G_1800 = 1 shl 1
    const val BAND_3G_900 = 1 shl 2
    const val BAND_3G_2100 = 1 shl 3
    const val BAND_4G_700 = 1 shl 4
    const val BAND_4G_800 = 1 shl 5
    const val BAND_4G_900 = 1 shl 6
    const val BAND_4G_1800 = 1 shl 7
    const val BAND_4G_2100 = 1 shl 8
    const val BAND_4G_2600 = 1 shl 9
    const val BAND_5G_700 = 1 shl 10
    const val BAND_5G_2100 = 1 shl 11
    const val BAND_5G_3500 = 1 shl 12
    const val BAND_5G_26000 = 1 shl 13
    const val BAND_FH = 1 shl 14
    const val BAND_3G_1900 = 1 shl 15
    const val BAND_4G_600 = 1 shl 16
    const val BAND_4G_2300 = 1 shl 17
    const val BAND_4G_3500 = 1 shl 18
    const val BAND_5G_600 = 1 shl 19
    const val BAND_5G_850 = 1 shl 20
    const val BAND_5G_1400 = 1 shl 21
    const val BAND_5G_4200 = 1 shl 22
    const val BAND_5G_1900 = 1 shl 23
    const val BAND_5G_2000 = 1 shl 24
    const val BAND_5G_2600 = 1 shl 25
    const val BAND_5G_3800 = 1 shl 26

    fun bandMaskToFilterString(mask: Int): String {
        if (mask == 0) return ""
        return buildList {
            if (mask has BAND_2G_900) add("2G900")
            if (mask has BAND_2G_1800) add("2G1800")
            if (mask has BAND_3G_900) add("3G900")
            if (mask has BAND_3G_1900) add("3G1900")
            if (mask has BAND_3G_2100) add("3G2100")
            if (mask has BAND_4G_600) add("4G600")
            if (mask has BAND_4G_700) add("4G700")
            if (mask has BAND_4G_800) add("4G800")
            if (mask has BAND_4G_900) add("4G900")
            if (mask has BAND_4G_1800) add("4G1800")
            if (mask has BAND_4G_2100) add("4G2100")
            if (mask has BAND_4G_2300) add("4G2300")
            if (mask has BAND_4G_2600) add("4G2600")
            if (mask has BAND_4G_3500) add("4G3500")
            if (mask has BAND_5G_600) add("5G600")
            if (mask has BAND_5G_700) add("5G700")
            if (mask has BAND_5G_850) add("5G850")
            if (mask has BAND_5G_1400) add("5G1400")
            if (mask has BAND_5G_1900) add("5G1900")
            if (mask has BAND_5G_2000) add("5G2000")
            if (mask has BAND_5G_2100) add("5G2100")
            if (mask has BAND_5G_2600) add("5G2600")
            if (mask has BAND_5G_3500) add("5G3500")
            if (mask has BAND_5G_3800) add("5G3800")
            if (mask has BAND_5G_4200) add("5G4200")
            if (mask has BAND_5G_26000) add("5G26000")
            if (mask has BAND_FH) add("FH")
        }.joinToString(" ")
    }

    fun techMaskToString(mask: Int): String {
        if (mask == 0) return ""
        return buildList {
            if (mask has TECH_2G) add("2G")
            if (mask has TECH_3G) add("3G")
            if (mask has TECH_4G) add("4G")
            if (mask has TECH_5G) add("5G")
            if (mask has TECH_FH) add("FH")
        }.joinToString(", ")
    }

    private infix fun Int.has(bit: Int): Boolean = (this and bit) != 0
}

object FrequencyDetailsCodec {
    private const val COMPRESSED_PREFIX = "Z1:"
    private const val BLOB_RAW: Byte = 0x00
    private const val BLOB_ZLIB: Byte = 0x01
    private const val BLOB_VARINT_DETAILS: Byte = 0x02
    private const val BLOB_VARINT_AZIMUTHS: Byte = 0x03
    private const val BLOB_VARINT_DETAILS_L1: Byte = 0x04

    @Volatile private var refSystemes: Map<Long, String> = emptyMap()
    @Volatile private var refBandes: Map<Long, String> = emptyMap()
    @Volatile private var refStatuts: Map<Long, String> = emptyMap()
    @Volatile private var refTypeAntennes: Map<Long, String> = emptyMap()

    /** Charge les petits référentiels (ref_systeme, ref_bande, ref_statut, ref_type_antenne) en RAM à l'ouverture de la DB. */
    fun setRefTables(
        systemes: Map<Long, String>,
        bandes: Map<Long, String>,
        statuts: Map<Long, String>,
        typeAntennes: Map<Long, String> = emptyMap()
    ) {
        refSystemes = systemes
        refBandes = bandes
        refStatuts = statuts
        refTypeAntennes = typeAntennes
    }

    private val base64DecodeTable = IntArray(256) { -1 }.also { table ->
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".forEachIndexed { index, char ->
            table[char.code] = index
        }
        table['-'.code] = 62
        table['_'.code] = 63
    }

    fun decode(value: String?): String? {
        if (value.isNullOrEmpty() || !value.startsWith(COMPRESSED_PREFIX)) return value
        return try {
            val compressed = decodeBase64(value.substring(COMPRESSED_PREFIX.length))
            ByteArrayInputStream(compressed).use { input ->
                InflaterInputStream(input).use { inflater ->
                    inflater.readBytes().toString(Charsets.UTF_8)
                }
            }
        } catch (_: Exception) {
            value
        }
    }

    /**
     * Décode un `BLOB` compact v9 :
     * - `0x02` : Variante C varints `details_frequences` (zéro zlib, décodage instantané)
     * - `0x03` : Variante C varints `details_azimuts_frequences` -> JSON `{"SYS":[az,...]}`
     * - `0x01` : zlib brut sans Base64
     * - `0x00` : UTF-8 brut
     * Reste rétrocompatible si le blob contient du texte UTF-8 brut ou un ancien préfixe `Z1:`.
     */
    fun decodeBlob(value: ByteArray?): String? {
        if (value == null || value.isEmpty()) return null
        return try {
            when (value[0]) {
                BLOB_VARINT_DETAILS_L1 -> decodeVarintDetailsL1(value)
                BLOB_VARINT_DETAILS -> decodeVarintDetails(value)
                BLOB_VARINT_AZIMUTHS -> decodeVarintAzimuthMap(value)
                BLOB_ZLIB -> ByteArrayInputStream(value, 1, value.size - 1).use { input ->
                    InflaterInputStream(input).use { inflater ->
                        inflater.readBytes().toString(Charsets.UTF_8)
                    }
                }
                BLOB_RAW -> String(value, 1, value.size - 1, Charsets.UTF_8)
                else -> decode(String(value, Charsets.UTF_8))
            }
        } catch (_: Exception) {
            decode(String(value, Charsets.UTF_8))
        }
    }

    private class VarintReader(private val buf: ByteArray, var pos: Int = 1) {
        fun readUvarint(): Long {
            var res = 0L
            var shift = 0
            while (true) {
                val b = buf[pos++].toInt() and 0xFF
                res = res or ((b and 0x7F).toLong() shl shift)
                if ((b and 0x80) == 0) return res
                shift += 7
            }
        }
        fun readString(): String {
            val len = readUvarint().toInt()
            val s = String(buf, pos, len, Charsets.UTF_8)
            pos += len
            return s
        }
        fun skipUvarint() {
            while (true) {
                val b = buf[pos++].toInt() and 0xFF
                if ((b and 0x80) == 0) return
            }
        }
        fun skipString() {
            val len = readUvarint().toInt()
            pos += len
        }
    }

    private val EMPTY_LONG_ARRAY = LongArray(0)

    /** Empaquete `(bandBit, dateInt)` dans un `Long` (bit de bande en haut, `yyyymmdd` en bas). */
    fun packBandServiceDate(bandBit: Int, dateInt: Int): Long =
        (bandBit.toLong() shl 32) or (dateInt.toLong() and 0xFFFF_FFFFL)

    /**
     * Variante ultra-compacte de [decodeBandServiceDates] sans allocation de `HashMap` ni boxing :
     * retourne un [LongArray] dont chaque élément est `packBandServiceDate(bandBit, dateInt)`.
     */
    fun decodeBandServiceDatesPacked(value: ByteArray?): LongArray {
        if (value == null || value.isEmpty()) return EMPTY_LONG_ARRAY
        val minDates = IntArray(32)
        val decodedOk = try {
            when (value[0]) {
                BLOB_VARINT_DETAILS_L1 -> {
                    decodeVarintBandServiceDatesInto(value, isL1 = true, minDates = minDates)
                    true
                }
                BLOB_VARINT_DETAILS -> {
                    decodeVarintBandServiceDatesInto(value, isL1 = false, minDates = minDates)
                    true
                }
                else -> false
            }
        } catch (_: Exception) {
            false
        }
        if (!decodedOk) {
            val text = decodeBlob(value) ?: return EMPTY_LONG_ARRAY
            for (line in text.lineSequence()) {
                parseBandServiceDateLineInto(line, minDates)
            }
        }
        var count = 0
        for (i in 0 until 32) {
            if (minDates[i] != 0) count++
        }
        if (count == 0) return EMPTY_LONG_ARRAY
        val packed = LongArray(count)
        var idx = 0
        for (i in 0 until 32) {
            val d = minDates[i]
            if (d != 0) {
                packed[idx++] = packBandServiceDate(1 shl i, d)
            }
        }
        return packed
    }

    private fun decodeVarintBandServiceDatesInto(buf: ByteArray, isL1: Boolean, minDates: IntArray) {
        val r = VarintReader(buf, 1)
        val physCount = r.readUvarint().toInt()
        repeat(physCount) {
            if (isL1) {
                val tag = buf[r.pos++].toInt() and 0xFF
                if (tag == 1) {
                    r.skipUvarint() // taeId
                    r.skipUvarint() // azRaw
                    r.skipUvarint() // hRaw
                    r.skipUvarint() // aerId
                    r.skipUvarint() // dimRaw
                } else {
                    r.skipString()
                }
            } else {
                r.skipString()
            }
        }

        val rowCount = r.readUvarint().toInt()
        val sysMap = refSystemes
        val bandeMap = refBandes
        var lastCacheKey = Long.MIN_VALUE
        var lastMask = 0
        repeat(rowCount) {
            val sysId = r.readUvarint()
            val bandeId = r.readUvarint()
            r.skipUvarint() // statId
            val ddRaw = r.readUvarint()
            r.skipUvarint() // physIdx

            if (ddRaw == 0L) return@repeat
            val zz = ddRaw - 1L
            val day = (zz ushr 1) xor -(zz and 1L)
            val dateInt = epochDayToDateInt(day)
            val cacheKey = (sysId shl 32) xor bandeId
            val mask = if (cacheKey == lastCacheKey) {
                lastMask
            } else {
                val sys = sysMap[sysId]
                val computed = if (sys == null) 0 else {
                    val freqs = if (bandeId == 0L) "" else (bandeMap[bandeId] ?: "")
                    bandMaskForSystemAndRanges(sys, freqs)
                }
                lastCacheKey = cacheKey
                lastMask = computed
                computed
            }
            recordEarliestBandDateInto(minDates, mask, dateInt)
        }
        val extraCount = r.readUvarint().toInt()
        repeat(extraCount) {
            parseBandServiceDateLineInto(r.readString(), minDates)
        }
    }

    private fun parseBandServiceDateLineInto(line: String, minDates: IntArray) {
        if (line.isBlank()) return
        val firstPipe = line.indexOf('|')
        if (firstPipe < 0) return
        val secondPipe = line.indexOf('|', firstPipe + 1)
        if (secondPipe < 0) return
        val thirdPipe = line.indexOf('|', secondPipe + 1)
        val dateRaw = (if (thirdPipe >= 0) line.substring(secondPipe + 1, thirdPipe) else line.substring(secondPipe + 1)).trim()
        val dateInt = fr.geotower.utils.parseServiceDateInt(dateRaw) ?: return

        val freqPart = line.substring(0, firstPipe).trim()
        val colon = freqPart.indexOf(':')
        val sys = (if (colon >= 0) freqPart.substring(0, colon) else freqPart).trim()
        val ranges = if (colon >= 0) freqPart.substring(colon + 1).trim() else ""
        val mask = bandMaskForSystemAndRanges(sys, ranges)
        recordEarliestBandDateInto(minDates, mask, dateInt)
    }

    private fun recordEarliestBandDateInto(minDates: IntArray, mask: Int, dateInt: Int) {
        if (mask == 0) return
        var remaining = mask
        while (remaining != 0) {
            val bitIndex = Integer.numberOfTrailingZeros(remaining)
            val existing = minDates[bitIndex]
            if (existing == 0 || dateInt < existing) {
                minDates[bitIndex] = dateInt
            }
            remaining = remaining xor (1 shl bitIndex)
        }
    }

    /**
     * Extrait la date de mise en service la plus ancienne (format `yyyymmdd`) par bit de bande
     * [RadioFilterMasks] depuis un BLOB `details_frequences`.
     * Utilise un décodage rapide direct des varints pour éviter d'allouer le texte complet.
     */
    fun decodeBandServiceDates(value: ByteArray?): Map<Int, Int> {
        if (value == null || value.isEmpty()) return emptyMap()
        return try {
            when (value[0]) {
                BLOB_VARINT_DETAILS_L1 -> decodeVarintBandServiceDates(value, isL1 = true)
                BLOB_VARINT_DETAILS -> decodeVarintBandServiceDates(value, isL1 = false)
                else -> decodeBlob(value)?.let(::parseBandServiceDatesFromText) ?: emptyMap()
            }
        } catch (_: Exception) {
            decodeBlob(value)?.let(::parseBandServiceDatesFromText) ?: emptyMap()
        }
    }

    private fun decodeVarintBandServiceDates(buf: ByteArray, isL1: Boolean): Map<Int, Int> {
        val r = VarintReader(buf, 1)
        val physCount = r.readUvarint().toInt()
        repeat(physCount) {
            if (isL1) {
                val tag = buf[r.pos++].toInt() and 0xFF
                if (tag == 1) {
                    r.skipUvarint() // taeId
                    r.skipUvarint() // azRaw
                    r.skipUvarint() // hRaw
                    r.skipUvarint() // aerId
                    r.skipUvarint() // dimRaw
                } else {
                    r.skipString()
                }
            } else {
                r.skipString()
            }
        }

        val rowCount = r.readUvarint().toInt()
        val sysMap = refSystemes
        val bandeMap = refBandes
        val result = HashMap<Int, Int>()
        val maskCache = HashMap<Long, Int>()
        repeat(rowCount) {
            val sysId = r.readUvarint()
            val bandeId = r.readUvarint()
            r.skipUvarint() // statId
            val ddRaw = r.readUvarint()
            r.skipUvarint() // physIdx

            if (ddRaw == 0L) return@repeat
            val zz = ddRaw - 1L
            val day = (zz ushr 1) xor -(zz and 1L)
            val dateInt = epochDayToDateInt(day)
            val cacheKey = (sysId shl 32) xor bandeId
            val mask = maskCache.getOrPut(cacheKey) {
                val sys = sysMap[sysId] ?: return@getOrPut 0
                val freqs = if (bandeId == 0L) "" else (bandeMap[bandeId] ?: "")
                bandMaskForSystemAndRanges(sys, freqs)
            }
            recordEarliestBandDate(result, mask, dateInt)
        }
        val extraCount = r.readUvarint().toInt()
        repeat(extraCount) {
            parseBandServiceDateLine(r.readString(), result)
        }
        return result
    }

    internal fun parseBandServiceDatesFromText(details: String): Map<Int, Int> {
        if (details.isBlank()) return emptyMap()
        val result = HashMap<Int, Int>()
        for (line in details.lineSequence()) {
            parseBandServiceDateLine(line, result)
        }
        return result
    }

    private fun parseBandServiceDateLine(line: String, out: MutableMap<Int, Int>) {
        if (line.isBlank()) return
        val firstPipe = line.indexOf('|')
        if (firstPipe < 0) return
        val secondPipe = line.indexOf('|', firstPipe + 1)
        if (secondPipe < 0) return
        val thirdPipe = line.indexOf('|', secondPipe + 1)
        val dateRaw = (if (thirdPipe >= 0) line.substring(secondPipe + 1, thirdPipe) else line.substring(secondPipe + 1)).trim()
        val dateInt = fr.geotower.utils.parseServiceDateInt(dateRaw) ?: return

        val freqPart = line.substring(0, firstPipe).trim()
        val colon = freqPart.indexOf(':')
        val sys = (if (colon >= 0) freqPart.substring(0, colon) else freqPart).trim()
        val ranges = if (colon >= 0) freqPart.substring(colon + 1).trim() else ""
        val mask = bandMaskForSystemAndRanges(sys, ranges)
        recordEarliestBandDate(out, mask, dateInt)
    }

    private fun recordEarliestBandDate(out: MutableMap<Int, Int>, mask: Int, dateInt: Int) {
        if (mask == 0) return
        var remaining = mask
        while (remaining != 0) {
            val bit = remaining and -remaining
            val existing = out[bit]
            if (existing == null || dateInt < existing) {
                out[bit] = dateInt
            }
            remaining = remaining xor bit
        }
    }

    private fun bandMaskForSystemAndRanges(systemName: String, rawRanges: String): Int {
        val sys = systemName.uppercase(java.util.Locale.ROOT)
        if (sys.contains("FH") || sys.contains("FAISCEAU") || sys.contains("HERTZIEN")) {
            return RadioFilterMasks.BAND_FH
        }
        val gen = when {
            sys.contains("5G") || sys.contains("NR") -> 5
            sys.contains("4G") || sys.contains("LTE") -> 4
            sys.contains("3G") || sys.contains("UMTS") -> 3
            sys.contains("2G") || sys.contains("GSM") -> 2
            else -> return 0
        }

        var mask = 0
        if (rawRanges.isNotBlank()) {
            for (band in fr.geotower.utils.MobileFrequencyRanges.valuesFromRanges(gen, rawRanges)) {
                mask = mask or bandBitFor(gen, band)
            }
        }
        if (mask == 0) {
            val knownValues = fr.geotower.utils.MobileFrequencyRanges.valuesForGeneration(gen)
            var i = 0
            while (i < sys.length) {
                if (sys[i].isDigit()) {
                    var value = 0
                    while (i < sys.length && sys[i].isDigit()) {
                        value = value * 10 + (sys[i] - '0')
                        i++
                    }
                    if (value in knownValues) {
                        mask = mask or bandBitFor(gen, value)
                    } else if (gen == 5 && value == 26) {
                        mask = mask or RadioFilterMasks.BAND_5G_26000
                    }
                } else {
                    i++
                }
            }
        }
        return mask
    }

    private fun bandBitFor(gen: Int, bandMhz: Int): Int = when (gen) {
        2 -> when (bandMhz) {
            900 -> RadioFilterMasks.BAND_2G_900
            1800 -> RadioFilterMasks.BAND_2G_1800
            else -> 0
        }
        3 -> when (bandMhz) {
            900 -> RadioFilterMasks.BAND_3G_900
            1900 -> RadioFilterMasks.BAND_3G_1900
            2100 -> RadioFilterMasks.BAND_3G_2100
            else -> 0
        }
        4 -> when (bandMhz) {
            600 -> RadioFilterMasks.BAND_4G_600
            700 -> RadioFilterMasks.BAND_4G_700
            800 -> RadioFilterMasks.BAND_4G_800
            900 -> RadioFilterMasks.BAND_4G_900
            1800 -> RadioFilterMasks.BAND_4G_1800
            2100 -> RadioFilterMasks.BAND_4G_2100
            2300 -> RadioFilterMasks.BAND_4G_2300
            2600 -> RadioFilterMasks.BAND_4G_2600
            3500 -> RadioFilterMasks.BAND_4G_3500
            else -> 0
        }
        5 -> when (bandMhz) {
            600 -> RadioFilterMasks.BAND_5G_600
            700 -> RadioFilterMasks.BAND_5G_700
            850 -> RadioFilterMasks.BAND_5G_850
            1400 -> RadioFilterMasks.BAND_5G_1400
            1900 -> RadioFilterMasks.BAND_5G_1900
            2000, 2010 -> RadioFilterMasks.BAND_5G_2000
            2100 -> RadioFilterMasks.BAND_5G_2100
            2600 -> RadioFilterMasks.BAND_5G_2600
            3500 -> RadioFilterMasks.BAND_5G_3500
            3800 -> RadioFilterMasks.BAND_5G_3800
            4200 -> RadioFilterMasks.BAND_5G_4200
            26000 -> RadioFilterMasks.BAND_5G_26000
            else -> 0
        }
        else -> 0
    }

    private fun epochDayToDateInt(zIn: Long): Int {
        val z = zIn + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y0 = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = if (mp < 10L) mp + 3L else mp - 9L
        val y = if (m <= 2L) y0 + 1L else y0
        return (y * 10000L + m * 100L + d).toInt()
    }

    private fun epochDayToIso(zIn: Long): String {
        val z = zIn + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y0 = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = if (mp < 10L) mp + 3L else mp - 9L
        val y = if (m <= 2L) y0 + 1L else y0
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    private fun decodeVarintDetails(buf: ByteArray): String {
        val r = VarintReader(buf, 1)
        val physCount = r.readUvarint().toInt()
        val physList = ArrayList<String>(physCount)
        repeat(physCount) { physList.add(r.readString()) }

        val rowCount = r.readUvarint().toInt()
        val lines = ArrayList<String>(rowCount + 2)
        val sysMap = refSystemes
        val bandeMap = refBandes
        val statMap = refStatuts
        repeat(rowCount) {
            val sysId = r.readUvarint()
            val bandeId = r.readUvarint()
            val statId = r.readUvarint()
            val ddRaw = r.readUvarint()
            val physIdx = r.readUvarint().toInt()

            val sys = sysMap[sysId] ?: "Inconnu"
            val freqs = if (bandeId == 0L) "" else (bandeMap[bandeId] ?: "")
            val stat = statMap[statId] ?: "Inconnu"
            val dt = if (ddRaw == 0L) {
                ""
            } else {
                val zz = ddRaw - 1L
                val day = (zz ushr 1) xor -(zz and 1L)
                epochDayToIso(day)
            }
            val phys = physList.getOrElse(physIdx) { "Azimut non specifie" }
            lines.add("$sys : $freqs | $stat | $dt | $phys")
        }
        val extraCount = r.readUvarint().toInt()
        repeat(extraCount) { lines.add(r.readString()) }
        return lines.joinToString("\n")
    }

    private fun formatDmFr(dm: Long): String =
        if (dm % 10L == 0L) "${dm / 10L}" else "${dm / 10L},${dm % 10L}"

    private fun decodeVarintDetailsL1(buf: ByteArray): String {
        val r = VarintReader(buf, 1)
        val physCount = r.readUvarint().toInt()
        val physList = ArrayList<String>(physCount)
        val taeMap = refTypeAntennes
        repeat(physCount) {
            val tag = buf[r.pos++].toInt() and 0xFF
            if (tag == 1) {
                val taeId = r.readUvarint()
                val azRaw = r.readUvarint()
                val hRaw = r.readUvarint()
                val aerId = r.readUvarint()
                val dimRaw = r.readUvarint()
                val typeTxt = if (taeId == 0L) "Antenne" else (taeMap[taeId] ?: "Antenne")
                val azTxt = if (azRaw == 0L) "N/A" else "${azRaw - 1L}"
                val hTxt = if (hRaw == 0L) "N/A" else formatDmFr(hRaw - 1L)
                val line = if (dimRaw == 0L) {
                    "$typeTxt : $azTxt° (${hTxt}m) [AER_ID: $aerId]"
                } else {
                    "$typeTxt : $azTxt° (${hTxt}m) [AER_ID: $aerId] [DIM: ${formatDmFr(dimRaw - 1L)}m]"
                }
                physList.add(line)
            } else {
                physList.add(r.readString())
            }
        }

        val rowCount = r.readUvarint().toInt()
        val lines = ArrayList<String>(rowCount + 2)
        val sysMap = refSystemes
        val bandeMap = refBandes
        val statMap = refStatuts
        repeat(rowCount) {
            val sysId = r.readUvarint()
            val bandeId = r.readUvarint()
            val statId = r.readUvarint()
            val ddRaw = r.readUvarint()
            val physIdx = r.readUvarint().toInt()

            val sys = sysMap[sysId] ?: "Inconnu"
            val freqs = if (bandeId == 0L) "" else (bandeMap[bandeId] ?: "")
            val stat = statMap[statId] ?: "Inconnu"
            val dt = if (ddRaw == 0L) {
                ""
            } else {
                val zz = ddRaw - 1L
                val day = (zz ushr 1) xor -(zz and 1L)
                epochDayToIso(day)
            }
            val phys = physList.getOrElse(physIdx) { "Azimut non specifie" }
            lines.add("$sys : $freqs | $stat | $dt | $phys")
        }
        val extraCount = r.readUvarint().toInt()
        repeat(extraCount) { lines.add(r.readString()) }
        return lines.joinToString("\n")
    }

    private fun decodeVarintAzimuthMap(buf: ByteArray): String {
        val r = VarintReader(buf, 1)
        val entryCount = r.readUvarint().toInt()
        val sysMap = refSystemes
        val sb = StringBuilder(entryCount * 24)
        sb.append('{')
        for (i in 0 until entryCount) {
            if (i > 0) sb.append(',')
            val sysId = r.readUvarint()
            val azCount = r.readUvarint().toInt()
            val key = (sysMap[sysId] ?: "").replace("\\", "\\\\").replace("\"", "\\\"")
            sb.append('"').append(key).append("\":[")
            for (j in 0 until azCount) {
                if (j > 0) sb.append(',')
                sb.append(r.readUvarint())
            }
            sb.append(']')
        }
        sb.append('}')
        return sb.toString()
    }

    private fun decodeBase64(value: String): ByteArray {
        val output = ByteArrayOutputStream(value.length * 3 / 4)
        var buffer = 0
        var bits = 0

        loop@ for (char in value) {
            if (char == '=') break@loop
            if (char.isWhitespace()) continue

            val decoded = if (char.code < base64DecodeTable.size) base64DecodeTable[char.code] else -1
            if (decoded < 0) continue

            buffer = (buffer shl 6) or decoded
            bits += 6
            while (bits >= 8) {
                bits -= 8
                output.write((buffer shr bits) and 0xFF)
                buffer = if (bits == 0) 0 else buffer and ((1 shl bits) - 1)
            }
        }

        return output.toByteArray()
    }
}

@Entity(
    tableName = "localisation",
    indices = [androidx.room.Index(value = ["id_anfr"], unique = true)]
)
data class LocalisationDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "station_id") val stationId: Int,
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "operateur_id") val operateurId: Int?,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "azimuts") val azimuts: String?,
    @ColumnInfo(name = "code_insee") val codeInsee: String?,
    @ColumnInfo(name = "azimuts_fh") val azimutsFh: String?,
    @ColumnInfo(name = "tech_mask") val techMask: Int,
    @ColumnInfo(name = "band_mask") val bandMask: Int,
    @ColumnInfo(name = "arcep_nidt") val arcepNidt: String?,
    @ColumnInfo(name = "is_zb") val isZb: Int,
    @ColumnInfo(name = "service_mask") val serviceMask: Int = 1,
    @ColumnInfo(name = "system_mask") val systemMask: Int = 0
)

/**
 * Masque de service unifié v11 sur `localisation.service_mask`.
 * Permet d'isoler strictement les réseaux mobiles (`SERVICE_MOBILE`) des usages
 * non-mobiles (FM, DAB+, TV, FH, PMR, TETRA, GSM-R, satellite, radar, autre).
 */
object UnifiedServiceMasks {
    const val SERVICE_MOBILE = 1 shl 0
    const val SERVICE_BROADCAST = 1 shl 1
    const val SERVICE_PRIVATE = 1 shl 2
    const val SERVICE_RAIL = 1 shl 3
    const val SERVICE_TRANSPORT = 1 shl 4
    const val SERVICE_FH = 1 shl 5
    const val SERVICE_SATELLITE = 1 shl 6
    const val SERVICE_RADAR = 1 shl 7
    const val SERVICE_OTHER = 1 shl 8
}

@Entity(tableName = "technique")
data class TechniqueDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "station_id") val stationId: Int,
    @ColumnInfo(name = "adm_id") val admId: Int?,
    @ColumnInfo(name = "statut_id") val statutId: Int?,
    @ColumnInfo(name = "date_implantation") val dateImplantation: String?,
    @ColumnInfo(name = "date_service") val dateService: String?,
    @ColumnInfo(name = "date_modif") val dateModif: String?,
    @ColumnInfo(name = "details_frequences", typeAffinity = ColumnInfo.BLOB) val detailsFrequences: ByteArray?,
    @ColumnInfo(name = "adresse") val adresse: String?,
    @ColumnInfo(name = "has_active") val hasActive: Int,
    @ColumnInfo(name = "details_azimuts_frequences", typeAffinity = ColumnInfo.BLOB) val detailsAzimutsFrequences: ByteArray? = null
)

@Entity(tableName = "support", primaryKeys = ["station_id", "id_support"])
data class SupportDbEntity(
    @ColumnInfo(name = "station_id") val stationId: Int,
    @ColumnInfo(name = "id_support") val idSupport: String,
    @ColumnInfo(name = "nat_id") val natId: Int?,
    @ColumnInfo(name = "tpo_id") val tpoId: Int?,
    @ColumnInfo(name = "hauteur") val hauteur: Double?
)

@Entity(tableName = "antenne")
data class AntenneDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "aer_id") val aerId: String,
    @ColumnInfo(name = "station_id") val stationId: Int,
    @ColumnInfo(name = "id_support") val idSupport: String?,
    @ColumnInfo(name = "tae_id") val taeId: Int?,
    @ColumnInfo(name = "azimut") val azimut: Int?,
    @ColumnInfo(name = "hauteur_bas") val hauteurBas: Double?,
    @ColumnInfo(name = "is_fh") val isFh: Int
)

@Entity(tableName = "ref_operateur")
data class RefOperateurDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "libelle") val libelle: String
)

@Entity(tableName = "ref_nature")
data class RefNatureDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "nat_id") val natId: Int,
    @ColumnInfo(name = "libelle") val libelle: String
)

@Entity(tableName = "ref_proprietaire")
data class RefProprietaireDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "tpo_id") val tpoId: Int,
    @ColumnInfo(name = "libelle") val libelle: String
)

@Entity(tableName = "ref_exploitant")
data class RefExploitantDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "adm_id") val admId: Int,
    @ColumnInfo(name = "libelle") val libelle: String
)

@Entity(tableName = "ref_type_antenne")
data class RefTypeAntenneDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "tae_id") val taeId: Int,
    @ColumnInfo(name = "libelle") val libelle: String
)

/** Projection minimale pour le géocodage des pannes locales : position + opérateur d'un site ANFR. */
data class OutageGeocodeSiteRow(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "operateur") val operateur: String?
)

/** Projection légère pour la couverture théorique : position + opérateur + hauteur de support d'un site. */
data class CoverageSiteLocationEntity(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "operateur") val operateur: String?,
    @ColumnInfo(name = "support_height") val supportHeight: Double?
)

/** Projection légère de la hauteur et de la nature de support d'un site ANFR (pour la vue 3D). */
data class SiteSupportInfoRow(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "hauteur") val hauteur: Double?,
    @ColumnInfo(name = "nature") val nature: String?
)

/** Projection complète pour Wear OS : support physique, opérateur, adresse réelle, nature du support et azimuts. */
data class WearNearbySiteRawRow(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "id_support") val idSupport: String?,
    @ColumnInfo(name = "operateur") val operateur: String?,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "azimuts") val azimuts: String?,
    @ColumnInfo(name = "code_insee") val codeInsee: String?,
    @ColumnInfo(name = "commune") val commune: String?,
    @ColumnInfo(name = "adresse") val adresse: String?,
    @ColumnInfo(name = "nature_support") val natureSupport: String?,
    @ColumnInfo(name = "hauteur") val hauteur: Double?,
    @ColumnInfo(name = "tech_mask") val techMask: Int?,
    @ColumnInfo(name = "band_mask") val bandMask: Int?
)

@Entity(tableName = "ref_systeme")
data class RefSystemeDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "libelle") val libelle: String
)

@Entity(tableName = "ref_statut")
data class RefStatutDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "libelle") val libelle: String
)

@Entity(tableName = "ref_commune")
data class RefCommuneDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "code_insee") val codeInsee: String,
    @ColumnInfo(name = "nom") val nom: String
)

@Entity(tableName = "metadata")
data class MetadataDbEntity(
    @PrimaryKey
    @ColumnInfo(name = "version") val version: String,
    @ColumnInfo(name = "schema_version") val schemaVersion: Int,
    @ColumnInfo(name = "country_code") val countryCode: String,
    @ColumnInfo(name = "country_name") val countryName: String?,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "date_maj_anfr") val dateMajAnfr: String?,
    @ColumnInfo(name = "zip_version") val zipVersion: String?
)

@Entity(tableName = "radio_stat_current", primaryKeys = ["operator_name", "category", "item_key"])
data class RadioStatCurrentDbEntity(
    @ColumnInfo(name = "operator_name") val operatorName: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "item_key") val itemKey: String,
    @ColumnInfo(name = "label") val label: String?,
    @ColumnInfo(name = "total_count") val totalCount: Int,
    @ColumnInfo(name = "active_count") val activeCount: Int
)

@Entity(tableName = "radio_stat_weekly", primaryKeys = ["week_key", "operator_name", "category", "item_key"])
data class RadioStatWeeklyDbEntity(
    @ColumnInfo(name = "week_key") val weekKey: String,
    @ColumnInfo(name = "week_start") val weekStart: String?,
    @ColumnInfo(name = "source_date") val sourceDate: String?,
    @ColumnInfo(name = "operator_name") val operatorName: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "item_key") val itemKey: String,
    @ColumnInfo(name = "label") val label: String?,
    @ColumnInfo(name = "total_count") val totalCount: Int,
    @ColumnInfo(name = "active_count") val activeCount: Int
)

data class LocalisationEntity(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "operateur") val operateur: String?,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "azimuts") val azimuts: String?,
    @ColumnInfo(name = "code_insee") val codeInsee: String?,
    @ColumnInfo(name = "azimuts_fh") val azimutsFh: String?,
    @ColumnInfo(name = "tech_mask") val techMask: Int = 0,
    @ColumnInfo(name = "band_mask") val bandMask: Int = 0,
    @ColumnInfo(name = "arcep_nidt") val arcepNidt: String? = null,
    @ColumnInfo(name = "is_zb") val isZb: Int = 0,
    @ColumnInfo(name = "statut") val statut: String? = null,
    @ColumnInfo(name = "has_active") val hasActive: Int = 0,
    @ColumnInfo(name = "has_underground_support") val hasUndergroundSupport: Int = 0,
    @ColumnInfo(name = "date_service") val dateService: String? = null
) {
    @androidx.room.Ignore
    var frequences: String? = null

    val filtres: String?
        get() = RadioFilterMasks.bandMaskToFilterString(bandMask).takeIf { it.isNotBlank() }
}

fun LocalisationEntity.isDeclaredActive(): Boolean {
    if (hasActive == 1) return true

    val normalizedStatus = statut.orEmpty().lowercase()
    return normalizedStatus.contains("en service") ||
        normalizedStatus.contains("techniquement")
}

fun LocalisationEntity.physicalSiteKey(): String {
    return "${Math.round(latitude * 10000.0)}_${Math.round(longitude * 10000.0)}"
}

data class TechniqueEntity(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "technologies") val technologies: String?,
    @ColumnInfo(name = "statut") val statut: String?,
    @ColumnInfo(name = "date_implantation") val dateImplantation: String?,
    @ColumnInfo(name = "date_service") val dateService: String?,
    @ColumnInfo(name = "date_modif") val dateModif: String?,
    @ColumnInfo(name = "details_frequences") val encodedDetailsFrequences: String?,
    @ColumnInfo(name = "adresse") val adresse: String?,
    @ColumnInfo(name = "details_azimuts_frequences") val detailsAzimutsFrequences: String? = null
) {
    val detailsFrequences: String?
        get() = FrequencyDetailsCodec.decode(encodedDetailsFrequences)
}

data class PhysiqueEntity(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "id_support") val idSupport: String,
    @ColumnInfo(name = "nature_support") val natureSupport: String?,
    @ColumnInfo(name = "proprietaire") val proprietaire: String?,
    @ColumnInfo(name = "exploitant") val exploitant: String?,
    @ColumnInfo(name = "hauteur") val hauteur: Double?,
    @ColumnInfo(name = "azimuts_et_types") val azimutsEtTypes: String?
)

data class FaisceauxEntity(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "id_support") val idSupport: String,
    @ColumnInfo(name = "type_fh") val typeFh: String?,
    @ColumnInfo(name = "azimuts_fh") val azimutsFh: String?
)

/**
 * Projection used to resolve a favorite-photo scope id (id_support, or id_anfr en repli)
 * vers des informations affichables (adresse, commune, opérateur, coordonnées).
 * Une ligne par antenne rattachée au support.
 */
data class FavoriteScopeSiteRow(
    @ColumnInfo(name = "id_anfr") val idAnfr: String,
    @ColumnInfo(name = "id_support") val idSupport: String?,
    @ColumnInfo(name = "adresse") val adresse: String?,
    @ColumnInfo(name = "operateur") val operateur: String?,
    @ColumnInfo(name = "commune") val commune: String?,
    @ColumnInfo(name = "latitude") val latitude: Double?,
    @ColumnInfo(name = "longitude") val longitude: Double?
)

data class DbCluster(
    @ColumnInfo(name = "centerLat") val centerLat: Double,
    @ColumnInfo(name = "centerLon") val centerLon: Double,
    @ColumnInfo(name = "count") val count: Int,
    @ColumnInfo(name = "operators") val operators: String?,
    @ColumnInfo(name = "singleIdAnfr") val singleIdAnfr: String? = null
)
