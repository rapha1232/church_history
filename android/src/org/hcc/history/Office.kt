package org.hcc.history

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The Daily Office (js/office.js), natively: the Prayer Book's Morning and Evening Prayer and Compline for any date,
 * with the lectionary's psalms and readings from the reader's Bible; Compline, the day hours, Mattins, Lauds and Vespers
 * of the Roman Breviary; Byzantine Great Vespers; the Armenian Hours and the Agpeya. The calendar is OfficeCal.kt; the
 * texts are the page's own files (site/bible/office.js, lect.js, compline.js, ...). Each office is built as a list of
 * elements, as the page builds its HTML, and one composable draws them.
 */
private sealed class El {
    class Part(val t: String) : El()
    class H(val t: String, val sub: String) : El()
    class Rub(val t: String) : El()
    class Ln(val t: String) : El()
    class Say(val sp: String, val t: String) : El()
    class Vs(val t: String) : El()
    class Hy(val t: String) : El()
    class Ant(val t: String) : El()
    class Note(val t: String) : El()
    class Gl(val t: String) : El()
    class Quote(val t: String, val cite: String) : El()
    class Slot(val ref: String, val book: String) : El()
    class Opt(val t: String, val xs: List<El>, val open: Boolean) : El()
    class Day(val t: String) : El()
    class Cite(val t: String) : El()
}

private class Doc : ArrayList<El>() {
    fun part(t: String) = add(El.Part(t))
    fun h(t: String, sub: String = "") = add(El.H(t, sub))
    fun rub(t: String) { if (t.isNotEmpty()) add(El.Rub(t)) }
    fun ln(t: String) { if (t.isNotEmpty()) add(El.Ln(t)) }
    fun say(sp: String, t: String) = add(El.Say(sp, t))
    fun vs(xs: JSONArray?) = xs.strs().forEach { add(El.Vs(it)) }
    fun hy(xs: List<String>) = xs.forEach { add(El.Hy(it)) }
    fun ant(t: String) = add(El.Ant(t))
    fun note(t: String) = add(El.Note(t))
    fun gl(t: String) = add(El.Gl(t))
    fun quote(t: String, cite: String) = add(El.Quote(t, cite))
    fun slot(ref: String, book: String = "") = add(El.Slot(ref, book))
    fun opt(t: String, open: Boolean = false, f: Doc.() -> Unit) = add(El.Opt(t, Doc().apply(f), open))
    fun day(t: String) = add(El.Day(t))
    fun cite(t: String) = add(El.Cite(t))
    /** The page's item lists: ["r", rubric], ["t", speaker, text], ["h", heading], ["ps", ...], ["hy", stanzas], ["when", key, items]. */
    fun items(xs: JSONArray?, on: (String) -> Boolean) {
        for (it in xs.arrs()) when (it.optString(0)) {
            "r" -> rub(it.optString(1))
            "t" -> say(it.optString(1), it.optString(2))
            "h" -> h(it.optString(1))
            "hy" -> hy(it.optJSONArray(1).strs())
            "when" -> if (on(it.optString(1))) items(it.optJSONArray(2), on)
            "ps" -> {
                val a = it.optString(1); val b = it.optString(2)
                if (it.optJSONArray(3) != null) {
                    if (a.firstOrNull()?.isDigit() == true) h("Psalm $a", if (b.isNotEmpty() && b != a) "Psalm $b in the Hebrew numbering" else "") else h(a)
                    vs(it.optJSONArray(3))
                } else {
                    h((if (',' in a) "Psalms " else "Psalm ") + a.replace(Regex(", (\\d+)$"), " and $1"), if (a == b.replace("; ", ", ")) "" else "Psalm ${b.replace("; ", " and ")} in the Hebrew numbering")
                    slot(b, "Psalm")
                }
            }
            "cant" -> { h(it.optString(1).removeSuffix("."), it.optString(2)); if (it.optString(3) == "deut") note("Bute gives this Song as a selection from Deuteronomy 32, with a verse of chapter 31; the whole passage is read here from your Bible."); slot(it.optString(2)) }
            "bute" -> { h(it.optString(1).removeSuffix("."), it.optString(2)); vs(it.optJSONArray(3)) }
        }
    }
}

private fun JSONArray?.strs(): List<String> = this?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
private fun JSONArray?.arrs(): List<JSONArray> = this?.let { a -> (0 until a.length()).mapNotNull { a.optJSONArray(it) } } ?: emptyList()
private fun JSONObject?.o(k: String) = this?.optJSONObject(k) ?: JSONObject()
private fun JSONObject?.s(k: String) = this?.optString(k) ?: ""
/** An entry by number from a list or from an object keyed "1", "2", ... (the files use both). */
private fun JSONObject?.at(k: String, i: Int): JSONObject = this?.opt(k).let { x -> (x as? JSONArray)?.optJSONObject(i) ?: (x as? JSONObject)?.optJSONObject("$i") } ?: JSONObject()
/** The season flags of OfficeCal: a key is on when true or a non-empty word; "notX" is on when X is off, unless given. */
private fun truthy(x: Any?) = x == true || (x is String && x.isNotEmpty())
private fun on(z: Map<String, Any>): (String) -> Boolean = { k -> if (k in z || !k.startsWith("not")) truthy(z[k]) else !truthy(z[k.drop(3)]) }

private object Office {
    val KINDS = listOf("mp" to "Morning Prayer", "ep" to "Evening Prayer", "cp" to "Compline", "rh" to "Roman Day Hours", "rc" to "Roman Compline",
        "bv" to "Byzantine Vespers", "ah" to "Armenian Hours", "ag" to "Agpeya")
    private val cache = HashMap<String, JSONObject>()
    @Synchronized fun data(c: Context, f: String): JSONObject = cache.getOrPut(f) { try { JSONObject(Bible.unwrap(Widgets.asset(c, "bible/$f.js"))) } catch (_: Exception) { JSONObject() } }
    private fun hour() = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    fun nowKind() = hour().let { if (it < 12) "mp" else if (it < 20) "ep" else "cp" }
    fun lhAuto() = hour().let { if (it < 4) "m" else if (it < 7) "l" else if (it < 9) "p" else if (it < 12) "t" else if (it < 15) "s" else if (it < 17) "n" else "v" }
    fun ohAuto(arm: Boolean) = hour().let { if (arm) (if (it < 12) "t" else if (it < 15) "s" else "n") else if (it < 8) "p" else if (it < 11) "t" else if (it < 14) "s" else if (it < 17) "n" else if (it < 20) "v" else "c" }

