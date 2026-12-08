package io.meshcore.easyflash.core.esp

import io.meshcore.easyflash.core.serial.SerialTransport

/** Byte-level fake of the ESP32 ROM command handler, not a USB mock. */
class FakeEsp32Transport(
    chipMagic: Long = EspChip.ESP32_MAGIC,
    private val flashId: Long = 0x1740EFL,
) : SerialTransport {
    private val decoder = Slip.Decoder()
    private val responses = ArrayDeque<ByteArray>()
    private val registers = mutableMapOf(
        EspChip.MAGIC_REGISTER to chipMagic,
        EFUSE_RD_REG_BASE + 8 to 0x240AC4AAL,
        EFUSE_RD_REG_BASE + 4 to 0xBBCCDDEEL,
    )

    val requests = mutableListOf<ByteArray>()
    var dtr = false
        private set
    var rts = false
        private set

    override fun write(data: ByteArray) {
        requests += data.copyOf()
        for (frame in decoder.feed(data)) handle(frame)
    }

    override fun read(timeoutMillis: Int): ByteArray =
        if (responses.isEmpty()) ByteArray(0) else responses.removeFirst()

    override fun setControlLines(dtr: Boolean, rts: Boolean) {
        this.dtr = dtr
        this.rts = rts
    }

    override fun close() = Unit

    private fun handle(frame: ByteArray) {
        if (frame.size < 8 || (frame[0].toInt() and 0xFF) != 0) return
        val opcode = frame[1].toInt() and 0xFF
        val size = (frame[2].toInt() and 0xFF) or ((frame[3].toInt() and 0xFF) shl 8)
        if (frame.size < 8 + size) return
        val data = frame.copyOfRange(8, 8 + size)

        when (opcode) {
            OP_SYNC -> respond(opcode, 1, byteArrayOf(0x07, 0x07, 0x12, 0x20))
            OP_READ_REG -> respond(opcode, registers[le32(data, 0)] ?: 0L, ByteArray(0))
            OP_WRITE_REG -> {
                val address = le32(data, 0)
                val value = le32(data, 4)
                val mask = le32(data, 8)
                val old = registers[address] ?: 0L
                registers[address] = (old and mask.inv()) or (value and mask)
                if (address == SPI_CMD_REG && (value and SPI_CMD_USR) != 0L) {
                    registers[SPI_W0_REG] = flashId
                    registers[SPI_CMD_REG] = 0
                }
                respond(opcode, 0, ByteArray(0))
            }
        }
    }

    private fun respond(opcode: Int, value: Long, data: ByteArray) {
        val header = ByteArray(8)
        header[0] = 1
        header[1] = opcode.toByte()
        header[2] = (data.size and 0xFF).toByte()
        header[3] = ((data.size shr 8) and 0xFF).toByte()
        le32(value).copyInto(header, 4)
        responses += Slip.encode(header + data)
    }

    companion object {
        const val OP_SYNC = 0x08
        const val OP_WRITE_REG = 0x09
        const val OP_READ_REG = 0x0A

        private const val EFUSE_RD_REG_BASE = 0x3FF5A000L
        private const val SPI_REG_BASE = 0x3FF42000L
        private const val SPI_CMD_REG = SPI_REG_BASE + 0x00
        private const val SPI_W0_REG = SPI_REG_BASE + 0x80
        private const val SPI_CMD_USR = 1L shl 18

        fun le32(bytes: ByteArray, offset: Int): Long =
            (bytes[offset].toLong() and 0xFF) or
                ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
                ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
                ((bytes[offset + 3].toLong() and 0xFF) shl 24)

        private fun le32(value: Long): ByteArray = byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte(),
        )
    }
}
