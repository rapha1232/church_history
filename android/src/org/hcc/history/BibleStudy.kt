package org.hcc.history

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** More Bible study tools (js/bible-extras.js): parallel passages, the Greek and Hebrew lexicon with each word's
 *  concordance, and the Fathers on a whole passage. */
internal object StudyX {
    val BOOKORDER = "GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SOL ISA JER LAM EZE DAN HOS JOE AMO OBA JON MIC NAH HAB ZEP HAG ZEC MAL MAT MAR LUK JOH ACT ROM 1CO 2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV".split(" ")
    class Par(val s: String, val t: String, val c: List<Pair<String, String>>, val n: String)
    private var pl: List<Par>? = null
    @Synchronized fun parallels(c: Context): List<Par> = pl ?: try { JSONArray(Widgets.asset(c, "native/PARALLELS.json")).let { a ->
        (0 until a.length()).flatMap { i -> val s = a.getJSONObject(i); val it = s.getJSONArray("items")
            (0 until it.length()).map { j -> val x = it.getJSONObject(j); val cc = x.getJSONArray("c")
                Par(s.getString("s"), x.getString("t"), (0 until cc.length()).map { k -> cc.getJSONArray(k).let { r -> r.getString(0) to r.getString(1) } }, x.optString("n")) } } }
    } catch (_: Exception) { emptyList() }.also { pl = it }

    fun books(c: Context) = Bible.editions(c).flatMap { it.books }.distinctBy { it.code }.associateBy { it.code }
    fun name(c: Context, b: String) = books(c)[b]?.name ?: b
    /** Opens a verse given in English (Hebrew) numbering, in the reader's edition when it has the book. */
    fun go(c: Context, b: String, ch: Int, v: Int): String {
        val ed = BiblePlace.get(c).first; val e = Bible.editions(c).firstOrNull { it.id == ed }?.takeIf { e -> e.books.any { it.code == b } }?.id ?: "web"
        return "bible~$e~$b~${if (b == "PSA" && e in BibleData.GREEK_PS) BibleData.hebToGreek(ch) else ch}~$v"
    }

    class Lx(val id: String, val e: JSONArray, val pl: String, val pt: String, val pg: String)
    private var lexl: List<Lx>? = null
    private fun plain(s: String) = Search.norm(s).replace(Regex("[\\u0591-\\u05C7]"), "").replace(Regex("[^\\p{L}\\p{N}]+"), "")
    private fun words(s: String) = " " + Search.norm(s).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim() + " "
    @Synchronized private fun lexList(c: Context): List<Lx> = lexl ?: listOf("g", "h").flatMap { k ->
        (Study.file(c, "bible/lex/$k.js").values.firstOrNull() as? JSONObject)?.let { L -> L.keys().asSequence().map { id -> val e = L.getJSONArray(id); Lx(id, e, plain(e.optString(0)), plain(e.optString(1)), words(e.optString(3))) }.toList() } ?: emptyList()
    }.also { if (it.isNotEmpty()) lexl = it }
    fun strong(q: String) = Regex("^([GgHh])\\s?0*(\\d{1,4})([A-Za-z])?$").matchEntire(q.trim())?.groupValues?.takeIf { it[2].toInt() > 0 }?.let { it[1].uppercase() + it[2].padStart(4, '0') + it[3].uppercase() }
    /** As lexFind: a Strong's number, or the word, its transliteration or its meaning, best first, at most 80. */
    fun lexFind(c: Context, q: String): List<Lx> {
        val L = lexList(c); strong(q)?.let { sid -> val base = sid.replace(Regex("[A-Z]$"), ""); return L.filter { it.id == sid || it.id.replace(Regex("[A-Z]$"), "") == base } }
        val p = plain(q); val w = words(q); if (p.isEmpty()) return emptyList()
        return L.mapNotNull { x -> val s = when { x.pl == p || x.pt == p -> 100; (x.pl.startsWith(p) || x.pt.startsWith(p)) && p.length > 2 -> 60; w in x.pg -> if (x.pg == w) 55 else 40; else -> 0 }
            if (s > 0) s to x else null }.sortedWith(compareBy({ -it.first }, { it.second.pt.length }, { it.second.id })).take(80).map { it.second }
    }
    /** [glosses, "ROM1:1.0|…"] for a Strong's number: every place the word is used and how each is translated. */
    fun conc(c: Context, id: String): JSONArray? {
        val C = Study.file(c, "bible/conc/${if (id.startsWith("G")) "g" else "h"}.js").values.firstOrNull() as? JSONObject ?: return null
        val base = id.replace(Regex("[A-Z]$"), ""); return listOf(id, base, base + "A", base + "G").firstNotNullOfOrNull { C.optJSONArray(it) }
    }

