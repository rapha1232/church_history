package org.hcc.history
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The daily readings: the Orthodox port was checked day by day against js/bible.js for 2025–2027; these days pin it. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35])
class LectTest {
    @Test fun days() {
        val c = RuntimeEnvironment.getApplication()
        val o = Lect.day(c, "orth", OfficeCal.day(2025, 4, 12))!!
        assertEquals("Lazarus Saturday", o.title)
        assertEquals(listOf("Heb 12.28-13.8", "John 11.1-45"), o.rows.map { it.second })
        assertEquals("1 Kings 17:8", Lect.ref("3 Kgs 17.8"))
        val k = Lect.day(c, "cath", OfficeCal.day(2026, 12, 14))!!
        assertTrue(k.rows.any { it.second.startsWith("Matthew 21") })
        assertTrue(Lect.day(c, "maro", OfficeCal.day(2026, 12, 14))!!.rows.isNotEmpty())
        assertTrue(Lect.day(c, "bcp", OfficeCal.day(2026, 12, 14))!!.rows.any { it.second.startsWith("Isa") })
    }
}
