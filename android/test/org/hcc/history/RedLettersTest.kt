package org.hcc.history

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.AnnotatedString
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Words of Jesus in red" colours Christ's words, in every edition and in one the reader adds. Needs the assets: run scripts/prepare_assets.py first. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class RedLettersTest {
    @get:Rule val rule = createAndroidComposeRule<NativeActivity>()

    /** Opens Matthew 5 (or the chapter given) in an edition, with red letters on or off, and returns the red words. */
    private fun open(ed: String, red: Boolean = true, b: String = "MAT", ch: Int = 5): String {
        rule.activity.getSharedPreferences("bible", 0).edit().putBoolean("red", red).putString("ed", ed).putString("b", b).putInt("c", ch).commit()
        rule.activityRule.scenario.recreate(); rule.waitForIdle()   // the reader keeps its place while open
        rule.runOnUiThread { rule.activity.incoming.value = "bible" }; rule.waitForIdle()
        if (red) try { rule.waitUntil(5000) { redWords().isNotEmpty() } } catch (_: Throwable) {}   // the chapter loads off the main thread
        return redWords()
    }
    private fun redWords() = all(rule.onNode(isRoot()).fetchSemanticsNode()).flatMap { s -> s.spanStyles.filter { it.item.color == Color(0xFFA8261C) || it.item.color == Color(0xFFF08F7C) }.map { s.text.substring(it.start, it.end) } }.joinToString("|")
    private fun all(n: SemanticsNode): List<AnnotatedString> = n.config.getOrElse(SemanticsProperties.Text) { emptyList() } + n.children.flatMap { all(it) }

    @Test fun toggleFromTheMenu() {
        assertEquals("", open("web", red = false))
        rule.onNode(androidx.compose.ui.test.hasContentDescription("More") and androidx.compose.ui.test.hasClickAction()).performClick(); rule.waitForIdle()   // the tools menu in the reader's header
        rule.onNode(hasText("Words of Jesus in red", substring = true)).performClick(); rule.waitForIdle()
        assertTrue(redWords(), redWords().contains("Blessed are the poor in spirit"))
    }
    @Test fun marked() {
        assertTrue(open("web").contains("Blessed are the poor in spirit"))
        assertTrue(open("kjv").contains("Blessed are the poor in spirit"))
        assertTrue(open("kjva").contains("Blessed are the poor in spirit"))
    }
    @Test fun borrowed() {
        assertTrue(open("bsb").contains("“Blessed are the poor in spirit, for theirs is the kingdom of heaven."))
        assertTrue(open("dra").contains("Blessed are the poor in spirit: for theirs is the kingdom of heaven."))
        // a verse Jesus speaks in part: the quotation, not the narration
        val r = open("bsb", b = "LUK", ch = 23)
        assertTrue(r, r.contains("“Father, forgive them, for they do not know what they are doing.”")); assertTrue(r, !r.contains("Then Jesus said"))
    }
    @Test fun uploaded() {
        val books = UserEds.parse(rule.activity, JSONArray("""[{"book":"Matthew","chapters":[{"chapter":5,"verses":[{"verse":1,"text":"Seeing the crowds, he went up the mountain."},{"verse":3,"text":"Happy are the humble in spirit, the kingdom of heaven is theirs."}]}]}]"""))
        val e = UserEds.add(rule.activity, "Mine", "MN", books)
        try { val r = open(e.id); assertEquals("Happy are the humble in spirit, the kingdom of heaven is theirs.", r) } finally { UserEds.remove(rule.activity, e.id) }
    }
    /** Pictures of Matthew 5 with red letters, day and night, for a look by eye (build/red-*.png). */
    @Test @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE) fun pictures() {
        for (t in listOf("light", "night")) {
            rule.runOnUiThread { Look.set(rule.activity, theme = t) }; open("bsb")
            val v = rule.activity.window.decorView; val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888); rule.runOnUiThread { v.draw(android.graphics.Canvas(bmp)) }
            java.io.File("build/red-$t.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        rule.runOnUiThread { Look.set(rule.activity, theme = "auto") }
    }
    @Test fun borrowedRanges() {
        val web = "Jesus said, “Father, forgive them.” They cast lots."
        assertEquals("[[12,35]]", borrowedRed(JSONArray("[[12,35]]"), web, "Jesus said, “Father, forgive them.” They cast lots.").toString())
        assertEquals(null, borrowedRed(JSONArray("[[12,35]]"), web, "And Jesus said: Father, forgive them. They cast lots."))
        assertEquals("[[0,5]]", borrowedRed(JSONArray("[[1,9]]"), "“Go home.", "Allez").toString())
    }
}
