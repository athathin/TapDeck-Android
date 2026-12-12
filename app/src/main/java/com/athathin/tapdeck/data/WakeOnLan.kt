package com.athathin.tapdeck.data

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Wake-on-LAN: the "magic packet" that wakes a sleeping PC: six bytes of FF, then the network card's hardware address sixteen
 * times, broadcast on the home network. The PC's network card must allow it ("Wake on Magic Packet"); a PC on Wi-Fi rarely wakes.
 */
object WakeOnLan {
    /** The packet for a hardware address of 12 hex digits (with or without ":" or "-"), or null when it isn't one. */
    fun magicPacket(mac: String): ByteArray? {
        val hex = mac.filter { it.isLetterOrDigit() }
        if (hex.length != 12 || !hex.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }) return null
        val address = ByteArray(6) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        return ByteArray(6) { 0xFF.toByte() } + ByteArray(16 * 6) { address[it % 6] }
    }

    /** Sends it for every card of the PC, a few times, on the usual ports. Blocking: call off the main thread. */
    fun send(targets: List<WakeTarget>): Boolean {
        val packets = targets.mapNotNull { t -> magicPacket(t.mac)?.let { it to t.broadcast } }
        if (packets.isEmpty()) return false

        val destinations = (packets.mapNotNull { it.second } + "255.255.255.255").distinct()
            .mapNotNull { runCatching { InetAddress.getByName(it) }.getOrNull() }

        var sent = false
        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                repeat(3) {
                    for ((packet, _) in packets) for (to in destinations) for (port in intArrayOf(9, 7)) {
                        if (runCatching { socket.send(DatagramPacket(packet, packet.size, to, port)) }.isSuccess) sent = true
                    }
                    Thread.sleep(150)
                }
            }
        }
        return sent
    }
}
