package com.athathin.tapdeck

import android.app.Application
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.athathin.tapdeck.data.DeckAnswer
import com.athathin.tapdeck.data.DeckButton
import com.athathin.tapdeck.data.PanelAnswer
import com.athathin.tapdeck.data.IconCache
import com.athathin.tapdeck.data.LocalClock
import com.athathin.tapdeck.data.NotPairedException
import com.athathin.tapdeck.data.PairingLink
import com.athathin.tapdeck.data.PcException
import com.athathin.tapdeck.data.PcInfo
import com.athathin.tapdeck.data.PcStore
import com.athathin.tapdeck.data.SavedPc
import com.athathin.tapdeck.data.ScreenOn
import com.athathin.tapdeck.data.TapDeckApi
import com.athathin.tapdeck.data.UnreachableException
import com.athathin.tapdeck.data.WakeOnLan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

enum class Connection { Connecting, Online, Offline }

/** How a button press went: shown on the key for a moment. */
enum class PressState { Busy, Done, Failed }

/** A PC found on the network while pairing by code. */
data class FoundPc(val host: String, val info: PcInfo)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    companion object {
        /** [panelBusy] while the app is being closed. */
        const val CLOSE = "\u0000close"
    }

    private val store = PcStore(app)
    val icons = IconCache(app)

    var pcs by mutableStateOf(store.pcs())
        private set
    var current by mutableStateOf(pcs.firstOrNull { it.fingerprint == store.current } ?: pcs.firstOrNull())
        private set
    var connection by mutableStateOf(Connection.Connecting)
        private set

    /** Pairing is shown: at the start without a PC, or when the user adds one. */
    var pairing by mutableStateOf(pcs.isEmpty())
        private set
    var pairBusy by mutableStateOf(false)
        private set
    var pairError by mutableStateOf<String?>(null)
        private set
    var found by mutableStateOf<List<FoundPc>>(emptyList())
        private set
    var searching by mutableStateOf(false)
        private set

    val presses = mutableStateMapOf<String, PressState>()

    /** Settings (over the deck or the pairing screen). */
    var settingsOpen by mutableStateOf(false)

    /** A short message for the bottom of the screen (shown once, then cleared). */
    var message by mutableStateOf<String?>(null)

    var screenOn by mutableStateOf(store.screenOn)
        private set
    var dimMinutes by mutableStateOf(store.dimMinutes)
        private set
    var clockMinutes by mutableStateOf(store.clockMinutes)
        private set
    var oledCare by mutableStateOf(store.oledCare)
        private set
    var vibrate by mutableStateOf(store.vibrate)
        private set
    var fullScreen by mutableStateOf(store.fullScreen)
        private set
    var followFront by mutableStateOf(store.followFront)
        private set

    private var api: TapDeckApi? = null
    private var sync: Job? = null
    private var visible = false

    init {
        // the saved decks' pictures, so the keys show at once (also while the PC is off)
        viewModelScope.launch(Dispatchers.IO) {
            for (key in pcs.flatMap { pc -> pc.deck?.buttons.orEmpty().mapNotNull { it.icon } }.toSet()) icons.load(key)
        }
    }

    // ---------- keeping the deck up to date ----------

    /** The app is on screen: keep the deck in step with the PC (the PC answers as soon as the deck changes). */
    fun start() {
        visible = true
        restartSync()
    }

    fun stop() {
        closePanel()
        visible = false
        sync?.cancel()
        sync = null
    }

    private fun restartSync() {
        sync?.cancel()
        val pc = current ?: return
        if (!visible || pairing) return
        connection = Connection.Connecting
        api = TapDeckApi(pc) { hosts -> update(pc.fingerprint) { it.copy(hosts = hosts) } }
        val api = api!!

        sync = viewModelScope.launch {
            var known: Long? = null
            var state: Long? = null
            var failures = 0
            var wakeAsked = false

            while (isActive) {
                try {
                    val deck = api.deck(known, state)
                    connection = Connection.Online
                    failures = 0
                    if (known == null || deck.revision != known) received(pc.fingerprint, deck, api)
                    // (only a live value changed — a dot, the CPU use, the song: nothing to fetch, and not worth saving
                    // every two seconds; the next deck change saves it)
                    else if (deck.state != state) update(pc.fingerprint, save = false) { it.copy(deck = deck) }
                    known = deck.revision
                    state = deck.state

                    if (!wakeAsked) {
                        wakeAsked = true
                        runCatching { api.wakeTargets() }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { targets ->
                            update(pc.fingerprint) { it.copy(wake = targets) }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: NotPairedException) {
                    forget(pc.fingerprint)
                    message = "${pc.shown} no longer knows this phone. Pair it again."
                    return@launch
                } catch (e: IOException) {
                    connection = Connection.Offline
                    known = null
                    state = null
                    failures++
                    delay(if (failures < 3) 1500L else 5000L)
                }
            }
        }
    }

    /** A new deck from the PC: saved, and the pictures it needs are fetched. */
    private suspend fun received(fingerprint: String, deck: DeckAnswer, api: TapDeckApi) {
        update(fingerprint) { it.copy(deck = deck) }
        for (button in deck.buttons) {
            val key = button.icon ?: continue
            if (withContext(Dispatchers.IO) { icons.has(key) }) continue
            runCatching { api.icon(button.id) }.getOrNull()?.let { png -> withContext(Dispatchers.IO) { icons.save(key, png) } }
        }
        val inUse = pcs.flatMap { pc -> pc.deck?.buttons.orEmpty().mapNotNull { it.icon } }.toSet()
        withContext(Dispatchers.IO) { icons.keepOnly(inUse) }
    }

    private fun update(fingerprint: String, save: Boolean = true, change: (SavedPc) -> SavedPc) {
        pcs = pcs.map { if (it.fingerprint == fingerprint) change(it) else it }
        if (current?.fingerprint == fingerprint) current = pcs.firstOrNull { it.fingerprint == fingerprint }
        if (save) store.savePcs(pcs)
    }

    // ---------- pages ----------

    /** The id of the page shown for the current PC (null: its first page). */
    var page by mutableStateOf(current?.let { store.page(it.fingerprint) })
        private set

    fun showPage(id: String) {
        val pc = current ?: return
        if (page == id) return
        page = id
        store.setPage(pc.fingerprint, id)
    }

    // ---------- pressing ----------

    /** A button that asks for a second tap (power) and got the first one: pressed if tapped again within 4 s. */
    var armed by mutableStateOf<String?>(null)
        private set

    fun tap(button: DeckButton) {
        if (button.kind == "info") return
        if (button.confirm && armed != button.id) {
            armed = button.id
            viewModelScope.launch {
                delay(4000)
                if (armed == button.id) armed = null
            }
            return
        }
        armed = null
        press(button.id)
    }

    fun press(id: String) {
        val api = api ?: return
        if (presses[id] == PressState.Busy) return
        presses[id] = PressState.Busy

        viewModelScope.launch {
            val result = try {
                api.press(id)
                null
            } catch (e: NotPairedException) {
                presses.remove(id)
                current?.let { pc ->
                    forget(pc.fingerprint)
                    message = "${pc.shown} no longer knows this phone. Pair it again."
                }
                return@launch
            } catch (e: UnreachableException) {
                "Can't reach ${current?.shown ?: "the PC"}." + if (current?.wake?.isNotEmpty() == true) " Is it asleep? Try Wake PC." else ""
            } catch (e: IOException) {
                e.message ?: "That didn't work."
            }
            presses[id] = if (result == null) PressState.Done else PressState.Failed
            if (result != null) message = result
            delay(if (result == null) 700 else 1500)
            presses.remove(id)
        }
    }

    // ---------- volume sliders ----------

    /** A slider being moved on this phone: its level, shown instead of the PC's until the PC has caught up. */
    val levels = mutableStateMapOf<String, Int>()
    private val levelJobs = mutableMapOf<String, Job>()

    /** The finger moved a volume slider: the newest level goes to the PC (at most ten times a second). */
    fun slide(id: String, level: Int) {
        levels[id] = level.coerceIn(0, 100)
        if (levelJobs[id]?.isActive == true) return
        val api = api ?: return
        levelJobs[id] = viewModelScope.launch {
            var sent: Int? = null
            while (isActive) {
                val want = levels[id] ?: break
                if (want != sent) {
                    try {
                        api.level(id, want)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: IOException) {
                        message = e.message ?: "That didn't work."
                        levels.remove(id)
                        break
                    }
                    sent = want
                    delay(100)
                } else {
                    // (still for a moment: the PC's own level takes over again)
                    delay(1500)
                    if (levels[id] == sent) {
                        levels.remove(id)
                        break
                    }
                }
            }
        }
    }

    // ---------- timer and stopwatch tiles (counted here) ----------

    val clocks = mutableStateMapOf<String, LocalClock>()
    private val alarms = mutableMapOf<String, Job>()

    /** Tap: start or pause; a timer whose time is up goes back to the start. */
    fun tapClock(button: DeckButton) {
        val now = android.os.SystemClock.elapsedRealtime()
        val clock = clocks[button.id] ?: LocalClock()
        val total = (button.seconds ?: 300) * 1000L
        alarms.remove(button.id)?.cancel()
        if (button.tile == "timer" && clock.finished(now, total)) {
            clocks.remove(button.id)
            return
        }
        val next = clock.toggled(now)
        clocks[button.id] = next
        if (button.tile == "timer" && next.running) {
            alarms[button.id] = viewModelScope.launch {
                delay((total - next.elapsed(now)).coerceAtLeast(0))
                ring()
            }
        }
    }

    /** Hold: back to the start. */
    fun resetClock(id: String) {
        alarms.remove(id)?.cancel()
        clocks.remove(id)
    }

    private fun ring() {
        val vibrator = getApplication<Application>().getSystemService(android.os.Vibrator::class.java) ?: return
        runCatching {
            vibrator.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 500, 250, 500, 250, 500, 250, 800), -1))
        }
    }

    // ---------- the long-press panel ----------

    /** The button held down: its panel is shown. */
    var panelButton by mutableStateOf<DeckButton?>(null)
        private set
    var panel by mutableStateOf<PanelAnswer?>(null)
        private set
    var panelError by mutableStateOf<String?>(null)
        private set
    /** The control waiting for the PC's answer (shown as busy). */
    var panelBusy by mutableStateOf<String?>(null)
        private set
    var art by mutableStateOf<Pair<String, ImageBitmap>?>(null)
        private set
    /** Why the last control didn't work ("Photoshop isn't open on the PC."), shown in the panel for a few seconds. */
    var panelMessage by mutableStateOf<String?>(null)
        private set
    private var panelJob: Job? = null

    fun openPanel(button: DeckButton) {
        val api = api ?: return
        panelButton = button
        panel = null
        panelError = null
        panelJob?.cancel()
        // kept up to date while open: the song changes, someone else pauses, the app starts making sound
        panelJob = viewModelScope.launch {
            while (isActive) {
                try {
                    showPanel(api, button, api.panel(button.id))
                    panelError = null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    if (panel == null) panelError = e.message ?: "Can't reach the PC."
                }
                delay(1500)
            }
        }
    }

    fun closePanel() {
        panelJob?.cancel()
        panelJob = null
        panelButton = null
        panel = null
        panelBusy = null
        panelMessage = null
    }

    fun runControl(controlId: String) = panelAction(controlId) { api, id -> api.control(id, controlId) }

    /** Closes the held button's app on the PC (asked for twice on the phone). */
    fun closeApp() = panelAction(CLOSE) { api, id -> api.close(id) }

    /**
     * Something done from the panel ([busy] shows on it while the PC answers); the answer is the panel afterwards. A problem
     * is shown in the panel itself for a few seconds (the usual message at the bottom would be hidden behind it).
     */
    private fun panelAction(busy: String, call: suspend (TapDeckApi, String) -> PanelAnswer) {
        val api = api ?: return
        val button = panelButton ?: return
        if (panelBusy != null) return
        panelBusy = busy
        viewModelScope.launch {
            try {
                showPanel(api, button, call(api, button.id))
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val text = e.message ?: "That didn't work."
                panelMessage = text
                launch {
                    delay(4000)
                    if (panelMessage == text) panelMessage = null
                }
            } finally {
                panelBusy = null
            }
        }
    }

    private suspend fun showPanel(api: TapDeckApi, button: DeckButton, answer: PanelAnswer) {
        if (panelButton?.id != button.id) return
        panel = answer
        val key = answer.media?.art ?: return
        if (art?.first == key) return
        val bytes = runCatching { api.art(button.id, key) }.getOrNull() ?: return
        val image = withContext(Dispatchers.Default) {
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } ?: return
        art = key to image
    }

    // ---------- PCs ----------

    fun choose(pc: SavedPc) {
        closePanel()
        current = pc
        store.current = pc.fingerprint
        page = store.page(pc.fingerprint)
        restartSync()
    }

    /** Gives the PC a name on this phone (empty: its own name again). */
    fun rename(pc: SavedPc, nickname: String) {
        update(pc.fingerprint) { it.copy(nickname = nickname.trim().take(40).ifEmpty { null }) }
    }

    fun wake() {
        val pc = current ?: return
        viewModelScope.launch {
            val sent = withContext(Dispatchers.IO) { WakeOnLan.send(pc.wake) }
            message = if (sent) "Wake-up signal sent to ${pc.shown}." else "${pc.shown} can't be woken from here."
        }
    }

    /** Unpairs on the PC (when it can be reached) and forgets the PC here. */
    fun remove(pc: SavedPc) {
        viewModelScope.launch {
            runCatching { TapDeckApi(pc) {}.unpair() }
            forget(pc.fingerprint)
        }
    }

    private fun forget(fingerprint: String) {
        pcs = pcs.filter { it.fingerprint != fingerprint }
        store.savePcs(pcs)
        if (current?.fingerprint == fingerprint) {
            current = pcs.firstOrNull()
            store.current = current?.fingerprint
        }
        if (pcs.isEmpty()) pairing = true
        restartSync()
    }

    fun chooseScreenOn(value: ScreenOn) {
        screenOn = value
        store.screenOn = value
    }

    fun chooseDim(minutes: Int) {
        dimMinutes = minutes
        store.dimMinutes = minutes
    }

    fun chooseClock(minutes: Int) {
        clockMinutes = minutes
        store.clockMinutes = minutes
    }

    fun toggleOledCare() {
        oledCare = !oledCare
        store.oledCare = oledCare
    }

    fun toggleFullScreen() {
        fullScreen = !fullScreen
        store.fullScreen = fullScreen
    }

    fun toggleFollowFront() {
        followFront = !followFront
        store.followFront = followFront
    }

    fun toggleVibrate() {
        vibrate = !vibrate
        store.vibrate = vibrate
    }

    // ---------- pairing ----------

    fun startPairing() {
        pairError = null
        pairing = true
        sync?.cancel()
    }

    fun cancelPairing() {
        if (pcs.isEmpty()) return
        pairing = false
        pairError = null
        restartSync()
    }

    private val deviceName: String
        get() {
            val resolver = getApplication<Application>().contentResolver
            val name = runCatching { Settings.Global.getString(resolver, Settings.Global.DEVICE_NAME) }.getOrNull()
            return name?.takeIf { it.isNotBlank() } ?: "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        }

    /** From the QR code (scanned, or opened as a link). */
    fun pairWithLink(text: String?) {
        val link = PairingLink.parse(text)
        if (link == null) {
            pairing = true
            pairError = "That isn't a TapDeck pairing code. On the PC, click \"Pair a phone\" in TapDeck and scan the code it shows."
            return
        }
        paired { TapDeckApi.pair(link, deviceName) }
    }

    fun pairWithCode(host: String, port: Int, code: String) {
        val digits = code.filter { it.isDigit() }
        if (digits.length != 6) {
            pairError = "The code has six digits."
            return
        }
        paired { TapDeckApi.pairWithCode(host.trim(), port, digits, deviceName) }
    }

    private fun paired(work: suspend () -> SavedPc) {
        if (pairBusy) return
        pairBusy = true
        pairError = null
        viewModelScope.launch {
            try {
                // (a name given on this phone stays when the same PC is paired again)
                val pc = work().let { new -> new.copy(nickname = pcs.firstOrNull { it.fingerprint == new.fingerprint }?.nickname) }
                // the same PC (same certificate) paired again replaces the old one
                pcs = pcs.filter { it.fingerprint != pc.fingerprint } + pc
                store.savePcs(pcs)
                pairing = false
                choose(pc)
                message = "Paired with ${pc.shown}."
            } catch (e: CancellationException) {
                throw e
            } catch (e: PcException) {
                pairError = e.message
            } catch (e: IOException) {
                pairError = "Can't reach the PC. Is the phone on the same Wi-Fi, and is TapDeck running on the PC?"
            } catch (e: Exception) {
                pairError = "Pairing didn't work: ${e.message}"
            } finally {
                pairBusy = false
            }
        }
    }

    /** Looks for TapDeck on the network (for pairing by code). */
    fun search() {
        if (searching) return
        searching = true
        viewModelScope.launch {
            found = withContext(Dispatchers.IO) { TapDeckApi.discover(timeoutMs = 2000) }.map { FoundPc(it.first, it.second) }
            searching = false
        }
    }
}
