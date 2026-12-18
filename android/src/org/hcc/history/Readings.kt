package org.hcc.history

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** The daily readings of four traditions, ported from js/bible.js (cathHTML, maroDay, orthodoxDay, the BCP office lectionary).
 *  Days are epoch days (OfficeCal.day). */
object Lect {
    val NAMES = linkedMapOf("cath" to "Catholic", "maro" to "Maronite", "orth" to "Orthodox", "bcp" to "Anglican (BCP)")
    class Day(val meta: List<String>, val title: String, val sub: List<String>, val rows: List<Pair<String, String>>, val also: String = "", val alsoLabel: String = "", val note: String = "")

    private val cache = HashMap<String, JSONObject>()
    @Synchronized private fun data(c: Context, f: String): JSONObject = cache.getOrPut(f) { try { JSONObject(Bible.unwrap(Widgets.asset(c, f))) } catch (_: Exception) { JSONObject() } }
    /** Names of days, seasons and saints in the reader's language (l10n/lect-<lang>.js). */
    fun lx(c: Context, x: String): String { val l = L10n.lang(c); if (l !in setOf("es", "pt", "fr", "ar") || x.isEmpty()) return x
        return data(c, "l10n/lect-$l.js").optJSONObject("t")?.optString(x)?.ifEmpty { null } ?: x }
    private fun lxt(c: Context, x: String): String { val i = x.indexOf(": "); val t = lx(c, x); return if (t != x || i < 0) t else lx(c, x.substring(0, i)) + ": " + lx(c, x.substring(i + 2)) }

    fun default(c: Context): String = c.getSharedPreferences("readings", 0).getString("lt", null)?.takeIf { it in NAMES }
        ?: mapOf("catholic" to "cath", "orthodox" to "orth", "maronite" to "maro")[Reader.str(c, "hcc.trad")] ?: "bcp"
    fun setDefault(c: Context, t: String) = c.getSharedPreferences("readings", 0).edit().putString("lt", t).apply()

    fun day(c: Context, tr: String, d: Int): Day? = try { when (tr) { "cath" -> cath(c, d); "maro" -> maro(c, d); "orth" -> orth(c, d); else -> bcp(c, d) } } catch (_: Exception) { null }

    private fun key(d: Int) = OfficeCal.ymd(d).let { "%04d-%02d-%02d".format(it[0], it[1], it[2]) }
    private val RANK = mapOf("SOLEMNITY" to "Solemnity", "MEMORIAL" to "Memorial", "OPT_MEMORIAL" to "Optional memorial", "FERIA" to "Weekday", "FEAST" to "Feast",
        "SUNDAY" to "Sunday", "COMMEMORATION" to "Commemoration", "HOLY_WEEK" to "Holy Week", "TRIDUUM" to "Easter Triduum")

    private fun cath(c: Context, d: Int): Day? {
        val a = data(c, "bible/lect2.js").optJSONObject("cath")?.optJSONArray(key(d)) ?: return null
        val cel = a.optString(1).split("|")
        val rank = cel.getOrNull(1)?.takeIf { it.isNotEmpty() }?.let { RANK[it.uppercase().replace(" ", "_")] ?: it }
        return Day(listOfNotNull(lx(c, a.optString(0)), rank?.let { L10n.tr(c, it) }), lx(c, cel[0]), emptyList(),
            listOf("First reading" to a.optString(2), "Psalm" to a.optString(3), "Second reading" to a.optString(4), "Gospel" to a.optString(5)).filter { it.second.isNotEmpty() }.map { L10n.tr(c, it.first) to it.second })
    }

