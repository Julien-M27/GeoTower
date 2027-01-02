package fr.geotower.data.backup

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.content.FileProvider
import fr.geotower.data.api.SignalQuestClient
import fr.geotower.data.api.getAllSitePhotos
import fr.geotower.data.build.LocalBuildSourceStore
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.data.community.PhotoThumbnailStore
import fr.geotower.data.hidden.HiddenSiteRecord
import fr.geotower.data.hidden.HiddenSitesStore
import fr.geotower.data.community.PhotoReportHistoryEntry
import fr.geotower.data.community.PhotoReportHistoryStore
import fr.geotower.data.notifications.NotificationHistoryStore
import fr.geotower.data.outages.OutageLocalConfig
import fr.geotower.data.share.ShareHistoryStore
import fr.geotower.data.speedtest.SpeedtestDatabase
import fr.geotower.data.speedtest.SpeedtestEntryEntity
import fr.geotower.data.speedtest.SpeedtestImageAnalyzer
import fr.geotower.data.trip.TripPlanStore
import fr.geotower.data.upload.ExternalPhotoUploadHistoryEntry
import fr.geotower.data.upload.ExternalPhotoUploadHistoryStore
import fr.geotower.utils.MapFilterDefaults
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.PreferenceProfileImportResolution
import fr.geotower.utils.PreferenceProfileManager
import fr.geotower.utils.PreferenceProfileValue
import fr.geotower.utils.PreferenceStores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sauvegarde et restauration des données personnelles de l'application : historiques, trajets,
 * photos favorites, compteurs et profils de réglages. Un seul fichier JSON, produit ici et relu
 * ici, que l'utilisateur transporte d'un téléphone à l'autre comme il l'entend.
 *
 * **L'import ne retire jamais rien.** Chaque rubrique n'ajoute que ce qui manque, en s'appuyant sur
 * la clé naturelle de ses éléments — identifiant d'entrée pour les historiques, photo signalée pour
 * les signalements, clé de préférence pour les favoris. Deux conséquences voulues :
 *
 * - importer deux fois la même sauvegarde ne change rien la seconde fois ;
 * - deux téléphones peuvent s'échanger leurs sauvegardes dans les deux sens, autant de fois qu'on
 *   veut, et convergent vers la réunion de ce qu'ils avaient chacun.
 *
 * Seuls les trajets font exception, et par nécessité : une tournée n'est pas un événement révolu
 * mais un document qu'on rouvre, donc la version la plus récemment modifiée gagne. Voir
 * [TripPlanStore.mergePlans].
 *
 * Ce qui reste volontairement **hors** de la sauvegarde : les caches serveur (statistiques
 * départementales), les bases de données, les cartes hors-ligne et les envois en cours. Les
 * exclusions de sites, elles, font partie des données personnelles et voyagent avec la sauvegarde.
 */
object AppBackupManager {
    /** Marqueur d'enveloppe : ce qu'on refuse d'ouvrir quand il manque. */
    const val FORMAT = "geotower.backup"

    const val SCHEMA_VERSION = 1

    const val MIME_TYPE = "application/json"

    /** Le seul compteur cumulé de l'application : le total de photos envoyées depuis l'installation. */
    private const val KEY_LIFETIME_UPLOADS = "total_lifetime_uploads"

    private const val EXPORT_FILE_PREFIX = "geotower_sauvegarde_"
    private const val EXPORT_DIR_NAME = "backup_exports"

    // --- Ce que cet appareil a à sauvegarder --------------------------------------------------

    /**
     * Pour [BackupSection.COUNTERS], [BackupSectionSize.itemCount] porte **la valeur du compteur**
     * et non un nombre d'éléments : la rubrique tient en une ligne, et ce qui intéresse
     * l'utilisateur est le total de photos qu'il emporte, pas le fait qu'il y ait une valeur.
     */
    suspend fun deviceSizes(context: Context): List<BackupSectionSize> = withContext(Dispatchers.IO) {
        val prefs = prefs(context)
        listOf(
            BackupSectionSize(BackupSection.SHARE_HISTORY, ShareHistoryStore.read(context).size),
            BackupSectionSize(BackupSection.NOTIFICATION_HISTORY, NotificationHistoryStore.read(context).size),
            BackupSectionSize(BackupSection.PHOTO_UPLOADS, ExternalPhotoUploadHistoryStore.read(context).size),
            BackupSectionSize(BackupSection.PHOTO_REPORTS, PhotoReportHistoryStore.read(context).size),
            BackupSectionSize(BackupSection.TRIPS, TripPlanStore.read(context).size),
            BackupSectionSize(BackupSection.PHOTO_FAVORITES, CommunityDataPreferences.favoritePhotoEntries(prefs).size),
            BackupSectionSize(BackupSection.COUNTERS, prefs.getInt(KEY_LIFETIME_UPLOADS, 0)),
            BackupSectionSize(
                BackupSection.SETTINGS_PROFILES,
                PreferenceProfileManager.profiles(context).count { !it.isDefault }.let { customCount ->
                    if (customCount > 0) customCount else countNonDefaultExtraPreferences(exportExtraPreferences(context))
                }
            ),
            BackupSectionSize(BackupSection.HIDDEN_SITES, HiddenSitesStore.records(context).size),
            BackupSectionSize(
                BackupSection.SPEEDTESTS,
                runCatching {
                    SpeedtestDatabase.getDatabase(context).speedtestDao().getAllOnce().size
                }.getOrDefault(0)
            )
        )
    }

    // --- Export -------------------------------------------------------------------------------

