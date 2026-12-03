package com.minicast.app.bluetooth

import java.util.UUID
import java.util.zip.CRC32

enum class FaceMood(val wireName: String, val label: String) {
    HAPPY("happy", "Happy"),
    SAD("sad", "Sad"),
    ANGRY("angry", "Angry"),
    SLEEPY("sleepy", "Sleepy"),
    SURPRISED("surprised", "Surprised"),
    LOVE("love", "Love")
}

data class DeviceStatus(
    val state: String = "awake",
    val face: FaceMood = FaceMood.HAPPY,
    val mode: String = "FACE",
    val deviceTime: String? = null,
    val temperatureC: String? = null,
    val batteryPercent: Int = 100,
    val batteryMillivolts: Int = 4150,
    val firmwareVersion: String = "2.0.0",
    val uptimeSeconds: Long = 0L
) {
    val isSleeping: Boolean
        get() = state.equals("sleep", ignoreCase = true) ||
            state.equals("LOW_POWER_SLEEP", ignoreCase = true) ||
            state.equals("SLEEP_ANIMATION", ignoreCase = true)
}

object BluetoothProtocol {
    val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    const val OLED_WIDTH = 128
    const val OLED_HEIGHT = 64
    const val FRAME_BYTES = (OLED_WIDTH * OLED_HEIGHT) / 8 // 1024 bytes
    const val CHUNK_SIZE_BYTES = 64 // 16 chunks = 1024 bytes
    const val MAX_TEXT_CHARS = 120

    fun sanitizeOledMessage(text: String): String {
        val replaced = text
            .replace("\r\n", " ")
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("|", " ")
            .replace('\u2018', '\'')
            .replace('\u2019', '\'')
            .replace('\u201C', '"')
            .replace('\u201D', '"')
        val ascii = buildString(replaced.length) {
            for (ch in replaced) {
                if (ch.code in 0x20..0x7E) append(ch)
            }
        }.trim()
        return if (ascii.length > MAX_TEXT_CHARS) ascii.substring(0, MAX_TEXT_CHARS) else ascii
    }

    fun cmdPing(): String = "PING"
    fun cmdStatus(): String = "STATUS"
    fun cmdClear(): String = "CLEAR"

    fun cmdText(text: String): String = "TEXT|${sanitizeOledMessage(text)}"
    fun cmdScroll(text: String): String = "SCROLL|${sanitizeOledMessage(text)}"

    fun cmdFace(mood: FaceMood): String = "FACE|${mood.wireName}"
    fun cmdLookLeft(): String = "LOOK|left"
    fun cmdLookRight(): String = "LOOK|right"
    fun cmdLookCenter(): String = "LOOK|center"
    fun cmdBlink(): String = "BLINK"
    fun cmdTalk(active: Boolean): String = if (active) "TALK|start" else "TALK|stop"
    fun cmdShowtime(): String = "SHOWTIME"

    fun cmdConfig(key: String, value: String): String = "CFG|${key.uppercase()}|$value"

    fun cmdImgStart(crc32Hex: String): String =
        "IMG_START|$OLED_WIDTH|$OLED_HEIGHT|$FRAME_BYTES|$CHUNK_SIZE_BYTES|$crc32Hex"

    fun cmdImgData(chunkIndex: Int, chunk: ByteArray): String {
        val hex = chunk.joinToString("") { "%02X".format(it) }
        val xor = xorChecksum(chunk)
        return "IMG_DATA|$chunkIndex|$hex|%02X".format(xor)
    }

    fun cmdImgEnd(crc32Hex: String): String = "IMG_END|$crc32Hex"

    fun crc32Hex(data: ByteArray): String {
        val crc = CRC32()
        crc.update(data)
        return "%08X".format(crc.value)
    }

    fun xorChecksum(data: ByteArray): Int {
        var acc = 0
        for (b in data) acc = acc xor (b.toInt() and 0xFF)
        return acc and 0xFF
    }

    /**
     * Merges incoming ESP32 messages (TIME|14:32, TEMP|27, STATE|sleep, STATE|awake, STATUS|...)
     * into the current [DeviceStatus] snapshot.
     */
    fun applyIncomingLine(line: String, current: DeviceStatus): DeviceStatus? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith("TIME|")) {
            val value = trimmed.substringAfter("TIME|").trim()
            return if (value.isNotEmpty()) current.copy(deviceTime = value) else null
        }

        if (trimmed.startsWith("TEMP|")) {
            val value = trimmed.substringAfter("TEMP|").trim()
            return if (value.isNotEmpty()) current.copy(temperatureC = value) else null
        }

        if (trimmed.startsWith("STATE|")) {
            val value = trimmed.substringAfter("STATE|").trim().lowercase()
            return if (value.isNotEmpty()) current.copy(state = value) else null
        }

        if (trimmed.startsWith("STATUS|")) {
            val map = mutableMapOf<String, String>()
            trimmed.split("|").drop(1).forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    map[pair.substring(0, idx).uppercase()] = pair.substring(idx + 1)
                }
            }
            val parsedFace = FaceMood.entries.find {
                it.wireName.equals(map["EXPR"] ?: map["FACE"], ignoreCase = true)
            } ?: current.face
            val rawState = map["STATE"] ?: current.state
            val normalizedState = when {
                rawState.equals("LOW_POWER_SLEEP", true) || rawState.equals("SLEEP_ANIMATION", true) -> "sleep"
                rawState.equals("IDLE_EYE", true) || rawState.equals("WAKE_ANIMATION", true) -> "awake"
                else -> rawState.lowercase()
            }
            return current.copy(
                state = normalizedState,
                face = parsedFace,
                mode = map["MODE"] ?: current.mode,
                deviceTime = map["TIME"] ?: current.deviceTime,
                temperatureC = map["TEMP"] ?: current.temperatureC,
                batteryPercent = map["BATT"]?.toIntOrNull() ?: current.batteryPercent,
                batteryMillivolts = map["VOLT"]?.toIntOrNull() ?: current.batteryMillivolts,
                firmwareVersion = map["FW"] ?: current.firmwareVersion,
                uptimeSeconds = map["UPTIME"]?.toLongOrNull() ?: current.uptimeSeconds
            )
        }

        return null
    }
}