    /** When an excerpt was written, as a year for ordering (bible-extras fyear). */
    fun fyear(e: JSONArray): Int {
        val d = e.optString(5); Regex("(\\d{1,2})(?:st|nd|rd|th)(?:[–-](\\d{1,2})(?:st|nd|rd|th))?\\s+century").find(d)?.let { return (it.groupValues[1].toInt() - 1) * 100 + 50 }
        val n = Regex("\\d{2,4}").findAll(d).map { it.value.toInt() }.toList(); if (n.isEmpty()) return 9999
        return if (e.optString(6) == "w" || n.size == 1) n[0] else n[1] - 15
    }
    fun cent(y: Int): String { if (y >= 9999) return "Date uncertain"; val c = y / 100 + 1
        return "$c" + (if (c % 10 == 1 && c != 11) "st" else if (c % 10 == 2 && c != 12) "nd" else if (c % 10 == 3 && c != 13) "rd" else "th") + " century" }
    /** A passage typed as "John 1", "Romans 8:28-39": book, chapter, first and last verse (0 to 999 for the whole chapter). */
    fun passage(c: Context, q: String): IntArray? = Regex("^(.*?)(?:[-–](\\d+))?\\s*$").matchEntire(q.trim())?.groupValues?.let { m ->
        Search.reference(books(c).values.toList(), m[1])?.let { (b, ch, v) -> intArrayOf(BOOKORDER.indexOf(b.code), ch, v, if (v == 0) 999 else m[2].toIntOrNull() ?: v) } }
    fun codeOf(c: Context, q: String) = Regex("^(.*?)(?:[-–]\\d+)?\\s*$").matchEntire(q.trim())?.groupValues?.get(1)?.let { Search.reference(books(c).values.toList(), it)?.first?.code }
}

// ---------------------------------------------------------------- parallel passages

@Composable
fun ParallelsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val PL = remember { StudyX.parallels(c) }
    var pi by rememberSaveable { mutableIntStateOf(toolArg.toIntOrNull() ?: -1) }
    var diff by rememberSaveable { mutableStateOf(true) }
    fun label(x: Pair<String, String>) = StudyX.name(c, x.first) + " " + x.second.replace("-", "–")
    if (pi in PL.indices) {
        androidx.activity.compose.BackHandler { pi = -1 }
        val x = PL[pi]
        val texts = remember(pi) { accountTexts(c, x.c) }
        Screen {
            item { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { BackLink(tr("All parallels"), close = { pi = -1 })
                Text(x.s.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant); Text(x.t, style = MaterialTheme.typography.displaySmall)
                if (x.n.isNotEmpty()) Text(x.n, style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant)
                if (x.c.size > 1) DiffToggle(diff, "Highlight wording found in only one passage") { diff = !diff } } }
            accounts(c, texts, diff, open)
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 32.dp)) {
                if (pi > 0) Pill("← " + PL[pi - 1].t, Modifier.weight(1f)) { pi-- }
                if (pi < PL.size - 1) Pill(PL[pi + 1].t + " →", Modifier.weight(1f)) { pi++ } } }
        }
        return
    }
    Screen {
        item { Head(tr("Parallel passages"), "${PL.size} " + tr("places where the Bible tells the same event or says the same words twice or more: the histories of the kings, the Psalms that appear twice, the Law repeated, the Gospels, the letters."), close) }
        PL.withIndex().groupBy { it.value.s }.forEach { (sec, xs) ->
            item(key = sec) { Text(sec, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            items(xs, key = { "p${it.index}" }) { (i, x) ->
                Card(onClick = { pi = i }) {
                    Text(x.t, style = MaterialTheme.typography.titleMedium)
                    Text(x.c.joinToString(" · ") { label(it) }, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp)) }
    }
}

// ---------------------------------------------------------------- the Greek and Hebrew lexicon

@Composable
private fun SearchField(value: String, label: String, hint: String, onChange: (String) -> Unit, go: () -> Unit) =
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(tr(label)) }, placeholder = { Text(hint) }, singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { go() }))