    private fun maro(c: Context, d: Int): Day? {
        val M = data(c, "bible/maro.js"); val ymd = OfficeCal.ymd(d)
        val row = M.optJSONObject("y")?.optJSONArray(ymd[0].toString()) ?: return null
        val i = (d - OfficeCal.day(ymd[0], 1, 1)) * 4
        val e = M.optJSONArray("e")?.optJSONArray(row.optInt(i))
        val rs = e?.optJSONArray(1)?.let { a -> (0 until a.length()).map(a::getString) } ?: emptyList()
        val n = rs.size
        val labels = if (n >= 3) listOf("Old Testament") + List(n - 2) { "Epistle" } + "Gospel" else if (n == 2) listOf("Epistle", "Gospel") else listOf("Reading")
        val rows = rs.mapIndexed { k, r -> L10n.tr(c, if (r.startsWith("or ")) "or" else labels.getOrElse(k) { "Reading" }) to r.removePrefix("or ") }
        return Day(listOfNotNull(lx(c, M.optJSONArray("seasons")?.optString(row.optInt(i + 1)) ?: ""), if (OfficeCal.dow(d) == 0) L10n.tr(c, "Sunday") else null),
            lx(c, e?.optString(0) ?: ""), emptyList(), rows, M.optJSONArray("a")?.optString(row.optInt(i + 2)) ?: "", L10n.tr(c, "Also remembered"),
            if (row.optInt(i + 3) == 0) "Worked out from the rules of the Maronite year: the eparchy has not printed a calendar for this date yet, and local transfers of feasts may differ." else "")
    }

    /** This year's Maronite seasons and the days each begins (maronite.js): a season can begin twice (the Church's season). */
    fun maroSeasons(c: Context, y: Int): List<Pair<String, List<Int>>> {
        val M = data(c, "bible/maro.js"); val row = M.optJSONObject("y")?.optJSONArray(y.toString()) ?: return emptyList()
        val names = M.optJSONArray("seasons") ?: return emptyList(); val d0 = OfficeCal.day(y, 1, 1); val out = LinkedHashMap<String, MutableList<Int>>()
        var last = -1; for (i in 0 until row.length() / 4) { val s = row.optInt(i * 4 + 1); if (s != last) out.getOrPut(lx(c, names.optString(s))) { ArrayList() } += d0 + i; last = s }
        return out.toList()
    }

    private fun bcp(c: Context, d: Int): Day {
        val L = OfficeCal.lookup(d, Office.data(c, "lect")); val x = L.holy ?: L.hit
        val ps = x?.optJSONObject("psalms")
        val les = x?.optJSONObject("lessons")?.let { it.optJSONObject("morning") ?: it }
        val rows = mutableListOf<Pair<String, String>>()
        ps?.optJSONArray("morning")?.let { a -> rows += L10n.tr(c, "Morning psalms") to "Ps " + (0 until a.length()).joinToString(", ") { a.getString(it) } }
        ps?.optJSONArray("evening")?.let { a -> rows += L10n.tr(c, "Evening psalms") to "Ps " + (0 until a.length()).joinToString(", ") { a.getString(it) } }
        listOf("first" to "First reading", "second" to "Second reading", "gospel" to "Gospel").forEach { (k, n) -> les?.optString(k)?.takeIf { it.isNotEmpty() }?.let { rows += L10n.tr(c, n) to it } }
        val title = lx(c, x?.optString("title") ?: "")
        return Day(listOf(L10n.tr(c, L.yr)) + (if (title.isEmpty()) emptyList() else listOf(lx(c, L.week))), title.ifEmpty { lx(c, L.week) }, emptyList(), rows)
    }

    // ---- the Orthodox year (orthocal's rules, as js/bible.js ports them); p = days from Pascha ----
    private fun jdn(d: Int) = d + 2440588
    private fun gJDN(y: Int, m: Int, d: Int) = jdn(OfficeCal.day(y, m, d))
    private fun jJDN(y: Int, m: Int, d: Int): Int { val a = (14 - m) / 12; val yy = y + 4800 - a; val mm = m + 12 * a - 3; return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - 32083 }
    fun paschaJDN(y: Int): Int { val a = y % 4; val b = y % 7; val c = y % 19; val d = (19 * c + 15) % 30; val e = (2 * a + 4 * b - d + 34) % 7; val mo = (d + e + 114) / 31; val da = (d + e + 114) % 31 + 1; return jJDN(y, mo, da) }
    private fun wd(p: Int) = Math.floorMod(p, 7)
    private fun around(p: Int): IntArray { val w = wd(p); return intArrayOf(p - w - 1, p - 7 + ((7 - w) % 7), p + 7 - ((w + 1) % 7), p + 7 - w) }

