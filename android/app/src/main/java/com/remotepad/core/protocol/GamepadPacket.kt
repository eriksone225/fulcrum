package com.remotepad.core.protocol

import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object ButtonsMask {
    const val NONE = 0
    const val A = 1 shl 0
    const val B = 1 shl 1
    const val X = 1 shl 2
    const val Y = 1 shl 3
    const val LB = 1 shl 4
    const val RB = 1 shl 5
    const val BACK = 1 shl 6
    const val START = 1 shl 7
    const val GUIDE = 1 shl 8
    const val LS = 1 shl 9
    const val RS = 1 shl 10
    const val DPAD_UP = 1 shl 11
    const val DPAD_DOWN = 1 shl 12
    const val DPAD_LEFT = 1 shl 13
    const val DPAD_RIGHT = 1 shl 14
}

data class GamepadPacket(
    val version: Int = CURRENT_VERSION,
    val playerSlot: Int = 1,
    val sequence: Long = 0L,
    val timestampMs: Long = 0L,
    val buttons: Int = ButtonsMask.NONE,
    val leftStickX: Short = 0,
    val leftStickY: Short = 0,
    val rightStickX: Short = 0,
    val rightStickY: Short = 0,
    val leftTrigger: Int = 0,
    val rightTrigger: Int = 0,
    val gyroSteer: Short = 0
) {
    fun encode(sessionKey: String): ByteArray {
        val buf = ByteBuffer.allocate(FRAME_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(MAGIC_0)
        buf.put(MAGIC_1)
        buf.put(version.toByte())
        buf.put(playerSlot.toByte())
        buf.putInt(sequence.toInt())
        buf.putInt(timestampMs.toInt())
        buf.putShort(buttons.toShort())
        buf.putShort(leftStickX)
        buf.putShort(leftStickY)
        buf.putShort(rightStickX)
        buf.putShort(rightStickY)
        buf.put(leftTrigger.coerceIn(0, 255).toByte())
        buf.put(rightTrigger.coerceIn(0, 255).toByte())
        buf.putShort(gyroSteer)

        val arr = buf.array()
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(sessionKey.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        mac.update(arr, 0, 26)
        val digest = mac.doFinal()
        System.arraycopy(digest, 0, arr, 26, 6)
        return arr
    }

    companion object {
        const val FRAME_SIZE = 32
        const val MAGIC_0: Byte = 0x52
        const val MAGIC_1: Byte = 0x50
        const val CURRENT_VERSION = 0x01
    }
}
