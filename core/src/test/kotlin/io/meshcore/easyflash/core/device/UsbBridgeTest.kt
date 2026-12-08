package io.meshcore.easyflash.core.device

import kotlin.test.Test
import kotlin.test.assertEquals

class UsbBridgeTest {
    @Test
    fun classifiesKnownBridgeVendors() {
        assertEquals(UsbBridge.CP210X, UsbBridge.classify(0x10C4, 0xEA60, emptyList()))
        assertEquals(UsbBridge.CH34X, UsbBridge.classify(0x1A86, 0x7523, emptyList()))
        assertEquals(UsbBridge.FTDI, UsbBridge.classify(0x0403, 0x6001, emptyList()))
        assertEquals(UsbBridge.ESP32_USB_JTAG, UsbBridge.classify(0x303A, 0x1001, emptyList()))
    }

    @Test
    fun fallsBackToCdcAcmByInterfaceClass() {
        assertEquals(UsbBridge.CDC_ACM, UsbBridge.classify(0x1234, 0x5678, listOf(0x02, 0x0A)))
        assertEquals(UsbBridge.UNKNOWN, UsbBridge.classify(0x1234, 0x5678, listOf(0x03)))
    }
}
