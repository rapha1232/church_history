package org.hcc.history

import java.util.Calendar
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class FeastsTest {
    @Test fun westernEaster2026() = assertArrayEquals(intArrayOf(4, 5), Feasts.westernEaster(2026))
    @Test fun westernEaster2027() = assertArrayEquals(intArrayOf(3, 28), Feasts.westernEaster(2027))
    @Test fun pascha2026() = assertArrayEquals(intArrayOf(4, 12), Feasts.orthodoxEaster(2026))
    @Test fun pascha2027() = assertArrayEquals(intArrayOf(5, 2), Feasts.orthodoxEaster(2027))
    private fun md(k: Calendar) = intArrayOf(k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH))
    // Coptic and Ethiopian: Timkat (Tobi/Tir 11) is 19 January, or 20 January in the year after a 12 September New Year
    @Test fun timkat2025() = assertArrayEquals(intArrayOf(1, 19), md(Feasts.alex(2024, 5, 11, false)))
    @Test fun timkat2024() = assertArrayEquals(intArrayOf(1, 20), md(Feasts.alex(2023, 5, 11, false)))
    // the Nativity stays on 7 January (25 December Julian) either way
    @Test fun genna2024() = assertArrayEquals(intArrayOf(1, 7), md(Feasts.alex(2023, 4, 29, true)))
    @Test fun nayrouz2023() = assertArrayEquals(intArrayOf(9, 12), md(Feasts.alex(2023, 1, 1, false)))
    // Armenian: the Sunday nearest 15 August 2026 is 16 August
    @Test fun nearSunday() = assertArrayEquals(intArrayOf(8, 16), md(Feasts.movable(2026, "NEAR", "8-15")))
    @Test fun sameEaster2025() = assertArrayEquals(Feasts.westernEaster(2025), Feasts.orthodoxEaster(2025))
}