    /**
     * Construit le document de sauvegarde. [sections] dit quoi emporter ; une rubrique non demandée
     * est absente du fichier, elle n'y figure pas vide — c'est ce qui permet à l'import de
     * distinguer « rien à apporter » de « non sauvegardé ».
     */
    suspend fun buildBackup(
        context: Context,
        sections: Set<String>,
        includeThumbnails: Boolean = true,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String = withContext(Dispatchers.IO) {
        val prefs = prefs(context)
        val sectionsJson = JSONObject()

        if (BackupSection.SHARE_HISTORY in sections) {
            sectionsJson.put(
                BackupSection.SHARE_HISTORY,
                entriesSection(ShareHistoryStore.read(context).map(AppBackupCodec::shareEntryToJson))
            )
        }
        if (BackupSection.NOTIFICATION_HISTORY in sections) {
            sectionsJson.put(
                BackupSection.NOTIFICATION_HISTORY,
                entriesSection(NotificationHistoryStore.read(context).map(AppBackupCodec::notificationEntryToJson))
            )
        }
        if (BackupSection.PHOTO_UPLOADS in sections) {
            sectionsJson.put(
                BackupSection.PHOTO_UPLOADS,
                entriesSection(
                    ExternalPhotoUploadHistoryStore.read(context).map { entry ->
                        AppBackupCodec.uploadEntryToJson(
                            entry = entry,
                            thumbnailBase64 = if (includeThumbnails) encodedThumbnail(context, entry) else null,
                            siteLink = PhotoThumbnailStore.siteDeepLink(
                                entry.supportId,
                                OperatorColors.keyFor(entry.operator)
                            )
                        )
                    }
                )
            )
        }
        if (BackupSection.PHOTO_REPORTS in sections) {
            sectionsJson.put(
                BackupSection.PHOTO_REPORTS,
                entriesSection(
                    PhotoReportHistoryStore.read(context).map { entry ->
                        AppBackupCodec.reportEntryToJson(
                            entry = entry,
                            thumbnailBase64 = if (includeThumbnails) encodedReportThumbnail(context, entry) else null,
                            siteLink = PhotoThumbnailStore.siteDeepLink(
                                entry.siteId,
                                OperatorColors.keyFor(entry.operatorLabel)
                            )
                        )
                    }
                )
            )
        }
        if (BackupSection.TRIPS in sections) {
            sectionsJson.put(
                BackupSection.TRIPS,
                entriesSection(TripPlanStore.read(context).map(AppBackupCodec::tripToJson))
            )
        }
        if (BackupSection.PHOTO_FAVORITES in sections) {
            val favoriteEntries = CommunityDataPreferences.favoritePhotoEntries(prefs)
            val signalQuestUrlsBySite = if (includeThumbnails) {
                favoriteEntries
                    .filter {
                        CommunityDataPreferences.favoriteBucketBaseSourceId(it.bucketId) ==
                            CommunityDataPreferences.SOURCE_SIGNALQUEST
                    }
                    .groupBy { it.siteId }
                    .mapValues { (siteId, _) ->
                        runCatching {
                            SignalQuestClient.api.getAllSitePhotos(siteId = siteId)
                                .associate { (it.id ?: it.imageUrl) to it.imageUrl }
                        }.getOrDefault(emptyMap())
                    }
            } else {
                emptyMap()
            }
            val favorites = favoriteEntries.map { favorite ->
                val baseSource = CommunityDataPreferences.favoriteBucketBaseSourceId(favorite.bucketId)
                val resolvedUrl = when (baseSource) {
                    CommunityDataPreferences.SOURCE_CELLULARFR -> favorite.photoId
                    else -> signalQuestUrlsBySite[favorite.siteId]?.get(favorite.photoId)
                }?.takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
                val operatorKey = CommunityDataPreferences.favoriteBucketOperatorKey(favorite.bucketId)
                AppBackupCodec.favoriteEntryToJson(
                    siteId = favorite.siteId,
                    bucketId = favorite.bucketId,
                    photoId = favorite.photoId,
                    photoUrl = resolvedUrl,
                    siteLink = PhotoThumbnailStore.siteDeepLink(favorite.siteId, operatorKey),
                    thumbnailBase64 = if (includeThumbnails) {
                        encodedFavoriteThumbnail(context, favorite, resolvedUrl)
                    } else {
                        null
                    }
                )
            }
            sectionsJson.put(BackupSection.PHOTO_FAVORITES, entriesSection(favorites))
        }
        if (BackupSection.COUNTERS in sections) {
            sectionsJson.put(
                BackupSection.COUNTERS,
                JSONObject().put(
                    "values",
                    JSONObject().put(KEY_LIFETIME_UPLOADS, prefs.getInt(KEY_LIFETIME_UPLOADS, 0))
                )
            )
        }
        if (BackupSection.SETTINGS_PROFILES in sections) {
            val profileIds = PreferenceProfileManager.profiles(context)
                .filterNot { it.isDefault }
                .map { it.id }
                .toSet()
            val includeActiveProfile = !PreferenceProfileManager.activeProfile(context).isDefault
            val exported = runCatching {
                JSONObject(
                    PreferenceProfileManager.exportProfilesJson(
                        context = context,
                        profileIds = profileIds,
                        includeActiveProfile = includeActiveProfile
                    )
                )
            }.getOrNull()
            if (exported != null) {
                val extra = exportExtraPreferences(context)
                if (extra.length() > 0) {
                    exported.put("extraPreferences", extra)
                }
                sectionsJson.put(BackupSection.SETTINGS_PROFILES, exported)
            }
        }
        if (BackupSection.HIDDEN_SITES in sections) {
            sectionsJson.put(
                BackupSection.HIDDEN_SITES,
                entriesSection(HiddenSitesStore.records(context).map(::hiddenSiteToJson))
            )
        }
        if (BackupSection.SPEEDTESTS in sections) {
            val speedtests = SpeedtestDatabase.getDatabase(context).speedtestDao().getAllOnce()
            sectionsJson.put(
                BackupSection.SPEEDTESTS,
                entriesSection(
                    speedtests.map { entry ->
                        AppBackupCodec.speedtestToJson(
                            entry = entry,
                            imageBase64 = if (includeThumbnails) encodedSpeedtestImage(context, entry) else null
                        )
                    }
                )
            )
        }

        JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("exportedAtMillis", exportedAtMillis)
            .put("appVersionName", appVersionName(context))
            .put("deviceLabel", deviceLabel())
            .put("sections", sectionsJson)
            .toString(2)
    }

    fun suggestedFileName(exportedAtMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date(exportedAtMillis))
        return "$EXPORT_FILE_PREFIX$stamp.json"
    }

