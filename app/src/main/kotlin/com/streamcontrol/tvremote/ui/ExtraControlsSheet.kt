package com.streamcontrol.tvremote.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamcontrol.tvremote.control.TvAppEntry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtraControlsOverlay(
    isPlaying: Boolean,
    captionsEnabled: Boolean,
    sleepTimerLabel: String,
    pictureModeLabel: String,
    audioOutputLabel: String,
    isCasting: Boolean,
    pinnedApps: List<TvAppEntry>,
    onTogglePlayPause: () -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit,
    onToggleCaptions: () -> Unit,
    onChannelDown: () -> Unit,
    onChannelUp: () -> Unit,
    onLaunchPackage: (String, String) -> Unit,
    onSwitchPcHdmi3: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onOpenPictureSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenTvSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenNumberPad: () -> Unit,
    onOpenScreenCast: () -> Unit,
    onOpenAddShortcutPicker: () -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalRemoteColors.current
    var editMode by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.surfaceContainerLowest.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(c.outlineVariant)
                    .align(Alignment.CenterHorizontally)
            )

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "Extra Controls",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.onSurface
                    )
                    Text(
                        text = if (editMode) "Tap a pinned shortcut to remove it" else "Toshiba M550NP widgets & quick apps",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { editMode = !editMode },
                        shape = CircleShape,
                        color = if (editMode) c.primary else c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, c.outlineVariant)
                    ) {
                        Text(
                            text = if (editMode) "Done" else "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (editMode) c.onPrimary else c.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = c.surfaceContainerHigh,
                        border = BorderStroke(1.dp, c.outlineVariant),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = RemoteIcons.Close,
                                contentDescription = "Close Extra Controls",
                                tint = c.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Playback & Channels
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Playback & Channels",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(c.surfaceContainer)
                            .border(BorderStroke(1.dp, c.outlineVariant), CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TransportIconButton(
                            icon = RemoteIcons.FastRewind,
                            contentDesc = "Rewind",
                            highlighted = false,
                            activeTint = null,
                            modifier = Modifier.weight(1f),
                            onClick = onRewind
                        )
                        TransportIconButton(
                            icon = if (isPlaying) RemoteIcons.Pause else RemoteIcons.PlayArrow,
                            contentDesc = "Play or Pause",
                            highlighted = true,
                            activeTint = null,
                            modifier = Modifier.weight(1f),
                            onClick = onTogglePlayPause
                        )
                        TransportIconButton(
                            icon = RemoteIcons.FastForward,
                            contentDesc = "Fast forward",
                            highlighted = false,
                            activeTint = null,
                            modifier = Modifier.weight(1f),
                            onClick = onFastForward
                        )
                        TransportIconButton(
                            icon = RemoteIcons.Subtitles,
                            contentDesc = "Captions and subtitles",
                            highlighted = captionsEnabled,
                            activeTint = if (captionsEnabled) c.primary else c.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            onClick = onToggleCaptions
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.surfaceContainer)
                            .border(BorderStroke(1.dp, c.outlineVariant), CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onChannelDown,
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                            modifier = Modifier.width(40.dp).height(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(RemoteIcons.ChevronDown, contentDescription = "Channel down", tint = c.onSurface, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(
                            text = "CH",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Surface(
                            onClick = onChannelUp,
                            shape = CircleShape,
                            color = c.surfaceContainerHigh,
                            modifier = Modifier.width(40.dp).height(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(RemoteIcons.ChevronUp, contentDescription = "Channel up", tint = c.onSurface, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Quick Apps (YouTube, Plex, Toffee, PC HDMI 3 + any custom pinned TV apps)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Apps (Installed on Bedroom TV)",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickAppTile(
                        title = "YouTube",
                        icon = RemoteIcons.SmartDisplay,
                        iconTint = c.error,
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchPackage("com.google.android.youtube.tv", "YouTube") }
                    )
                    QuickAppTile(
                        title = "Plex",
                        icon = RemoteIcons.PlayCircle,
                        iconTint = c.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchPackage("com.plexapp.android", "Plex") }
                    )
                    QuickAppTile(
                        title = "Toffee",
                        icon = RemoteIcons.LiveTv,
                        iconTint = c.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onLaunchPackage("com.banglalink.toffeetv", "Toffee") }
                    )
                    QuickAppTile(
                        title = "PC HDMI 3",
                        icon = RemoteIcons.Input,
                        iconTint = c.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onSwitchPcHdmi3
                    )
                }

                if (pinnedApps.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pinnedApps.forEach { app ->
                            Surface(
                                onClick = {
                                    if (editMode) onRemovePinnedApp(app.packageName)
                                    else onLaunchPackage(app.packageName, app.label)
                                },
                                shape = CircleShape,
                                color = c.surfaceContainerHigh,
                                border = BorderStroke(1.dp, if (editMode) c.error else c.outlineVariant)
                            ) {
                                Text(
                                    text = if (editMode) "✕ ${app.label}" else app.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (editMode) c.error else c.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Custom Widgets Grid (2-col)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Custom Widgets",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CustomWidgetCard(
                            icon = RemoteIcons.Tune,
                            iconTint = c.tertiary,
                            badge = "QLED",
                            badgeTint = c.onSurfaceVariant,
                            title = "Picture Mode",
                            subtitle = pictureModeLabel,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenPictureSettings
                        )
                        CustomWidgetCard(
                            icon = RemoteIcons.Speaker,
                            iconTint = c.primary,
                            badge = "DOLBY",
                            badgeTint = c.primary,
                            title = "Sound Mode",
                            subtitle = "Open TV Sound OSD",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSoundSettings
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CustomWidgetCard(
                            icon = RemoteIcons.Bedtime,
                            iconTint = c.primary,
                            badge = sleepTimerLabel,
                            badgeTint = c.primary,
                            title = "Sleep Timer",
                            subtitle = "Auto standby sync",
                            modifier = Modifier.weight(1f),
                            onClick = onCycleSleepTimer
                        )
                        CustomWidgetCard(
                            icon = RemoteIcons.Speaker,
                            iconTint = c.secondary,
                            badge = "AUDIO",
                            badgeTint = c.onSurfaceVariant,
                            title = "Audio Output",
                            subtitle = audioOutputLabel,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSoundSettings
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CustomWidgetCard(
                            icon = RemoteIcons.Wifi,
                            iconTint = c.secondary,
                            badge = "NET",
                            badgeTint = c.onSurfaceVariant,
                            title = "Wi-Fi",
                            subtitle = "Network & Internet",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenWifiSettings
                        )
                        CustomWidgetCard(
                            icon = RemoteIcons.Settings,
                            iconTint = c.onSurface,
                            badge = "OS",
                            badgeTint = c.onSurfaceVariant,
                            title = "TV Settings",
                            subtitle = "All Google TV settings",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenTvSettings
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CustomWidgetCard(
                            icon = RemoteIcons.Cast,
                            iconTint = c.primary,
                            badge = if (isCasting) "LIVE" else "CAST",
                            badgeTint = if (isCasting) c.tertiary else c.onSurfaceVariant,
                            title = "Screen Cast",
                            subtitle = "Mirror Redmi Note 7",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenScreenCast
                        )
                        CustomWidgetCard(
                            icon = RemoteIcons.Dialpad,
                            iconTint = c.onSurface,
                            badge = "0-9",
                            badgeTint = c.onSurfaceVariant,
                            title = "Number Pad",
                            subtitle = "Direct channel",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenNumberPad
                        )
                    }

                    val outlineDashColor = c.outlineVariant
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surfaceContainer)
                            .drawBehind {
                                drawRoundRect(
                                    color = outlineDashColor,
                                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                    )
                                )
                            }
                            .clickable(onClick = onOpenAddShortcutPicker)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = RemoteIcons.AddCircle,
                                contentDescription = "Add TV App Shortcut",
                                tint = c.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Add TV App Shortcut",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportIconButton(
    icon: ImageVector,
    contentDesc: String,
    highlighted: Boolean,
    activeTint: Color?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = LocalRemoteColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlighted) c.surfaceContainerHighest else Color.Transparent,
        modifier = modifier.height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = activeTint ?: c.onSurface,
                modifier = Modifier.size(if (highlighted) 20.dp else 18.dp)
            )
        }
    }
}

@Composable
private fun QuickAppTile(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = LocalRemoteColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = c.surfaceContainerHigh,
        border = BorderStroke(1.dp, c.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CustomWidgetCard(
    icon: ImageVector,
    iconTint: Color,
    badge: String,
    badgeTint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = LocalRemoteColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = c.surfaceContainerHigh,
        border = BorderStroke(1.dp, c.outlineVariant),
        modifier = modifier.height(96.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
                Text(
                    text = badge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = badgeTint
                )
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = c.onSurface)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun NumberPadDialog(
    onSendChannel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalRemoteColors.current
    var digits by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surfaceContainerLowest.copy(alpha = 0.8f))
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
                .fillMaxWidth(0.86f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Direct Channel", style = MaterialTheme.typography.titleLarge, color = c.onSurface)
                    Surface(onClick = onDismiss, shape = CircleShape, color = c.surfaceContainerHigh, modifier = Modifier.size(32.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(RemoteIcons.Close, contentDescription = "Close", tint = c.onSurface, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surfaceContainerLowest)
                        .border(BorderStroke(1.dp, c.outlineVariant), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = digits.ifEmpty { "---" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.primary
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "OK")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { key ->
                            val isAction = key == "OK"
                            Surface(
                                onClick = {
                                    when (key) {
                                        "CLR" -> digits = ""
                                        "OK" -> if (digits.isNotEmpty()) {
                                            onSendChannel(digits)
                                            onDismiss()
                                        }
                                        else -> if (digits.length < 4) digits += key
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isAction) c.primary else c.surfaceContainerHigh,
                                border = BorderStroke(1.dp, c.outlineVariant),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isAction) c.onPrimary else c.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
