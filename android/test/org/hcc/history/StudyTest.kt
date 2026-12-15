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
}
