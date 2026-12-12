package com.athathin.tapdeck.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException

val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/** What TapDeck on the PC says about itself (GET /api/info, and the answer to the "where is TapDeck?" broadcast). */
@Serializable
data class PcInfo(
    val app: String = "",
    val api: Int = 0,
    val pc: String = "",
    val version: String = "",
    val port: Int = DEFAULT_PORT,
    val fingerprint: String? = null,
)

/** The deck as the PC has it set up. Buttons sit at a row and column of the [columns] × [rows] grid. */
@Serializable
data class DeckAnswer(
    val revision: Long = 0,
    /** Goes up on the PC whenever one of the buttons' apps opens or closes. */
    val state: Long = 0,
    val columns: Int = 5,
    val rows: Int = 3,
    /** The pages in their order (a PC from before pages sends none: everything is one page). */
    val pages: List<PageInfo> = emptyList(),
    val buttons: List<DeckButton> = emptyList(),
    /** The page for the app in front on the PC (null: none fits it). */
    val autoPage: String? = null,
)

@Serializable
data class PageInfo(val id: String, val name: String = "")

@Serializable
data class DeckButton(
    val id: String,
    val row: Int,
    val column: Int,
    val label: String = "",
    /** The picture's key (changes whenever the picture does), or null when the button has none. */
    val icon: String? = null,
    /** How many extra controls it has (held down, the phone shows them). */
    val controls: Int = 0,
    /** The page it is on ("" from a PC from before pages). */
    val page: String = "",
    /** Its app is open on the PC (a tap brings it to the front); null when the PC can't tell which app it is. */
    val running: Boolean? = null,
    /** open, multi (several steps), keys, toggle (mic / sound mute), volume (slider), output (sound output), display, power, info. */
    val kind: String = "open",
    /** What the PC says about it now: the sound output playing, "37%", the song… */
    val detail: String? = null,
    /** The picture to draw when it has none of its own: lock, power, speaker, headphones, layers, clock, music, gauge… */
    val symbol: String? = null,
    /** Pressed only on a second tap (power buttons). */
    val confirm: Boolean = false,
    /** info: clock, timer, stopwatch, cpu, memory, gpu, network, ping, disk, battery, uptime, music. */
    val tile: String? = null,
    /** On: a muted mic or sound (toggle, volume), the screen setting in use (display). Null: not known / not that kind. */
    val active: Boolean? = null,
    /** volume: the level 0–100 now. */
    val level: Int? = null,
    /** info "timer": how long it runs. */
    val seconds: Int? = null,
    /** The key's colour ("#RRGGBB"), or null for the usual. */
    val color: String? = null,
)

/** What a held-down button shows: its extra controls, and what its app is playing. */
@Serializable
data class PanelAnswer(
    val app: String = "",
    val controls: List<ControlInfo> = emptyList(),
    val media: MediaInfo? = null,
    /** The app's own volume, 0–100 (null when it makes no sound now). */
    val volume: Int? = null,
    /** The app is open on the PC (null: the PC can't tell which app it is). */
    val running: Boolean? = null,
    /** It has a window that can be closed from here. */
    val canClose: Boolean = false,
)

@Serializable
data class ControlInfo(
    val id: String,
    val label: String = "",
    /** play, pause, next, previous, volume-up, volume-down, volume-on, volume-off, mic, mic-off, headset-off, keys */
    val icon: String = "",
    /** On / off state when the PC knows it (muted, mic off); null for plain actions. */
    val active: Boolean? = null,
    /** The heading it is shown under ("Tools", "Edit"), or "" for none. */
    val group: String = "",
)

@Serializable
data class MediaInfo(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val playing: Boolean = false,
    val art: String? = null,
)

@Serializable
data class WakeTarget(val mac: String, val broadcast: String? = null, val wired: Boolean = true)

@Serializable
data class WakeAnswer(val targets: List<WakeTarget> = emptyList())

@Serializable
data class PairAnswer(val token: String, val pc: String = "")

@Serializable
data class ErrorAnswer(val error: String? = null)

/** A PC this phone is paired with, kept on the phone with its last known deck (shown at once, even while it is off). */
@Serializable
data class SavedPc(
    val name: String,
    val hosts: List<String>,
    val port: Int,
    /** Its certificate's SHA-256 (base64url): the app talks only to that certificate. Also the PC's id here. */
    val fingerprint: String,
    val token: String,
    val wake: List<WakeTarget> = emptyList(),
    val deck: DeckAnswer? = null,
    /** A name given on this phone (two PCs can have the same name). */
    val nickname: String? = null,
) {
    /** The name shown: the phone's own for it, or the PC's. */
    val shown: String get() = nickname?.takeIf { it.isNotBlank() } ?: name
}

const val DEFAULT_PORT = 47830

/** The PC no longer knows this phone (it was removed there): pair again. */
class NotPairedException : IOException("This phone isn't paired with that PC any more.")

/** The PC answered, with an error to show as it is. */
class PcException(message: String) : IOException(message)

/** No address of the PC answered. */
class UnreachableException : IOException("Can't reach the PC.")
