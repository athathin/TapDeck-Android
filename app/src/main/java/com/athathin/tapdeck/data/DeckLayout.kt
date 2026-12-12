package com.athathin.tapdeck.data

/**
 * Where each slot of the PC's grid goes on the phone's screen. The grid is shown as it is, except on a screen taller than wide
 * with a grid wider than tall (a 5 × 3 deck on a phone held upright): then it is turned into [rows] columns, keeping the
 * reading order (left to right, top to bottom), so the keys stay big.
 */
data class DeckLayout(val columns: Int, val rows: Int, val cells: List<DeckButton?>) {
    val isEmpty get() = cells.all { it == null }

    companion object {
        /** The layout of one page ([page] = its id; null = every button, for a PC from before pages). */
        fun of(deck: DeckAnswer, portrait: Boolean, page: String? = null): DeckLayout {
            val columns = deck.columns.coerceIn(1, 8)
            val rows = deck.rows.coerceIn(1, 8)
            val inOrder = MutableList<DeckButton?>(columns * rows) { null }
            for (b in deck.buttons) {
                if (page != null && b.page != page) continue
                if (b.row in 0 until rows && b.column in 0 until columns) inOrder[b.row * columns + b.column] = b
            }

            return if (portrait && columns > rows) DeckLayout(rows, columns, inOrder) else DeckLayout(columns, rows, inOrder)
        }
    }
}
