package io.meshcore.easyflash.usb

import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import io.meshcore.easyflash.core.serial.SerialTransport

class UsbSerialTransport(
    private val port: UsbSerialPort,
    private val connection: UsbDeviceConnection,
) : SerialTransport {
    private val buffer = ByteArray(4096)

    override fun write(data: ByteArray) {
        port.write(data, WRITE_TIMEOUT_MILLIS)
    }

    override fun read(timeoutMillis: Int): ByteArray {
        val count = port.read(buffer, timeoutMillis)
        return if (count <= 0) ByteArray(0) else buffer.copyOf(count)
    }

    override fun setControlLines(dtr: Boolean, rts: Boolean) {
        port.setDTR(dtr)
        port.setRTS(rts)
    }

    override fun close() {
        runCatching { port.close() }
        connection.close()
    }

    private companion object {
        const val WRITE_TIMEOUT_MILLIS = 2_000
    }
}

object SerialTransportFactory {
    fun open(manager: UsbManager, device: UsbDevice, baudRate: Int = 115_200): SerialTransport {
        val driver = UsbSerialProber.getDefaultProber().probeDevice(device)
            ?: throw IllegalStateException("No supported USB serial driver for ${device.deviceName}")
        val connection = manager.openDevice(device)
            ?: throw IllegalStateException("Could not open ${device.deviceName}; check USB permission")
        val port = driver.ports.firstOrNull()
        if (port == null) {
            connection.close()
            throw IllegalStateException("No serial port exposed by ${device.deviceName}")
        }
        try {
            port.open(connection)
            port.setParameters(
                baudRate,
                UsbSerialPort.DATABITS_8,
                UsbSerialPort.STOPBITS_1,
                UsbSerialPort.PARITY_NONE,
            )
        } catch (error: Exception) {
            runCatching { port.close() }
            connection.close()
            throw error
        }
        return UsbSerialTransport(port, connection)
    }
}
