package org.hcc.history

import org.junit.Assert.assertEquals
import org.junit.Test

class BibleTest {
    @Test fun parsesEveryBookInAPartFile() {
        val js = "__BIB(\"web\",\"JUD\",[[1,[[1,\"Jude, a servant (1:1)\"],[2,\"Mercy\",1]]]]);\n" +
            "__BIB(\"web\",\"REV\",[[1,[[1,\"The Revelation (it has ) in it)\"]]],[2,[[1,\"To the angel\"]]]]);\n"
        val m = Bible.parse(js)
        assertEquals(setOf("JUD", "REV"), m.keys)
        assertEquals(2, m["REV"]!!.length())
        assertEquals("The Revelation (it has ) in it)", m["REV"]!!.getJSONArray(0).getJSONArray(1).getJSONArray(0).getString(1))
        assertEquals(1, m["JUD"]!!.getJSONArray(0).getJSONArray(1).getJSONArray(1).getInt(2))
    }

    @Test fun unwrapsTheManifestCall() {
        assertEquals("{\"eds\":[]}", Bible.unwrap("__BIBMAN({\"eds\":[]});\n"))
    }
}