    /**
     * Écrit le document dans le cache et rend l'URI à partager. Le partage se fait par
     * `FLAG_ACTIVITY_NEW_TASK` : le contexte n'est pas forcément une Activity.
     */
    fun shareBackup(context: Context, json: String, fileName: String, chooserTitle: String) {
        val directory = File(context.cacheDir, EXPORT_DIR_NAME).apply { mkdirs() }
        val file = File(directory, fileName)
        file.writeText(json, Charsets.UTF_8)
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // --- Aperçu -------------------------------------------------------------------------------

    /**
     * Lit le fichier et compte, rubrique par rubrique, ce qu'il apporterait ici. **N'importe rien**
     * — c'est [importBackup] qui écrit, et lui seul.
     *
     * @throws BackupFormatException si le document n'est pas une sauvegarde GeoTower.
     */
    suspend fun preview(context: Context, text: String): BackupImportPreview = withContext(Dispatchers.IO) {
        val root = runCatching { JSONObject(text) }.getOrElse {
            throw BackupFormatException("document illisible")
        }
        if (root.optString("format") != FORMAT) {
            throw BackupFormatException("format inconnu : ${root.optString("format")}")
        }

        val sectionsJson = root.optJSONObject("sections") ?: JSONObject()
        val previews = mutableListOf<BackupSectionPreview>()
        val unknown = mutableListOf<String>()
        sectionsJson.keys().forEach { key ->
            if (key !in BackupSection.ALL) unknown += key
        }

        BackupSection.ALL.forEach { section ->
            val sectionJson = sectionsJson.optJSONObject(section) ?: return@forEach
            previews += previewSection(context, section, sectionJson)
        }

        BackupImportPreview(
            schemaVersion = root.optInt("schemaVersion", 1),
            exportedAtMillis = root.optLong("exportedAtMillis"),
            appVersionName = root.optString("appVersionName"),
            deviceLabel = root.optString("deviceLabel"),
            sections = previews,
            unknownSections = unknown,
            rawJson = text
        )
    }

    private suspend fun previewSection(context: Context, section: String, json: JSONObject): BackupSectionPreview {
        val entries = json.objects("entries")
        return when (section) {
            BackupSection.SHARE_HISTORY -> {
                val known = ShareHistoryStore.read(context).mapTo(HashSet()) { it.id }
                countByKey(section, entries.mapNotNull { it.stringOrNull("id") }, known)
            }
            BackupSection.NOTIFICATION_HISTORY -> {
                val known = NotificationHistoryStore.read(context).mapTo(HashSet()) { it.id }
                countByKey(section, entries.mapNotNull { it.stringOrNull("id") }, known)
            }
            BackupSection.PHOTO_UPLOADS -> {
                val known = ExternalPhotoUploadHistoryStore.read(context).mapTo(HashSet()) { it.id }
                countByKey(section, entries.mapNotNull { it.stringOrNull("id") }, known)
            }
            BackupSection.PHOTO_REPORTS -> {
                val known = PhotoReportHistoryStore.read(context).mapTo(HashSet()) { it.photoId }
                countByKey(section, entries.mapNotNull { it.stringOrNull("photoId") }, known)
            }
            BackupSection.TRIPS -> {
                val local = TripPlanStore.read(context).associateBy { it.id }
                val incoming = entries.mapNotNull(AppBackupCodec::tripFromJson)
                    .mapNotNull { it.sanitized() }
                    .filterNot { it.isEmptyDraft() }
                BackupSectionPreview(
                    section = section,
                    incomingCount = incoming.size,
                    newCount = incoming.count { it.id !in local },
                    refreshableCount = incoming.count { plan ->
                        local[plan.id]?.let { plan.updatedAtMillis > it.updatedAtMillis } == true
                    }
                )
            }
            BackupSection.PHOTO_FAVORITES -> {
                val prefs = prefs(context)
                val incoming = entries.mapNotNull { favoritePrefKey(it) }.distinct()
                BackupSectionPreview(
                    section = section,
                    incomingCount = incoming.size,
                    newCount = incoming.count { !prefs.contains(it) }
                )
            }
            BackupSection.COUNTERS -> {
                val incoming = json.optJSONObject("values")?.optInt(KEY_LIFETIME_UPLOADS, 0) ?: 0
                val local = prefs(context).getInt(KEY_LIFETIME_UPLOADS, 0)
                BackupSectionPreview(
                    section = section,
                    incomingCount = if (incoming > 0) 1 else 0,
                    newCount = if (incoming > local) 1 else 0
                )
            }
            BackupSection.SETTINGS_PROFILES -> {
                val parsed = runCatching {
                    PreferenceProfileManager.parseImport(context, json.toString())
                }.getOrNull()
                val incomingProfiles = parsed?.profiles?.filterNot { it.isDefault }.orEmpty()
                val conflictCount = parsed?.conflicts?.count { !it.importedProfile.isDefault } ?: 0
                val profileIncoming = incomingProfiles.size
                val profileNew = (profileIncoming - conflictCount).coerceAtLeast(0)
                val extraMissing = countMissingExtraPreferences(context, json.optJSONObject("extraPreferences"))
                BackupSectionPreview(
                    section = section,
                    incomingCount = profileIncoming + extraMissing,
                    newCount = profileNew + extraMissing
                )
            }
            BackupSection.HIDDEN_SITES -> {
                val incoming = entries.mapNotNull(::hiddenSiteFromJson).distinctBy(::hiddenSiteIdentity)
                val known = HiddenSitesStore.records(context).mapTo(HashSet(), ::hiddenSiteIdentity)
                BackupSectionPreview(
                    section = section,
                    incomingCount = incoming.size,
                    newCount = incoming.count { hiddenSiteIdentity(it) !in known }
                )
            }
            BackupSection.SPEEDTESTS -> {
                val incoming = entries.mapNotNull(AppBackupCodec::speedtestFromJson).map { it.id }
                val known = SpeedtestDatabase.getDatabase(context).speedtestDao().getAllOnce()
                    .mapTo(HashSet()) { it.id }
                countByKey(section, incoming, known)
            }
            else -> BackupSectionPreview(section, entries.size, 0)
        }
    }

    private fun countByKey(section: String, incomingKeys: List<String>, knownKeys: Set<String>): BackupSectionPreview {
        val distinct = incomingKeys.distinct()
        return BackupSectionPreview(
            section = section,
            incomingCount = distinct.size,
            newCount = distinct.count { it !in knownKeys }
        )
    }

    // --- Import -------------------------------------------------------------------------------

    /**
     * Applique les rubriques retenues. Chacune est indépendante : une rubrique qui échoue laisse les
     * autres passer, plutôt que d'abandonner un import à moitié fait sans le dire.
     */
    suspend fun importBackup(
        context: Context,
        preview: BackupImportPreview,
        sections: Set<String>,
        autoApplyActiveProfile: Boolean = true
    ): BackupImportResult = withContext(Dispatchers.IO) {
        val root = runCatching { JSONObject(preview.rawJson) }.getOrElse {
            throw BackupFormatException("document illisible")
        }
        val sectionsJson = root.optJSONObject("sections") ?: JSONObject()

        val outcomes = BackupSection.ALL.mapNotNull { section ->
            if (section !in sections) return@mapNotNull null
            val sectionJson = sectionsJson.optJSONObject(section) ?: return@mapNotNull null
            runCatching { importSection(context, section, sectionJson, autoApplyActiveProfile) }
                .getOrDefault(BackupSectionOutcome(section, 0))
        }
        BackupImportResult(outcomes)
    }

    private suspend fun importSection(
        context: Context,
        section: String,
        json: JSONObject,
        autoApplyActiveProfile: Boolean
    ): BackupSectionOutcome {
        val entries = json.objects("entries")
        return when (section) {
            BackupSection.SHARE_HISTORY -> BackupSectionOutcome(
                section,
                ShareHistoryStore.mergeEntries(context, entries.mapNotNull(AppBackupCodec::shareEntryFromJson))
            )
            BackupSection.NOTIFICATION_HISTORY -> BackupSectionOutcome(
                section,
                NotificationHistoryStore.mergeEntries(
                    context,
                    entries.mapNotNull(AppBackupCodec::notificationEntryFromJson)
                )
            )
            BackupSection.PHOTO_UPLOADS -> BackupSectionOutcome(section, importUploads(context, entries))
            BackupSection.PHOTO_REPORTS -> BackupSectionOutcome(section, importReports(context, entries))
            BackupSection.TRIPS -> {
                val merged = TripPlanStore.mergePlans(context, entries.mapNotNull(AppBackupCodec::tripFromJson))
                BackupSectionOutcome(section, merged.added, merged.refreshed)
            }
            BackupSection.PHOTO_FAVORITES -> BackupSectionOutcome(section, importFavorites(context, entries))
            BackupSection.COUNTERS -> BackupSectionOutcome(section, importCounters(context, json))
            BackupSection.SETTINGS_PROFILES -> importProfiles(context, json, autoApplyActiveProfile)
            BackupSection.HIDDEN_SITES -> BackupSectionOutcome(
                section,
                HiddenSitesStore.merge(context, entries.mapNotNull(::hiddenSiteFromJson))
            )
            BackupSection.SPEEDTESTS -> BackupSectionOutcome(section, importSpeedtests(context, entries))
            else -> BackupSectionOutcome(section, 0)
        }
    }

    /**
     * Les vignettes voyagent en base64 dans le fichier, jamais par leur chemin : celui de l'appareil
     * d'origine ne mène nulle part ici. On n'en réécrit que pour les entrées réellement nouvelles,
     * sans quoi un import répété sèmerait des fichiers orphelins dans `filesDir`.
     */
    private fun importUploads(context: Context, entries: List<JSONObject>): Int {
        val known = ExternalPhotoUploadHistoryStore.read(context).mapTo(HashSet()) { it.id }
        val toAdd = mutableListOf<ExternalPhotoUploadHistoryEntry>()
        entries.forEach { json ->
            val entry = AppBackupCodec.uploadEntryFromJson(json) ?: return@forEach
            if (!known.add(entry.id)) return@forEach
            val thumbnailPath = AppBackupCodec.uploadThumbnailBase64(json)
                ?.let { base64 -> runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull() }
                ?.let { bytes -> ExternalPhotoUploadHistoryStore.writeThumbnail(context, entry.id, bytes) }
            toAdd += entry.copy(thumbnailPath = thumbnailPath)
        }
        return ExternalPhotoUploadHistoryStore.mergeEntries(context, toAdd)
    }

    /** Un favori déjà choisi ici n'est **jamais** remplacé : c'est le choix fait sur cet appareil. */
    private fun importFavorites(context: Context, entries: List<JSONObject>): Int {
        val prefs = prefs(context)
        val editor = prefs.edit()
        var added = 0
        entries.forEach { json ->
            val siteId = json.stringOrNull("siteId") ?: return@forEach
            val bucketId = json.stringOrNull("bucketId") ?: return@forEach
            val photoId = json.stringOrNull("photoId") ?: return@forEach
            val key = CommunityDataPreferences.sitePhotoFavoritePrefKey(siteId, bucketId)
            val isNew = !prefs.contains(key)
            if (isNew) {
                editor.putString(key, photoId)
                added++
            }
            val thumbKey = PhotoThumbnailStore.favoriteKey(siteId, bucketId, photoId)
            val hasLocalThumb = PhotoThumbnailStore.existingThumbnailFile(
                context,
                PhotoThumbnailStore.CATEGORY_FAVORITES,
                thumbKey
            ) != null
            if (isNew || !hasLocalThumb) {
                saveBase64Thumbnail(
                    context = context,
                    category = PhotoThumbnailStore.CATEGORY_FAVORITES,
                    key = thumbKey,
                    base64 = AppBackupCodec.favoriteThumbnailBase64(json)
                )
            }
        }
        if (added > 0) editor.apply()
        return added
    }

    private fun importReports(context: Context, entries: List<JSONObject>): Int {
        val knownPhotoIds = PhotoReportHistoryStore.read(context).mapTo(HashSet()) { it.photoId }
        val parsed = mutableListOf<PhotoReportHistoryEntry>()
        entries.forEach { json ->
            val entry = AppBackupCodec.reportEntryFromJson(json) ?: return@forEach
            parsed += entry
            val isNew = knownPhotoIds.add(entry.photoId)
            val thumbKey = PhotoThumbnailStore.reportKey(entry.id)
            val hasLocalThumb = PhotoThumbnailStore.existingThumbnailFile(
                context,
                PhotoThumbnailStore.CATEGORY_REPORTS,
                thumbKey
            ) != null
            if (isNew && !hasLocalThumb) {
                saveBase64Thumbnail(
                    context = context,
                    category = PhotoThumbnailStore.CATEGORY_REPORTS,
                    key = thumbKey,
                    base64 = AppBackupCodec.reportThumbnailBase64(json)
                )
            }
        }
        return PhotoReportHistoryStore.mergeEntries(context, parsed)
    }

    private fun saveBase64Thumbnail(
        context: Context,
        category: String,
        key: String,
        base64: String?
    ) {
        if (base64.isNullOrBlank()) return
        val bytes = runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull() ?: return
        PhotoThumbnailStore.writeBytes(context, category, key, bytes)
    }

    /**
     * Le total de photos envoyées se fusionne par le **maximum**, et non par la somme : additionner
     * doublerait le compte à chaque réimport de la même sauvegarde. Le total est donc celui du
     * téléphone qui en a le plus — il ne redescend jamais.
     */
    private fun importCounters(context: Context, json: JSONObject): Int {
        val incoming = json.optJSONObject("values")?.optInt(KEY_LIFETIME_UPLOADS, 0) ?: 0
        val prefs = prefs(context)
        if (incoming <= prefs.getInt(KEY_LIFETIME_UPLOADS, 0)) return 0
        prefs.edit().putInt(KEY_LIFETIME_UPLOADS, incoming).apply()
        return 1
    }

    /**
     * Les profils s'ajoutent par leur nom, et un nom déjà pris est laissé tel quel — voir
     * [PreferenceProfileImportResolution.SkipExisting]. Renommer l'importé, comme le fait l'import
     * de profils depuis les réglages, créerait un « Profil 2 », puis un « Profil 3 » à chaque
     * réimport de la même sauvegarde.
     */
    private fun importProfiles(
        context: Context,
        json: JSONObject,
        autoApplyActiveProfile: Boolean
    ): BackupSectionOutcome {
        val parsed = runCatching {
            PreferenceProfileManager.parseImport(context, json.toString())
        }.getOrNull()

        var added = 0
        if (parsed != null) {
            val filteredPreview = parsed.copy(
                profiles = parsed.profiles.filterNot { it.isDefault },
                conflicts = parsed.conflicts.filterNot { it.importedProfile.isDefault }
            )

            val result = PreferenceProfileManager.importProfiles(
                context = context,
                preview = filteredPreview,
                resolution = PreferenceProfileImportResolution.SkipExisting
            )

            added = result.addedCount
            if (autoApplyActiveProfile) {
                val activeName = json.optString("activeProfileName").takeIf { it.isNotBlank() && it != "null" }
                if (activeName != null && PreferenceProfileManager.activeProfileId(context) == PreferenceProfileManager.DEFAULT_PROFILE_ID) {
                    val targetProfile = PreferenceProfileManager.profiles(context)
                        .firstOrNull { !it.isDefault && it.name.equals(activeName, ignoreCase = true) }
                    if (targetProfile != null) {
                        PreferenceProfileManager.applyProfile(context, targetProfile.id)
                    }
                }
            }
        }

        PreferenceProfileManager.runWithoutProfileSync {
            added += importExtraPreferences(context, json.optJSONObject("extraPreferences"))
        }
        return BackupSectionOutcome(BackupSection.SETTINGS_PROFILES, added)
    }

    private fun countNonDefaultExtraPreferences(extra: JSONObject): Int {
        var count = 0
        extra.keys().forEach { sectionKey ->
            count += extra.optJSONObject(sectionKey)?.length() ?: 0
        }
        return count
    }

    private fun exportExtraPreferences(context: Context): JSONObject {
        val root = JSONObject()
        val appPrefs = prefs(context)
        val filterDefaults = JSONObject()
        appPrefs.all.forEach { (key, value) ->
            if (key.startsWith(MapFilterDefaults.PREFIX) && !isFactoryDefaultValue(key, value)) {
                encodePrefValue(value)?.let { filterDefaults.put(key, it) }
            }
        }
        if (filterDefaults.length() > 0) root.put("mapFilterDefaults", filterDefaults)

        val outagePrefs = context.applicationContext.getSharedPreferences(OutageLocalConfig.PREFS_NAME, Context.MODE_PRIVATE)
        val outageObj = JSONObject()
        listOf(
            OutageLocalConfig.KEY_FREQUENCY_HOURS,
            OutageLocalConfig.KEY_BACKGROUND,
            OutageLocalConfig.KEY_SOURCE_MODE
        ).forEach { key ->
            if (outagePrefs.contains(key)) {
                val value = outagePrefs.all[key]
                if (!isFactoryDefaultValue(key, value)) {
                    encodePrefValue(value)?.let { outageObj.put(key, it) }
                }
            }
        }
        if (outageObj.length() > 0) root.put("outageConfig", outageObj)

        val localBuildPrefs = context.applicationContext.getSharedPreferences(LocalBuildSourceStore.PREFS_NAME, Context.MODE_PRIVATE)
        val localBuildObj = JSONObject()
        listOf(
            LocalBuildSourceStore.PREF_WEEKLY_PRESET,
            LocalBuildSourceStore.PREF_WEEKLY_CUSTOM_URL,
            LocalBuildSourceStore.PREF_MONTHLY_PRESET,
            LocalBuildSourceStore.PREF_MONTHLY_CUSTOM_URL,
            LocalBuildSourceStore.PREF_QUARTERLY_PRESET,
            LocalBuildSourceStore.PREF_QUARTERLY_CUSTOM_URL
        ).forEach { key ->
            if (localBuildPrefs.contains(key)) {
                val value = localBuildPrefs.all[key]
                if (!isFactoryDefaultValue(key, value)) {
                    encodePrefValue(value)?.let { localBuildObj.put(key, it) }
                }
            }
        }
        if (localBuildObj.length() > 0) root.put("localBuildSources", localBuildObj)

        val garminPrefs = context.applicationContext.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
        val garminObj = JSONObject()
        listOf(
            "garmin_background_service_enabled",
            "garmin_background_duration_ms",
            "garmin_preferred_watch_id"
        ).forEach { key ->
            if (garminPrefs.contains(key)) {
                val value = garminPrefs.all[key]
                if (!isFactoryDefaultValue(key, value)) {
                    encodePrefValue(value)?.let { garminObj.put(key, it) }
                }
            }
        }
        if (garminObj.length() > 0) root.put("garminConfig", garminObj)

        return root
    }

    private val outageAllowedKeys = setOf(
        OutageLocalConfig.KEY_FREQUENCY_HOURS,
        OutageLocalConfig.KEY_BACKGROUND,
        OutageLocalConfig.KEY_SOURCE_MODE
    )

    private val localBuildAllowedKeys = setOf(
        LocalBuildSourceStore.PREF_WEEKLY_PRESET,
        LocalBuildSourceStore.PREF_WEEKLY_CUSTOM_URL,
        LocalBuildSourceStore.PREF_MONTHLY_PRESET,
        LocalBuildSourceStore.PREF_MONTHLY_CUSTOM_URL,
        LocalBuildSourceStore.PREF_QUARTERLY_PRESET,
        LocalBuildSourceStore.PREF_QUARTERLY_CUSTOM_URL
    )

    private val localBuildCustomUrlKeys = setOf(
        LocalBuildSourceStore.PREF_WEEKLY_CUSTOM_URL,
        LocalBuildSourceStore.PREF_MONTHLY_CUSTOM_URL,
        LocalBuildSourceStore.PREF_QUARTERLY_CUSTOM_URL
    )

    private val garminAllowedKeys = setOf(
        "garmin_background_service_enabled",
        "garmin_background_duration_ms",
        "garmin_preferred_watch_id"
    )

    private fun isAllowedExtraKey(
        key: String,
        entry: JSONObject?,
        predicate: (String) -> Boolean
    ): Boolean {
        if (!predicate(key)) return false
        if (key in localBuildCustomUrlKeys) {
            val url = entry?.optString("value").orEmpty().trim()
            if (url.isNotEmpty() && !fr.geotower.data.build.OfficialSources.isAllowedUrl(url, allowCustom = true)) {
                return false
            }
        }
        return true
    }

    private fun countMissingExtraPreferences(context: Context, extra: JSONObject?): Int {
        if (extra == null) return 0
        var count = 0
        extra.optJSONObject("mapFilterDefaults")?.let { obj ->
            val target = prefs(context)
            obj.keys().forEach { key ->
                val entry = obj.optJSONObject(key)
                if (isAllowedExtraKey(key, entry) { it.startsWith(MapFilterDefaults.PREFIX) } &&
                    !target.contains(key) &&
                    !isIncomingEntryFactoryDefault(key, entry)
                ) count++
            }
        }
        extra.optJSONObject("outageConfig")?.let { obj ->
            val target = context.applicationContext.getSharedPreferences(OutageLocalConfig.PREFS_NAME, Context.MODE_PRIVATE)
            obj.keys().forEach { key ->
                val entry = obj.optJSONObject(key)
                if (isAllowedExtraKey(key, entry) { it in outageAllowedKeys } &&
                    !target.contains(key) &&
                    !isIncomingEntryFactoryDefault(key, entry)
                ) count++
            }
        }
        extra.optJSONObject("localBuildSources")?.let { obj ->
            val target = context.applicationContext.getSharedPreferences(LocalBuildSourceStore.PREFS_NAME, Context.MODE_PRIVATE)
            obj.keys().forEach { key ->
                val entry = obj.optJSONObject(key)
                if (isAllowedExtraKey(key, entry) { it in localBuildAllowedKeys } &&
                    !target.contains(key) &&
                    !isIncomingEntryFactoryDefault(key, entry)
                ) count++
            }
        }
        extra.optJSONObject("garminConfig")?.let { obj ->
            val target = context.applicationContext.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
            obj.keys().forEach { key ->
                val entry = obj.optJSONObject(key)
                if (isAllowedExtraKey(key, entry) { it in garminAllowedKeys } &&
                    !target.contains(key) &&
                    !isIncomingEntryFactoryDefault(key, entry)
                ) count++
            }
        }
        return count
    }

    private fun importExtraPreferences(context: Context, extra: JSONObject?): Int {
        if (extra == null) return 0
        var added = 0
        added += applyMissingPrefs(prefs(context), extra.optJSONObject("mapFilterDefaults")) {
            it.startsWith(MapFilterDefaults.PREFIX)
        }
        added += applyMissingPrefs(
            context.applicationContext.getSharedPreferences(OutageLocalConfig.PREFS_NAME, Context.MODE_PRIVATE),
            extra.optJSONObject("outageConfig")
        ) { it in outageAllowedKeys }
        added += applyMissingPrefs(
            context.applicationContext.getSharedPreferences(LocalBuildSourceStore.PREFS_NAME, Context.MODE_PRIVATE),
            extra.optJSONObject("localBuildSources")
        ) { it in localBuildAllowedKeys }
        added += applyMissingPrefs(
            context.applicationContext.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE),
            extra.optJSONObject("garminConfig")
        ) { it in garminAllowedKeys }
        return added
    }

