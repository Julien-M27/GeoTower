package fr.geotower.wear.presentation.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import fr.geotower.wear.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.wear.compose.foundation.lazy.AutoCenteringParams
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import fr.geotower.wear.BuildConfig

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberScalingLazyListState()
    val context = LocalContext.current
    val appIconBitmap = remember(context) {
        try {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            drawable.toBitmap(width = 64, height = 64)
        } catch (e: Exception) {
            null
        }
    }

    Scaffold(
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
        modifier = modifier.fillMaxSize().background(Color.Black)
    ) {
    ScalingLazyColumn(
        state = listState,
        autoCentering = AutoCenteringParams(itemIndex = 1),
        contentPadding = PaddingValues(start = 12.dp, top = 20.dp, end = 12.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        // En-tête : Logo & Titre
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.wear_logo_cd),
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = "GeoTower",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colors.primary
                )
                Text(
                    text = stringResource(R.string.wear_about_version_line, BuildConfig.VERSION_NAME),
                    fontSize = 10.sp,
                    color = Color(0xFFAAAAAA)
                )
            }
        }

        // Présentation
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1C1C1E))
                    .padding(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.wear_about_description),
                    fontSize = 9.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Section Nouveautés
        item {
            Text(
                text = stringResource(R.string.wear_about_whats_new, BuildConfig.VERSION_NAME),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.primary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        val featureResIds = listOf(
            R.string.wear_about_v2016_localized_ui,
            R.string.wear_about_v2015_i18n,
            R.string.wear_about_v2015_icons_and_sync,
            R.string.wear_about_feat_1,
            R.string.wear_about_feat_2,
            R.string.wear_about_feat_3,
            R.string.wear_about_feat_4,
            R.string.wear_about_feat_5,
            R.string.wear_about_feat_6,
            R.string.wear_about_feat_7,
            R.string.wear_about_feat_8,
            R.string.wear_about_feat_9
        )

        items(featureResIds.size) { index ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF16191E))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "• ${stringResource(featureResIds[index])}",
                    fontSize = 9.sp,
                    color = Color.White
                )
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            CompactChip(
                onClick = onBack,
                label = {
                    Text(
                        text = stringResource(R.string.wear_action_back),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                modifier = Modifier.fillMaxWidth(0.7f)
            )
        }
    }
    }
}
