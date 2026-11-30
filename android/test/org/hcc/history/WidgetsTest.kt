package org.hcc.history

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetsTest {
    private val cal = JSONArray("""[[1,1,379,"a"],[3,7,null,"b"],[5,20,325,"c"],[12,25,null,"d"]]""")

    @Test fun sameDayEntryIsFirst() = assertEquals(2, Widgets.otdStart(cal, 5, 20))
    @Test fun otherwiseTheNextOne() = assertEquals(3, Widgets.otdStart(cal, 6, 1))
    @Test fun afterTheLastWrapsToJanuary() = assertEquals(0, Widgets.otdStart(cal, 12, 31))
    @Test fun emptyCalendar() = assertEquals(0, Widgets.otdStart(JSONArray(), 4, 4))
}

class WidgetEditionsTest {
    private val ps = org.json.JSONObject("""{"r":"Psalms 23:1-3","b":"PSA","c":23,"v":1,"t":"web","x":{"kjv":"kjv","dra":"dra"},"xc":{"dra":[22,1]}}""")
    private val ps51 = org.json.JSONObject("""{"r":"Psalms 51:10","b":"PSA","c":51,"v":10,"t":"web","x":{"vul":"vul"},"xc":{"vul":[50,12]}}""")

    @Test fun chosenEditionText() = assertEquals("kjv", Widgets.vText(ps, "kjv"))
    @Test fun missingEditionFallsBackToWeb() {
        assertEquals("web", Widgets.vText(ps, "arb"))
        assertEquals("web", Widgets.vEd(ps, "arb"))
    }
    @Test fun greekPsalmNumbering() {
        assertEquals("Psalms 22:1-3", Widgets.vRef(ps, "dra"))
        assertEquals("bible~dra~PSA~22~1", Widgets.verseHash(ps, "dra"))
        assertEquals("Psalms 50:12", Widgets.vRef(ps51, "vul"))
    }
    @Test fun hebrewNumberingUnchanged() {
        assertEquals("Psalms 23:1-3", Widgets.vRef(ps, "kjv"))
        assertEquals("bible~kjv~PSA~23~1", Widgets.verseHash(ps, "kjv"))
        assertEquals("bible~web~PSA~23~1", Widgets.verseHash(ps))
    }
    @Test fun referenceLineNamesTheEdition() = assertEquals("Psalms 22:1-3 · DRA", Widgets.vBy(ps, "dra"))
}