    /** "Isa 1:1–9", "1 Cor 10:14–17; 11:27–32", "Ps 119:1–24, 33": the book's name and [chapter, from, to] pieces, as the page's pieces(). */
    fun pieces(ref: String, book: String): Pair<String, List<IntArray>>? {
        var s = ref.replace(Regex("\\([^)]*\\)"), "").replace(Regex("[\\[\\]]"), "").replace(Regex("[–—]"), "-").replace(Regex("(\\d)[ab]\\b"), "$1").trim()
        if (book.isNotEmpty()) s = "$book $s"
        val head = Regex("^((?:[1-4]\\s?)?[A-Za-z][A-Za-z. ]*?)\\s+(?=\\d)").find(s) ?: return null
        val out = mutableListOf<IntArray>(); var c = 0
        for (seg in s.substring(head.value.length).split(Regex("\\s*[;,]\\s*"))) {
            Regex("^(\\d+):(\\d+)-(\\d+):(\\d+)$").matchEntire(seg)?.groupValues?.let { m -> c = m[3].toInt(); out += intArrayOf(m[1].toInt(), m[2].toInt(), 999); out += intArrayOf(c, 1, m[4].toInt()); continue }
            Regex("^(\\d+):(\\d+)(?:-(\\d+))?$").matchEntire(seg)?.groupValues?.let { m -> c = m[1].toInt(); out += intArrayOf(c, m[2].toInt(), (m[3].ifEmpty { m[2] }).toInt()); continue }
            Regex("^(\\d+)(?:-(\\d+))?$").matchEntire(seg)?.groupValues?.let { m -> out += if (c > 0) intArrayOf(c, m[1].toInt(), m[2].ifEmpty { m[1] }.toInt()) else intArrayOf(m[1].toInt(), 1, 999) }
        }
        return head.groupValues[1] to out
    }
    private val ABBR = mapOf("kgs" to "kings", "macc" to "maccabees", "esd" to "esdras", "bar" to "baruch", "jas" to "james", "jdt" to "judith",
        "phlm" to "philemon", "sir" to "sirach", "ecclus" to "sirach", "wis" to "wisdom", "ps" to "psalm", "jn" to "john", "mt" to "matthew", "mk" to "mark", "lk" to "luke")
    class Read(val ed: String, val edName: String, val code: String, val ch: Int, val v: Int, val poetry: Boolean, val verses: List<Bible.Verse>)
    /** The text of a reading in the reader's edition, or the first edition that has the book. */
    fun read(c: Context, ref: String, book: String): Read? {
        val (name, ps) = pieces(ref, book) ?: return null
        if (ps.isEmpty()) return null
        val n0 = name.lowercase().replace(Regex("[^a-z0-9]"), ""); val digit = n0.takeWhile { it.isDigit() }; val n = digit + (ABBR[n0.drop(digit.length)] ?: n0.drop(digit.length))
        val eds = Bible.editions(c); val norm = { s: String -> s.lowercase().replace(Regex("[^a-z0-9]"), "") }
        val code = (eds.firstOrNull { it.id == "kjva" }?.books.orEmpty() + eds.flatMap { it.books }).firstOrNull { norm(it.name).startsWith(n) }?.code ?: return null
        val pref = BiblePlace.get(c).first
        val ed = (eds.filter { it.id == pref } + eds.filter { it.id == "web" } + eds).firstOrNull { e -> e.books.any { it.code == code } } ?: return null
        val b = ed.books.first { it.code == code }
        val vs = ps.flatMap { p -> Bible.chapter(c, b, p[0])?.filter { it.n in p[1]..p[2] }.orEmpty() }.map { it.copy(text = it.text.replace(Regex("\\[([^\\]]{1,80})\\]"), "$1")) }
        return Read(ed.id, ed.short, code, ps[0][0], ps[0][1], code in Bible.POETRY, vs)
    }

    /** One office for one day (an epoch day), as elements. */
    fun build(c: Context, kind: String, d: Int, hr: String): List<El> = Doc().apply {
        when (kind) {
            "mp", "ep" -> bcp(c, kind == "mp", d)
            "cp" -> cp(c, d)
            "bv" -> bv(c, d)
            "rc" -> rc(c, d)
            "rh" -> when (hr) { "p" -> prime(c, d); "v" -> rv(c, d); "l" -> rl(c, d); "m" -> mm(c, d); else -> lh(c, d, hr) }
            else -> oh(c, d, kind == "ah", hr)
        }
        if (isEmpty()) note("The office could not be loaded.")
    }

    private fun short(t: String) = t.replace(Regex("\\s+(Week of the |The )?Sunday closest to .*$"), "").replace(Regex("\\s+[A-Z][a-z]+ \\d+$"), "").trim()
    private val alle = { d: Int -> if (OfficeCal.inLent(d)) "" else " Alleluia." }
    private fun dismissal(t: String, d: Int) = if (OfficeCal.eastertide(d)) t.replace("Lord.", "Lord. Alleluia, alleluia.").replace("God.", "God. Alleluia, alleluia.") else t

