package org.hcc.history

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class FeastsTest {
    @Test fun westernEaster2026() = assertArrayEquals(intArrayOf(4, 5), Feasts.westernEaster(2026))
    @Test fun westernEaster2027() = assertArrayEquals(intArrayOf(3, 28), Feasts.westernEaster(2027))
    @Test fun pascha2026() = assertArrayEquals(intArrayOf(4, 12), Feasts.orthodoxEaster(2026))
    @Test fun pascha2027() = assertArrayEquals(intArrayOf(5, 2), Feasts.orthodoxEaster(2027))
    @Test fun sameEaster2025() = assertArrayEquals(Feasts.westernEaster(2025), Feasts.orthodoxEaster(2025))
}
