package fr.geotower.ui.screens.upload
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import coil.compose.AsyncImage
import fr.geotower.R
import fr.geotower.data.upload.SignalQuestUploadFileStatus
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.data.upload.share.PhotoShareRelayClient
import fr.geotower.data.workers.SignalQuestUploadScheduler
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.geoTowerBottomContentPadding
import fr.geotower.ui.components.geoTowerLazyListFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.OperatorColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class UploadQueueItem(
    val workInfo: WorkInfo,
    val uploadId: String?,
    val siteId: String?,
    val address: String?,
    val operatorLabel: String,
    val operatorColorArgb: Long?,
    val finishedCount: Int,
    val totalCount: Int,
    val thumbnailPath: String?,
    val isRunning: Boolean,
    val isCancelling: Boolean
)

@Composable
fun UploadQueueScreen(
    onNavigateBack: () -> Unit,
    onOpenUploadHistory: () -> Unit,
    onOpenSharePage: (() -> Unit)? = null,
    allowSplitPane: Boolean = true
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val useOneUi = AppConfig.useOneUiDesign
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.background
    val cardColor = if (isDark && isOledMode) Color(0xFF141414) else MaterialTheme.colorScheme.surfaceContainerLow
    val cardShape = if (useOneUi) RoundedCornerShape(22.dp) else RoundedCornerShape(14.dp)

    val safeClick = rememberSafeClick()
    val listState = rememberLazyListState()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val isSplitPane = allowSplitPane && adaptiveInfo.supportsSplitPane
    var showCancelAllDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showSharePane by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val pendingInvite by PhotoShareRelayClient.pendingInvite.collectAsStateWithLifecycle()

    LaunchedEffect(pendingInvite, isSplitPane) {
        if (!pendingInvite.isNullOrBlank() && !isSplitPane) {
            showShareDialog = true
        }
    }

    val workInfos by remember(appContext) {
        WorkManager.getInstance(appContext).getWorkInfosByTagFlow(SignalQuestUploadScheduler.GLOBAL_TAG)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val activeWorks = remember(workInfos) {
        workInfos.filter { !it.state.isFinished }
    }

    var queueItems by remember { mutableStateOf<List<UploadQueueItem>>(emptyList()) }

    LaunchedEffect(activeWorks, refreshTick) {
        val loaded = withContext(Dispatchers.IO) {
            activeWorks.mapNotNull { work ->
                val uploadId = SignalQuestUploadScheduler.uploadIdFromTags(work.tags)
                val isMarkedCancelled = uploadId != null &&
                    SignalQuestUploadQueue.isUploadCancelled(appContext, uploadId)
                val isRunning = work.state == WorkInfo.State.RUNNING

                // Les envois en attente déjà marqués annulés disparaissent immédiatement de la liste.
                if (isMarkedCancelled && !isRunning) return@mapNotNull null

                val manifest = uploadId?.let {
                    runCatching { SignalQuestUploadQueue.loadManifest(appContext, it) }.getOrNull()
                }
                val operatorParam = manifest?.operator
                    ?: SignalQuestUploadScheduler.operatorParamFromTags(work.tags)
                val spec = operatorParam?.let { OperatorColors.specForKey(it) }

                val total = manifest?.files?.size
                    ?: work.progress.getInt("total", 0)
                val manifestFinished = manifest?.files?.count {
                    SignalQuestUploadFileStatus.countsAsFinished(it.status)
                } ?: 0
                val progressFinished = work.progress.getInt("current", 0)
                val finished = maxOf(manifestFinished, progressFinished)

                val thumbPath = if (uploadId != null && manifest != null) {
                    val ordered = SignalQuestUploadQueue.filesInUploadOrder(manifest.files)
                    val candidate = ordered.firstOrNull { SignalQuestUploadFileStatus.shouldUpload(it.status) }
                        ?: ordered.firstOrNull()
                    candidate?.let {
                        SignalQuestUploadQueue.sourceFile(appContext, uploadId, it)
                            .takeIf(File::isFile)
                            ?.absolutePath
                    }
                } else {
                    null
                }

                UploadQueueItem(
                    workInfo = work,
                    uploadId = uploadId,
                    siteId = manifest?.siteId,
                    address = manifest?.address,
                    operatorLabel = spec?.label ?: operatorParam.orEmpty(),
                    operatorColorArgb = spec?.colorArgb,
                    finishedCount = finished,
                    totalCount = total,
                    thumbnailPath = thumbPath,
                    isRunning = isRunning,
                    isCancelling = isMarkedCancelled
                )
            }.sortedByDescending { it.isRunning }
        }
        queueItems = loaded
    }

    BackHandler {
        safeClick("upload_queue_back") {
            onNavigateBack()
        }
    }

    val queueScaffold: @Composable (Modifier) -> Unit = { scaffoldModifier ->
    Scaffold(
        modifier = scaffoldModifier,
        containerColor = bgColor,
        topBar = {
            GeoTowerBackTopBar(
                title = stringResource(R.string.upload_queue_title),
                onBack = {
                    safeClick("upload_queue_back") {
                        onNavigateBack()
                    }
                },
                actions = {
                    if (!isSplitPane || !showSharePane) {
                        IconButton(
                            onClick = {
                                if (isSplitPane) {
                                    showSharePane = true
                                } else if (onOpenSharePage != null) {
                                    onOpenSharePage()
                                } else {
                                    showShareDialog = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = stringResource(R.string.photo_share_title),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (queueItems.size > 1) {
                        IconButton(
                            onClick = { showCancelAllDialog = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = stringResource(R.string.upload_queue_cancel_all),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        val navBottomPadding = geoTowerBottomContentPadding()
        val activeUploadIds = remember(queueItems) {
            queueItems.mapNotNull { it.uploadId }.distinct()
        }

        val queueContent: @Composable (Modifier) -> Unit = { contentModifier ->
            if (queueItems.isEmpty()) {
                Box(
                    modifier = contentModifier
                        .fillMaxSize()
                        .padding(bottom = navBottomPadding)
                        .padding(sizing.spacing(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(sizing.component(68.dp))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(sizing.component(34.dp))
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.upload_queue_empty_title),
                            style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.upload_queue_empty_desc),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                        OutlinedButton(
                            onClick = {
                                safeClick("upload_queue_open_history") {
                                    onOpenUploadHistory()
                                }
                            },
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.upload_queue_open_history),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = contentModifier
                        .fillMaxSize()
                        .geoTowerLazyListFadingEdge(listState)
                        .pageScrollbar("upload_queue", listState),
                    contentPadding = PaddingValues(
                        start = sizing.spacing(16.dp),
                        end = sizing.spacing(16.dp),
                        top = sizing.spacing(12.dp),
                        bottom = sizing.spacing(24.dp) + navBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
                ) {
                    items(queueItems, key = { it.workInfo.id.toString() }) { item ->
                        UploadQueueCard(
                            item = item,
                            cardShape = cardShape,
                            cardColor = cardColor,
                            onCancel = {
                                SignalQuestUploadScheduler.cancelSingle(
                                    context = appContext,
                                    workInfo = item.workInfo,
                                    activeWorks = activeWorks
                                )
                                refreshTick++
                            },
                            modifier = Modifier.animateItem(
                                fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            )
                        )
                    }

                    if (queueItems.size > 1) {
                        item(key = "cancel_all_footer") {
                            Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                            OutlinedButton(
                                onClick = { showCancelAllDialog = true },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(sizing.component(18.dp))
                                )
                                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                                Text(
                                    text = stringResource(R.string.upload_queue_cancel_all),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        queueContent(Modifier.padding(top = padding.calculateTopPadding()))
    }
    }

    if (isSplitPane && showSharePane) {
        val activeUploadIds = remember(queueItems) {
            queueItems.mapNotNull { it.uploadId }.distinct()
        }
        Row(modifier = Modifier.fillMaxSize()) {
            queueScaffold(Modifier.weight(1f).fillMaxSize())
            VerticalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                PhotoShareScreen(
                    activeUploadIds = activeUploadIds,
                    onNavigateBack = { showSharePane = false }
                )
            }
        }
    } else {
        queueScaffold(Modifier.fillMaxSize())
    }

    if (showShareDialog && !isSplitPane) {
        val activeUploadIds = remember(queueItems) {
            queueItems.mapNotNull { it.uploadId }.distinct()
        }
        PhotoShareDialog(
            activeUploadIds = activeUploadIds,
            onDismiss = { showShareDialog = false }
        )
    }

    if (showCancelAllDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showCancelAllDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.upload_queue_cancel_all_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.upload_queue_cancel_all_desc))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelAllDialog = false
                        val pendingUploadIds = activeWorks.mapNotNull {
                            SignalQuestUploadScheduler.uploadIdFromTags(it.tags)
                        }
                        SignalQuestUploadScheduler.cancelAll(appContext)
                        pendingUploadIds.forEach { uploadId ->
                            fr.geotower.data.upload.ExternalPhotoUploadHistoryStore
                                .markPendingEntriesCancelledForUpload(appContext, uploadId)
                        }
                        refreshTick++
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.upload_queue_cancel_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelAllDialog = false }) {
                    Text(stringResource(R.string.appstrings_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UploadQueueCard(
    item: UploadQueueItem,
    cardShape: RoundedCornerShape,
    cardColor: Color,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val operatorColor = item.operatorColorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(14.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
            ) {
                if (item.thumbnailPath != null) {
                    AsyncImage(
                        model = File(item.thumbnailPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(sizing.component(56.dp))
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(sizing.component(56.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(operatorColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.isRunning) Icons.Default.CloudUpload else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = operatorColor,
                            modifier = Modifier.size(sizing.component(26.dp))
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(3.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .size(sizing.component(9.dp))
                                .clip(CircleShape)
                                .background(operatorColor)
                        )
                        Text(
                            text = item.operatorLabel.ifBlank { stringResource(R.string.appstrings_uploading_title) },
                            style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val locationLabel = item.address?.takeIf { it.isNotBlank() }
                        ?: item.siteId?.takeIf { it.isNotBlank() }
                    if (locationLabel != null) {
                        Text(
                            text = locationLabel,
                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val statusText = when {
                        item.isCancelling -> stringResource(R.string.upload_queue_status_cancelling)
                        item.isRunning && item.totalCount > 0 ->
                            pluralStringResource(
                                R.plurals.upload_progress,
                                item.totalCount,
                                item.finishedCount,
                                item.totalCount
                            )
                        item.isRunning -> stringResource(R.string.upload_queue_status_running)
                        item.totalCount > 0 ->
                            "${stringResource(R.string.upload_queue_status_waiting)} · " +
                                pluralStringResource(
                                    R.plurals.upload_queue_item_photos,
                                    item.totalCount,
                                    item.totalCount
                                )
                        else -> stringResource(R.string.upload_queue_status_waiting)
                    }

                    Text(
                        text = statusText,
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = if (item.isCancelling) {
                            MaterialTheme.colorScheme.error
                        } else if (item.isRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (item.isRunning || item.isCancelling) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.isCancelling) {
                    Box(
                        modifier = Modifier.size(sizing.component(40.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularWavyProgressIndicator(
                            modifier = Modifier.size(sizing.component(22.dp)),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.upload_queue_cancel_one),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (item.isRunning && !item.isCancelling) {
                if (item.totalCount > 0) {
                    val animatedProgress by animateFloatAsState(
                        targetValue = (item.finishedCount.toFloat() / item.totalCount.toFloat()).coerceIn(0f, 1f),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "uploadQueueProgress"
                    )
                    LinearWavyProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = operatorColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                } else {
                    LinearWavyProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = operatorColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        }
    }
}