    /** Daily Morning or Evening Prayer, Rite Two (BCP pp. 37-135). */
    private fun Doc.bcp(c: Context, mp: Boolean, d: Int) {
        val OFF = data(c, "office"); val E = OFF.o("ep"); val P = OFF.o("mp"); val C = OFF.o("collects"); val O = OfficeCal
        val o = O.lookup(d, data(c, "lect")); val cf = O.collectFor(d, C); val dn = d; val east = O.eastertide(d)
        val x = o.hit ?: JSONObject(); val holy = if (cf.holy) o.holy else null
        val src = holy ?: x; val when_ = if (mp) "morning" else "evening"
        val ps = (holy?.o("psalms")?.optJSONArray(when_) ?: x.o("psalms").optJSONArray(when_)).strs()
        val L = src.o("lessons").let { it.optJSONObject(when_) ?: it }
        day(src.s("title").ifEmpty { "" }.let { if (it.isEmpty()) o.week else it })
        add(El.Cite(listOf(o.yr, o.week).filter { it.isNotEmpty() }.joinToString(" · ")))
        cf.moved?.let { note("The Prayer Book moves this year’s holy day out of this week: ${short(it)}.") }
        cf.also?.let { note("Today is also ${short(it)}; the Sunday comes first.") }
        part("Opening sentence")
        if (mp) { val hk = O.holyKind(d, C); val ss = (P.o("sentences").optJSONArray(O.mpSeason(d, hk)) ?: P.o("sentences").optJSONArray("At any Time")).arrs(); ss.getOrNull(Math.floorMod(dn, maxOf(1, ss.size)))?.let { if ('\n' in it.optString(0)) { ln(it.optString(0)); cite(it.optString(1)) } else quote(it.optString(0), it.optString(1)) } }
        else E.optJSONArray("sentences").arrs().let { ss -> ss.getOrNull(Math.floorMod(dn, maxOf(1, ss.size)))?.let { quote(it.optString(0), it.optString(1)) } }
        opt("Confession of sin (may be said)") { ln(if (mp && dn % 2 == 0) P.s("bid") else E.s("confessionBid")); rub("Silence may be kept."); ln(E.s("confession")); ln(E.s("absolution")); rub(E.s("absolutionNote")) }
        part("The Invitatory")
        if (mp) {
            val hk = O.holyKind(d, C); val an = P.optJSONArray("antiphons")?.optJSONArray(O.mpAntiphon(d, hk)); val at = an?.optString(1).orEmpty().replace(Regex("\\[Alleluia\\.\\]\\s*"), if (east) "Alleluia. " else "").trim()
            ln(P.s("opening")); ln(E.s("gloria") + alle(d))
            if (O.where(d).week == "Easter Week") { h("Christ our Passover", "Pascha nostrum · " + P.s("paschaCite")); rub("In Easter Week this is said in place of an invitatory psalm."); ln(P.s("pascha")) }
            else {
                if (at.isNotEmpty()) ant(at); h("Venite", "Psalm 95:1–7"); ln(P.s("venite")); if (at.isNotEmpty()) ant(at)
                opt("Or the Jubilate (Psalm 100)") { ln(P.s("jubilate")) }
                if (east) opt("Or Christ our Passover (until Pentecost)") { ln(P.s("pascha")) }
            }
        } else { ln(E.s("invitatory")); ln(E.s("gloria") + alle(d)); h("O Gracious Light", "Phos hilaron"); ln(E.s("phos")) }
        part(if (ps.size > 1) "The Psalms" else "The Psalm")
        ps.forEach { p -> h("Psalm " + p.replace(Regex("[\\[\\]]"), ""), if (p.startsWith("[")) "may be added" else ""); slot(p, "Psalm") }
        gl(E.s("gloria"))
        part("The Lessons")
        val keys = listOf("first", "second", "gospel").filter { L.s(it).isNotEmpty() }; val ct = O.mpCanticles(d, cf.holy)
        rub(if (keys.size > 2) "The Prayer Book appoints three readings for the day; one or two are read at each office. If three are read here, the Gospel comes after the second canticle." else "One or two readings, as appointed.")
        keys.forEachIndexed { i, q ->
            h(mapOf("first" to "First reading", "second" to "Second reading", "gospel" to "The Gospel")[q] + " · " + L.s(q)); slot(L.s(q)); say("", "The Word of the Lord. Thanks be to God.")
            if (i < 2) {
                if (mp) P.o("canticles").optJSONObject("${ct[i]}")?.let { k ->
                    h(k.s("name"), listOf(k.s("latin"), k.s("cite"), "Canticle ${ct[i]}").filter { it.isNotEmpty() }.joinToString(" · ")); rub(k.s("note"))
                    k.s("text").split(Regex("\n?(?=## )")).forEach { seg -> if (seg.startsWith("## ")) { h(seg.drop(3).substringBefore('\n')); ln(seg.substringAfter('\n', "")) } else ln(seg) }
                    if (k.optBoolean("gloria")) gl(E.s("gloria"))
                } else { h(if (i == 0) "The Song of Mary" else "The Song of Simeon", if (i == 0) "Magnificat · Luke 1:46–55" else "Nunc dimittis · Luke 2:29–32"); ln(E.s(if (i == 0) "magnificat" else "nunc")); gl(E.s("gloria")) }
            }
        }
        part("The Apostles’ Creed"); ln(E.s("creed"))
        part("The Prayers"); ln(E.s("salutation")); h("The Lord’s Prayer"); ln(E.s("lordsPrayer")); h("Suffrages"); ln(if (dn % 2 != 0) (if (mp) P.s("suffragesB") else E.s("suffragesB")) else E.s("suffragesA"))
        part("The Collects"); h("The Collect of the Day", short(cf.title)); C.optJSONArray(cf.title)?.optString(0)?.let { ln(it) } ?: note("Not found for this day.")
        val wk = if (mp) OfficeCal.MPWEEK[O.dow(d)] else WEEKDAY[O.dow(d)]
        h("A Collect for $wk"); ln((if (mp) P.o("collects") else E.o("weekday")).s(wk))
        h("A Prayer for Mission"); (if (mp) P else E).optJSONArray("mission").strs().let { m -> m.getOrNull(Math.floorMod(dn, maxOf(1, m.size)))?.let { ln(it) } }
        opt("The General Thanksgiving (may be said)") { ln(E.s("thanksgiving")) }
        if (mp) opt("A Prayer of St. Chrysostom (may be said)") { ln(P.s("chrysostom")) }
        part("The Dismissal"); ln(dismissal(E.s("dismissal"), d))
        (if (mp) P.optJSONArray("closing")?.optJSONArray(Math.floorMod(dn, maxOf(1, P.optJSONArray("closing")?.length() ?: 1))) else E.optJSONArray("grace"))?.let { quote(it.optString(0), it.optString(1)) }
        cite(if (mp) "Daily Morning Prayer, Rite Two, from the Book of Common Prayer (1979), which is in the public domain. Canticles as suggested in its table (p. 144). Psalms and readings from its Daily Office Lectionary, shown in the Bible edition you read, not the Prayer Book’s own psalter."
            else "Daily Evening Prayer, Rite Two, from the Book of Common Prayer (1979), which is in the public domain. Psalms and readings from its Daily Office Lectionary, shown in the Bible edition you read, not the Prayer Book’s own psalter.")
    }
    private val WEEKDAY = listOf("Sundays", "Peace", "Aid against Perils", "Protection", "the Presence of Christ", "Fridays", "Saturdays")

