package com.minicast.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minicast.app.bluetooth.DeviceStatus
import com.minicast.app.settings.MiniCastSettings
import com.minicast.app.ui.components.NothingMicroLabel
import com.minicast.app.ui.components.NothingWidgetCard
import com.minicast.app.ui.theme.DotMatrixFontFamily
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
    onShowClock: () -> Unit,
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

        // Clock Action Card -> Sends SHOWTIME
        NothingWidgetCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    NothingMicroLabel("OLED CLOCK")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = deviceStatus.deviceTime ?: "--:--",
                        fontFamily = DotMatrixFontFamily,
                        fontSize = 26.sp,
                        color = palette.textPrimary
                    )
                }
                Button(
                    onClick = {
                        tick()
                        onShowClock()
                    },
                    shape = RoundedCornerShape(NothingTokens.PillRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NothingRed,
                        contentColor = palette.onAccent
                    ),
                    elevation = null,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    NothingMicroLabel("CLOCK", color = palette.onAccent)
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
                NothingMicroLabel("HARDWARE")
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

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingMicroLabel("WAKE ANIMATION", color = palette.textPrimary)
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

        // Device telemetry footer card
        NothingWidgetCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NothingMicroLabel(settings.deviceName)
                NothingMicroLabel("FW ${deviceStatus.firmwareVersion}")
            }
        }
    }
}
