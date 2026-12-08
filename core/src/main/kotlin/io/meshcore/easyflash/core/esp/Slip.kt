package io.meshcore.easyflash.core.esp

import java.io.ByteArrayOutputStream

/** SLIP framing used by the Espressif serial bootloader protocol. */
object Slip {
    const val END = 0xC0
    const val ESC = 0xDB
    const val ESC_END = 0xDC
    const val ESC_ESC = 0xDD

    fun encode(payload: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(payload.size + 8)
        out.write(END)
        for (byte in payload) {
            when (val value = byte.toInt() and 0xFF) {
                END -> {
                    out.write(ESC)
                    out.write(ESC_END)
                }
                ESC -> {
                    out.write(ESC)
                    out.write(ESC_ESC)
                }
                else -> out.write(value)
            }
        }
        out.write(END)
        return out.toByteArray()
    }

    /** Incremental decoder: bytes may arrive split across arbitrary reads. */
    class Decoder {
        private val buffer = ByteArrayOutputStream()
        private var escaped = false

        fun feed(bytes: ByteArray): List<ByteArray> {
            val frames = mutableListOf<ByteArray>()
            for (byte in bytes) {
                val value = byte.toInt() and 0xFF
                when {
                    value == END -> {
                        if (buffer.size() > 0) {
                            frames += buffer.toByteArray()
                            buffer.reset()
                        }
                        escaped = false
                    }
                    escaped -> {
                        buffer.write(
                            when (value) {
                                ESC_END -> END
                                ESC_ESC -> ESC
                                else -> value
                            },
                        )
                        escaped = false
                    }
                    value == ESC -> escaped = true
                    else -> buffer.write(value)
                }
            }
            return frames
        }
    }
}
