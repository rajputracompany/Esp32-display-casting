package com.minicast.app.eye

import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.bluetooth.BluetoothService
import com.minicast.app.bluetooth.EyeExpression
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class EyeController(
    private val btService: BluetoothService
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _selectedExpression = MutableStateFlow(EyeExpression.NEUTRAL)
    val selectedExpression: StateFlow<EyeExpression> = _selectedExpression.asStateFlow()

    private val _gazeDirection = MutableStateFlow(0f) // -1 left, 0 center, +1 right
    val gazeDirection: StateFlow<Float> = _gazeDirection.asStateFlow()

    private val _isSleeping = MutableStateFlow(false)
    val isSleeping: StateFlow<Boolean> = _isSleeping.asStateFlow()

    private val _isIdleEnabled = MutableStateFlow(true)
    val isIdleEnabled: StateFlow<Boolean> = _isIdleEnabled.asStateFlow()

    private val _blinkTrigger = MutableStateFlow(0)
    val blinkTrigger: StateFlow<Int> = _blinkTrigger.asStateFlow()

    private val _wakeTrigger = MutableStateFlow(0)
    val wakeTrigger: StateFlow<Int> = _wakeTrigger.asStateFlow()

    init {
        scope.launch {
            btService.deviceStatus.collectLatest { status ->
                _isSleeping.value = status.state == "LOW_POWER_SLEEP" || status.state == "SLEEP_ANIMATION"
                // Sync active expression from ESP32 telemetry unless actively transitioning into sleep
                if (status.state == "IDLE_EYE") {
                    _selectedExpression.value = status.expression
                }
            }
        }
    }

    suspend fun selectExpression(expression: EyeExpression): Boolean {
        _isSleeping.value = false
        _selectedExpression.value = expression
        return btService.sendCommand(BluetoothProtocol.cmdEyeExpression(expression))
    }

    suspend fun triggerBlink(): Boolean {
        _isSleeping.value = false
        _blinkTrigger.value += 1
        return btService.sendCommand(BluetoothProtocol.cmdEyeBlink())
    }

    suspend fun lookLeft(): Boolean {
        _isSleeping.value = false
        _gazeDirection.value = -0.9f
        return btService.sendCommand(BluetoothProtocol.cmdLookLeft())
    }

    suspend fun lookRight(): Boolean {
        _isSleeping.value = false
        _gazeDirection.value = 0.9f
        return btService.sendCommand(BluetoothProtocol.cmdLookRight())
    }

    suspend fun lookCenter(): Boolean {
        _isSleeping.value = false
        _gazeDirection.value = 0f
        return btService.sendCommand(BluetoothProtocol.cmdLookCenter())
    }

    suspend fun activateSleep(): Boolean {
        _isSleeping.value = true
        return btService.sendCommand(BluetoothProtocol.cmdEyeSleep())
    }

    suspend fun wakeUp(): Boolean {
        _isSleeping.value = false
        _wakeTrigger.value += 1
        return btService.sendCommand(BluetoothProtocol.cmdEyeWake())
    }

    suspend fun enableIdle(): Boolean {
        _isSleeping.value = false
        _isIdleEnabled.value = true
        return btService.sendCommand(BluetoothProtocol.cmdEyeIdle())
    }

    suspend fun setAnimationSpeed(speed1to10: Int): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdConfig("SPEED", speed1to10.coerceIn(1, 10).toString()))

    suspend fun setSleepTimeoutSeconds(seconds: Int): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdConfig("SLEEP_MS", (seconds * 1000).toString()))
}
