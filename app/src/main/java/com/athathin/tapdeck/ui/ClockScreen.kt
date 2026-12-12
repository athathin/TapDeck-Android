package com.athathin.tapdeck.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.random.Random

/** The time now, updated on every second. */
@Composable
fun rememberNow(): Calendar {
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L - System.currentTimeMillis() % 1000L)
            now = Calendar.getInstance()
        }
    }
    return now
}

/**
 * The clock screen, shown over the deck after a while without a touch (Screen… → Clock screen). Portrait: hours above
 * minutes, as big as the width allows; landscape: "12:34" on one line. It takes every touch, so none reaches a key; the
 * touch itself closes it (MainActivity counts it as activity).
 *
 * [oledCare]: everything drawn dimmer, and moved 1–3 pixels around its place every minute, so no pixel stays lit the same
 * way for hours (OLED screens can burn in).
 */
@Composable
fun ClockScreen(oledCare: Boolean) {
    val now = rememberNow()
    val h24 = DateFormat.is24HourFormat(LocalContext.current)
    val hours = DateFormat.format(if (h24) "HH" else "h", now).toString()
    val minutes = DateFormat.format("mm", now).toString()
    val date = DateFormat.format("EEEE d MMMM", now).toString()
    val amPm = if (h24) null else DateFormat.format("a", now).toString()

    // a new small move each minute (never the starting place itself)
    val minuteOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val shift = remember(minuteOfDay, oledCare) { if (oledCare) pixelShift() else IntOffset.Zero }

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .semantics { contentDescription = "Clock: $hours:$minutes, $date. Touch to go back." }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false).consume()
                    waitForUpOrCancellation()?.consume()
                }
            },
    ) {
        Box(
            Modifier.fillMaxSize().offset { shift }.alpha(if (oledCare) 0.7f else 1f)
                .windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = 24.dp), contentAlignment = Alignment.Center) {
                val portrait = maxHeight > maxWidth
                // digits are about 0.6 of the font size wide; lines are 0.85 of it apart
                val digitSize = if (portrait) min(maxWidth / 1.3f, maxHeight * 0.32f) else min(maxWidth / 3.2f, maxHeight * 0.5f)
                // the date on one line: "Wednesday 30 September" is about 11 font sizes wide
                val smallSize = min(digitSize * 0.16f, maxWidth / 12f).coerceIn(14.dp, 40.dp)
                val density = LocalDensity.current

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        buildAnnotatedString {
                            append(hours)
                            if (portrait) append('\n') else append(':')
                            withStyle(SpanStyle(color = Tap.Accent)) { append(minutes) }
                        },
                        color = Tap.Text, fontWeight = FontWeight.Light, maxLines = 2, softWrap = false, textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontSize = with(density) { digitSize.toSp() }, lineHeight = with(density) { (digitSize * 0.85f).toSp() },
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                        ),
                    )
                    Spacer(Modifier.height(smallSize * 0.6f))
                    Text(
                        if (amPm != null) "$amPm · $date" else date,
                        color = Tap.Muted, fontSize = with(density) { smallSize.toSp() }, textAlign = TextAlign.Center,
                        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text("Touch to go back", color = Tap.Muted.copy(alpha = 0.4f), fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** 1 to 3 pixels away from the starting place, in any direction. */
private fun pixelShift(): IntOffset {
    while (true) {
        val x = Random.nextInt(-3, 4)
        val y = Random.nextInt(-3, 4)
        if (x != 0 || y != 0) return IntOffset(x, y)
    }
}
