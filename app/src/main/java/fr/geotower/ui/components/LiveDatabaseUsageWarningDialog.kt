package fr.geotower.ui.components

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import fr.geotower.R
import fr.geotower.data.api.LiveDatabaseStatus
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DatabaseCountryStore
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object LiveDatabaseWarningTracker {
    private const val PREFS_NAME = "GeoTowerPrefs"
    private const val PREF_OPEN_COUNT = "live_db_warning_open_count"

    fun shouldShowForOpen(
        context: Context,
        repeatEvery: Int,
        countsTowardRepeat: Boolean
    ): Boolean {
        if (!countsTowardRepeat || repeatEvery <= 0) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextCount = prefs.getInt(PREF_OPEN_COUNT, 0) + 1
        prefs.edit().putInt(PREF_OPEN_COUNT, nextCount).apply()
        return shouldShowForOpenCount(nextCount, repeatEvery)
    }

    internal fun shouldShowForOpenCount(openCount: Int, repeatEvery: Int): Boolean {
        if (repeatEvery <= 0 || openCount <= 0) return false
        return (openCount - 1) % repeatEvery == 0
    }
}

@Composable
fun LiveDatabaseUsageWarningDialog(
    liveFeatureId: String,
    countsTowardRepeat: Boolean = true
) {
    if (!countsTowardRepeat) return

    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val activeCountry by DatabaseCountryStore.activeCountryState
    val featureFlags by RemoteFeatureFlags.config
    val warningEnabled =
        featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_USAGE_WARNING) &&
            featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_FR) &&
            featureFlags.isFeatureEnabled(liveFeatureId)
    val repeatEvery = featureFlags.limitOrDefault(
        RemoteFeatureFlags.Limits.LIVE_API_USAGE_WARNING_REPEAT_EVERY,
        1
    )

    var showDialog by remember(liveFeatureId, activeCountry) { mutableStateOf(false) }
    var hasEvaluatedThisEntry by remember(liveFeatureId, activeCountry) { mutableStateOf(false) }

    LaunchedEffect(activeCountry, warningEnabled, repeatEvery) {
        if (!warningEnabled || repeatEvery <= 0) {
            showDialog = false
            return@LaunchedEffect
        }
        if (hasEvaluatedThisEntry) return@LaunchedEffect

        val isUsingLive = withContext(Dispatchers.IO) {
            LiveDatabaseStatus.isInUse(context, activeCountry)
        }
        if (isUsingLive) {
            hasEvaluatedThisEntry = true
            showDialog = LiveDatabaseWarningTracker.shouldShowForOpen(
                context = context,
                repeatEvery = repeatEvery,
                countsTowardRepeat = countsTowardRepeat
            )
        }
    }

    if (showDialog && warningEnabled) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    stringResource(R.string.live_database_warning_title),
                    style = sizing.textStyle(MaterialTheme.typography.headlineSmall)
                )
            },
            text = {
                Text(
                    stringResource(R.string.live_database_warning_desc),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium)
                )
            },
            confirmButton = {
                Button(
                    onClick = { showDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        stringResource(R.string.common_continue),
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge)
                    )
                }
            }
        )
    }
}