    private fun applyMissingPrefs(
        target: SharedPreferences,
        obj: JSONObject?,
        keyPredicate: (String) -> Boolean
    ): Int {
        if (obj == null || obj.length() == 0) return 0
        val editor = target.edit()
        var added = 0
        obj.keys().forEach { key ->
            if (target.contains(key)) return@forEach
            val entry = obj.optJSONObject(key) ?: return@forEach
            if (!isAllowedExtraKey(key, entry, keyPredicate)) return@forEach
            if (isIncomingEntryFactoryDefault(key, entry)) return@forEach
            val type = entry.optString("type")
            when (type) {
                "boolean" -> { editor.putBoolean(key, entry.optBoolean("value")); added++ }
                "int" -> { editor.putInt(key, entry.optInt("value")); added++ }
                "long" -> { editor.putLong(key, entry.optLong("value")); added++ }
                "float" -> { editor.putFloat(key, entry.optDouble("value").toFloat()); added++ }
                "string" -> { editor.putString(key, entry.optString("value")); added++ }
                "string_set" -> {
                    val arr = entry.optJSONArray("value") ?: JSONArray()
                    val set = buildSet {
                        for (i in 0 until arr.length()) add(arr.optString(i))
                    }
                    editor.putStringSet(key, set)
                    added++
                }
            }
        }
        if (added > 0) editor.apply()
        return added
    }

