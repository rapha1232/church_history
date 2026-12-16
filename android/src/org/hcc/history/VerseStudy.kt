package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The verse study of the page's Bible (js/bible.js openAt): the original words with the lexicon, the passages linked
 * to the verse, and how the churches and the Fathers read it. Data: bible/orig, bible/lex (study packs), bible/xref,
 * bible/fath and native/BIBX.json.
 */
internal object Study {
    private val calls = HashMap<String, Map<String, Any>>()
    /** Every __X("BOOK", data) call of a file, by book (or by key, for the lexicon). */
    @Synchronized internal fun file(c: Context, path: String): Map<String, Any> = calls.getOrPut(path) {
        val js = Bible.file(c, path); val out = HashMap<String, Any>()
        var i = js.indexOf("__"); while (i >= 0) {
            val open = js.indexOf('(', i); val next = js.indexOf("\n__", open).let { if (it < 0) js.length else it + 1 }
            try { val a = JSONArray("[" + js.substring(open + 1, js.lastIndexOf(')', next - 1)) + "]"); out[if (a.length() > 1) a.getString(a.length() - 2) else ""] = a.get(a.length() - 1) } catch (_: Exception) { }
            i = if (next >= js.length) -1 else js.indexOf("__", next)
        }
        if (out.isEmpty()) emptyMap<String, Any>().also { return it } else out   // a missing pack: try again next time
    }
    internal fun pick(a: Any?, k: Int): Any? { val x = a as? JSONArray ?: return null; for (i in 0 until x.length()) x.optJSONArray(i)?.let { if (it.optInt(0) == k) return it.opt(1) }; return null }

    private val HEB = "GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SOL ISA JER LAM EZE DAN HOS JOE AMO OBA JON MIC NAH HAB ZEP HAG ZEC MAL".split(" ").toSet()
    private val NT = "MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV".split(" ").toSet()
    fun origBook(b: String) = when (b) { "ESG" -> null; "DNG" -> "DAN"; else -> b }
    fun nt(b: String) = b in NT
    private val GREEKPS = setOf("dra", "lxx", "lxxg", "vul")
    private fun greekToHeb(c: Int) = when { c <= 8 || c >= 148 -> c; c == 9 -> 9; c <= 112 -> c + 1; c == 113 -> 114; c == 114 || c == 115 -> 116; c <= 145 -> c + 1; else -> 147 }
    /** The Hebrew (and English) chapter number: the Greek Psalter numbers most psalms one lower. */
    fun engCh(src: String, b: String, ch: Int) = if (b == "PSA" && src in GREEKPS) greekToHeb(ch) else ch

