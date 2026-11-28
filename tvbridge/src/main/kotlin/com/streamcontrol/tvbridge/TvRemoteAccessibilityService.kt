package com.streamcontrol.tvbridge

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction

/**
 * Helper that lets the StreamControl phone remote operate the TV the same way a person with the
 * physical remote would:
 *  - Picture brightness: drives the TV's own Settings > Picture > Brightness slider.
 *  - Text entry: finds the focused text field in any window and sets its text / presses IME Enter.
 *  - Reports whether a text field is focused so the phone can pop up its keyboard.
 */
class TvRemoteAccessibilityService : AccessibilityService() {

    data class TextFieldState(val focused: Boolean, val text: String)

    private var workerThread: HandlerThread? = null
    private var worker: Handler? = null
    private val mainHandler by lazy { Handler(android.os.Looper.getMainLooper()) }
    private var wm: android.view.WindowManager? = null
    private var dimmerView: android.view.View? = null
    private var osdPill: android.widget.LinearLayout? = null
    private var osdProgress: android.widget.ProgressBar? = null
    private var osdLabel: android.widget.TextView? = null
    private var hideOsdRunnable: Runnable? = null

    @Volatile private var workerRunning = false
    @Volatile private var requestGen = 0
    @Volatile private var targetBrightness = NONE        // NONE, READ_ONLY, or 0..100
    @Volatile private var lastRequestMs = 0L
    @Volatile private var readDone = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(android.content.Context.WINDOW_SERVICE) as? android.view.WindowManager
        val t = HandlerThread("tvbridge-pq").also { it.start() }
        workerThread = t
        worker = Handler(t.looper)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.packageName?.toString()?.let { pkg ->
                if (pkg !in IGNORED_FOREGROUND) {
                    currentForegroundPackage = pkg
                }
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        mainHandler.post {
            dimmerView?.let { runCatching { wm?.removeView(it) } }
            osdPill?.let { runCatching { wm?.removeView(it) } }
            dimmerView = null
            osdPill = null
        }
        workerThread?.quitSafely()
        super.onDestroy()
    }

