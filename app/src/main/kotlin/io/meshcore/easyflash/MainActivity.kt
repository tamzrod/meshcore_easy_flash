package io.meshcore.easyflash

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import io.meshcore.easyflash.core.device.BoardProfiles
import io.meshcore.easyflash.core.device.UsbBridge
import io.meshcore.easyflash.core.esp.Esp32Identity
import io.meshcore.easyflash.core.esp.Esp32Reset
import io.meshcore.easyflash.core.esp.Esp32RomClient
import io.meshcore.easyflash.usb.SerialTransportFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val logLines = ArrayDeque<String>()

    private lateinit var statusView: TextView
    private lateinit var devicesView: LinearLayout
    private lateinit var identityView: TextView
    private lateinit var logView: TextView

    private val usbManager: UsbManager by lazy {
        getSystemService(Context.USB_SERVICE) as UsbManager
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                PERMISSION_ACTION -> {
                    @Suppress("DEPRECATION")
                    val device = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE) as? UsbDevice
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    log("USB permission ${if (granted) "granted" else "denied"} for ${device?.deviceName ?: "device"}")
                    refreshDevices()
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED,
                -> {
                    log(intent.action ?: "USB change")
                    refreshDevices()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildContent())
        registerUsbReceiver()
        log("MeshCore Easy Flash ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), Android ${Build.VERSION.RELEASE} API ${Build.VERSION.SDK_INT}")
        log("USB host feature: ${packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)}")
        log("Target board: ${BoardProfiles.HELTEC_WIFI_LORA_32_V2.displayName}. A bridge ID never proves the board model.")
        refreshDevices()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(usbReceiver) }
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun buildContent(): View {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }
        scroll.addView(root)

        root.addView(TextView(this).apply {
            text = "MeshCore Easy Flash"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            setTypeface(typeface, Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "M1 diagnostic: USB discovery and read-only ESP32 identity. No flash writes."
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(4), 0, dp(16))
        })

        statusView = TextView(this).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f) }
        root.addView(statusView)

        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(8))
            addView(Button(this@MainActivity).apply {
                text = "Refresh devices"
                setOnClickListener { refreshDevices() }
            })
        })

        root.addView(sectionTitle("USB devices"))
        devicesView = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(devicesView)

        root.addView(sectionTitle("Last identity"))
        identityView = TextView(this).apply {
            text = "Not read yet"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(4), 0, dp(16))
        }
        root.addView(identityView)

        root.addView(sectionTitle("Log"))
        logView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        root.addView(logView)
        return scroll
    }

    private fun sectionTitle(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(16), 0, dp(8))
    }

    private fun refreshDevices() {
        val devices = usbManager.deviceList.values.sortedBy { it.deviceName }
        statusView.text = "USB devices: ${devices.size}"
        devicesView.removeAllViews()
        if (devices.isEmpty()) {
            devicesView.addView(TextView(this).apply {
                text = "No USB device attached. Connect the board with a data cable."
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            })
            return
        }
        for (device in devices) devicesView.addView(deviceRow(device))
    }

    private fun deviceRow(device: UsbDevice): View {
        val interfaceClasses = (0 until device.interfaceCount).map { device.getInterface(it).interfaceClass }
        val bridge = UsbBridge.classify(device.vendorId, device.productId, interfaceClasses)
        val permitted = usbManager.hasPermission(device)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        column.addView(TextView(this).apply {
            text = buildString {
                append(device.deviceName).append('\n')
                append("VID:PID %04X:%04X · %s\n".format(device.vendorId, device.productId, bridge.displayName))
                append("Interfaces: ")
                append(if (interfaceClasses.isEmpty()) "none" else interfaceClasses.joinToString { "0x%02X".format(it) })
                append("\nPermission: ").append(if (permitted) "granted" else "not granted")
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextIsSelectable(true)
        })

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        if (!permitted) {
            actions.addView(Button(this).apply {
                text = "Grant access"
                setOnClickListener { requestPermission(device) }
            })
        }
        actions.addView(Button(this).apply {
            text = "Read identity"
            isEnabled = permitted && bridge != UsbBridge.UNKNOWN
            setOnClickListener { readIdentity(device) }
        })
        column.addView(actions)
        return column
    }

    private fun requestPermission(device: UsbDevice) {
        // The system fills EXTRA_DEVICE and EXTRA_PERMISSION_GRANTED, so this
        // PendingIntent must stay mutable.
        val flags = PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val pending = PendingIntent.getBroadcast(
            this,
            device.deviceId,
            Intent(PERMISSION_ACTION).setPackage(packageName),
            flags,
        )
        log("Requesting USB permission for ${device.deviceName}")
        usbManager.requestPermission(device, pending)
    }

    private fun readIdentity(device: UsbDevice) {
        if (!usbManager.hasPermission(device)) {
            requestPermission(device)
            return
        }
        log("Opening ${device.deviceName} at 115200 8N1")
        executor.execute {
            try {
                SerialTransportFactory.open(usbManager, device).use { transport ->
                    log("Asserting classic reset: DTR=GPIO0, RTS=EN")
                    Esp32Reset.classic(transport)
                    val client = Esp32RomClient(transport)
                    if (!client.sync()) {
                        log("ROM sync failed. Manual fallback: hold BOOT, tap RESET, release BOOT, then retry.")
                        return@use
                    }
                    val identity = client.readIdentity()
                    val report = formatIdentity(identity)
                    log(report.replace('\n', ' '))
                    runOnUiThread { identityView.text = report }
                }
            } catch (error: Exception) {
                log("Read failed: ${error.javaClass.simpleName}: ${error.message}")
            }
        }
    }

    private fun formatIdentity(identity: Esp32Identity): String = buildString {
        append("Chip: ")
        append(identity.chipName ?: "unrecognized (magic 0x%08X)".format(identity.chipMagic))
        append('\n')
        append("MAC: ").append(identity.macAddress ?: "unavailable").append('\n')
        val flash = identity.flash
        if (flash != null) {
            append("Flash: %s JEDEC 0x%06X, capacity %s".format(
                flash.manufacturerName,
                flash.rawId,
                flash.capacityLabel,
            ))
        } else {
            append("Flash: not read")
            identity.flashError?.let { append(" (").append(it).append(')') }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerUsbReceiver() {
        val filter = IntentFilter().apply {
            addAction(PERMISSION_ACTION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // The USB permission result is sent by the system, so the dynamic
            // receiver must accept broadcasts from outside the app.
            registerReceiver(usbReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(usbReceiver, filter)
        }
    }

    private fun log(message: String) {
        Log.i(TAG, message)
        val line = "[%s] %s".format(
            SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()),
            message,
        )
        runOnUiThread {
            logLines.addLast(line)
            while (logLines.size > MAX_LOG_LINES) logLines.removeFirst()
            logView.text = logLines.joinToString("\n")
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val TAG = "MeshCoreEasyFlash"
        const val PERMISSION_ACTION = "io.meshcore.easyflash.USB_PERMISSION"
        const val MAX_LOG_LINES = 200
    }
}
