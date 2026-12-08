package io.meshcore.easyflash.core.esp

import io.meshcore.easyflash.core.serial.SerialTransport

/**
 * Classic ESP32 auto-reset wiring: DTR controls GPIO0 (BOOT) and RTS controls
 * EN (RESET). Boards without working auto-reset need the manual fallback:
 * hold BOOT, tap RESET, release BOOT, then connect.
 */
object Esp32Reset {
    fun classic(
        transport: SerialTransport,
        sleeper: (Long) -> Unit = { Thread.sleep(it) },
    ) {
        transport.setControlLines(dtr = false, rts = true)
        sleeper(100)
        transport.setControlLines(dtr = true, rts = false)
        sleeper(50)
        transport.setControlLines(dtr = false, rts = false)
        sleeper(50)
    }
}
