package com.minicast.app.eye

import com.minicast.app.bluetooth.BluetoothProtocol
import com.minicast.app.bluetooth.BluetoothService
import com.minicast.app.bluetooth.FaceMood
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

    private val _selectedFace = MutableStateFlow(FaceMood.HAPPY)
    val selectedFace: StateFlow<FaceMood> = _selectedFace.asStateFlow()

    private val _gazeDirection = MutableStateFlow(0f) // -1 left, 0 center, +1 right
    val gazeDirection: StateFlow<Float> = _gazeDirection.asStateFlow()

    private val _isSleeping = MutableStateFlow(false)
    val isSleeping: StateFlow<Boolean> = _isSleeping.asStateFlow()

    private val _isTalking = MutableStateFlow(false)
    val isTalking: StateFlow<Boolean> = _isTalking.asStateFlow()

    private val _blinkTrigger = MutableStateFlow(0)
    val blinkTrigger: StateFlow<Int> = _blinkTrigger.asStateFlow()

    init {
        scope.launch {
            btService.deviceStatus.collectLatest { status ->
                _isSleeping.value = status.isSleeping
                _selectedFace.value = status.face
            }
        }
    }

    suspend fun selectFace(mood: FaceMood): Boolean {
        _isSleeping.value = false
        _selectedFace.value = mood
        _gazeDirection.value = 0f
        return btService.sendCommand(BluetoothProtocol.cmdFace(mood))
    }

    suspend fun lookLeft(): Boolean {
        _isSleeping.value = false
        _gazeDirection.value = -1f
        return btService.sendCommand(BluetoothProtocol.cmdLookLeft())
    }

    suspend fun lookRight(): Boolean {
        _isSleeping.value = false
        _gazeDirection.value = 1f
        return btService.sendCommand(BluetoothProtocol.cmdLookRight())
    }

    suspend fun triggerBlink(): Boolean {
        _isSleeping.value = false
        _blinkTrigger.value += 1
        return btService.sendCommand(BluetoothProtocol.cmdBlink())
    }

    suspend fun toggleTalk(): Boolean {
        val next = !_isTalking.value
        _isSleeping.value = false
        _isTalking.value = next
        return btService.sendCommand(BluetoothProtocol.cmdTalk(next))
    }

    suspend fun showClock(): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdShowtime())

    suspend fun requestStatus(): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdStatus())

    suspend fun setAnimationSpeed(speed1to10: Int): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdConfig("SPEED", speed1to10.coerceIn(1, 10).toString()))

    suspend fun setSleepTimeoutSeconds(seconds: Int): Boolean =
        btService.sendCommand(BluetoothProtocol.cmdConfig("SLEEP_MS", (seconds * 1000).toString()))
}
