package org.hcc.history

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The verse study's data: cross-references with their text, and the Fathers on a verse. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])   // the release build runs Java 17; SDK 36 needs 21
class StudyTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    @Test fun links() { val l = Study.linked(c, "web", "MAT", 16, 18); assertTrue(l.isNotEmpty() && l.first().second!!.third.isNotEmpty()) }
    @Test fun fathers() { assertTrue(Study.fathers(c, "MAT", 16, 18).isNotEmpty()) }
    @Test fun morph() { assertTrue(Study.gmorph("V-AAI-3S") == "verb, aorist, active, indicative, third person singular") }
    /** Every register row an episode links to opens natively. */
    @Test fun register() {
        val ids = c.assets.list("native/pages")!!.filter { it.endsWith(".json") }.flatMap { f -> Regex("reg-[\\w-]+").findAll(c.assets.open("native/pages/$f").bufferedReader().readText()).map { it.value }.toList() }.toSet()
        assertTrue(ids.size > 30 && ids.all { Glossary.register(c, it) != null })
    }
    /** In Spanish the native screens use the page's translations: series, pages, people, prayers and the interface's words. */
    @Test fun spanish() {
        Reader.put(c, "hcc.lang", org.json.JSONObject.quote("es"))
        try {
            assertTrue(Series.episode(c, "i-1")!!.title == "El antiguo Israel y el Primer Templo")
            assertTrue(Series.page(c, "i-1").toString().contains("Los orígenes"))
            assertTrue(L10n.tr(c, "Settings") == "Ajustes" && L10n.tr(c, "+ Add evidence") == "+ Añadir evidencia")
            assertTrue(People.get(c, "p-alexander-of-alexandria")!!.optString("name") == "Alejandro de Alejandría")
            assertTrue(Prayers.list(c).first { it.id == "our-father" }.title == "El Padrenuestro")
        } finally { Reader.put(c, "hcc.lang", org.json.JSONObject.quote("en")) }
        assertTrue(Series.episode(c, "i-1")!!.title == "Ancient Israel and the First Temple")
    }
}
