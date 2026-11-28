package com.streamcontrol.tvremote

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.streamcontrol.tvremote.control.LiveTvState
import com.streamcontrol.tvremote.control.TvAppEntry
import com.streamcontrol.tvremote.control.TvControlManager
import com.streamcontrol.tvremote.control.TvControlManager.NavAction
import com.streamcontrol.tvremote.ui.ExtraControlsOverlay
import com.streamcontrol.tvremote.ui.LocalRemoteColors
import com.streamcontrol.tvremote.ui.NumberPadDialog
import com.streamcontrol.tvremote.ui.RemoteIcons
import com.streamcontrol.tvremote.ui.StreamControlTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Log.i("StreamControl", "StreamControl Live TV Engine initialized (v${BuildConfig.VERSION_NAME})")
        setContent {
            var isDarkTheme by remember { mutableStateOf(true) }
            StreamControlTheme(darkTheme = isDarkTheme) {
                TvRemoteApp(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme }
                )
            }
        }
    }
}

@Composable
fun TvRemoteApp(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val c = LocalRemoteColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val controller = remember { TvControlManager(context) }

    fun hapticTick() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    val btPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.all { it }) {
            controller.initBluetooth()
            controller.pairBluetooth()
        }
    }

    fun requestAndInitBluetooth(autoPair: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val needed = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_SCAN
            )
            val allGranted = needed.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
            if (allGranted) {
                controller.initBluetooth()
                if (autoPair) controller.pairBluetooth()
            } else if (autoPair) {
                btPermLauncher.launch(needed)
            }
        } else {
            controller.initBluetooth()
            if (autoPair) controller.pairBluetooth()
        }
    }

    var tvState by remember { mutableStateOf(LiveTvState(hasIrBlaster = controller.irWol.hasIrEmitter)) }
    var navMode by remember { mutableStateOf("touchpad") }
    var volume by remember { mutableIntStateOf(13) }
    var isMuted by remember { mutableStateOf(false) }
    val settingsPrefs = remember { context.getSharedPreferences("remote_settings", Context.MODE_PRIVATE) }
    var safeVolumeLimit by remember { mutableIntStateOf(settingsPrefs.getInt("safe_volume_limit", 20)) }
    var isVolumeLocked by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var brightness by remember { mutableIntStateOf(50) }
    var brightnessSyncedOnce by remember { mutableStateOf(false) }
    var lastVolTouchMs by remember { mutableLongStateOf(0L) }
    var lastBrightTouchMs by remember { mutableLongStateOf(0L) }
    var volSyncJob by remember { mutableStateOf<Job?>(null) }
    var brightSyncJob by remember { mutableStateOf<Job?>(null) }

    var showExtraOverlay by remember { mutableStateOf(false) }
    var showDeviceHub by remember { mutableStateOf(false) }
    var showInputMenu by remember { mutableStateOf(false) }
    var showKeyboardDialog by remember { mutableStateOf(false) }
    var wasTextFocused by remember { mutableStateOf(false) }
    var keyboardText by remember { mutableStateOf("") }

    LaunchedEffect(tvState.textFocused, tvState.textValue) {
        if (tvState.textFocused && !wasTextFocused) {
            keyboardText = tvState.textValue
            showKeyboardDialog = true
        } else if (!tvState.textFocused && wasTextFocused) {
            showKeyboardDialog = false
        }
        wasTextFocused = tvState.textFocused
    }
    var showNumberPad by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var installedTvApps by remember { mutableStateOf<List<TvAppEntry>>(emptyList()) }

    var isPlaying by remember { mutableStateOf(true) }
    var captionsEnabled by remember { mutableStateOf(false) }

    val prefs = remember { context.getSharedPreferences("pinned_tv_apps", Context.MODE_PRIVATE) }
    val pinnedApps = remember {
        mutableStateListOf<TvAppEntry>().apply {
            prefs.getStringSet("entries", emptySet())?.forEach { raw ->
                val parts = raw.split("|", limit = 2)
                if (parts.size == 2) add(TvAppEntry(parts[0], parts[1]))
            }
        }
    }
    fun savePinnedApps() {
        val set = pinnedApps.map { "${it.label}|${it.packageName}" }.toSet()
        prefs.edit().putStringSet("entries", set).apply()
    }

    var lastCommand by remember { mutableStateOf<String?>(null) }
    var commandTick by remember { mutableIntStateOf(0) }

    fun emitFeedback(msg: String) {
        hapticTick()
        lastCommand = msg
        commandTick++
        Log.i("StreamControl", msg)
    }

    LaunchedEffect(commandTick) {
        if (lastCommand != null) {
            delay(1800)
            lastCommand = null
        }
    }

    LaunchedEffect(Unit) {
        requestAndInitBluetooth(autoPair = false)
        launch { controller.connectLanAdb() }
        while (isActive) {
            val st = controller.pollStatus()
            tvState = st
            if (st.reachable) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastVolTouchMs > 1300L) {
                    volume = st.volume
                    isMuted = st.muted
                }
                if (now - lastBrightTouchMs > 1300L && st.brightness >= 0) {
                    brightness = st.brightness
                }
            }
            delay(1600)
        }
    }

    BackHandler(enabled = showSettingsSheet || showExtraOverlay || showDeviceHub || showKeyboardDialog || showNumberPad || showAppPicker) {
        when {
            showSettingsSheet -> showSettingsSheet = false
            showAppPicker -> showAppPicker = false
            showNumberPad -> showNumberPad = false
            showExtraOverlay -> showExtraOverlay = false
            showDeviceHub -> showDeviceHub = false
            showKeyboardDialog -> showKeyboardDialog = false
        }
    }

    fun dispatchNav(action: NavAction) {
        hapticTick()
        scope.launch {
            val res = controller.sendNavigation(action, tvState.reachable)
            lastCommand = res
            commandTick++
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Sticky Top Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            hapticTick()
                            showDeviceHub = true
                        },
                        shape = CircleShape,
                        color = c.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (tvState.screenOn) c.primary.copy(alpha = 0.55f) else c.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            tvState.screenOn -> Color(0xFF34D399) // Awake (Green)
                                            tvState.reachable -> c.tertiary       // Standby (Amber)
                                            else -> c.error                       // Deep Off / Unreachable
                                        }
                                    )
                            )
                            Text(
                                text = tvState.tvName,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = tvState.activeTransportBadge,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = if (tvState.screenOn) c.primary else c.tertiary
                            )
                            Icon(
                                imageVector = RemoteIcons.ExpandMore,
                                contentDescription = null,
                                tint = c.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoundTopIconButton(
                            icon = RemoteIcons.Keyboard,
                            contentDesc = "Open keyboard",
                            containerColor = c.surfaceContainerHigh,
                            contentColor = c.onSurface,
                            bordered = true,
                            onClick = {
                                hapticTick()
                                showKeyboardDialog = true
                            }
                        )
                        RoundTopIconButton(
                            icon = RemoteIcons.Settings,
                            contentDesc = "Remote Settings",
                            containerColor = if (showSettingsSheet) c.primary else c.surfaceContainerHigh,
                            contentColor = if (showSettingsSheet) c.onPrimary else c.onSurface,
                            bordered = !showSettingsSheet,
                            onClick = {
                                hapticTick()
                                showSettingsSheet = !showSettingsSheet
                            }
                        )
                        // Power Button: Green-Ready/Amber when TV is in Standby (wakes TV!), Red when TV screen is ON (puts TV to sleep!)
                        RoundTopIconButton(
                            icon = RemoteIcons.Power,
                            contentDesc = if (tvState.screenOn) "Put TV to Standby" else "Wake TV ON",
                            containerColor = if (tvState.screenOn) c.errorContainer else Color(0xFF065F46),
                            contentColor = if (tvState.screenOn) c.onErrorContainer else Color(0xFFA7F3D0),
                            bordered = !tvState.screenOn,
                            onClick = {
                                hapticTick()
                                scope.launch {
                                    val msg = controller.togglePower(tvState)
                                    lastCommand = msg
                                    commandTick++
                                    delay(550)
                                    tvState = controller.pollStatus()
                                }
                            }
                        )
                        Box {
                            RoundTopIconButton(
                                icon = RemoteIcons.MoreVert,
                                contentDesc = "More options",
                                containerColor = c.surfaceContainerHigh,
                                contentColor = c.onSurface,
                                bordered = true,
                                onClick = {
                                    hapticTick()
                                    showMoreMenu = true
                                }
                            )
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = c.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Pairing & Connection Hub", color = c.primary) },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeviceHub = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Switch to PC (HDMI 3)", color = c.onSurface) },
                                    onClick = {
                                        showMoreMenu = false
                                        scope.launch {
                                            val lbl = controller.switchInput("HW4", tvState.reachable)
                                            emitFeedback("Input -> $lbl")
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isDarkTheme) "Light Theme" else "Dark Theme", color = c.onSurface) },
                                    onClick = {
                                        showMoreMenu = false
                                        onToggleTheme()
                                    }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = c.outlineVariant)
            }

            // Main Remote Surface — Touchpad expands via weight(1f), compact 8dp gaps between lower controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Segmented Switch: D-Pad vs Touchpad
                Row(
                    modifier = Modifier
                        .width(296.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer)
                        .border(BorderStroke(1.dp, c.outlineVariant), CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeTabButton(
                        selected = navMode == "dpad",
                        icon = RemoteIcons.Gamepad,
                        label = "D-Pad",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticTick()
                            navMode = "dpad"
                        }
                    )
                    ModeTabButton(
                        selected = navMode == "touchpad",
                        icon = RemoteIcons.TouchApp,
                        label = "Touchpad",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            hapticTick()
                            navMode = "touchpad"
                        }
                    )
                }

                // Expanded Navigation Zone — fills all available vertical height!
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (navMode == "dpad") {
                        SculptedCircularDpad(
                            onUp = { dispatchNav(NavAction.UP) },
                            onDown = { dispatchNav(NavAction.DOWN) },
                            onLeft = { dispatchNav(NavAction.LEFT) },
                            onRight = { dispatchNav(NavAction.RIGHT) },
                            onOk = { dispatchNav(NavAction.OK) }
                        )
                    } else {
                        InteractiveTouchpadPanel(
                            onSwipe = { dir ->
                                when (dir) {
                                    "Up" -> dispatchNav(NavAction.UP)
                                    "Down" -> dispatchNav(NavAction.DOWN)
                                    "Left" -> dispatchNav(NavAction.LEFT)
                                    "Right" -> dispatchNav(NavAction.RIGHT)
                                }
                            },
                            onTapSelect = { dispatchNav(NavAction.OK) }
                        )
                    }
                }

                // Core Navigation + Google Assistant + Extra (compact 48dp height, 8dp spacing)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { dispatchNav(NavAction.BACK) },
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, c.outlineVariant),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(RemoteIcons.ArrowBack, contentDescription = "Back", tint = c.onSurface, modifier = Modifier.size(21.dp))
                        }
                    }

                    Surface(
                        onClick = { dispatchNav(NavAction.HOME) },
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, c.outlineVariant),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(RemoteIcons.Home, contentDescription = "Home", tint = c.onSurface, modifier = Modifier.size(21.dp))
                        }
                    }

                    Surface(
                        onClick = { dispatchNav(NavAction.ASSIST) },
                        shape = CircleShape,
                        color = c.primary,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(RemoteIcons.Mic, contentDescription = "Google Assistant", tint = c.onPrimary, modifier = Modifier.size(21.dp))
                        }
                    }

                    Surface(
                        onClick = {
                            hapticTick()
                            showExtraOverlay = true
                        },
                        shape = CircleShape,
                        color = c.secondaryContainer,
                        border = BorderStroke(1.dp, c.outlineVariant),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(RemoteIcons.Widgets, contentDescription = null, tint = c.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Text("Extra", style = MaterialTheme.typography.labelMedium, color = c.onSecondaryContainer)
                        }
                    }
                }

                // Volume & Brightness 2-Way Synced Vertical Scroll Wheels (matched 186dp height)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val maxVolAllowed = if (isVolumeLocked) safeVolumeLimit else 100
                    ScrollWheelCard(
                        title = "Volume",
                        icon = if (isMuted || volume == 0) RemoteIcons.VolumeOff else RemoteIcons.VolumeUp,
                        accentColor = c.primary,
                        value = if (isMuted) 0 else volume,
                        maxAllowed = maxVolAllowed,
                        isLocked = isVolumeLocked,
                        onToggleLock = {
                            hapticTick()
                            isVolumeLocked = !isVolumeLocked
                        },
                        modifier = Modifier.weight(1f).height(186.dp),
                        onStepButton = { up ->
                            lastVolTouchMs = SystemClock.elapsedRealtime()
                            val cap = if (isVolumeLocked) safeVolumeLimit else 100
                            val next = (volume + if (up) 2 else -2).coerceIn(0, cap)
                            volume = next
                            if (isMuted && up) isMuted = false
                            hapticTick()
                            scope.launch {
                                if (tvState.reachable) controller.setVolume(next, true)
                                else controller.stepVolumeIrOrBt(up, false)
                            }
                        },
                        onValueChange = { nextRaw ->
                            lastVolTouchMs = SystemClock.elapsedRealtime()
                            val cap = if (isVolumeLocked) safeVolumeLimit else 100
                            val next = nextRaw.coerceIn(0, cap)
                            if (isMuted && next > 0) isMuted = false
                            if (next != volume) {
                                if (next % 4 == 0) hapticTick()
                                volume = next
                                volSyncJob?.cancel()
                                volSyncJob = scope.launch {
                                    delay(65)
                                    if (tvState.reachable) controller.setVolume(next, true)
                                    else controller.stepVolumeIrOrBt(next > volume, false)
                                }
                            }
                        }
                    )

                    ScrollWheelCard(
                        title = "Bright",
                        icon = RemoteIcons.Brightness6,
                        accentColor = c.tertiary,
                        value = brightness,
                        maxAllowed = 100,
                        isLocked = null,
                        onToggleLock = null,
                        modifier = Modifier.weight(1f).height(186.dp),
                        onStepButton = { up ->
                            lastBrightTouchMs = SystemClock.elapsedRealtime()
                            val next = (brightness + if (up) 10 else -10).coerceIn(0, 100)
                            brightness = next
                            hapticTick()
                            scope.launch { controller.setBrightness(next, tvState.reachable) }
                        },
                        onValueChange = { nextRaw ->
                            lastBrightTouchMs = SystemClock.elapsedRealtime()
                            val next = nextRaw.coerceIn(0, 100)
                            if (next != brightness) {
                                if (next % 5 == 0) hapticTick()
                                brightness = next
                                brightSyncJob?.cancel()
                                brightSyncJob = scope.launch {
                                    delay(55)
                                    controller.setBrightness(next, tvState.reachable)
                                }
                            }
                        }
                    )
                }

                // Quick Utility Row: Mute & Direct Input Selector (compact 44dp height)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            lastVolTouchMs = SystemClock.elapsedRealtime()
                            hapticTick()
                            scope.launch {
                                val newMuted = controller.toggleMute(tvState.reachable)
                                isMuted = if (tvState.reachable) newMuted else !isMuted
                                lastCommand = if (isMuted) "Muted Audio" else "Unmuted ($volume%)"
                                commandTick++
                            }
                        },
                        shape = CircleShape,
                        color = if (isMuted) c.errorContainer else c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, c.outlineVariant),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = RemoteIcons.VolumeOff,
                                contentDescription = "Mute audio",
                                tint = if (isMuted) c.onErrorContainer else c.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isMuted) "Muted" else "Mute",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isMuted) c.onErrorContainer else c.onSurface
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = {
                                hapticTick()
                                if (tvState.reachable) {
                                    showInputMenu = true
                                } else {
                                    scope.launch {
                                        val lbl = controller.switchInput("HW4", false)
                                        emitFeedback(lbl)
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                            border = BorderStroke(1.dp, c.outlineVariant),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(RemoteIcons.Input, contentDescription = "Switch TV input", tint = c.primary, modifier = Modifier.size(18.dp))
                                Text(tvState.activeInput, style = MaterialTheme.typography.labelLarge, color = c.onSurface, maxLines = 1)
                            }
                        }

                        DropdownMenu(
                            expanded = showInputMenu,
                            onDismissRequest = { showInputMenu = false },
                            containerColor = c.surfaceContainerHigh
                        ) {
                            val options = listOf(
                                "HDMI 3 (This PC)" to "HW4",
                                "Google TV Home" to "HOME",
                                "HDMI 1" to "HW2",
                                "HDMI 2" to "HW3",
                                "Live TV Tuner" to "TUNER"
                            )
                            options.forEach { (title, code) ->
                                DropdownMenuItem(
                                    text = { Text(title, color = if (code == "HW4") c.primary else c.onSurface) },
                                    onClick = {
                                        showInputMenu = false
                                        scope.launch {
                                            val switched = controller.switchInput(code, tvState.reachable)
                                            emitFeedback("Input -> $switched")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action toast disabled per user preference for a clean UI

        // Top Settings Sheet (slides down from top bar)
        AnimatedVisibility(
            visible = showSettingsSheet,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it }
        ) {
            TopSettingsSheet(
                safeVolumeLimit = safeVolumeLimit,
                isVolumeLocked = isVolumeLocked,
                isDarkTheme = isDarkTheme,
                tvName = tvState.tvName,
                tvIp = controller.currentTv.ip,
                onSafeLimitChange = { newLimit ->
                    safeVolumeLimit = newLimit
                    settingsPrefs.edit().putInt("safe_volume_limit", newLimit).apply()
                    if (isVolumeLocked && volume > newLimit && tvState.reachable) {
                        volume = newLimit
                        scope.launch { controller.setVolume(newLimit, true) }
                    }
                },
                onToggleVolumeLock = { isVolumeLocked = !isVolumeLocked },
                onToggleTheme = onToggleTheme,
                onOpenPairingHub = {
                    showSettingsSheet = false
                    showDeviceHub = true
                },
                onSwitchPcHdmi3 = {
                    showSettingsSheet = false
                    scope.launch { controller.switchInput("HW4", tvState.reachable) }
                },
                onDismiss = { showSettingsSheet = false }
            )
        }

        // Extra Controls Sheet
        AnimatedVisibility(
            visible = showExtraOverlay,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 }
        ) {
            val sleepLabel = if (tvState.sleepMinutes > 0) "${tvState.sleepMinutes}m" else "Off"
            ExtraControlsOverlay(
                isPlaying = isPlaying,
                captionsEnabled = captionsEnabled,
                sleepTimerLabel = sleepLabel,
                pictureModeLabel = "Open TV Picture OSD",
                audioOutputLabel = tvState.audioRoute,
                isCasting = false,
                pinnedApps = pinnedApps,
                onTogglePlayPause = {
                    isPlaying = !isPlaying
                    dispatchNav(NavAction.PLAY_PAUSE)
                },
                onRewind = { dispatchNav(NavAction.REWIND) },
                onFastForward = { dispatchNav(NavAction.FAST_FORWARD) },
                onToggleCaptions = {
                    captionsEnabled = !captionsEnabled
                    dispatchNav(NavAction.SUBTITLES)
                },
                onChannelDown = { dispatchNav(NavAction.CH_DOWN) },
                onChannelUp = { dispatchNav(NavAction.CH_UP) },
                onLaunchPackage = { pkg, label ->
                    showExtraOverlay = false
                    hapticTick()
                    scope.launch {
                        val msg = controller.launchApp(pkg, label, tvState)
                        lastCommand = msg
                        commandTick++
                    }
                },
                onSwitchPcHdmi3 = {
                    showExtraOverlay = false
                    hapticTick()
                    scope.launch {
                        val lbl = controller.switchInput("HW4", tvState.reachable)
                        lastCommand = "Switched to $lbl"
                        commandTick++
                    }
                },
                onCycleSleepTimer = {
                    val cycle = listOf(0, 15, 30, 60, 90)
                    val cur = tvState.sleepMinutes
                    val next = cycle.firstOrNull { it > cur } ?: 0
                    hapticTick()
                    scope.launch {
                        controller.setSleepTimer(next)
                        tvState = tvState.copy(sleepMinutes = next)
                        lastCommand = if (next == 0) "Sleep Timer: Off" else "Sleep Timer: ${next}m"
                        commandTick++
                    }
                },
                onOpenPictureSettings = {
                    showExtraOverlay = false
                    hapticTick()
                    scope.launch {
                        controller.openTvSettingsPanel("picture_settings")
                        lastCommand = "Opened Toshiba Picture Settings"
                        commandTick++
                    }
                },
                onOpenSoundSettings = {
                    showExtraOverlay = false
                    hapticTick()
                    scope.launch {
                        controller.openTvSettingsPanel("sound_settings")
                    }
                },
                onOpenTvSettings = {
                    showExtraOverlay = false
                    hapticTick()
                    scope.launch { controller.openTvSettingsPanel("tv_settings") }
                },
                onOpenWifiSettings = {
                    showExtraOverlay = false
                    hapticTick()
                    scope.launch { controller.openTvSettingsPanel("wifi_settings") }
                },
                onOpenNumberPad = {
                    hapticTick()
                    showNumberPad = true
                },
                onOpenScreenCast = {
                    showExtraOverlay = false
                    hapticTick()
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                onOpenAddShortcutPicker = {
                    hapticTick()
                    scope.launch {
                        installedTvApps = controller.fetchInstalledTvApps()
                        showAppPicker = true
                    }
                },
                onRemovePinnedApp = { pkg ->
                    pinnedApps.removeAll { it.packageName == pkg }
                    savePinnedApps()
                },
                onDismiss = { showExtraOverlay = false }
            )
        }

        if (showAppPicker) {
            InstalledTvAppsPickerModal(
                apps = installedTvApps,
                onPick = { entry ->
                    if (pinnedApps.none { it.packageName == entry.packageName }) {
                        pinnedApps.add(entry)
                        savePinnedApps()
                    }
                    showAppPicker = false
                    emitFeedback("Pinned ${entry.label}")
                },
                onDismiss = { showAppPicker = false }
            )
        }

        if (showNumberPad) {
            NumberPadDialog(
                onSendChannel = { ch ->
                    showExtraOverlay = false
                    hapticTick()
                    scope.launch {
                        controller.sendChannelDigits(ch, tvState.reachable)
                        lastCommand = "Channel $ch"
                        commandTick++
                    }
                },
                onDismiss = { showNumberPad = false }
            )
        }

        if (showDeviceHub) {
            PairingAndConnectionHubModal(
                controller = controller,
                tvState = tvState,
                onPairBluetooth = {
                    requestAndInitBluetooth(autoPair = true)
                    emitFeedback("Pairing Bluetooth HID Remote...")
                },
                onConnectLanKeys = {
                    scope.launch {
                        emitFeedback("Connecting LAN Key Bridge (click Allow on TV if prompted)...")
                        val ok = controller.connectLanAdb()
                        emitFeedback(if (ok) "LAN Key Bridge Authorized!" else "Check TV screen to Allow debugging")
                    }
                },
                onTestIr = {
                    scope.launch {
                        val ok = controller.irWol.transmitIrCommand(
                            com.streamcontrol.tvremote.control.IrAndWolController.IrCommand.POWER
                        )
                        emitFeedback(if (ok) "IR Blaster Fired Factory Power Code!" else "No IR hardware detected")
                    }
                },
                onDismiss = { showDeviceHub = false },
                onFeedback = { emitFeedback(it) }
            )
        }

        if (showKeyboardDialog) {
            RemoteKeyboardDialog(
                tvName = tvState.tvName,
                text = keyboardText,
                onTextChange = { next ->
                    val prev = keyboardText
                    keyboardText = next
                    scope.launch {
                        controller.syncTypedText(next, prev, tvState.reachable)
                    }
                },
                onSubmit = {
                    showKeyboardDialog = false
                    scope.launch {
                        val res = controller.sendEnter(tvState.reachable)
                        emitFeedback(res)
                    }
                },
                onDismiss = { showKeyboardDialog = false }
            )
        }
    }
}

@Composable
private fun PairingAndConnectionHubModal(
    controller: TvControlManager,
    tvState: LiveTvState,
    onPairBluetooth: () -> Unit,
    onConnectLanKeys: () -> Unit,
    onTestIr: () -> Unit,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val c = LocalRemoteColors.current
    val scope = rememberCoroutineScope()
    var ipText by remember { mutableStateOf(controller.currentTv.ip) }
    var pinVisible by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surfaceContainerLowest.copy(alpha = 0.85f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.surfaceContainerLow,
            border = BorderStroke(1.dp, c.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_wall),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, c.surfaceContainerLow)))
                    )
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                        )
                        Column {
                            Text(tvState.tvName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text("Toshiba M550NP • ${controller.currentTv.ip}", style = MaterialTheme.typography.labelMedium, color = c.primary)
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (tvState.reachable) c.primary else c.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("1. LAN 2-Way Sync", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                                    Text(
                                        when {
                                            tvState.screenOn -> "Awake (${tvState.activeInput} • Vol ${tvState.volume}%)"
                                            tvState.reachable -> "Standby (Ready to Wake on LAN)"
                                            else -> "Deep Sleep / Offline"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (tvState.screenOn) Color(0xFF34D399) else c.tertiary
                                    )
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            controller.updateTvIp(ipText)
                                            val shown = controller.startTvPinPairing()
                                            if (shown) {
                                                pinVisible = true
                                                onFeedback("6-digit PIN displayed on TV!")
                                            } else {
                                                onFeedback("TV not reachable at $ipText")
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
                                ) {
                                    Text(if (tvState.paired) "Re-Pair PIN" else "Show TV PIN")
                                }
                            }

                            if (pinVisible) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = pinInput,
                                        onValueChange = { if (it.length <= 6) pinInput = it },
                                        placeholder = { Text("6-digit TV PIN") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val ok = controller.confirmTvPinPairing(pinInput)
                                                if (ok) {
                                                    pinVisible = false
                                                    onFeedback("Paired with Bedroom TV!")
                                                } else {
                                                    onFeedback("Incorrect PIN")
                                                }
                                            }
                                        }
                                    ) {
                                        Text("Verify")
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onPairBluetooth,
                        shape = RoundedCornerShape(16.dp),
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (tvState.btConnected) c.primary else c.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("2. Bluetooth HID Remote", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                                Text(
                                    if (tvState.btConnected) "Connected to Bedroom TV (50:BA:02:D3:0A:6F)" else "Tap to connect Bluetooth HID to Bedroom TV",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (tvState.btConnected) "ACTIVE" else "PAIR BT",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = c.primary
                            )
                        }
                    }

                    Surface(
                        onClick = onConnectLanKeys,
                        shape = RoundedCornerShape(16.dp),
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (tvState.adbConnected) c.primary else c.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("3. LAN Universal D-Pad Bridge", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                                Text(
                                    if (tvState.adbConnected) "Authorized & Low-Latency Stream Ready" else "Tap once & click Allow on TV screen",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (tvState.adbConnected) "READY" else "AUTHORIZE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = c.primary
                            )
                        }
                    }

                    Surface(
                        onClick = onTestIr,
                        shape = RoundedCornerShape(16.dp),
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, c.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("4. IR Blaster + Wake-on-LAN", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                                Text(
                                    if (tvState.hasIrBlaster) "Factory Toshiba IR Loaded • Tap to fire IR Power"
                                    else "Ethernet WoL Ready (${controller.currentTv.ethernetMac})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.tertiary
                                )
                            }
                            Text(
                                text = "FIRE IR",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = c.tertiary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ipText,
                        onValueChange = {
                            ipText = it
                            controller.updateTvIp(it)
                        },
                        label = { Text("TV IP Address (Ethernet / Wi-Fi)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = c.surfaceContainerHighest, contentColor = c.onSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledTvAppsPickerModal(
    apps: List<TvAppEntry>,
    onPick: (TvAppEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalRemoteColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surfaceContainerLowest.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.surfaceContainerLow,
            border = BorderStroke(1.dp, c.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .heightIn(max = 460.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin Installed TV App", style = MaterialTheme.typography.titleLarge, color = c.onSurface)
                    Surface(onClick = onDismiss, shape = CircleShape, color = c.surfaceContainerHigh, modifier = Modifier.size(32.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(RemoteIcons.Close, contentDescription = "Close", tint = c.onSurface, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (apps.isEmpty()) {
                        Text("Turn Bedroom TV ON to load installed apps.", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                    } else {
                        apps.forEach { app ->
                            Surface(
                                onClick = { onPick(app) },
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceContainerHigh,
                                border = BorderStroke(1.dp, c.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(app.label, style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                                    Text(app.packageName, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = c.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundTopIconButton(
    icon: ImageVector,
    contentDesc: String,
    containerColor: Color,
    contentColor: Color,
    bordered: Boolean,
    onClick: () -> Unit
) {
    val c = LocalRemoteColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        border = if (bordered) BorderStroke(1.dp, c.outlineVariant) else null,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDesc, tint = contentColor, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ModeTabButton(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = LocalRemoteColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) c.primary else Color.Transparent,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) c.onPrimary else c.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) c.onPrimary else c.onSurfaceVariant)
        }
    }
}

/**
 * Enlarged 312dp Sculpted Circular D-Pad with 84dp directional hit targets and 104dp center OK button.
 */
@Composable
private fun SculptedCircularDpad(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit
) {
    val c = LocalRemoteColors.current
    Box(
        modifier = Modifier
            .size(312.dp)
            .clip(CircleShape)
            .background(c.surfaceContainer)
            .border(BorderStroke(1.5.dp, c.outlineVariant), CircleShape)
            .padding(10.dp)
    ) {
        DpadArrowButton(RemoteIcons.ChevronUp, "Navigate up", Modifier.align(Alignment.TopCenter), onUp)
        DpadArrowButton(RemoteIcons.ChevronDown, "Navigate down", Modifier.align(Alignment.BottomCenter), onDown)
        DpadArrowButton(RemoteIcons.ChevronLeft, "Navigate left", Modifier.align(Alignment.CenterStart), onLeft)
        DpadArrowButton(RemoteIcons.ChevronRight, "Navigate right", Modifier.align(Alignment.CenterEnd), onRight)
        Surface(
            onClick = onOk,
            shape = CircleShape,
            color = c.surfaceContainerHighest,
            border = BorderStroke(1.5.dp, c.outlineVariant),
            modifier = Modifier
                .size(104.dp)
                .align(Alignment.Center)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("OK", style = MaterialTheme.typography.titleLarge, color = c.onSurface)
            }
        }
    }
}

@Composable
private fun DpadArrowButton(
    icon: ImageVector,
    contentDesc: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = LocalRemoteColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = modifier.size(84.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDesc, tint = c.onSurface, modifier = Modifier.size(38.dp))
        }
    }
}

/**
 * Sleek cyber-glass Touchpad Panel with subtle dot matrix, corner reticles, and radial tracking puck.
 */
@Composable
private fun InteractiveTouchpadPanel(
    onSwipe: (String) -> Unit,
    onTapSelect: () -> Unit
) {
    val c = LocalRemoteColors.current
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val animX by animateFloatAsState(dragX, spring(stiffness = Spring.StiffnessMediumLow), label = "puckX")
    val animY by animateFloatAsState(dragY, spring(stiffness = Spring.StiffnessMediumLow), label = "puckY")

    val primaryColor = c.primary
    val gridDotColor = c.outlineVariant.copy(alpha = 0.32f)
    val reticleColor = c.primary.copy(alpha = 0.55f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(c.surfaceContainerHigh, c.surfaceContainerLowest)
                )
            )
            .border(
                BorderStroke(1.5.dp, if (isDragging) c.primary.copy(alpha = 0.7f) else c.outlineVariant),
                RoundedCornerShape(28.dp)
            )
            .pointerInput(Unit) { detectTapGestures(onTap = { onTapSelect() }) }
            .pointerInput(Unit) {
                var totalDx = 0f
                var totalDy = 0f
                detectDragGestures(
                    onDragStart = { totalDx = 0f; totalDy = 0f; isDragging = true },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDx += dragAmount.x
                        totalDy += dragAmount.y
                        dragX = (totalDx * 0.38f).coerceIn(-120f, 120f)
                        dragY = (totalDy * 0.38f).coerceIn(-135f, 135f)
                    },
                    onDragEnd = {
                        isDragging = false
                        if (abs(totalDx) > 28f || abs(totalDy) > 28f) {
                            val dir = if (abs(totalDx) > abs(totalDy)) {
                                if (totalDx > 0) "Right" else "Left"
                            } else {
                                if (totalDy > 0) "Down" else "Up"
                            }
                            onSwipe(dir)
                        }
                        dragX = 0f; dragY = 0f
                    },
                    onDragCancel = { isDragging = false; dragX = 0f; dragY = 0f }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Subtle precision dot-matrix & corner brackets
        Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
            val cols = 9
            val rows = 9
            val stepX = size.width / (cols - 1)
            val stepY = size.height / (rows - 1)
            for (r in 0 until rows) {
                for (col in 0 until cols) {
                    drawCircle(
                        color = gridDotColor,
                        radius = 1.6.dp.toPx(),
                        center = Offset(col * stepX, r * stepY)
                    )
                }
            }
            // Corner L-reticles
            val len = 14.dp.toPx()
            val stroke = 2.dp.toPx()
            // Top-left
            drawLine(reticleColor, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
            // Top-right
            drawLine(reticleColor, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(size.width, 0f), Offset(size.width, len), stroke, StrokeCap.Round)
            // Bottom-left
            drawLine(reticleColor, Offset(0f, size.height), Offset(len, size.height), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(0f, size.height), Offset(0f, size.height - len), stroke, StrokeCap.Round)
            // Bottom-right
            drawLine(reticleColor, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke, StrokeCap.Round)

            // Subtle ring around center
            drawCircle(
                color = primaryColor.copy(alpha = 0.14f),
                radius = 52.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(animX.roundToInt(), animY.roundToInt()) }
                .size(68.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(c.primary.copy(alpha = 0.35f), c.surfaceContainerHighest)
                    )
                )
                .border(BorderStroke(1.5.dp, c.primary.copy(alpha = 0.65f)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(c.primary)
            )
        }
    }
}

@Composable
private fun ScrollWheelCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    value: Int,
    maxAllowed: Int = 100,
    isLocked: Boolean? = null,
    onToggleLock: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onStepButton: (Boolean) -> Unit,
    onValueChange: (Int) -> Unit
) {
    val c = LocalRemoteColors.current
    var floatAccumulator by remember(value) { mutableFloatStateOf(value.toFloat()) }
    var wheelAngle by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val animatedFill by animateFloatAsState((value.coerceIn(0, 100)) / 100f, label = "barFill")

    // Entire card body responds to vertical drag so touches never miss!
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(c.surfaceContainer)
            .border(
                BorderStroke(1.2.dp, if (isDragging) accentColor.copy(alpha = 0.7f) else c.outlineVariant),
                RoundedCornerShape(22.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount.y * 0.42f
                        floatAccumulator = (floatAccumulator + delta).coerceIn(0f, maxAllowed.toFloat())
                        wheelAngle += dragAmount.y * 0.045f
                        onValueChange(floatAccumulator.roundToInt())
                    }
                )
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = c.onSurface)
                if (isLocked != null && onToggleLock != null) {
                    Surface(
                        onClick = onToggleLock,
                        shape = CircleShape,
                        color = if (isLocked) accentColor.copy(alpha = 0.16f) else c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (isLocked) accentColor.copy(alpha = 0.45f) else c.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isLocked) RemoteIcons.Lock else RemoteIcons.LockOpen,
                                contentDescription = if (isLocked) "Unlock max volume" else "Lock safe volume",
                                tint = if (isLocked) accentColor else c.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                            if (isLocked) {
                                Text(
                                    text = "$maxAllowed",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = accentColor
                                )
                            }
                        }
                    }
                }
            }
            Text(
                text = "$value%",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = accentColor
            )
        }

        // Tall 138dp interactive wheel + level bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Vertical Level Track
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(c.surfaceContainerLowest)
                    .border(BorderStroke(1.dp, c.outlineVariant), CircleShape),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animatedFill)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }

            // 3D Cylindrical Rolling Scroll Wheel
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                c.surfaceContainerLowest,
                                c.surfaceContainerHigh,
                                c.surfaceBright,
                                c.surfaceContainerHigh,
                                c.surfaceContainerLowest
                            )
                        )
                    )
                    .border(
                        BorderStroke(1.2.dp, if (isDragging) accentColor else c.outlineVariant),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                // Rolling cylindrical knurl ridges using sine projection around cylinder
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp)) {
                    val numRidges = 10
                    val stepRad = (Math.PI / numRidges).toFloat()
                    val halfH = size.height / 2f
                    val phase = wheelAngle % stepRad

                    for (i in -numRidges..numRidges) {
                        val theta = i * stepRad + phase
                        if (theta in (-Math.PI / 2.0).toFloat()..(Math.PI / 2.0).toFloat()) {
                            val sinT = kotlin.math.sin(theta)
                            val cosT = kotlin.math.cos(theta) // 1.0 at center, 0.0 at top/bottom edge
                            val y = halfH + sinT * halfH * 0.92f
                            val ridgeWidth = size.width * (0.68f + 0.28f * cosT)
                            val xStart = (size.width - ridgeWidth) / 2f
                            val isAccent = kotlin.math.abs(sinT) < 0.14f
                            val lineColor = if (isAccent) {
                                accentColor.copy(alpha = 0.85f * cosT)
                            } else {
                                Color.White.copy(alpha = 0.28f * cosT)
                            }
                            drawLine(
                                color = lineColor,
                                start = Offset(xStart, y),
                                end = Offset(xStart + ridgeWidth, y),
                                strokeWidth = (if (isAccent) 3.2f else 2.2f) * cosT.coerceAtLeast(0.4f),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Subtle top/bottom tap zones for fine +/- step
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(26.dp)
                        .clickable {
                            wheelAngle -= 0.25f
                            onStepButton(true)
                        }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(26.dp)
                        .clickable {
                            wheelAngle += 0.25f
                            onStepButton(false)
                        }
                )
            }
        }
    }
}

