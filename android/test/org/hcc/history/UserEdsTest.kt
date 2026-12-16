package org.hcc.history

import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])   // the release build runs Java 17; SDK 36 needs 21
class UserEdsTest {
    @Test fun parsesAllThreeFormatsAndReads() {
        val c = ApplicationProvider.getApplicationContext<android.content.Context>()
        val a = UserEds.parse(c, JSONArray("""[{"book":"Genesis","chapters":[{"chapter":1,"verses":[{"verse":2,"text":" B "},{"verse":1,"text":"A"}]}]}]"""))
        val b = UserEds.parse(c, JSONObject("""{"books":[{"name":"I John","chapters":[{"chapter":"1","verses":[{"verse":"1","text":"X"}]}]}]}"""))
        val d = UserEds.parse(c, JSONObject("""{"Psalm":{"23":{"1":"The Lord"}},"Nowhere":{"1":{"1":"x"}}}"""))
        assertEquals(listOf("GEN"), a.keys.toList()); assertEquals(listOf("1JO"), b.keys.toList()); assertEquals(listOf("PSA"), d.keys.toList())
        val e = UserEds.add(c, "Mine", "MN", a + d)
        assertEquals(e.id, Bible.editions(c).last().id)
        assertEquals(listOf("A", "B"), UserEds.chapter(c, e.id, "GEN", 1)!!.map { it.text })
        // the widgets offer it, with the verse of the day in its words where it has the verse
        assertEquals(true, Widgets.editions(c).any { it[0] == e.id })
        assertEquals("A", (0 until Widgets.verses(c).length()).map { Widgets.verses(c).getJSONObject(it) }.first { it.optString("r") == "Genesis 1:1" }.optJSONObject("x")?.optString(e.id))
        UserEds.remove(c, e.id); assertEquals(0, UserEds.list(c).size)
        assertEquals(false, Widgets.editions(c).any { it[0] == e.id })
    }
}