@Composable
fun LexiconScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val prefs = c.getSharedPreferences("bible", 0)
    var q by rememberSaveable { mutableStateOf(toolArg.ifEmpty { prefs.getString("lq", "") ?: "" }) }
    var run by rememberSaveable { mutableStateOf(q) }
    val res by produceState<List<StudyX.Lx>?>(null, run) { value = if (run.isBlank()) emptyList() else withContext(Dispatchers.IO) { StudyX.lexFind(c, run) } }
    val r = res
    Screen {
        item { Head(tr("Greek and Hebrew lexicon"), tr("Look a word up by its meaning (love), its transliteration (agapē, shalom), the Greek or Hebrew itself, or a Strong’s number (G26, H7965). Open a word to see how it is translated and every place it is used."), close) }
        item { SearchField(q, "Word to look up", "love, agapē, ἀγάπη, H7965", { q = it }) { run = q.trim(); prefs.edit().putString("lq", run).apply() } }
        when {
            run.isBlank() -> {}
            r == null -> item { SkeletonLines() }
            r.isEmpty() -> item { Text(tr("No word matches") + " “$run”. " + tr("Try a simpler English meaning, or another spelling of the transliteration. The lexicon needs the study pack, which downloads once when you are online."), color = p.onSurfaceVariant) }
            else -> {
                item { Text("${r.size} " + tr(if (r.size == 1) "word" else "words") + if (r.size == 80) " " + tr("(the closest 80)") else "", style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant) }
                items(r, key = { it.id }) { x -> Card(onClick = { open("bible-word~" + x.id) }) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(x.e.optString(0), style = MaterialTheme.typography.headlineSmall); Text(x.e.optString(1), style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic), color = p.onSurfaceVariant) }
                    Text(x.e.optString(3), style = MaterialTheme.typography.bodyLarge)
                    Text((if (x.id.startsWith("G")) tr("Greek") else tr("Hebrew")) + " · " + x.id.replace(Regex("^([GH])0+"), "$1"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                } }
                item { Text(tr("Lexicon: STEPBible.org (Tyndale House, Cambridge), CC BY 4.0, from Abbott-Smith (Greek) and Brown–Driver–Briggs (Hebrew)."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(bottom = 32.dp)) }
            }
        }
    }
}

