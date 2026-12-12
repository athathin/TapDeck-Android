package com.athathin.tapdeck.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.athathin.tapdeck.MainViewModel
import com.athathin.tapdeck.data.ControlInfo

/**
 * What a held-down button shows: its app's now playing (song, artist, cover) and its extra controls (play/pause, the app's
 * volume, microphone, key combinations). Kept up to date while open.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ControlPanel(vm: MainViewModel) {
    val button = vm.panelButton ?: return
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = vm::closePanel, sheetState = sheet, containerColor = Tap.Panel) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding(),
        ) {
            // the button itself
            Row(verticalAlignment = Alignment.CenterVertically) {
                val icon = button.icon?.let { vm.icons.images[it] }
                if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(12.dp))
                Text(button.label.ifBlank { "Button" }, color = Tap.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                vm.panel?.volume?.let { Text("Volume $it%", color = Tap.Muted, fontSize = 13.sp) }
            }
            vm.panelMessage?.let {
                Text(it, color = Tap.Bad, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Tap.Bad.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 8.dp))
            }
            vm.panel?.takeIf { it.running == true }?.let { RunningRow(vm, it.canClose) }
            Spacer(Modifier.height(16.dp))

            val panel = vm.panel
            when {
                panel == null && vm.panelError != null ->
                    Text(vm.panelError!!, color = Tap.Bad, modifier = Modifier.padding(vertical = 24.dp))
                panel == null ->
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Tap.Accent) }
                else -> {
                    panel.media?.let { media ->
                        if (media.title.isNotBlank() || media.artist.isNotBlank()) {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Tap.Key).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val cover = vm.art?.takeIf { it.first == media.art }?.second
                                Box(Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).background(Tap.KeyEmpty), contentAlignment = Alignment.Center) {
                                    if (cover != null) Image(cover, contentDescription = "Cover", modifier = Modifier.size(64.dp))
                                    else Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Tap.Muted)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(media.title, color = Tap.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(media.artist, color = Tap.Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (media.playing) "Playing" else "Paused", color = if (media.playing) Tap.Good else Tap.Muted, fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    if (panel.controls.isEmpty()) {
                        if (panel.running != true) Text("No extra controls. Add them in TapDeck on the PC.", color = Tap.Muted)
                    } else {
                        // under their headings (Tools, Edit, Layers…) when the app's list has more than one
                        val groups = panel.controls.groupBy { it.group }
                        for ((group, controls) in groups) {
                            if (groups.size > 1 && group.isNotEmpty()) {
                                Text(group, color = Tap.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                     modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            ) {
                                for (control in controls) ControlKey(vm, control)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** "Open on the PC", and Close (tapped twice: a game or a document shouldn't close by a slip of the finger). */