    /** An Order for Compline (BCP pp. 127-135). */
    private fun Doc.cp(c: Context, d: Int) {
        val OFF = data(c, "office"); val E = OFF.o("ep"); val P = OFF.o("cp"); val dn = d
        fun <T> pick(xs: List<T>) = xs[Math.floorMod(dn, xs.size)]
        day("An Order for Compline")
        part("Opening"); ln(P.s("opening")); ln(P.s("help"))
        opt("Confession of sin (may be said)") { ln(P.s("confessionBid")); rub("Silence may be kept."); ln(P.s("confession")); ln(P.s("absolution")) }
        part("The Invitatory"); ln(E.s("invitatory")); ln(E.s("gloria") + alle(d))
        val all = P.optJSONArray("psalms").arrs(); val pi = Math.floorMod(dn, maxOf(1, all.size))
        fun Doc.psalm(p: JSONArray) { h("Psalm " + p.optString(0), p.optString(1)); p.optJSONArray(2).arrs().forEach { v -> add(El.Ln(v.optString(0) + "  " + v.optString(1))) } }
        part("The Psalm"); all.getOrNull(pi)?.let { psalm(it) }; gl(E.s("gloria"))
        opt("The other psalms of Compline") { all.filterIndexed { i, _ -> i != pi }.forEach { psalm(it) } }
        part("The Reading"); P.optJSONArray("readings").arrs().takeIf { it.isNotEmpty() }?.let { pick(it) }?.let { quote(it.optString(0), it.optString(1)) }
        say("", "Thanks be to God."); rub("A hymn suitable for the evening may be sung.")
        part("The Prayers"); ln(P.s("responsory")); ln(P.s("kyrie")); h("The Lord’s Prayer"); ln(P.s("lordsPrayer")); ln(P.s("hear"))
        h("The Collect"); P.optJSONArray("collects").strs().takeIf { it.isNotEmpty() }?.let { ln(pick(it)) }
        if (OfficeCal.dow(d) == 6) { h("A Collect for Saturdays"); ln(P.s("saturday")) }
        P.optJSONArray("prayers").strs().takeIf { it.isNotEmpty() }?.let { ln(pick(it)) }
        rub("Silence may be kept, and free intercessions and thanksgivings may be offered.")
        val an = P.s("antiphon") + if (OfficeCal.eastertide(d)) " Alleluia, alleluia, alleluia." else ""
        part("The Song of Simeon"); ant(an); ln(E.s("nunc")); gl(E.s("gloria")); ant(an)
        part("The Dismissal"); ln(E.s("dismissal")); ln(P.s("blessing"))
        cite("An Order for Compline from the Book of Common Prayer (1979), which is in the public domain, with the Prayer Book’s own psalter.")
    }

    private val DOW = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    /** Great Vespers of the Byzantine rite (site/bible/vespers.js). */
    private fun Doc.bv(c: Context, d: Int) {
        val V = data(c, "vespers"); val dow = DOW[OfficeCal.dow(d)]
        day("Great Vespers")
        rub("The Byzantine evening office, as the Orthodox and the Byzantine Catholic churches pray it: its fixed parts. The hymns that change with the day and the tone are in the Octoechos and the Menaion and are not given here.")
        fun Doc.pk(x: JSONArray?, day: String) { h("Prokeimenon", "$day evening · " + x?.optString(2).orEmpty()); say("Choir", x?.optString(0).orEmpty()); x?.optJSONArray(1).strs().forEach { say("Verse", it) } }
        V.optJSONArray("s").arrs().forEach { sec ->
            part(sec.optString(0))
            sec.optJSONArray(1).arrs().forEach { it ->
                when (it.optString(0)) {
                    "ps" -> { h("Psalm " + it.optString(1), it.optString(2)); slot(it.optString(1), "Psalm") }
                    "lit" -> it.optJSONArray(1).strs().forEach { x -> say("", x + " " + it.optString(2)) }
                    "pk" -> { val m = it.optJSONObject(1); pk(m?.optJSONArray(dow), dow); opt("The prokeimena of the other evenings") { DOW.filter { x -> x != dow }.forEach { x -> pk(m?.optJSONArray(x), x) } } }
                    else -> items(JSONArray().put(it)) { false }
                }
            }
        }
        cite(V.s("src"))
    }

    private const val HOLY = "From Maundy Thursday to the Saturday after Easter the Breviary has proper hours; they are not given here."

    /** Compline of the Roman Breviary (site/bible/compline.js). */
    private fun Doc.rc(c: Context, d: Int) {
        val R = data(c, "compline"); val z = OfficeCal.rcSeason(d); val f = on(z)
        day("Compline of the Roman Breviary")
        if (z["holy"] == true) note("From Maundy Thursday to the Saturday after Easter the Breviary changes Compline; those changes are not given here.")
        R.optJSONArray("s").arrs().forEach { sec ->
            if (sec.optString(0) == "The Preces") opt("The Preces (omitted on Doubles and within Octaves)") { items(sec.optJSONArray(1), f) }
            else { part(sec.optString(0)); items(sec.optJSONArray(1), f) }
        }
        val k = z["bvm"] as? String ?: ""; val B = R.o("bvm"); val b = B.optJSONArray(k); val a = if (k == "almax") B.optJSONArray("alma") else b
        part("The Anthem of the Blessed Virgin")
        if (b != null && a != null) {
            h(b.optString(0)); rub(a.optString(1)); say("Antiphon", a.optString(2)); if (k == "almax") rub(b.optString(1))
            say("Verse", b.optString(3)); say("Answer", b.optString(4)); say("", "Let us pray."); say("", b.optString(5)); say("Answer", "Amen.")
            R.optJSONArray("after").strs().let { rub(it.getOrElse(0) { "" }); say("", it.getOrElse(1) { "" }) }; say("Answer", "Amen.")
        } else note("Between Maundy Thursday and Easter the Breviary gives no anthem here.")
        opt("The end of the office") { R.optJSONArray("end").strs().let { rub(it.getOrElse(0) { "" }); say("", it.getOrElse(1) { "" }) } }
        cite(R.s("src"))
    }

    fun lhHours(c: Context): List<Pair<String, String>> { val L = data(c, "littlehours"); return listOf("m", "l", "p", "t", "s", "n", "v").map { x -> x to when (x) { "p" -> L.o("p").s("name"); "v" -> "Vespers"; "l" -> "Lauds"; "m" -> "Mattins"; else -> L.o("h").o(x).s("name") } } }