    /** [form, transliteration, gloss, Strong's number, morphology] for each word of the verse. */
    fun words(c: Context, b: String, ch: Int, v: Int): List<JSONArray>? {
        val ob = origBook(b)?.takeIf { it in HEB || it in NT } ?: return null
        return (pick(pick(file(c, "bible/orig/${Bible.group(c, ob)}.js")[ob], ch), v) as? JSONArray)?.let { a -> (0 until a.length()).mapNotNull(a::optJSONArray) }
    }
    /** [lemma, transliteration, part of speech, gloss, definition] */
    fun lex(c: Context, id: String): JSONArray? {
        val L = file(c, "bible/lex/${if (id.startsWith("G")) "g" else "h"}.js").values.firstOrNull() as? JSONObject ?: return null
        val base = id.replace(Regex("[A-Z]$"), "")
        return listOf(id, base, base + "A", base + "G", base + "H").firstNotNullOfOrNull { L.optJSONArray(it) }
    }
    class X(val b: String, val c: Int, val v: Int, val v2: Int, val label: String, val n: Int)
    fun xrefs(c: Context, b: String, ch: Int, v: Int): List<X> {
        val ob = origBook(b) ?: b
        val s = pick(pick(file(c, "bible/xref/${Bible.group(c, ob)}.js")[ob], ch), v) as? String ?: return emptyList()
        return s.split('|').mapNotNull { Regex("^([1-3A-Z]{3})(\\d+):(\\d+)(?:-(\\d+)(?::(\\d+))?)?~(\\d+)$").matchEntire(it)?.groupValues?.let { m ->
            X(m[1], m[2].toInt(), m[3].toInt(), if (m[5].isEmpty()) m[4].toIntOrNull() ?: 0 else 0,
                "${m[2]}:${m[3]}" + (if (m[5].isNotEmpty()) "–${m[4]}:${m[5]}" else if (m[4].isNotEmpty()) "–${m[4]}" else ""), m[6].toInt())
        } }
    }
    /** [from verse, to verse, author, work, text, date, date kind, tradition] */
    fun fathers(c: Context, b: String, ch: Int, v: Int): List<JSONArray> {
        val ob = origBook(b) ?: b
        val a = pick(file(c, "bible/fath/${Bible.group(c, ob)}.js")[ob], ch) as? JSONArray ?: return emptyList()
        return (0 until a.length()).mapNotNull(a::optJSONArray).filter { v >= it.optInt(0) && v <= it.optInt(1) }
            .sortedWith(compareBy({ if (it.optInt(0) == v) 0 else 1 }, { it.optInt(1) - it.optInt(0) })).take(8)
    }
    /** Each cross-reference with its edition, book name and text (shortened), in the reader's edition when it has the book. */
    fun linked(c: Context, ed: String, b: String, ch: Int, v: Int): List<Pair<X, Triple<String, String, String>?>> {
        val eds = Bible.editions(c)
        return xrefs(c, b, ch, v).map { x ->
            // cross-references number the psalms as the Hebrew: an edition with the Greek numbering is passed over for them
            val e = (eds.filter { it.id == ed } + eds.filter { it.id == "web" } + eds).firstOrNull { e -> e.books.any { it.code == x.b && !(x.b == "PSA" && it.src in GREEKPS) } }
            val bk = e?.books?.first { it.code == x.b }
            val t = if (bk == null) "" else Bible.chapter(c, bk, x.c)?.filter { it.n >= x.v && it.n <= maxOf(x.v, x.v2) }?.joinToString(" ") { it.text.replace("[", "").replace("]", "") }.orEmpty()
            Pair(x, if (e == null || bk == null) null else Triple(e.id, bk.name, if (t.length > 260) t.take(250).substringBeforeLast(' ') + " …" else t))
        }
    }
    private var bx: JSONObject? = null
    /** "How the churches read": [book, chapter, from, to, title, [[tradition, reading]], note], with the quotations of each. */
    fun trads(c: Context, b: String, ch: Int, v: Int): List<Pair<JSONArray, JSONArray>> {
        val B = bx ?: (try { JSONObject(Widgets.asset(c, "native/BIBX.json")) } catch (_: Exception) { JSONObject() }).also { bx = it }
        val ob = origBook(b) ?: b; val t = B.optJSONArray("trad") ?: return emptyList()
        return (0 until t.length()).mapNotNull(t::optJSONArray).filter { it.optString(0) == ob && it.optInt(1) == ch && v >= it.optInt(2) && v <= it.optInt(3) }
            .map { it to (B.optJSONObject("tq")?.optJSONArray("${it.optString(0)}.${it.optInt(1)}.${it.optInt(2)}") ?: JSONArray()) }
    }

