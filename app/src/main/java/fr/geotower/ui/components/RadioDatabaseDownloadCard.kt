package fr.geotower.ui.components
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.R
import fr.geotower.data.api.RadioDatabaseDownloader
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DatabaseVersionPolicy
import fr.geotower.data.db.DbOperationTimings
import fr.geotower.data.db.LocalDbProvenance
import fr.geotower.data.db.RadioDatabaseValidator
import fr.geotower.data.workers.RadioDatabaseDownloadWorker
import fr.geotower.data.workers.OperationPauseStore
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RadioDatabaseDownloadCard(
    useOneUi: Boolean,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    onSafeClick: SafeClick? = null,
    refreshState: DatabaseRefreshState? = null,
    disableDownloadAction: Boolean = false
) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val workManager = remember { androidx.work.WorkManager.getInstance(context) }
    val safeClick = onSafeClick ?: rememberSafeClick()
    val featureFlags by RemoteFeatureFlags.config
    val workInfos by workManager.getWorkInfosByTagFlow(RadioDatabaseDownloadWorker.WORK_TAG).collectAsStateWithLifecycle(initialValue = emptyList())
    val currentWork = workInfos.firstOrNull { workInfo ->
        workInfo.state == androidx.work.WorkInfo.State.RUNNING ||
            workInfo.state == androidx.work.WorkInfo.State.ENQUEUED ||
            workInfo.state == androidx.work.WorkInfo.State.BLOCKED
    }

    val isSyncing = currentWork != null
    var pauseStateVersion by remember { mutableIntStateOf(0) }
    val isPaused = remember(currentWork?.id, pauseStateVersion) {
        OperationPauseStore.isPaused(context, OperationPauseStore.RADIO_DB_DOWNLOAD)
    }
    val downloadProgress = currentWork?.progress?.getInt(RadioDatabaseDownloadWorker.KEY_PROGRESS, 0)?.div(100f) ?: 0f

    // Génération locale en cours (packs radio) : la base n'est installée qu'à la fin du build, on
    // annonce donc « génération en cours » au lieu de « aucune base installée ».
    val isGeneratingRadio = rememberLocalDbBuildStatus().radioRunning

    val txtSearching = stringResource(R.string.database_searching)
    val txtUnknown = stringResource(R.string.database_unknown)
    val txtNoDb = stringResource(R.string.database_not_installed)
    val txtGenerating = stringResource(R.string.appstrings_db_generation_in_progress)
    val txtInvalidDb = stringResource(R.string.database_invalid_local)
    val txtLatestDb = stringResource(R.string.database_latest_available)
    val txtDownloadedDb = stringResource(R.string.database_currently_downloaded)
    val canStartDownload =
        featureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.RADIO)

    var dbSizeMb by remember { mutableDoubleStateOf(-1.0) }
    var localVersion by remember { mutableStateOf(txtSearching) }
    var localVersionRaw by remember { mutableStateOf<String?>(null) }
    var remoteVersion by remember { mutableStateOf(txtSearching) }
    var remoteVersionRaw by remember { mutableStateOf<String?>(null) }
    var remoteVersionHost by remember { mutableStateOf<String?>(null) }
    var localAnfrDate by remember { mutableStateOf("") }
    var localRowCount by remember { mutableStateOf<Int?>(null) }
    var localVersionHost by remember { mutableStateOf<String?>(null) }
    // Provenance : la base radio installée a-t-elle été GÉNÉRÉE sur l'appareil plutôt que téléchargée ?
    // Tri-état : null = pas encore vérifié (ligne « actuellement téléchargée » masquée), true = générée, false = téléchargée.
    var isLocallyGenerated by remember { mutableStateOf<Boolean?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    // Actualisation de toute la section « Base de données » : clé partagée par les quatre cartes.
    val sectionRefreshKey = refreshState?.refreshKey ?: 0
    DatabaseRefreshMembership(refreshState, DatabaseRefreshIds.RADIO)

    LaunchedEffect(isSyncing, refreshTrigger, sectionRefreshKey, txtSearching, txtUnknown, txtNoDb, txtInvalidDb, featureFlags) {
        withContext(Dispatchers.IO) {
            val dbPath = context.getDatabasePath(RadioDatabaseValidator.DB_NAME)
            var nextLocalVersion = txtNoDb
            var nextLocalVersionRaw: String? = null
            var nextLocalAnfrDate = ""
            var nextRowCount: Int? = null

            if (dbPath.exists()) {
                val metadata = runCatching { readRadioMetadata(dbPath) }.getOrNull()
                if (metadata != null) {
                    nextLocalVersionRaw = metadata.version
                    nextLocalVersion = formatRadioVersion(metadata.version) ?: txtUnknown
                    nextLocalAnfrDate = formatRadioDate(metadata.dateMajAnfr).orEmpty()
                    nextRowCount = metadata.rowCount
                } else {
                    nextLocalVersion = txtInvalidDb
                }
            }

            localVersion = nextLocalVersion
            localVersionRaw = nextLocalVersionRaw
            localAnfrDate = nextLocalAnfrDate
            localRowCount = nextRowCount
            // Provenance déterminée AVANT le réseau : la ligne « actuellement téléchargée » ne s'affiche
            // qu'après cette vérification (sinon une base radio générée y clignote quelques secondes).
            isLocallyGenerated = LocalDbProvenance.readRadio(context).locallyBuilt
            localVersionHost = if (isLocallyGenerated == true || nextLocalVersionRaw == null) {
                null
            } else {
                fr.geotower.data.db.InstalledDatabaseArtifactIdentity.readInstalledRadioHost(context, dbPath)
            }

            remoteVersion = try {
                val served = RadioDatabaseDownloader.getLatestDatabaseInfo()
                val remote = served?.value?.version
                remoteVersionRaw = remote
                remoteVersionHost = if (remote != null) served.host else null
                formatRadioVersion(remote) ?: txtUnknown
            } catch (e: Exception) {
                remoteVersionRaw = null
                remoteVersionHost = null
                txtUnknown
            }

            dbSizeMb = try {
                RadioDatabaseDownloader.getDatabaseSize()
            } catch (e: Exception) {
                -1.0
            }
        }
        refreshState?.reportRefreshed(DatabaseRefreshIds.RADIO, sectionRefreshKey)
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

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.width(iconColumnWidth), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.WifiTethering,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(sizing.component(24.dp))
                    )
                }
                Spacer(modifier = Modifier.width(textStartPadding))
                Text(
                    text = stringResource(
                        R.string.title_with_country,
                        stringResource(R.string.appstrings_radio_data_title),
                        stringResource(R.string.country_name_france)
                    ),
                    fontWeight = FontWeight.Bold,
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    textAlign = TextAlign.Start
                )
            }

            RadioInfoRow(
                icon = { Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(sizing.component(18.dp))) },
                label = txtLatestDb,
                value = formatRemoteDatabaseVersionWithServer(remoteVersion, remoteVersionHost),
                iconColumnWidth = iconColumnWidth,
                textStartPadding = textStartPadding
            )
            // Ligne « actuellement téléchargée » : affichée UNIQUEMENT après vérification de provenance (== false),
            // masquée si la base radio a été générée sur l'appareil (== true) ou pas encore vérifiée (null).
            if (isLocallyGenerated == false) {
                RadioInfoRow(
                    icon = { Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(sizing.component(18.dp))) },
                    label = txtDownloadedDb,
                    value = if (isGeneratingRadio && localVersion == txtNoDb) {
                        txtGenerating
                    } else if (localVersion == txtNoDb || localVersion == txtInvalidDb || localVersion == txtUnknown || localVersion == txtSearching) {
                        localVersion
                    } else {
                        formatRemoteDatabaseVersionWithServer(localVersion, localVersionHost)
                    },
                    iconColumnWidth = iconColumnWidth,
                    textStartPadding = textStartPadding
                )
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

            localRowCount?.takeIf { it > 0 }?.let { count ->
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                Text(
                    text = stringResource(R.string.radio_database_site_count, "%,d".format(count)),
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
                    Text(
                        text = stringResource(R.string.database_download_progress, (downloadProgress * 100).toInt()),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    // Chrono live du temps de telechargement en cours.
                    DbOperationTimingText(
                        timingKey = DbOperationTimings.RADIO_DOWNLOAD,
                        running = true,
                        downloaded = true,
                        modifier = Modifier.padding(top = sizing.spacing(4.dp)),
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
                    OperationPauseButton(
                        paused = isPaused,
                        onClick = {
                            safeClick("radio_database_toggle_pause") {
                                OperationPauseStore.setPaused(
                                    context,
                                    OperationPauseStore.RADIO_DB_DOWNLOAD,
                                    paused = !isPaused,
                                )
                                pauseStateVersion++
                            }
                        },
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                    OutlinedButton(
                        onClick = {
                            safeClick("radio_database_cancel_download") {
                                OperationPauseStore.clear(context, OperationPauseStore.RADIO_DB_DOWNLOAD)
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
                val isUpToDate = DatabaseVersionPolicy.isLocalCurrentOrNewer(remoteVersionRaw, localVersionRaw)
                val isSearching = localVersion == txtSearching || remoteVersion == txtSearching
                // Comme la carte mobile : la version distante reste lisible quand la génération
                // locale est imposée, le téléchargement non — le bouton doit le refuser lui-même.
                val canDownload = remoteVersionRaw != null &&
                    canStartDownload &&
                    featureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.RADIO, remoteVersionRaw) &&
                    !fr.geotower.utils.AppConfig.dbForcedLocal()
                // Base radio générée sur l'appareil : jamais « à jour » vis-à-vis de l'en ligne, on propose de la remplacer.
                // Provenance non encore vérifiée (null) → comportement « téléchargée » (bouton de toute façon en attente).
                val locallyGenerated = isLocallyGenerated == true
                val showAsUpToDate = isUpToDate && !locallyGenerated
                val radioButtonLabel = when {
                    locallyGenerated -> stringResource(R.string.database_replace_generated_radio_with_online)
                    showAsUpToDate -> stringResource(R.string.database_up_to_date)
                    else -> stringResource(R.string.database_download_radios)
                }

                if (fr.geotower.utils.AppConfig.dbForcedLocal()) {
                    Text(
                        text = stringResource(R.string.local_mode_download_disabled),
                        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (!featureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.RADIO, remoteVersionRaw)) {
                    Text(
                        text = stringResource(R.string.database_download_disabled_by_server),
                        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp)),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    onClick = {
                        safeClick("radio_database_start_download") {
                            if (RemoteFeatureFlags.isDatabaseDownloadAllowed(RemoteFeatureFlags.DatabaseTarget.RADIO, remoteVersionRaw)) {
                                OperationPauseStore.clear(context, OperationPauseStore.RADIO_DB_DOWNLOAD)
                                pauseStateVersion++
                                RadioDatabaseDownloadWorker.enqueue(workManager)
                            }
                        }
                    },
                    enabled = !disableDownloadAction && canDownload &&
                        !showAsUpToDate && !isSearching && !isGeneratingRadio,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = sizing.component(56.dp)),
                    shape = RoundedCornerShape(sizing.component(12.dp)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showAsUpToDate) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        contentColor = if (showAsUpToDate) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onPrimary,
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
                        text = radioButtonLabel,
                        fontWeight = FontWeight.Bold,
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (isLocallyGenerated == false && localAnfrDate.isNotEmpty() && localAnfrDate != txtUnknown) {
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

            // Duree du dernier telechargement de la base radio (uniquement pour une base bien telechargee et installee, hors sync).
            if (isLocallyGenerated == false && !isSyncing && localVersion != txtNoDb && localVersion != txtUnknown && localVersion != txtInvalidDb) {
                DbOperationTimingText(
                    timingKey = DbOperationTimings.RADIO_DOWNLOAD,
                    running = false,
                    downloaded = true,
                    modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(8.dp)),
                    textAlign = TextAlign.Center,
                )
            }

            if (localVersion != txtNoDb && localVersion != txtUnknown && localVersion != txtInvalidDb && !isSyncing) {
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
                    deleteRadioDatabase(context)
                    refreshTrigger++
                })
            },
            confirmButton = {
                DialogNeutralButton(text = stringResource(R.string.common_no), onClick = { showDeleteDialog = false })
            }
        )
    }
}

@Composable
private fun RadioInfoRow(
    icon: @Composable () -> Unit,
    label: String,
    value: String,
    iconColumnWidth: androidx.compose.ui.unit.Dp,
    textStartPadding: androidx.compose.ui.unit.Dp
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(8.dp))
    ) {
        Box(
            modifier = Modifier.width(iconColumnWidth).padding(top = sizing.spacing(2.dp)),
            contentAlignment = Alignment.TopCenter
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(textStartPadding))
        Column {
            Text(text = label, fontWeight = FontWeight.SemiBold, fontSize = sizing.text(14.sp), color = MaterialTheme.colorScheme.onSurface)
            Text(text = value, fontWeight = FontWeight.Bold, fontSize = sizing.text(13.sp), color = MaterialTheme.colorScheme.primary)
        }
    }
}

