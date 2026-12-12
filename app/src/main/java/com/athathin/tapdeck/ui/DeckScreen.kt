package com.athathin.tapdeck.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.filled.Brightness6
import com.athathin.tapdeck.data.DeckAnswer
import com.athathin.tapdeck.data.PageInfo
import com.athathin.tapdeck.data.ScreenOn
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.athathin.tapdeck.Connection
import com.athathin.tapdeck.MainViewModel
import com.athathin.tapdeck.PressState
import com.athathin.tapdeck.data.DeckButton
import com.athathin.tapdeck.data.DeckLayout
import com.athathin.tapdeck.data.LocalClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.WbSunny
import kotlin.math.roundToInt

/** The deck of the chosen PC: a bar with the PC and its state, then the keys, as big as the screen allows. */
@Composable
fun DeckScreen(vm: MainViewModel) {
    val pc = vm.current ?: return
    Column(Modifier.fillMaxSize()) {
        TopBar(vm)

        if (vm.connection == Connection.Offline) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(12.dp)).background(Tap.Panel)
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Can't reach ${pc.shown}. Is it on, with TapDeck running?", color = Tap.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                if (pc.wake.isNotEmpty()) TapButton("Wake PC", vm::wake, kind = TapButtonKind.Accent)
            }
        }

        val deck = pc.deck
        when {
            deck == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tap.Accent) }
            deck.buttons.isEmpty() && deck.pages.size <= 1 -> Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
                Text(
                    "No buttons yet.\nSet them up in TapDeck on ${pc.name}: they appear here at once.",
                    color = Tap.Muted, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 320.dp),
                )
            }
            else -> key(pc.fingerprint) { Pages(vm, deck, Modifier.weight(1f).fillMaxWidth()) }
        }
    }

    ControlPanel(vm)
}

