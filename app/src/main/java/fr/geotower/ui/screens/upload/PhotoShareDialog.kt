package fr.geotower.ui.screens.upload
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.nfc.NfcAdapter
import android.nfc.cardemulation.CardEmulation
import android.nfc.tech.IsoDep
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import fr.geotower.R
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.upload.share.NearbyPendingPairing
import fr.geotower.data.upload.share.NearbyShareMode
import fr.geotower.data.upload.share.NearbyShareStatus
import fr.geotower.data.upload.share.PhotoShareHceService
import fr.geotower.data.upload.share.PhotoShareHostServer
import fr.geotower.data.upload.share.PhotoShareInvite
import fr.geotower.data.upload.share.PhotoShareNearbyManager
import fr.geotower.data.upload.share.PhotoShareNfcProtocol
import fr.geotower.data.upload.share.PhotoShareRelayClient
import fr.geotower.data.upload.share.PhotoShareRelayStatus
import fr.geotower.utils.AppLogger
import fr.geotower.utils.PreferenceProfileManager
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.geoTowerBottomContentPadding
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import java.util.EnumMap

@Composable
fun PhotoSharePanel(
    activeUploadIds: List<String>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val hostState by PhotoShareHostServer.state.collectAsStateWithLifecycle()
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val relayState by PhotoShareRelayClient.state.collectAsStateWithLifecycle()
    val pendingInvite by PhotoShareRelayClient.pendingInvite.collectAsStateWithLifecycle()

    var selectedTab by remember {
        mutableIntStateOf(
            when {
                pendingInvite != null -> 1
                relayState.status == PhotoShareRelayStatus.RUNNING ||
                    relayState.status == PhotoShareRelayStatus.CONNECTING ||
                    relayState.status == PhotoShareRelayStatus.WAITING -> 1
                activeUploadIds.isEmpty() && !hostState.isRunning -> 1
                else -> 0
            }
        )
    }
    var inviteInput by remember { mutableStateOf("") }

    LaunchedEffect(pendingInvite) {
        val incoming = PhotoShareRelayClient.consumePendingInvite()
        if (!incoming.isNullOrBlank()) {
            inviteInput = incoming
            selectedTab = 1
        }
    }

    LaunchedEffect(activeUploadIds, hostState.isRunning) {
        if (hostState.isRunning && activeUploadIds.isNotEmpty()) {
            PhotoShareHostServer.syncManifests(appContext, activeUploadIds)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = stringResource(R.string.photo_share_tab_host),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = stringResource(R.string.photo_share_tab_relay),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        if (selectedTab == 0) {
            HostShareSection(
                context = context,
                activeUploadIds = activeUploadIds,
                onStart = {
                    PhotoShareHostServer.start(appContext, activeUploadIds)
                },
                onStop = {
                    PhotoShareHostServer.stop()
                }
            )
        } else {
            RelayShareSection(
                context = context,
                inviteInput = inviteInput,
                onInviteInputChange = { inviteInput = it },
                onConnect = {
                    PhotoShareRelayClient.start(appContext, inviteInput)
                },
                onDisconnect = {
                    PhotoShareRelayClient.stop()
                }
            )
        }
    }
}

@Composable
fun PhotoShareScreen(
    activeUploadIds: List<String>,
    onNavigateBack: (() -> Unit)? = null
) {
    val safeClick = rememberSafeClick()
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val bgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.background
    val navBottomPadding = geoTowerBottomContentPadding()

    Scaffold(
        containerColor = bgColor,
        topBar = {
            if (onNavigateBack != null) {
                GeoTowerBackTopBar(
                    title = stringResource(R.string.photo_share_title),
                    onBack = {
                        safeClick("photo_share_back") {
                            onNavigateBack()
                        }
                    },
                    backgroundColor = bgColor
                )
            } else {
                GeoTowerBackTopBar(
                    title = stringResource(R.string.photo_share_title),
                    onBack = {},
                    backgroundColor = bgColor
                )
            }
        }
    ) { padding ->
        PhotoSharePanel(
            activeUploadIds = activeUploadIds,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .padding(
                    start = sizing.spacing(16.dp),
                    end = sizing.spacing(16.dp),
                    top = sizing.spacing(12.dp),
                    bottom = sizing.spacing(24.dp) + navBottomPadding
                )
        )
    }
}

@Composable
fun PhotoShareDialog(
    activeUploadIds: List<String>,
    onDismiss: () -> Unit
) {
    fr.geotower.ui.components.GeoTowerAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.photo_share_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            PhotoSharePanel(activeUploadIds = activeUploadIds)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.photo_share_close))
            }
        }
    )
}

