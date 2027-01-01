package fr.geotower.data.community

import android.content.Context
import fr.geotower.data.storage.JsonHistoryFileStore
import java.util.UUID

/**
 * Un signalement envoyé à SignalQuest, conservé **uniquement sur l'appareil**.
 *
 * Entrée volontairement plate (aucun champ `List`/`Map`/`Set`) : les classes lues par Gson qui
 * portent une collection doivent être `-keep` dans proguard-rules.pro, et une règle `-keep` fige
 * les noms de champs — donc rendrait illisibles les fichiers déjà écrits sur les téléphones.
 */
data class PhotoReportHistoryEntry(
    val id: String,
    val photoId: String,
    val siteId: String,
    val reason: String,
    val description: String?,
    val photoUrl: String?,
    val operatorLabel: String?,
    val createdAtMillis: Long,
    val status: String,
    val lastCheckAtMillis: Long? = null,
    val checkCount: Int = 0,
    val resolvedAtMillis: Long? = null
)

object PhotoReportHistoryStore {
    /** Transmis à SignalQuest. Indiscernable d'un refus : l'API ne rend pas l'état de modération. */
    const val STATUS_SENT = "sent"

    /** La photo a disparu des photos publiées du site — seule issue que l'app sache observer. */
    const val STATUS_REMOVED = "removed"

    /** Au-delà, on cesse de sonder : la photo est restée en ligne, la modération a tranché sans nous. */
    const val FOLLOW_UP_WINDOW_MILLIS = 180L * 24 * 60 * 60 * 1000

    private const val HISTORY_FILE_NAME = "photo_report_history.json"
    private const val MAX_ENTRIES = 200

    private val store = JsonHistoryFileStore(
        fileName = HISTORY_FILE_NAME,
        maxEntries = MAX_ENTRIES,
        arrayClass = Array<PhotoReportHistoryEntry>::class.java,
        timestampOf = { it.createdAtMillis },
        keyOf = { it.photoId },
        sanitize = ::sanitizeEntry
    )

    private fun sanitizeEntry(entry: PhotoReportHistoryEntry): PhotoReportHistoryEntry? {
        val id = (entry.id as String?)?.takeIf { it.isNotBlank() } ?: return null
        val photoId = (entry.photoId as String?)?.takeIf { it.isNotBlank() } ?: return null
        val siteId = (entry.siteId as String?)?.takeIf { it.isNotBlank() } ?: return null
        val reason = (entry.reason as String?).orEmpty()
        val status = (entry.status as String?)?.takeIf { it.isNotBlank() } ?: return null
        return entry.copy(
            id = id,
            photoId = photoId,
            siteId = siteId,
            reason = reason,
            status = status
        )
    }

    @Synchronized
    fun hasReported(context: Context, photoId: String): Boolean {
        if (photoId.isBlank()) return false
        return store.readRaw(context).any { it.photoId == photoId }
    }

    @Synchronized
    fun add(
        context: Context,
        photoId: String,
        siteId: String,
        reason: String,
        description: String?,
        photoUrl: String?,
        operatorLabel: String?,
        createdAtMillis: Long = System.currentTimeMillis()
    ): String {
        val id = UUID.randomUUID().toString()
        val entry = PhotoReportHistoryEntry(
            id = id,
            photoId = photoId,
            siteId = siteId,
            reason = reason,
            description = description,
            photoUrl = photoUrl,
            operatorLabel = operatorLabel,
            createdAtMillis = createdAtMillis,
            status = STATUS_SENT
        )

        // Un re-signalement de la même photo remplace le précédent : côté SignalQuest aussi, un
        // client API n'a qu'un signalement par photo.
        store.appendAndTrim(context, entry, replaceMatchingKey = true)
        return id
    }

    /** Signalements encore à surveiller : transmis, et dans la fenêtre de suivi. */
    @Synchronized
    fun pendingFollowUp(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PhotoReportHistoryEntry> {
        return store.readRaw(context).filter { entry ->
            entry.status == STATUS_SENT &&
                entry.siteId.isNotBlank() &&
                nowMillis - entry.createdAtMillis <= FOLLOW_UP_WINDOW_MILLIS
        }
    }

    @Synchronized
    fun markRemoved(context: Context, entryId: String, nowMillis: Long = System.currentTimeMillis()) {
        val nextEntries = store.readRaw(context).map { entry ->
            if (entry.id == entryId) {
                entry.copy(
                    status = STATUS_REMOVED,
                    resolvedAtMillis = nowMillis,
                    lastCheckAtMillis = nowMillis,
                    checkCount = entry.checkCount + 1
                )
            } else {
                entry
            }
        }
        store.save(context, nextEntries)
    }

    @Synchronized
    fun recordCheck(context: Context, entryId: String, nowMillis: Long = System.currentTimeMillis()) {
        val nextEntries = store.readRaw(context).map { entry ->
            if (entry.id == entryId) {
                entry.copy(lastCheckAtMillis = nowMillis, checkCount = entry.checkCount + 1)
            } else {
                entry
            }
        }
        store.save(context, nextEntries)
    }

    @Synchronized
    fun read(context: Context): List<PhotoReportHistoryEntry> = store.readSorted(context)

    @Synchronized
    fun mergeEntries(context: Context, entries: List<PhotoReportHistoryEntry>): Int =
        store.mergeEntries(context, entries)

    @Synchronized
    fun remove(context: Context, entryIds: Collection<String>) =
        store.removeByIds(context, entryIds) { it.id }

    @Synchronized
    fun clear(context: Context) = store.clear(context)

    fun estimatedFreedBytes(entries: List<PhotoReportHistoryEntry>): Long =
        store.estimatedFreedBytes(entries)
}
