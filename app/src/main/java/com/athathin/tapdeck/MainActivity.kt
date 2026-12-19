package com.athathin.tapdeck

import com.athathin.tapdeck.updates.UpdateColors
import com.athathin.tapdeck.updates.Look
import com.athathin.tapdeck.updates.Updates
import com.athathin.tapdeck.updates.UpdatesHost
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.WindowManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.core.content.ContextCompat
import com.athathin.tapdeck.data.ScreenOn
import kotlinx.coroutines.delay
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import com.athathin.tapdeck.ui.ClockScreen
import com.athathin.tapdeck.ui.DeckScreen
import com.athathin.tapdeck.ui.PairScreen
import com.athathin.tapdeck.ui.SettingsScreen
import com.athathin.tapdeck.ui.Tap
import com.athathin.tapdeck.ui.TapDeckTheme
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/** The screen's brightness while the clock is shown dimmed. */
private const val CLOCK_BRIGHTNESS = 0.05f

class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openLink(intent)

        Look.init(this)
        Updates.init(this, "TapDeck", selfUpdate = true) { UpdateColors(Tap.Background, Tap.Panel, Tap.Line, Tap.Text, Tap.Muted, Tap.Accent) }

        setContent {
            TapDeckTheme {
                UpdatesHost()
                val snackbar = remember { SnackbarHostState() }
                LaunchedEffect(vm.message) {
                    vm.message?.let {
                        vm.message = null
                        snackbar.showSnackbar(it)
                    }
                }

                // plugged in or not (for "keep the screen on while charging")
                var charging by remember { mutableStateOf(false) }
                DisposableEffect(Unit) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(context: Context, intent: Intent) {
                            charging = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                        }
                    }
                    // (the battery's state is a sticky broadcast: registering gives the state now)
                    ContextCompat.registerReceiver(this@MainActivity, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                                                   ContextCompat.RECEIVER_NOT_EXPORTED)
                        ?.let { charging = it.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 }
                    onDispose { unregisterReceiver(receiver) }
                }

                val view = LocalView.current
                val keepOn = !vm.pairing && when (vm.screenOn) {
                    ScreenOn.Never -> false
                    ScreenOn.WhileCharging -> charging
                    ScreenOn.Always -> true
                }
                DisposableEffect(keepOn) {
                    view.keepScreenOn = keepOn
                    onDispose { view.keepScreenOn = false }
                }

                // after a while without a touch on the deck: dimmed (only while the app keeps the screen on) and/or the
                // clock screen. One wait for both, so they never cancel each other. It only runs while the app's window
                // has the focus: a dialog or menu open (or the app left) pauses it, and any touch starts it again.
                var dimmed by remember { mutableStateOf(false) }
                var clock by remember { mutableStateOf(false) }
                var touches by remember { mutableIntStateOf(0) }
                val idle = focused && !vm.pairing && !vm.settingsOpen && vm.current != null && vm.panelButton == null
                val dimAfter = if (idle && keepOn) vm.dimMinutes else 0
                val clockAfter = if (idle) vm.clockMinutes else 0
                LaunchedEffect(dimAfter, clockAfter, touches) {
                    dimmed = false
                    clock = false
                    var waited = 0
                    for (minutes in listOf(dimAfter, clockAfter).filter { it > 0 }.distinct().sorted()) {
                        delay((minutes - waited) * 60_000L)
                        waited = minutes
                        if (minutes == dimAfter) dimmed = true
                        if (minutes == clockAfter) clock = true
                    }
                }

                // the clock is never hidden by the dim layer: it is dimmed itself (low brightness) when dimming is due or
                // the OLED care is on; the deck dims almost to black
                val brightness = when {
                    clock && (dimmed || vm.oledCare) -> CLOCK_BRIGHTNESS
                    clock -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    dimmed -> 0.01f
                    else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                DisposableEffect(brightness) {
                    window.attributes = window.attributes.apply { screenBrightness = brightness }
                    onDispose { }
                }

                // full screen: Android's status and navigation bars hidden (a swipe from the edge shows them for a moment)
                val hideBars = vm.fullScreen && !vm.pairing && !vm.settingsOpen
                DisposableEffect(hideBars) {
                    val bars = WindowCompat.getInsetsController(window, window.decorView)
                    if (hideBars) {
                        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        bars.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        bars.show(WindowInsetsCompat.Type.systemBars())
                    }
                    onDispose { }
                }

                Box(
                    Modifier.fillMaxSize().background(Tap.Background)
                        // every touch (seen before the keys get it, not taken from them) starts the wait for dimming again
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) touches++
                                }
                            }
                        },
                ) {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        when {
                            vm.settingsOpen -> SettingsScreen(vm)
                            vm.pairing || vm.current == null -> PairScreen(vm, onScan = ::scan)
                            else -> DeckScreen(vm)
                        }
                        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                    }

                    // (a touch on it counts as a touch above, which closes it)
                    if (clock) ClockScreen(oledCare = vm.oledCare)

                    // dimmed: a dark layer over the whole screen catches the waking touch, so no button is pressed by it
                    else if (dimmed) {
                        Box(
                            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f)).pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false).consume()
                                    waitForUpOrCancellation()?.consume()
                                }
                            },
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Text("Touch to wake", color = Tap.Muted.copy(alpha = 0.5f),
                                 modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp))
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    /** The app's window has the focus: no dialog or menu over it, and the app is in front. */
    private var focused by mutableStateOf(false)

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        focused = hasFocus
    }

    override fun onStart() {
        super.onStart()
        vm.start()
    }

    override fun onStop() {
        vm.stop()
        super.onStop()
    }

    /** A tapdeck://pair link (from the phone's camera app, or adb when testing). */
    private fun openLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "tapdeck") vm.pairWithLink(data.toString())
    }

    /** Play services' QR scanner: no camera permission needed, it runs in Play services. */
    private fun scan() {
        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { vm.pairWithLink(it.rawValue) }
            .addOnFailureListener { vm.message = "The QR scanner isn't available on this phone. Type the code instead." }
    }
}
