package fr.geotower.ui.screens.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import fr.geotower.R
import fr.geotower.ui.components.PermissionSettingsDialog
import fr.geotower.utils.openAppLocationSettings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.geotower.services.garmin.GarminCompanionManager
import fr.geotower.ui.components.GeoTowerSwitch
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppFileLog

@Composable
fun GarminSettingsCard(
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    modifier: Modifier = Modifier,
    initialOpenDialog: Boolean = false
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var showDialog by remember(initialOpenDialog) { mutableStateOf(initialOpenDialog) }

    androidx.compose.runtime.LaunchedEffect(initialOpenDialog) {
        if (initialOpenDialog) {
            showDialog = true
        }
    }

    val isGcmInstalled = remember { GarminCompanionManager.isGarminConnectInstalled(context) }
    val isReady by GarminCompanionManager.isSdkReady.collectAsStateWithLifecycle()
    val watches by GarminCompanionManager.connectedWatches.collectAsStateWithLifecycle()
    val activeWatch by GarminCompanionManager.activeWatch.collectAsStateWithLifecycle()
    val preferredWatchId by GarminCompanionManager.preferredWatchId.collectAsStateWithLifecycle()
    val lastSync by GarminCompanionManager.lastSyncTimestamp.collectAsStateWithLifecycle()
    val liveLogs by GarminCompanionManager.logs.collectAsStateWithLifecycle()
    val lastError by GarminCompanionManager.lastError.collectAsStateWithLifecycle()
    val lastReceivedPayload by GarminCompanionManager.lastReceivedPayload.collectAsStateWithLifecycle()
    val sdkStatusMsg by GarminCompanionManager.lastStatusMessage.collectAsStateWithLifecycle()

    // Lecture du journal persistant sur disque (conserve les plantages précédents même après redémarrage de l'app)
    var diskLogText by remember(showDialog) {
        mutableStateOf(if (showDialog) AppFileLog.readText(context) else "")
    }

    val activity = LocalActivity.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var hasBluetoothConnect by remember { mutableStateOf(GarminCompanionManager.hasNearbyDevicesPermission(context)) }
    var showNearbyExplainDialog by remember { mutableStateOf(false) }
    var showNearbySettingsDialog by remember { mutableStateOf(false) }
    var pendingEnableBackgroundService by remember { mutableStateOf(false) }

    val nearbyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasBluetoothConnect = granted || GarminCompanionManager.hasNearbyDevicesPermission(context)
        if (granted) {
            if (isGcmInstalled) {
                GarminCompanionManager.refreshConnectedDevices()
            }
            if (pendingEnableBackgroundService) {
                pendingEnableBackgroundService = false
                GarminCompanionManager.setBackgroundServiceEnabled(context, true)
            }
        } else {
            pendingEnableBackgroundService = false
            val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (activity?.let {
                    ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.BLUETOOTH_CONNECT)
                } ?: false)
            if (!canAskAgain) {
                showNearbySettingsDialog = true
            }
        }
    }

    fun requestNearbyDevicesPermission(enableBgAfter: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        pendingEnableBackgroundService = enableBgAfter
        showNearbyExplainDialog = true
    }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasBluetoothConnect = GarminCompanionManager.hasNearbyDevicesPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    androidx.compose.runtime.LaunchedEffect(showDialog) {
        hasBluetoothConnect = GarminCompanionManager.hasNearbyDevicesPermission(context)
        if (showDialog) {
            diskLogText = AppFileLog.readText(context)
            if (isGcmInstalled) {
                GarminCompanionManager.refreshConnectedDevices()
            }
        }
    }

    val garminPrefs = remember(context) {
        context.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE)
    }
    var dismissedCrash by remember {
        mutableStateOf(garminPrefs.getString("garmin_dismissed_crash", null))
    }

    val diskCrash = remember(diskLogText, dismissedCrash) {
        extractLastCrash(diskLogText)?.takeIf { it != dismissedCrash }
    }

    val combinedLogs = remember(diskLogText, liveLogs) {
        val diskGarminLines = diskLogText.lines().filter {
            it.contains("GarminBridge") || it.contains("E/Crash") || it.contains("CrashHandler")
        }.takeLast(60)
        (diskGarminLines + liveLogs).distinct().takeLast(80)
    }

    val subtitle = when {
        !isGcmInstalled -> stringResource(R.string.garmin_sub_optional)
        !isReady -> stringResource(R.string.garmin_sub_waiting_gcm)
        activeWatch != null -> {
            val isConn = activeWatch?.status == com.garmin.android.connectiq.IQDevice.IQDeviceStatus.CONNECTED
            val statusStr = if (isConn) {
                if (lastSync > 0) stringResource(R.string.garmin_sub_synced_ble) else stringResource(R.string.garmin_sub_connected_ble)
            } else {
                stringResource(R.string.garmin_status_not_connected)
            }
            "${activeWatch?.name} • $statusStr"
        }
        watches.isNotEmpty() -> {
            val connectedCount = watches.count { it.status == com.garmin.android.connectiq.IQDevice.IQDeviceStatus.CONNECTED }
            if (connectedCount > 0) {
                stringResource(R.string.garmin_sub_watches_waiting, connectedCount)
            } else {
                stringResource(R.string.garmin_sub_watches_offline)
            }
        }
        else -> stringResource(R.string.garmin_sub_service_active)
    }

    Surface(
        onClick = {
            if (isGcmInstalled) {
                GarminCompanionManager.refreshConnectedDevices()
            }
            diskLogText = AppFileLog.readText(context)
            showDialog = true
        },
        shape = shape,
        border = border,
        color = cardBg,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Watch,
                contentDescription = null,
                tint = if (watches.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(24.dp))
            )
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.garmin_card_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Icon(
                Icons.Default.BugReport,
                contentDescription = stringResource(R.string.garmin_ble_diagnostic),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(sizing.component(20.dp))
            )
        }
    }

    if (showDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showDialog = false },
            icon = {
                Icon(
                    Icons.Default.Watch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(sizing.component(32.dp))
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.garmin_dialog_title),
                    fontWeight = FontWeight.Bold,
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
                ) {
                    // Statut de connexion et SDK
                    if (!hasBluetoothConnect) {
                        Surface(
                            shape = RoundedCornerShape(sizing.component(8.dp)),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(sizing.spacing(10.dp)),
                                verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                                ) {
                                    Icon(
                                        Icons.Default.Bluetooth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(sizing.component(18.dp))
                                    )
                                    Text(
                                        text = stringResource(R.string.permission_nearby_devices_banner_desc),
                                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Button(
                                    onClick = { requestNearbyDevicesPermission(enableBgAfter = false) },
                                    contentPadding = PaddingValues(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp)),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(stringResource(R.string.common_authorize))
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(sizing.component(8.dp)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(sizing.spacing(10.dp)),
                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
                        ) {
                            Text(
                                text = stringResource(R.string.garmin_ble_service_state),
                                fontWeight = FontWeight.Bold,
                                style = sizing.textStyle(MaterialTheme.typography.labelMedium)
                            )
                            Text(
                                text = stringResource(
                                    R.string.garmin_sdk_connect_iq,
                                    sdkStatusMsg ?: if (isReady) stringResource(R.string.garmin_sdk_ready) else stringResource(R.string.garmin_sdk_waiting)
                                ),
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall)
                            )

                            // Montre active
                            if (activeWatch != null) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp)),
                                    verticalArrangement = Arrangement.spacedBy(sizing.spacing(4.dp)),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "• ${stringResource(R.string.garmin_active_watch_label)} : ",
                                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = activeWatch?.name ?: "",
                                            style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    val isConn = activeWatch?.status == com.garmin.android.connectiq.IQDevice.IQDeviceStatus.CONNECTED
                                    Surface(
                                        shape = RoundedCornerShape(sizing.component(4.dp)),
                                        color = if (isConn) Color(0xFF2E7D32).copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (isConn) stringResource(R.string.garmin_status_connected) else stringResource(R.string.garmin_status_not_connected),
                                            fontSize = sizing.text(10.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = if (isConn) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = sizing.spacing(6.dp), vertical = sizing.spacing(2.dp))
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "• " + stringResource(R.string.garmin_no_watch_detected),
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Sélecteur de montre si plusieurs montres sont connues
                            if (watches.size > 1) {
                                Text(
                                    text = stringResource(R.string.garmin_choose_active_watch),
                                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = sizing.spacing(2.dp))
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = preferredWatchId == null,
                                        onClick = { GarminCompanionManager.selectActiveWatch(context, null) },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.garmin_auto_selection),
                                                fontSize = sizing.text(11.sp)
                                            )
                                        }
                                    )
                                    watches.forEach { watch ->
                                        val isConn = watch.status == com.garmin.android.connectiq.IQDevice.IQDeviceStatus.CONNECTED
                                        FilterChip(
                                            selected = (preferredWatchId == watch.id) || (preferredWatchId == null && watch.isActive),
                                            onClick = { GarminCompanionManager.selectActiveWatch(context, watch.id) },
                                            label = {
                                                Text(
                                                    text = "${watch.name}${if (isConn) " (BLE)" else ""}",
                                                    fontSize = sizing.text(11.sp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            Text(
                                text = stringResource(
                                    R.string.garmin_last_exchange,
                                    lastReceivedPayload ?: stringResource(R.string.garmin_last_payload_none)
                                ),
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall)
                            )
                        }
                    }

                    // Option Service d'arrière-plan écran éteint
                    val isBgEnabled by GarminCompanionManager.isBackgroundServiceEnabled.collectAsStateWithLifecycle()
                    val selectedDuration by GarminCompanionManager.backgroundDurationMs.collectAsStateWithLifecycle()
                    val startTime by GarminCompanionManager.serviceStartTimeMs.collectAsStateWithLifecycle()

                    androidx.compose.runtime.LaunchedEffect(hasBluetoothConnect, isBgEnabled) {
                        if (!hasBluetoothConnect && isBgEnabled) {
                            GarminCompanionManager.setBackgroundServiceEnabled(context, false)
                        }
                    }

                    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    androidx.compose.runtime.LaunchedEffect(isBgEnabled) {
                        while (isBgEnabled) {
                            kotlinx.coroutines.delay(1000)
                            now = System.currentTimeMillis()
                        }
                    }

                    val timerText = if (isBgEnabled) {
                        val start = if (startTime > 0L) startTime else now
                        if (selectedDuration == 0L) {
                            val elapsedSec = maxOf(0L, (now - start) / 1000L)
                            val h = elapsedSec / 3600
                            val m = (elapsedSec % 3600) / 60
                            val s = elapsedSec % 60
                            stringResource(R.string.garmin_timer_chrono_unlimited, h, m, s)
                        } else {
                            val remainingSec = maxOf(0L, ((start + selectedDuration) - now) / 1000L)
                            val h = remainingSec / 3600
                            val m = (remainingSec % 3600) / 60
                            val s = remainingSec % 60
                            val totalHours = selectedDuration / 3600000L
                            stringResource(R.string.garmin_timer_countdown_remaining, h, m, s, totalHours)
                        }
                    } else {
                        if (selectedDuration == 0L) {
                            stringResource(R.string.garmin_timer_chrono_waiting)
                        } else {
                            val totalHours = selectedDuration / 3600000L
                            stringResource(R.string.garmin_timer_countdown_waiting, totalHours)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(8.dp))) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = sizing.spacing(12.dp))) {
                                    Text(
                                        text = stringResource(R.string.garmin_bg_link_title),
                                        style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = stringResource(R.string.garmin_bg_link_desc),
                                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                GeoTowerSwitch(
                                    checked = isBgEnabled && hasBluetoothConnect,
                                    onCheckedChange = { checked ->
                                        if (checked && !GarminCompanionManager.hasNearbyDevicesPermission(context)) {
                                            requestNearbyDevicesPermission(enableBgAfter = true)
                                        } else {
                                            GarminCompanionManager.setBackgroundServiceEnabled(context, checked)
                                        }
                                    },
                                    useOneUi = useOneUi
                                )
                            }

                            // Sélecteur de durée (Illimité, 1h, 2h, 4h, 8h)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = sizing.spacing(6.dp))
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
                            ) {
                                GarminCompanionManager.DURATION_CHOICES.forEach { (durationMs, label) ->
                                    FilterChip(
                                        selected = selectedDuration == durationMs,
                                        onClick = {
                                            GarminCompanionManager.setBackgroundDuration(context, durationMs)
                                        },
                                        label = {
                                            Text(
                                                text = if (durationMs == 0L) stringResource(R.string.garmin_notif_unlimited_sub) else label,
                                                fontSize = sizing.text(12.sp)
                                            )
                                        }
                                    )
                                }
                            }

                            // Compteur ou information de durée
                            Spacer(Modifier.height(sizing.spacing(6.dp)))
                            Surface(
                                shape = RoundedCornerShape(sizing.component(6.dp)),
                                color = if (isBgEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = timerText,
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isBgEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = sizing.spacing(10.dp), vertical = sizing.spacing(6.dp))
                                )
                            }
                        }
                    }

                    // Crash précédent intercepté sur disque (survit au redémarrage du processus)
                    if (diskCrash != null) {
                        Surface(
                            shape = RoundedCornerShape(sizing.component(8.dp)),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(sizing.spacing(10.dp))) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Error,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(sizing.component(18.dp))
                                    )
                                    Spacer(Modifier.width(sizing.spacing(6.dp)))
                                    Text(
                                        text = stringResource(R.string.garmin_crash_detected),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = sizing.textStyle(MaterialTheme.typography.labelSmall)
                                    )
                                }
                                Spacer(Modifier.height(sizing.spacing(4.dp)))
                                Text(
                                    text = diskCrash,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = sizing.text(10.sp),
                                    lineHeight = sizing.text(13.sp),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 140.dp)
                                        .verticalScroll(rememberScrollState())
                                )
                                Spacer(Modifier.height(sizing.spacing(6.dp)))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                                ) {
                                    Button(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(diskCrash))
                                            Toast.makeText(context, context.getString(R.string.garmin_crash_copied), Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        contentPadding = PaddingValues(horizontal = sizing.spacing(10.dp), vertical = sizing.spacing(8.dp)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(sizing.component(14.dp)))
                                        Spacer(Modifier.width(sizing.spacing(4.dp)))
                                        Text(
                                            text = stringResource(R.string.garmin_copy_crash),
                                            fontSize = sizing.text(12.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            garminPrefs.edit().putString("garmin_dismissed_crash", diskCrash).apply()
                                            dismissedCrash = diskCrash
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(8.dp))
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(sizing.component(14.dp)))
                                        Spacer(Modifier.width(sizing.spacing(4.dp)))
                                        Text(
                                            text = stringResource(R.string.appstrings_clear),
                                            fontSize = sizing.text(12.sp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    } else if (lastError != null) {
                        Surface(
                            shape = RoundedCornerShape(sizing.component(8.dp)),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(sizing.spacing(10.dp)),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(sizing.component(18.dp))
                                )
                                Spacer(Modifier.width(sizing.spacing(8.dp)))
                                Text(
                                    text = lastError ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Boutons d'action
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                    ) {
                        FilledTonalButton(
                            onClick = {
                                GarminCompanionManager.pingConnectedWatches()
                                val targetName = activeWatch?.name
                                val msg = if (!targetName.isNullOrBlank()) {
                                    context.getString(R.string.garmin_ping_sent_to, targetName)
                                } else {
                                    context.getString(R.string.garmin_ping_sent)
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(sizing.component(16.dp)))
                            Spacer(Modifier.width(sizing.spacing(4.dp)))
                            Text(
                                text = activeWatch?.let { stringResource(R.string.garmin_ping_active_watch, it.name) } ?: stringResource(R.string.garmin_ping_test),
                                fontSize = sizing.text(12.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val fullLog = combinedLogs.joinToString("\n")
                                if (fullLog.isNotBlank()) {
                                    clipboardManager.setText(AnnotatedString(fullLog))
                                    Toast.makeText(context, context.getString(R.string.garmin_logs_copied), Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, context.getString(R.string.garmin_logs_none), Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(sizing.component(16.dp)))
                            Spacer(Modifier.width(sizing.spacing(4.dp)))
                            Text(stringResource(R.string.appstrings_copy), fontSize = sizing.text(12.sp))
                        }
                    }

                    // Partage complet du journal de diagnostic
                    OutlinedButton(
                        onClick = {
                            if (!AppFileLog.share(context, context.getString(R.string.garmin_share_log_title))) {
                                Toast.makeText(context, context.getString(R.string.garmin_share_log_empty), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(sizing.component(16.dp)))
                        Spacer(Modifier.width(sizing.spacing(6.dp)))
                        Text(stringResource(R.string.garmin_share_all_debug_log), fontSize = sizing.text(12.sp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.garmin_consolidated_log_header, combinedLogs.size),
                            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = {
                                GarminCompanionManager.clearLogs()
                                AppFileLog.clear(context)
                                diskLogText = ""
                            },
                            contentPadding = PaddingValues(horizontal = sizing.spacing(6.dp), vertical = sizing.spacing(2.dp)),
                            modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(sizing.component(14.dp)))
                            Spacer(Modifier.width(sizing.spacing(4.dp)))
                            Text(stringResource(R.string.appstrings_clear), fontSize = sizing.text(11.sp), maxLines = 1, softWrap = false)
                        }
                    }

                    // Zone de log style terminal
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 240.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(sizing.component(6.dp))
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(sizing.component(6.dp))
                            )
                            .padding(sizing.spacing(8.dp))
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (combinedLogs.isEmpty()) {
                            Text(
                                text = stringResource(R.string.garmin_no_ble_events),
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        } else {
                            Text(
                                text = combinedLogs.joinToString("\n"),
                                fontFamily = FontFamily.Monospace,
                                fontSize = sizing.text(11.sp),
                                lineHeight = sizing.text(14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.appstrings_close))
                }
            }
        )
    }

    if (showNearbyExplainDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = {
                showNearbyExplainDialog = false
                pendingEnableBackgroundService = false
            },
            icon = {
                Icon(
                    Icons.Default.Bluetooth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.permission_nearby_devices_explain_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.permission_nearby_devices_explain_desc))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNearbyExplainDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            nearbyPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        }
                    }
                ) {
                    Text(stringResource(R.string.common_authorize), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNearbyExplainDialog = false
                        pendingEnableBackgroundService = false
                    }
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showNearbySettingsDialog) {
        PermissionSettingsDialog(
            title = stringResource(R.string.permission_nearby_devices_settings_title),
            message = stringResource(R.string.permission_nearby_devices_settings_desc),
            icon = Icons.Default.Bluetooth,
            onConfirm = {
                showNearbySettingsDialog = false
                openAppLocationSettings(context)
            },
            onDismiss = {
                showNearbySettingsDialog = false
            }
        )
    }
}

private fun extractLastCrash(fullLog: String): String? {
    if (fullLog.isBlank()) return null
    val marker = "E/Crash:"
    val crashIndex = fullLog.lastIndexOf(marker)
    if (crashIndex == -1) return null
    // Remonter un peu avant le marqueur pour avoir l'horodatage
    val lineStart = fullLog.lastIndexOf('\n', crashIndex).let { if (it == -1) 0 else it + 1 }
    val snippet = fullLog.substring(lineStart)
    return snippet.take(2500).trim()
}