@Composable
private fun HostShareSection(
    context: Context,
    activeUploadIds: List<String>,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val hostState by PhotoShareHostServer.state.collectAsStateWithLifecycle()
    val testModeEnabled = RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.PHOTO_SHARE_TEST_MODE)

    Text(
        text = stringResource(R.string.photo_share_host_desc),
        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Surface(
        shape = RoundedCornerShape(sizing.component(14.dp)),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(sizing.spacing(12.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
        ) {
            Text(
                text = stringResource(R.string.photo_share_wifi_section_title),
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.photo_share_wifi_host_subtitle),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!hostState.isRunning) {
                if (hostState.error != null) {
                    Text(
                        text = when (hostState.error) {
                            "no_active_uploads" -> stringResource(R.string.photo_share_error_no_uploads)
                            "no_local_ip" -> stringResource(R.string.photo_share_error_no_wifi)
                            else -> hostState.error.orEmpty()
                        },
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onStart,
                    enabled = activeUploadIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.photo_share_start_host))
                }

                if (testModeEnabled) {
                    OutlinedButton(
                        onClick = { PhotoShareHostServer.startTestSession(context.applicationContext, 20) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.photo_share_start_test_wifi))
                    }
                }
            } else {
        val inviteString = hostState.inviteString.orEmpty()
        val qrBitmap = remember(inviteString) { generateShareQrBitmap(inviteString, 512) }

        val localActivity = LocalActivity.current
        val hostActivity = remember(localActivity, context) { localActivity ?: context.findActivity() }
        val hostNfcAdapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
        DisposableEffect(hostActivity, hostNfcAdapter, inviteString) {
            val cardEmulation = hostNfcAdapter?.let {
                runCatching { CardEmulation.getInstance(it) }.getOrNull()
            }
            AppLogger.i("PhotoShareNFC", "Host effect: activity=${hostActivity != null} adapter=${hostNfcAdapter != null} hce=${cardEmulation != null} inviteLen=${inviteString.length}")
            if (hostActivity != null && cardEmulation != null && inviteString.isNotBlank()) {
                runCatching { hostNfcAdapter.disableReaderMode(hostActivity) }
                val component = ComponentName(hostActivity, PhotoShareHceService::class.java)
                val ok = runCatching { cardEmulation.setPreferredService(hostActivity, component) }.getOrDefault(false)
                AppLogger.i("PhotoShareNFC", "Host setPreferredService=$ok")
            }
            onDispose {
                if (hostActivity != null && cardEmulation != null) {
                    runCatching { cardEmulation.unsetPreferredService(hostActivity) }
                }
            }
        }

        if (qrBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(190.dp)
                )
            }
        }

        if (inviteString.isNotBlank()) {
            val hostNfcAvailable = remember(context) {
                NfcAdapter.getDefaultAdapter(context)?.isEnabled == true
            }
            if (hostNfcAvailable) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Nfc,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.photo_share_nfc_host_ready),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("GeoTower Share", inviteString))
                    Toast.makeText(
                        context,
                        context.getString(R.string.photo_share_link_copied),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.photo_share_copy_link))
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val snap = hostState.status
                Text(
                    text = stringResource(
                        R.string.photo_share_progress_summary,
                        snap.uploadedCount,
                        snap.totalCount,
                        snap.leasedCount,
                        snap.pendingCount
                    ),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
                ) {
                    Icon(
                        Icons.Default.Devices,
                        contentDescription = null,
                        modifier = Modifier.size(sizing.component(16.dp)),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.photo_share_connected_count, snap.activeClients.size),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                snap.activeClients.forEach { client ->
                    Text(
                        text = "• ${client.clientName} : ${client.uploadedCount} OK" +
                            if (client.activeFileName != null) " (${stringResource(R.string.photo_share_uploading_now)})" else "",
                        style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Button(
            onClick = onStop,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.photo_share_stop_host))
        }
            }
        }
    }

    NearbyHostControls(context = context, activeUploadIds = activeUploadIds)
}