    private val GPOS = mapOf("N" to "noun", "V" to "verb", "A" to "adjective", "T" to "article", "P" to "personal pronoun", "R" to "relative pronoun", "C" to "reciprocal pronoun", "D" to "demonstrative pronoun",
        "K" to "correlative pronoun", "I" to "interrogative pronoun", "X" to "indefinite pronoun", "Q" to "correlative pronoun", "F" to "reflexive pronoun", "S" to "possessive pronoun", "ADV" to "adverb",
        "CONJ" to "conjunction", "PREP" to "preposition", "PRT" to "particle", "INJ" to "interjection", "COND" to "conditional", "HEB" to "Hebrew word", "ARAM" to "Aramaic word")
    private val GCASE = mapOf('N' to "nominative", 'G' to "genitive", 'D' to "dative", 'A' to "accusative", 'V' to "vocative"); private val GNUM = mapOf('S' to "singular", 'P' to "plural"); private val GGEN = mapOf('M' to "masculine", 'F' to "feminine", 'N' to "neuter")
    private val GTENSE = mapOf('P' to "present", 'I' to "imperfect", 'F' to "future", 'A' to "aorist", 'R' to "perfect", 'L' to "pluperfect")
    private val GVOICE = mapOf('A' to "active", 'M' to "middle", 'P' to "passive", 'E' to "middle or passive", 'D' to "middle (deponent)", 'O' to "passive (deponent)", 'N' to "middle or passive (deponent)")
    private val GMOOD = mapOf('I' to "indicative", 'S' to "subjunctive", 'O' to "optative", 'M' to "imperative", 'N' to "infinitive", 'P' to "participle", 'R' to "imperative participle")
    private val PERSON = listOf("first", "second", "third")
    private fun cng(s: String) = Regex("^([NGDAV])([SP])([MFN])?").find(s)?.groupValues?.let { m -> listOfNotNull(GCASE[m[1][0]], GNUM[m[2][0]], m[3].firstOrNull()?.let { GGEN[it] }).joinToString(" ") } ?: ""
    /** "V-AAI-3S" → "verb, aorist, active, indicative, third person singular" (the page's gmorph). */
    fun gmorph(code: String): String {
        val p = code.split('-'); val pos = p[0]; val out = mutableListOf(GPOS[pos] ?: pos)
        if (pos == "V") {
            val t = p.getOrElse(1) { "" }.removePrefix("2")
            Regex("^([PIFARL])([AMPEDON])([ISOMNPR])").find(t)?.groupValues?.let { m -> out += (if (p.getOrElse(1) { "" }.startsWith("2")) "second " else "") + GTENSE[m[1][0]]; out += GVOICE[m[2][0]]!!; out += GMOOD[m[3][0]]!! }
            p.getOrNull(2)?.let { x -> out += Regex("^([123])([SP])$").matchEntire(x)?.groupValues?.let { PERSON[it[1].toInt() - 1] + " person " + GNUM[it[2][0]] } ?: cng(x) }
        } else if (p.size > 1) {
            Regex("^([123])(.*)$").matchEntire(p[1])?.groupValues?.let { out += PERSON[it[1].toInt() - 1] + " person"; out += cng(it[2]) } ?: run { out += cng(p[1]) }
            when (p.getOrNull(2)) { "C" -> out += "comparative"; "S" -> out += "superlative"; "P" -> out += "proper name" }
        }
        return out.filter { it.isNotEmpty() }.joinToString(", ")
    }
    private val HPOS = mapOf('N' to "noun", 'V' to "verb", 'A' to "adjective", 'P' to "pronoun", 'R' to "preposition", 'C' to "conjunction", 'D' to "adverb", 'T' to "particle", 'S' to "suffix")
    private val HSTEM = mapOf('q' to "Qal", 'N' to "Niphal", 'p' to "Piel", 'P' to "Pual", 'h' to "Hiphil", 'H' to "Hophal", 't' to "Hithpael", 'o' to "Polel", 'O' to "Polal", 'r' to "Hithpolel", 'm' to "Poel", 'M' to "Poal",
        'k' to "Palel", 'K' to "Pulal", 'Q' to "Qal passive", 'l' to "Pilpel", 'L' to "Polpal", 'f' to "Hithpalpel", 'D' to "Nithpael", 'j' to "Pealal", 'i' to "Pilel", 'u' to "Hothpaal", 'c' to "Tiphil", 'v' to "Hishtaphel", 'w' to "Nithpalel", 'y' to "Nithpoel", 'z' to "Hithpoel")
    private val HCONJ = mapOf('p' to "perfect (qatal)", 'q' to "sequential perfect (weqatal)", 'i' to "imperfect (yiqtol)", 'w' to "sequential imperfect (wayyiqtol)", 'h' to "cohortative", 'j' to "jussive", 'v' to "imperative",
        'r' to "participle (active)", 's' to "participle (passive)", 'a' to "infinitive absolute", 'c' to "infinitive construct")
    private val HG = mapOf('m' to "masculine", 'f' to "feminine", 'b' to "both genders", 'c' to "common"); private val HN = mapOf('s' to "singular", 'p' to "plural", 'd' to "dual"); private val HST = mapOf('a' to "absolute", 'c' to "construct", 'd' to "determined")
    private val HT = mapOf('a' to "affirmation", 'd' to "definite article", 'e' to "exhortation", 'i' to "interrogative", 'j' to "interjection", 'm' to "demonstrative", 'n' to "negative", 'o' to "direct-object marker", 'r' to "relative")
    private val HNT = mapOf('c' to "common", 'g' to "gentilic", 'p' to "proper name")
    /** "HVqw3ms" → "verb, Qal, sequential imperfect (wayyiqtol), third person, masculine, singular" (the page's hmorph). */
    fun hmorph(code: String): String {
        if (code.isEmpty()) return ""
        val s = code.drop(1); val p = s.firstOrNull() ?: return ""; val out = mutableListOf((if (code[0] == 'A') "Aramaic " else "") + (HPOS[p] ?: "$p"))
        fun at(x: String, i: Int) = x.getOrNull(i)
        fun person(x: String): String { if (x.firstOrNull()?.isDigit() == true && x[0] in "123") { out += PERSON[x[0] - '1'] + " person"; return x.drop(1) }; return x }
        when (p) {
            'V' -> { out += HSTEM[at(s, 1)] ?: ""; out += HCONJ[at(s, 2)] ?: ""; val r = person(s.drop(3)); out += HG[at(r, 0)] ?: ""; out += HN[at(r, 1)] ?: ""; out += HST[at(r, 2)] ?: "" }
            'N' -> { out += HNT[at(s, 1)] ?: ""; out += HG[at(s, 2)] ?: ""; out += HN[at(s, 3)] ?: ""; out += HST[at(s, 4)] ?: "" }
            'A' -> { out += HG[at(s, 2)] ?: ""; out += HN[at(s, 3)] ?: ""; out += HST[at(s, 4)] ?: "" }
            'T' -> out += HT[at(s, 1)] ?: ""
            'P', 'S' -> { val x = person(s.drop(2)); out += HG[at(x, 0)] ?: ""; out += HN[at(x, 1)] ?: "" }
        }
        return out.filter { it.isNotEmpty() }.joinToString(", ")
    }
    /** The lexicon's definitions carry a little HTML. */
    fun plain(h: String) = h.replace(Regex("<br\\s*/?>"), "\n").replace(Regex("<[^>]+>"), "").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace(Regex("[ \t]*\n[ \t]*"), "\n").trim()
}