@Composable
private fun TopBar(vm: MainViewModel) {
    val pc = vm.current ?: return
    var pcMenu by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var updates by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }

    // held sideways, the bar is one short line, so the keys get the height
    val compact = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
    val (dotColor, stateText) = when (vm.connection) {
        Connection.Online -> Tap.Good to "Connected"
        Connection.Connecting -> Tap.Muted to "Connecting…"
        Connection.Offline -> Tap.Bad to "Offline"
    }

    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = if (compact) 0.dp else 6.dp, bottom = if (compact) 0.dp else 6.dp)
            .then(if (compact) Modifier.height(40.dp) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).clickable { pcMenu = true }.padding(horizontal = 8.dp, vertical = if (compact) 2.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Computer, contentDescription = null, tint = Tap.Muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                if (compact) {
                    Text(pc.shown, color = Tap.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                    Spacer(Modifier.width(6.dp))
                    Text(stateText, color = Tap.Muted, fontSize = 12.sp)
                } else {
                    Column {
                        Text(pc.shown, color = Tap.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                            Spacer(Modifier.width(6.dp))
                            Text(stateText, color = Tap.Muted, fontSize = 12.sp)
                        }
                    }
                }
                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Choose PC", tint = Tap.Muted)
            }

            TapMenu(expanded = pcMenu, onDismissRequest = { pcMenu = false }) {
                for (other in vm.pcs) {
                    DropdownMenuItem(
                        // (with its address: two PCs can have the same name)
                        text = {
                            Column {
                                Text(other.shown)
                                Text(listOfNotNull(other.name.takeIf { other.nickname != null }, other.hosts.firstOrNull()).joinToString("  ·  "),
                                     color = Tap.Muted, fontSize = 12.sp)
                            }
                        },
                        leadingIcon = { CheckMark(other.fingerprint == pc.fingerprint) },
                        onClick = { pcMenu = false; vm.choose(other) },
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(text = { Text("Add a PC") }, leadingIcon = { Icon(Icons.Filled.Add, null) }, onClick = { pcMenu = false; vm.startPairing() })
            }
        }

        Spacer(Modifier.weight(1f))

        if (pc.wake.isNotEmpty() && vm.connection != Connection.Online) {
            IconButton(onClick = vm::wake) { Icon(Icons.Filled.PowerSettingsNew, contentDescription = "Wake PC", tint = Tap.Muted) }
        }

        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Menu", tint = Tap.Muted) }
            TapMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Screen…") },
                    leadingIcon = { Icon(Icons.Filled.Brightness6, null) },
                    onClick = { menu = false; screen = true },
                )
                CheckItem("Follow the app in front", vm.followFront, vm::toggleFollowFront)
                CheckItem("Vibrate on press", vm.vibrate, vm::toggleVibrate)
                if (pc.wake.isNotEmpty()) {
                    DropdownMenuItem(text = { Text("Wake ${pc.shown}") }, leadingIcon = { Icon(Icons.Filled.PowerSettingsNew, null) },
                                     onClick = { menu = false; vm.wake() })
                }
                DropdownMenuItem(text = { Text("Rename ${pc.shown}…") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                 onClick = { menu = false; renaming = true })
                DropdownMenuItem(text = { Text("Updates…") }, leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                                 onClick = { menu = false; updates = true })
                HorizontalDivider()
                DropdownMenuItem(text = { Text("Remove ${pc.shown}") }, leadingIcon = { Icon(Icons.Filled.Close, null) },
                                 onClick = { menu = false; confirmRemove = true })
            }
        }
    }

    if (screen) ScreenDialog(vm) { screen = false }

    if (updates) androidx.compose.ui.window.Dialog(onDismissRequest = { updates = false }) {
        com.athathin.tapdeck.updates.UpdatesSection()
    }

    if (renaming) {
        var text by remember { mutableStateOf(pc.nickname ?: pc.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Name this PC") },
            text = {
                Column {
                    Text("Only on this phone. Its name on the network is ${pc.name}.", color = Tap.Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(text, { text = it.take(40) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = tapFieldColors(), shape = TapFieldShape)
                }
            },
            confirmButton = { TapButton("Save", { renaming = false; vm.rename(pc, if (text.trim() == pc.name) "" else text) }, kind = TapButtonKind.Accent) },
            dismissButton = { TapButton("Cancel", { renaming = false }) },
        )
    }

    if (confirmRemove) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove ${pc.shown}?") },
            text = { Text("This phone will be unpaired. To use this PC's deck again, pair it again from TapDeck on the PC.") },
            confirmButton = { TapButton("Remove", { confirmRemove = false; vm.remove(pc) }, kind = TapButtonKind.Danger) },
            dismissButton = { TapButton("Cancel", { confirmRemove = false }) },
        )
    }
}

