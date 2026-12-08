package io.meshcore.easyflash.core.esp

import io.meshcore.easyflash.core.serial.SerialTransport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Esp32RomClientTest {
    @Test
    fun syncSendsAWellFormedRomRequest() {
        val transport = FakeEsp32Transport()
        val client = Esp32RomClient(transport)

        assertTrue(client.sync(attempts = 1))

        val frame = Slip.Decoder().feed(transport.requests.single()).single()
        assertEquals(0, frame[0].toInt())
        assertEquals(FakeEsp32Transport.OP_SYNC, frame[1].toInt())
        assertEquals(36, frame[2].toInt() or (frame[3].toInt() shl 8))
        assertEquals(0x07, frame[8].toInt())
        assertEquals(0x55, frame[8 + 4].toInt())

        var checksum = 0xEF
        for (index in 8 until frame.size) checksum = checksum xor (frame[index].toInt() and 0xFF)
        val sentChecksum = FakeEsp32Transport.le32(frame, 4)
        assertEquals(checksum.toLong(), sentChecksum)
    }

    @Test
    fun readMacUsesEfuseBaseMacBytes() {
        val client = Esp32RomClient(FakeEsp32Transport())
        assertEquals("C4:AA:BB:CC:DD:EE", client.readMac())
    }

    @Test
    fun readIdentityReportsChipMacAndFlash() {
        val client = Esp32RomClient(FakeEsp32Transport())

        val identity = client.readIdentity()

        assertEquals("ESP32", identity.chipName)
        assertEquals(0x00F01D83L, identity.chipMagic)
        assertEquals("C4:AA:BB:CC:DD:EE", identity.macAddress)
        assertEquals("Winbond", identity.flash?.manufacturerName)
        assertEquals(0xEF, identity.flash?.manufacturerId)
        assertEquals(0x17, identity.flash?.capacityCode)
        assertEquals(8L * 1024 * 1024, identity.flash?.capacityBytes)
        assertEquals("8 MB", identity.flash?.capacityLabel)
        assertNull(identity.flashError)
    }

    @Test
    fun unrecognizedChipStopsBeforeReadingFlash() {
        val transport = FakeEsp32Transport(chipMagic = 0xFFF0C101L)
        val client = Esp32RomClient(transport)

        val identity = client.readIdentity()

        assertNull(identity.chipName)
        assertNull(identity.macAddress)
        assertNull(identity.flash)
    }

    @Test
    fun readRegisterTimesOutWithoutAResponse() {
        val silent = object : SerialTransport {
            override fun write(data: ByteArray) = Unit
            override fun read(timeoutMillis: Int): ByteArray = ByteArray(0)
            override fun setControlLines(dtr: Boolean, rts: Boolean) = Unit
            override fun close() = Unit
        }
        var now = 0L
        val client = Esp32RomClient(silent, clockMillis = { now += 500; now })

        assertFailsWith<EspTimeoutException> { client.readRegister(EspChip.MAGIC_REGISTER) }
    }

    @Test
    fun jedecCapacityCodesDecodeToMegabytes() {
        assertEquals(1L * 1024 * 1024, FlashInfo(0xEF, 0x40, 0x14).capacityBytes)
        assertEquals(4L * 1024 * 1024, FlashInfo(0xEF, 0x40, 0x16).capacityBytes)
        assertEquals(16L * 1024 * 1024, FlashInfo(0xEF, 0x40, 0x18).capacityBytes)
        assertNull(FlashInfo(0xEF, 0x40, 0x00).capacityBytes)
    }
}
