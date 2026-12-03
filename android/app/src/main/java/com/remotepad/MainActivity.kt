package com.remotepad

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.remotepad.core.layouts.DefaultPresets
import com.remotepad.core.layouts.Layout
import com.remotepad.core.layouts.LayoutPersistence
import com.remotepad.core.layouts.LayoutShareCodec
import com.remotepad.core.layouts.SavedHost
import com.remotepad.core.navigation.NavigationStack
import com.remotepad.core.network.DiscoveredHost
import com.remotepad.core.network.LanDiscoveryClient
import com.remotepad.core.network.PairUriParser
import com.remotepad.core.network.RemotePadClient
import com.remotepad.core.sensors.GyroSteeringController
import com.remotepad.core.storage.RemotePadDatabase
import com.remotepad.design.RemotePadTheme
import com.remotepad.ui.screens.GamepadPlayScreen
import com.remotepad.ui.screens.GyroSteeringScreen
import com.remotepad.ui.screens.HomeScreen
import com.remotepad.ui.screens.LayoutEditorScreen
import com.remotepad.ui.screens.LayoutLibraryScreen
import com.remotepad.ui.screens.ManualConnectModal
import com.remotepad.ui.screens.QuickMenuOverlay
import com.remotepad.ui.screens.SettingsScreen
import com.remotepad.ui.screens.ShareImportLayoutSheet
import com.remotepad.ui.screens.UsbConnectSheet
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data class ManualConnect(
        val ip: String = "",
        val port: Int = 47901,
        val name: String = "",
        val pin: String = ""
    ) : ScreenRoute
    data object UsbConnect : ScreenRoute
    data object Play : ScreenRoute
    data object Layouts : ScreenRoute
    data class Editor(val layout: Layout) : ScreenRoute
    data class ShareImport(val shareLayout: Layout? = null, val importUrl: String? = null) : ScreenRoute
    data object AppSettingsRoute : ScreenRoute
}