    internal fun isFactoryDefaultValue(key: String, rawValue: Any?): Boolean {
        val defaultVal = PreferenceProfileManager.factoryDefaultValue(key) ?: return false
        val profileVal = when (rawValue) {
            is Boolean -> PreferenceProfileValue(PreferenceProfileValue.TYPE_BOOLEAN, rawValue)
            is Int -> PreferenceProfileValue(PreferenceProfileValue.TYPE_INT, rawValue)
            is Long -> PreferenceProfileValue(PreferenceProfileValue.TYPE_LONG, rawValue)
            is Float -> PreferenceProfileValue(PreferenceProfileValue.TYPE_FLOAT, rawValue)
            is String -> PreferenceProfileValue(PreferenceProfileValue.TYPE_STRING, rawValue)
            is Set<*> -> PreferenceProfileValue(
                PreferenceProfileValue.TYPE_STRING_SET,
                rawValue.mapNotNull { it as? String }.toSet()
            )
            else -> return false
        }
        return profileVal == defaultVal
    }

    internal fun isIncomingEntryFactoryDefault(key: String, entry: JSONObject?): Boolean {
        if (entry == null) return false
        val rawValue: Any? = when (entry.optString("type")) {
            "boolean" -> entry.optBoolean("value")
            "int" -> entry.optInt("value")
            "long" -> entry.optLong("value")
            "float" -> entry.optDouble("value").toFloat()
            "string" -> entry.optString("value")
            "string_set" -> {
                val arr = entry.optJSONArray("value") ?: JSONArray()
                buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
            }
            else -> null
        }
        return isFactoryDefaultValue(key, rawValue)
    }

