package org.hcc.history

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The 2027 redesign's shell: five tabs in order, the liturgical colour, and a picture of each tab in both themes (build/redesign-*.png). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class RedesignTest {
    @get:Rule val rule = createAndroidComposeRule<NativeActivity>()

    @Test fun liturgicalColours() {
        org.junit.Assert.assertEquals("Advent", Liturgy.of(OfficeCal.day(2026, 12, 17)).first)
        org.junit.Assert.assertEquals("Christmas", Liturgy.of(OfficeCal.day(2026, 12, 26)).first)
        org.junit.Assert.assertEquals("Lent", Liturgy.of(OfficeCal.day(2027, 3, 3)).first)
        org.junit.Assert.assertEquals("Pentecost", Liturgy.of(OfficeCal.day(2027, 5, 16)).first)
        org.junit.Assert.assertEquals("Ordinary Time", Liturgy.of(OfficeCal.day(2027, 7, 14)).first)
    }

    private fun shot(name: String) {
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(bmp)) }
        java.io.File("build/shots").mkdirs()
        java.io.File("build/shots/$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun pictures() {
        for (t in listOf("night", "light")) {
            rule.runOnUiThread { Look.set(rule.activity, theme = t) }
            for (tab in listOf("Today", "Pray", "Bible", "Explore", "You")) {
                rule.onAllNodes(hasText(L10n.tr(rule.activity, tab)) and hasClickAction()).onFirst().performClick()
                shot("$t-${tab.lowercase()}")
            }
        }
        // the mini-player above the tab bar, and the full player behind it
        rule.runOnUiThread { Look.set(rule.activity, theme = "night")
            ReadAloud.queue = ReadAloud.Queue(listOf(arrayOf("John 1:1", "In the beginning was the Word, and the Word was with God, and the Word was God."), arrayOf("John 1:2", "The same was in the beginning with God.")))
            ReadAloud.at.intValue = 0; ReadAloud.on.value = true }
        shot("night-miniplayer")
        rule.onAllNodes(hasText("John 1:1") and hasClickAction()).onFirst().performClick()
        shot("night-player")
        rule.runOnUiThread { ReadAloud.on.value = false }
        rule.activity.onBackPressedDispatcher.let { b -> rule.runOnUiThread { b.onBackPressed() } }
        // the pages opened from the tabs: calendar, settings, a season and search
        for (h in listOf("ref-calendar", "ref-settings", "vol-vi", "search", "ref-timeline", "iv-2", "ref-counter")) {
            rule.runOnUiThread { rule.activity.incoming.value = h }; rule.waitForIdle()
            shot("night-" + h.removePrefix("ref-"))
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle()
        }
        // a season's People tab, and the timeline with an event picked
        rule.runOnUiThread { rule.activity.incoming.value = "vol-vi" }; rule.waitForIdle()
        rule.onAllNodes(hasText(L10n.tr(rule.activity, "People")) and hasClickAction()).onFirst().performClick(); shot("night-season-people")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle()
        rule.runOnUiThread { rule.activity.incoming.value = "ref-timeline" }; rule.waitForIdle()
        rule.onAllNodes(hasText("Crucifixion", substring = true) and hasClickAction()).onFirst().performClick(); shot("night-timeline-picked")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle()
        rule.runOnUiThread { Look.set(rule.activity, theme = "auto") }
    }
}
