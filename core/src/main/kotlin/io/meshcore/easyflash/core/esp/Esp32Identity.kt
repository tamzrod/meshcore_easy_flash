package io.meshcore.easyflash.core.esp

data class FlashInfo(
    val manufacturerId: Int,
    val deviceId: Int,
    val capacityCode: Int,
) {
    val manufacturerName: String
        get() = when (manufacturerId) {
            0xEF -> "Winbond"
            0xC8 -> "GigaDevice"
            0x1F -> "Adesto"
            0x20 -> "Micron"
            0x9D -> "ISSI"
            0x5E -> "Zbit"
            else -> "unknown"
        }

    /** JEDEC density codes 0x14..0x1B map to 1..128 MiB. */
    val capacityBytes: Long?
        get() = if (capacityCode in 0x14..0x1B) {
            (1L shl (capacityCode - 0x14)) * 1024L * 1024L
        } else {
            null
        }

    val capacityLabel: String
        get() = capacityBytes?.let { "${it / (1024L * 1024L)} MB" }
            ?: "unknown (code 0x%02X)".format(capacityCode)

    val rawId: Long
        get() = (manufacturerId.toLong() and 0xFF) or
            ((deviceId.toLong() and 0xFF) shl 8) or
            ((capacityCode.toLong() and 0xFF) shl 16)
}

data class Esp32Identity(
    val chipMagic: Long,
    val chipName: String?,
    val macAddress: String?,
    val flash: FlashInfo?,
    val flashError: String?,
)

object EspChip {
    const val MAGIC_REGISTER = 0x40001000L
    const val ESP32_MAGIC = 0x00F01D83L

    fun nameForMagic(magic: Long): String? = when (magic) {
        ESP32_MAGIC -> "ESP32"
        else -> null
    }
}
