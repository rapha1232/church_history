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

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun screens() {
        val d = Prayers.novenaDay()
        if (d != null) {
            assertTrue(has("Christmas novena · Day $d of 9")); shot("novena-today")
            go("prayers"); assertTrue(has(Prayers.novena(rule.activity, d)!!.take(30))); shot("novena-pray")
        }
        go("ref-calendar"); assertTrue(has("Gaudete and Laetare Sundays")); shot("novena-calendar")
    }
}
