package fr.geotower.ui.components
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.R
import fr.geotower.data.build.LocalDbRebuildOffer
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DbOperationTimings
import fr.geotower.data.db.GeoTowerDatabaseValidator
import fr.geotower.data.db.InstalledDatabaseArtifactIdentity
import fr.geotower.data.db.LocalDbProvenance
import fr.geotower.data.workers.DatabaseDownloadWorker
import fr.geotower.data.workers.LocalDbBuildWorker
import fr.geotower.data.workers.OperationPauseStore
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DatabaseDownloadCard(
    useOneUi: Boolean,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    title: String? = null,
    onSafeClick: SafeClick? = null,
    refreshState: DatabaseRefreshState? = null,
    disableDownloadAction: Boolean = false,
    country: fr.geotower.data.db.DatabaseCountry? = null
) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val workManager = remember { androidx.work.WorkManager.getInstance(context) }
    val safeClick = onSafeClick ?: rememberSafeClick()
    val featureFlags by RemoteFeatureFlags.config
    val activeCountryState by fr.geotower.data.db.DatabaseCountryStore.activeCountryState
    val effectiveCountry = country ?: activeCountryState
    val showCountrySelector = country == null
    val expectedCountryTag = DatabaseDownloadWorker.countryTag(effectiveCountry)
    val workInfos by workManager.getWorkInfosByTagFlow(DatabaseDownloadWorker.WORK_TAG).collectAsStateWithLifecycle(initialValue = emptyList())
    val activeMobileWorks = workInfos.filter { workInfo ->
        workInfo.state == androidx.work.WorkInfo.State.RUNNING ||
            workInfo.state == androidx.work.WorkInfo.State.ENQUEUED ||
            workInfo.state == androidx.work.WorkInfo.State.BLOCKED
    }
    val currentWork = activeMobileWorks.firstOrNull { workInfo ->
        val hasCountryTag = workInfo.tags.any { it.startsWith("database_download_country_") }
        if (hasCountryTag) {
            expectedCountryTag in workInfo.tags
        } else {
            effectiveCountry == activeCountryState
        }
    }

    val isSyncing = currentWork != null
    var pauseStateVersion by remember { mutableIntStateOf(0) }
    val isPaused = remember(currentWork?.id, pauseStateVersion) {
        OperationPauseStore.isPaused(context, OperationPauseStore.MOBILE_DB_DOWNLOAD)
    }
    val downloadProgress = currentWork?.progress?.getInt(DatabaseDownloadWorker.KEY_PROGRESS, 0)?.div(100f) ?: 0f

    // Génération locale en cours : la base mobile n'est installée qu'à la toute fin du build, donc
    // elle est absente du disque pendant tout ce temps. On annonce « génération en cours » plutôt
    // que « aucune base installée », et on n'autorise pas un téléchargement par-dessus.
    val isGeneratingMobile = rememberLocalDbBuildStatus().mobileRunning

    val txtSearching = stringResource(R.string.database_searching)
    val txtUnknown = stringResource(R.string.database_unknown)
    val txtNoDb = stringResource(R.string.database_not_installed)
    val txtGenerating = stringResource(R.string.appstrings_db_generation_in_progress)
    val txtInvalidDb = stringResource(R.string.database_invalid_local)
    val txtOldDb = stringResource(R.string.database_old_undated)
    val txtLatestDb = stringResource(R.string.database_latest_available)
    val txtDownloadedDb = stringResource(R.string.database_currently_downloaded)
    val canStartDatabaseDownload =
        featureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.MOBILE)

    var dbSizeMb by remember { mutableDoubleStateOf(-1.0) }
    var localDbVersion by remember { mutableStateOf(txtSearching) }
    var localDbVersionRaw by remember { mutableStateOf<String?>(null) }
    var localDbHost by remember { mutableStateOf<String?>(null) }
    var remoteDbVersion by remember { mutableStateOf(txtSearching) }
    var remoteDbVersionRaw by remember { mutableStateOf<String?>(null) }
    var remoteDbHost by remember { mutableStateOf<String?>(null) }
    var remoteDbUpdateInfo by remember { mutableStateOf<fr.geotower.data.api.DatabaseDownloader.UpdateInfo?>(null) }
    var localAnfrDate by remember { mutableStateOf("") }
    var localAntennaCount by remember { mutableStateOf<Int?>(null) }
    // Provenance : la base installée a-t-elle été GÉNÉRÉE sur l'appareil (build local) plutôt que téléchargée ?
    // Tri-état : null = pas encore vérifié (la ligne « actuellement téléchargée » reste masquée tant qu'on
    // ne sait pas), true = générée localement, false = téléchargée.
    var isLocallyGenerated by remember { mutableStateOf<Boolean?>(null) }
    // Régénération possible ici même : base générée sur l'appareil ET appareil toujours éligible.
    // Quand une base plus récente sort en ligne, c'est ELLE la mise à jour à proposer en premier.
    var canRebuildLocally by remember { mutableStateOf(false) }

    // ✅ NOUVEAUX ÉTATS POUR LA SUPPRESSION
    var showDeleteDialog by remember { mutableStateOf(false) }
    var dbRefreshTrigger by remember { mutableIntStateOf(0) } // Déclenche le re-scan local

    // Actualisation de toute la section « Base de données » (bouton ou tirage vers le bas) : une
    // clé de plus, partagée par les quatre cartes.
    val sectionRefreshKey = refreshState?.refreshKey ?: 0
    DatabaseRefreshMembership(refreshState, DatabaseRefreshIds.MOBILE)

    // ✅ ON AJOUTE dbRefreshTrigger AUX CLÉS DE L'EFFET
    LaunchedEffect(isSyncing, dbRefreshTrigger, sectionRefreshKey, effectiveCountry, txtSearching, txtUnknown, txtNoDb, txtInvalidDb, txtOldDb, featureFlags) {
        withContext(Dispatchers.IO) {
            fun formatVersion(raw: String?): String {
                if (raw != null && raw.length == 13 && raw[8] == '_') {
                    val year = raw.substring(0, 4)
                    val month = raw.substring(4, 6)
                    val day = raw.substring(6, 8)
                    val hour = raw.substring(9, 11)
                    val minute = raw.substring(11, 13)
                    return "$day/$month/$year - $hour:$minute"
                }
                if (raw != null && raw.length == 10 && raw[4] == '.' && raw[7] == '.') {
                    val year = raw.substring(0, 4)
                    val month = raw.substring(5, 7)
                    val day = raw.substring(8, 10)
                    return "$day/$month/$year"
                }
                return raw ?: txtUnknown
            }

            var nextLocalVersion = txtNoDb
            var nextLocalRawVersion: String? = null
            var nextLocalAnfrDate = ""
            var nextLocalState = GeoTowerDatabaseValidator.LocalDatabaseState.MISSING
            var shouldValidateLocalDb = false

            withContext(Dispatchers.IO) {
                val dbPath = context.getDatabasePath(effectiveCountry.dbFileName)
                try {
                    if (dbPath.exists()) {
                        shouldValidateLocalDb = true
                        nextLocalState = GeoTowerDatabaseValidator.LocalDatabaseState.VALID
                        val db = SQLiteDatabase.openDatabase(dbPath.absolutePath, null, SQLiteDatabase.OPEN_READONLY)

                        try {
                            val cursor = try {
                                db.rawQuery("SELECT version, date_maj_anfr FROM metadata LIMIT 1", null)
                            } catch (e: Exception) {
                                db.rawQuery("SELECT version FROM metadata LIMIT 1", null)
                            }

                            cursor.use {
                                var versionFormatee = txtUnknown
                                var anfrDateFormatee = ""

                                if (it.moveToFirst()) {
                                    val rawVersion = it.getString(0)
                                    nextLocalRawVersion = rawVersion
                                    versionFormatee = formatVersion(rawVersion)

                                    if (it.columnCount > 1 && !it.isNull(1)) {
                                        val raw = it.getString(1)
                                        anfrDateFormatee = formatWeeklySourceDate(raw)
                                    }
                                }

                                nextLocalAnfrDate = anfrDateFormatee
                                nextLocalVersion = versionFormatee
                            }
                        } finally {
                            db.close()
                        }
                    } else {
                        nextLocalAnfrDate = ""
                        nextLocalVersion = txtNoDb
                    }
                } catch (e: Exception) {
                    shouldValidateLocalDb = false
                    nextLocalState = GeoTowerDatabaseValidator.LocalDatabaseState.INVALID
                    nextLocalAnfrDate = ""
                    nextLocalVersion = txtOldDb
                }
            }
            localAnfrDate = nextLocalAnfrDate
            localDbVersion = nextLocalVersion
            localDbVersionRaw = nextLocalRawVersion
            if (effectiveCountry == fr.geotower.data.db.DatabaseCountryStore.getActive()) {
                AppConfig.localDatabaseState.value = nextLocalState
            }
            // Provenance déterminée en même temps que la version locale (lecture disque, AVANT le réseau) :
            // la ligne « actuellement téléchargée » ne s'affiche qu'après cette vérification, sinon une base
            // générée y clignote quelques secondes le temps des appels réseau qui suivent.
            val mobileProvenance = LocalDbProvenance.readMobile(context)
            isLocallyGenerated = effectiveCountry == fr.geotower.data.db.DatabaseCountry.FR && mobileProvenance.locallyBuilt
            localDbHost = if (mobileProvenance.locallyBuilt || nextLocalRawVersion == null) {
                null
            } else {
                InstalledDatabaseArtifactIdentity.readInstalledMobileHost(
                    context,
                    context.getDatabasePath(effectiveCountry.dbFileName),
                    effectiveCountry
                )
            }
            canRebuildLocally = effectiveCountry == fr.geotower.data.db.DatabaseCountry.FR &&
                LocalDbRebuildOffer.forMobile(context, mobileProvenance)

            remoteDbVersion = try {
                val remote = fr.geotower.data.api.DatabaseDownloader.getLatestDatabaseUpdateInfo(country = effectiveCountry)
                remoteDbUpdateInfo = remote
                remoteDbVersionRaw = remote?.version
                remoteDbHost = if (remote?.version != null) remote.host else null
                if (remote?.version != null) formatVersion(remote.version) else txtUnknown
            } catch (e: Exception) {
                remoteDbUpdateInfo = null
                remoteDbVersionRaw = null
                remoteDbHost = null
                txtUnknown
            }

            if (shouldValidateLocalDb) {
                val validatedState = withContext(Dispatchers.IO) {
                    val file = context.getDatabasePath(effectiveCountry.dbFileName)
                    if (!file.exists()) {
                        GeoTowerDatabaseValidator.LocalDatabaseState.MISSING
                    } else if (GeoTowerDatabaseValidator.validateDatabaseFile(
                            file,
                            checkIntegrity = false,
                            expectedCountryCode = effectiveCountry.code
                        ).isValid
                    ) {
                        GeoTowerDatabaseValidator.LocalDatabaseState.VALID
                    } else {
                        GeoTowerDatabaseValidator.LocalDatabaseState.INVALID
                    }
                }
                if (effectiveCountry == fr.geotower.data.db.DatabaseCountryStore.getActive()) {
                    AppConfig.localDatabaseState.value = validatedState
                }
                if (validatedState == GeoTowerDatabaseValidator.LocalDatabaseState.INVALID && nextLocalVersion == txtOldDb) {
                    localDbVersionRaw = null
                    localAnfrDate = ""
                    localDbVersion = txtInvalidDb
                }
                if (validatedState == GeoTowerDatabaseValidator.LocalDatabaseState.INVALID) {
                    localDbVersionRaw = null
                }
            }

            dbSizeMb = try {
                fr.geotower.data.api.DatabaseDownloader.getDatabaseSize(effectiveCountry)
            } catch (e: Exception) {
                -1.0
            }
        }
        // La carte a fini de se relire : l'indicateur de section peut s'éteindre dès que les
        // trois autres en auront fait autant.
        refreshState?.reportRefreshed(DatabaseRefreshIds.MOBILE, sectionRefreshKey)
    }

    // Nombre d'antennes : effet SÉPARÉ, déclenché par la version locale une fois connue. Le premier
    // comptage balaye un index de plusieurs millions d'entrées ; le mettre dans l'effet principal
    // retarderait d'autant l'affichage des versions et de la taille du fichier. Ensuite c'est une
    // simple lecture de prefs (cache par version, cf. MobileDbRowCounts).
    LaunchedEffect(localDbVersionRaw, dbRefreshTrigger, sectionRefreshKey, effectiveCountry) {
        val versionRaw = localDbVersionRaw
        localAntennaCount = if (versionRaw == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                fr.geotower.data.db.MobileDbRowCounts.antennaCount(context, versionRaw, effectiveCountry)
            }
        }
    }

    Surface(
        shape = shape,
        border = border,
        color = if (useOneUi) bubbleColor else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp)), horizontalAlignment = Alignment.CenterHorizontally) {
            val iconColumnWidth = sizing.component(24.dp)
            val textStartPadding = sizing.spacing(12.dp)

            if (title != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.width(iconColumnWidth),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_material_database),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(sizing.component(24.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(textStartPadding))
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        textAlign = TextAlign.Start
                    )
                }
            }

            if (showCountrySelector) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = sizing.spacing(12.dp)),
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                ) {
                    fr.geotower.data.db.DatabaseCountry.entries.forEach { countryOption ->
                        val selected = effectiveCountry == countryOption
                        val chipLabel = when (countryOption) {
                            fr.geotower.data.db.DatabaseCountry.FR -> stringResource(R.string.country_db_chip_fr)
                            fr.geotower.data.db.DatabaseCountry.CA -> stringResource(R.string.country_db_chip_ca)
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (!isSyncing && !isGeneratingMobile && !selected) {
                                    fr.geotower.data.db.DatabaseCountryStore.setActive(context, countryOption)
                                    dbRefreshTrigger++
                                }
                            },
                            enabled = !isSyncing && !isGeneratingMobile,
                            label = {
                                Text(
                                    text = chipLabel,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp))
            ) {
                Box(
                    modifier = Modifier.width(iconColumnWidth).padding(top = sizing.spacing(2.dp)),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Icon(
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(sizing.component(18.dp))
                    )
                }
                Spacer(modifier = Modifier.width(textStartPadding))

                Column {
                    Text(text = txtLatestDb, fontWeight = FontWeight.SemiBold, fontSize = sizing.text(14.sp), color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = formatRemoteDatabaseVersionWithServer(remoteDbVersion, remoteDbHost),
                        fontWeight = FontWeight.Bold,
                        fontSize = sizing.text(13.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Ligne « actuellement téléchargée » : affichée UNIQUEMENT après la vérification de provenance
            // (== false), et masquée si la base a été générée sur l'appareil (== true) ou pas encore vérifiée (null).
            if (isLocallyGenerated == false) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.Start,
                    modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp))
                ) {
                    Box(
                        modifier = Modifier.width(iconColumnWidth).padding(top = sizing.spacing(2.dp)),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(sizing.component(18.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(textStartPadding))

                    Column {
                        Text(text = txtDownloadedDb, fontWeight = FontWeight.SemiBold, fontSize = sizing.text(14.sp), color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (isGeneratingMobile && localDbVersion == txtNoDb) {
                                txtGenerating
                            } else if (localDbVersion == txtNoDb || localDbVersion == txtInvalidDb || localDbVersion == txtUnknown || localDbVersion == txtSearching || localDbVersion == txtOldDb) {
                                localDbVersion
                            } else {
                                formatRemoteDatabaseVersionWithServer(localDbVersion, localDbHost)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = sizing.text(13.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            val sizeText = when {
                dbSizeMb < 0.0 -> stringResource(R.string.database_calculating_size)
                dbSizeMb == 0.0 -> stringResource(R.string.database_unknown_size)
                else -> stringResource(R.string.database_size_warning, dbSizeMb)
            }

            Text(
                text = sizeText,
                modifier = Modifier.fillMaxWidth(),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Comme les cartes radio et eNB : le volume de la base installée, ici en nombre d'antennes.
            localAntennaCount?.takeIf { it > 0 }?.let { count ->
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                Text(
                    text = stringResource(R.string.database_antenna_count, "%,d".format(count)),
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = sizing.text(12.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

            if (isSyncing) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    LinearWavyProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth().height(sizing.component(8.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                    Text(text = stringResource(R.string.database_download_progress, (downloadProgress * 100).toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    // Chrono live du temps de telechargement en cours.
                    DbOperationTimingText(
                        timingKey = DbOperationTimings.MOBILE_DOWNLOAD,
                        running = true,
                        downloaded = true,
                        modifier = Modifier.padding(top = sizing.spacing(4.dp)),
                    )

                    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

                    OperationPauseButton(
                        paused = isPaused,
                        onClick = {
                            safeClick("database_toggle_pause") {
                                OperationPauseStore.setPaused(
                                    context,
                                    OperationPauseStore.MOBILE_DB_DOWNLOAD,
                                    paused = !isPaused,
                                )
                                pauseStateVersion++
                            }
                        },
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))

                    // ✅ NOUVEAU : Le bouton pour annuler le téléchargement via WorkManager
                    OutlinedButton(
                        onClick = {
                            safeClick("database_cancel_download") {
                                OperationPauseStore.clear(context, OperationPauseStore.MOBILE_DB_DOWNLOAD)
                                pauseStateVersion++
                                workManager.cancelWorkById(currentWork.id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = sizing.component(50.dp)),
                        shape = RoundedCornerShape(sizing.component(12.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                        Text(text = stringResource(R.string.database_cancel_download), fontWeight = FontWeight.Bold, style = sizing.textStyle(MaterialTheme.typography.labelLarge))
                    }
                }
            } else {
                val isUpToDate = fr.geotower.data.api.DatabaseDownloader
                    .isInstalledDatabaseCurrent(context, remoteDbUpdateInfo, localDbVersionRaw, country = effectiveCountry)
                val isSearchingDatabaseInfo = localDbVersion == txtSearching || remoteDbVersion == txtSearching
                // La version distante est désormais connue même quand la génération locale est
                // imposée (elle sert à annoncer « du neuf à régénérer ») : le bouton doit donc
                // refuser explicitement, sinon il paraîtrait actif pour un téléchargement bloqué
                // plus bas dans DatabaseDownloader.
                val canDownloadRemoteDatabase = remoteDbUpdateInfo != null &&
                    canStartDatabaseDownload &&
                    featureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.MOBILE, remoteDbUpdateInfo?.version) &&
                    !AppConfig.dbForcedLocal()
                // Une base générée sur l'appareil n'est jamais « à jour » vis-à-vis de l'en ligne : on
                // propose toujours de la remplacer par celle du serveur (sinon sa version récente la ferait
                // paraître à jour et griserait le bouton). Tant que la provenance n'est pas vérifiée (null),
                // on reste sur le comportement « téléchargée » — le bouton est de toute façon en attente
                // (recherche des versions locale/distante).
                val locallyGenerated = isLocallyGenerated == true
                val showAsUpToDate = isUpToDate && !locallyGenerated
                // Une base plus récente est en ligne alors que la base installée a été générée
                // ici : la mise à jour se fait en la régénérant (mêmes données ANFR, sans
                // télécharger le fichier du serveur). Le téléchargement reste offert, en second.
                val offerRebuild = AppConfig.dbForcedLocal() &&
                    canRebuildLocally &&
                    remoteDbUpdateInfo != null &&
                    !isUpToDate &&
                    !isSearchingDatabaseInfo &&
                    !isGeneratingMobile
                val downloadButtonLabel = when {
                    locallyGenerated -> stringResource(R.string.database_replace_generated_with_online)
                    showAsUpToDate -> stringResource(R.string.database_up_to_date)
                    else -> stringResource(R.string.database_download_antennas)
                }

                if (AppConfig.dbForcedLocal()) {
                    Text(
                        text = stringResource(R.string.local_mode_download_disabled),
                        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                } else if (!featureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.MOBILE, remoteDbUpdateInfo?.version)) {
                    Text(
                        text = stringResource(R.string.database_download_disabled_by_server),
                        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                // Génération en cours alors que la ligne « actuellement téléchargée » est masquée
                // (base générée ici) : sans ça, un clic sur « Régénérer » ne laisse aucune trace
                // dans cette carte, la progression n'étant visible que sur celle de génération.
                if (isGeneratingMobile && isLocallyGenerated != false) {
                    Text(
                        text = txtGenerating,
                        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }

                if (offerRebuild) {
                    Text(
                        text = stringResource(R.string.database_rebuild_available_hint),
                        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            safeClick("database_start_rebuild") {
                                OperationPauseStore.clear(context, OperationPauseStore.LOCAL_DB_BUILD)
                                OperationPauseStore.clear(context, OperationPauseStore.MOBILE_DB_DOWNLOAD)
                                pauseStateVersion++
                                // Seule la base mobile : les packs radio se choisissent sur la
                                // carte « Génération locale », juste en dessous.
                                LocalDbBuildWorker.enqueue(
                                    workManager,
                                    mobile = true,
                                    radioBroadcast = false,
                                    nonMobileTech = false
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = sizing.component(56.dp)),
                        shape = RoundedCornerShape(sizing.component(12.dp)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                        Text(
                            text = stringResource(R.string.database_rebuild_action),
                            fontWeight = FontWeight.Bold,
                            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                }

                Button(
                    onClick = {
                        safeClick("database_start_download") {
                            if (RemoteFeatureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.MOBILE, remoteDbUpdateInfo?.version)) {
                                OperationPauseStore.clear(context, OperationPauseStore.MOBILE_DB_DOWNLOAD)
                                pauseStateVersion++
                                DatabaseDownloadWorker.enqueue(workManager, effectiveCountry)
                            }
                        }
                    },
                    enabled = !disableDownloadAction && canDownloadRemoteDatabase &&
                        !showAsUpToDate && !isSearchingDatabaseInfo && !isGeneratingMobile,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = sizing.component(56.dp)),
                    shape = RoundedCornerShape(sizing.component(12.dp)),
                    colors = ButtonDefaults.buttonColors(
                        // Quand la régénération est proposée juste au-dessus, le téléchargement
                        // passe en ton secondaire : deux boutons pleins se disputeraient l'œil.
                        containerColor = when {
                            showAsUpToDate -> MaterialTheme.colorScheme.surfaceVariant
                            offerRebuild -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.primary
                        },
                        contentColor = when {
                            showAsUpToDate -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            offerRebuild -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onPrimary
                        },
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    if (showAsUpToDate) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
                    } else {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
                    }
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Text(
                        text = downloadButtonLabel,
                        fontWeight = FontWeight.Bold,
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // ✅ AFFICHAGE CONDITIONNEL DE LA DATE DE L'ANFR (uniquement FR, base bien téléchargée)
            if (effectiveCountry == fr.geotower.data.db.DatabaseCountry.FR &&
                isLocallyGenerated == false &&
                localAnfrDate.isNotEmpty() &&
                localAnfrDate != txtUnknown
            ) {
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                Text(
                    text = stringResource(R.string.database_weekly_downloaded_from, localAnfrDate),
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = sizing.text(12.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Duree du dernier telechargement (uniquement pour une base bien telechargee et installee, hors sync).
            if (isLocallyGenerated == false && !isSyncing && localDbVersion != txtNoDb && localDbVersion != txtUnknown) {
                DbOperationTimingText(
                    timingKey = DbOperationTimings.MOBILE_DOWNLOAD,
                    running = false,
                    downloaded = true,
                    modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(8.dp)),
                    textAlign = TextAlign.Center,
                )
            }

            // ✅ BOUTON DE SUPPRESSION (Visible uniquement si une base est installée et qu'on ne télécharge pas)
            if (localDbVersion != txtNoDb && localDbVersion != txtUnknown && !isSyncing) {
                Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = sizing.component(50.dp)),
                    shape = RoundedCornerShape(sizing.component(12.dp)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(sizing.component(24.dp)))
                    Spacer(Modifier.width(sizing.spacing(8.dp)))
                    Text(text = stringResource(R.string.database_delete_data), fontWeight = FontWeight.Bold, style = sizing.textStyle(MaterialTheme.typography.labelLarge))
                }
            }
        }
    }

    // ✅ LE POP-UP D'AVERTISSEMENT
    if (showDeleteDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(R.string.database_delete_warning_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.database_delete_warning_desc)) },
            shape = shape,
            containerColor = MaterialTheme.colorScheme.surface,
            dismissButton = {
                DialogDestructiveButton(text = stringResource(R.string.common_yes), onClick = {
                    showDeleteDialog = false

                    // 1. Fermer proprement la connexion à la BDD
                    fr.geotower.data.db.AppDatabase.closeDatabase()

                    // 2. Supprimer la base et ses fichiers temporaires
                    context.deleteDatabase(effectiveCountry.dbFileName)
                    if (effectiveCountry == fr.geotower.data.db.DatabaseCountry.FR) {
                        InstalledDatabaseArtifactIdentity.clearMobile(context)
                    }
                    if (effectiveCountry == fr.geotower.data.db.DatabaseCountryStore.getActive()) {
                        AppConfig.localDatabaseState.value = GeoTowerDatabaseValidator.LocalDatabaseState.MISSING
                    }

                    // 3. Déclencher le rafraîchissement visuel instantanément
                    dbRefreshTrigger++

                })
            },
            confirmButton = {
                DialogNeutralButton(text = stringResource(R.string.common_no), onClick = { showDeleteDialog = false })
            }
        )
    }
}

@Composable
internal fun formatRemoteDatabaseVersionWithServer(
    formattedVersion: String,
    servedHost: String?
): String {
    val serverLabel = when {
        servedHost.equals(fr.geotower.data.api.ApiServer.MIRROR.host, ignoreCase = true) ->
            stringResource(R.string.appstrings_src_server_mirror)
        servedHost.equals(fr.geotower.data.api.ApiServer.PRIMARY.host, ignoreCase = true) ->
            stringResource(R.string.appstrings_src_server_primary)
        else -> null
    }
    return if (serverLabel != null && formattedVersion.isNotBlank()) {
        "$formattedVersion ($serverLabel)"
    } else {
        formattedVersion
    }
}

internal fun formatWeeklySourceDate(raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    return try {
        val dateTimeSeparator = when {
            trimmed.contains('T') -> 'T'
            trimmed.contains(' ') -> ' '
            else -> null
        }
        if (dateTimeSeparator != null) {
            val datePart = trimmed.substringBefore(dateTimeSeparator)
            val timePart = trimmed.substringAfter(dateTimeSeparator).trim()
            val dParts = datePart.split("-")
            val tParts = timePart.split(":")
            if (dParts.size == 3 && dParts[0].length == 4 && tParts.size >= 2 && tParts[0].length >= 2 && tParts[1].length >= 2) {
                val hour = tParts[0].take(2)
                val minute = tParts[1].take(2)
                "${dParts[2]}/${dParts[1]}/${dParts[0]} - $hour:$minute"
            } else {
                trimmed
            }
        } else {
            val dParts = trimmed.split("-")
            when {
                dParts.size == 3 && dParts[0].length == 4 -> "${dParts[2]}/${dParts[1]}/${dParts[0]}"
                trimmed.length == 13 && trimmed[8] == '_' ->
                    "${trimmed.substring(6, 8)}/${trimmed.substring(4, 6)}/${trimmed.substring(0, 4)} - ${trimmed.substring(9, 11)}:${trimmed.substring(11, 13)}"
                trimmed.length == 8 && trimmed.all { it.isDigit() } ->
                    "${trimmed.substring(6, 8)}/${trimmed.substring(4, 6)}/${trimmed.substring(0, 4)}"
                else -> trimmed
            }
        }
    } catch (e: Exception) {
        trimmed
    }
}