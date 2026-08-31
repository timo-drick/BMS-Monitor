package de.drick.bmsmonitor.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import de.drick.bmsmonitor.ui.recordings.RecordingsDetailView
import de.drick.bmsmonitor.ui.recordings.RecordingsView
import de.drick.bmsmonitor.ui.theme.BMSMonitorTheme
import de.drick.compose.permission.ManifestPermission
import de.drick.compose.permission.rememberBluetoothState
import de.drick.compose.permission.rememberPermissionState
import de.drick.compose.tilemap.LogSettings
import de.drick.log
import kotlinx.serialization.Serializable

// Navigation keys
@Serializable
data object PermissionRoute : NavKey

@Serializable
data object MainRoute : NavKey

@Serializable
data object ScannerRoute : NavKey

@Serializable
data class BmsDetailRoute(val deviceAddress: String) : NavKey

@Serializable
data object RecordingsRoute : NavKey

@Serializable
data class RecordingDetailRoute(val recordingId: String) : NavKey

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LogSettings.logPlatform = { msg, err ->
            log(msg(), err)
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            BMSMonitorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        modifier = Modifier.safeDrawingPadding(),
                        onFinish = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
fun PreviewBase(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BMSMonitorTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            content = content
        )
    }
}

@Composable
fun PermissionView(
    isBluetoothEnabled: Boolean,
    hasScanPermission: Boolean,
    hasConnectPermission: Boolean,
    hasLocationPermission: Boolean,
    onEnableBluetooth: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(text = "Hello World!")
        Text("Bluetooth is enabled: $isBluetoothEnabled")
        when {
            isBluetoothEnabled.not() -> {
                Button(onClick = onEnableBluetooth) {
                    Text("Enable bluetooth")
                }
            }
            hasScanPermission.not() -> {
                Button(onClick = onRequestPermissions) {
                    Text("Allow scanning for bluetooth devices")
                }
            }
            hasConnectPermission.not() -> {
                Button(onClick = onRequestPermissions) {
                    Text("Allow connecting bluetooth devices")
                }
            }
            hasLocationPermission.not() -> {
                Button(onClick = onRequestPermissions) {
                    Text("Allow fine location permission to record location")
                }
            }
            else -> {
                Text("All permissions granted :-D")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    vm: MainViewModel = viewModel(),
    onFinish: () -> Unit
) {
    val bluetoothState = rememberBluetoothState()

    val scanPermission = if (Build.VERSION.SDK_INT >= 31)
        rememberPermissionState(ManifestPermission.BLUETOOTH_SCAN)
    else
        rememberPermissionState(ManifestPermission.ACCESS_FINE_LOCATION)

    val connectPermission = rememberPermissionState(ManifestPermission.BLUETOOTH_CONNECT)
    val locationPermission = rememberPermissionState(ManifestPermission.ACCESS_FINE_LOCATION)

    val hasAllPermissions = bluetoothState.isEnabled &&
        scanPermission.hasPermission &&
        connectPermission.hasPermission &&
        locationPermission.hasPermission

    val startRoute: NavKey = if (hasAllPermissions) MainRoute else PermissionRoute
    val backStack = rememberNavBackStack(startRoute)

    // When permissions change, navigate accordingly
    LaunchedEffect(hasAllPermissions) {
        if (hasAllPermissions) {
            // If currently on permission screen, navigate to main
            if (backStack.last() is PermissionRoute) {
                backStack.clear()
                backStack.add(MainRoute)
            }
        } else {
            // If permissions lost, go to permission screen
            backStack.clear()
            backStack.add(PermissionRoute)
        }
    }

    // Adaptive layout strategy for recordings list-detail
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
            .copy(horizontalPartitionSpacerSize = 0.dp)
    }
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)

    NavDisplay(
        modifier = modifier,
        backStack = backStack,
        onBack = {
            val current = backStack.lastOrNull()
            if (current is MainRoute || current is PermissionRoute) {
                onFinish()
            } else {
                backStack.removeLastOrNull()
            }
        },
        sceneStrategies = listOf(listDetailStrategy),
        entryProvider = entryProvider {
            entry<PermissionRoute> {
                PermissionView(
                    isBluetoothEnabled = bluetoothState.isEnabled,
                    hasScanPermission = scanPermission.hasPermission,
                    hasConnectPermission = connectPermission.hasPermission,
                    hasLocationPermission = locationPermission.hasPermission,
                    onEnableBluetooth = { bluetoothState.launchEnableBluetoothRequest() },
                    onRequestPermissions = {
                        scanPermission.launchPermissionRequest()
                        connectPermission.launchPermissionRequest()
                        locationPermission.launchPermissionRequest()
                    },
                )
            }
            entry<MainRoute> {
                MainView(
                    markedDevices = vm.markedDevices,
                    onAction = { action ->
                        when (action) {
                            MainUIAction.ShowScan -> backStack.add(ScannerRoute)
                            is MainUIAction.ShowDetails -> backStack.add(BmsDetailRoute(action.deviceAddress))
                            MainUIAction.ShowRecordings -> {
                                vm.refreshRecordings()
                                backStack.add(RecordingsRoute)
                            }
                            MainUIAction.GoBack -> onFinish()
                            else -> vm.action(action)
                        }
                    },
                )
            }
            entry<ScannerRoute> {
                BluetoothLEScannerScreen(
                    onDeviceSelected = { address ->
                        backStack.add(BmsDetailRoute(address))
                    }
                )
            }
            entry<BmsDetailRoute> { key ->
                val deviceAddress = key.deviceAddress
                val isDeviceMarked by remember {
                    derivedStateOf {
                        vm.markedDevices.firstOrNull { it.item.macAddress == deviceAddress } != null
                    }
                }
                val isRecording by vm.isRecording.collectAsState()

                BatteryDetailScreen(
                    deviceAddress = deviceAddress,
                    isMarked = isDeviceMarked,
                    isRecording = isRecording,
                    onAction = { action ->
                        when (action) {
                            MainUIAction.GoBack -> backStack.removeLastOrNull()
                            else -> vm.action(action)
                        }
                    }
                )
            }
            entry<RecordingsRoute>(
                metadata = ListDetailSceneStrategy.listPane(
                    detailPlaceholder = {
                        Text("Select a recording to view details")
                    }
                )
            ) {
                RecordingsView(
                    recordings = vm.recordings,
                    onSelected = { recording ->
                        backStack.add(RecordingDetailRoute(recording.id))
                    },
                    onBack = { backStack.removeLastOrNull() }
                )
            }
            entry<RecordingDetailRoute>(
                metadata = ListDetailSceneStrategy.detailPane()
            ) { key ->
                val recording = remember(key.recordingId, vm.recordings) {
                    vm.recordings.firstOrNull { it.id == key.recordingId }
                }
                if (recording != null) {
                    RecordingsDetailView(
                        recordingInfo = recording,
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
            }
        }
    )
}