    /** Terce, Sext or None (site/bible/littlehours.js). */
    private fun Doc.lh(c: Context, d: Int, k: String) {
        val L = data(c, "littlehours"); val H = L.o("h").o(k); val C = L.o("c"); val z = OfficeCal.lhSeason(d); val f = on(z); val pasch = z["paschal"] == true
        day(H.s("title")); if (z["holy"] == true) note(HOLY)
        part("The Beginning"); items(L.o("open").optJSONArray(k), f)
        val hy = H.optJSONArray("hymn").strs()
        part("The Hymn"); rub(C.s("hymnr")); hy(if (pasch) hy.dropLast(1) else hy); if (pasch) { rub(C.s("paschr")); hy(listOf(H.s("pasch"))) }
        val za = z["ant"] as? String ?: ""; val an = if (za.isNotEmpty() && za != "advent") H.o("ant").s(za) else ""
        part("The Psalms"); rub(C.s("psr").replaceFirst("%s", H.s("lauds")).replaceFirst("%s", H.s("name")))
        if (an.isNotEmpty()) say(if (za == "pasch") "Antiphon in Paschal time" else "Antiphon", an) else if (za == "advent") rub(C.s("advr").replace("%s", H.s("lauds"))) else note("Today the antiphon is proper to the day (from Lauds); it is not in the Psalter and not given here.")
        H.optJSONArray("ps").arrs().forEach { p -> h("Psalm " + p.optString(0), "Psalm " + p.optString(0).replace(Regex("^118"), "119") + " in the Hebrew numbering"); vs(p.optJSONArray(1)) }
        if (an.isNotEmpty()) say("Antiphon", an)
        part("The Chapter")
        val cap = (z["cap"] as? String)?.let { H.o("cap").optJSONArray(it) }
        fun Doc.resp(x: JSONArray) { h("Short Responsory"); x.optJSONArray(2).arrs().forEach { say(it.optString(0), it.optString(1)) }; say("Verse", x.optString(3)); say("Answer", x.optString(4)) }
        if (cap != null) { rub(C.s("capr")); h("Chapter", cap.optString(0)); say("", cap.optString(1)); say("Answer", "Thanks be to God."); resp(cap) }
        else { note("Today the Chapter is proper to the day; it is not in the Psalter and not given here.")
            if (z["resp"] == true) H.o("cap").optJSONArray("sun")?.let { note("On the Sundays from Septuagesima to the First Sunday in Lent the Sunday responsory is still said:"); resp(it) } }
        opt("The Preces (when they were said at Lauds)") { rub(C.s("precesr")); items(C.optJSONArray("preces"), f) }
        part("The Prayer"); items(C.optJSONArray("prayer"), f); note("The Prayer for the day is the collect of the Sunday or feast, from the Proper of the Breviary; it is not given here.")
        opt("The end of the office") { rub(C.s("endr")); items(C.optJSONArray("end"), f) }
        cite(L.s("src") + " " + C.s("feasts"))
    }

    /** Prime (littlehours.js p). */
    private fun Doc.prime(c: Context, d: Int) {
        val L = data(c, "littlehours"); val P = L.o("p"); val z = OfficeCal.lhPrime(d); val f = on(z)
        day(P.s("title")); if (z["holy"] == true) note(HOLY)
        P.optJSONArray("s").arrs().forEach { sec ->
            val body = Doc().apply { items(sec.optJSONArray(1), f) }
            val t = sec.optString(0)
            val n = if (t == "The Psalms" && f("ant_proper")) "Today the antiphon is proper to the day (from Lauds); it is not in the Psalter and not given here."
                else if (t == "The Short Lesson" && f("lnone")) "At this time of year the Short Lesson is proper to the day; it is not in the Psalter and not given here." else null
            if (n != null) body.add(minOf(1, body.size), El.Note(n))
            if (t == "The Preces") add(El.Opt(if (f("sun")) "The Preces (omitted on Doubles and within Octaves)" else "The Preces (the longer weekday form)", body, false)) else { part(t); addAll(body) }
        }
        cite(L.s("src") + " " + P.s("feasts"))
    }

    private fun Doc.none(s: String) = note(s)

    /** Mattins (site/bible/romanmattins.js). */
    private fun Doc.mm(c: Context, d: Int) {
        val M = data(c, "romanmattins"); val z = OfficeCal.mmSeason(d); val f = on(z); val dow = OfficeCal.dow(d); val S = M.o("sun"); val Wd = M.at("w", dow); val C = M.o("c")
        val ORD = listOf("First", "Second", "Third", "Fourth", "Fifth", "Sixth", "Seventh", "Eighth", "Ninth"); val za = z["ant"] as? String ?: ""; val vk = z["vk"] as? String ?: "year"
        fun Doc.lessons(ab: Int, bl: List<String>, first: Int, last: Boolean) {
            rub(C.s("paterr")); items(C.optJSONArray("pater"), f); rub(C.s("absr")); say("", M.optJSONArray("abs").strs().getOrElse(ab) { "" }); say("Answer", "Amen.")
            bl.forEachIndexed { i, b -> val o = ORD[first + i]
                rub(C.s("readr")); say("", C.s("jube")); h("$o Blessing"); say("", b); say("Answer", "Amen."); rub(C.s("lessr").replace("%s", o)); say("", C.s("tuautem")); say("Answer", C.s("deo"))
                if (i < 2) rub(C.s("respr").replace("%s", o)) else if (!(last && f("te"))) rub(C.s("resp3").replace("%s", o)) }
            none("The Lessons and Responsories are proper to the day, from Scripture, the Fathers or the life of the saint, and are in the Proper of the Breviary; they are not given here.")
        }
        fun Doc.verse(k: Int, own: JSONArray?) { val v = if (vk == "year") own ?: M.optJSONArray("vs")?.optJSONObject(k)?.optJSONArray("year") else M.optJSONArray("vs")?.optJSONObject(k)?.optJSONArray(vk); rub(C.s("vr")); say("Verse", v?.optString(0).orEmpty()); say("Answer", v?.optString(1).orEmpty()) }
        day((if (dow > 0) Wd.s("name") else "Sunday") + " at Mattins"); if (z["holy"] == true) none(HOLY); if (dow > 0) rub(C.s("week"))
        part("The Beginning"); items(M.optJSONArray("open"), f)
        val inv = if (dow > 0) Wd.s("inv") else S.s("inv"); val half = inv.split("* ").getOrElse(1) { inv }; val full = inv.replace("* ", "")
        part("The Invitatory")
        if (f("inv")) { rub(if (dow > 0) Wd.s("invr").ifEmpty { C.s("invpr") } else S.s("invr")); say("Invitatory", full); say("Repetition", full) }
        else none("Today the Invitatory is proper to the season or the day; it is not in the Psalter and not given here. It is said with this Psalm in the same way.")
        h("Psalm 94", "Psalm 95 in the Hebrew numbering"); val vr = M.optJSONArray("vr").strs()
        M.optJSONArray("venite").strs().forEachIndexed { i, v -> add(El.Vs(v)); if (f("inv")) say("", if (vr.getOrNull(i) == "w") full else half) }; if (f("inv")) say("", full)
        val summer = f("summer")
        part("The Hymn"); if (f("hymn")) { rub(if (dow > 0) C.s("whymnr") else if (summer) S.s("summerr") else S.s("hymnr")); hy((if (dow > 0) Wd.optJSONArray("hymn") else if (summer) S.optJSONArray("summer") else S.optJSONArray("hymn")).strs()) }
        else none("Today the hymn is proper to the season or the day; it is not in the Psalter and not given here.")
        val bless = M.optJSONArray("bless").strs()
        if (dow == 0) S.optJSONArray("n")?.let { ns -> (0 until ns.length()).forEach { k -> val N = ns.getJSONObject(k)
            part(N.s("name")); val ants = if (za == "pasch") null else N.optJSONArray(za)
            if (za == "pasch") { rub(C.s("paschr")); say("Antiphon", N.optJSONArray("pasch")?.optString(0).orEmpty()) }
            N.optJSONArray("ps").arrs().forEachIndexed { i, g -> ants?.optJSONArray(i)?.let { say("Antiphon", it.optString(0)) }; items(g, f); ants?.optJSONArray(i)?.let { say("Antiphon", it.optString(1)) } }
            if (za == "pasch") say("Antiphon", N.optJSONArray("pasch")?.optString(1).orEmpty())
            if (k == 0) rub(C.s("glr"))
            verse(k, null); lessons(k, if (k > 0) bless.subList(3 * k, minOf(bless.size, 3 * k + 3)) else listOf(bless.getOrElse(0) { "" }, S.s("bless2"), bless.getOrElse(2) { "" }), 3 * k, k == 2)
        } } else {
            val set = (dow - 1) % 3; val bl = if (set == 2) listOf(C.s("blessw"), bless.getOrElse(7) { "" }, bless.getOrElse(8) { "" }) else bless.subList(3 * set, minOf(bless.size, 3 * set + 3)); val pa = za == "pasch"
            part("The Nocturn"); rub(C.s("one")); if (pa) { rub(C.s("paschr")); say("Antiphon", C.optJSONArray("wpasch")?.optString(0).orEmpty()) }
            Wd.optJSONArray("ps").arrs().forEachIndexed { i, g -> val a = Wd.optJSONArray("ant")?.optJSONArray(i); if (!pa && a != null) say("Antiphon", a.optString(0)); items(g, f); if (!pa && a != null) say("Antiphon", a.optString(1)) }
            if (pa) say("Antiphon", C.optJSONArray("wpasch")?.optString(1).orEmpty())
            verse(set, if (vk == "year") Wd.optJSONArray("v") else null); rub(C.s("threer")); lessons(set, bl, 0, true)
        }
        part("We praise Thee, O God"); rub(C.s("tedeumr"))
        if (f("te")) M.optJSONArray("te").strs().forEach { add(El.Vs(it)) } else none(if (dow > 0) "Today the third Lesson is followed by its Responsory, and the Te Deum is not said." else "Today the ninth Lesson is followed by its Responsory, and the Te Deum is not said.")
        opt("When Mattins are said apart from Lauds") { rub(C.s("endr")); items(C.optJSONArray("end"), f) }
        cite(M.s("src") + " " + C.s("feasts"))
    }