/** A word's study (bible.js wordStudy): its entry, how it is translated, where it appears and every occurrence. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordStudyScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val id = remember { toolArg }
    val d by produceState<Pair<JSONArray?, JSONArray?>?>(null, id) { value = withContext(Dispatchers.IO) { Study.lex(c, id) to StudyX.conc(c, id) } }
    val x = d
    val L = x?.first; val e = x?.second
    val gl = e?.optJSONArray(0) ?: JSONArray()
    val refs = e?.optString(1)?.split('|')?.mapNotNull { Regex("^([1-3A-Z]{3})(\\d+):(\\d+)\\.(\\d+)$").matchEntire(it)?.groupValues }.orEmpty()
    val byB = refs.groupingBy { it[1] }.eachCount()
    Screen {
        item { BackLink(close = close) }
        if (x == null) { item { SkeletonLines() }; return@Screen }
        item { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(L?.optString(0) ?: id, style = MaterialTheme.typography.displaySmall); Text(L?.optString(1).orEmpty(), style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic), color = p.onSurfaceVariant) }
            Text((L?.optString(3)?.let { "“$it” · " } ?: "") + id.replace(Regex("^([GH])0+"), "$1"), style = MaterialTheme.typography.titleMedium)
            L?.optString(4)?.takeIf { it.isNotEmpty() }?.let { Text(it.replace(Regex("<[^>]+>"), "").replace(Regex("\\s*\\n\\s*"), " ").trim(), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
        } }
        if (e == null) { item { Text(tr("No occurrences found. The concordance needs the study pack, which downloads once when you are online."), color = p.onSurfaceVariant) }; return@Screen }
        item { Text("${refs.size} " + tr(if (refs.size == 1) "occurrence" else "occurrences") + " " + tr("in") + " ${byB.size} " + tr(if (byB.size == 1) "book" else "books"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant) }
        item { Text(tr("How it is translated"), style = MaterialTheme.typography.titleMedium) }
        item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (0 until gl.length()).map { i -> gl.optString(i) to refs.count { it[4].toInt() == i } }.sortedByDescending { it.second }.take(14).forEach { (g, n) ->
                Text("$g  $n", style = MaterialTheme.typography.labelLarge, modifier = Modifier.background(p.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp)) } } }
        item { Text(tr("Where it appears"), style = MaterialTheme.typography.titleMedium) }
        item { val mx = byB.values.maxOrNull() ?: 1
            Row(Modifier.horizontalScroll(rememberScrollState()).height(96.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                StudyX.BOOKORDER.filter { it in byB }.forEach { b -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(22.dp).height((70f * maxOf(0.08f, byB[b]!!.toFloat() / mx)).dp).background(p.primary.copy(alpha = .7f)))
                    Text(b, style = MaterialTheme.typography.labelSmall, color = p.onSurfaceVariant) } } } }
        item { Text(tr("Every occurrence") + if (refs.size > 300) " " + tr("(first 300)") else "", style = MaterialTheme.typography.titleMedium) }
        items(refs.take(300), key = { it[0] }) { r -> Row(Modifier.fillMaxWidth().tap { open(StudyX.go(c, r[1], r[2].toInt(), r[3].toInt())) }.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(StudyX.name(c, r[1]) + " " + r[2] + ":" + r[3], style = MaterialTheme.typography.bodyLarge, color = p.primary, modifier = Modifier.weight(1f))
            Text(gl.optString(r[4].toInt()), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) } }
        item { Text(tr("Word data and lexicon: STEPBible.org (Tyndale House, Cambridge), CC BY 4.0."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp)) }
    }
}

// ---------------------------------------------------------------- the Fathers on a passage

private class FItem(val y: Int, val e: JSONArray? = null, val b: String = "", val ch: Int = 0, val doc: JSONArray? = null, val t: JSONArray? = null)
private val FGROUPS = listOf("law", "hist", "wis", "proph", "gosp", "epis", "dc")

/** "John 1" or "Romans 8:28-39": every excerpt on it, with the churches' statements; other words: excerpts anywhere that contain them. */
private fun fathersFind(c: Context, q: String, progress: (Int) -> Unit): Pair<String, List<FItem>> {
    val r = StudyX.passage(c, q); val code = StudyX.codeOf(c, q)
    if (r != null && code != null) {
        val ob = Study.origBook(code) ?: code; val v1 = maxOf(1, r[2])
        val a = Study.pick(Study.file(c, "bible/fath/${Bible.group(c, ob)}.js")[ob], r[1]) as? JSONArray
        val fs = (0 until (a?.length() ?: 0)).mapNotNull { a!!.optJSONArray(it) }.filter { it.optInt(0) <= r[3] && it.optInt(1) >= v1 }.map { FItem(StudyX.fyear(it), it, code, r[1]) }
        val B = BibleData.json(c, "native/BIBX.json"); val ty = B.optJSONObject("ty") ?: JSONObject(); val tr = B.optJSONArray("trad") ?: JSONArray()
        val docs = (0 until tr.length()).mapNotNull(tr::optJSONArray).filter { it.optString(0) == ob && it.optInt(1) == r[1] && it.optInt(2) <= r[3] && it.optInt(3) >= v1 }.flatMap { t ->
            val qs = B.optJSONObject("tq")?.optJSONArray("${t.optString(0)}.${t.optInt(1)}.${t.optInt(2)}") ?: JSONArray()
            (0 until qs.length()).mapNotNull(qs::optJSONArray).mapNotNull { qq -> ty.optJSONArray(qq.optString(1))?.let { FItem(it.optInt(0), b = code, ch = r[1], doc = qq, t = t) } } }
        return "p" to (fs + docs).sortedWith(compareBy({ it.y }, { it.e?.optInt(0) ?: it.t?.optInt(2) ?: 0 }))
    }
    if (!Regex("\\p{L}{3}").containsMatchIn(q)) return "" to emptyList()
    val phrase = Regex("^[\"“].*[\"”]$").matches(q.trim()); val nq = Search.norm(q.trim().trim('"', '“', '”'))
    val ws = nq.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 1 }.map { Regex("(^|[^\\p{L}])" + Regex.escape(it)) }
    val hits = ArrayList<FItem>()
    FGROUPS.forEachIndexed { gi, g -> progress(gi + 1); Study.file(c, "bible/fath/$g.js").forEach { (b, chs) -> val A = chs as? JSONArray ?: return@forEach
        for (i in 0 until A.length()) { val ch = A.optJSONArray(i) ?: continue; val es = ch.optJSONArray(1) ?: continue
            for (j in 0 until es.length()) { val e = es.optJSONArray(j) ?: continue; val n = Search.norm(e.optString(2) + " " + e.optString(4))
                if (if (phrase) nq in n else ws.all { it.containsMatchIn(n) }) hits += FItem(StudyX.fyear(e), e, b, ch.optInt(0)) } } } }
    return "w" to hits.sortedBy { StudyX.BOOKORDER.indexOf(it.b).let { i -> if (i < 0) 99 else i } * 1000 + it.ch }
}

