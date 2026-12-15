package org.hcc.history

import java.io.File
import java.util.zip.GZIPInputStream
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** OfficeCal against src/js/office.js, every day 2025–2028 (scripts/office_golden.js). */
class OfficeTest {
    private fun js(f: String) = JSONObject(Bible.unwrap(File("../site/bible/$f").readText()))
    private fun bools(m: Map<String, Any>) = m.filter { it.value == true }.keys.sorted().joinToString(",") + "|" +
        m.filter { it.value is String }.map { "${it.key}=${it.value}" }.sorted().joinToString(",")

    @Test fun matchesWeb() {
        val gold = JSONObject(GZIPInputStream(File("test/office_golden.json.gz").inputStream()).reader().readText())
        val C = js("office.js").getJSONObject("collects"); val lect = js("lect.js"); val O = OfficeCal
        val bad = mutableListOf<String>()
        for (k in gold.keys()) {
            val (y, m, dd) = k.split("-").map(String::toInt); val d = O.day(y, m, dd)
            val l = O.lookup(d, lect); val cf = O.collectFor(d, C)
            val got = listOf(l.yr, l.week, l.hit?.let { it.optString("day") + "/" + it.optString("week") } ?: "", l.holy?.optString("day") ?: "",
                cf.title, cf.holy, cf.moved ?: "", cf.also ?: "", O.holyKind(d, C), O.mpCanticles(d, cf.holy).joinToString(","),
                O.mpSeason(d, O.holyKind(d, C)), O.mpAntiphon(d, O.holyKind(d, C)),
                bools(O.rcSeason(d)), bools(O.lhSeason(d)), bools(O.rvSeason(d)), bools(O.rlSeason(d)), bools(O.mmSeason(d)), bools(O.lhPrime(d)))
            val want = gold.getJSONArray(k).let { a -> (0 until a.length()).map { a.get(it) } }
            for (i in want.indices) if (want[i].toString() != got[i].toString()) bad += "$k[$i] want ${want[i]} got ${got[i]}"
        }
        assertEquals(bad.take(15).joinToString("\n"), 0, bad.size)
    }
}