class MainActivity : ComponentActivity() {
    private lateinit var db: RemotePadDatabase
    private lateinit var client: RemotePadClient
    private lateinit var gyro: GyroSteeringController
    private val discovery = LanDiscoveryClient()
    private val incomingUriState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = RemotePadDatabase(this)
        val deviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID) ?: UUID.randomUUID().toString()
        client = RemotePadClient(clientId = deviceId, deviceName = "${Build.MANUFACTURER} ${Build.MODEL}")
        gyro = GyroSteeringController(this)
        handleIncomingIntent(intent)

        setContent {
            RemotePadTheme {
                val scope = rememberCoroutineScope()
                val status by client.status.collectAsState()

                var layouts by remember { mutableStateOf(db.getAllLayouts()) }
                var activeLayout by remember { mutableStateOf(LayoutPersistence.resolveActiveLayout(layouts)) }

                fun activateAndPersistLayout(target: Layout) {
                    db.setDefaultLayout(target.id)
                    layouts = db.getAllLayouts()
                    activeLayout = layouts.firstOrNull { it.id == target.id } ?: target.copy(isDefault = true)
                }
                var appSettings by remember { mutableStateOf(db.getSettings()) }
                var recentHosts by remember { mutableStateOf(db.getRecentHosts()) }
                var discoveredHosts by remember { mutableStateOf<List<DiscoveredHost>>(emptyList()) }
                var isScanning by remember { mutableStateOf(false) }
                var isConnecting by remember { mutableStateOf(false) }
                var manualConnectError by remember { mutableStateOf<String?>(null) }
                var showQuickMenu by remember { mutableStateOf(false) }
                var backStack by remember { mutableStateOf<List<ScreenRoute>>(listOf(ScreenRoute.Home)) }
                val route = backStack.last()

                fun navigateTo(target: ScreenRoute) {
                    backStack = NavigationStack.push(backStack, target)
                }

                fun navigateBack() {
                    backStack = NavigationStack.pop(backStack)
                }

                fun replaceTop(target: ScreenRoute) {
                    backStack = NavigationStack.replaceTop(backStack, target)
                }

                fun resetToHome() {
                    backStack = NavigationStack.resetTo(ScreenRoute.Home)
                }

                BackHandler(enabled = showQuickMenu || NavigationStack.canPop(backStack)) {
                    if (showQuickMenu) {
                        showQuickMenu = false
                    } else {
                        if (route is ScreenRoute.ManualConnect) {
                            manualConnectError = null
                        }
                        navigateBack()
                    }
                }

                var steerAngleDeg by remember { mutableFloatStateOf(0f) }
                var steerAxis by remember { mutableStateOf<Short>(0) }

                val incomingUri by incomingUriState
                LaunchedEffect(incomingUri) {
                    val uri = incomingUri ?: return@LaunchedEffect
                    when {
                        uri.startsWith("remotepad://layout/") -> {
                            navigateTo(ScreenRoute.ShareImport(shareLayout = null, importUrl = uri))
                        }
                        uri.startsWith("remotepad://pair") -> {
                            PairUriParser.parse(uri).onSuccess { parsed ->
                                manualConnectError = null
                                navigateTo(ScreenRoute.ManualConnect(ip = parsed.ip, port = parsed.port, pin = parsed.pin))
                            }.onFailure { err ->
                                manualConnectError = err.message
                                navigateTo(ScreenRoute.ManualConnect())
                            }
                        }
                    }
                    incomingUriState.value = null
                }

                // Forward PC rumble feedback to phone vibrator
                LaunchedEffect(Unit) {
                    client.rumbleEvents.collect { ev ->
                        if (appSettings.hapticsEnabled) {
                            vibrateForRumble(ev.largeMotor, ev.smallMotor, ev.durationMs)
                        }
                    }
                }

                // Orientation, keep-awake, and gyro registration for Play/Editor screens
                val isLandscapeScreen = route is ScreenRoute.Play || route is ScreenRoute.Editor
                DisposableEffect(isLandscapeScreen, activeLayout.id, appSettings) {
                    requestedOrientation = if (isLandscapeScreen) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                    if (isLandscapeScreen && appSettings.keepScreenAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    if (route is ScreenRoute.Play && appSettings.immersiveMode) {
                        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }

                    if (route is ScreenRoute.Play && activeLayout.gyroEnabled) {
                        gyro.maxAngleDeg = activeLayout.gyroMaxAngleDeg
                        gyro.deadzoneDeg = appSettings.gyroDeadzoneDeg
                        gyro.sensitivity = appSettings.gyroSensitivity
                        gyro.invert = appSettings.gyroInvert
                        gyro.start { deg, axis ->
                            steerAngleDeg = deg
                            steerAxis = axis
                        }
                    } else {
                        gyro.stop()
                    }
                    onDispose { gyro.stop() }
                }

                fun runWifiScan() {
                    scope.launch {
                        isScanning = true
                        discoveredHosts = discovery.discover(deviceId)
                        isScanning = false
                    }
                }

                LaunchedEffect(Unit) { runWifiScan() }

                when (val current = route) {
                    ScreenRoute.Home -> HomeScreen(
                        status = status,
                        discoveredHosts = discoveredHosts,
                        recentHosts = recentHosts,
                        isScanning = isScanning,
                        activeLayout = activeLayout,
                        onScanWifi = ::runWifiScan,
                        onSelectWifiHost = { name, ip, port ->
                            navigateTo(ScreenRoute.ManualConnect(ip = ip, port = port, name = name))
                        },
                        onOpenManualConnect = { navigateTo(ScreenRoute.ManualConnect()) },
                        onOpenUsbConnect = { navigateTo(ScreenRoute.UsbConnect) },
                        onOpenPlay = { navigateTo(ScreenRoute.Play) },
                        onOpenLayouts = { navigateTo(ScreenRoute.Layouts) },
                        onOpenSettings = { navigateTo(ScreenRoute.AppSettingsRoute) }
                    )

                    is ScreenRoute.ManualConnect -> ManualConnectModal(
                        initialIp = current.ip,
                        initialPort = current.port,
                        initialName = current.name,
                        initialPin = current.pin,
                        isConnecting = isConnecting,
                        connectionError = manualConnectError,
                        onConnect = { ip, port, pin, name ->
                            scope.launch {
                                isConnecting = true
                                manualConnectError = null
                                val res = client.connect(ip, port, pin, name, "wifi", appSettings.preferredSlot)
                                isConnecting = false
                                if (res.isSuccess) {
                                    db.upsertHost(SavedHost(ip, name, ip, port, 47902))
                                    recentHosts = db.getRecentHosts()
                                    replaceTop(ScreenRoute.Play)
                                } else {
                                    manualConnectError = res.exceptionOrNull()?.message ?: "Pairing failed"
                                }
                            }
                        },
                        onBack = {
                            manualConnectError = null
                            navigateBack()
                        }
                    )

                    ScreenRoute.UsbConnect -> UsbConnectSheet(
                        onConnectUsb = { port, pin ->
                            scope.launch {
                                val res = client.connect("127.0.0.1", port, pin, "USB Windows PC", "usb", appSettings.preferredSlot)
                                if (res.isSuccess) replaceTop(ScreenRoute.Play) else resetToHome()
                            }
                        },
                        onBack = { navigateBack() }
                    )

                    ScreenRoute.Play -> {
                        if (activeLayout.gyroEnabled) {
                            GyroSteeringScreen(
                                layout = activeLayout,
                                status = status,
                                settings = appSettings,
                                sensorAvailable = gyro.isSensorAvailable,
                                steeringAngleDeg = steerAngleDeg,
                                gyroSteerAxis = steerAxis,
                                onRecenter = { gyro.recenter() },
                                onPacketUpdate = { client.sendInputFrame(it) },
                                onOpenQuickMenu = { showQuickMenu = true },
                                onRetryReconnect = { client.retryLast() },
                                onBackHome = { resetToHome() }
                            )
                        } else {
                            GamepadPlayScreen(
                                layout = activeLayout,
                                status = status,
                                settings = appSettings,
                                gyroSteerAxis = 0,
                                onPacketUpdate = { client.sendInputFrame(it) },
                                onOpenQuickMenu = { showQuickMenu = true },
                                onRetryReconnect = { client.retryLast() },
                                onBackHome = { resetToHome() }
                            )
                        }

                        if (showQuickMenu) {
                            QuickMenuOverlay(
                                layouts = layouts,
                                activeLayout = activeLayout,
                                settings = appSettings,
                                onSelectLayout = { activateAndPersistLayout(it) },
                                onRecenterGyro = { gyro.recenter() },
                                onToggleHaptics = { enabled ->
                                    appSettings = appSettings.copy(hapticsEnabled = enabled)
                                    db.saveSettings(appSettings)
                                },
                                onOpenEditor = {
                                    showQuickMenu = false
                                    navigateTo(ScreenRoute.Editor(it))
                                },
                                onDisconnect = {
                                    showQuickMenu = false
                                    client.disconnect()
                                    resetToHome()
                                },
                                onClose = { showQuickMenu = false }
                            )
                        }
                    }

                    ScreenRoute.Layouts -> LayoutLibraryScreen(
                        layouts = layouts,
                        activeLayoutId = activeLayout.id,
                        onActivateLayout = {
                            activateAndPersistLayout(it)
                            navigateTo(ScreenRoute.Play)
                        },
                        onCreateNew = {
                            val newId = "custom-" + UUID.randomUUID().toString().take(8)
                            navigateTo(ScreenRoute.Editor(Layout(id = newId, name = "My Custom Pad", category = "custom")))
                        },
                        onDuplicateLayout = { src ->
                            val newId = "custom-" + UUID.randomUUID().toString().take(8)
                            val copy = src.copy(
                                id = newId,
                                name = "${src.name} Copy",
                                category = "custom",
                                isDefault = false,
                                controls = src.controls.mapIndexed { idx, c -> c.copy(id = "$newId-c$idx", layoutId = newId) }
                            )
                            db.saveLayout(copy)
                            layouts = db.getAllLayouts()
                        },
                        onEditLayout = { navigateTo(ScreenRoute.Editor(it)) },
                        onShareLayout = { navigateTo(ScreenRoute.ShareImport(shareLayout = it)) },
                        onOpenImport = { navigateTo(ScreenRoute.ShareImport(shareLayout = null)) },
                        onDeleteLayout = { target ->
                            db.deleteLayout(target.id)
                            var refreshed = db.getAllLayouts()
                            if (activeLayout.id == target.id || refreshed.none { it.isDefault }) {
                                val fallback = LayoutPersistence.resolveActiveLayout(refreshed)
                                db.setDefaultLayout(fallback.id)
                                refreshed = db.getAllLayouts()
                                activeLayout = LayoutPersistence.resolveActiveLayout(refreshed, fallback)
                            }
                            layouts = refreshed
                        },
                        onBack = { navigateBack() }
                    )

                    is ScreenRoute.Editor -> LayoutEditorScreen(
                        initialLayout = current.layout,
                        onSave = { saved ->
                            val toSave = saved.copy(isDefault = true)
                            db.saveLayout(toSave)
                            layouts = db.getAllLayouts()
                            activeLayout = layouts.firstOrNull { it.id == toSave.id } ?: toSave
                            navigateBack()
                        },
                        onCancel = { navigateBack() }
                    )

                    is ScreenRoute.ShareImport -> ShareImportLayoutSheet(
                        layoutToShare = current.shareLayout,
                        initialImportUrl = current.importUrl,
                        onImportSaved = { decoded, url ->
                            val toSave = decoded.copy(isDefault = true)
                            db.saveLayout(toSave)
                            db.recordSharedHistory(toSave.id, "imported", url, LayoutShareCodec.payloadHash(url))
                            layouts = db.getAllLayouts()
                            activeLayout = layouts.firstOrNull { it.id == toSave.id } ?: toSave
                        },
                        onExportRecorded = { layout, url ->
                            db.recordSharedHistory(layout.id, "exported", url, LayoutShareCodec.payloadHash(url))
                        },
                        onBack = { navigateBack() }
                    )

                    ScreenRoute.AppSettingsRoute -> SettingsScreen(
                        initial = appSettings,
                        onSave = { next ->
                            appSettings = next
                            db.saveSettings(next)
                        },
                        onBack = { navigateBack() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.dataString ?: return
        if (data.startsWith("remotepad://layout/") || data.startsWith("remotepad://pair")) {
            incomingUriState.value = data
        }
    }

    private fun vibrateForRumble(largeMotor: Int, smallMotor: Int, durationMs: Int) {
        val amp = maxOf(largeMotor, smallMotor).coerceIn(1, 255)
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vib.vibrate(VibrationEffect.createOneShot(durationMs.toLong().coerceIn(30L, 400L), amp))
    }

    override fun onDestroy() {
        client.disconnect()
        gyro.stop()
        super.onDestroy()
    }
}
