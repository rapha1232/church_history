package org.hcc.history

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The verse study's data: cross-references with their text, and the Fathers on a verse. */
@RunWith(RobolectricTestRunner::class)
class StudyTest {
    private val c get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    @Test fun links() { val l = Study.linked(c, "web", "MAT", 16, 18); assertTrue(l.isNotEmpty() && l.first().second!!.third.isNotEmpty()) }
    @Test fun fathers() { assertTrue(Study.fathers(c, "MAT", 16, 18).isNotEmpty()) }
    @Test fun morph() { assertTrue(Study.gmorph("V-AAI-3S") == "verb, aorist, active, indicative, third person singular") }
    /** Every register row an episode links to opens natively. */
    @Test fun register() {
        val ids = c.assets.list("native/pages")!!.flatMap { f -> Regex("reg-[\\w-]+").findAll(c.assets.open("native/pages/$f").bufferedReader().readText()).map { it.value }.toList() }.toSet()
        assertTrue(ids.size > 30 && ids.all { Glossary.register(c, it) != null })
    }
}