@Composable
private fun NearbyHostControls(
    context: Context,
    activeUploadIds: List<String>
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val nearbyState by PhotoShareNearbyManager.state.collectAsStateWithLifecycle()
    val appContext = context.applicationContext
    val isHosting = nearbyState.mode == NearbyShareMode.HOST
    val testModeEnabled = RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.PHOTO_SHARE_TEST_MODE)

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            if (activeUploadIds.isNotEmpty()) {
                PhotoShareNearbyManager.startHost(appContext, activeUploadIds)
            } else if (testModeEnabled) {
                PhotoShareNearbyManager.startTestHost(appContext, 20)
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.photo_share_nearby_title),
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.photo_share_nearby_host_desc),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isHosting) {
                Text(
                    text = stringResource(
                        R.string.photo_share_nearby_host_status,
                        nearbyState.connectedCount,
                        nearbyState.hostUploadedCount,
                        nearbyState.hostTotalCount
                    ),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                nearbyState.connectedDevices.forEach { device ->
                    Text(
                        text = "• ${device.name}",
                        style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                nearbyState.pendingPairings.forEach { pairing ->
                    NearbyPairingCard(
                        pairing = pairing,
                        onAccept = { PhotoShareNearbyManager.acceptPairing(appContext, pairing.endpointId) },
                        onReject = { PhotoShareNearbyManager.rejectPairing(appContext, pairing.endpointId) }
                    )
                }
                Button(
                    onClick = { PhotoShareNearbyManager.stop(appContext) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.photo_share_nearby_stop))
                }
            } else {
                if (nearbyState.status == NearbyShareStatus.ERROR && !nearbyState.error.isNullOrBlank()) {
                    Text(
                        text = nearbyState.error.orEmpty(),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedButton(
                    onClick = {
                        val needed = PhotoShareNearbyManager.requiredPermissions()
                        val allGranted = needed.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }
                        if (allGranted) {
                            PhotoShareNearbyManager.startHost(appContext, activeUploadIds)
                        } else {
                            permLauncher.launch(needed)
                        }
                    },
                    enabled = activeUploadIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.photo_share_nearby_start_host))
                }
                if (testModeEnabled) {
                    OutlinedButton(
                        onClick = {
                            val needed = PhotoShareNearbyManager.requiredPermissions()
                            val allGranted = needed.all {
                                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                            }
                            if (allGranted) {
                                PhotoShareNearbyManager.startTestHost(appContext, 20)
                            } else {
                                permLauncher.launch(needed)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.photo_share_start_test_nearby))
                    }
                }
            }
        }
    }
}