private data class RadioMetadata(
    val version: String,
    val dateMajAnfr: String?,
    val rowCount: Int?
)

private fun readRadioMetadata(dbPath: File): RadioMetadata? {
    val db = SQLiteDatabase.openDatabase(dbPath.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
    return db.use {
        val cursor = it.rawQuery("SELECT version, date_maj_anfr, row_count FROM metadata LIMIT 1", null)
        cursor.use { c ->
            if (!c.moveToFirst()) {
                null
            } else {
                RadioMetadata(
                    version = c.getString(0),
                    dateMajAnfr = if (c.isNull(1)) null else c.getString(1),
                    rowCount = if (c.isNull(2)) null else c.getInt(2)
                )
            }
        }
    }
}

private fun formatRadioVersion(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val match = Regex("""(20\d{2})\D?(\d{2})\D?(\d{2})(?:\D?(\d{2})\D?(\d{2}))?""")
        .find(raw)
        ?: return raw
    val date = "${match.groupValues[3]}/${match.groupValues[2]}/${match.groupValues[1]}"
    val hour = match.groupValues.getOrNull(4).orEmpty()
    val minute = match.groupValues.getOrNull(5).orEmpty()
    return if (hour.isNotBlank() && minute.isNotBlank()) "$date - $hour:$minute" else date
}

private fun formatRadioDate(raw: String?): String? {
    return formatWeeklySourceDate(raw).takeIf { it.isNotEmpty() }
}

private fun deleteRadioDatabase(context: Context) {
    val dbFile = context.getDatabasePath(RadioDatabaseValidator.DB_NAME)
    context.deleteDatabase(RadioDatabaseValidator.DB_NAME)
    fr.geotower.data.db.InstalledDatabaseArtifactIdentity.clearRadio(context)
    listOf(
        File(dbFile.path + "-wal"),
        File(dbFile.path + "-shm"),
        File(dbFile.path + ".download"),
        File(dbFile.path + ".backup")
    ).forEach { file ->
        if (file.exists()) file.delete()
    }
}