    private class OYear(year: Int) {
        val P = paschaJDN(year); val PP = paschaJDN(year - 1); val NP = paschaJDN(year + 1)
        val floats = mutableListOf<IntArray>(); val noDaily = HashSet<Int>(); val reserves = mutableListOf<Int>(); val par = mutableListOf(499); val nopar = mutableListOf(499)
        private fun pd(m: Int, d: Int, y: Int) = gJDN(y, m, d) - P
        val theophany = pd(1, 6, year + 1); val annun = pd(3, 25, year); val nativity = pd(12, 25, year)
        val elev = pd(9, 14, year); val forefathers: Int; val jump: Int; val extra: Int
        init {
            fun fl(i: Int, p: Int) { floats += intArrayOf(i, p) }
            var p = pd(7, 16, year); var w = wd(p); fl(1001, if (w < 4) p - w else p + 7 - w)
            p = pd(10, 11, year); w = wd(p); if (w > 0) p += 7 - w; fl(1002, p)
            p = pd(10, 26, year); fl(1003, p - wd(p) - 1)
            p = pd(11, 1, year); fl(1004, p + 7 - wd(p))
            val nativTheo = pd(9, 8, year)
            w = wd(nativity); forefathers = nativity - 14 + ((7 - w) % 7)
            jump = 168 - (elev + 7 - wd(elev))
            var s = around(elev)
            if (s[0] == nativTheo) fl(1005, elev - 1) else fl(1006, s[0])
            fl(1007, s[1]); fl(1008, s[2]); fl(1009, s[3]); fl(1010, forefathers)
            s = around(nativity)
            if (nativity - 1 == s[0]) { fl(1013, nativity - 2); fl(1012, s[1]); fl(1015, nativity - 1) }
            else if (nativity - 1 == s[1]) { fl(1013, nativity - 3); fl(1011, s[0]); fl(1016, nativity - 1) }
            else { fl(1014, nativity - 1); fl(1011, s[0]); fl(1012, s[1]) }
            val t = around(theophany); val satAfter = s[2]; val sunAfter = s[3]
            when (wd(nativity)) {
                0 -> { fl(1017, satAfter); fl(1020, nativity + 1); fl(1024, t[1]); fl(1026, theophany - 1) }
                1 -> { fl(1017, satAfter); fl(1021, sunAfter); fl(1023, theophany - 5); fl(1026, theophany - 1) }
                2 -> { fl(1019, satAfter); fl(1021, sunAfter); fl(1027, t[0]); fl(1023, theophany - 5); fl(1025, theophany - 2) }
                3 -> { fl(1019, satAfter); fl(1021, sunAfter); fl(1022, t[0]); fl(1028, t[1]); fl(1025, theophany - 3) }
                4, 5 -> { fl(1019, satAfter); fl(1021, sunAfter); fl(1022, t[0]); fl(1024, t[1]); fl(1026, theophany - 1) }
                else -> { fl(1018, nativity + 6); fl(1021, sunAfter); fl(1022, t[0]); fl(1024, t[1]); fl(1026, theophany - 1) }
            }
            fl(1029, t[2]); fl(1030, t[3])
            var mart = pd(1, 31, year); w = wd(mart); if (w != 0) mart = mart - 7 + ((7 - w) % 7); fl(1031, mart)
            when (wd(annun)) { 6 -> { fl(1032, annun - 1); fl(1033, annun) }; 0 -> fl(1034, annun); 1 -> fl(1035, annun); else -> { fl(1036, annun - 1); fl(1037, annun) } }
            noDaily += listOf(t[1], t[3], theophany - 5, theophany - 1, theophany)
            if (t[2] == theophany + 1) noDaily += theophany + 1
            noDaily += forefathers
            noDaily += listOf(s[1], nativity - 1, nativity, nativity + 1, s[3])
            if (wd(annun) == 6) noDaily += annun
            extra = Math.floorDiv(NP - P - 84 - t[3], 7)
            if (extra > 0) {
                var i = forefathers + jump + 7; while (i <= 266) { reserves += i; i += 7 }
                val rem = extra - reserves.size; if (rem > 0) { i = 175 - rem * 7; while (i < 169) { reserves += i; i += 7 } }
            }
            for ((mm, dd) in listOf(2 to 24, 2 to 27, 3 to 9, 3 to 31, 4 to 7, 4 to 23, 4 to 25, 4 to 30)) { val p2 = pd(mm, dd, year); val w2 = wd(p2); if (p2 > -44 && p2 < -7 && w2 > 1) { par += p2 - 1; nopar += p2 } }
        }
        fun floatIdx(p: Int) = floats.firstOrNull { it[1] == p }?.get(0) ?: 499
    }
    private val FASTS = listOf("No fast", "Fast", "Lenten fast", "Apostles’ fast", "Dormition fast", "Nativity fast", "Fast", "Fast-free")