@Composable
private fun RemoteKeyboardDialog(
    tvName: String,
    text: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalRemoteColors.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surfaceContainerLowest.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.surfaceContainerLow,
            border = BorderStroke(1.dp, c.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Live Keyboard → $tvName", style = MaterialTheme.typography.titleLarge, color = c.onSurface)
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = { Text("Type live into TV search...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSubmit() },
                        onDone = { onSubmit() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = c.surfaceContainerHigh, contentColor = c.onSurface)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = onSubmit,
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)
                    ) {
                        Text("Search / Enter")
                    }
                }
            }
        }
    }
}

@Composable
private fun TopSettingsSheet(
    safeVolumeLimit: Int,
    isVolumeLocked: Boolean,
    isDarkTheme: Boolean,
    tvName: String,
    tvIp: String,
    onSafeLimitChange: (Int) -> Unit,
    onToggleVolumeLock: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenPairingHub: () -> Unit,
    onSwitchPcHdmi3: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalRemoteColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surfaceContainerLowest.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        val sheetShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(c.surfaceContainerLow)
                .border(BorderStroke(1.dp, c.outlineVariant), sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Remote Settings", style = MaterialTheme.typography.headlineMedium, color = c.onSurface)
                    Text("$tvName • $tvIp", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                }
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = c.surfaceContainerHigh,
                    border = BorderStroke(1.dp, c.outlineVariant),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(RemoteIcons.Close, contentDescription = "Close Settings", tint = c.onSurface, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Safe Volume Threshold Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = c.surfaceContainerHigh,
                border = BorderStroke(1.dp, c.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Safe Volume Lock", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                            Text(
                                text = if (isVolumeLocked) "Locked at max $safeVolumeLimit% on Volume wheel" else "Unlocked (up to 100%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isVolumeLocked,
                            onCheckedChange = { onToggleVolumeLock() }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Limit: $safeVolumeLimit%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = c.primary
                        )
                        androidx.compose.material3.Slider(
                            value = safeVolumeLimit.toFloat(),
                            onValueChange = { onSafeLimitChange((it / 5f).roundToInt() * 5) },
                            valueRange = 5f..80f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick Toggles Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onToggleTheme,
                    shape = RoundedCornerShape(14.dp),
                    color = c.surfaceContainerHigh,
                    border = BorderStroke(1.dp, c.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Theme", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                        Text(if (isDarkTheme) "Dark Mode" else "Light Mode", style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                    }
                }
                Surface(
                    onClick = onOpenPairingHub,
                    shape = RoundedCornerShape(14.dp),
                    color = c.surfaceContainerHigh,
                    border = BorderStroke(1.dp, c.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Connections", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                        Text("Pairing Hub", style = MaterialTheme.typography.labelLarge, color = c.primary)
                    }
                }
                Surface(
                    onClick = onSwitchPcHdmi3,
                    shape = RoundedCornerShape(14.dp),
                    color = c.surfaceContainerHigh,
                    border = BorderStroke(1.dp, c.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Display", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                        Text("PC HDMI 3", style = MaterialTheme.typography.labelLarge, color = c.secondary)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(c.outlineVariant)
                    .align(Alignment.CenterHorizontally)
            )
        }
    }
}