    private fun encodePrefValue(value: Any?): JSONObject? = when (value) {
        is Boolean -> JSONObject().put("type", "boolean").put("value", value)
        is Int -> JSONObject().put("type", "int").put("value", value)
        is Long -> JSONObject().put("type", "long").put("value", value)
        is Float -> JSONObject().put("type", "float").put("value", value.toDouble())
        is String -> JSONObject().put("type", "string").put("value", value)
        is Set<*> -> JSONObject().put("type", "string_set").put("value", JSONArray(value.mapNotNull { it as? String }.sorted()))
        else -> null
    }

    // --- Utilitaires ---------------------------------------------------------------------------

    private fun entriesSection(entries: List<JSONObject>): JSONObject =
        JSONObject().put("entries", JSONArray().also { array -> entries.forEach { array.put(it) } })

    private fun hiddenSiteToJson(record: HiddenSiteRecord): JSONObject = JSONObject()
        .put("physicalSiteKey", record.physicalSiteKey)
        .put("operatorKey", record.operatorKey)
        .put("operatorLabel", record.operatorLabel)
        .put("idAnfr", record.idAnfr)
        .put("latitude", record.latitude)
        .put("longitude", record.longitude)
        .put("azimuts", record.azimuts)
        .put("azimutsFh", record.azimutsFh)
        .put("hiddenAtMillis", record.hiddenAtMillis)