    private fun orth(c: Context, day: Int): Day {
        val O = data(c, "bible/lect2.js").getJSONObject("orth")
        val ymd = OfficeCal.ymd(day); val y = ymd[0]; val m = ymd[1]; val d = ymd[2]; val jdn = jdn(day)
        var py = y; var pdist = jdn - paschaJDN(y)
        if (pdist < -77) { py = y - 1; pdist = jdn - paschaJDN(py) }
        val Y = OYear(py); val wk = wd(pdist); val fi = Y.floatIdx(pdist)
        val titles = mutableListOf<String>(); val saints = mutableListOf<String>(); val feasts = mutableListOf<String>(); var lvl = -2; var fast = 0
        val D = O.getJSONArray("d")
        for (k in 0 until D.length()) { val r = D.getJSONArray(k)
            if (r.optInt(0) == pdist || (fi != 0 && fi != 499 && r.optInt(0) == fi) || (r.optInt(1) == m && r.optInt(2) == d)) {
                if (r.optString(3).isNotEmpty()) titles += if (r.optString(4).isNotEmpty()) r.optString(3) + ": " + r.optString(4) else r.optString(3)
                if (r.optString(7).isNotEmpty()) saints += r.optString(7); if (r.optString(5).isNotEmpty()) feasts += r.optString(5)
                if (r.optInt(6) > lvl) lvl = r.optInt(6); if (r.optInt(8) > fast) fast = r.optInt(8)
            } }
        val noMem = (pdist == -36 || pdist == -29 || pdist == -22) && m == 3 && d in listOf(9, 24, 25, 26)
        val jump = if (pdist > around(Y.elev)[3]) Y.jump else 0
        val eP: Int; val gP: Int
        if (pdist in Y.noDaily) { eP = 499; gP = 499 } else {
            var limit = 272
            eP = if (pdist == 252) Y.forefathers else if (pdist > limit) jdn - Y.NP else pdist
            if (wd(Y.theophany) < 2) limit = 279
            val sa = around(Y.theophany)[3]
            gP = if (pdist == 245 - Y.jump) Y.forefathers + Y.jump
            else if (pdist > sa && wk == 0 && Y.extra > 1) Y.reserves.getOrElse((pdist - sa) / 7 - 1) { 499 }
            else if (pdist + jump > limit) jdn - Y.NP else pdist + jump
        }
        var hasMG = true; var mg = 0
        if (wk == 0) { if (pdist > -8 && pdist < 50) hasMG = false else if (lvl < 7) { val pb = if (pdist < 0) jdn - Y.PP else pdist; var x = (pb - 49) % 77; if (x == 0) x = 77; hasMG = false; mg = x / 7 } }
        val par = pdist in Y.par; val nopar = pdist in Y.nopar; val nd = OfficeCal.ymd(day + 1)
        val R = O.getJSONArray("r")
        val rows = (0 until R.length()).map(R::getJSONArray).filter { r ->
            val src = r.optString(3); val dep = noMem && r.optString(4) == "Departed"; val rp = r.optInt(2)
            when {
                rp == gP && src == "Gospel" && !dep -> true
                rp == eP && src == "Epistle" && !dep -> true
                rp == pdist && src != "Epistle" && src != "Gospel" -> true
                fi != 499 && rp == fi -> true
                mg != 0 && rp == mg + 700 -> true
                par && r.optInt(0) == nd[1] && r.optInt(1) == nd[2] && src == "Vespers" -> true
                r.optInt(0) == m && r.optInt(1) == d -> !(!hasMG && src == "Matins Gospel") && !(nopar && src == "Vespers") && !(m == 3 && d == 26 && wk in listOf(1, 2, 4) && r.optString(4) == "Theotokos")
                else -> false
            }
        }.sortedBy { it.optInt(6) }.toMutableList()
        if (pdist > -42 && pdist < -7 && lvl < 7) { val k = rows.indexOfFirst { it.optString(3) == "Matins Gospel" }; if (k > 0) rows.add(0, rows.removeAt(k)) }
        var tone = 0; if (!(pdist > -9 && pdist < 7)) { val pb = if (pdist < 0) jdn - Y.PP else pdist; var x = pb % 56; if (x == 0) x = 56; tone = x / 7 }
        val head = feasts.firstOrNull()?.let { lx(c, it) } ?: titles.firstOrNull()?.let { lxt(c, it) } ?: ""
        val sub = (feasts.drop(1).map { lx(c, it) }.takeIf { it.isNotEmpty() }?.let { listOf(it.joinToString(" · ")) } ?: emptyList()) +
            (if (feasts.isNotEmpty() && titles.isNotEmpty()) listOf(lxt(c, titles[0])) else emptyList())
        return Day(listOfNotNull(if (tone > 0) L10n.tr(c, "Tone") + " " + tone else null, L10n.tr(c, FASTS.getOrElse(fast) { "" })), head, sub,
            rows.map { r -> (lx(c, r.optString(3)) + (if (r.optString(4).isNotEmpty()) " · " + lx(c, r.optString(4)) else "")) to r.optString(5) },
            saints.take(12).joinToString(" · ") { lx(c, it) }, L10n.tr(c, "Commemorations"))
    }