    /**
     * Adjusts TV screen brightness silently (0..100%) using a hardware-composited
     * TYPE_ACCESSIBILITY_OVERLAY dimmer + shows a compact floating Brightness bar for 1.5s
     * (matching the native volume bar, with zero Settings sidebars).
     */
    fun applySilentBrightness(percent: Int) {
        val pct = percent.coerceIn(0, 100)
        lastKnownBrightness = pct
        mainHandler.post {
            val windowMgr = wm ?: return@post
            // 1. Update or attach full-screen non-touchable dimmer overlay (0% = 92% dim, 100% = clear)
            val alpha = ((100 - pct) / 100f * 0.92f).coerceIn(0f, 0.92f)
            if (dimmerView == null) {
                val v = android.view.View(this).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    this.alpha = alpha
                }
                val lp = android.view.WindowManager.LayoutParams(
                    android.view.WindowManager.LayoutParams.MATCH_PARENT,
                    android.view.WindowManager.LayoutParams.MATCH_PARENT,
                    android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    android.graphics.PixelFormat.TRANSLUCENT
                )
                runCatching {
                    windowMgr.addView(v, lp)
                    dimmerView = v
                }
            } else {
                dimmerView?.alpha = alpha
            }

            // 2. Show compact floating Brightness bar (auto-hides after 1.5s)
            showBrightnessOsdPill(windowMgr, pct)
        }
    }

    private fun showBrightnessOsdPill(windowMgr: android.view.WindowManager, pct: Int) {
        if (osdPill == null) {
            val bg = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.argb(230, 26, 28, 32))
                cornerRadius = 48f
                setStroke(2, android.graphics.Color.argb(120, 251, 198, 94))
            }
            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                background = bg
                setPadding(36, 20, 36, 20)
            }
            val title = android.widget.TextView(this).apply {
                text = "Brightness"
                textSize = 15f
                setTextColor(android.graphics.Color.parseColor("#FBC65E"))
                setPadding(0, 0, 24, 0)
            }
            val bar = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = pct
                progressTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FBC65E"))
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#424750"))
            }
            val valTxt = android.widget.TextView(this).apply {
                text = "$pct%"
                textSize = 15f
                setTextColor(android.graphics.Color.parseColor("#E2E2E8"))
                setPadding(24, 0, 0, 0)
            }
            row.addView(title)
            row.addView(bar, android.widget.LinearLayout.LayoutParams(240, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT))
            row.addView(valTxt)

            val lp = android.view.WindowManager.LayoutParams(
                android.view.WindowManager.LayoutParams.WRAP_CONTENT,
                android.view.WindowManager.LayoutParams.WRAP_CONTENT,
                android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                android.graphics.PixelFormat.TRANSLUCENT
            ).apply {
                gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
                y = 96
            }
            runCatching {
                windowMgr.addView(row, lp)
                osdPill = row
                osdProgress = bar
                osdLabel = valTxt
            }
        } else {
            osdProgress?.progress = pct
            osdLabel?.text = "$pct%"
            osdPill?.visibility = android.view.View.VISIBLE
        }

        hideOsdRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { osdPill?.visibility = android.view.View.GONE }
        hideOsdRunnable = r
        mainHandler.postDelayed(r, 1500L)
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    /**
     * Opens Settings -> Remotes & Accessories (Bluetooth) cleanly so Android TV's slice
     * fragment loads without triggering "This action is not supported".
     */
    fun openBluetoothSettingsViaMenu() {
        val intent = Intent().apply {
            setClassName(SETTINGS_PKG, "com.android.tv.settings.MainSettings")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    private fun clickRowMatching(root: AccessibilityNodeInfo, keyword: String): Boolean {
        val node = root.findAccessibilityNodeInfosByViewId("android:id/title")
            .firstOrNull { it.text?.toString()?.contains(keyword, ignoreCase = true) == true } ?: return false
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur.isClickable) return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            cur = cur.parent
            depth++
        }
        return false
    }

    // ------------------------------------------------------------------------------------------
    // Text field support
    // ------------------------------------------------------------------------------------------

    private fun collectRoots(): List<AccessibilityNodeInfo> {
        val roots = ArrayList<AccessibilityNodeInfo>()
        runCatching {
            windows?.forEach { w -> w.root?.let { roots.add(it) } }
        }
        rootInActiveWindow?.let { roots.add(it) }
        return roots
    }

    private fun findFocusedEditable(): AccessibilityNodeInfo? {
        for (root in collectRoots()) {
            if (root.packageName?.toString() == packageName) continue
            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            if (focused != null && focused.isEditable) return focused
        }
        return null
    }

    fun readTextFieldState(): TextFieldState {
        val node = findFocusedEditable() ?: return TextFieldState(false, "")
        val shown = if (node.isShowingHintText) "" else (node.text?.toString() ?: "")
        return TextFieldState(true, shown)
    }

    fun setFocusedText(text: String): Boolean {
        val node = findFocusedEditable() ?: return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (ok) {
            val sel = Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, text.length)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, text.length)
            }
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel)
        }
        return ok
    }

    fun imeEnter(): Boolean {
        val node = findFocusedEditable() ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            node.performAction(AccessibilityAction.ACTION_IME_ENTER.id)
        } else false
    }

    // ------------------------------------------------------------------------------------------
    // Picture brightness (drives Settings > Picture > Brightness slider)
    // ------------------------------------------------------------------------------------------

    /** Sets the TV picture brightness (0..100). Rapid calls coalesce: the latest value wins. */
    fun requestPictureBrightness(percent: Int) {
        targetBrightness = percent.coerceIn(0, 100)
        lastRequestMs = SystemClock.uptimeMillis()
        requestGen++
        ensureWorker()
    }

    /** Opens the Brightness page just long enough to read the real value. Blocks up to timeoutMs. */
    fun readPictureBrightnessBlocking(timeoutMs: Long): Int {
        readDone = false
        if (targetBrightness == NONE) targetBrightness = READ_ONLY
        lastRequestMs = SystemClock.uptimeMillis()
        requestGen++
        ensureWorker()
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (!readDone && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(40)
        }
        return lastKnownBrightness
    }

    @Synchronized
    private fun ensureWorker() {
        if (workerRunning) return
        val h = worker ?: return
        workerRunning = true
        h.post { runSession() }
    }

    private fun runSession() {
        var endGen = requestGen
        try {
            endGen = sessionBody()
        } catch (e: Exception) {
            Log.e(TAG, "Brightness session error: ${e.message}", e)
        }
        closeSettingsPanel()
        readDone = true
        synchronized(this) {
            workerRunning = false
            if (requestGen != endGen) {
                workerRunning = true
                worker?.post { runSession() }
            }
        }
    }

    /** Returns the request generation observed when the session ended. */
    private fun sessionBody(): Int {
        if (!openBrightnessPage()) return requestGen
        var applied = Int.MIN_VALUE
        while (true) {
            val target = targetBrightness
            if (target != NONE && target != applied) {
                val container = settingsRoot()?.let { findBrightnessContainer(it) }
                val seek = container?.let { findDescendant(it) { n -> n.className?.toString()?.endsWith("SeekBar") == true } }
                if (seek != null) {
                    if (target >= 0) setSeekPercent(seek, target)
                    applied = target
                    SystemClock.sleep(80)
                    readIndicatorValue()?.let { lastKnownBrightness = it }
                    readDone = true
                } else if (!openBrightnessPage()) {
                    break
                }
            }
            if (SystemClock.uptimeMillis() - lastRequestMs > IDLE_CLOSE_MS) break
            SystemClock.sleep(35)
        }
        val gen = requestGen
        targetBrightness = NONE
        return gen
    }

    private fun setSeekPercent(seek: AccessibilityNodeInfo, percent: Int) {
        val info = seek.rangeInfo
        val min = info?.min ?: 0f
        val max = info?.max ?: 100f
        val value = min + (max - min) * (percent.coerceIn(0, 100) / 100f)
        val args = Bundle().apply {
            putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value)
        }
        seek.performAction(AccessibilityAction.ACTION_SET_PROGRESS.id, args)
    }

    private fun readIndicatorValue(): Int? {
        val container = settingsRoot()?.let { findBrightnessContainer(it) } ?: return null
        val indicator = findDescendant(container) { n ->
            n.viewIdResourceName?.endsWith(":id/indicator") == true && n.text?.toString()?.toIntOrNull() != null
        }
        return indicator?.text?.toString()?.toIntOrNull()
    }

    private fun settingsRoot(): AccessibilityNodeInfo? {
        for (root in collectRoots()) {
            if (root.packageName?.toString() == SETTINGS_PKG) return root
        }
        return null
    }

    private fun decorTitle(root: AccessibilityNodeInfo): String? {
        return root.findAccessibilityNodeInfosByViewId("$SETTINGS_PKG:id/decor_title")
            .firstOrNull()?.text?.toString()
    }

    private fun isBrightnessPageVisible(): Boolean {
        val root = settingsRoot() ?: return false
        return decorTitle(root) == "Brightness" && findBrightnessContainer(root) != null
    }

    /** Finds the list row that holds the "Brightness" title together with its SeekBar. */
    private fun findBrightnessContainer(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val titles = root.findAccessibilityNodeInfosByViewId("android:id/title")
            .filter { it.text?.toString() == "Brightness" }
        for (title in titles) {
            var parent: AccessibilityNodeInfo? = title.parent
            var depth = 0
            while (parent != null && depth < 4) {
                val seek = findDescendant(parent) { n -> n.className?.toString()?.endsWith("SeekBar") == true }
                if (seek != null) return parent
                parent = parent.parent
                depth++
            }
        }
        return null
    }

    private fun findDescendant(
        node: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (predicate(node)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findDescendant(child, predicate)?.let { return it }
        }
        return null
    }

    private fun clickRowTitled(root: AccessibilityNodeInfo, title: String): Boolean {
        val node = root.findAccessibilityNodeInfosByViewId("android:id/title")
            .firstOrNull { it.text?.toString() == title } ?: return false
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur.isClickable) return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            cur = cur.parent
            depth++
        }
        return false
    }

    private fun openBrightnessPage(): Boolean {
        if (isBrightnessPageVisible()) return true
        if (settingsRoot() == null) {
            val intent = Intent().apply {
                setClassName(SETTINGS_PKG, "com.android.tv.settings.picture.ui.PictureActivity")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { startActivity(intent) }
        }
        val deadline = SystemClock.uptimeMillis() + 5000L
        while (SystemClock.uptimeMillis() < deadline) {
            val root = settingsRoot()
            if (root != null) {
                when (decorTitle(root)) {
                    "Brightness" -> if (isBrightnessPageVisible()) return true
                    "Picture" -> {
                        clickRowTitled(root, "Brightness")
                        SystemClock.sleep(350)
                        continue
                    }
                }
            }
            SystemClock.sleep(120)
        }
        return false
    }

    private fun closeSettingsPanel() {
        repeat(4) {
            if (settingsRoot() == null) return
            performGlobalAction(GLOBAL_ACTION_BACK)
            SystemClock.sleep(260)
        }
    }

    companion object {
        private const val TAG = "TvRemoteA11y"
        private const val SETTINGS_PKG = "com.android.tv.settings"
        private const val NONE = -3
        private const val READ_ONLY = -2
        private const val IDLE_CLOSE_MS = 1600L

        private val IGNORED_FOREGROUND = setOf(
            "com.streamcontrol.tvbridge",
            "com.android.systemui",
            SETTINGS_PKG
        )

        @Volatile
        var instance: TvRemoteAccessibilityService? = null

        @Volatile
        var currentForegroundPackage: String = "com.google.android.apps.tv.launcherx"

        /** Last silent brightness value applied on the TV (starts at 100% un-dimmed). */
        @Volatile
        var lastKnownBrightness: Int = 100
    }
}
