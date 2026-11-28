package com.streamcontrol.tvbridge

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.UUID
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlin.random.Random

class TvBridgeService : Service() {

    private val executor = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    private var serverSocket: ServerSocket? = null

    @Volatile private var activePin: String? = null
    @Volatile private var sleepEndElapsedMs: Long = 0L
    private var sleepRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        startHttpServer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (!running) startHttpServer()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        running = false
        runCatching { serverSocket?.close() }
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val channelId = "streamcontrol_tv_bridge"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                channelId,
                "StreamControl TV Bridge",
                NotificationManager.IMPORTANCE_MIN
            )
            nm.createNotificationChannel(ch)
            val notif = Notification.Builder(this, channelId)
                .setContentTitle("StreamControl TV Bridge")
                .setContentText("Listening for remote sync on LAN port 9876")
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .build()
            startForeground(1001, notif)
        }
    }

    private fun startHttpServer() {
        running = true
        executor.execute {
            try {
                val ss = ServerSocket(PORT)
                ss.reuseAddress = true
                serverSocket = ss
                Log.i(TAG, "TV Bridge listening on 0.0.0.0:$PORT")
                while (running) {
                    val client = ss.accept()
                    executor.execute { handleClient(client) }
                }
            } catch (e: Exception) {
                if (running) Log.e(TAG, "Server error: ${e.message}")
            }
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val fullUri = parts[1]

            var contentLength = 0
            while (true) {
                val hdr = reader.readLine()
                if (hdr.isNullOrEmpty()) break
                if (hdr.lowercase().startsWith("content-length:")) {
                    contentLength = hdr.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }
            if (contentLength > 0) {
                val buf = CharArray(contentLength)
                reader.read(buf, 0, contentLength)
            }

            val path = fullUri.substringBefore("?")
            val query = parseQuery(fullUri.substringAfter("?", ""))

            val responseJson = try {
                routeRequest(method, path, query)
            } catch (e: Exception) {
                Log.e(TAG, "Route error $path: ${e.message}", e)
                JSONObject().put("ok", false).put("error", e.message ?: "error")
            }

            val bodyBytes = responseJson.toString().toByteArray(Charsets.UTF_8)
            val header = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: application/json; charset=utf-8\r\n")
                append("Content-Length: ${bodyBytes.size}\r\n")
                append("Connection: close\r\n\r\n")
            }.toByteArray(Charsets.UTF_8)

            val out = sock.getOutputStream()
            out.write(header)
            out.write(bodyBytes)
            out.flush()
        }
    }

    private fun parseQuery(q: String): Map<String, String> {
        if (q.isEmpty()) return emptyMap()
        return q.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else {
                val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                k to v
            }
        }.toMap()
    }

    private fun isTvScreenAwake(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val vtScreen = readSystemProp("sys.vt.screen.state")
        val vtPowerOff = readSystemProp("sys.vt.power.off")
        if (vtScreen.equals("off", ignoreCase = true) || vtPowerOff == "1") {
            return false
        }
        return pm.isInteractive
    }

    @Suppress("DEPRECATION")
    private fun wakeTvScreenNow() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        runCatching {
            val wl = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "streamcontrol:tvwakeup"
            )
            wl.acquire(3000L)
        }
        mainHandler.post {
            runCatching {
                val i = Intent(this, WakeUpActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                }
                startActivity(i)
            }
        }
    }

    private fun sleepTvScreenNow(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            TvRemoteAccessibilityService.instance?.performGlobalAction(
                AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
            ) == true
        } else false
    }

    private fun routeRequest(method: String, path: String, q: Map<String, String>): JSONObject {
        val prefs = getSharedPreferences("tv_bridge_prefs", Context.MODE_PRIVATE)
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        return when (path) {
            "/ping", "/status" -> {
                val screenOn = isTvScreenAwake()
                val ts = TvRemoteAccessibilityService.instance?.readTextFieldState()
                val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val volPct = ((curVol * 100f) / maxVol).roundToInt().coerceIn(0, 100)
                val muted = audio.isStreamMute(AudioManager.STREAM_MUSIC)

                val brightPct = TvRemoteAccessibilityService.lastKnownBrightness

                val fgPkg = TvRemoteAccessibilityService.currentForegroundPackage
                val activeInput = readSystemProp("sys.vt.input.switch_source_id")
                val inputLabel = when {
                    fgPkg == "com.vt.tv.tvcenter" && activeInput.endsWith("HW4") -> "HDMI 3 (PC)"
                    fgPkg == "com.vt.tv.tvcenter" && activeInput.endsWith("HW3") -> "HDMI 2"
                    fgPkg == "com.vt.tv.tvcenter" && activeInput.endsWith("HW2") -> "HDMI 1"
                    fgPkg == "com.vt.tv.tvcenter" -> "Live TV"
                    else -> "Google TV"
                }

                val audioRoute = detectAudioOutputLabel(audio)
                val sleepRemMin = if (sleepEndElapsedMs > SystemClock.elapsedRealtime()) {
                    (((sleepEndElapsedMs - SystemClock.elapsedRealtime()) + 59_999L) / 60_000L).toInt()
                } else 0

                val tvName = Settings.Global.getString(contentResolver, Settings.Global.DEVICE_NAME)
                    ?: Settings.Secure.getString(contentResolver, "bluetooth_name")
                    ?: "Bedroom TV"

                JSONObject()
                    .put("ok", true)
                    .put("screenOn", screenOn)
                    .put("textFocused", ts?.focused == true)
                    .put("textValue", ts?.text ?: "")
                    .put("tvName", tvName)
                    .put("model", Build.MODEL)
                    .put("volume", volPct)
                    .put("muted", muted)
                    .put("brightness", brightPct)
                    .put("activeInput", inputLabel)
                    .put("activePackage", fgPkg)
                    .put("audioRoute", audioRoute)
                    .put("sleepMinutes", sleepRemMin)
                    .put("hasPairedClients", prefs.getStringSet("tokens", emptySet())?.isNotEmpty() == true)
            }

            "/power" -> {
                val action = q["action"] ?: "toggle"
                val currentlyOn = isTvScreenAwake()
                val targetWake = when (action) {
                    "wake" -> true
                    "sleep" -> false
                    else -> !currentlyOn
                }
                if (targetWake) {
                    wakeTvScreenNow()
                    JSONObject().put("ok", true).put("screenOn", true).put("action", "wake")
                } else {
                    val slept = sleepTvScreenNow()
                    JSONObject().put("ok", slept).put("screenOn", false).put("action", "sleep")
                }
            }

            "/pair/start" -> {
                if (!isTvScreenAwake()) wakeTvScreenNow()
                val pin = Random.nextInt(100000, 999999).toString()
                activePin = pin
                mainHandler.post {
                    val i = Intent(this, PinOverlayActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra("pin", pin)
                    }
                    startActivity(i)
                }
                JSONObject().put("ok", true).put("message", "PIN shown on TV")
            }

            "/pair/confirm" -> {
                val entered = q["pin"]?.trim()
                if (entered != null && entered == activePin) {
                    activePin = null
                    val token = UUID.randomUUID().toString()
                    val existing = prefs.getStringSet("tokens", emptySet())?.toMutableSet() ?: mutableSetOf()
                    existing.add(token)
                    prefs.edit().putStringSet("tokens", existing).apply()
                    sendBroadcast(Intent(PinOverlayActivity.ACTION_CLOSE_PIN).setPackage(packageName))
                    JSONObject().put("ok", true).put("token", token)
                } else {
                    JSONObject().put("ok", false).put("error", "Invalid PIN")
                }
            }

            "/volume" -> {
                val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                when {
                    q["mute"] == "toggle" -> {
                        audio.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_TOGGLE_MUTE,
                            AudioManager.FLAG_SHOW_UI
                        )
                    }
                    q["level"] != null -> {
                        val pct = q["level"]!!.toIntOrNull()?.coerceIn(0, 100) ?: 50
                        val target = ((pct / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
                        if (audio.isStreamMute(AudioManager.STREAM_MUSIC) && target > 0) {
                            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
                        }
                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
                    }
                    q["delta"] != null -> {
                        val d = q["delta"]!!.toIntOrNull() ?: 0
                        val dir = if (d >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
                    }
                }
                val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                JSONObject()
                    .put("ok", true)
                    .put("volume", ((curVol * 100f) / maxVol).roundToInt())
                    .put("muted", audio.isStreamMute(AudioManager.STREAM_MUSIC))
            }

            "/brightness" -> {
                val pct = q["level"]?.toIntOrNull()?.coerceIn(0, 100) ?: 100
                TvRemoteAccessibilityService.instance?.applySilentBrightness(pct)
                TvRemoteAccessibilityService.lastKnownBrightness = pct
                JSONObject().put("ok", true).put("brightness", pct)
            }

            "/input" -> {
                if (!isTvScreenAwake()) wakeTvScreenNow()
                val id = q["id"] ?: "HW4"
                mainHandler.post {
                    when (id) {
                        "HOME" -> {
                            val home = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            startActivity(home)
                            TvRemoteAccessibilityService.currentForegroundPackage = "com.google.android.apps.tv.launcherx"
                        }
                        "TUNER" -> {
                            val uri = Uri.parse("content://android.media.tv/passthrough/com.vt.source.tuner%2F.TunerTvInputService%2FHW0")
                            val tvIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                                setClassName("com.vt.tv.tvcenter", "com.vt.tv.tvcenter.LiveTVMainActivity")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { startActivity(tvIntent) }
                            TvRemoteAccessibilityService.currentForegroundPackage = "com.vt.tv.tvcenter"
                        }
                        else -> {
                            val uri = Uri.parse("content://android.media.tv/passthrough/com.vt.source.external%2F.hdmi.HdmiTvInputService%2F$id")
                            val hdmiIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                                setClassName("com.vt.tv.tvcenter", "com.vt.tv.tvcenter.LiveTVMainActivity")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { startActivity(hdmiIntent) }
                            TvRemoteAccessibilityService.currentForegroundPackage = "com.vt.tv.tvcenter"
                        }
                    }
                }
                JSONObject().put("ok", true).put("input", id)
            }

            "/launch" -> {
                if (!isTvScreenAwake()) wakeTvScreenNow()
                val pkg = q["pkg"] ?: return JSONObject().put("ok", false).put("error", "Missing pkg")
                val pm = packageManager
                val launchIntent = pm.getLeanbackLaunchIntentForPackage(pkg)
                    ?: pm.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    mainHandler.post { runCatching { startActivity(launchIntent) } }
                    TvRemoteAccessibilityService.currentForegroundPackage = pkg
                    JSONObject().put("ok", true).put("launched", pkg)
                } else {
                    JSONObject().put("ok", false).put("error", "Package not launchable: $pkg")
                }
            }

            "/apps" -> {
                val pm = packageManager
                val arr = JSONArray()
                val leanbackQuery = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                val activities = pm.queryIntentActivities(leanbackQuery, 0)
                val seen = HashSet<String>()
                for (ri in activities) {
                    val pkg = ri.activityInfo.packageName
                    if (pkg == packageName || !seen.add(pkg)) continue
                    val label = ri.loadLabel(pm).toString()
                    arr.put(JSONObject().put("label", label).put("pkg", pkg))
                }
                JSONObject().put("ok", true).put("apps", arr)
            }

            "/media" -> {
                val cmd = q["cmd"] ?: ""
                when (cmd) {
                    "play_pause" -> dispatchMediaKey(audio, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    "rewind" -> dispatchMediaKey(audio, KeyEvent.KEYCODE_MEDIA_REWIND)
                    "ffwd" -> dispatchMediaKey(audio, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
                    "back" -> TvRemoteAccessibilityService.instance?.performBack()
                    "home" -> TvRemoteAccessibilityService.instance?.performHome() ?: run {
                        mainHandler.post {
                            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                    "assist" -> mainHandler.post {
                        runCatching {
                            startActivity(Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                    "picture_settings" -> mainHandler.post {
                        val ctx = TvRemoteAccessibilityService.instance ?: this
                        runCatching {
                            val i = Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.picture.ui.PictureActivity")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(i)
                        }
                    }
                    "sound_settings" -> mainHandler.post {
                        val ctx = TvRemoteAccessibilityService.instance ?: this
                        runCatching {
                            val i = Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.sound.ui.SoundActivity")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(i)
                        }
                    }
                    "tv_menu" -> mainHandler.post {
                        runCatching {
                            sendBroadcast(Intent("com.hisense.mixbar.Action").setPackage("com.vt.tv.commonui"))
                        }
                        runCatching {
                            sendBroadcast(Intent("com.hisense.mixbar.Action"))
                        }
                    }
                    "quick_settings" -> mainHandler.post {
                        val ctx = TvRemoteAccessibilityService.instance ?: this
                        runCatching {
                            ctx.startActivity(
                                Intent("com.android.settings.action.QUICK_MENU")
                                    .setPackage("com.android.tv.settings")
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        runCatching {
                            sendBroadcast(Intent("com.android.settings.action.QUICK_MENU").setPackage("com.android.tv.settings"))
                        }
                    }
                    "tv_settings" -> mainHandler.post {
                        val ctx = TvRemoteAccessibilityService.instance ?: this
                        runCatching {
                            ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                    "wifi_settings" -> mainHandler.post {
                        val ctx = TvRemoteAccessibilityService.instance ?: this
                        runCatching {
                            val i = Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.connectivity.NetworkActivity")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(i)
                        }
                    }
                    "bluetooth_settings" -> {
                        val svc = TvRemoteAccessibilityService.instance
                        if (svc != null) {
                            svc.openBluetoothSettingsViaMenu()
                        } else {
                            mainHandler.post {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        }
                    }
                }
                JSONObject().put("ok", true).put("cmd", cmd)
            }

            "/text" -> {
                val svc = TvRemoteAccessibilityService.instance
                if (q["action"] == "enter") {
                    JSONObject().put("ok", svc?.imeEnter() ?: false)
                } else {
                    JSONObject().put("ok", svc?.setFocusedText(q["value"] ?: "") ?: false)
                }
            }

            "/sleep" -> {
                val mins = q["minutes"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                sleepRunnable?.let { mainHandler.removeCallbacks(it) }
                if (mins == 0) {
                    sleepEndElapsedMs = 0L
                } else {
                    sleepEndElapsedMs = SystemClock.elapsedRealtime() + mins * 60_000L
                    val r = Runnable {
                        sleepEndElapsedMs = 0L
                        sleepTvScreenNow()
                    }
                    sleepRunnable = r
                    mainHandler.postDelayed(r, mins * 60_000L)
                }
                JSONObject().put("ok", true).put("sleepMinutes", mins)
            }

            else -> JSONObject().put("ok", false).put("error", "Unknown endpoint: $path")
        }
    }

    private fun dispatchMediaKey(audio: AudioManager, keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun detectAudioOutputLabel(audio: AudioManager): String {
        val outs = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        for (d in outs) {
            when (d.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO ->
                    return "BT: ${d.productName}"
                AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC ->
                    return "HDMI eARC"
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET ->
                    return "Headphones"
            }
        }
        return "TV Speakers"
    }

    private fun readSystemProp(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java, String::class.java)
            get.invoke(null, key, "") as String
        }.getOrDefault("")
    }

    companion object {
        private const val TAG = "TvBridgeService"
        const val PORT = 9876
    }
}