    private fun hiddenSiteFromJson(json: JSONObject): HiddenSiteRecord? {
        val siteKey = json.stringOrNull("physicalSiteKey") ?: return null
        val operatorKey = json.stringOrNull("operatorKey") ?: return null
        if (siteKey.isBlank() || operatorKey.isBlank()) return null
        return HiddenSiteRecord(
            physicalSiteKey = siteKey,
            operatorKey = operatorKey,
            operatorLabel = json.stringOrNull("operatorLabel").orEmpty(),
            idAnfr = json.stringOrNull("idAnfr").orEmpty(),
            latitude = json.optDouble("latitude", 0.0),
            longitude = json.optDouble("longitude", 0.0),
            azimuts = json.stringOrNull("azimuts"),
            azimutsFh = json.stringOrNull("azimutsFh"),
            hiddenAtMillis = json.optLong("hiddenAtMillis", 0L)
        )
    }

    private fun hiddenSiteIdentity(record: HiddenSiteRecord): String =
        "${record.physicalSiteKey.trim()}|${record.operatorKey.trim().uppercase(Locale.ROOT)}"

    private fun favoritePrefKey(json: JSONObject): String? {
        val siteId = json.stringOrNull("siteId") ?: return null
        val bucketId = json.stringOrNull("bucketId") ?: return null
        if (json.stringOrNull("photoId") == null) return null
        return CommunityDataPreferences.sitePhotoFavoritePrefKey(siteId, bucketId)
    }