@Composable
fun FathersPassageScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val prefs = c.getSharedPreferences("bible", 0)
    val here = remember { BiblePlace.get(c).let { (ed, b, ch) -> StudyX.name(c, b) + " " + if (b == "PSA" && ed in BibleData.GREEK_PS) BibleData.greekToHeb(ch) else ch } }
    var q by rememberSaveable { mutableStateOf(toolArg.ifEmpty { prefs.getString("fq", null) ?: here }) }
    var run by rememberSaveable { mutableStateOf(q) }
    var who by rememberSaveable { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    val list = rememberLazyListStateX()
    val scope = rememberCoroutineScope()
    val res by produceState<Pair<String, List<FItem>>?>(null, run) { value = null; progress = 0; value = withContext(Dispatchers.IO) { fathersFind(c, run) { progress = it } } }
    fun go() { run = q.trim(); who = ""; prefs.edit().putString("fq", run).apply() }
    // worked out here, not in the list's builder, so the list is rebuilt whenever they change
    val r = res
    val kind = r?.first.orEmpty(); val all = r?.second.orEmpty()
    val counts = all.mapNotNull { it.e?.optString(2) }.groupingBy { it }.eachCount()
    val names = counts.keys.sortedBy { n -> all.first { it.e?.optString(2) == n }.y }
    val shown = all.filter { who.isEmpty() || it.e?.optString(2) == who }.let { if (kind == "w") it.take(300) else it }
    val groups = if (kind == "p") shown.groupBy { StudyX.cent(it.y) } else mapOf("" to shown)
    val docs = all.count { it.doc != null }
    val searching = progress
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), state = list,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Head(tr("The Fathers on a passage"), tr("Every excerpt from the Church Fathers and the medieval commentators on a chapter or a passage, oldest first, then what the creeds, confessions and definitions of the churches say on it. Or type words to find them in everything the Fathers wrote on the Bible."), close) }
        item { SearchField(q, "Chapter, passage or words", "John 1, Romans 8:28-39, image of God", { q = it }, ::go) }
        if (r == null) { item { Column { if (searching > 0) Text(tr("Searching the Fathers…") + " $searching/${FGROUPS.size}", color = p.onSurfaceVariant); SkeletonLines() } }; return@LazyColumn }
        if (all.isEmpty()) { item { Text(tr(when (kind) { "p" -> "No excerpts from the Fathers are gathered for this passage."; "w" -> "No excerpt from the Fathers contains these words. Try fewer words or another spelling."
            else -> "Type a chapter (“John 1”), a passage (“Romans 8:28-39”) or words to find (“image of God”)." }), color = p.onSurfaceVariant) }; return@LazyColumn }
        item { Text("${counts.values.sum()} " + tr("excerpts from") + " ${names.size} " + tr("writers") + (if (docs > 0) " " + tr("and") + " $docs " + tr("statements of the churches") else ""), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant) }
        item { Pick(tr("Writer"), names.map { it to "$it (${counts[it]})" }, who, tr("Everyone")) { who = it } }
        if (groups.size > 1) item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            var idx = 5; groups.forEach { (cent, xs) -> val at = idx; Chip("$cent · ${xs.size}", false) { scope.launch { list.animateScrollToItem(at) } }; idx += xs.size + 1 } } }
        groups.forEach { (cent, xs) ->
            if (cent.isNotEmpty()) item(key = "c$cent") { Text(cent, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            items(xs.size) { i -> FatherItem(xs[i], open) }
        }
        item { Text(tr("Excerpts from public-domain translations (Ante-Nicene and Nicene and Post-Nicene Fathers, Newman’s Catena Aurea, and others), via the HistoricalChristianFaith Commentaries Database. Dates are when the work was written, or the writer’s lifetime when the work is not precisely dated; the order is approximate."),
            style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp)) }
    }
}
@Composable private fun rememberLazyListStateX() = androidx.compose.foundation.lazy.rememberLazyListState()

