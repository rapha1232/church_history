package org.hcc.history

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Text looked up from another app, launcher shortcuts, study files opened from other apps, and the ready-made studies. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NativeFeelTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun lookUp() {
        val ref = NativeActivity.route(c, Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_PROCESS_TEXT, "John 3:16"))!!
        assertTrue(ref, ref.startsWith("bible~") && ref.endsWith("~JOH~3~16"))
        assertEquals("search~Nicaea", NativeActivity.route(c, Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_PROCESS_TEXT, " Nicaea ")))
        assertEquals("library", NativeActivity.route(c, Intent().putExtra("hash", "continue")))   // nothing read yet
        assertEquals("ref-readings", NativeActivity.route(c, Intent().putExtra("hash", "ref-readings")))
    }

    private fun study(title: String) = JSONObject().put("app", "church-history").put("kind", "study").put("v", 1).put("study", JSONObject().put("title", title)
        .put("sides", JSONArray().put(JSONObject().put("label", "For").put("items", JSONArray().put(JSONObject().put("id", "a").put("type", "note").put("title", "A"))))
            .put(JSONObject().put("label", "Against").put("items", JSONArray().put(JSONObject().put("id", "b").put("type", "note").put("title", "B").put("answers", "a"))))))

    @Test fun importFiles() {
        val one = StudyStore.fromFile(study("Baptism").toString().toByteArray(), "baptism.study.json")
        assertEquals(1, one.size)
        val id = StudyStore.add(c, one[0].first, one[0].second)
        StudyStore.add(c, one[0].first, one[0].second)   // the same file again replaces, not copies
        val list = StudyStore.list(StudyStore.load(c)).filter { it.optString("title") == "Baptism" }
        assertEquals(1, list.size); assertEquals(id, list[0].optString("id"))
        // the answer link follows the items' new ids
        val sides = list[0].getJSONArray("sides")
        assertEquals(sides.getJSONObject(0).getJSONArray("items").getJSONObject(0).getString("id"), sides.getJSONObject(1).getJSONArray("items").getJSONObject(0).getString("answers"))

        val zip = java.io.ByteArrayOutputStream().also { o -> java.util.zip.ZipOutputStream(o).use { z ->
            listOf("Papacy", "Mary").forEach { t -> z.putNextEntry(java.util.zip.ZipEntry("$t.study.json")); z.write(study(t).toString().toByteArray()); z.closeEntry() }
            z.putNextEntry(java.util.zip.ZipEntry("__MACOSX/._Mary.study.json")); z.write("x".toByteArray()); z.closeEntry() } }.toByteArray()
        val two = StudyStore.fromFile(zip, "Trent Horn.zip")
        assertEquals(listOf("Papacy", "Mary"), two.map { it.first.optString("title") })
        assertTrue(two.all { it.second == "Trent Horn" })
        assertEquals(0, StudyStore.fromFile("not a study".toByteArray(), "x.json").size)
    }

    /** Ten ready-made studies, each side of each quoting the Bible, the Fathers or a church's own confession, with the confessions now on both sides of the scripture question. */
    @Test fun readyMade() {
        val r = StudyStore.ready(c)
        assertEquals(10, r.size)
        val scripture = r.first { it.optString("id") == "scripture" }.getJSONObject("study").getJSONArray("sides")
        val docs = (0 until 2).map { i -> scripture.getJSONObject(i).getJSONArray("items").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("type") == "doc" }.map { it.optString("doc") } } }
        assertTrue(docs.toString(), docs[0].isNotEmpty() && "tridentine" in docs[1] && "philaret" in docs[1])
    }
}
