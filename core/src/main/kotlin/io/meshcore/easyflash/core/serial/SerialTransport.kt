package io.meshcore.easyflash.core.serial

import java.io.Closeable

/** Byte transport shared by the Android USB implementation and test fakes. */
interface SerialTransport : Closeable {
    fun write(data: ByteArray)

    /** Returns whatever arrived within [timeoutMillis]; an empty array means no data. */
    fun read(timeoutMillis: Int): ByteArray

    /** DTR drives GPIO0 and RTS drives EN on the usual ESP32 dev-board wiring. */
    fun setControlLines(dtr: Boolean, rts: Boolean)
}