    /** Lauds (site/bible/romanlauds.js). */
    private fun Doc.rl(c: Context, d: Int) {
        val R = data(c, "romanlauds"); val z = OfficeCal.rlSeason(d); val f = on(z); val dow = OfficeCal.dow(d); val S = R.o("sun"); val Wd = R.at("w", dow); val C = R.o("c")
        val sunPs = f("sunPs"); val groups = (if (sunPs) S else Wd).optJSONArray("ps").arrs()
        val ants = if (sunPs) (if (f("paschal") && dow > 0) S.optJSONArray("pasch") else if (f("ant")) S.optJSONArray("ant") else null) else if (f("ant")) Wd.optJSONArray("ant") else null
        day((if (dow > 0) Wd.s("name") else "Sunday") + " at Lauds"); if (z["holy"] == true) none(HOLY); if (dow > 0) rub(if (f("paschal")) C.s("feasts") else C.s("weekr"))
        part("The Beginning"); items(C.optJSONArray("open"), f)
        part("The Psalms"); rub(C.s("psr"))
        if (sunPs && ants == null) none(if (dow == 0 && f("lent")) "On the Sundays from Septuagesima to Palm Sunday the antiphons, and the order of the psalms, are given in the Proper of the Season, which is not in this edition; the Psalter's Sunday psalms are shown." else "Today the antiphons are proper to the season or the day; they are not in the Psalter and not given here.")
        groups.forEachIndexed { i, g -> val a = ants?.optJSONArray(i); a?.let { say("Antiphon", it.optString(0)) }; items(g, f); a?.let { say("Antiphon", it.optString(1)) } }
        val cap = (if (dow > 0) C.optJSONArray("wcap") else S.optJSONArray("cap"))
        part("The Chapter"); if (f("cap") && cap != null) { rub(if (dow > 0) C.s("wcapr") else C.s("capr")); h("Chapter", cap.optString(0)); say("", cap.optString(1)); say("Answer", "Thanks be to God."); rub(C.s("capa")) }
        else none("Today the Chapter is proper to the season or the day; it is not in the Psalter and not given here.")
        val summer = f("summer"); val v = if (dow > 0) C.optJSONArray("wv") else S.optJSONArray("v")
        part("The Hymn")
        if (f("hymn")) { if (dow == 0) { rub(C.s("hymnr")); if (summer) rub(C.s("summerr")) }; hy((if (dow > 0) Wd.optJSONArray("hymn") else if (summer) S.optJSONArray("summer") else S.optJSONArray("hymn")).strs()) }
        else none("Today the hymn is proper to the season or the day; it is not in the Psalter and not given here.")
        if (f("v")) { if (dow == 0) rub(C.s("vr")); say("Verse", v?.optString(0).orEmpty()); say("Answer", v?.optString(1).orEmpty()) } else none("Today the Verse is proper to the season or the day; it is not given here.")
        val ba = if (dow > 0 && f("ben")) Wd.s("ben") else ""
        part("The Song of Zacharias"); rub(C.s("benr"))
        if (ba.isNotEmpty()) say("Antiphon", ba) else none(if (dow > 0) "Today the antiphon at the Benedictus is proper to the season or the day; it is not given here." else "On Sunday the antiphon at the Benedictus is proper to the day; it is not in the Psalter and not given here.")
        h("Benedictus", C.s("bent").removeSuffix(".") + " Luke i. 68"); vs(C.optJSONArray("ben")); rub(C.s("glr")); if (ba.isNotEmpty()) say("Antiphon", ba)
        part("The Prayer"); items(C.optJSONArray("prayer"), f); none("The Prayer for the day is the collect of the Sunday or feast, from the Proper of the Breviary; it is not given here.")
        if (dow > 0) opt("The Preces (weekdays of Advent and Lent, Ember Days and fasting vigils)", f("preces")) { rub(C.s("precesr")); items(C.optJSONArray("preces"), f) }
        opt("The common Commemorations (when they are said)") { rub(C.s("commr")); if (f("crossp")) { rub(C.s("crosspr")); items(C.optJSONArray("crossp"), f) } else items(C.optJSONArray("comm"), f) }
        part("The End"); items(C.optJSONArray("end"), f)
        (z["bvm"] as? String)?.takeIf { it.isNotEmpty() }?.let { k -> val B = R.o("bvm"); h("Anthem of the Blessed Virgin"); rub(B.o("name").s(k)); items(B.optJSONArray(k), f); if (k == "alma") items(B.optJSONArray(if (f("almax")) "almax" else "almaw"), f); items(C.optJSONArray("bless"), f) }
        cite(R.s("src") + " " + C.s("feasts"))
    }

