package org.hcc.history

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollToIndex
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every native tab and tool opens, and back returns, without a crash. Needs the assets: run scripts/prepare_assets.py first. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class NavTest {
    @get:Rule val rule = createAndroidComposeRule<NativeActivity>()

    /** A list that scrolls down (not Today's season carousel, which scrolls sideways). */
    private val vertical = hasScrollToNodeAction() and androidx.compose.ui.test.SemanticsMatcher.keyNotDefined(androidx.compose.ui.semantics.SemanticsProperties.HorizontalScrollAxisRange)

    private fun tap(label: String) {
        val node = hasText(label) and hasClickAction()
        if (rule.onAllNodes(node).fetchSemanticsNodes().isEmpty()) rule.onAllNodes(vertical).onFirst().performScrollToNode(node)   // below the fold
        rule.onAllNodes(node).onFirst().apply { try { performScrollTo() } catch (_: AssertionError) {} }.performClick(); rule.waitForIdle()   // into view in a sideways shelf
    }
    private fun back() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }

    private fun tr(en: String) = L10n.tr(rule.activity, en)

    @Test fun tabs() { for (t in listOf("Pray", "Bible", "Explore", "You", "Today")) tap(tr(t)) }

    @Test fun tools() {
        tap(tr("Explore"))
        for (id in TOOLS.keys - YOU_TOOLS - PRAY_TOOLS) { tap(Titles.of(rule.activity, id)); back() }
        tap(tr("You")); for (id in YOU_TOOLS) { tap(Titles.of(rule.activity, id)); back() }
        tap(tr("Pray")); for (id in PRAY_TOOLS) { tap(Titles.of(rule.activity, id)); back() }
    }

    /** The release check in every language: tabs, tools and every translated page, right to left in Arabic. */
    @Test fun everyLanguage() {
        for (l in listOf("es", "pt", "fr", "ar")) {
            Reader.put(rule.activity, "hcc.lang", org.json.JSONObject.quote(l)); rule.activityRule.scenario.recreate(); rule.waitForIdle()   // as Settings does
            try { tabs(); tools(); tap(tr("Today")); pages(l) } finally { Reader.put(rule.activity, "hcc.lang", org.json.JSONObject.quote("en")) }
        }
    }

    @Test fun calendar() { tap("Pray"); tap("Church calendar and fasts"); rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Next month") and hasClickAction()).onFirst().performClick(); rule.waitForIdle(); back() }

    /** Addresses from widgets and notifications: an episode, a reference page, a tool and a person open natively. */
    @Test fun addresses() {
        for (h in listOf("iv-2", "ref-myths", "ref-timeline", "p-john-wesley", "bible")) { rule.runOnUiThread { rule.activity.incoming.value = h }; rule.waitForIdle(); back() }
    }

    /** Every native page (episodes and reference pages) draws every one of its blocks without a crash. */
    @Test fun pages() = pages("")

    private fun pages(lang: String) {
        val dir = if (lang.isEmpty()) "native/pages" else "native/pages/$lang"
        val ids = rule.activity.assets.list(dir)!!.filter { it.endsWith(".json") }.map { it.removeSuffix(".json") }
        for (id in ids) {
            val n = org.json.JSONObject(rule.activity.assets.open("$dir/$id.json").bufferedReader().readText()).getJSONArray("blocks").length()
            rule.runOnUiThread { rule.activity.incoming.value = id }; rule.waitForIdle()
            rule.waitUntil(10_000) { rule.onAllNodes(vertical).fetchSemanticsNodes().isNotEmpty() }   // the page is read off the main thread
            val list = rule.onAllNodes(vertical).onFirst()
            for (i in 0..n step 4) list.performScrollToIndex(i)
            back()
        }
    }

    /** The study editor: a new study, then a council, a church's teaching and a verse, each from its own form. */
    @Test fun studyEditor() {
        val s0 = StudyStore.load(rule.activity)   // made here: a dialog does not get idle under Robolectric
        s0.put("list", org.json.JSONArray().put(org.json.JSONObject("""{"id":"t1","title":"Primacy","overview":"","sides":[{"label":"For","items":[]},{"label":"Against","items":[]}]}""")))
        StudyStore.save(rule.activity, s0)
        rule.runOnUiThread { rule.activity.incoming.value = "studies" }; rule.waitForIdle()
        tap("Primacy")
        fun add(kind: String, pick: String?, field: String? = null) {
            rule.onAllNodes(hasText("+ Add evidence") and hasClickAction()).onFirst().performClick(); rule.waitForIdle(); tap(kind)
            if (field != null) rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).onFirst().performTextInput(field)
            if (pick != null) tap(pick)
            tap("Add to “For”")
        }
        add("Council", "Council of Jerusalem (49)")
        add("Church teaching", "Orthodox: Scripture and tradition")
        add("Scripture", null, "Matthew 16:18-19")
        val st = StudyStore.list(StudyStore.load(rule.activity)).first { it.optString("title") == "Primacy" }
        val items = StudyStore.arr(StudyStore.arr(st.optJSONArray("sides"))[0].optJSONArray("items"))
        org.junit.Assert.assertEquals(listOf("council", "teach", "verse"), items.map { it.optString("type") })
        org.junit.Assert.assertEquals("orthodox", items[1].optString("trad")); org.junit.Assert.assertEquals(19, items[2].optInt("v2"))
    }
}
