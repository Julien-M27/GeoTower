package fr.geotower.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import fr.geotower.R
import fr.geotower.data.upload.SignalQuestUploadQueue
import fr.geotower.data.workers.SignalQuestUploadScheduler
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.OperatorColors

val LocalGeoTowerUploadBannerBottom = compositionLocalOf { 0.dp }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UploadQueueBanner(
    workInfos: List<WorkInfo>,
    topInset: Dp,
    startPadding: Dp = 0.dp,
    endPadding: Dp = 0.dp,
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBottomOffsetChanged: (Dp) -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val useOneUi = AppConfig.useOneUiDesign
    val safeClick = rememberSafeClick()

    val activeWorks = workInfos.filter { work ->
        !work.state.isFinished && run {
            val uploadId = SignalQuestUploadScheduler.uploadIdFromTags(work.tags)
            // Keep a RUNNING work visible briefly while it winds down, hide already-cancelled ENQUEUED works.
            uploadId == null ||
                work.state == WorkInfo.State.RUNNING ||
                !SignalQuestUploadQueue.isUploadCancelled(context, uploadId)
        }
    }

    val runningWork = activeWorks.firstOrNull { it.state == WorkInfo.State.RUNNING }
    val activeCount = activeWorks.size
    val shouldShow = visible && activeCount > 0

    LaunchedEffect(shouldShow) {
        if (!shouldShow) {
            onBottomOffsetChanged(0.dp)
        }
    }

    AnimatedVisibility(
        visible = shouldShow,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        val current = runningWork?.progress?.getInt("current", 0) ?: 0
        val total = runningWork?.progress?.getInt("total", 0) ?: 0
        val operatorLabel = runningWork?.tags
            ?.let { SignalQuestUploadScheduler.operatorParamFromTags(it) }
            ?.let { OperatorColors.specForKey(it)?.label ?: it }

        val titleText = when {
            runningWork != null && activeCount > 1 ->
                stringResource(R.string.upload_queue_banner_sending_multi, activeCount)
            runningWork != null && total > 0 ->
                stringResource(R.string.upload_queue_banner_sending, current, total)
            runningWork != null ->
                stringResource(R.string.appstrings_upload_preparing)
            else ->
                pluralStringResource(R.plurals.upload_queue_banner_waiting, activeCount, activeCount)
        }

        val subtitleText = when {
            !operatorLabel.isNullOrBlank() && activeCount > 1 ->
                stringResource(R.string.upload_queue_banner_subtitle_with_operator, operatorLabel)
            !operatorLabel.isNullOrBlank() ->
                stringResource(R.string.upload_target_operator, operatorLabel)
            else ->
                stringResource(R.string.upload_queue_banner_view)
        }

        val verticalMargin = sizing.spacing(6.dp)
        LiquidGlassSurface(
            fallbackColor = MaterialTheme.colorScheme.primaryContainer,
            fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            fallbackTonalElevation = 4.dp,
            fallbackShadowElevation = 6.dp,
            glassContentColor = MaterialTheme.colorScheme.onSurface,
            glassShadowElevation = 8.dp,
            useLiveBackdrop = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topInset, start = startPadding, end = endPadding)
                .padding(horizontal = sizing.spacing(12.dp), vertical = verticalMargin)
                .onSizeChanged { size ->
                    if (shouldShow && size.height > 0) {
                        val heightDp = with(density) { size.height.toDp() }
                        onBottomOffsetChanged(topInset + verticalMargin + heightDp)
                    }
                }
                .clickable {
                    safeClick("upload_queue_banner") {
                        onClick()
                    }
                },
            shape = if (useOneUi) RoundedCornerShape(18.dp) else RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(10.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
            ) {
                if (runningWork != null) {
                    if (total > 0) {
                        CircularWavyProgressIndicator(
                            progress = { (current.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.size(sizing.component(24.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                        )
                    } else {
                        CircularWavyProgressIndicator(
                            modifier = Modifier.size(sizing.component(24.dp)),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(sizing.component(22.dp))
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(sizing.spacing(4.dp)))

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.upload_queue_banner_view),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