    /** Vespers (site/bible/romanvespers.js). */
    private fun Doc.rv(c: Context, d: Int) {
        val R = data(c, "romanvespers"); val z = OfficeCal.rvSeason(d); val f = on(z); val dow = OfficeCal.dow(d); val D = R.at("d", dow); val C = R.o("c"); val sat = dow == 6; val pa = f("paschal")
        day(D.s("name") + " at Vespers"); if (z["holy"] == true) none(HOLY); if (sat) none("Saturday Vespers are the first Vespers of the Sunday that follows."); if (dow > 0) rub(C.s("weekr"))
        part("The Beginning"); items(R.optJSONArray("open"), f)
        part("The Psalms"); rub(C.s("psr")); if (pa) say("Antiphon for Paschal time", C.s("paschant"))
        D.optJSONArray("ps").arrs().forEachIndexed { i, p -> val a = D.optJSONArray("ant")?.optJSONArray(i); if (!pa && a != null) say("Antiphon", a.optString(0)); items(JSONArray().put(JSONArray().put("ps").put(p.optString(0)).put(p.optString(1))), f); if (!pa && a != null) say("Antiphon", a.optString(1)) }
        if (pa) say("Antiphon", C.s("pasch3")); if (dow == 0) none("On the Sundays of Advent and on feasts the antiphons are proper to the day; they are not in the Psalter and not given here.")
        val cap = C.optJSONArray(if (sat) "satcap" else "cap")
        part("The Chapter"); if (f("cap") && cap != null) { rub(C.s(if (sat) "satcapr" else "capr")); h("Chapter", cap.optString(0)); say("", cap.optString(1)); say("Answer", "Thanks be to God."); rub(C.s("capa")) }
        else none("Today the Chapter is proper to the season or the day; it is not in the Psalter and not given here.")
        val v = C.optJSONArray(if (sat) "satv" else "v")
        part("The Hymn"); if (f("hymn")) { rub(C.s(if (sat) "sathymnr" else "hymnr")); hy(D.optJSONArray("hymn").strs()); rub(C.s("vr")); say("Verse", v?.optString(0).orEmpty()); say("Answer", v?.optString(1).orEmpty()) }
        else none("Today the hymn and its Verse are proper to the season or the day; they are not in the Psalter and not given here.")
        val ma = if (f("mag")) D.s("mag") else ""
        part("The Song of the Blessed Virgin"); rub(C.s("magr"))
        if (ma.isNotEmpty()) say("Antiphon", ma) else none(if (dow == 0) "On Sunday the antiphon at the Magnificat is proper to the day; it is not in the Psalter and not given here." else "Today the antiphon at the Magnificat is proper to the season or the day; it is not given here.")
        h("Magnificat", C.s("magt") + " Luke i. 46"); vs(C.optJSONArray("mag")); rub(C.s("glr")); if (ma.isNotEmpty()) say("Antiphon", ma)
        opt("The Preces (weekdays of Advent and Lent, Ember Days and fasting vigils)", f("preces")) { rub(C.s("precesr")); items(C.optJSONArray("preces"), f) }
        part("The Prayer"); items(C.optJSONArray("prayer"), f); none(if (sat) C.s("satprayer") else "The Prayer for the day is the collect of the Sunday or feast, from the Proper of the Breviary; it is not given here.")
        opt("The common Commemorations (when they are said)") { rub(C.s("commr")); if (f("crossp")) { rub(C.s("crosspr")); items(C.optJSONArray("crossp"), f) } else items(C.optJSONArray("comm"), f) }
        part("The End"); items(C.optJSONArray("end"), f)
        cite(listOf(R.s("src"), C.s("feasts"), if (dow in 1..5) C.s("simple") else "").filter { it.isNotEmpty() }.joinToString(" "))
    }

    fun ohHours(c: Context, arm: Boolean) = data(c, "orientalhours").optJSONArray(if (arm) "arm" else "ag").let { a -> (0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it) } }

    /** The Armenian Hours and the Agpeya (site/bible/orientalhours.js). */
    private fun Doc.oh(c: Context, d: Int, arm: Boolean, k: String) {
        val O = data(c, "orientalhours"); val L = ohHours(c, arm); val H = L.firstOrNull { it.s("k") == k } ?: L.firstOrNull { it.s("k") == ohAuto(arm) } ?: L.firstOrNull() ?: return
        if (arm) {
            day("The Armenian Hours · " + H.s("title"))
            rub("The daily prayer of the Armenian Apostolic Church, from its Book of Hours (Zhamagirk), in the oldest manuscripts. The three day hours are given here; the night office, Matins, Prime, Vespers and the hours of Peace and of Rest are not.")
            note(H.s("about"))
            H.optJSONArray("s").arrs().forEach { sec -> part(sec.optString(0)); sec.optJSONArray(1).arrs().forEach { when (it.optString(0)) {
                "ps" -> { h(it.optString(1), it.optString(2)); slot(it.optString(1)) }
                "lit" -> O.optJSONArray("lit").arrs().forEach { x -> say(x.optString(1), x.optString(2)) }
                else -> items(JSONArray().put(it)) { false }
            } } }
            cite(O.s("armSrc"))
        } else {
            day("The Agpeya · " + H.s("name")); note(H.s("time") + ". " + H.s("theme"))
            note("The Coptic Book of Hours. Its own prayers are not given here, for want of a public-domain English translation; the psalms and the Gospel of each hour are, from your Bible edition."); rub(O.s("agOrder"))
            part("The beginning"); rub("The Lord’s Prayer and the Prayer of Thanksgiving, then:"); h("Psalm 50", "Psalm 51"); slot("Psalm 51")
            part("The psalms of the hour"); rub("The Agpeya numbers the psalms as the Greek Septuagint; your Bible may number them one higher.")
            H.optJSONArray("ps").arrs().forEach { p -> h("Psalm " + p.optString(0), p.optString(1)); slot(p.optString(1)) }
            part("The Gospel"); h(H.s("gospel")); slot(H.s("gospel"))
            cite(O.s("agSrc"))
        }
    }
}

