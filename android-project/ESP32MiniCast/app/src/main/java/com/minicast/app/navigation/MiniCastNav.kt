package com.minicast.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.minicast.app.bluetooth.BluetoothManager
import com.minicast.app.bluetooth.BluetoothService
import com.minicast.app.bluetooth.ConnectionState
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.display.DisplayController
import com.minicast.app.eye.ExpressionManager
import com.minicast.app.eye.EyeController
import com.minicast.app.settings.SettingsManager
import com.minicast.app.ui.screens.DisplayStudioScreen
import com.minicast.app.ui.screens.EyeControlScreen
import com.minicast.app.ui.screens.HomeScreen
import com.minicast.app.ui.screens.SettingsScreen
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick
import kotlinx.coroutines.launch

sealed class Route(val path: String, val label: String) {
    data object Home : Route("home", "HOME")
    data object Eyes : Route("eyes", "EYES")
    data object Studio : Route("studio", "STUDIO")
    data object Settings : Route("settings", "SET")
}

@Composable
fun MiniCastNav(
    btManager: BluetoothManager,
    btService: BluetoothService,
    eyeController: EyeController,
    expressionManager: ExpressionManager,
    displayController: DisplayController,
    settingsManager: SettingsManager,
    onRequestBluetoothPermissions: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    val connectionState by btService.connectionState.collectAsState()
    val deviceStatus by btService.deviceStatus.collectAsState()
    val pairedDevices by btManager.pairedDevices.collectAsState()
    val selectedExpression by eyeController.selectedExpression.collectAsState()
    val gazeDirection by eyeController.gazeDirection.collectAsState()
    val isSleeping by eyeController.isSleeping.collectAsState()
    val isIdleEnabled by eyeController.isIdleEnabled.collectAsState()
    val blinkTrigger by eyeController.blinkTrigger.collectAsState()
    val settings by settingsManager.settings.collectAsState()
    val transferState by displayController.bitmapTransfer.transferState.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val routes = listOf(Route.Home, Route.Eyes, Route.Studio, Route.Settings)

    Scaffold(
        containerColor = palette.background,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(thickness = NothingTokens.BorderWidth, color = palette.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    routes.forEach { route ->
                        val active = currentRoute == route.path
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    tick()
                                    navController.navigate(route.path) {
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NavLineIcon(
                                route = route,
                                color = if (active) palette.textPrimary else palette.textMuted
                            )
                            Text(
                                text = route.label,
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                letterSpacing = 1.4.sp,
                                color = if (active) palette.textPrimary else palette.textMuted,
                                maxLines = 1
                            )
                            Box(modifier = Modifier.height(4.dp), contentAlignment = Alignment.Center) {
                                if (active) {
                                    Canvas(modifier = Modifier.size(4.dp)) {
                                        drawCircle(color = NothingRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Home.path,
            enterTransition = { fadeIn(tween(NothingTokens.MotionFastMs)) },
            exitTransition = { fadeOut(tween(NothingTokens.MotionFastMs)) },
            modifier = Modifier
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            composable(Route.Home.path) {
                HomeScreen(
                    connectionState = connectionState,
                    deviceStatus = deviceStatus,
                    pairedDevices = pairedDevices,
                    selectedExpression = selectedExpression,
                    isSleeping = isSleeping,
                    blinkTrigger = blinkTrigger,
                    animationSpeed = settings.animationSpeed,
                    canReconnect = btService.lastDevice != null,
                    onRefreshDevices = {
                        onRequestBluetoothPermissions()
                        btManager.refreshPairedDevices()
                    },
                    onConnect = { btService.connect(it) },
                    onReconnect = { btService.reconnect() },
                    onDisconnect = { btService.disconnect() },
                    onQuickBlink = { scope.launch { eyeController.triggerBlink() } },
                    onQuickHappy = { scope.launch { eyeController.selectExpression(EyeExpression.HAPPY) } },
                    onQuickWake = { scope.launch { eyeController.triggerWake() } },
                    onQuickSleep = { scope.launch { eyeController.triggerSleep() } },
                    onRequestStatus = { scope.launch { eyeController.requestStatus() } }
                )
            }
            composable(Route.Eyes.path) {
                EyeControlScreen(
                    presets = expressionManager.allExpressions,
                    selectedExpression = selectedExpression,
                    gazeDirection = gazeDirection,
                    isSleeping = isSleeping,
                    isIdleEnabled = isIdleEnabled,
                    blinkTrigger = blinkTrigger,
                    animationSpeed = settings.animationSpeed,
                    onSelectExpression = { expr -> scope.launch { eyeController.selectExpression(expr) } },
                    onLookLeft = { scope.launch { eyeController.lookLeft() } },
                    onLookCenter = { scope.launch { eyeController.lookCenter() } },
                    onLookRight = { scope.launch { eyeController.lookRight() } },
                    onBlink = { scope.launch { eyeController.triggerBlink() } },
                    onWake = { scope.launch { eyeController.triggerWake() } },
                    onSleep = { scope.launch { eyeController.triggerSleep() } },
                    onToggleIdle = { scope.launch { eyeController.setIdleMode(!isIdleEnabled) } },
                    onSpeedChanged = { spd ->
                        scope.launch {
                            settingsManager.updateAndSync { it.copy(animationSpeed = spd) }
                        }
                    }
                )
            }
            composable(Route.Studio.path) {
                DisplayStudioScreen(
                    isConnected = connectionState is ConnectionState.Connected,
                    scrollSpeed = settings.scrollSpeed,
                    transferState = transferState,
                    onSendText = { txt, align -> scope.launch { displayController.sendStaticText(txt, align) } },
                    onSendScroll = { txt, spd -> scope.launch { displayController.sendScrollingText(txt, spd) } },
                    onClearScreen = { scope.launch { displayController.clearScreen() } },
                    onSendBitmap = { bytes -> scope.launch { displayController.sendPackedBitmap(bytes) } },
                    onStartAnim = { anim -> scope.launch { displayController.startBuiltinAnimation(anim) } },
                    onStopAnim = { scope.launch { displayController.stopBuiltinAnimation() } }
                )
            }
            composable(Route.Settings.path) {
                SettingsScreen(
                    settings = settings,
                    deviceStatus = deviceStatus,
                    onUpdateLocal = { transform -> settingsManager.updateLocal(transform) },
                    onUpdateAndSync = { transform -> scope.launch { settingsManager.updateAndSync(transform) } },
                    onSyncAll = { scope.launch { settingsManager.syncAllToDevice() } },
                    onRequestStatus = { scope.launch { eyeController.requestStatus() } }
                )
            }
        }
    }
}

@Composable
private fun NavLineIcon(route: Route, color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        when (route) {
            Route.Home -> {
                val r = 2.dp.toPx()
                drawCircle(color, r, Offset(w * 0.25f, h * 0.25f))
                drawCircle(color, r, Offset(w * 0.75f, h * 0.25f))
                drawCircle(color, r, Offset(w * 0.25f, h * 0.75f))
                drawCircle(color, r, Offset(w * 0.75f, h * 0.75f))
            }
            Route.Eyes -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(1.dp.toPx(), 3.dp.toPx()),
                    size = Size(w - 2.dp.toPx(), h - 6.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = stroke
                )
                drawCircle(color, 1.5.dp.toPx(), Offset(w * 0.36f, h * 0.5f))
                drawCircle(color, 1.5.dp.toPx(), Offset(w * 0.64f, h * 0.5f))
            }
            Route.Studio -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                    size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = stroke
                )
                drawCircle(color, 1.8.dp.toPx(), Offset(w * 0.38f, h * 0.42f))
                drawLine(color, Offset(3.dp.toPx(), h * 0.78f), Offset(w * 0.62f, h * 0.52f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(w * 0.62f, h * 0.52f), Offset(w - 3.dp.toPx(), h * 0.78f), stroke.width, StrokeCap.Round)
            }
            Route.Settings -> {
                drawCircle(color, w * 0.36f, Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawCircle(color, 1.8.dp.toPx(), Offset(w * 0.5f, h * 0.5f))
            }
        }
    }
}