/** The verse study, over the Bible: Original, Links, Commentary. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun VerseStudy(ed: Bible.Edition, book: Bible.Book, ch: Int, v: Int, close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current; val p = MaterialTheme.colorScheme; val ty = MaterialTheme.typography; val muted = p.onSurfaceVariant
    var tab by rememberSaveable { mutableStateOf("orig") }
    val hch = Study.engCh(book.src, book.code, ch)
    val ob = Study.origBook(book.code) ?: book.code
    val title = "${book.name} $ch:$v"
    var adding by androidx.compose.runtime.remember { mutableStateOf<JSONObject?>(null) }
    adding?.let { AddToStudy(it) { adding = null }; return }   // one sheet at a time: this one comes back after
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = p.background) {
        Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(ed.name, style = ty.labelMedium, color = muted)
            Text(title, style = ty.headlineSmall)
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("orig" to "Original", "eds" to "Editions", "links" to "Links", "comm" to "Commentary").forEach { (k, n) -> Chip(n, k == tab) { tab = k } } }
        }
        val words by produceState<List<JSONArray>?>(null, book.code, ch, v) { value = withContext(Dispatchers.IO) { Study.words(c, book.code, hch, v) ?: emptyList() } }
        val links by produceState<List<Pair<Study.X, Triple<String, String, String>?>>?>(null, tab == "links", book.code, ch, v) {
            if (tab == "links") value = withContext(Dispatchers.IO) { Study.linked(c, ed.id, book.code, hch, v) }
        }
        val comm by produceState<Pair<List<Pair<JSONArray, JSONArray>>, List<JSONArray>>?>(null, tab == "comm", book.code, ch, v) {
            if (tab == "comm") value = withContext(Dispatchers.IO) { Study.trads(c, book.code, hch, v) to Study.fathers(c, book.code, hch, v) }
        }
        // the verse in every edition that has the book, with the wording that differs from this one marked (js/bible.js diffMark)
        val others by produceState<List<Pair<Bible.Edition, String>>?>(null, tab == "eds", book.code, ch, v) {
            if (tab == "eds") value = withContext(Dispatchers.IO) { Bible.editions(c).mapNotNull { e -> e.books.firstOrNull { it.code == book.code }?.let { bk ->
                val g0 = book.code == "PSA" && book.src in BibleData.GREEK_PS; val g1 = book.code == "PSA" && bk.src in BibleData.GREEK_PS
                val n = if (g0 == g1) ch else if (g0) BibleData.greekToHeb(ch) else BibleData.hebToGreek(ch)
                Bible.chapter(c, bk, n)?.firstOrNull { it.n == v }?.text?.replace("[", "")?.replace("]", "")?.let { e to it } } } }
        }
        // the list's builder runs later and reads state then: take the tab and its data together, now
        val shown = tab; val data: Any? = when (shown) { "orig" -> words; "links" -> links; "eds" -> others; else -> comm }
        var word by rememberSaveable(tab, v) { mutableStateOf(-1) }
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val d = data
            if (d == null) { item { Text(tr("…"), color = muted) }; return@LazyColumn }
            if (hch != ch) item { Text("Psalm $ch here is Psalm $hch in the Hebrew and English numbering.", style = ty.bodySmall, color = muted) }
            when (shown) {
                "orig" -> {
                    @Suppress("UNCHECKED_CAST") val ws = d as List<JSONArray>; val nt = Study.nt(ob)
                    if (ws.isEmpty()) item { Text(tr("No original-language words for this verse. The word-by-word text covers the Hebrew Old Testament and the Greek New Testament; it needs the study pack, which downloads once when you are online."), style = ty.bodyMedium, color = muted) }
                    else {
                        item { Text((if (nt) "Greek New Testament (NA28 text)" else "Hebrew Bible (Leningrad Codex)") + " · tap a word for the lexicon", style = ty.labelMedium, color = muted) }
                        item {
                            CompositionLocalProvider(LocalLayoutDirection provides if (nt) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ws.forEachIndexed { i, w ->
                                        Column(Modifier.clip(RoundedCornerShape(10.dp)).background(if (i == word) p.surfaceContainerHighest else p.surfaceContainer).clickable(role = Role.Button) { word = i }.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(w.optString(0).trimEnd('.', ',', ';', '·', ':'), style = ty.titleLarge)
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(w.optString(1), style = ty.bodySmall, fontStyle = FontStyle.Italic, color = p.primary)
                                                Text(w.optString(2), style = ty.bodySmall, color = muted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        ws.getOrNull(word)?.let { w ->
                            item {
                                val id = w.optString(3)
                                val e by produceState<JSONArray?>(null, id) { value = withContext(Dispatchers.IO) { Study.lex(c, id) } }
                                Card {
                                    val x = e
                                    if (x == null) Text("No lexicon entry for $id, or the lexicon is still downloading.", style = ty.bodyMedium, color = muted)
                                    else {
                                        Text(x.optString(0) + "  ", style = ty.headlineSmall)
                                        Text(x.optString(1) + " · " + id, style = ty.bodySmall, fontStyle = FontStyle.Italic, color = muted)
                                        Text(tr("“") + x.optString(3) + "”", style = ty.titleMedium)
                                        val mo = w.optString(4).let { m -> if (m.isEmpty()) "" else if (id.startsWith("G")) Study.gmorph(m) else Study.hmorph(m) }
                                        if (mo.isNotEmpty()) Text(tr("Here: ") + w.optString(0) + " · " + mo, style = ty.bodyMedium, color = p.primary)
                                        Text(Study.plain(x.optString(4)), style = ty.bodyMedium)
                                        Text(tr("How it is translated, and every place it is used") + " →", style = ty.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { close(); open("bible-word~$id") }.padding(vertical = 4.dp))
                                    }
                                }
                            }
                        }
                        item { Text(tr("Word data and lexicon: STEPBible.org (Tyndale House, Cambridge), CC BY 4.0, from the Greek of Abbott-Smith and the Hebrew of Brown–Driver–Briggs."), style = ty.bodySmall, color = muted) }
                    }
                    item { OrigExtras(book.code, ob, hch, v) { close(); open(it) } }
                }
                "eds" -> {
                    @Suppress("UNCHECKED_CAST") val xs = d as List<Pair<Bible.Edition, String>>
                    val base = xs.firstOrNull { it.first.id == ed.id }?.second?.split(Regex("\\s+")).orEmpty()
                    val english = setOf("kjv", "bsb", "web", "kjva", "dra", "webc", "webo")
                    item { Text(tr("Wording that differs from the") + " " + ed.short + " " + tr("is marked."), style = ty.labelMedium, color = muted) }
                    items(xs, key = { it.first.id }) { (e, t) ->
                        val w = t.split(Regex("\\s+"))
                        val keep = if (e.id != ed.id && e.id in english && ed.id in english) BibleData.lcs(base, w) else null
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { open("bible~${e.id}~${book.code}~$ch~$v") }.padding(vertical = 6.dp)) {
                            Text(e.short + " · " + e.name, style = ty.labelLarge, color = if (e.id == ed.id) p.primary else muted)
                            Text(androidx.compose.ui.text.buildAnnotatedString { w.forEachIndexed { i, x -> if (keep != null && !keep[i]) withStyle(androidx.compose.ui.text.SpanStyle(background = p.tertiaryContainer)) { append(x) } else append(x); append(" ") } }, style = ty.bodyLarge)
                        }
                    }
                }
                "links" -> {
                    @Suppress("UNCHECKED_CAST") val xs = d as List<Pair<Study.X, Triple<String, String, String>?>>
                    if (xs.isEmpty()) item { Text(tr("No cross-references for this verse."), style = ty.bodyMedium, color = muted) }
                    else {
                        item { Text(tr("Passages readers link to this verse, strongest first"), style = ty.labelMedium, color = muted) }
                        val max = xs.first().first.n.coerceAtLeast(1)
                        xs.forEach { (x, r) -> if (r != null) item {
                            Card(onClick = { close(); open("bible~${r.first}~${x.b}~${x.c}~${x.v}") }) {
                                Row { Text(r.second + " " + x.label, style = ty.titleSmall, modifier = Modifier.weight(1f)); Text(tr("●").repeat(1 + 4 * x.n / max).take(5), style = ty.labelSmall, color = p.primary) }
                                Text(r.third, style = ty.bodyMedium)
                            }
                        } }
                        item { Text(tr("Cross-references: OpenBible.info (CC BY), drawn from the Treasury of Scripture Knowledge and readers’ votes."), style = ty.bodySmall, color = muted) }
                    }
                }
                else -> {
                    @Suppress("UNCHECKED_CAST") val pr = d as Pair<List<Pair<JSONArray, JSONArray>>, List<JSONArray>>; val tr = pr.first; val fa = pr.second
                    tr.forEach { (t, qs) -> item {
                        Card {
                            Text("How the churches read ${book.name} ${t.optInt(1)}:${t.optInt(2)}" + (if (t.optInt(3) != t.optInt(2)) "–${t.optInt(3)}" else "") + " · " + t.optString(4), style = ty.labelLarge, color = muted)
                            (0 until (t.optJSONArray(5)?.length() ?: 0)).map { t.getJSONArray(5).getJSONArray(it) }.forEach { r ->
                                Text(r.optString(0), style = ty.titleSmall, color = p.primary)
                                Text(r.optString(1), style = ty.bodyMedium)
                                (0 until qs.length()).map(qs::getJSONArray).filter { it.optString(0) == r.optString(0) }.forEach { q ->
                                    Text(tr("“") + q.optString(3) + "”", style = ty.bodyMedium, fontStyle = FontStyle.Italic)
                                    Text(q.optString(2) + " →", style = ty.bodySmall, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { close(); open("ref-texts~" + q.optString(1)) })
                                }
                            }
                            if (t.optString(6).isNotEmpty()) Text(t.optString(6), style = ty.bodySmall, color = muted)
                        }
                    } }
                    if (fa.isNotEmpty()) item { Text(tr("The Fathers on this verse"), style = ty.titleMedium) }
                    fa.forEach { e -> item {
                        var more by rememberSaveable(e.toString().hashCode()) { mutableStateOf(false) }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(e.optString(2) + if (e.optString(5).isNotEmpty()) "  ·  " + (if (e.optString(6) == "w") "" else "lived ") + e.optString(5) else "", style = ty.titleSmall, fontWeight = FontWeight.SemiBold)
                            AuthChip(e.optString(7))
                            Text(e.optString(3).replace(Regex("^Catena Aurea by Aquinas$"), "quoted in Aquinas, Catena Aurea (1262–64)") + if (e.optInt(1) != e.optInt(0)) " · on vv. ${e.optInt(0)}–${e.optInt(1)}" else "", style = ty.bodySmall, color = muted)
                            val t = e.optString(4)
                            Text(if (more || t.length <= 420) t else t.take(400).substringBeforeLast(' ') + " …", style = ty.bodyMedium)
                            Text(tr("Add to study"), style = ty.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { adding = JSONObject().put("type", "father").put("author", e.optString(2)).put("work", e.optString(3)).put("date", e.optString(5)).put("quote", t).put("note", "") }.padding(vertical = 4.dp))
                            if (t.length > 420) Text(if (more) "Show less" else "Read more", style = ty.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { more = !more }.padding(vertical = 4.dp))
                        }
                    } }
                    if (tr.isEmpty() && fa.isEmpty()) item { Text(tr("No commentary is gathered for this verse yet. Try a neighbouring verse, or the Links tab."), style = ty.bodyMedium, color = muted) }
                    if (fa.isNotEmpty()) item { Text(tr("Excerpts from public-domain translations (Ante-Nicene and Nicene and Post-Nicene Fathers, Newman’s Catena Aurea, and others), via the HistoricalChristianFaith Commentaries Database."), style = ty.bodySmall, color = muted) }
                }
            }
        }
    }
}
