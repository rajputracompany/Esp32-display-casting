package com.minicast.app.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream

class BluetoothService(
    private val btManager: BluetoothManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val connectionMutex = Mutex()

    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var outputStream: OutputStream? = null
    private var connectJob: Job? = null
    private var readerJob: Job? = null
    @Volatile private var pendingAck: CompletableDeferred<String>? = null
    @Volatile private var userRequestedDisconnect = false
    @Volatile var lastDevice: MiniCastDevice? = null
        private set

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _deviceStatus = MutableStateFlow(DeviceStatus())
    val deviceStatus: StateFlow<DeviceStatus> = _deviceStatus.asStateFlow()

    private val _incomingLines = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val incomingLines: SharedFlow<String> = _incomingLines.asSharedFlow()

    var onConnectedSync: (suspend () -> Unit)? = null

    fun isConnected(): Boolean = _connectionState.value is ConnectionState.Connected && outputStream != null

    @SuppressLint("MissingPermission")
    fun connect(device: MiniCastDevice) {
        lastDevice = device
        userRequestedDisconnect = false
        connectJob?.cancel()
        connectJob = scope.launch {
            connectionMutex.withLock {
                disconnectInternal()
                _connectionState.value = ConnectionState.Connecting(device.name)
                try {
                    if (!btManager.isBluetoothEnabled()) {
                        throw IOException("Bluetooth is turned off")
                    }
                    btManager.cancelDiscovery()
                    val remote = btManager.getRemoteDevice(device.address)
                        ?: throw IOException("Device ${device.address} not found")

                    val rfcomm = try {
                        val secure = remote.createRfcommSocketToServiceRecord(BluetoothProtocol.SPP_UUID)
                        secure.connect()
                        secure
                    } catch (_: IOException) {
                        // Fallback to insecure RFCOMM socket for ESP32/HC-05 modules without strict bonding
                        val insecure = remote.createInsecureRfcommSocketToServiceRecord(BluetoothProtocol.SPP_UUID)
                        insecure.connect()
                        insecure
                    }

                    socket = rfcomm
                    outputStream = rfcomm.outputStream
                    _connectionState.value = ConnectionState.Connected(device)
                    startReaderLoop(rfcomm)

                    // Allow RFCOMM stream to settle, then query status and sync app config
                    delay(180)
                    sendCommand(BluetoothProtocol.cmdStatus())
                    onConnectedSync?.invoke()
                } catch (e: Exception) {
                    disconnectInternal()
                    _connectionState.value = ConnectionState.Error(
                        e.message ?: "Could not open SPP connection to ${device.name}"
                    )
                }
            }
        }
    }

    fun reconnect() {
        lastDevice?.let { connect(it) }
    }

    fun disconnect() {
        userRequestedDisconnect = true
        connectJob?.cancel()
        scope.launch {
            connectionMutex.withLock {
                disconnectInternal()
                _connectionState.value = ConnectionState.Disconnected
            }
        }
    }

    private fun startReaderLoop(rfcomm: BluetoothSocket) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(rfcomm.inputStream, Charsets.UTF_8))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    val trimmed = line.trim()
                    if (trimmed.isEmpty()) continue
                    _incomingLines.tryEmit(trimmed)
                    BluetoothProtocol.parseStatus(trimmed)?.let { _deviceStatus.value = it }
                    pendingAck?.let { deferred ->
                        if (trimmed.startsWith("OK|") || trimmed.startsWith("ACK|") ||
                            trimmed.startsWith("NAK|") || trimmed.startsWith("ERR|")
                        ) {
                            deferred.complete(trimmed)
                        }
                    }
                }
            } catch (_: IOException) {
                // Socket closed or link dropped
            } finally {
                // Only update error state if this socket is still the active socket and user didn't disconnect
                if (socket === rfcomm && !userRequestedDisconnect &&
                    _connectionState.value is ConnectionState.Connected
                ) {
                    disconnectInternal()
                    _connectionState.value = ConnectionState.Error("Bluetooth link lost — tap Reconnect")
                }
            }
        }
    }

    suspend fun sendCommand(command: String): Boolean = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val out = outputStream ?: return@withContext false
            try {
                out.write((command + "\n").toByteArray(Charsets.UTF_8))
                out.flush()
                delay(12) // Prevent back-to-back SPP packet coalescing glitches
                true
            } catch (e: IOException) {
                disconnectInternal()
                _connectionState.value = ConnectionState.Error("Transmission failed: ${e.message}")
                false
            }
        }
    }

    suspend fun sendAndAwaitAck(command: String, timeoutMs: Long = 2000L): String? =
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val out = outputStream ?: return@withContext null
                val waiter = CompletableDeferred<String>()
                pendingAck = waiter
                try {
                    out.write((command + "\n").toByteArray(Charsets.UTF_8))
                    out.flush()
                    withTimeoutOrNull(timeoutMs) { waiter.await() }
                } catch (e: IOException) {
                    disconnectInternal()
                    _connectionState.value = ConnectionState.Error("Transmission failed: ${e.message}")
                    null
                } finally {
                    pendingAck = null
                }
            }
        }

    private fun disconnectInternal() {
        readerJob?.cancel()
        readerJob = null
        pendingAck?.cancel()
        pendingAck = null
        val curOut = outputStream
        val curSock = socket
        outputStream = null
        socket = null
        try {
            curOut?.close()
        } catch (_: IOException) {
        }
        try {
            curSock?.close()
        } catch (_: IOException) {
        }
    }
}
