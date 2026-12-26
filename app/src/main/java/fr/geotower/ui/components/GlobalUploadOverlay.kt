package fr.geotower.ui.components
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.work.WorkInfo
import androidx.work.WorkManager
import coil.compose.AsyncImage
import fr.geotower.AppGlobalState
import fr.geotower.data.upload.ExternalPhotoUploadHistoryStore
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.data.workers.SignalQuestUploadScheduler
import fr.geotower.data.workers.SignalQuestUploadWorker
import fr.geotower.utils.AppConfig
import fr.geotower.utils.OperatorColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.geotower.R

// Resultat d'un operateur au sein d'un lot d'envoi (mêmes photos vers plusieurs operateurs).
private data class BatchOperatorResult(
    val label: String,
    val colorArgb: Long?,
    val successCount: Int,
    val total: Int,
    val failed: Boolean
) {
    val isFullSuccess: Boolean get() = !failed && total > 0 && successCount >= total
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GlobalUploadOverlay(
    onOpenUploadHistory: () -> Unit = {},
    onOpenUploadQueue: () -> Unit = {},
    suppressProgressPopup: Boolean = false
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE)

    // Thème dynamique
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val useOneUi = AppConfig.useOneUiDesign
    val isDark = (themeMode == 2) || (themeMode == 0 && androidx.compose.foundation.isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val blockShape = if (useOneUi) RoundedCornerShape(24.dp) else RoundedCornerShape(12.dp)

    // Écoute TOUS les envois ayant le tag "sq_upload_global"
    val workInfos by remember {
        WorkManager.getInstance(context).getWorkInfosByTagFlow(SignalQuestUploadScheduler.GLOBAL_TAG)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var isUploadPopupHidden by remember { mutableStateOf(true) }
    var hasInitializedWorkInfos by remember { mutableStateOf(false) }
    var popupWorkId by remember { mutableStateOf<UUID?>(null) }
    var pinnedOperatorKey by remember { mutableStateOf<String?>(null) }
    var showFinishedDialog by remember { mutableStateOf(false) }
    var finishedDialogMessageOverride by remember { mutableStateOf<String?>(null) }
    var finishedDialogHasErrorsOverride by remember { mutableStateOf<Boolean?>(null) }
    var finishedDialogUploadId by remember { mutableStateOf<String?>(null) }
    // Résultats par opérateur pour le récapitulatif de lot (vide = affichage mono-opérateur).
    var batchResults by remember { mutableStateOf<List<BatchOperatorResult>>(emptyList()) }

    // Statistiques du job en cours/terminé (total séparé pour le récapitulatif afin qu'un
    // autre envoi en file d'attente à 0/0 n'écrase pas le total du lot terminé).
    var currentProgress by remember { mutableIntStateOf(0) }
    var totalPhotos by remember { mutableIntStateOf(0) }
    var finishedDialogTotalPhotos by remember { mutableIntStateOf(0) }
    var finalSuccessCount by remember { mutableIntStateOf(0) }
    val lifetimeScore = prefs.getInt("total_lifetime_uploads", 0)

    val finalizedCancelledIds = remember { mutableSetOf<UUID>() }
    // Lots déjà résumés : on n'affiche le récap qu'une fois par lot.
    val finishedBatchIds = remember { mutableSetOf<String>() }

    // Mémoire des états pour détecter les vraies transitions (RUNNING/ENQUEUED → terminé).
    val previousStates = remember { mutableMapOf<UUID, WorkInfo.State>() }

    val activeWork = workInfos.firstOrNull {
        it.state == WorkInfo.State.RUNNING &&
            SignalQuestUploadScheduler.uploadIdFromTags(it.tags)?.let { id ->
                !SignalQuestUploadQueue.isUploadCancelled(context, id)
            } != false
    } ?: workInfos.firstOrNull {
        it.state == WorkInfo.State.ENQUEUED &&
            SignalQuestUploadScheduler.uploadIdFromTags(it.tags)?.let { id ->
                !SignalQuestUploadQueue.isUploadCancelled(context, id)
            } != false
    }
    val isUploading = activeWork != null
    val isPreparingUpload by AppGlobalState.isPreparingUpload
    val preparingUploadOperator by AppGlobalState.preparingUploadOperator
    val lastEnqueuedUploadWorkId by AppGlobalState.lastEnqueuedUploadWorkId

    LaunchedEffect(isPreparingUpload, preparingUploadOperator) {
        if (isPreparingUpload) {
            pinnedOperatorKey = preparingUploadOperator
            isUploadPopupHidden = false
        }
    }

    LaunchedEffect(lastEnqueuedUploadWorkId) {
        if (lastEnqueuedUploadWorkId != null) {
            popupWorkId = lastEnqueuedUploadWorkId
        }
    }

    // Ne jamais retomber sur l'envoi déjà en cours (activeWork) tant qu'on attend
    // l'apparition du nouvel envoi (popupWorkId / pinnedOperatorKey) dans WorkManager.
    val popupWork = popupWorkId?.let { targetId ->
        workInfos.firstOrNull { work ->
            work.id == targetId && !work.state.isFinished &&
                SignalQuestUploadScheduler.uploadIdFromTags(work.tags)?.let { id ->
                    !SignalQuestUploadQueue.isUploadCancelled(context, id)
                } != false
        }
    } ?: if (popupWorkId == null && pinnedOperatorKey == null) activeWork else null

    LaunchedEffect(workInfos, popupWork?.id) {
        val displayedWork = popupWork
        if (displayedWork != null) {
            currentProgress = displayedWork.progress.getInt("current", 0)
            totalPhotos = displayedWork.progress.getInt("total", 0)
        }

        // 1. Détecter les lots qui viennent de se terminer (AVANT de mettre à jour previousStates) :
        //    un lot est terminé quand tous ses works sont finis, qu'au moins un vient de transitionner
        //    depuis un état actif, et qu'il reste au moins un envoi non annulé à résumer.
        val justFinishedBatch = workInfos
            .groupBy { SignalQuestUploadScheduler.batchIdFromTags(it.tags) }
            .entries
            .firstOrNull { (batchId, works) ->
                batchId != null &&
                    batchId !in finishedBatchIds &&
                    works.all { it.state.isFinished } &&
                    works.any { !SignalQuestUploadScheduler.isCancelledWork(it) } &&
                    works.any { w ->
                        val prev = previousStates[w.id]
                        (prev == WorkInfo.State.RUNNING || prev == WorkInfo.State.ENQUEUED) && w.state.isFinished
                    }
            }

        // 2. Réafficher le pop-up uniquement lorsqu'un tout nouveau job apparaît après
        //    l'état initial (si un envoi était déjà en cours à l'ouverture, notamment lors
        //    d'un partage externe vers l'app, on laisse le bandeau discret sans bloquer l'écran).
        var newestWorkId: UUID? = null
        for (work in workInfos) {
            val prevState = previousStates[work.id]
            if (hasInitializedWorkInfos &&
                prevState == null &&
                (work.state == WorkInfo.State.RUNNING || work.state == WorkInfo.State.ENQUEUED)
            ) {
                newestWorkId = work.id
            }
            previousStates[work.id] = work.state
        }
        if (workInfos.isNotEmpty()) {
            hasInitializedWorkInfos = true
        }
        if (newestWorkId != null) {
            if (lastEnqueuedUploadWorkId == null) {
                popupWorkId = newestWorkId
            }
            if (!suppressProgressPopup) {
                isUploadPopupHidden = false
            }
        } else if (
            popupWorkId != null &&
            workInfos.any { it.id == popupWorkId && it.state.isFinished }
        ) {
            popupWorkId = null
            pinnedOperatorKey = null
            AppGlobalState.lastEnqueuedUploadWorkId.value = null
        }

        // 3. Construire et afficher le récapitulatif du lot terminé.
        if (justFinishedBatch != null) {
            val (batchId, works) = justFinishedBatch
            finishedBatchIds.add(batchId!!)

            val results = works
                .filter { !SignalQuestUploadScheduler.isCancelledWork(it) }
                .map { work ->
                    val operatorParam = SignalQuestUploadScheduler.operatorParamFromTags(work.tags)
                    val spec = operatorParam?.let { OperatorColors.specForKey(it) }
                    BatchOperatorResult(
                        label = spec?.label ?: operatorParam.orEmpty(),
                        colorArgb = spec?.colorArgb,
                        successCount = work.outputData.getInt("success_count", 0),
                        total = work.outputData.getInt("total", 0),
                        failed = work.state == WorkInfo.State.FAILED
                    )
                }

            batchResults = results
            finalSuccessCount = results.sumOf { it.successCount }
            finishedDialogTotalPhotos = maxOf(
                results.maxOfOrNull { it.total } ?: 0,
                finalSuccessCount
            )
            finishedDialogMessageOverride = null
            finishedDialogHasErrorsOverride = null
            // Miniature : première photo réussie/en validation du lot (mêmes photos pour tous).
            finishedDialogUploadId = works
                .firstOrNull { !SignalQuestUploadScheduler.isCancelledWork(it) }
                ?.let { SignalQuestUploadScheduler.uploadIdFromTags(it.tags) }

            prefs.edit().putInt("total_lifetime_uploads", lifetimeScore + finalSuccessCount).apply()
            showFinishedDialog = true
        }

        // Envois annulés sans worker actif (annulation pendant l'attente d'un nouvel essai, envois
        // suivants de la file, ou restes d'une session précédente) : on marque l'historique,
        // on purge le cache et les notifications résiduelles. Idempotent avec le nettoyage
        // qu'effectue le worker quand il est annulé en pleine exécution.
        val cancelledWork = workInfos.filter {
            it.state == WorkInfo.State.CANCELLED && finalizedCancelledIds.add(it.id)
        }
        if (cancelledWork.isNotEmpty()) {
            val appContext = context.applicationContext
            withContext(Dispatchers.IO) {
                cancelledWork.forEach { work ->
                    SignalQuestUploadScheduler.uploadIdFromTags(work.tags)?.let { uploadId ->
                        if (SignalQuestUploadQueue.finalizeCancelledUpload(appContext, uploadId) != null) {
                            SignalQuestUploadWorker.cancelUploadNotifications(appContext, uploadId)
                        }
                    }
                }
            }
        }
    }

    val showNotificationUploadResultPopup by AppGlobalState.showUploadResultPopup
    LaunchedEffect(showNotificationUploadResultPopup) {
        if (showNotificationUploadResultPopup) {
            finalSuccessCount = AppGlobalState.uploadResultPopupSuccessCount.intValue
            finishedDialogTotalPhotos = maxOf(
                AppGlobalState.uploadResultPopupTotal.intValue,
                finalSuccessCount
            )
            finishedDialogMessageOverride = AppGlobalState.uploadResultPopupMessage.value
            finishedDialogHasErrorsOverride = AppGlobalState.uploadResultPopupHasErrors.value
            finishedDialogUploadId = AppGlobalState.uploadResultPopupUploadId.value
            // Ouverture depuis une notification = un seul opérateur : pas de liste récap.
            batchResults = emptyList()
            showFinishedDialog = true
            AppGlobalState.showUploadResultPopup.value = false
        }
    }

    // 1. POP-UP D'ENVOI EN COURS (affiché dès la préparation pour éviter toute latence après le clic sur Valider)
    val displayedPopupWork = popupWork
    val hasPinnedPendingUpload = isPreparingUpload || (pinnedOperatorKey != null && displayedPopupWork == null)
    if ((displayedPopupWork != null || hasPinnedPendingUpload) && !isUploadPopupHidden && !suppressProgressPopup) {
        Dialog(
            onDismissRequest = {
                isUploadPopupHidden = true
                popupWorkId = null
                pinnedOperatorKey = null
            },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            val operatorSpec = when {
                pinnedOperatorKey != null && hasPinnedPendingUpload ->
                    OperatorColors.keyFor(pinnedOperatorKey!!)?.let { OperatorColors.specForKey(it) }
                displayedPopupWork != null ->
                    displayedPopupWork.tags
                        .let { SignalQuestUploadScheduler.operatorParamFromTags(it) }
                        ?.let { OperatorColors.specForKey(it) }
                else ->
                    (preparingUploadOperator ?: pinnedOperatorKey)?.let { key ->
                        OperatorColors.keyFor(key)?.let { OperatorColors.specForKey(it) }
                    }
            }
            val isQueuedBehindOther = !hasPinnedPendingUpload &&
                displayedPopupWork != null &&
                displayedPopupWork.state != WorkInfo.State.RUNNING &&
                workInfos.any { it.state == WorkInfo.State.RUNNING && it.id != displayedPopupWork.id }

            LiquidGlassSurface(
                shape = blockShape,
                fallbackColor = sheetBgColor,
                fallbackShadowElevation = 8.dp,
                glassContentColor = MaterialTheme.colorScheme.onSurface,
                glassShadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp))
            ) {
                Column(modifier = Modifier.padding(sizing.spacing(24.dp)).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(sizing.spacing(20.dp))) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(sizing.spacing(4.dp))) {
                        Text(stringResource(R.string.appstrings_uploading_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                        operatorSpec?.let { spec ->
                            Text(
                                text = stringResource(R.string.upload_target_operator, spec.label),
                                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                                fontWeight = FontWeight.SemiBold,
                                color = Color(spec.colorArgb),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    CircularWavyProgressIndicator(
                        modifier = Modifier.size(sizing.component(56.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )

                    val textProgress = when {
                        hasPinnedPendingUpload -> stringResource(R.string.appstrings_upload_preparing)
                        isQueuedBehindOther -> stringResource(R.string.upload_queue_status_waiting)
                        displayedPopupWork != null && totalPhotos > 0 ->
                            pluralStringResource(R.plurals.upload_progress, totalPhotos, currentProgress, totalPhotos)
                        else -> stringResource(R.string.appstrings_upload_preparing)
                    }
                    Text(textProgress, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
                    ) {
                        OutlinedButton(
                            onClick = {
                                isUploadPopupHidden = true
                                popupWorkId = null
                                pinnedOperatorKey = null
                                onOpenUploadQueue()
                            },
                            enabled = displayedPopupWork != null || isUploading,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.upload_queue_title), fontWeight = FontWeight.Bold)
                        }
                        if (displayedPopupWork != null && !hasPinnedPendingUpload) {
                            OutlinedButton(
                                onClick = {
                                    val activeList = workInfos.filter { !it.state.isFinished }
                                    SignalQuestUploadScheduler.cancelSingle(context, displayedPopupWork, activeList)
                                    isUploadPopupHidden = true
                                    popupWorkId = null
                                    pinnedOperatorKey = null
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(stringResource(R.string.appstrings_upload_cancel), fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                isUploadPopupHidden = true
                                popupWorkId = null
                                pinnedOperatorKey = null
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(stringResource(R.string.appstrings_hide), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // 2. POP-UP DE FIN (RÉCAPITULATIF DU LOT)
    if (showFinishedDialog) {
        val isMultiOperator = batchResults.size > 1
        val hasErrors = finishedDialogHasErrorsOverride
            ?: if (batchResults.isNotEmpty()) batchResults.any { !it.isFullSuccess }
               else (finishedDialogTotalPhotos > 0 && finalSuccessCount < finishedDialogTotalPhotos)
        val finalIcon = if (hasErrors) Icons.Default.Warning else Icons.Default.CheckCircle
        val iconColor = if (hasErrors) MaterialTheme.colorScheme.error else Color(0xFF4CAF50)

        // Miniature d'une des photos envoyées (persistée dans l'historique d'upload), affichée à
        // la place de la coche verte avec un badge « +N » pour les autres photos du lot. Si aucune
        // miniature n'est trouvable (aucun succès, historique effacé...), on garde les icônes.
        var successThumbnailPath by remember(finishedDialogUploadId) { mutableStateOf<String?>(null) }
        LaunchedEffect(finishedDialogUploadId) {
            val uploadId = finishedDialogUploadId
            if (uploadId == null) return@LaunchedEffect
            val appContext = context.applicationContext
            successThumbnailPath = withContext(Dispatchers.IO) {
                ExternalPhotoUploadHistoryStore.read(appContext)
                    .asSequence()
                    .filter { it.uploadId == uploadId }
                    .filter {
                        it.status == ExternalPhotoUploadHistoryStore.STATUS_SUCCESS ||
                            it.status == ExternalPhotoUploadHistoryStore.STATUS_AWAITING_VALIDATION
                    }
                    .mapNotNull { it.thumbnailPath }
                    .firstOrNull { File(it).isFile }
            }
        }

        Dialog(
            onDismissRequest = { /* L'utilisateur doit cliquer sur le bouton */ },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            LiquidGlassSurface(
                shape = blockShape,
                fallbackColor = sheetBgColor,
                fallbackShadowElevation = 8.dp,
                glassContentColor = MaterialTheme.colorScheme.onSurface,
                glassShadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp))
            ) {
                Column(modifier = Modifier.padding(sizing.spacing(24.dp)).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp))) {
                    val thumbnailPath = successThumbnailPath
                    if (thumbnailPath != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = File(thumbnailPath),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(sizing.component(72.dp))
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            if (finishedDialogTotalPhotos > 1) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                                ) {
                                    Text(
                                        text = "+${finishedDialogTotalPhotos - 1}",
                                        style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = sizing.spacing(8.dp), vertical = sizing.spacing(6.dp))
                                    )
                                }
                            }
                        }
                    } else {
                        Icon(finalIcon, contentDescription = null, tint = iconColor, modifier = Modifier.size(sizing.component(64.dp)))
                    }

                    Text(stringResource(R.string.appstrings_upload_finished_title), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                    if (isMultiOperator) {
                        // Un envoi vers plusieurs opérateurs : détail par opérateur.
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                        ) {
                            batchResults.forEach { result ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    result.colorArgb?.let { argb ->
                                        Box(
                                            modifier = Modifier
                                                .size(sizing.component(10.dp))
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                        )
                                        Spacer(modifier = Modifier.width(sizing.spacing(10.dp)))
                                    }
                                    Text(
                                        text = result.label,
                                        style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${result.successCount}/${result.total}",
                                        style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                                    Icon(
                                        imageVector = if (result.isFullSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (result.isFullSuccess) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(sizing.component(18.dp))
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = finishedDialogMessageOverride ?: pluralStringResource(
                                R.plurals.upload_result,
                                finishedDialogTotalPhotos,
                                finalSuccessCount,
                                finishedDialogTotalPhotos
                            ),
                            style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (hasErrors) {
                        Text(
                            text = stringResource(R.string.appstrings_upload_error_warning),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = pluralStringResource(
                            R.plurals.upload_lifetime_score,
                            lifetimeScore + finalSuccessCount,
                            lifetimeScore + finalSuccessCount
                        ),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))

                    OutlinedButton(
                        onClick = {
                            showFinishedDialog = false
                            onOpenUploadHistory()
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.appstrings_upload_history_title), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { showFinishedDialog = false },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(stringResource(R.string.appstrings_db_download_termine), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
