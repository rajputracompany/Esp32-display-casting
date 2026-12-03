package com.minicast.app.settings

import android.content.Context
import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.bluetooth.BluetoothService
import com.minicast.app.bluetooth.FaceMood
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MiniCastSettings(
    val deviceName: String = "ESP32-MiniCast",
    val isDarkTheme: Boolean = true,
    val sleepTimeoutSec: Int = 45,
    val customDisplayTimeoutSec: Int = 20,
    val wakeAnimationEnabled: Boolean = true,
    val defaultFace: FaceMood = FaceMood.HAPPY,
    val animationSpeed: Int = 6,
    val displayContrast: Int = 200,
    val scrollSpeed: Int = 3
)

class SettingsManager(
    context: Context,
    private val btService: BluetoothService
) {
    private val prefs = context.getSharedPreferences("minicast_prefs", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<MiniCastSettings> = _settings.asStateFlow()

    private fun load(): MiniCastSettings {
        val faceName = prefs.getString("default_face", "happy") ?: "happy"
        val face = FaceMood.entries.find { it.wireName.equals(faceName, ignoreCase = true) } ?: FaceMood.HAPPY
        return MiniCastSettings(
            deviceName = prefs.getString("device_name", "ESP32-MiniCast") ?: "ESP32-MiniCast",
            isDarkTheme = prefs.getBoolean("dark_theme", true),
            sleepTimeoutSec = prefs.getInt("sleep_timeout", 45).coerceIn(10, 180),
            customDisplayTimeoutSec = prefs.getInt("display_timeout", 20).coerceIn(5, 120),
            wakeAnimationEnabled = prefs.getBoolean("wake_anim", true),
            defaultFace = face,
            animationSpeed = prefs.getInt("anim_speed", 6).coerceIn(1, 10),
            displayContrast = prefs.getInt("contrast", 200).coerceIn(10, 255),
            scrollSpeed = prefs.getInt("scroll_speed", 3).coerceIn(1, 10)
        )
    }

    private fun persist(next: MiniCastSettings) {
        prefs.edit()
            .putString("device_name", next.deviceName)
            .putBoolean("dark_theme", next.isDarkTheme)
            .putInt("sleep_timeout", next.sleepTimeoutSec)
            .putInt("display_timeout", next.customDisplayTimeoutSec)
            .putBoolean("wake_anim", next.wakeAnimationEnabled)
            .putString("default_face", next.defaultFace.wireName)
            .putInt("anim_speed", next.animationSpeed)
            .putInt("contrast", next.displayContrast)
            .putInt("scroll_speed", next.scrollSpeed)
            .apply()
    }

    fun updateLocal(transform: (MiniCastSettings) -> MiniCastSettings): MiniCastSettings {
        val next = transform(_settings.value)
        _settings.value = next
        persist(next)
        return next
    }

    suspend fun updateAndSync(transform: (MiniCastSettings) -> MiniCastSettings) {
        val prev = _settings.value
        val next = updateLocal(transform)
        if (!btService.isConnected()) return

        if (next.sleepTimeoutSec != prev.sleepTimeoutSec) {
            btService.sendCommand(BluetoothProtocol.cmdConfig("SLEEP_MS", (next.sleepTimeoutSec * 1000).toString()))
        }
        if (next.customDisplayTimeoutSec != prev.customDisplayTimeoutSec) {
            btService.sendCommand(BluetoothProtocol.cmdConfig("DISPLAY_MS", (next.customDisplayTimeoutSec * 1000).toString()))
        }
        if (next.animationSpeed != prev.animationSpeed) {
            btService.sendCommand(BluetoothProtocol.cmdConfig("SPEED", next.animationSpeed.toString()))
        }
        if (next.scrollSpeed != prev.scrollSpeed) {
            btService.sendCommand(BluetoothProtocol.cmdConfig("SCROLL_SPEED", next.scrollSpeed.toString()))
        }
        if (next.displayContrast != prev.displayContrast) {
            btService.sendCommand(BluetoothProtocol.cmdConfig("CONTRAST", next.displayContrast.toString()))
        }
        if (next.wakeAnimationEnabled != prev.wakeAnimationEnabled) {
            btService.sendCommand(BluetoothProtocol.cmdConfig("WAKE_ANIM", if (next.wakeAnimationEnabled) "1" else "0"))
        }
    }

    suspend fun syncAllToDevice() {
        if (!btService.isConnected()) return
        val cur = _settings.value
        btService.sendCommand(BluetoothProtocol.cmdConfig("SLEEP_MS", (cur.sleepTimeoutSec * 1000).toString()))
        btService.sendCommand(BluetoothProtocol.cmdConfig("DISPLAY_MS", (cur.customDisplayTimeoutSec * 1000).toString()))
        btService.sendCommand(BluetoothProtocol.cmdConfig("SPEED", cur.animationSpeed.toString()))
        btService.sendCommand(BluetoothProtocol.cmdConfig("SCROLL_SPEED", cur.scrollSpeed.toString()))
        btService.sendCommand(BluetoothProtocol.cmdConfig("CONTRAST", cur.displayContrast.toString()))
        btService.sendCommand(BluetoothProtocol.cmdConfig("WAKE_ANIM", if (cur.wakeAnimationEnabled) "1" else "0"))
    }
}