@Composable
private fun RelayShareSection(
    context: Context,
    inviteInput: String,
    onInviteInputChange: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val relayState by PhotoShareRelayClient.state.collectAsStateWithLifecycle()
    val dryRun by PhotoShareRelayClient.dryRun.collectAsStateWithLifecycle()
    val isActive = relayState.status == PhotoShareRelayStatus.CONNECTING ||
        relayState.status == PhotoShareRelayStatus.RUNNING ||
        relayState.status == PhotoShareRelayStatus.WAITING
    val localNetworkPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && inviteInput.isNotBlank()) {
            onConnect()
        }
    }

    Text(
        text = stringResource(R.string.photo_share_relay_desc),
        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    val testModeEnabled = RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.PHOTO_SHARE_TEST_MODE)

    if (testModeEnabled) {
        Surface(
            shape = RoundedCornerShape(sizing.component(12.dp)),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(8.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.photo_share_test_mode_title),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.photo_share_test_mode_desc),
                        style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = dryRun,
                    onCheckedChange = { PhotoShareRelayClient.setDryRun(it) }
                )
            }
        }
    }

    if (!isActive) {
        val localActivity = LocalActivity.current
        val activity = remember(localActivity, context) { localActivity ?: context.findActivity() }
        val nfcAdapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
        val nfcEnabled = nfcAdapter?.isEnabled == true
        val nfcHandled = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

        DisposableEffect(activity, nfcAdapter, nfcEnabled, isActive) {
            if (activity != null && nfcAdapter != null && nfcEnabled && !isActive) {
                nfcHandled.set(false)
                val callback = NfcAdapter.ReaderCallback { tag ->
                    if (!nfcHandled.compareAndSet(false, true)) return@ReaderCallback
                    val isoDep = IsoDep.get(tag)
                    if (isoDep == null) {
                        nfcHandled.set(false)
                        AppLogger.w("PhotoShareNFC", "NFC tag detected without IsoDep")
                        activity.runOnUiThread {
                            Toast.makeText(
                                context,
                                context.getString(R.string.photo_share_nfc_incompatible_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return@ReaderCallback
                    }
                    val result = runCatching {
                        isoDep.connect()
                        isoDep.timeout = 5_000
                        val response = isoDep.transceive(PhotoShareNfcProtocol.buildSelectAidApdu())
                        val parsed = PhotoShareNfcProtocol.parseInviteResponse(response)
                        if (parsed == null) {
                            AppLogger.w(
                                "PhotoShareNFC",
                                "NFC response invalid (len=${response.size}, tail=${response.takeLast(2).joinToString("") { "%02X".format(it) }})"
                            )
                        }
                        parsed
                    }.onFailure { e ->
                        AppLogger.w("PhotoShareNFC", "NFC IsoDep transceive failed", e)
                    }.getOrNull()
                    runCatching { isoDep.close() }

                    activity.runOnUiThread {
                        if (result != null) {
                            runCatching { nfcAdapter.disableReaderMode(activity) }
                            Toast.makeText(
                                context,
                                context.getString(R.string.photo_share_nfc_connected_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                            onInviteInputChange(result)
                            if (Build.VERSION.SDK_INT >= 37 &&
                                ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") != PackageManager.PERMISSION_GRANTED
                            ) {
                                localNetworkPermLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
                            } else {
                                PhotoShareRelayClient.start(context.applicationContext, result)
                            }
                        } else {
                            nfcHandled.set(false)
                            Toast.makeText(
                                context,
                                context.getString(R.string.photo_share_nfc_no_host_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                val flags = NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or
                    NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
                val options = Bundle().apply {
                    putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 250)
                }
                runCatching {
                    nfcAdapter.enableReaderMode(activity, callback, flags, options)
                    AppLogger.i("PhotoShareNFC", "Relay NFC reader mode enabled")
                }.onFailure { e ->
                    AppLogger.w("PhotoShareNFC", "Failed to enable NFC reader mode", e)
                }
            }
            onDispose {
                if (activity != null && nfcAdapter != null) {
                    runCatching { nfcAdapter.disableReaderMode(activity) }
                }
            }
        }

        if (nfcEnabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Nfc,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.photo_share_nfc_relay_ready),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        var pendingCameraUri by remember { mutableStateOf<String?>(null) }
        var showCameraPermDialog by remember { mutableStateOf(false) }

        val qrCameraLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicture()
        ) { success ->
            val uriStr = pendingCameraUri
            pendingCameraUri = null
            if (!success || uriStr == null) return@rememberLauncherForActivityResult
            val uri = Uri.parse(uriStr)
            val decoded = decodeQrFromUri(context, uri)
            runCatching { context.contentResolver.delete(uri, null, null) }
            if (decoded != null && PhotoShareInvite.decode(decoded) != null) {
                onInviteInputChange(decoded)
                PhotoShareRelayClient.start(context.applicationContext, decoded)
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.photo_share_error_qr_unreadable),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        fun launchQrCamera() {
            val uri = PreferenceProfileManager.createQrCameraCaptureUri(context)
            pendingCameraUri = uri.toString()
            qrCameraLauncher.launch(uri)
        }

        val cameraPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                launchQrCamera()
            }
        }

        Button(
            onClick = {
                val options = GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .enableAutoZoom()
                    .build()
                GmsBarcodeScanning.getClient(context, options)
                    .startScan()
                    .addOnSuccessListener { barcode ->
                        val decoded = barcode.rawValue?.trim()
                        if (decoded != null && PhotoShareInvite.decode(decoded) != null) {
                            onInviteInputChange(decoded)
                            if (Build.VERSION.SDK_INT >= 37 &&
                                ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") != PackageManager.PERMISSION_GRANTED
                            ) {
                                localNetworkPermLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
                            } else {
                                PhotoShareRelayClient.start(context.applicationContext, decoded)
                            }
                        } else {
                            Toast.makeText(
                                context,
                                context.getString(R.string.photo_share_error_qr_unreadable),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    .addOnFailureListener { e ->
                        AppLogger.w("PhotoShareQR", "Live QR scan failed", e)
                        // Fallback to camera capture flow when GMS Code Scanner isn't available
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            launchQrCamera()
                        } else {
                            showCameraPermDialog = true
                        }
                    }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.photo_share_scan_qr))
        }

        if (showCameraPermDialog) {
            fr.geotower.ui.components.GeoTowerAlertDialog(
                onDismissRequest = { showCameraPermDialog = false },
                title = {
                    Text(
                        text = stringResource(R.string.photo_share_camera_perm_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(text = stringResource(R.string.photo_share_camera_perm_desc))
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showCameraPermDialog = false
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    ) {
                        Text(stringResource(R.string.photo_share_camera_perm_allow))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCameraPermDialog = false }) {
                        Text(stringResource(R.string.appstrings_cancel))
                    }
                }
            )
        }

        OutlinedTextField(
            value = inviteInput,
            onValueChange = onInviteInputChange,
            label = { Text(stringResource(R.string.photo_share_invite_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (clipText.isNotBlank()) {
                    onInviteInputChange(clipText.trim())
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.photo_share_paste_link))
        }

        if (relayState.status == PhotoShareRelayStatus.ERROR) {
            Text(
                text = when (relayState.lastError) {
                    "invalid_invite" -> stringResource(R.string.photo_share_error_invalid_link)
                    else -> stringResource(R.string.photo_share_error_connection)
                },
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.error
            )
        } else if (relayState.status == PhotoShareRelayStatus.DONE) {
            Text(
                text = stringResource(R.string.photo_share_relay_done, relayState.uploadedCount),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= 37 &&
                    ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") != PackageManager.PERMISSION_GRANTED
                ) {
                    localNetworkPermLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
                } else {
                    onConnect()
                }
            },
            enabled = inviteInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.photo_share_connect))
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = when (relayState.status) {
                        PhotoShareRelayStatus.CONNECTING -> stringResource(R.string.photo_share_status_connecting)
                        PhotoShareRelayStatus.WAITING -> stringResource(R.string.photo_share_status_waiting)
                        else -> stringResource(R.string.photo_share_status_running)
                    },
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                relayState.hostLabel?.let {
                    Text(
                        text = it,
                        style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(
                        R.string.photo_share_relay_stats,
                        relayState.uploadedCount,
                        relayState.hostUploadedCount,
                        relayState.hostTotalCount
                    ),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = onDisconnect,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.photo_share_disconnect))
        }
    }

    NearbyRelayControls(context = context)
}

@Composable
private fun NearbyRelayControls(context: Context) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val nearbyState by PhotoShareNearbyManager.state.collectAsStateWithLifecycle()
    val appContext = context.applicationContext
    val isRelaying = nearbyState.mode == NearbyShareMode.RELAY

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            PhotoShareNearbyManager.startRelay(appContext)
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.photo_share_nearby_title),
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.photo_share_nearby_relay_desc),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isRelaying) {
                val statusLabel = when (nearbyState.status) {
                    NearbyShareStatus.DISCOVERING -> stringResource(R.string.photo_share_nearby_discovering)
                    NearbyShareStatus.CONNECTED -> stringResource(R.string.photo_share_nearby_connected)
                    NearbyShareStatus.UPLOADING -> stringResource(R.string.photo_share_status_running)
                    NearbyShareStatus.WAITING -> stringResource(R.string.photo_share_status_waiting)
                    NearbyShareStatus.DONE -> stringResource(R.string.photo_share_relay_done, nearbyState.uploadedCount)
                    NearbyShareStatus.ERROR -> stringResource(R.string.photo_share_error_connection)
                    else -> stringResource(R.string.photo_share_status_connecting)
                }
                Text(
                    text = statusLabel,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = if (nearbyState.status == NearbyShareStatus.ERROR) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    fontWeight = FontWeight.SemiBold
                )
                nearbyState.hostName?.let { host ->
                    Text(
                        text = stringResource(R.string.photo_share_nearby_host_label, host),
                        style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                nearbyState.pendingPairings.forEach { pairing ->
                    NearbyPairingCard(
                        pairing = pairing,
                        onAccept = { PhotoShareNearbyManager.acceptPairing(appContext, pairing.endpointId) },
                        onReject = { PhotoShareNearbyManager.rejectPairing(appContext, pairing.endpointId) }
                    )
                }
                if (nearbyState.status == NearbyShareStatus.DISCOVERING && nearbyState.pendingPairings.isEmpty()) {
                    if (nearbyState.discoveredDevices.isEmpty()) {
                        Text(
                            text = stringResource(R.string.photo_share_nearby_no_device_yet),
                            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.photo_share_nearby_devices_found),
                            style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                            fontWeight = FontWeight.SemiBold
                        )
                        nearbyState.discoveredDevices.forEach { device ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = device.name,
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { PhotoShareNearbyManager.connectToHost(appContext, device.endpointId) }
                                ) {
                                    Text(stringResource(R.string.photo_share_nearby_connect_device))
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = { PhotoShareNearbyManager.stop(appContext) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.photo_share_nearby_stop))
                }
            } else {
                if (nearbyState.status == NearbyShareStatus.ERROR && !nearbyState.error.isNullOrBlank()) {
                    Text(
                        text = nearbyState.error.orEmpty(),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedButton(
                    onClick = {
                        val needed = PhotoShareNearbyManager.requiredPermissions()
                        val allGranted = needed.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }
                        if (allGranted) {
                            PhotoShareNearbyManager.startRelay(appContext)
                        } else {
                            permLauncher.launch(needed)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.photo_share_nearby_start_relay))
                }
            }
        }
    }
}

@Composable
private fun NearbyPairingCard(
    pairing: NearbyPendingPairing,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Surface(
        shape = RoundedCornerShape(sizing.component(12.dp)),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(sizing.spacing(12.dp)),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
        ) {
            Text(
                text = stringResource(R.string.photo_share_nearby_pairing_title, pairing.name),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.photo_share_nearby_pairing_code, pairing.authDigits),
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.photo_share_nearby_pairing_reject))
                }
                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.photo_share_nearby_pairing_accept))
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

private fun decodeQrFromUri(context: Context, uri: Uri): String? {
    return runCatching {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val maxDim = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 1600) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null
        try {
            val text = PreferenceProfileManager.decodeQrCodeFromBitmap(bitmap)
            if (text == null) {
                AppLogger.w("PhotoShareQR", "No QR code decoded from ${bitmap.width}x${bitmap.height} bitmap")
            }
            text
        } finally {
            bitmap.recycle()
        }
    }.onFailure { e ->
        AppLogger.w("PhotoShareQR", "Failed to decode QR from URI", e)
    }.getOrNull()
}

private fun generateShareQrBitmap(content: String, sizePx: Int): Bitmap? {
    if (content.isBlank()) return null
    return runCatching {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.MARGIN, 2)
            put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M)
        }
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.getOrNull()
}