@Composable
private fun FatherItem(x: FItem, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var more by remember { mutableStateOf(false) }
    Card {
        val e = x.e; val d = x.doc; val t = x.t
        if (d != null && t != null) {
            Text(BibleData.json(c, "native/BIBX.json").optJSONObject("ty")?.optJSONArray(d.optString(1))?.optString(1).orEmpty() + "  ·  ${x.y}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(d.optString(0), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
            Text(StudyX.name(c, x.b) + " ${x.ch}:${t.optInt(2)}" + (if (t.optInt(3) != t.optInt(2)) "–${t.optInt(3)}" else "") + "  " + t.optString(4), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.tap { open(StudyX.go(c, x.b, x.ch, t.optInt(2))) })
            Text("“" + d.optString(3) + "”", style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic))
            Text(d.optString(2) + " →", style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.tap { open("ref-texts~" + d.optString(1)) })
        } else if (e != null) {
            Text(e.optString(2) + if (e.optString(5).isNotEmpty()) "  ·  " + (if (e.optString(6) == "w") "" else tr("lived") + " ") + e.optString(5) else "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            AuthChip(e.optString(7))
            Text(e.optString(3).replace(Regex("^Catena Aurea by Aquinas$"), "quoted in Aquinas, Catena Aurea (1262–64)"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
            Text(StudyX.name(c, x.b) + " ${x.ch}:${e.optInt(0)}" + if (e.optInt(1) != e.optInt(0)) "–${e.optInt(1)}" else "", style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.tap { open(StudyX.go(c, x.b, x.ch, e.optInt(0))) })
            val long = e.optString(4).length > 520
            Text(e.optString(4), style = MaterialTheme.typography.bodyLarge, maxLines = if (long && !more) 8 else Int.MAX_VALUE, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (long) Text(tr(if (more) "Show less" else "Read more"), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.tap { more = !more })
        }
    }
}

// ---------------------------------------------------------------- textual variants and the Septuagint's words

/** Where the printed Greek texts differ in a verse (bible.js varSection): {b: bracketed, k: only TR, n: only NA28, s: different words}. */
internal fun variant(c: Context, ob: String, ch: Int, v: Int): JSONObject? = (Study.file(c, "bible/var/nt.js")[""] as? JSONObject)?.optJSONObject("$ob.$ch.$v")
internal fun varBig(x: JSONObject?) = x != null && (x.optBoolean("b") || (x.optJSONArray("k")?.length() ?: 0) + (x.optJSONArray("n")?.length() ?: 0) >= 3 || (x.optJSONArray("s")?.length() ?: 0) > 0)

/** Below a verse's original words: how the Greek texts differ (New Testament), or the Septuagint's Greek words (Old Testament). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OrigExtras(code: String, ob: String, hch: Int, v: Int, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val nt = Study.nt(ob)
    val d by produceState<Pair<JSONObject?, List<Pair<String, String>>>?>(null, ob, hch, v) { value = withContext(Dispatchers.IO) {
        if (nt) variant(c, ob, hch, v) to emptyList() else {
            val gch = if (code == "PSA") BibleData.hebToGreek(hch) else hch
            val txt = Bible.editions(c).firstOrNull { it.id == "lxxg" }?.books?.firstOrNull { it.code == code }?.let { Bible.chapter(c, it, gch) }?.firstOrNull { it.n == v }?.text
            val G = Study.file(c, "bible/lex/gform.js")[""] as? JSONObject
            null to (txt?.split(Regex("\\s+"))?.filter { it.isNotBlank() }?.map { w -> w to (G?.optString(Search.norm(w).replace('ς', 'σ').replace(Regex("[^α-ω]"), "")).orEmpty()) }.orEmpty())
        } } }
    val x = d ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        if (nt) {
            Text(tr("How the Greek texts differ here"), style = ty.titleMedium)
            val vr = x.first
            fun words(a: JSONArray?) = (0 until (a?.length() ?: 0)).map { a!!.getJSONArray(it) }.let { w -> w.joinToString(" ") { it.optString(0) } + " (" + w.joinToString(" ") { it.optString(2) } + ")" }
            if (vr == null) Text(tr("The Textus Receptus (behind the KJV) and Nestle–Aland (behind most modern Bibles) agree here in every word that would change a translation."), style = ty.bodyMedium, color = p.onSurfaceVariant)
            else {
                if (vr.optBoolean("b")) Text(tr("In double brackets in Nestle–Aland. Its editors print this verse, or part of it, but judge that it was not part of the original text. Many Bibles set such passages apart or add a note."), style = ty.bodyMedium)
                vr.optJSONArray("k")?.let { Text(tr("Only in the Textus Receptus (and so in the KJV):") + " " + words(it), style = ty.bodyMedium) }
                vr.optJSONArray("n")?.let { Text(tr("Only in Nestle–Aland:") + " " + words(it), style = ty.bodyMedium) }
                vr.optJSONArray("s")?.let { s -> for (i in 0 until s.length()) s.getJSONArray(i).let { w -> Text(tr("A different word.") + " Nestle–Aland: ${w.optString(0)} (${w.optString(2)}); Textus Receptus: ${w.optString(3)} (${w.optString(5)})", style = ty.bodyMedium) } }
                Text(tr("Both are printed editions made from many handwritten copies. Where they differ, translators choose; the difference is usually noted at the foot of the page."), style = ty.bodySmall, color = p.onSurfaceVariant)
            }
            Text(tr("Variant data: STEPBible TAGNT (Tyndale House, Cambridge), CC BY 4.0. Only differences that change a translation are listed."), style = ty.bodySmall, color = p.onSurfaceVariant)
        } else if (x.second.isNotEmpty()) {
            Text(tr("Septuagint (Greek Old Testament) · tap a word; matched by form where possible"), style = ty.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                x.second.forEach { (w, id) -> Column(Modifier.background(p.surfaceContainer, androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).then(if (id.isEmpty()) Modifier else Modifier.tap { open("bible-word~$id") }).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(w.trimEnd('.', ',', ';', '·', ':'), style = ty.titleMedium)
                    if (id.isEmpty()) Text(tr("not matched"), style = ty.bodySmall, fontStyle = FontStyle.Italic, color = p.onSurfaceVariant)
                } }
            }
        }
    }
}

// ---------------------------------------------------------------- Words: the chapter word by word

/** The chapter word by word (bible.js interlinear): each verse as blocks of the original word, its transliteration and a gloss,
 *  with the verse in the edition being read beneath; with the BSB, also its English word order (reverseIl). A word opens its study. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val (edId, code, ch) = remember { BiblePlace.get(c) }
    val ed = remember { Bible.editions(c).firstOrNull { it.id == edId } }
    val book = ed?.books?.firstOrNull { it.code == code }
    val ob = Study.origBook(code) ?: code
    val hch = book?.let { Study.engCh(it.src, code, ch) } ?: ch
    var eng by rememberSaveable { mutableStateOf(false) }
    val d by produceState<Triple<JSONArray?, List<Bible.Verse>, JSONArray?>?>(null, eng) { value = withContext(Dispatchers.IO) {
        Triple(Study.pick(Study.file(c, "bible/orig/${Bible.group(c, ob)}.js")[ob], hch) as? JSONArray, book?.let { Bible.chapter(c, it, ch) }.orEmpty(),
            if (eng && edId == "bsb") Study.pick(Study.file(c, "bible/bsbr/${Bible.group(c, ob)}.js")[ob], ch) as? JSONArray else null) } }
    val nt = Study.nt(ob)
    val x = d
    Screen {
        item { Head(tr("Word by word") + " · " + (book?.name ?: code) + " $ch", "", close) }
        if (edId == "bsb") item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(tr(if (nt) "Greek order" else "Hebrew order"), !eng) { eng = false }; Chip(tr("English order"), eng) { eng = true } } }
        if (hch != ch) item { Text(tr("Psalm") + " $ch " + tr("here is Psalm") + " $hch " + tr("in the Hebrew numbering; the verses follow the Hebrew."), style = ty.bodySmall, color = p.onSurfaceVariant) }
        if (x == null) { item { SkeletonLines() }; return@Screen }
        val rows = x.third ?: x.first
        if (rows == null) {
            item { Text(tr("There is no word-by-word Hebrew or Greek for this book here, or the study pack has not downloaded yet. The text is shown as usual."), style = ty.bodyMedium, color = p.onSurfaceVariant) }
            items(x.second, key = { it.n }) { v -> Text("${v.n}  ${v.text}", style = ty.bodyLarge) }
            return@Screen
        }
        val en = x.second.associateBy { it.n }
        val rev = x.third != null
        items((0 until rows.length()).mapNotNull { rows.optJSONArray(it) }, key = { it.optInt(0) }) { row ->
            val v = row.optInt(0); val ws = row.optJSONArray(1) ?: JSONArray()
            val dag = remember(v) { nt && varBig(variant(c, ob, hch, v)) }
            Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$v" + if (dag) " †" else "", style = ty.titleMedium, color = p.primary)
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides if (nt || rev) androidx.compose.ui.unit.LayoutDirection.Ltr else androidx.compose.ui.unit.LayoutDirection.Rtl) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 0 until ws.length()) { val w = ws.getJSONArray(i)
                            // original order: [form, translit, gloss, strong, morph]; English order: [english, form, translit, strong, …]
                            val id = w.optString(3)
                            Column(Modifier.background(p.surfaceContainer, androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).then(if (id.isNotEmpty()) Modifier.tap { open("bible-word~$id") } else Modifier).padding(horizontal = 8.dp, vertical = 5.dp)) {
                                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                                    if (rev) { Text(w.optString(0).ifEmpty { "–" }, style = ty.titleSmall); if (w.optString(1).isNotEmpty()) { Text(w.optString(1), style = ty.bodyLarge); Text(w.optString(2), style = ty.bodySmall, fontStyle = FontStyle.Italic, color = p.primary) } }
                                    else { Text(w.optString(0).trimEnd('.', ',', ';', '·', ':'), style = ty.titleLarge); Text(w.optString(1), style = ty.bodySmall, fontStyle = FontStyle.Italic, color = p.primary); Text(w.optString(2), style = ty.bodySmall, color = p.onSurfaceVariant) }
                                }
                            }
                        }
                    }
                }
                if (!rev) en[v]?.let { Text(it.text.replace("[", "").replace("]", ""), style = ty.bodyMedium, color = p.onSurfaceVariant) }
            }
        }
        item { Text(tr("Word data: STEPBible.org (Tyndale House, Cambridge), CC BY 4.0.") + " " + (if (nt) "Greek New Testament (NA28 text)." else "Hebrew Bible (Leningrad Codex).") + if (nt) " " + tr("† marks a verse where the printed Greek texts differ.") else "",
            style = ty.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp)) }
    }
}