    private fun encodedThumbnail(context: Context, entry: ExternalPhotoUploadHistoryEntry): String? {
        val bytes = ExternalPhotoUploadHistoryStore.readThumbnailBytes(context, entry) ?: return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun encodedFavoriteThumbnail(
        context: Context,
        favorite: CommunityDataPreferences.FavoritePhotoEntry,
        resolvedUrl: String?
    ): String? {
        val key = PhotoThumbnailStore.favoriteKey(favorite.siteId, favorite.bucketId, favorite.photoId)
        val bytes = PhotoThumbnailStore.readBytes(context, PhotoThumbnailStore.CATEGORY_FAVORITES, key)
            ?: resolvedUrl?.let { url ->
                PhotoThumbnailStore.downloadAndSaveThumbnail(
                    context = context,
                    category = PhotoThumbnailStore.CATEGORY_FAVORITES,
                    key = key,
                    url = url
                )
            }
            ?: return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun encodedReportThumbnail(
        context: Context,
        entry: PhotoReportHistoryEntry
    ): String? {
        val key = PhotoThumbnailStore.reportKey(entry.id)
        val bytes = PhotoThumbnailStore.readBytes(context, PhotoThumbnailStore.CATEGORY_REPORTS, key)
            ?: entry.photoUrl?.takeIf { it.isNotBlank() }?.let { url ->
                PhotoThumbnailStore.downloadAndSaveThumbnail(
                    context = context,
                    category = PhotoThumbnailStore.CATEGORY_REPORTS,
                    key = key,
                    url = url
                )
            }
            ?: return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun encodedSpeedtestImage(context: Context, entry: SpeedtestEntryEntity): String? {
        val file = SpeedtestImageAnalyzer.safeImageFile(context, entry.imageFileName) ?: return null
        if (!file.isFile) return null
        return runCatching { Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) }.getOrNull()
    }

    private suspend fun importSpeedtests(context: Context, entries: List<JSONObject>): Int {
        val dao = SpeedtestDatabase.getDatabase(context).speedtestDao()
        val known = dao.getAllOnce().mapTo(HashSet()) { it.id }
        val toAdd = mutableListOf<SpeedtestEntryEntity>()
        entries.forEach { json ->
            val entry = AppBackupCodec.speedtestFromJson(json) ?: return@forEach
            val targetFile = SpeedtestImageAnalyzer.safeImageFile(context, entry.imageFileName)
                ?: return@forEach
            if (!known.add(entry.id)) return@forEach
            val base64 = AppBackupCodec.speedtestImageBase64(json)
            if (!base64.isNullOrBlank() && base64.length <= 42 * 1024 * 1024) {
                if (!targetFile.exists()) {
                    runCatching {
                        val bytes = Base64.decode(base64, Base64.DEFAULT)
                        if (bytes.size <= 30 * 1024 * 1024) {
                            targetFile.writeBytes(bytes)
                        }
                    }
                }
            }
            toAdd.add(entry)
        }
        if (toAdd.isNotEmpty()) {
            dao.upsertAll(toAdd)
        }
        return toAdd.size
    }

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)

    private fun deviceLabel(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

    private fun appVersionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()
}
