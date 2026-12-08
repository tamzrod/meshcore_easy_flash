package io.meshcore.easyflash.core.device

data class BoardProfile(
    val id: String,
    val displayName: String,
    val chipFamily: String,
    val expectedBridgeVendorIds: Set<Int>,
    val compatibleBridges: Set<UsbBridge>,
    val flashCapacityNote: String,
    val confirmationNote: String,
)

object BoardProfiles {
    val HELTEC_WIFI_LORA_32_V2 = BoardProfile(
        id = "heltec-wifi-lora-32-v2",
        displayName = "Heltec WiFi LoRa 32 V2",
        chipFamily = "ESP32 with SX1276 radio",
        expectedBridgeVendorIds = setOf(0x10C4, 0x1A86, 0x0403),
        compatibleBridges = setOf(UsbBridge.CP210X, UsbBridge.CH34X, UsbBridge.FTDI),
        flashCapacityNote = "Read the JEDEC ID from the chip; never assume a flash size.",
        confirmationNote = "A USB bridge ID cannot prove the board model. Ask the owner to confirm when identification is ambiguous.",
    )
}
