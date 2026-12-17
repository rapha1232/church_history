package org.hcc.history

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The calendar's fasting card, the Fasting page and a Father's works and feast days (pictures in build/shots/fast-*.png). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1400dp")
class FastingScreensTest {
    @get:Rule val rule = createAndroidComposeRule<NativeActivity>()

    private fun shot(name: String) {
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(bmp)) }
        java.io.File("build/shots").mkdirs()
        java.io.File("build/shots/$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun go(h: String) { rule.runOnUiThread { rule.activity.incoming.value = h }; rule.waitForIdle() }
    private fun back() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun pictures() {
        rule.runOnUiThread { Reader.put(rule.activity, "hcc.trad", "\"orthodox\""); Look.set(rule.activity, theme = "night") }
        go("ref-calendar")
        assertTrue(rule.onAllNodes(hasText("FASTING")).fetchSemanticsNodes().isNotEmpty())
        shot("fast-calendar"); back()
        go("ref-fasting")
        assertTrue(rule.onAllNodes(hasText("Orthodox (Old calendar)")).fetchSemanticsNodes().isNotEmpty())
        shot("fast-rules"); back()
        go("p-bede")
        assertTrue(rule.onAllNodes(hasText("WORKS")).fetchSemanticsNodes().isNotEmpty())
        assertTrue(rule.onAllNodes(hasText("FEAST DAYS")).fetchSemanticsNodes().isNotEmpty())
        assertTrue(rule.onAllNodes(hasText("Ecclesiastical History of the English People (731)", substring = true)).fetchSemanticsNodes().isNotEmpty())
    }
}
