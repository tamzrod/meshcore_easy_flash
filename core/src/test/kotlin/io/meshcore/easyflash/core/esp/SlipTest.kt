package io.meshcore.easyflash.core.esp

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlipTest {
    @Test
    fun roundTripsEscapedPayload() {
        val payload = byteArrayOf(0x00, 0xC0.toByte(), 0xDB.toByte(), 0x7F, 0xC0.toByte(), 0xDB.toByte())
        val encoded = Slip.encode(payload)
        assertEquals(Slip.END, encoded.first().toInt() and 0xFF)
        assertEquals(Slip.END, encoded.last().toInt() and 0xFF)

        val frames = Slip.Decoder().feed(encoded)
        assertEquals(1, frames.size)
        assertContentEquals(payload, frames.single())
    }

    @Test
    fun decodesPayloadSplitAcrossReads() {
        val payload = byteArrayOf(0x07, 0x07, 0x12, 0x20, 0x55)
        val encoded = Slip.encode(payload)
        val decoder = Slip.Decoder()
        val frames = mutableListOf<ByteArray>()
        for (byte in encoded) {
            frames += decoder.feed(byteArrayOf(byte))
        }
        assertEquals(1, frames.size)
        assertContentEquals(payload, frames.single())
    }

    @Test
    fun ignoresEmptyFrames() {
        val frames = Slip.Decoder().feed(byteArrayOf(Slip.END.toByte(), Slip.END.toByte(), Slip.END.toByte()))
        assertTrue(frames.isEmpty())
    }
}