@Composable
private fun Grid(vm: MainViewModel, layout: DeckLayout) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val gap = 10.dp
        val size: Dp = min(
            (maxWidth - gap * (layout.columns - 1)) / layout.columns,
            (maxHeight - gap * (layout.rows - 1)) / layout.rows,
        ).coerceAtMost(180.dp)

        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in 0 until layout.rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (column in 0 until layout.columns) {
                        val button = layout.cells.getOrNull(row * layout.columns + column)
                        if (button == null) EmptyKey(size) else Key(vm, button, size)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyKey(size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.16f)).background(Tap.KeyEmpty))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Key(vm: MainViewModel, button: DeckButton, size: Dp) {
    if (button.kind == "info") {
        if (button.tile == "timer" || button.tile == "stopwatch") ClockTile(vm, button, size) else InfoTile(vm, button, size)
        return
    }
    if (button.kind == "volume") {
        VolumeKey(vm, button, size)
        return
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(90), label = "press")
    val haptics = LocalHapticFeedback.current
    val state = vm.presses[button.id]
    val shape = RoundedCornerShape(size * 0.16f)
    val online = vm.connection == Connection.Online
    // (only while connected: an old "open" would be a lie)
    val running = button.running == true && online
    val holdable = button.kind == "open" && (button.controls > 0 || running)
    val armed = vm.armed == button.id
    // a muted mic / sound (red), the screen setting in use (lit)
    val muted = button.kind == "toggle" && button.active == true && online
    val lit = button.kind == "display" && button.active == true && online

    val border = when {
        armed -> BorderStroke(2.dp, Tap.Bad)
        muted -> BorderStroke(2.dp, Tap.Bad)
        lit -> BorderStroke(2.dp, Tap.Accent)
        state == PressState.Done -> BorderStroke(2.dp, Tap.Good)
        state == PressState.Failed -> BorderStroke(2.dp, Tap.Bad)
        state == PressState.Busy -> BorderStroke(2.dp, Tap.Accent)
        else -> BorderStroke(1.dp, Tap.Line)
    }

    Surface(
        modifier = Modifier.size(size).scale(scale)
            .semantics {
                contentDescription = button.label.ifBlank { "Button" } +
                    (if (running) ", open on the PC" else "") +
                    (button.detail?.takeIf { online && button.kind != "display" }?.let { ", $it" } ?: "") +
                    (if (lit) ", in use" else "") +
                    (if (armed) ", tap again to confirm" else "")
            }
            .clip(shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onLongClickLabel = if (holdable) "Show controls" else null,
                onLongClick = if (holdable) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.openPanel(button)
                    }
                } else null,
            ) {
                if (vm.vibrate) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.tap(button)
            }
            .border(border, shape),
        shape = shape,
        color = when {
            armed || muted -> lerp(Tap.Key, Tap.Bad, 0.28f)
            pressed -> Color(0xFF30344A)
            else -> keyColor(button)
        },
    ) {
        // a key with extra controls (hold it) has three small dots in its corner
        if (button.controls > 0 && button.kind == "open") {
            Box(Modifier.fillMaxSize().padding(size * 0.07f), contentAlignment = Alignment.TopEnd) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(3) { Box(Modifier.size(3.dp).clip(CircleShape).background(Tap.Muted)) }
                }
            }
        }
        // its app is open on the PC: a green dot in the other corner
        if (running) {
            Box(Modifier.fillMaxSize().padding(size * 0.07f), contentAlignment = Alignment.TopStart) {
                Box(Modifier.size((size * 0.07f).coerceIn(6.dp, 10.dp)).clip(CircleShape).background(Tap.Good))
            }
        }
        Column(
            Modifier.fillMaxSize().padding(size * 0.08f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // the sound output playing now, or "Muted" / "On", under the label
            val detail = button.detail?.takeIf { online && (button.kind == "output" || button.kind == "toggle") && size >= 72.dp }
            val hasLabel = button.label.isNotBlank() && size >= 64.dp
            val picture = when {
                detail != null -> size * 0.38f
                hasLabel -> size * 0.48f
                else -> size * 0.66f
            }
            val image = button.icon?.let { vm.icons.images[it] }
            val symbol = symbolFor(button.symbol)

            when {
                image != null -> Image(image, contentDescription = null, modifier = Modifier.size(picture))
                else -> Box(Modifier.size(picture).clip(RoundedCornerShape(picture * 0.25f)).background(Tap.Gradient), contentAlignment = Alignment.Center) {
                    if (symbol != null) Icon(symbol, contentDescription = null, tint = Color.White, modifier = Modifier.size(picture * 0.6f))
                    else Text(button.label.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White,
                              fontSize = (picture.value * 0.5f).sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (hasLabel || armed) {
                Spacer(Modifier.height(size * 0.06f))
                Text(
                    if (armed) "Tap again" else button.label,
                    color = if (armed) Tap.Bad else Tap.Text,
                    fontSize = (size.value * 0.11f).coerceIn(10f, 15f).sp,
                    fontWeight = if (armed) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            if (detail != null && !armed) {
                Text(
                    detail,
                    color = if (muted) Tap.Bad else Tap.Accent.copy(alpha = 0.95f),
                    fontSize = (size.value * 0.085f).coerceIn(9f, 12f).sp,
                    lineHeight = (size.value * 0.1f).coerceIn(11f, 14f).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * An info tile: it only shows. The clock is the phone's own (it runs even while the PC is off); the others are what the PC
 * says now: CPU, memory and graphics card use, or the song playing.
 */
@Composable
private fun InfoTile(vm: MainViewModel, button: DeckButton, size: Dp) {
    val shape = RoundedCornerShape(size * 0.16f)
    val online = vm.connection == Connection.Online
    val context = androidx.compose.ui.platform.LocalContext.current

    // (the clock ticks only on clock tiles)
    val now = if (button.tile == "clock") rememberNow() else null

    val music = button.tile == "music"
    val value = if (now != null) android.text.format.DateFormat.format(if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm", now).toString()
                else if (online) button.detail ?: "…" else "—"
    val under = if (now != null) android.text.format.DateFormat.format("EEE d MMM", now).toString() else button.label

    Column(
        Modifier.size(size).clip(shape).background(keyColor(button)).border(BorderStroke(1.dp, Tap.Line), shape)
            .semantics { contentDescription = "${button.label}: ${value.replace('\n', ' ')}" }
            .padding(size * 0.08f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (music) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Tap.Accent, modifier = Modifier.size(size * 0.18f))
            Spacer(Modifier.height(size * 0.04f))
            Text(value, color = Tap.Text, fontSize = (size.value * 0.085f).coerceIn(9f, 13f).sp,
                 lineHeight = (size.value * 0.105f).coerceIn(11f, 16f).sp, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        } else if (button.tile == "network") {
            // "↓ 1.2 MB/s\n↑ 85 KB/s": download over upload
            value.split('\n').forEach { line ->
                Text(line, color = Tap.Text, fontSize = (size.value * 0.13f).coerceIn(10f, 20f).sp, fontWeight = FontWeight.SemiBold,
                     maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
            }
            if (size >= 64.dp) {
                Spacer(Modifier.height(size * 0.02f))
                Text(under, color = Tap.Muted, fontSize = (size.value * 0.095f).coerceIn(9f, 14f).sp, maxLines = 1,
                     overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        } else {
            // ("37%" big; "120 GB free", "No answer" smaller)
            val factor = when {
                value.length > 8 -> 0.13f
                value.length > 4 -> 0.19f
                else -> 0.24f
            }
            Text(value, color = Tap.Text, fontSize = (size.value * factor).sp, lineHeight = (size.value * factor * 1.15f).sp,
                 fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            if (size >= 64.dp) {
                Text(under, color = Tap.Muted, fontSize = (size.value * 0.095f).coerceIn(9f, 14f).sp, maxLines = 1,
                     overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
    }
}

/** The key's colour from the PC, mixed into the dark (null: the usual). */
private fun keyColor(button: DeckButton): Color =
    button.color?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }?.let { lerp(Tap.Key, it, 0.35f) } ?: Tap.Key

/**
 * A volume slider (the PC's or one app's): slide a finger up or down on it to set the level, tap to mute. The level shows as
 * a fill from the bottom.
 */
@Composable
private fun VolumeKey(vm: MainViewModel, button: DeckButton, size: Dp) {
    val shape = RoundedCornerShape(size * 0.16f)
    val online = vm.connection == Connection.Online
    val moving = vm.levels[button.id]
    val level = moving ?: button.level?.takeIf { online }
    val muted = button.active == true && moving == null && online
    val state = vm.presses[button.id]
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(button)
    // (one key height and a half = from silent to full)
    val travel = with(LocalDensity.current) { size.toPx() * 1.5f }
    var dragged by remember { mutableStateOf(0f) }

    val borderColor = when {
        state == PressState.Failed || muted -> Tap.Bad
        state == PressState.Done -> Tap.Good
        moving != null -> Tap.Accent
        else -> Tap.Line
    }
    Box(
        Modifier.size(size).clip(shape).background(keyColor(button))
            .border(BorderStroke(if (borderColor == Tap.Line) 1.dp else 2.dp, borderColor), shape)
            .semantics {
                contentDescription = "${button.label.ifBlank { "Volume" }}: " +
                    (if (muted) "muted" else level?.let { "$it percent" } ?: "unknown") + ". Slide up or down to change, tap to mute."
            }
            .pointerInput(button.id) {
                detectTapGestures(onTap = {
                    if (vm.vibrate) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.tap(current)
                })
            }
            .pointerInput(button.id) {
                detectVerticalDragGestures(
                    onDragStart = { dragged = (vm.levels[current.id] ?: current.level ?: 0).toFloat() },
                    onVerticalDrag = { change, dy ->
                        change.consume()
                        dragged = (dragged - dy / travel * 100f).coerceIn(0f, 100f)
                        vm.slide(current.id, dragged.roundToInt())
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val fraction = ((level ?: 0) / 100f).coerceIn(0f, 1f)
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(fraction)
                .background((if (muted) Tap.Muted else Tap.Accent).copy(alpha = 0.32f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(size * 0.08f)) {
            Icon(if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null,
                 tint = if (muted) Tap.Bad else Color.White, modifier = Modifier.size(size * 0.26f))
            Text(if (muted) "Muted" else level?.let { "$it%" } ?: "—", color = if (muted) Tap.Bad else Tap.Text,
                 fontSize = (size.value * 0.17f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (size >= 64.dp && button.label.isNotBlank()) {
                Text(button.label, color = Tap.Muted, fontSize = (size.value * 0.095f).coerceIn(9f, 14f).sp, maxLines = 1,
                     overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * A timer or stopwatch, counted on the phone: tap to start or pause, hold to go back to the start. A timer whose time is up
 * flashes red (the phone vibrates too) until it is tapped.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClockTile(vm: MainViewModel, button: DeckButton, size: Dp) {
    val shape = RoundedCornerShape(size * 0.16f)
    val haptics = LocalHapticFeedback.current
    val clock = vm.clocks[button.id] ?: LocalClock()
    var now by remember { mutableStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(clock) {
        now = android.os.SystemClock.elapsedRealtime()
        while (clock.running) {
            kotlinx.coroutines.delay(200)
            now = android.os.SystemClock.elapsedRealtime()
        }
    }

    val timer = button.tile == "timer"
    val total = (button.seconds ?: 300) * 1000L
    val elapsed = clock.elapsed(now)
    val done = timer && clock.finished(now, total)
    val shown = if (timer) LocalClock.format(total - elapsed, roundUp = true) else LocalClock.format(elapsed, roundUp = false)
    val under = when {
        done -> "Time's up"
        clock.running -> button.label
        elapsed > 0 -> "Paused"
        else -> button.label
    }

    val blink = if (done) {
        rememberInfiniteTransition(label = "time up").animateFloat(0f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "blink").value
    } else 0f

    Column(
        Modifier.size(size).clip(shape).background(lerp(keyColor(button), Tap.Bad, blink * 0.6f))
            .border(BorderStroke(if (clock.running) 2.dp else 1.dp, if (done) Tap.Bad else if (clock.running) Tap.Accent else Tap.Line), shape)
            .semantics { contentDescription = "${button.label}: $shown, $under" }
            .combinedClickable(
                onLongClickLabel = "Reset",
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.resetClock(button.id)
                },
            ) {
                if (vm.vibrate) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.tapClock(button)
            }
            .padding(size * 0.08f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(shown, color = Tap.Text, fontSize = (size.value * (if (shown.length > 5) 0.17f else 0.23f)).sp,
             fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        if (size >= 64.dp) {
            Text(under, color = if (done) Color.White else Tap.Muted, fontSize = (size.value * 0.095f).coerceIn(9f, 14f).sp, maxLines = 1,
                 overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

private fun symbolFor(name: String?) = when (name) {
    "layers" -> Icons.Filled.Layers
    "headphones" -> Icons.Filled.Headphones
    "speaker" -> Icons.Filled.Speaker
    "lock" -> Icons.Filled.Lock
    "sleep" -> Icons.Filled.Bedtime
    "hibernate" -> Icons.Filled.Save
    "restart" -> Icons.Filled.RestartAlt
    "power" -> Icons.Filled.PowerSettingsNew
    "logout" -> Icons.AutoMirrored.Filled.Logout
    "clock" -> Icons.Filled.Schedule
    "music" -> Icons.Filled.MusicNote
    "gauge" -> Icons.Filled.Speed
    "keyboard" -> Icons.Filled.Keyboard
    "mic" -> Icons.Filled.Mic
    "mic-off" -> Icons.Filled.MicOff
    "volume" -> Icons.AutoMirrored.Filled.VolumeUp
    "volume-off" -> Icons.AutoMirrored.Filled.VolumeOff
    "display" -> Icons.Filled.DesktopWindows
    "timer" -> Icons.Filled.Timer
    "stopwatch" -> Icons.Filled.AvTimer
    "disk" -> Icons.Filled.Storage
    "battery" -> Icons.Filled.BatteryFull
    "uptime" -> Icons.Filled.History
    "ping" -> Icons.Filled.NetworkCheck
    "star" -> Icons.Filled.Star
    "heart" -> Icons.Filled.Favorite
    "home" -> Icons.Filled.Home
    "game" -> Icons.Filled.SportsEsports
    "video" -> Icons.Filled.Videocam
    "camera" -> Icons.Filled.PhotoCamera
    "chat" -> Icons.AutoMirrored.Filled.Chat
    "mail" -> Icons.Filled.Mail
    "web" -> Icons.Filled.Public
    "folder" -> Icons.Filled.Folder
    "code" -> Icons.Filled.Code
    "terminal" -> Icons.Filled.Terminal
    "settings" -> Icons.Filled.Settings
    "bolt" -> Icons.Filled.Bolt
    "sun" -> Icons.Filled.WbSunny
    else -> null
}
/**
 * The deck's pages: swipe between them, or tap their names at the top (shown when there is more than one). The page shown is
 * remembered, and stays the same when the pages are changed on the PC.
 */
@Composable
private fun Pages(vm: MainViewModel, deck: DeckAnswer, modifier: Modifier) {
    val pages = deck.pages.ifEmpty { listOf(PageInfo("")) }
    val portrait = LocalConfiguration.current.let { it.screenHeightDp > it.screenWidthDp }
    val pager = rememberPagerState(initialPage = pages.indexOfFirst { it.id == vm.page }.coerceAtLeast(0)) { pages.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pager.currentPage) { pages.getOrNull(pager.currentPage)?.let { vm.showPage(it.id) } }
    LaunchedEffect(pages.map { it.id }) {
        val shown = pages.indexOfFirst { it.id == vm.page }
        if (shown >= 0 && shown != pager.currentPage) pager.scrollToPage(shown)
    }

    // the page for the app in front on the PC: go to it, and back to the page from before when that app leaves the front
    // (unless the user went to another page meanwhile)
    var autoShown by remember { mutableStateOf<String?>(null) }
    var before by remember { mutableStateOf<String?>(null) }
    val auto = deck.autoPage?.takeIf { vm.followFront && vm.connection == Connection.Online && it in pages.map { p -> p.id } }
    LaunchedEffect(auto) {
        if (auto == autoShown) return@LaunchedEffect
        if (auto != null) {
            if (autoShown == null) before = vm.page
            pager.animateScrollToPage(pages.indexOfFirst { it.id == auto })
        } else if (vm.page == autoShown) {
            pages.indexOfFirst { it.id == before }.takeIf { it >= 0 }?.let { pager.animateScrollToPage(it) }
        }
        autoShown = auto
    }

    Column(modifier) {
        if (pages.size > 1) {
            val compact = !portrait
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = if (compact) 0.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pages.forEachIndexed { index, page ->
                    val selected = pager.currentPage == index
                    Text(
                        page.name.ifBlank { "Page ${index + 1}" },
                        color = if (selected) Color.White else Tap.Muted,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        modifier = Modifier.clip(Tap.ButtonShape).background(if (selected) Tap.Accent else Tap.Key)
                            .clickable { scope.launch { pager.animateScrollToPage(index) } }
                            .padding(horizontal = 14.dp, vertical = if (compact) 5.dp else 7.dp),
                    )
                }
            }
        }

        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1, key = { pages.getOrNull(it)?.id ?: it }) { index ->
            val layout = DeckLayout.of(deck, portrait, if (deck.pages.isEmpty()) null else pages.getOrNull(index)?.id)
            Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
                if (layout.isEmpty) Text("No buttons on this page yet.", color = Tap.Muted, textAlign = TextAlign.Center)
                else Grid(vm, layout)
            }
        }
    }
}

/** When the screen stays on, when it dims, and full screen: for a phone that lives on the desk as a deck. */
@Composable
private fun ScreenDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TapButton("Done", onDismiss, kind = TapButtonKind.Accent) },
        title = { Text("Screen") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Keep the screen on", color = Tap.Text, fontWeight = FontWeight.SemiBold)
                Choice("Never", vm.screenOn == ScreenOn.Never) { vm.chooseScreenOn(ScreenOn.Never) }
                Choice("While charging", vm.screenOn == ScreenOn.WhileCharging) { vm.chooseScreenOn(ScreenOn.WhileCharging) }
                Choice("Always", vm.screenOn == ScreenOn.Always) { vm.chooseScreenOn(ScreenOn.Always) }

                Spacer(Modifier.height(14.dp))
                val canDim = vm.screenOn != ScreenOn.Never
                Text("Dim it when nobody touches it", color = if (canDim) Tap.Text else Tap.Muted, fontWeight = FontWeight.SemiBold)
                Text(
                    if (canDim) "The first touch only wakes it up: no button is pressed." else "While the screen is kept on.",
                    color = Tap.Muted, fontSize = 12.sp,
                )
                for (minutes in listOf(0, 1, 5)) {
                    Choice(afterLabel(minutes), vm.dimMinutes == minutes, enabled = canDim) { vm.chooseDim(minutes) }
                }

                Spacer(Modifier.height(14.dp))
                Text("Clock screen", color = Tap.Text, fontWeight = FontWeight.SemiBold)
                Text("A big clock after a while without a touch (portrait or landscape). A touch goes back to the deck.",
                     color = Tap.Muted, fontSize = 12.sp)
                for (minutes in listOf(0, 1, 5, 10, 15, 30, 60)) {
                    Choice(afterLabel(minutes), vm.clockMinutes == minutes) { vm.chooseClock(minutes) }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { vm.toggleOledCare() }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TapSwitch(vm.oledCare, Modifier.padding(start = 4.dp, end = 14.dp, top = 12.dp, bottom = 12.dp))
                    Column {
                        Text("OLED care", color = Tap.Text)
                        Text("The clock is dimmed and moves a few pixels every minute, so it can't burn in.",
                             color = Tap.Muted, fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { vm.toggleFullScreen() }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TapSwitch(vm.fullScreen, Modifier.padding(start = 4.dp, end = 14.dp, top = 12.dp, bottom = 12.dp))
                    Text("Full screen (hide Android's bars)", color = Tap.Text)
                }
            }
        },
    )
}

private fun afterLabel(minutes: Int) = when (minutes) {
    0 -> "Never"
    1 -> "After 1 minute"
    60 -> "After 1 hour"
    else -> "After $minutes minutes"
}

@Composable
private fun Choice(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).selectable(selected, enabled = enabled, onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TapRadio(selected, Modifier.padding(start = 4.dp, end = 14.dp, top = 11.dp, bottom = 11.dp), enabled = enabled)
        Text(text, color = if (enabled) Tap.Text else Tap.Muted)
    }
}
/** A menu line with an on/off switch at the end. */
@Composable
private fun CheckItem(text: String, checked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text) }, leadingIcon = { Spacer(Modifier.size(24.dp)) }, trailingIcon = { TapSwitch(checked) }, onClick = onClick)
}

@Composable
private fun CheckMark(checked: Boolean) {
    if (checked) Icon(Icons.Filled.Check, null) else Spacer(Modifier.size(24.dp))
}