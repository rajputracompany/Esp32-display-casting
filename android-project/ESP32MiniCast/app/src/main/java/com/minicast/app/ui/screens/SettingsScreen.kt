package com.minicast.app.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.bluetooth.DeviceStatus
import com.minicast.app.bluetooth.EyeExpression
import com.minicast.app.settings.MiniCastSettings
import com.minicast.app.ui.components.NothingMicroLabel
import com.minicast.app.ui.components.NothingWidgetCard
import com.minicast.app.ui.theme.LocalNothingPalette
import com.minicast.app.ui.theme.MonoFontFamily
import com.minicast.app.ui.theme.NothingRed
import com.minicast.app.ui.theme.NothingTokens
import com.minicast.app.ui.theme.rememberHapticTick
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: MiniCastSettings,
    deviceStatus: DeviceStatus,
    onUpdateLocal: ((MiniCastSettings) -> MiniCastSettings) -> Unit,
    onUpdateAndSync: ((MiniCastSettings) -> MiniCastSettings) -> Unit,
    onSyncAll: () -> Unit,
    onRequestStatus: () -> Unit
) {
    val palette = LocalNothingPalette.current
    val tick = rememberHapticTick()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NothingMicroLabel("SETTINGS", modifier = Modifier.padding(horizontal = 4.dp))

        // Theme Toggle Card (Black #000000 vs Light #F2F2F2)
        NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    NothingMicroLabel("THEME")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (settings.isDarkTheme) "DARK #000000" else "LIGHT #F2F2F2",
                        fontFamily = MonoFontFamily,
                        fontSize = 13.sp,
                        color = palette.textPrimary
                    )
                }
                Switch(
                    checked = !settings.isDarkTheme,
                    onCheckedChange = { light ->
                        tick()
                        onUpdateLocal { it.copy(isDarkTheme = !light) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = NothingRed,
                        uncheckedThumbColor = palette.textPrimary,
                        uncheckedTrackColor = palette.surfaceElevated,
                        uncheckedBorderColor = palette.border
                    )
                )
            }
        }

        // Device & Default Expression Card
        NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
            NothingMicroLabel("DEVICE")
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = settings.deviceName,
                onValueChange = { v -> onUpdateLocal { it.copy(deviceName = v) } },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.textPrimary,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = NothingRed
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            NothingMicroLabel("DEFAULT EYE")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EyeExpression.entries.chunked(4).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { expr ->
                            val active = settings.defaultExpression == expr
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(NothingTokens.PillRadius))
                                    .clickable {
                                        tick()
                                        onUpdateAndSync { it.copy(defaultExpression = expr) }
                                    },
                                shape = RoundedCornerShape(NothingTokens.PillRadius),
                                color = if (active) palette.textPrimary else palette.surface,
                                border = BorderStroke(NothingTokens.BorderWidth, if (active) palette.textPrimary else palette.border),
                                shadowElevation = 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = expr.name.take(5),
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.sp,
                                        letterSpacing = 1.sp,
                                        color = if (active) palette.background else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hardware Parameters Card
        NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("PARAMETERS")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    OutlinedButton(
                        onClick = {
                            tick()
                            onSyncAll()
                        },
                        shape = RoundedCornerShape(NothingTokens.PillRadius),
                        border = BorderStroke(NothingTokens.BorderWidth, palette.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        NothingMicroLabel("SYNC", color = palette.textPrimary)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            NothingMicroLabel("SPEED ${settings.animationSpeed}/10")
            Slider(
                value = settings.animationSpeed.toFloat(),
                onValueChange = { v -> onUpdateLocal { it.copy(animationSpeed = v.roundToInt().coerceIn(1, 10)) } },
                onValueChangeFinished = onSyncAll,
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = palette.textPrimary, activeTrackColor = palette.textPrimary)
            )

            NothingMicroLabel("SCROLL ${settings.scrollSpeed}/10")
            Slider(
                value = settings.scrollSpeed.toFloat(),
                onValueChange = { v -> onUpdateLocal { it.copy(scrollSpeed = v.roundToInt().coerceIn(1, 10)) } },
                onValueChangeFinished = onSyncAll,
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = palette.textPrimary, activeTrackColor = palette.textPrimary)
            )

            NothingMicroLabel("CONTRAST ${settings.displayContrast}/255")
            Slider(
                value = settings.displayContrast.toFloat(),
                onValueChange = { v -> onUpdateLocal { it.copy(displayContrast = v.roundToInt().coerceIn(10, 255)) } },
                onValueChangeFinished = onSyncAll,
                valueRange = 10f..255f,
                colors = SliderDefaults.colors(thumbColor = palette.textPrimary, activeTrackColor = palette.textPrimary)
            )

            NothingMicroLabel("SLEEP ${settings.sleepTimeoutSec}S")
            Slider(
                value = settings.sleepTimeoutSec.toFloat(),
                onValueChange = { v -> onUpdateLocal { it.copy(sleepTimeoutSec = v.roundToInt().coerceIn(10, 180)) } },
                onValueChangeFinished = onSyncAll,
                valueRange = 10f..180f,
                colors = SliderDefaults.colors(thumbColor = palette.textPrimary, activeTrackColor = palette.textPrimary)
            )

            NothingMicroLabel("DISPLAY ${settings.customDisplayTimeoutSec}S")
            Slider(
                value = settings.customDisplayTimeoutSec.toFloat(),
                onValueChange = { v -> onUpdateLocal { it.copy(customDisplayTimeoutSec = v.roundToInt().coerceIn(5, 120)) } },
                onValueChangeFinished = onSyncAll,
                valueRange = 5f..120f,
                colors = SliderDefaults.colors(thumbColor = palette.textPrimary, activeTrackColor = palette.textPrimary)
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("WAKE ANIM", color = palette.textPrimary)
                Switch(
                    checked = settings.wakeAnimationEnabled,
                    onCheckedChange = { enabled ->
                        tick()
                        onUpdateAndSync { it.copy(wakeAnimationEnabled = enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = NothingRed
                    )
                )
            }
        }

        // Device footer card
        NothingWidgetCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NothingMicroLabel(deviceStatus.state)
                NothingMicroLabel("FW ${deviceStatus.firmwareVersion}")
            }
        }
    }
}
