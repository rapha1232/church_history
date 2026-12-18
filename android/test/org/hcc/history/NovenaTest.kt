package org.hcc.history

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/** The Christmas novena (16–24 December) on Today and Pray, and the calendar's colour legend (pictures in build/shots/novena-*.png). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1400dp")
class NovenaTest {
    @get:Rule val rule = createAndroidComposeRule<NativeActivity>()
    private fun day(m: Int, d: Int) = Prayers.novenaDay(Calendar.getInstance().apply { set(2026, m, d) })
    private fun has(t: String) = rule.onAllNodes(hasText(t, substring = true)).fetchSemanticsNodes().isNotEmpty()
    private fun go(h: String) { rule.runOnUiThread { rule.activity.incoming.value = h }; rule.waitForIdle() }
    private fun shot(name: String) {
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(bmp)) }
        java.io.File("build/shots").mkdirs()
        java.io.File("build/shots/$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun days() {
        assertNull(day(Calendar.DECEMBER, 15)); assertEquals(1, day(Calendar.DECEMBER, 16)); assertEquals(9, day(Calendar.DECEMBER, 24)); assertNull(day(Calendar.DECEMBER, 25)); assertNull(day(Calendar.JUNE, 20))
        (1..9).forEach { assertTrue(Prayers.novena(rule.activity, it)!!.startsWith("O ")) }
    }

    @Test fun readings() {
        val c = rule.activity
        val n = { m: Int, d: Int -> Lect.novena(c, OfficeCal.day(2026, m, d)).associate { it.first to it.second.map { r -> r.second } } }
        assertEquals("Gen 3:9–19", n(12, 15)["Maronite novena (Tes3awiye)"]!![0]); assertNull(n(12, 15)["Roman novena Mass"])
        assertEquals(listOf("Jer 23:5–8", "Ps 72:1, 12–13, 18–19", "Mt 1:18–24"), n(12, 18)["Roman novena Mass"])
        assertNull(n(12, 20)["Roman novena Mass"]) // a Sunday keeps the Sunday's readings
        assertEquals(setOf("Roman novena Mass"), n(12, 24).keys); assertTrue(n(12, 25).isEmpty()); assertTrue(n(11, 18).isEmpty())
        // every reference opens in the reader's Bible
        listOf(2026, 2027).flatMap { y -> (15..24).flatMap { Lect.novena(c, OfficeCal.day(y, 12, it)) } }.flatMap { it.second }
            .forEach { (_, r) -> assertTrue(r, Office.read(c, Lect.ref(r), "")?.verses?.isNotEmpty() == true) }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun screens() {
        val d = Prayers.novenaDay()
        if (d != null) {
            assertTrue(has("Christmas novena · Day $d of 9")); shot("novena-today")
            go("prayers"); assertTrue(has(Prayers.novena(rule.activity, d)!!.take(30))); shot("novena-pray")
        }
        if (Lect.novena(rule.activity, OfficeCal.today()).isNotEmpty()) { go("ref-readings"); assertTrue(has("CHRISTMAS NOVENA")); shot("novena-readings") }
        go("ref-calendar"); assertTrue(has("Gaudete and Laetare Sundays")); shot("novena-calendar")
    }
}
