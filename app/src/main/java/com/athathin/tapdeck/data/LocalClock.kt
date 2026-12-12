package com.athathin.tapdeck.data

/**
 * A timer or stopwatch tile, counted on the phone (it works while the PC is off). Times are milliseconds of
 * SystemClock.elapsedRealtime(), so changing the phone's clock doesn't move it.
 */
data class LocalClock(
    /** When it was last started; null while stopped. */
    val runningSince: Long? = null,
    /** The time counted before that start. */
    val before: Long = 0,
) {
    val running: Boolean get() = runningSince != null

    fun elapsed(now: Long): Long = before + (runningSince?.let { (now - it).coerceAtLeast(0) } ?: 0)

    /** Started when stopped, stopped (keeping its time) when running. */
    fun toggled(now: Long): LocalClock = if (runningSince != null) LocalClock(null, elapsed(now)) else copy(runningSince = now)

    /** A timer of [totalMs] whose time is up. */
    fun finished(now: Long, totalMs: Long): Boolean = running && elapsed(now) >= totalMs

    companion object {
        /** "4:59", "12:05", "1:02:03". */
        fun format(ms: Long, roundUp: Boolean): String {
            val seconds = if (roundUp) (ms.coerceAtLeast(0) + 999) / 1000 else ms.coerceAtLeast(0) / 1000
            val h = seconds / 3600
            val m = seconds % 3600 / 60
            val s = seconds % 60
            return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
        }
    }
}