    /** "Eph 2.14-22", "3 Kgs 17.8-24": the reference as the Bible reads it ("Eph 2:14-22", "1 Kings 17:8-24"), as lectRef. */
    /** The Christmas novena's own readings for a day: the Maronite Tes3awiye (evenings of 15–23 December: a prophecy, then the day's epistle and gospel)
     *  and the Roman novena Mass of 16–24 December (Simbang Gabi, Misa de Aguinaldo), whose weekday readings give way to the Sunday's. Empty outside the novena. */
    fun novena(c: Context, d: Int): List<Pair<String, List<Pair<String, String>>>> {
        val dd = OfficeCal.ymd(d).let { if (it[1] != 12) return emptyList(); it[2] }
        val out = mutableListOf<Pair<String, List<Pair<String, String>>>>()
        if (dd in 15..23) {
            // the Tes3awiye booklet's prophecy (parish of Mar Antonios al-Kabir, Jdeideh); 22–23 December not yet found
            val pro = mapOf(15 to "Gen 3:9–19", 16 to "2 Sam 7:1–16", 17 to "Is 7:10–17", 18 to "Is 11:1–10", 19 to "Jer 23:5–8", 20 to "Is 60:1–3, 18–21", 21 to "Is 63:15–19")[dd]
            out += "Maronite novena (Tes3awiye)" to (listOfNotNull(pro?.let { L10n.tr(c, "Prophecy") to it }) + (maro(c, d)?.rows ?: emptyList()))
        }
        if (dd in 16..24 && OfficeCal.dow(d) != 0) {
            val r = ROMAN_NOVENA[dd - 16]
            out += "Roman novena Mass" to listOf("First reading" to r[0], "Psalm" to r[1], "Gospel" to r[2]).map { L10n.tr(c, it.first) to it.second }
        }
        return out.filter { it.second.isNotEmpty() }
    }
    private val ROMAN_NOVENA = listOf(
        listOf("Is 56:1–3, 6–8", "Ps 67:2–3, 5, 7–8", "Jn 5:33–36"), listOf("Gen 49:2, 8–10", "Ps 72:3–4, 7–8, 17", "Mt 1:1–17"),
        listOf("Jer 23:5–8", "Ps 72:1, 12–13, 18–19", "Mt 1:18–24"), listOf("Judg 13:2–7, 24–25", "Ps 71:3–6, 16–17", "Lk 1:5–25"),
        listOf("Is 7:10–14", "Ps 24:1–6", "Lk 1:26–38"), listOf("Song 2:8–14", "Ps 33:2–3, 11–12, 20–21", "Lk 1:39–45"),
        listOf("1 Sam 1:24–28", "1 Sam 2:1, 4–8", "Lk 1:46–56"), listOf("Mal 3:1–4, 23–24", "Ps 25:4–5, 8–10, 14", "Lk 1:57–66"),
        listOf("2 Sam 7:1–5, 8–12, 14, 16", "Ps 89:2–5, 27, 29", "Lk 1:67–79"))

