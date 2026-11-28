package com.streamcontrol.tvremote.control

import android.content.Context
import android.util.Log
import android.view.KeyEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TvProfile(
    val name: String,
    val model: String,
    val ip: String,
    val ethernetMac: String,
    val bluetoothMac: String
)

data class LiveTvState(
    val reachable: Boolean = false,
    val screenOn: Boolean = false,
    val textFocused: Boolean = false,
    val textValue: String = "",
    val paired: Boolean = false,
    val btConnected: Boolean = false,
    val adbConnected: Boolean = false,
    val hasIrBlaster: Boolean = false,
    val tvName: String = "Bedroom TV",
    val volume: Int = 13,
    val muted: Boolean = false,
    val brightness: Int = 40,
    val activeInput: String = "HDMI 3 (PC)",
    val activePackage: String = "",
    val audioRoute: String = "TV Speakers",
    val sleepMinutes: Int = 0,
    val activeTransportBadge: String = "IR + WoL"
)

data class TvAppEntry(
    val label: String,
    val packageName: String
)

class TvControlManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("streamcontrol_tv_state", Context.MODE_PRIVATE)

    val irWol = IrAndWolController(context)
    val adbClient = AdbTcpClient(context)
    val btHid = BluetoothHidController(context) { _, _ -> }

    var currentTv = TvProfile(
        name = prefs.getString("tv_name", "Bedroom TV") ?: "Bedroom TV",
        model = "Toshiba M550NP 4K Google TV",
        ip = prefs.getString("tv_ip", "192.168.10.141") ?: "192.168.10.141",
        ethernetMac = prefs.getString("tv_mac", "90:3C:1D:A6:E9:25") ?: "90:3C:1D:A6:E9:25",
        bluetoothMac = prefs.getString("tv_bt_mac", "50:BA:02:D3:0A:6F") ?: "50:BA:02:D3:0A:6F"
    )

    var authToken: String?
        get() = prefs.getString("pair_token_${currentTv.ip}", null)
        set(value) = prefs.edit().putString("pair_token_${currentTv.ip}", value).apply()

    fun initBluetooth() {
        btHid.initialize(currentTv.bluetoothMac)
    }

    fun pairBluetooth(): Boolean = btHid.connectToTv(currentTv.bluetoothMac)

    fun updateTvIp(newIp: String) {
        currentTv = currentTv.copy(ip = newIp.trim())
        prefs.edit().putString("tv_ip", currentTv.ip).apply()
    }

    suspend fun pollStatus(): LiveTvState = withContext(Dispatchers.IO) {
        val json = bridgeRequest("GET", "/status")
        if (json != null && json.optBoolean("ok")) {
            val screenOn = json.optBoolean("screenOn", true)
            val pairedNow = authToken != null || json.optBoolean("hasPairedClients")
            val btOk = btHid.isConnected
            val adbOk = adbClient.isConnected
            val badge = if (!screenOn) {
                "STANDBY"
            } else {
                buildString {
                    append("LAN")
                    if (btOk) append("+BT")
                    else if (adbOk) append("+KEY")
                }
            }
            LiveTvState(
                reachable = true,
                screenOn = screenOn,
                textFocused = json.optBoolean("textFocused", false),
                textValue = json.optString("textValue", ""),
                paired = pairedNow,
                btConnected = btOk,
                adbConnected = adbOk,
                hasIrBlaster = irWol.hasIrEmitter,
                tvName = json.optString("tvName", currentTv.name),
                volume = json.optInt("volume", 15),
                muted = json.optBoolean("muted", false),
                brightness = json.optInt("brightness", -1),
                activeInput = json.optString("activeInput", "HDMI 3 (PC)"),
                activePackage = json.optString("activePackage", ""),
                audioRoute = json.optString("audioRoute", "TV Speakers"),
                sleepMinutes = json.optInt("sleepMinutes", 0),
                activeTransportBadge = badge
            )
        } else {
            LiveTvState(
                reachable = false,
                screenOn = false,
                paired = authToken != null,
                btConnected = btHid.isConnected,
                adbConnected = false,
                hasIrBlaster = irWol.hasIrEmitter,
                tvName = currentTv.name,
                activeTransportBadge = if (btHid.isConnected) "BT" else if (irWol.hasIrEmitter) "IR+WoL" else "OFFLINE"
            )
        }
    }

    suspend fun startTvPinPairing(): Boolean {
        val res = bridgeRequest("POST", "/pair/start")
        return res?.optBoolean("ok") == true
    }

    suspend fun confirmTvPinPairing(pin: String): Boolean {
        val enc = URLEncoder.encode(pin.trim(), "UTF-8")
        val res = bridgeRequest("POST", "/pair/confirm?pin=$enc")
        if (res?.optBoolean("ok") == true) {
            authToken = res.optString("token")
            adbClient.ensureConnected(currentTv.ip)
            return true
        }
        return false
    }

    suspend fun connectLanAdb(): Boolean = adbClient.ensureConnected(currentTv.ip)

    /**
     * Accurately wakes TV from BOTH networked standby (reachable=true, screenOn=false)
     * AND deep AC/network sleep (reachable=false, screenOn=false), or puts TV to standby when screenOn=true.
     */
    suspend fun togglePower(state: LiveTvState): String {
        return if (!state.screenOn) {
            // TV IS IN STANDBY OR DEEP OFF -> WAKE UP USING ALL AVAILABLE CHANNELS!
            var wokeViaBridge = false
            if (state.reachable) {
                val res = bridgeRequest("POST", "/power?action=wake")
                wokeViaBridge = res?.optBoolean("ok") == true
                // Also fire KEYCODE_WAKEUP over ADB TCP if authorized
                if (state.adbConnected) {
                    adbClient.sendKeyEvent(currentTv.ip, KeyEvent.KEYCODE_WAKEUP)
                }
            }
            // Always send Ethernet Wake-on-LAN Magic Packet as well
            val wolSent = irWol.sendWakeOnLan(currentTv.ethernetMac, "192.168.10.255", currentTv.ip)

            // If LAN bridge wasn't reachable (deep sleep), also fire factory IR Blaster + BT HID
            val irSent = if (!wokeViaBridge) {
                if (btHid.isConnected) btHid.sendConsumerUsage(BluetoothHidController.USAGE_POWER)
                irWol.transmitIrCommand(IrAndWolController.IrCommand.POWER)
            } else false

            when {
                wokeViaBridge -> "Waking Bedroom TV (LAN Wakeup)"
                irSent && wolSent -> "Waking Bedroom TV (IR + WoL)"
                irSent -> "Waking Bedroom TV (IR Blaster)"
                wolSent -> "Sent Wake-on-LAN Packet"
                else -> "Wake signal sent"
            }
        } else {
            // TV SCREEN IS ON -> PUT TO STANDBY!
            if (state.reachable) {
                val res = bridgeRequest("POST", "/power?action=sleep")
                if (res?.optBoolean("ok") == true) {
                    return "Bedroom TV -> Standby"
                }
            }
            when {
                btHid.isConnected && btHid.sendConsumerUsage(BluetoothHidController.USAGE_POWER) ->
                    "Standby sent via Bluetooth"
                adbClient.sendKeyEvent(currentTv.ip, KeyEvent.KEYCODE_SLEEP) ->
                    "Standby sent via LAN"
                irWol.transmitIrCommand(IrAndWolController.IrCommand.POWER) ->
                    "Standby sent via IR Blaster"
                else -> "Standby requested"
            }
        }
    }

    suspend fun sendNavigation(action: NavAction, tvReachable: Boolean): String {
        if (!tvReachable && !btHid.isConnected) {
            val irCmd = action.irFallback
            if (irCmd != null && irWol.transmitIrCommand(irCmd)) {
                return "${action.label} (IR)"
            }
        }

        if (btHid.isConnected && action.btConsumerUsage != null) {
            if (btHid.sendConsumerUsage(action.btConsumerUsage)) {
                return "${action.label} (BT)"
            }
        }

        if (tvReachable && action.bridgeMediaCmd != null) {
            val res = bridgeRequest("POST", "/media?cmd=${action.bridgeMediaCmd}")
            if (res?.optBoolean("ok") == true) {
                return action.label
            }
        }

        if (tvReachable && adbClient.sendKeyEvent(currentTv.ip, action.androidKeyCode)) {
            return action.label
        }

        action.irFallback?.let {
            if (irWol.transmitIrCommand(it)) return "${action.label} (IR)"
        }
        return action.label
    }

    suspend fun setVolume(level: Int, tvReachable: Boolean) {
        if (tvReachable) {
            bridgeRequest("POST", "/volume?level=${level.coerceIn(0, 100)}")
        }
    }

    suspend fun stepVolumeIrOrBt(up: Boolean, tvReachable: Boolean) {
        if (!tvReachable) {
            irWol.transmitIrCommand(if (up) IrAndWolController.IrCommand.VOL_UP else IrAndWolController.IrCommand.VOL_DOWN)
        } else if (btHid.isConnected) {
            btHid.sendConsumerUsage(if (up) BluetoothHidController.USAGE_VOL_UP else BluetoothHidController.USAGE_VOL_DOWN)
        }
    }

    suspend fun toggleMute(tvReachable: Boolean): Boolean {
        if (tvReachable) {
            val res = bridgeRequest("POST", "/volume?mute=toggle")
            if (res != null) return res.optBoolean("muted", false)
        }
        if (btHid.isConnected) {
            btHid.sendConsumerUsage(BluetoothHidController.USAGE_MUTE)
        } else {
            irWol.transmitIrCommand(IrAndWolController.IrCommand.MUTE)
        }
        return false
    }

    suspend fun setBrightness(level: Int, tvReachable: Boolean) {
        if (tvReachable) {
            bridgeRequest("POST", "/brightness?level=${level.coerceIn(0, 100)}")
        }
    }

    suspend fun readTvBrightness(): Int? {
        val res = bridgeRequest("POST", "/brightness?read=1", readTimeoutMs = 10000) ?: return null
        return if (res.optBoolean("ok")) res.optInt("brightness", -1).takeIf { it >= 0 } else null
    }

    /**
     * Live typing: replaces the TV text field content with [newText]. If no editable field is
     * reachable through the accessibility helper (e.g. a custom on-screen keyboard grid), falls
     * back to real key events over the LAN key bridge using the difference from [prevText].
     */
    suspend fun syncTypedText(newText: String, prevText: String, tvReachable: Boolean): String {
        if (!tvReachable) return "TV offline"
        val enc = URLEncoder.encode(newText, "UTF-8")
        val res = bridgeRequest("POST", "/text?value=$enc")
        if (res?.optBoolean("ok") == true) return "Typed"

        val common = newText.commonPrefixWith(prevText).length
        val deletes = prevText.length - common
        if (deletes > 0) {
            adbClient.sendShellCommand(currentTv.ip, "input keyevent " + List(deletes) { "67" }.joinToString(" "))
        }
        val added = newText.substring(common)
        if (added.isNotEmpty()) {
            if (!adbClient.sendText(currentTv.ip, added)) btHid.sendText(added)
        }
        return "Typed (keys)"
    }

    suspend fun sendEnter(tvReachable: Boolean): String {
        if (tvReachable) {
            val res = bridgeRequest("POST", "/text?action=enter")
            if (res?.optBoolean("ok") == true) return "Enter"
            if (adbClient.sendKeyEvent(currentTv.ip, KeyEvent.KEYCODE_ENTER)) return "Enter"
        }
        if (btHid.isConnected && btHid.sendKeyboardHidKey(0x28.toByte())) return "Enter (BT)"
        return "Enter"
    }

    suspend fun switchInput(inputCode: String, tvReachable: Boolean): String {
        if (tvReachable) {
            val res = bridgeRequest("POST", "/input?id=$inputCode")
            if (res?.optBoolean("ok") == true) {
                return when (inputCode) {
                    "HW4" -> "HDMI 3 (PC)"
                    "HW3" -> "HDMI 2"
                    "HW2" -> "HDMI 1"
                    "TUNER" -> "Live TV"
                    else -> "Google TV"
                }
            }
        }
        irWol.transmitIrCommand(IrAndWolController.IrCommand.INPUT)
        return "Input (IR)"
    }

    suspend fun launchApp(pkg: String, label: String, state: LiveTvState): String {
        if (!state.reachable) {
            togglePower(state)
            return "Waking TV for $label..."
        }
        val enc = URLEncoder.encode(pkg, "UTF-8")
        val res = bridgeRequest("POST", "/launch?pkg=$enc")
        return if (res?.optBoolean("ok") == true) "Launched $label" else "App not found: $label"
    }

    suspend fun fetchInstalledTvApps(): List<TvAppEntry> = withContext(Dispatchers.IO) {
        val res = bridgeRequest("GET", "/apps") ?: return@withContext emptyList()
        val arr = res.optJSONArray("apps") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(TvAppEntry(o.optString("label"), o.optString("pkg")))
            }
        }
    }

    suspend fun setSleepTimer(minutes: Int) {
        bridgeRequest("POST", "/sleep?minutes=$minutes")
    }

    suspend fun openTvSettingsPanel(panel: String) {
        bridgeRequest("POST", "/media?cmd=$panel")
    }

    suspend fun sendChannelDigits(digits: String, tvReachable: Boolean) {
        for (ch in digits) {
            if (tvReachable) {
                val code = KeyEvent.KEYCODE_0 + (ch - '0')
                adbClient.sendKeyEvent(currentTv.ip, code)
            } else {
                val ir = IrAndWolController.IrCommand.valueOf("DIGIT_$ch")
                irWol.transmitIrCommand(ir)
            }
        }
        if (tvReachable) adbClient.sendKeyEvent(currentTv.ip, KeyEvent.KEYCODE_DPAD_CENTER)
    }

    suspend fun sendKeyboardText(text: String, tvReachable: Boolean): String {
        val enc = URLEncoder.encode(text, "UTF-8")
        if (tvReachable) {
            val res = bridgeRequest("POST", "/text?value=$enc")
            if (res?.optBoolean("ok") == true) return "Typed into TV field"
            if (adbClient.sendText(currentTv.ip, text)) return "Typed via LAN"
        }
        if (btHid.sendText(text)) return "Typed via Bluetooth HID"
        return "Focus a text field on TV first"
    }

    private suspend fun bridgeRequest(method: String, pathAndQuery: String, readTimeoutMs: Int = 2000): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val url = URL("http://${currentTv.ip}:9876$pathAndQuery")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 1400
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.use { it.readBytes().toString(Charsets.UTF_8) } ?: return@withContext null
            conn.disconnect()
            JSONObject(body)
        } catch (e: Exception) {
            Log.d("TvControl", "Bridge unreachable ($pathAndQuery): ${e.message}")
            null
        }
    }

    enum class NavAction(
        val label: String,
        val androidKeyCode: Int,
        val btConsumerUsage: Int?,
        val bridgeMediaCmd: String?,
        val irFallback: IrAndWolController.IrCommand?
    ) {
        UP("Up", KeyEvent.KEYCODE_DPAD_UP, BluetoothHidController.USAGE_MENU_UP, null, IrAndWolController.IrCommand.UP),
        DOWN("Down", KeyEvent.KEYCODE_DPAD_DOWN, BluetoothHidController.USAGE_MENU_DOWN, null, IrAndWolController.IrCommand.DOWN),
        LEFT("Left", KeyEvent.KEYCODE_DPAD_LEFT, BluetoothHidController.USAGE_MENU_LEFT, null, IrAndWolController.IrCommand.LEFT),
        RIGHT("Right", KeyEvent.KEYCODE_DPAD_RIGHT, BluetoothHidController.USAGE_MENU_RIGHT, null, IrAndWolController.IrCommand.RIGHT),
        OK("OK", KeyEvent.KEYCODE_DPAD_CENTER, BluetoothHidController.USAGE_MENU_PICK, null, IrAndWolController.IrCommand.OK),
        BACK("Back", KeyEvent.KEYCODE_BACK, BluetoothHidController.USAGE_BACK, "back", IrAndWolController.IrCommand.BACK),
        HOME("Google TV Home", KeyEvent.KEYCODE_HOME, BluetoothHidController.USAGE_HOME, "home", IrAndWolController.IrCommand.HOME),
        MENU("Menu", KeyEvent.KEYCODE_MENU, 0x0040, null, IrAndWolController.IrCommand.MENU),
        QUICK_SETTINGS("Quick Settings", KeyEvent.KEYCODE_SETTINGS, null, null, null),
        ASSIST("Google Assistant", KeyEvent.KEYCODE_ASSIST, BluetoothHidController.USAGE_VOICE_SEARCH, "assist", null),
        PLAY_PAUSE("Play / Pause", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, BluetoothHidController.USAGE_PLAY_PAUSE, "play_pause", IrAndWolController.IrCommand.PLAY_PAUSE),
        REWIND("Rewind", KeyEvent.KEYCODE_MEDIA_REWIND, BluetoothHidController.USAGE_REWIND, "rewind", IrAndWolController.IrCommand.REWIND),
        FAST_FORWARD("Fast Forward", KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, BluetoothHidController.USAGE_FAST_FORWARD, "ffwd", IrAndWolController.IrCommand.FAST_FORWARD),
        SUBTITLES("Captions", KeyEvent.KEYCODE_CAPTIONS, null, null, null),
        CH_UP("Channel Up", KeyEvent.KEYCODE_CHANNEL_UP, BluetoothHidController.USAGE_CHANNEL_UP, null, IrAndWolController.IrCommand.CH_UP),
        CH_DOWN("Channel Down", KeyEvent.KEYCODE_CHANNEL_DOWN, BluetoothHidController.USAGE_CHANNEL_DOWN, null, IrAndWolController.IrCommand.CH_DOWN)
    }
}