/** The Daily Office screen: the office, the day (← date →) and, for the day hours, the hour. */
@Composable
fun OfficeScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current; val p = MaterialTheme.colorScheme
    val arg = toolArg.split('~')
    var kind by rememberSaveable { mutableStateOf(arg.firstOrNull { a -> Office.KINDS.any { it.first == a } } ?: Office.nowKind()) }
    var day by rememberSaveable { mutableStateOf(arg.firstNotNullOfOrNull { a -> Regex("(\\d{4})-(\\d\\d)-(\\d\\d)").matchEntire(a)?.groupValues?.let { OfficeCal.day(it[1].toInt(), it[2].toInt(), it[3].toInt()) } } ?: OfficeCal.today()) }
    var hour by rememberSaveable { mutableStateOf("") }
    val hours = remember(kind) { when (kind) { "rh" -> Office.lhHours(c); "ah", "ag" -> Office.ohHours(c, kind == "ah").map { it.optString("k") to it.optString("name") }; else -> emptyList() } }
    val hr = hour.takeIf { h -> hours.any { it.first == h } } ?: if (kind == "rh") Office.lhAuto() else Office.ohAuto(kind == "ah")
    val doc by produceState<List<El>?>(null, kind, day, hr) { value = null; value = withContext(Dispatchers.IO) { Office.build(c, kind, day, hr) } }
    val label = remember(day) { val x = OfficeCal.ymd(day); java.text.SimpleDateFormat("EEEE d MMMM yyyy", java.util.Locale.getDefault()).format(java.util.GregorianCalendar(x[0], x[1] - 1, x[2]).time) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(Titles.of(c, "ref-office"), style = MaterialTheme.typography.displaySmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Office.KINDS.forEach { (k, n) -> Chip(n, k == kind) { kind = k; hour = "" } } }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("←") { day-- }
                    Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Pill("→") { day++ }
                }
                if (day != OfficeCal.today()) Pill("Today") { day = OfficeCal.today() }
                if (hours.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { hours.forEach { (k, n) -> Chip(n, k == hr) { hour = k } } }
            }
        }
        val d = doc
        if (d == null) item { Text(tr("…"), color = p.onSurfaceVariant) } else items(d) { e -> Show(e, open) }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 32.dp)) }
    }
}

/** "V. " and "R. " lines are versicle and response; " *" marks the half-verse; an indented line is set in. */
private fun lines(t: String, accent: androidx.compose.ui.graphics.Color) = buildAnnotatedString {
    t.split(Regex("\n\n+")).forEachIndexed { i, par ->
        if (i > 0) append("\n\n")
        par.split('\n').forEachIndexed { j, l0 ->
            if (j > 0) append('\n')
            if (l0.firstOrNull()?.isWhitespace() == true) append("      ")
            var l = l0.trim()
            val star = l.endsWith(" *") || " * " in l
            when {
                l.startsWith("V. ") -> { withStyle(SpanStyle(color = accent)) { append("℣ ") }; append(l.drop(3)) }
                l.startsWith("R. ") -> { withStyle(SpanStyle(color = accent)) { append("℟ ") }; withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(l.drop(3)) } }
                star -> l.split(" * ").let { ps -> ps.forEachIndexed { k, s -> if (k > 0) withStyle(SpanStyle(color = accent)) { append(" * ") }; append(s.removeSuffix(" *")) }; if (l.endsWith(" *")) withStyle(SpanStyle(color = accent)) { append(" *") } }
                else -> append(l)
            }
        }
    }
}

@Composable
private fun Show(e: El, open: (String) -> Unit) {
    val p = MaterialTheme.colorScheme; val ty = MaterialTheme.typography; val muted = p.onSurfaceVariant
    when (e) {
        is El.Part -> Column(Modifier.padding(top = 18.dp)) { HorizontalDivider(color = p.outlineVariant); Text(e.t, style = ty.titleLarge, modifier = Modifier.padding(top = 14.dp)) }
        is El.Day -> Text(e.t, style = ty.headlineSmall, modifier = Modifier.padding(top = 8.dp))
        is El.H -> Column(Modifier.padding(top = 6.dp)) { Text(e.t, style = ty.titleMedium); if (e.sub.isNotEmpty()) Text(e.sub, style = ty.bodySmall, color = muted) }
        is El.Rub -> Text(e.t, style = ty.bodyMedium, fontStyle = FontStyle.Italic, color = p.primary)
        is El.Ln -> Text(lines(e.t, p.primary), style = ty.bodyLarge)
        is El.Vs -> Text(lines(e.t, p.primary), style = ty.bodyLarge)
        is El.Hy -> Text(e.t, style = ty.bodyLarge, modifier = Modifier.padding(start = 16.dp))
        is El.Ant -> Text(e.t, style = ty.bodyLarge, fontWeight = FontWeight.SemiBold)
        is El.Note -> Text(e.t, style = ty.bodyMedium, color = muted)
        is El.Gl -> Text(e.t, style = ty.bodyLarge, fontStyle = FontStyle.Italic)
        is El.Cite -> Text(e.t, style = ty.bodySmall, color = muted, modifier = Modifier.padding(top = 6.dp))
        is El.Quote -> Column { Text(e.t, style = ty.bodyLarge, fontStyle = FontStyle.Italic); if (e.cite.isNotEmpty()) Text(e.cite, style = ty.bodySmall, color = muted) }
        is El.Say -> Text(buildAnnotatedString {
            if (e.sp.isNotEmpty()) withStyle(SpanStyle(color = p.primary, fontStyle = FontStyle.Italic)) { append(e.sp + if (e.sp.last().isDigit() || e.sp == "Thrice") (if (e.sp == "Thrice") ": " else " ") else ". ") }
            append(e.t)
        }, style = ty.bodyLarge)
        is El.Opt -> {
            var shown by rememberSaveable(e.t) { mutableStateOf(e.open) }
            Column(Modifier.fillMaxWidth()) {
                Text((if (shown) "▾  " else "▸  ") + e.t, style = ty.titleSmall, color = p.primary,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { shown = !shown }.padding(vertical = 10.dp))
                AnimatedVisibility(shown) { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { e.xs.forEach { Show(it, open) } } }
            }
        }
        is El.Slot -> {
            val c = LocalContext.current
            val r by produceState<Office.Read?>(null, e.ref, e.book) { value = withContext(Dispatchers.IO) { Office.read(c, e.ref, e.book) } }
            val x = r
            when {
                x == null -> Text(tr("…"), color = muted)
                x.verses.isEmpty() -> Text(tr("Open this reading in the Bible"), style = ty.bodyMedium, color = p.primary, modifier = Modifier.clickable { open("bible~${x.ed}~${x.code}~${x.ch}~${x.v}") })
                else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (x.poetry) x.verses.forEach { v -> Row { Text("${v.n}", style = ty.labelSmall, color = muted, modifier = Modifier.width(28.dp).padding(top = 4.dp)); Text(v.text, style = ty.bodyLarge) } }
                    else Text(x.verses.joinToString(" ") { it.text }, style = ty.bodyLarge)
                    Text("${x.edName} · Open in the Bible", style = ty.bodySmall, color = p.primary, modifier = Modifier.clickable { open("bible~${x.ed}~${x.code}~${x.ch}~${x.v}") }.padding(vertical = 6.dp))
                }
            }
        }
    }
}