    fun ref(s: String) = s.replace(Regex("(\\d)\\.(\\d)"), "$1:$2").replace(Regex("^1 Kgs"), "1 Samuel").replace(Regex("^2 Kgs"), "2 Samuel")
        .replace(Regex("^3 Kgs"), "1 Kings").replace(Regex("^4 Kgs"), "2 Kings")

    val NOTES = mapOf(
        "cath" to "The readings at Mass in the Roman Catholic Church (Lectionary for Mass, United States).",
        "maro" to "The Divine Liturgy (Qurbono) of the Syriac Maronite Church of Antioch: the season, the day’s celebration and the readings of the Maronite lectionary, with the saints that may also be remembered.",
        "orth" to "The Orthodox lectionary as used by the Orthodox Church in America (new calendar), with the day’s feasts and saints.",
        "bcp" to "The Daily Office Lectionary of the Book of Common Prayer (1979), a two-year cycle of psalms and three readings for Morning and Evening Prayer.")
    val CITES = mapOf(
        "cath" to "References: catholic-readings-api (MIT), checked against the USCCB calendar. Readings open in the edition you are using.",
        "maro" to "Calendar: the liturgical calendars of the Maronite Eparchy of Saint Maron of Brooklyn and of the Eparchy of Saint Maron of Canada, which follow the Patriarchal Liturgical Commission (Bkerke). Readings open in the edition you are using.",
        "orth" to "Calendar data: orthocal (MIT), from the OCA’s published tables.",
        "bcp" to "The Book of Common Prayer (1979), which is in the public domain.")
    val NONE = mapOf("cath" to "This date is outside the range of the Catholic readings data (August 2025 to December 2027). The USCCB publishes the readings for every day.",
        "maro" to "This date is outside the years of the Maronite calendar data (2023 to 2040).")
}

