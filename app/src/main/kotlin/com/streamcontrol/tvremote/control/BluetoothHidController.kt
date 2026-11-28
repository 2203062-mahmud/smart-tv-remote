package com.streamcontrol.tvremote.control

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log
import java.util.concurrent.Executors

/**
 * Native Android Bluetooth HID Remote Controller (Consumer Control + Keyboard composite descriptor).
 * Allows Redmi Note 7 to pair directly with Bedroom TV (50:BA:02:D3:0A:6F) as a Bluetooth TV Remote.
 */
@SuppressLint("MissingPermission")
class BluetoothHidController(
    private val context: Context,
    private val onStateChanged: (Boolean, String) -> Unit
) {
    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val btAdapter: BluetoothAdapter? = btManager?.adapter
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile private var hidDevice: BluetoothHidDevice? = null
    @Volatile private var connectedHost: BluetoothDevice? = null
    @Volatile var isConnected: Boolean = false
        private set

    // Composite HID Report Descriptor:
    // Report ID 1: Keyboard (8 bytes: modifier, reserved, 6 keycodes)
    // Report ID 2: Consumer Control (2 bytes: 16-bit Consumer Usage code for TV Remote keys)
    private val hidDescriptor = byteArrayOf(
        // Keyboard (Report ID 1)
        0x05.toByte(), 0x01.toByte(),       // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(),       // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
        0x85.toByte(), 0x01.toByte(),       //   Report ID (1)
        0x05.toByte(), 0x07.toByte(),       //   Usage Page (Key Codes)
        0x19.toByte(), 0xE0.toByte(),       //   Usage Minimum (224)
        0x29.toByte(), 0xE7.toByte(),       //   Usage Maximum (231)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),       //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),       //   Report Size (1)
        0x95.toByte(), 0x08.toByte(),       //   Report Count (8)
        0x81.toByte(), 0x02.toByte(),       //   Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x75.toByte(), 0x08.toByte(),       //   Report Size (8)
        0x81.toByte(), 0x01.toByte(),       //   Input (Constant)
        0x95.toByte(), 0x06.toByte(),       //   Report Count (6)
        0x75.toByte(), 0x08.toByte(),       //   Report Size (8)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x25.toByte(), 0x65.toByte(),       //   Logical Maximum (101)
        0x05.toByte(), 0x07.toByte(),       //   Usage Page (Key Codes)
        0x19.toByte(), 0x00.toByte(),       //   Usage Minimum (0)
        0x29.toByte(), 0x65.toByte(),       //   Usage Maximum (101)
        0x81.toByte(), 0x00.toByte(),       //   Input (Data, Array)
        0xC0.toByte(),                      // End Collection

        // Consumer Control / TV Remote (Report ID 2)
        0x05.toByte(), 0x0C.toByte(),       // Usage Page (Consumer)
        0x09.toByte(), 0x01.toByte(),       // Usage (Consumer Control)
        0xA1.toByte(), 0x01.toByte(),       // Collection (Application)
        0x85.toByte(), 0x02.toByte(),       //   Report ID (2)
        0x19.toByte(), 0x00.toByte(),       //   Usage Minimum (0)
        0x2A.toByte(), 0x9C.toByte(), 0x02.toByte(), // Usage Maximum (0x029C)
        0x15.toByte(), 0x00.toByte(),       //   Logical Minimum (0)
        0x26.toByte(), 0x9C.toByte(), 0x02.toByte(), // Logical Maximum (0x029C)
        0x95.toByte(), 0x01.toByte(),       //   Report Count (1)
        0x75.toByte(), 0x10.toByte(),       //   Report Size (16)
        0x81.toByte(), 0x00.toByte(),       //   Input (Data, Array)
        0xC0.toByte()                       // End Collection
    )

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.i(TAG, "HID App registered=$registered plugged=${pluggedDevice?.address}")
            if (registered && pluggedDevice != null) {
                hidDevice?.connect(pluggedDevice)
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            val connected = state == BluetoothProfile.STATE_CONNECTED
            connectedHost = if (connected) device else null
            isConnected = connected
            val label = if (connected) "BT Connected (${device?.name ?: device?.address})" else "BT Standby"
            Log.i(TAG, label)
            onStateChanged(connected, label)
        }
    }

    fun initialize(targetBtMac: String? = null) {
        val adapter = btAdapter ?: return
        if (!adapter.isEnabled) return
        runCatching {
            adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                    val hid = proxy as? BluetoothHidDevice ?: return
                    hidDevice = hid
                    val sdp = BluetoothHidDeviceAppSdpSettings(
                        "StreamControl Remote",
                        "Google TV Wireless HID Remote",
                        "StreamControl",
                        BluetoothHidDevice.SUBCLASS1_COMBO,
                        hidDescriptor
                    )
                    hid.registerApp(sdp, null, null, executor, callback)
                    if (targetBtMac != null) {
                        connectToTv(targetBtMac)
                    }
                }

                override fun onServiceDisconnected(profile: Int) {
                    hidDevice = null
                    connectedHost = null
                    isConnected = false
                }
            }, BluetoothProfile.HID_DEVICE)
        }
    }

    fun connectToTv(btMac: String): Boolean {
        val adapter = btAdapter ?: return false
        if (!adapter.isEnabled) return false
        return try {
            val dev = adapter.getRemoteDevice(btMac.uppercase())
            if (dev.bondState == BluetoothDevice.BOND_NONE) {
                dev.createBond()
            }
            hidDevice?.connect(dev) ?: false
        } catch (e: Exception) {
            Log.e(TAG, "BT connect error: ${e.message}")
            false
        }
    }

    fun sendConsumerUsage(usage16: Int): Boolean {
        val hid = hidDevice ?: return false
        val host = connectedHost ?: return false
        val press = byteArrayOf((usage16 and 0xFF).toByte(), ((usage16 ushr 8) and 0xFF).toByte())
        val release = byteArrayOf(0, 0)
        val ok = hid.sendReport(host, 2, press)
        Thread.sleep(25)
        hid.sendReport(host, 2, release)
        return ok
    }

    fun sendKeyboardHidKey(hidKeyCode: Byte, modifier: Byte = 0): Boolean {
        val hid = hidDevice ?: return false
        val host = connectedHost ?: return false
        val down = byteArrayOf(modifier, 0, hidKeyCode, 0, 0, 0, 0, 0)
        val up = ByteArray(8)
        val ok = hid.sendReport(host, 1, down)
        Thread.sleep(25)
        hid.sendReport(host, 1, up)
        return ok
    }

    fun sendText(text: String): Boolean {
        if (!isConnected) return false
        for (ch in text) {
            val (mod, code) = charToHid(ch) ?: continue
            sendKeyboardHidKey(code, mod)
            Thread.sleep(18)
        }
        return true
    }

    private fun charToHid(c: Char): Pair<Byte, Byte>? {
        val shift: Byte = 0x02
        return when (c) {
            in 'a'..'z' -> (0.toByte()) to ((c - 'a' + 0x04).toByte())
            in 'A'..'Z' -> shift to ((c - 'A' + 0x04).toByte())
            in '1'..'9' -> (0.toByte()) to ((c - '1' + 0x1E).toByte())
            '0' -> (0.toByte()) to 0x27.toByte()
            ' ' -> (0.toByte()) to 0x2C.toByte()
            '-' -> (0.toByte()) to 0x2D.toByte()
            '.' -> (0.toByte()) to 0x37.toByte()
            else -> null
        }
    }

    companion object {
        private const val TAG = "BtHidRemote"

        // Consumer Page (0x0C) usages recognized natively by Android TV
        const val USAGE_POWER = 0x0030
        const val USAGE_MENU_PICK = 0x0041
        const val USAGE_MENU_UP = 0x0042
        const val USAGE_MENU_DOWN = 0x0043
        const val USAGE_MENU_LEFT = 0x0044
        const val USAGE_MENU_RIGHT = 0x0045
        const val USAGE_CHANNEL_UP = 0x009C
        const val USAGE_CHANNEL_DOWN = 0x009D
        const val USAGE_FAST_FORWARD = 0x00B3
        const val USAGE_REWIND = 0x00B4
        const val USAGE_PLAY_PAUSE = 0x00CD
        const val USAGE_MUTE = 0x00E2
        const val USAGE_VOL_UP = 0x00E9
        const val USAGE_VOL_DOWN = 0x00EA
        const val USAGE_VOICE_SEARCH = 0x0221
        const val USAGE_HOME = 0x0223
        const val USAGE_BACK = 0x0224
    }
}
