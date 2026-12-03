package com.minicast.app.bluetooth

import java.util.UUID
import java.util.zip.CRC32

enum class EyeExpression(val label: String) {
    NEUTRAL("NEUTRAL"),
    HAPPY("HAPPY"),
    EXCITED("EXCITED"),
    CURIOUS("CURIOUS"),
    SLEEPY("SLEEPY"),
    SURPRISED("SURPRISED"),
    SAD("SAD"),
    ANGRY("ANGRY")
}

enum class TextAlignment {
    LEFT, CENTER, RIGHT
}

data class DeviceStatus(
    val state: String = "IDLE_EYE",
    val expression: EyeExpression = EyeExpression.NEUTRAL,
    val mode: String = "EYE",
    val batteryPercent: Int = 100,
    val batteryMillivolts: Int = 4150,
    val firmwareVersion: String = "1.2.0",
    val uptimeSeconds: Long = 0L
)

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

    fun cmdText(text: String, align: TextAlignment = TextAlignment.CENTER): String =
        "TEXT|${align.name}|${sanitizeOledMessage(text)}"

    fun cmdScroll(text: String, speed: Int = 3): String =
        "SCROLL|${speed.coerceIn(1, 10)}|${sanitizeOledMessage(text)}"

    fun cmdEyeExpression(expr: EyeExpression): String = "EYE|${expr.name}"
    fun cmdEyeBlink(): String = "EYE|BLINK"
    fun cmdEyeWake(): String = "EYE|WAKE"
    fun cmdEyeSleep(): String = "EYE|SLEEP"
    fun cmdEyeIdle(): String = "EYE|IDLE"
    fun cmdLookLeft(): String = "EYE|LOOK_LEFT"
    fun cmdLookRight(): String = "EYE|LOOK_RIGHT"
    fun cmdLookCenter(): String = "EYE|LOOK_CENTER"

    fun cmdAnim(name: String): String = "ANIM|${name.uppercase()}"
    fun cmdAnimStop(): String = "ANIM|STOP"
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

    fun parseStatusLine(line: String): DeviceStatus? {
        if (!line.startsWith("STATUS|")) return null
        val map = mutableMapOf<String, String>()
        line.split("|").drop(1).forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                map[pair.substring(0, idx).uppercase()] = pair.substring(idx + 1)
            }
        }
        val expr = runCatching {
            EyeExpression.valueOf((map["EXPR"] ?: "NEUTRAL").uppercase())
        }.getOrDefault(EyeExpression.NEUTRAL)

        return DeviceStatus(
            state = map["STATE"] ?: "IDLE_EYE",
            expression = expr,
            mode = map["MODE"] ?: "EYE",
            batteryPercent = map["BATT"]?.toIntOrNull() ?: 100,
            batteryMillivolts = map["VOLT"]?.toIntOrNull() ?: 4150,
            firmwareVersion = map["FW"] ?: "1.2.0",
            uptimeSeconds = map["UPTIME"]?.toLongOrNull() ?: 0L
        )
    }
}
