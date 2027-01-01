package fr.geotower.data.storage

import android.content.Context
import com.google.gson.Gson
import java.io.File

/**
 * Socle générique pour les historiques locaux stockés en tableau JSON dans `context.filesDir`.
 *
 * Prend explicitement [arrayClass] (`Array<T>::class.java`) afin de rester compatible avec R8
 * sans règle `-keep` sur les types génériques.
 */
class JsonHistoryFileStore<T>(
    private val fileName: String,
    private val maxEntries: Int,
    private val arrayClass: Class<Array<T>>,
    private val timestampOf: (T) -> Long,
    private val keyOf: (T) -> String,
    private val gson: Gson = sharedGson,
    private val sanitize: (T) -> T? = { it }
) {
    fun file(context: Context): File = File(context.applicationContext.filesDir, fileName)

    fun readRaw(context: Context): List<T> {
        val target = file(context)
        if (!target.isFile) return emptyList()
        return runCatching {
            gson.fromJson(target.readText(), arrayClass)
                ?.mapNotNull { entry -> if (entry != null) sanitize(entry) else null }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    fun readSorted(context: Context): List<T> =
        readRaw(context).sortedByDescending(timestampOf)

    fun save(context: Context, entries: List<T>) {
        runCatching { file(context).writeText(gson.toJson(entries)) }
    }

    fun appendAndTrim(context: Context, entry: T, replaceMatchingKey: Boolean = false) {
        val base = if (replaceMatchingKey) {
            val targetKey = keyOf(entry)
            readRaw(context).filterNot { keyOf(it) == targetKey }
        } else {
            readRaw(context)
        }
        val next = (base + entry)
            .sortedByDescending(timestampOf)
            .take(maxEntries)
        save(context, next)
    }

    /**
     * Fusion additive : n'ajoute que les entrées dont la clé est absente, trie par date
     * décroissante, applique [maxEntries], et renvoie le nombre d'entrées conservées.
     */
    fun mergeEntries(context: Context, entries: List<T>): Int {
        if (entries.isEmpty()) return 0
        val existing = readRaw(context)
        val knownKeys = existing.mapTo(HashSet(), keyOf)
        val incoming = entries.filter { entry ->
            val key = keyOf(entry)
            key.isNotBlank() && knownKeys.add(key)
        }
        if (incoming.isEmpty()) return 0

        val next = (existing + incoming)
            .sortedByDescending(timestampOf)
            .take(maxEntries)
        save(context, next)

        val keptKeys = next.mapTo(HashSet(), keyOf)
        return incoming.count { keyOf(it) in keptKeys }
    }

    fun removeByIds(context: Context, ids: Collection<String>, idOf: (T) -> String) {
        val targetIds = ids.filter { it.isNotBlank() }.toSet()
        if (targetIds.isEmpty()) return
        val existing = readRaw(context)
        if (existing.none { idOf(it) in targetIds }) return
        save(context, existing.filterNot { idOf(it) in targetIds })
    }

    fun clear(context: Context) {
        file(context).delete()
    }

    fun estimatedFreedBytes(entries: List<T>): Long {
        if (entries.isEmpty()) return 0L
        return entries.sumOf { gson.toJson(it).toByteArray().size.toLong() }
    }

    companion object {
        private val sharedGson = Gson()
    }
}
