package com.minicast.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.bluetooth.ConnectionState
import com.minicast.app.bluetooth.DeviceStatus
import com.minicast.app.bluetooth.MiniCastDevice
import com.minicast.app.ui.components.DotGrid5x5
import com.minicast.app.ui.components.DotGridLoader
import com.minicast.app.ui.components.NothingMicroLabel
import com.minicast.app.ui.components.NothingWidgetCard
import com.minicast.app.ui.components.OnboardingSheet
import com.minicast.app.ui.theme.DotMatrixFontFamily
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    connectionState: ConnectionState,
    deviceStatus: DeviceStatus,
    pairedDevices: List<MiniCastDevice>,
    canReconnect: Boolean,
    onRefreshDevices: () -> Unit,
    onConnect: (MiniCastDevice) -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRequestStatus: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()
    var showGuide by remember { mutableStateOf(false) }

    var localClock by remember { mutableStateOf(currentHHmm()) }
    LaunchedEffect(Unit) {
        while (true) {
            localClock = currentHHmm()
            delay(15_000)
        }
    }

    if (showGuide) {
        OnboardingSheet(onDismiss = { showGuide = false })
    }

    val isConnected = connectionState is ConnectionState.Connected
    val isConnecting = connectionState is ConnectionState.Connecting
    val hasError = connectionState is ConnectionState.Error

    val displayedTime = deviceStatus.deviceTime ?: localClock
    val displayedTemp = deviceStatus.temperatureC?.let { "${it}°" } ?: "--°"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MINICAST",
                    fontFamily = DotMatrixFontFamily,
                    fontSize = 20.sp,
                    color = palette.textPrimary
                )
                OutlinedButton(
                    onClick = {
                        tick()
                        showGuide = true
                    },
                    shape = RoundedCornerShape(NothingTokens.PillRadius),
                    border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    NothingMicroLabel("GUIDE", color = palette.textPrimary)
                }
            }
        }

        // Staggered Widget Row 1: Dot-Grid Link Card + Kolkata Weather Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NothingWidgetCard(
                    modifier = Modifier
                        .weight(1.1f)
                        .height(148.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        NothingMicroLabel("LINK")
                        NothingMicroLabel(
                            text = if (deviceStatus.isSleeping) "SLEEP" else "AWAKE",
                            color = if (isConnected) palette.textPrimary else palette.textMuted
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        DotGrid5x5(
                            isConnected = isConnected,
                            isConnecting = isConnecting,
                            hasError = hasError,
                            size = 44.dp
                        )
                        Text(
                            text = when (connectionState) {
                                is ConnectionState.Connected -> "ONLINE"
                                is ConnectionState.Connecting -> "PAIRING"
                                is ConnectionState.Error -> "RETRY"
                                ConnectionState.Disconnected -> "IDLE"
                            },
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            color = if (hasError) NothingRed else palette.textPrimary
                        )
                    }
                }

                NothingWidgetCard(
                    modifier = Modifier
                        .weight(0.9f)
                        .padding(top = 12.dp)
                        .height(136.dp)
                ) {
                    NothingMicroLabel("KOLKATA")
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = displayedTemp,
                        fontFamily = DotMatrixFontFamily,
                        fontSize = 36.sp,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    NothingMicroLabel(
                        text = if (deviceStatus.temperatureC != null) "LIVE C" else "WAIT TEMP"
                    )
                }
            }
        }

        // Big Dot-Font Clock Widget
        item {
            NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NothingMicroLabel(
                        text = if (deviceStatus.deviceTime != null) "ESP32 CLOCK" else "LOCAL CLOCK"
                    )
                    OutlinedButton(
                        onClick = {
                            tick()
                            onRequestStatus()
                        },
                        shape = RoundedCornerShape(NothingTokens.PillRadius),
                        border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        NothingMicroLabel("STATUS", color = palette.textPrimary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = displayedTime,
                    fontFamily = DotMatrixFontFamily,
                    fontSize = 54.sp,
                    color = palette.textPrimary,
                    maxLines = 1
                )
            }
        }

        // Large Circular Connect Button
        item {
            val circleFill by animateColorAsState(
                targetValue = when {
                    isConnected -> palette.surface
                    isConnecting -> palette.surface
                    else -> NothingRed
                },
                animationSpec = tween(NothingTokens.MotionNormalMs),
                label = "connectFill"
            )
            val circleBorder = if (isConnected || isConnecting) palette.border else NothingRed
            val circleTextColor = if (isConnected || isConnecting) palette.textPrimary else palette.onAccent

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(134.dp)
                        .clip(CircleShape)
                        .clickable {
                            tick()
                            when {
                                isConnected -> onDisconnect()
                                hasError && canReconnect -> onReconnect()
                                pairedDevices.isNotEmpty() -> {
                                    val preferred = pairedDevices.firstOrNull { it.isMiniCastMatch } ?: pairedDevices.first()
                                    onConnect(preferred)
                                }
                                else -> onRefreshDevices()
                            }
                        },
                    shape = CircleShape,
                    color = circleFill,
                    border = BorderStroke(NothingTokens.BorderWidth, circleBorder),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isConnecting) {
                            DotGridLoader(active = true, size = 36.dp)
                            Spacer(Modifier.height(8.dp))
                            NothingMicroLabel("LINKING", color = circleTextColor)
                        } else {
                            Text(
                                text = when {
                                    isConnected -> "DISCONNECT"
                                    hasError && canReconnect -> "RECONNECT"
                                    else -> "CONNECT"
                                },
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = circleTextColor
                            )
                            if (connectionState is ConnectionState.Connected) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = connectionState.device.name,
                                    fontSize = 11.sp,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Paired Devices Widget Card
        if (!isConnected) {
            item {
                NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NothingMicroLabel("PAIRED NODES")
                        OutlinedButton(
                            onClick = {
                                tick()
                                onRefreshDevices()
                            },
                            shape = RoundedCornerShape(NothingTokens.PillRadius),
                            border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            NothingMicroLabel("SCAN", color = palette.textPrimary)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (pairedDevices.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DotGridLoader(active = false, size = 32.dp)
                            NothingMicroLabel("NO DEVICES", color = palette.textMuted)
                        }
                    }
                }
            }

            items(pairedDevices) { device ->
                NothingWidgetCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(NothingTokens.CardRadius))
                        .clickable {
                            tick()
                            onConnect(device)
                        },
                    borderColor = if (device.isMiniCastMatch) palette.textPrimary else palette.border,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = device.name,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = device.address,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = palette.textMuted
                            )
                        }
                        NothingMicroLabel(
                            text = if (device.isMiniCastMatch) "PAIR" else "LINK",
                            color = if (device.isMiniCastMatch) NothingRed else palette.textMuted
                        )
                    }
                }
            }
        }
    }
}

private fun currentHHmm(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
