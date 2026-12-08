package io.meshcore.easyflash.core.device

/**
 * USB serial bridges that can front an ESP32. Vendor-level matching is
 * diagnostic only: it identifies the USB bridge chip, never the attached board.
 */
enum class UsbBridge(
    val displayName: String,
    private val vendorIds: Set<Int>,
    private val interfaceClasses: Set<Int> = emptySet(),
) {
    ESP32_USB_JTAG("Espressif USB Serial/JTAG", setOf(0x303A)),
    CP210X("Silicon Labs CP210x", setOf(0x10C4)),
    CH34X("WCH CH34x", setOf(0x1A86)),
    FTDI("FTDI", setOf(0x0403)),
    CDC_ACM("USB CDC-ACM", emptySet(), setOf(0x02, 0x0A)),
    UNKNOWN("Unrecognized USB device", emptySet());

    companion object {
        fun classify(vendorId: Int, productId: Int, interfaceClasses: Collection<Int>): UsbBridge {
            entries.firstOrNull { vendorId in it.vendorIds }?.let { return it }
            if (interfaceClasses.any { it in CDC_ACM.interfaceClasses }) return CDC_ACM
            return UNKNOWN
        }
    }
}