@Composable
private fun RunningRow(vm: MainViewModel, canClose: Boolean) {
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(confirm) {
        if (confirm) {
            delay(4000)
            confirm = false
        }
    }

    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(Tap.Good))
        Spacer(Modifier.width(8.dp))
        Text("Open on the PC", color = Tap.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        if (canClose) {
            val busy = vm.panelBusy == MainViewModel.CLOSE
            Row(
                Modifier.clip(Tap.ButtonShape).background(if (confirm) Tap.Danger else Tap.Key)
                    .semantics { contentDescription = if (confirm) "Tap again to close the app" else "Close the app" }
                    .clickable(enabled = !busy) {
                        if (confirm) {
                            confirm = false
                            vm.closeApp()
                        } else confirm = true
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Tap.Text)
                else Icon(Icons.Filled.Close, contentDescription = null, tint = Tap.Text, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (confirm) "Tap again to close" else "Close", color = Tap.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ControlKey(vm: MainViewModel, control: ControlInfo) {
    val haptics = LocalHapticFeedback.current
    val on = control.active == true
    val busy = vm.panelBusy == control.id

    Column(
        // (six fit in one row on a phone held sideways)
        Modifier.width(86.dp).height(90.dp).clip(RoundedCornerShape(16.dp))
            .background(if (on) Tap.Accent.copy(alpha = 0.35f) else Tap.Key)
            .semantics { contentDescription = control.label + if (control.active != null) (if (on) ", on" else ", off") else "" }
            .clickable {
                if (vm.vibrate) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                vm.runControl(control.id)
            }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp, color = Tap.Accent)
        else Icon(iconFor(control.icon), contentDescription = null, tint = if (on) Color.White else Tap.Text, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(5.dp))
        // (two lines: "Ripple trim start", "Frame forward")
        Text(control.label, color = Tap.Text, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

private fun iconFor(name: String): ImageVector = when (name) {
    // playback and sound
    "play", "play-pause" -> Icons.Filled.PlayArrow
    "pause" -> Icons.Filled.Pause
    "next" -> Icons.Filled.SkipNext
    "previous" -> Icons.Filled.SkipPrevious
    "rewind" -> Icons.Filled.FastRewind
    "forward" -> Icons.Filled.FastForward
    "frame-back" -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
    "frame-forward" -> Icons.AutoMirrored.Filled.KeyboardArrowRight
    "go-in" -> Icons.Filled.FirstPage
    "go-out" -> Icons.AutoMirrored.Filled.LastPage
    "volume-up", "volume-on" -> Icons.AutoMirrored.Filled.VolumeUp
    "volume-down" -> Icons.AutoMirrored.Filled.VolumeDown
    "volume-off" -> Icons.AutoMirrored.Filled.VolumeOff
    "mic" -> Icons.Filled.Mic
    "mic-off" -> Icons.Filled.MicOff
    "headset-off" -> Icons.Filled.HeadsetOff
    // tools (Photoshop, Premiere)
    "move" -> Icons.Filled.OpenWith
    "select" -> Icons.Filled.HighlightAlt
    "lasso" -> Icons.Filled.Gesture
    "magic" -> Icons.Filled.AutoFixHigh
    "crop" -> Icons.Filled.Crop
    "eyedropper" -> Icons.Filled.Colorize
    "healing" -> Icons.Filled.Healing
    "brush" -> Icons.Filled.Brush
    "stamp" -> Icons.Filled.CopyAll
    "eraser" -> Icons.Filled.CleaningServices
    "fill" -> Icons.Filled.FormatColorFill
    "blur" -> Icons.Filled.BlurOn
    "pen" -> Icons.Filled.Draw
    "text" -> Icons.Filled.TextFields
    "pointer" -> Icons.Filled.NearMe
    "shape" -> Icons.Filled.Category
    "hand" -> Icons.Filled.PanTool
    "zoom-in" -> Icons.Filled.ZoomIn
    "zoom-out" -> Icons.Filled.ZoomOut
    "zoom-actual" -> Icons.Filled.Fullscreen
    "fit" -> Icons.Filled.FitScreen
    "size-down" -> Icons.Filled.RemoveCircleOutline
    "size-up" -> Icons.Filled.AddCircleOutline
    "palette" -> Icons.Filled.Contrast
    "swap" -> Icons.Filled.SwapHoriz
    "mask" -> Icons.Filled.FilterBAndW
    "track-select" -> Icons.AutoMirrored.Filled.ReadMore
    "ripple" -> Icons.Filled.Waves
    "razor" -> Icons.Filled.ContentCut
    "slip" -> Icons.AutoMirrored.Filled.CompareArrows
    "mark-in" -> Icons.AutoMirrored.Filled.Login
    "mark-out" -> Icons.AutoMirrored.Filled.Logout
    "trim-start" -> Icons.AutoMirrored.Filled.FormatIndentDecrease
    "trim-end" -> Icons.AutoMirrored.Filled.FormatIndentIncrease
    "marker" -> Icons.Filled.Bookmark
    "match" -> Icons.Filled.Compare
    "snap" -> Icons.Filled.Straighten
    "render" -> Icons.Filled.Movie
    // editing and files
    "undo" -> Icons.AutoMirrored.Filled.Undo
    "redo" -> Icons.AutoMirrored.Filled.Redo
    "transform" -> Icons.Filled.Transform
    "deselect" -> Icons.Filled.Deselect
    "invert" -> Icons.Filled.InvertColors
    "copy" -> Icons.Filled.ContentCopy
    "paste" -> Icons.Filled.ContentPaste
    "layer-add" -> Icons.Filled.AddToPhotos
    "duplicate" -> Icons.Filled.ControlPointDuplicate
    "merge" -> Icons.AutoMirrored.Filled.CallMerge
    "folder" -> Icons.Filled.Folder
    "save" -> Icons.Filled.Save
    "export" -> Icons.Filled.IosShare
    "keys" -> Icons.Filled.Keyboard
    else -> Icons.Filled.TouchApp
}