/** Daily readings (Bible → Today in the web version): one tradition's readings for a day, each opening in place, and the coming Sundays. */
@Composable
fun ReadingsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var lt by rememberSaveable { mutableStateOf(toolArg.takeIf { it in Lect.NAMES } ?: Lect.default(c)) }
    var d by rememberSaveable { mutableIntStateOf(OfficeCal.today()) }
    var picking by remember { mutableStateOf(false) }
    val day = remember(lt, d) { Lect.day(c, lt, d) }
    val sundays = remember(lt, d) { val s0 = d + 1 + Math.floorMod(-(d + 1) - 4, 7); (0 until 6).map { s0 + 7 * it to Lect.day(c, lt, s0 + 7 * it) } }
    val fmt = { n: Int -> OfficeCal.ymd(n).let { java.text.DateFormat.getDateInstance(java.text.DateFormat.FULL).format(java.util.GregorianCalendar(it[0], it[1] - 1, it[2]).time) } }
    if (picking) {
        val st = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = d * 86_400_000L)
        androidx.compose.material3.DatePickerDialog(onDismissRequest = { picking = false },
            confirmButton = { androidx.compose.material3.TextButton({ st.selectedDateMillis?.let { d = (it / 86_400_000L).toInt() }; picking = false }) { Text(tr("Go")) } }) {
            androidx.compose.material3.DatePicker(st)
        }
    }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(tr("Daily readings"), style = MaterialTheme.typography.displaySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pick(tr("Tradition"), Lect.NAMES.map { it.key to tr(it.value) }, lt, all = null) { lt = it; Lect.setDefault(c, it) }
                    if (d != OfficeCal.today()) Pill(tr("Today")) { d = OfficeCal.today() }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill("←") { d -= 1 }
                    Text(fmt(d), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(horizontal = 8.dp).tap(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) { picking = true }.padding(8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Pill("→") { d += 1 }
                }
                Text(tr(Lect.NOTES.getValue(lt)), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        item(key = "day-$lt-$d") {
            Card {
                if (day == null) Text(tr(Lect.NONE[lt] ?: "No readings for this day."), style = MaterialTheme.typography.bodyLarge)
                else {
                    val meta = day.meta.filter { it.isNotEmpty() }
                    if (meta.isNotEmpty()) Text(meta.joinToString(" · ").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                    if (day.title.isNotEmpty()) Text(day.title, style = MaterialTheme.typography.headlineSmall)
                    day.sub.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
                    if (day.rows.isEmpty()) Text(tr(if (lt == "maro") "The calendars this is drawn from have no readings for this day; see your parish calendar." else "No readings for this day."), style = MaterialTheme.typography.bodyLarge)
                    day.rows.forEach { (label, ref) -> Reading(label, ref, open) }
                    if (day.also.isNotEmpty()) {
                        Text(day.alsoLabel, style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                        Text(day.also, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (day.note.isNotEmpty()) Text(tr(day.note), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        // the Christmas novena's own readings, 15–24 December
        val nov = Lect.novena(c, d)
        if (nov.isNotEmpty()) item(key = "novena-$d") {
            Card {
                Text(tr("Christmas novena").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                nov.forEach { (t, rows) ->
                    Text(tr(t), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                    rows.forEach { (label, ref) -> Reading(label, ref, open) }
                }
            }
        }
        item { Text(tr("Coming Sundays"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
        items(sundays, key = { "sun-${it.first}" }) { (s, x) ->
            Card(onClick = { d = s }) {
                Text(OfficeCal.ymd(s).let { java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.GregorianCalendar(it[0], it[1] - 1, it[2]).time) },
                    style = MaterialTheme.typography.labelLarge, color = p.primary)
                Text(x?.title?.ifEmpty { null } ?: "—", style = MaterialTheme.typography.titleMedium)
                val refs = x?.rows?.filter { !it.first.contains("psalm", true) }?.map { Lect.ref(it.second) }.orEmpty()
                if (refs.isNotEmpty()) Text(refs.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
            }
        }
        item { Text(tr(Lect.CITES.getValue(lt)), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 32.dp)) }
    }
}

/** One reading: its label and reference; tap to read it here, in the reader's edition, and open it in the Bible from there. */
@Composable
private fun Reading(label: String, ref: String, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    val r = Lect.ref(ref)
    val text = remember(r, shown) { if (shown) Office.read(c, r, "") else null }
    Column(Modifier.animateContentSize().padding(top = 6.dp).tap(shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)) { shown = !shown }.padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r, style = MaterialTheme.typography.titleMedium, color = p.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(if (shown) "−" else "+", style = MaterialTheme.typography.titleMedium, color = p.onSurfaceVariant)
        }
        if (shown) {
            if (text == null || text.verses.isEmpty()) Text(tr("This passage is not in the editions on this device."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            else {
                Text(text.verses.joinToString(" ") { it.text }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
                Text(text.edName + " · " + tr("Open in the Bible") + " →", style = MaterialTheme.typography.labelLarge, color = p.primary,
                    modifier = Modifier.padding(top = 8.dp).tap { open("bible~${text.ed}~${text.code}~${text.ch}~${text.v}") }.padding(vertical = 6.dp))
            }
        }
    }
}
