package com.athathin.tapdeck

import com.athathin.tapdeck.data.DeckAnswer
import com.athathin.tapdeck.data.DeckButton
import com.athathin.tapdeck.data.DeckLayout
import com.athathin.tapdeck.data.LocalClock
import com.athathin.tapdeck.data.json
import com.athathin.tapdeck.data.PairingLink
import com.athathin.tapdeck.data.WakeOnLan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {
    private val fp = "6ass7Xl9qYq1W7xcErbz9-8e4owe3CUlxsog8n-x5Ts"

    @Test
    fun parsesThePcsPairingLink() {
        // exactly as TapDeck for Windows writes it (Protocol.PairingLink)
        val link = PairingLink.parse("tapdeck://pair?v=1&pc=MY%20PC&hosts=192.168.1.2%2C10.0.0.3&port=47830&fp=$fp&s=abc_-1")
        assertNotNull(link)
        assertEquals("MY PC", link!!.pc)
        assertEquals(listOf("192.168.1.2", "10.0.0.3"), link.hosts)
        assertEquals(47830, link.port)
        assertEquals(fp, link.fingerprint)
        assertEquals("abc_-1", link.secret)
    }

    @Test
    fun refusesOtherLinks() {
        assertNull(PairingLink.parse("gamedeck://pair?v=1&pc=X&hosts=1.2.3.4&port=47820&fp=$fp&s=a"))
        assertNull(PairingLink.parse("tapdeck://pair?v=2&pc=X&hosts=1.2.3.4&port=47830&fp=$fp&s=a"))
        assertNull(PairingLink.parse("tapdeck://pair?v=1&pc=X&hosts=&port=47830&fp=$fp&s=a"))
        assertNull(PairingLink.parse("tapdeck://pair?v=1&pc=X&hosts=1.2.3.4&port=47830&fp=short&s=a"))
        assertNull(PairingLink.parse(null))
    }

    private val deck = DeckAnswer(
        columns = 5, rows = 3,
        buttons = listOf(DeckButton("a", 0, 0), DeckButton("b", 0, 4), DeckButton("c", 2, 1), DeckButton("off", 3, 0)),
    )

    @Test
    fun landscapeKeepsTheGrid() {
        val layout = DeckLayout.of(deck, portrait = false)
        assertEquals(5, layout.columns)
        assertEquals(3, layout.rows)
        assertEquals("b", layout.cells[4]?.id)
        assertEquals("c", layout.cells[2 * 5 + 1]?.id)
        assertEquals(3, layout.cells.count { it != null })   // the one outside the grid isn't shown
    }

    @Test
    fun portraitTurnsAWideGridKeepingReadingOrder() {
        val layout = DeckLayout.of(deck, portrait = true)
        assertEquals(3, layout.columns)
        assertEquals(5, layout.rows)
        assertEquals("a", layout.cells[0]?.id)
        assertEquals("b", layout.cells[4]?.id)    // 5th in reading order: row 2, column 2 on the phone
        assertEquals("c", layout.cells[11]?.id)
    }

    @Test
    fun portraitKeepsATallGrid() {
        val layout = DeckLayout.of(DeckAnswer(columns = 2, rows = 4), portrait = true)
        assertEquals(2, layout.columns)
        assertEquals(4, layout.rows)
    }

    @Test
    fun aPageShowsOnlyItsOwnButtons() {
        val paged = DeckAnswer(
            columns = 2, rows = 1,
            buttons = listOf(DeckButton("a", 0, 0, page = "p1"), DeckButton("b", 0, 0, page = "p2"), DeckButton("c", 0, 1, page = "p2")),
        )
        assertEquals(listOf("a", null), DeckLayout.of(paged, portrait = false, page = "p1").cells.map { it?.id })
        assertEquals(listOf("b", "c"), DeckLayout.of(paged, portrait = false, page = "p2").cells.map { it?.id })
        assertEquals(true, DeckLayout.of(paged, portrait = false, page = "p3").isEmpty)
    }

    @Test
    fun aDeckFromAPcWithoutPagesStillReads() {
        val old = com.athathin.tapdeck.data.json.decodeFromString<DeckAnswer>(
            """{"revision":4,"columns":5,"rows":3,"buttons":[{"id":"x","row":0,"column":1,"label":"Notepad","icon":null,"controls":0}]}""")
        assertEquals(0, old.pages.size)
        assertNull(old.buttons[0].running)
        assertEquals("x", DeckLayout.of(old, portrait = false).cells[1]?.id)
    }

    @Test
    fun readsTheNewKindsOfButton() {
        val deck = com.athathin.tapdeck.data.json.decodeFromString<DeckAnswer>(
            """{"revision":2,"state":5,"columns":2,"rows":1,"pages":[{"id":"main","name":"Main"}],"buttons":[
               {"id":"p","page":"main","row":0,"column":0,"label":"Shut down","kind":"power","symbol":"power","confirm":true},
               {"id":"t","page":"main","row":0,"column":1,"label":"CPU","kind":"info","tile":"cpu","detail":"37%","running":null}]}""")
        assertEquals("power", deck.buttons[0].kind)
        assertEquals(true, deck.buttons[0].confirm)
        assertEquals("37%", deck.buttons[1].detail)
        assertEquals("cpu", deck.buttons[1].tile)
    }

    @Test
    fun aNicknameIsShownInsteadOfTheName() {
        val pc = com.athathin.tapdeck.data.SavedPc("ATHATHIN", listOf("192.168.1.5"), 47830, fp, "t")
        assertEquals("ATHATHIN", pc.shown)
        assertEquals("Laptop", pc.copy(nickname = "Laptop").shown)
        assertEquals("ATHATHIN", pc.copy(nickname = " ").shown)
    }

    @Test
    fun magicPacket() {
        val packet = WakeOnLan.magicPacket("D8:5E:D3:8D:09:45")!!
        assertEquals(102, packet.size)
        assertEquals(0xFF.toByte(), packet[0])
        assertEquals(0xD8.toByte(), packet[6])
        assertEquals(0x45.toByte(), packet[101])
        assertNull(WakeOnLan.magicPacket("nope"))
    }

    @Test
    fun timerAndStopwatchCountOnlyWhileRunning() {
        var c = LocalClock().toggled(1_000)          // started at 1 s
        assertEquals(4_000L, c.elapsed(5_000))
        c = c.toggled(5_000)                         // paused at 5 s
        assertEquals(4_000L, c.elapsed(60_000))
        c = c.toggled(60_000)                        // going again
        assertEquals(5_000L, c.elapsed(61_000))
        assertEquals(false, c.finished(61_000, 10_000))
        assertEquals(true, c.finished(66_000, 10_000))
        assertEquals("5:00", LocalClock.format(299_001, roundUp = true))
        assertEquals("4:59", LocalClock.format(299_999, roundUp = false))
        assertEquals("1:02:03", LocalClock.format(3_723_000, roundUp = false))
        assertEquals("0:00", LocalClock.format(-5, roundUp = true))
    }

    @Test
    fun newButtonFieldsAreRead() {
        val deck = json.decodeFromString<DeckAnswer>(
            """{"buttons":[{"id":"a","row":0,"column":0,"kind":"volume","level":42,"active":true,"color":"#FF6B6B"},
               {"id":"b","row":0,"column":1,"kind":"info","tile":"timer","seconds":300}]}""")
        assertEquals(42, deck.buttons[0].level)
        assertEquals(true, deck.buttons[0].active)
        assertEquals("#FF6B6B", deck.buttons[0].color)
        assertEquals(300, deck.buttons[1].seconds)
        assertNull(deck.buttons[1].color)
    }
}
