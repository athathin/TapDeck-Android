package com.athathin.tapdeck.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException

/**
 * Talking to TapDeck on one paired PC. Every call goes over TLS to the pinned certificate with the phone's token. When the
 * address that worked last doesn't answer, the network is asked where the PC is, then its other known addresses are tried.
 */
class TapDeckApi(private val pc: SavedPc, private val onHostsChanged: (List<String>) -> Unit) {
    private val http: OkHttpClient = PinnedTrustManager.client(pc.fingerprint)
    // the deck is asked for with ?wait=: the PC holds the answer up to 25 s, until the deck changes
    private val longPoll: OkHttpClient = http.newBuilder().readTimeout(java.time.Duration.ofSeconds(40)).build()
    @Volatile
    private var hosts = pc.hosts

    /** The deck (all pages); with [waitFor] the PC answers when it changes, or when an app opens or closes after [state]. */
    suspend fun deck(waitFor: Long?, state: Long? = null): DeckAnswer =
        json.decodeFromString(call(
            "/api/deck?pages=1" + (if (waitFor == null) "" else "&wait=$waitFor") + (if (waitFor == null || state == null) "" else "&state=$state"),
            null, if (waitFor == null) http else longPoll,
        ))

    suspend fun icon(id: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("https://${hosts.first()}:${pc.port}/api/buttons/$id/icon")
            .header("Authorization", "Bearer ${pc.token}").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw PcException("No picture (${response.code})")
            response.body?.bytes() ?: throw PcException("No picture")
        }
    }

    /** Presses a button on the PC; throws [PcException] with the PC's words when it couldn't open it. */
    suspend fun press(id: String) {
        call("/api/buttons/$id/press", "{}", http)
    }

    /** Sets a volume slider's level (0–100). */
    suspend fun level(id: String, level: Int) {
        call("/api/buttons/$id/level", "{\"level\":${level.coerceIn(0, 100)}}", http)
    }

    suspend fun panel(id: String): PanelAnswer = json.decodeFromString(call("/api/buttons/$id/panel", null, http))

    /** Runs an extra control; the answer is the panel as it is afterwards. Throws [PcException] with the PC's words. */
    suspend fun control(id: String, controlId: String): PanelAnswer =
        json.decodeFromString(call("/api/buttons/$id/controls/$controlId", "{}", http))

    suspend fun art(id: String, key: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("https://${bracket(hosts.first())}:${pc.port}/api/buttons/$id/art?key=$key")
            .header("Authorization", "Bearer ${pc.token}").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw PcException("No picture (${response.code})")
            response.body?.bytes() ?: throw PcException("No picture")
        }
    }

    /** Asks the button's app to close (as its window's ✕ would); the answer is the panel afterwards. */
    suspend fun close(id: String): PanelAnswer = json.decodeFromString(call("/api/buttons/$id/close", "{}", http))

    suspend fun wakeTargets(): List<WakeTarget> = json.decodeFromString<WakeAnswer>(call("/api/wake", null, http)).targets

    suspend fun unpair() {
        call("/api/unpair", "{}", http)
    }

    private suspend fun call(path: String, body: String?, client: OkHttpClient): String = withContext(Dispatchers.IO) {
        val first = hosts.first()   // (another call may find the PC meanwhile and change it)
        try {
            send(client, first, path, body)
        } catch (e: IOException) {
            if (e is NotPairedException || e is PcException) throw e

            // asking first: an old address of a network that's gone takes seconds to give up on
            val found = discover(pc.port, timeoutMs = 1200, wanted = pc.fingerprint).firstOrNull { it.second.fingerprint == pc.fingerprint }?.first
            if (found != null && found != first) return@withContext send(client, found, path, body).also { remember(found) }
            for (other in hosts.filter { it != first }) {
                runCatching { return@withContext send(client, other, path, body).also { remember(other) } }
                    .onFailure { if (it is NotPairedException || it is PcException) throw it }
            }
            throw UnreachableException()
        }
    }

    private fun remember(host: String) {
        hosts = (listOf(host) + hosts.filter { it != host }).take(MAX_HOSTS)
        onHostsChanged(hosts)
    }

    private fun send(client: OkHttpClient, host: String, path: String, body: String?): String {
        val request = Request.Builder().url("https://${bracket(host)}:${pc.port}$path")
            .header("Authorization", "Bearer ${pc.token}")
            .apply { if (body != null) post(body.toRequestBody(JSON_TYPE)) }
            .build()

        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (response.code == 401) throw NotPairedException()
            if (!response.isSuccessful) {
                val message = runCatching { json.decodeFromString<ErrorAnswer>(text).error }.getOrNull()
                throw PcException(message ?: "TapDeck on the PC answered with an error (${response.code}).")
            }
            return text
        }
    }

    companion object {
        /** Addresses kept for the PC: a hotspot gives it a new one each time, old ones mustn't pile up. */
        private const val MAX_HOSTS = 4
        private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun bracket(host: String) = if (host.contains(':') && !host.startsWith("[")) "[$host]" else host

        /** Pairs with the PC from the QR code: the first of its addresses that answers, pinned to the QR code's certificate. */
        suspend fun pair(link: PairingLink, deviceName: String): SavedPc = withContext(Dispatchers.IO) {
            val client = PinnedTrustManager.client(link.fingerprint)
            var lastError: IOException = UnreachableException()

            for (host in link.hosts) {
                try {
                    val answer = postPair(client, host, link.port, PairRequest(deviceName, secret = link.secret))
                    return@withContext SavedPc(answer.pc.ifEmpty { link.pc }, listOf(host) + link.hosts.filter { it != host },
                                               link.port, link.fingerprint, answer.token)
                } catch (e: PcException) {
                    throw e   // the PC answered: its other addresses would say the same
                } catch (e: IOException) {
                    lastError = e
                }
            }
            throw if (lastError is UnreachableException) lastError else UnreachableException()
        }

        /**
         * Pairs by the six-digit code with a PC found on the network (or typed by address). Its certificate is the one it shows
         * now ("trust on first use"): from then on the app talks only to that certificate.
         */
        suspend fun pairWithCode(host: String, port: Int, code: String, deviceName: String): SavedPc = withContext(Dispatchers.IO) {
            val firstLook = PinnedTrustManager(null)
            val info = try {
                PinnedTrustManager.client(firstLook).newCall(Request.Builder().url("https://${bracket(host)}:$port/api/info").build())
                    .execute().use { json.decodeFromString<PcInfo>(it.body?.string().orEmpty()) }
            } catch (e: IOException) {
                throw UnreachableException()
            } catch (e: Exception) {
                throw PcException("That address isn't TapDeck on a PC.")
            }
            val fingerprint = firstLook.seen
            if (info.app != "TapDeck" || fingerprint == null) throw PcException("That address isn't TapDeck on a PC.")

            val answer = postPair(PinnedTrustManager.client(fingerprint), host, port, PairRequest(deviceName, code = code))
            SavedPc(answer.pc.ifEmpty { info.pc }, listOf(host), port, fingerprint, answer.token)
        }

        private fun postPair(client: OkHttpClient, host: String, port: Int, body: PairRequest): PairAnswer {
            val request = Request.Builder().url("https://${bracket(host)}:$port/api/pair")
                .post(json.encodeToString(body).toRequestBody(JSON_TYPE)).build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { json.decodeFromString<ErrorAnswer>(text).error }.getOrNull()
                    throw PcException(message ?: "Pairing didn't work (${response.code}).")
                }
                return json.decodeFromString(text)
            }
        }

        /**
         * "Where is TapDeck?": a broadcast on the home network; every TapDeck answers with its info. The address is only a hint:
         * connections are still checked against the pinned certificate. Stops early once the PC
         * with the fingerprint [wanted] answered. Blocking.
         */
        fun discover(port: Int = DEFAULT_PORT, timeoutMs: Int = 1500, wanted: String? = null): List<Pair<String, PcInfo>> {
            val found = linkedMapOf<String, Pair<String, PcInfo>>()
            try {
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.soTimeout = 300
                    val message = "TapDeck-Discover-1".toByteArray()
                    val everywhere = broadcasts()
                    val deadline = System.currentTimeMillis() + timeoutMs
                    var nextSend = 0L
                    val buffer = ByteArray(2048)
                    while (System.currentTimeMillis() < deadline) {
                        // sent a few times: a single UDP packet can get lost on Wi-Fi
                        if (System.currentTimeMillis() >= nextSend) {
                            for (to in everywhere) runCatching { socket.send(DatagramPacket(message, message.size, to, port)) }
                            nextSend = System.currentTimeMillis() + 500
                        }
                        try {
                            val packet = DatagramPacket(buffer, buffer.size)
                            socket.receive(packet)
                            val info = runCatching { json.decodeFromString<PcInfo>(String(packet.data, 0, packet.length)) }.getOrNull()
                            val host = packet.address.hostAddress
                            if (info?.app == "TapDeck" && host != null) {
                                found[info.fingerprint ?: host] = host to info
                                if (wanted != null && info.fingerprint == wanted) break
                            }
                        } catch (_: SocketTimeoutException) {
                        }
                    }
                }
            } catch (_: IOException) {
            }
            return found.values.toList()
        }

        /**
         * Where to ask: the broadcast address of every local network the phone is on. 255.255.255.255 alone isn't enough: with the
         * phone's own hotspot on, Android sends it out over mobile data, and the PC on the hotspot never hears it.
         */
        private fun broadcasts(): List<InetAddress> {
            val local = runCatching {
                NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
                    .flatMap { nic -> nic.interfaceAddresses.mapNotNull { it.broadcast } }
            }.getOrDefault(emptyList())
            return (local + InetAddress.getByName("255.255.255.255")).distinct()
        }
    }
}

@Serializable
private data class PairRequest(val device: String, val secret: String? = null, val code: String? = null)
