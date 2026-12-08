package io.meshcore.easyflash.core.esp

import io.meshcore.easyflash.core.serial.SerialTransport
import java.io.ByteArrayOutputStream

class EspProtocolException(message: String) : Exception(message)

class EspTimeoutException(message: String) : Exception(message)

/**
 * Minimal read-only client for the ESP32 serial bootloader ROM.
 *
 * Only SYNC, READ_REG and WRITE_REG are used. Nothing here erases or writes
 * flash; the register writes configure the SPI peripheral to read the flash
 * JEDEC ID.
 */
class Esp32RomClient(
    private val transport: SerialTransport,
    private val clockMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) {
    private data class Frame(val opcode: Int, val value: Long, val data: ByteArray)

    private val decoder = Slip.Decoder()

    fun sync(attempts: Int = 7, timeoutMillis: Int = 1_000): Boolean {
        repeat(attempts) {
            try {
                transact(OP_SYNC, SYNC_PAYLOAD, timeoutMillis)
                return true
            } catch (_: EspTimeoutException) {
                // Retry: the ROM may still be booting.
            }
        }
        return false
    }

    fun readRegister(address: Long): Long =
        transact(OP_READ_REG, le32(address), DEFAULT_TIMEOUT).value

    fun writeRegister(address: Long, value: Long, mask: Long = 0xFFFFFFFFL, delayMicros: Long = 0) {
        val payload = le32(address) + le32(value) + le32(mask) + le32(delayMicros)
        transact(OP_WRITE_REG, payload, DEFAULT_TIMEOUT)
    }

    /** Reads the 6-byte base MAC from eFuse words 2 and 1. */
    fun readMac(): String {
        val high = be32(readRegister(EFUSE_RD_REG_BASE + 8))
        val low = be32(readRegister(EFUSE_RD_REG_BASE + 4))
        val mac = byteArrayOf(high[2], high[3], low[0], low[1], low[2], low[3])
        return mac.joinToString(":") { "%02X".format(it.toInt() and 0xFF) }
    }

    /** Issues SPI flash RDID (0x9F) through the ROM's SPI user command registers. */
    fun readFlashId(): FlashInfo {
        val oldUsr = readRegister(SPI_USR_REG)
        val oldUsr2 = readRegister(SPI_USR2_REG)
        try {
            writeRegister(SPI_MISO_DLEN_REG, 23)
            writeRegister(SPI_USR_REG, SPI_USR_COMMAND or SPI_USR_MISO)
            writeRegister(SPI_USR2_REG, (7L shl SPI_USR2_COMMAND_LEN_SHIFT) or SPIFLASH_RDID)
            writeRegister(SPI_W0_REG, 0)
            writeRegister(SPI_CMD_REG, SPI_CMD_USR)
            waitForSpiCommand()
            val raw = readRegister(SPI_W0_REG) and 0xFFFFFFL
            return FlashInfo(
                manufacturerId = (raw and 0xFF).toInt(),
                deviceId = ((raw shr 8) and 0xFF).toInt(),
                capacityCode = ((raw shr 16) and 0xFF).toInt(),
            )
        } finally {
            writeRegister(SPI_USR_REG, oldUsr)
            writeRegister(SPI_USR2_REG, oldUsr2)
        }
    }

    fun readIdentity(): Esp32Identity {
        val magic = readRegister(EspChip.MAGIC_REGISTER)
        val chipName = EspChip.nameForMagic(magic)
            ?: return Esp32Identity(magic, null, null, null, null)
        val mac = try {
            readMac()
        } catch (_: EspProtocolException) {
            null
        } catch (_: EspTimeoutException) {
            null
        }
        var flash: FlashInfo? = null
        var flashError: String? = null
        try {
            flash = readFlashId()
        } catch (e: EspProtocolException) {
            flashError = e.message
        } catch (e: EspTimeoutException) {
            flashError = e.message
        }
        return Esp32Identity(magic, chipName, mac, flash, flashError)
    }

    private fun waitForSpiCommand() {
        repeat(SPI_POLL_ATTEMPTS) {
            if (readRegister(SPI_CMD_REG) and SPI_CMD_USR == 0L) return
        }
        throw EspProtocolException("SPI flash command did not complete")
    }

    private fun transact(opcode: Int, data: ByteArray, timeoutMillis: Int): Frame {
        val request = ByteArray(8 + data.size)
        request[0] = 0
        request[1] = opcode.toByte()
        request[2] = (data.size and 0xFF).toByte()
        request[3] = ((data.size shr 8) and 0xFF).toByte()
        le32(checksum(data)).copyInto(request, 4)
        data.copyInto(request, 8)

        transport.write(Slip.encode(request))

        val deadline = clockMillis() + timeoutMillis
        while (true) {
            val remaining = deadline - clockMillis()
            if (remaining <= 0) {
                throw EspTimeoutException(
                    "No response to opcode 0x%02X within %d ms".format(opcode, timeoutMillis),
                )
            }
            val incoming = transport.read(minOf(remaining, 100L).toInt())
            for (frame in decoder.feed(incoming)) {
                val parsed = parse(frame) ?: continue
                if (parsed.opcode == opcode) return parsed
            }
        }
    }

    private fun parse(frame: ByteArray): Frame? {
        if (frame.size < 8 || (frame[0].toInt() and 0xFF) != 1) return null
        val opcode = frame[1].toInt() and 0xFF
        val size = (frame[2].toInt() and 0xFF) or ((frame[3].toInt() and 0xFF) shl 8)
        if (frame.size < 8 + size) return null
        val value = (frame[4].toLong() and 0xFF) or
            ((frame[5].toLong() and 0xFF) shl 8) or
            ((frame[6].toLong() and 0xFF) shl 16) or
            ((frame[7].toLong() and 0xFF) shl 24)
        return Frame(opcode, value, frame.copyOfRange(8, 8 + size))
    }

    private fun checksum(data: ByteArray): Long {
        var value = CHECKSUM_MAGIC
        for (byte in data) value = value xor (byte.toLong() and 0xFF)
        return value
    }

    private fun le32(value: Long): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 24) and 0xFF).toByte(),
    )

    private fun be32(value: Long): ByteArray = byteArrayOf(
        ((value shr 24) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        (value and 0xFF).toByte(),
    )

    companion object {
        private const val OP_SYNC = 0x08
        private const val OP_WRITE_REG = 0x09
        private const val OP_READ_REG = 0x0A

        private const val CHECKSUM_MAGIC = 0xEFL
        private const val DEFAULT_TIMEOUT = 2_000
        private const val SPI_POLL_ATTEMPTS = 10

        private val SYNC_PAYLOAD = byteArrayOf(0x07, 0x07, 0x12, 0x20) + ByteArray(32) { 0x55 }

        private const val EFUSE_RD_REG_BASE = 0x3FF5A000L

        private const val SPI_REG_BASE = 0x3FF42000L
        private const val SPI_CMD_REG = SPI_REG_BASE + 0x00
        private const val SPI_USR_REG = SPI_REG_BASE + 0x1C
        private const val SPI_USR2_REG = SPI_REG_BASE + 0x24
        private const val SPI_MISO_DLEN_REG = SPI_REG_BASE + 0x2C
        private const val SPI_W0_REG = SPI_REG_BASE + 0x80

        private const val SPI_USR_COMMAND = 1L shl 31
        private const val SPI_USR_MISO = 1L shl 28
        private const val SPI_CMD_USR = 1L shl 18
        private const val SPI_USR2_COMMAND_LEN_SHIFT = 28
        private const val SPIFLASH_RDID = 0x9FL
    }
}
