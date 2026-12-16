package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** The Bible's study tools (js/bible.js XMODE: search, topics, people and places, Gospel harmony, Psalter), each a native screen. */
internal object BibleData {
    private val cache = HashMap<String, Any>()
    @Synchronized fun js(c: Context, f: String): Any = cache.getOrPut(f) { try { org.json.JSONTokener(Bible.unwrap(Widgets.asset(c, f))).nextValue() } catch (_: Exception) { JSONObject() } }
    @Synchronized fun json(c: Context, f: String): JSONObject = cache.getOrPut(f) { try { JSONObject(Widgets.asset(c, f)) } catch (_: Exception) { JSONObject() } } as JSONObject
    /** "MAT28:19", "MAT3:16-17", "1JO4:8" -> code, chapter, verse, last verse */
    fun ref(r: String): IntArrayRef? = Regex("^([1-4]?[A-Z]{2,3}|[1-4][A-Z]{2})(\\d+):(\\d+)(?:-(\\d+))?").find(r)?.groupValues?.let { IntArrayRef(it[1], it[2].toInt(), it[3].toInt(), it[4].ifEmpty { it[3] }.toInt()) }
    data class IntArrayRef(val b: String, val c: Int, val v: Int, val v2: Int)
    val GREEK_PS = setOf("dra", "lxx", "lxxg", "vul")
    fun hebToGreek(n: Int) = when { n <= 8 || n >= 148 -> n; n == 9 || n == 10 -> 9; n <= 113 -> n - 1; n == 114 || n == 115 -> 113; n == 116 -> 114; n <= 146 -> n - 1; else -> 146 }
    fun greekToHeb(n: Int) = when { n <= 8 || n >= 148 -> n; n == 9 -> 9; n <= 112 -> n + 1; n == 113 -> 114; n <= 115 -> 116; n <= 145 -> n + 1; else -> 147 }
    /** Which words of b are also in a, in order (longest common subsequence), as lcsMark; null when too long to compare. */
    fun lcs(a: List<String>, b: List<String>): BooleanArray? {
        val n = a.size; val m = b.size; if (n * m > 40000) return null
        val A = a.map { Search.norm(it).replace(Regex("[^\\p{L}\\p{N}]"), "") }; val B = b.map { Search.norm(it).replace(Regex("[^\\p{L}\\p{N}]"), "") }
        val T = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) for (j in m - 1 downTo 0) T[i][j] = if (A[i] == B[j]) T[i + 1][j + 1] + 1 else maxOf(T[i + 1][j], T[i][j + 1])
        val keep = BooleanArray(m); var i = 0; var j = 0
        while (i < n && j < m) { if (A[i] == B[j]) { keep[j] = true; i++; j++ } else if (T[i + 1][j] >= T[i][j + 1]) i++ else j++ }
        return keep
    }
}

/** A list of passages, each with its text in the reader's edition; a tap opens it in the Bible. */
internal fun LazyListScope.verses(c: Context, refs: List<String>, open: (String) -> Unit) {
    items(refs, key = { it }) { r ->
        val x = remember(r) { BibleData.ref(r)?.let { Passage.get(c, it.b, it.c, it.v, it.v2) } }
        if (x != null) Card(onClick = { open(x.go) }) {
            Text(x.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Text(x.text.let { if (it.length > 300) it.take(290).substringBeforeLast(' ') + " …" else it }, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun Head(title: String, note: String, close: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    BackLink(close = close)
    Text(title, style = MaterialTheme.typography.displaySmall)
    if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun Screen(content: LazyListScope.() -> Unit) = LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp), content = content)

// ---------------------------------------------------------------- search

@Composable
fun BibleSearchScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val (edId, here, _) = remember { BiblePlace.get(c) }
    val ed = remember { Bible.editions(c).firstOrNull { it.id == edId } ?: Bible.editions(c).first() }
    var q by rememberSaveable { mutableStateOf(toolArg) }
    var scope by rememberSaveable { mutableStateOf("all") }
    var run by rememberSaveable { mutableStateOf(toolArg) }
    var progress by remember { mutableIntStateOf(0) }
    class Hit(val b: Bible.Book, val ch: Int, val v: Int, val t: String)
    val result by produceState<Pair<Int, List<Hit>>?>(null, run, scope) {
        value = null; if (run.isBlank()) return@produceState
        value = withContext(Dispatchers.Default) {
            val phrase = Regex("^[\"“].*[\"”]$").matches(run.trim()); val nq = Search.norm(run.trim().trim('"', '“', '”'))
            val words = nq.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
            val res = words.map { Regex("(^|[^\\p{L}])" + Regex.escape(it)) }
            val books = ed.books.filter { b -> when (scope) { "ot" -> b.code !in NT && b.code !in DEUT; "nt" -> b.code in NT; "dc" -> b.code in DEUT; "b" -> b.code == here; else -> true } }
            var total = 0; val hits = mutableListOf<Hit>()
            books.forEachIndexed { i, b -> progress = i + 1
                for (ch in 1..b.chapters) Bible.chapter(c, b, ch)?.forEach { v -> val n = Search.norm(v.text)
                    if (if (phrase) nq in n else res.all { it.containsMatchIn(n) }) { total++; if (hits.size < 400) hits += Hit(b, ch, v.n, v.text) } } }
            total to hits
        }
    }
    val words = remember(run) { Search.norm(run).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 1 } }
    Screen {
        item { Head(tr("Search the Bible") + " · " + ed.short, "", close) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(q, { q = it }, label = { Text(tr("Words or phrase")) }, placeholder = { Text(tr("Words, or a “phrase in quotes”")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { run = q }))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pick(tr("Where"), listOf("all" to tr("Whole Bible"), "ot" to tr("Old Testament"), "dc" to tr("Deuterocanon"), "nt" to tr("New Testament"),
                        "b" to (ed.books.firstOrNull { it.code == here }?.name ?: here)), scope, all = null) { scope = it }
                    Pill(tr("Search")) { run = q }
                }
            }
        }
        val r = result
        if (run.isNotBlank() && r == null) item { Text(tr("Loading the text…") + " $progress/${ed.books.size}", color = p.onSurfaceVariant) }
        if (r != null) {
            if (r.first == 0) item { Text(tr("No verses match. Try fewer words, or check the spelling."), color = p.onSurfaceVariant) }
            else item { Text("${r.first} " + tr(if (r.first == 1) "verse" else "verses") + " · " + r.second.map { it.b.code }.distinct().size + " " + tr("books") + if (r.first > 400) " · " + tr("first 400 shown") else "",
                style = MaterialTheme.typography.titleMedium) }
            items(r.second, key = { "${it.b.code}${it.ch}:${it.v}" }) { h ->
                Card(onClick = { open("bible~${ed.id}~${h.b.code}~${h.ch}~${h.v}") }) {
                    Text("${h.b.name} ${h.ch}:${h.v}", style = MaterialTheme.typography.titleSmall, color = p.primary, fontWeight = FontWeight.SemiBold)
                    Text(buildAnnotatedString {   // the words found, marked
                        val t = h.t; val n = Search.norm(t); var i = 0
                        val marks = words.flatMap { w -> Regex("(?<![\\p{L}])" + Regex.escape(w)).findAll(n).map { it.range } }.sortedBy { it.first }
                        for (m in marks) { if (m.first < i || m.last >= t.length) continue; append(t.substring(i, m.first)); withStyle(SpanStyle(background = p.primaryContainer)) { append(t.substring(m.first, m.last + 1)) }; i = m.last + 1 }
                        append(t.substring(minOf(i, t.length)))
                    }, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp)) }
    }
}

// ---------------------------------------------------------------- topics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val all = remember { (BibleData.js(c, "bible/topics.js") as? JSONArray)?.let { a -> (0 until a.length()).map { a.getJSONArray(it) } } ?: emptyList() }
    var topic by rememberSaveable { mutableStateOf(toolArg) }
    var q by remember { mutableStateOf("") }
    val hit = all.firstNotNullOfOrNull { cat -> cat.getJSONArray(1).let { a -> (0 until a.length()).map { a.getJSONArray(it) }.firstOrNull { it.getString(0) == topic }?.let { cat.getString(0) to it } } }
    if (hit != null) {
        androidx.activity.compose.BackHandler { topic = "" }
        Screen {
            item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { BackLink(tr("All topics"), close = { topic = "" }); Text(hit.first.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(hit.second.getString(0), style = MaterialTheme.typography.displaySmall); Text(tr("The passages readers most often connect with this topic, strongest first."), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            verses(c, hit.second.getJSONArray(1).let { a -> (0 until a.length()).map(a::getString) }, open)
            item { androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp)) }
        }
        return
    }
    val n = Search.norm(q)
    Screen {
        item { Head(tr("Topics"), "${all.sumOf { it.getJSONArray(1).length() }} " + tr("themes with the passages most often linked to them."), close) }
        item { OutlinedTextField(q, { q = it }, label = { Text(tr("Find a topic")) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        all.forEach { cat ->
            val ts = cat.getJSONArray(1).let { a -> (0 until a.length()).map { a.getJSONArray(it).getString(0) } }.filter { n.isEmpty() || n in Search.norm(it) }
            if (ts.isNotEmpty()) item(key = cat.getString(0)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(cat.getString(0), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { ts.forEach { t -> Pill(t) { topic = t } } }
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp)) }
    }
}

// ---------------------------------------------------------------- people and places of the Bible

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NamesScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data by produceState<JSONObject?>(null) { value = withContext(Dispatchers.Default) { BibleData.js(c, "bible/names.js") as? JSONObject ?: JSONObject() } }
    var kind by rememberSaveable { mutableStateOf("p") }
    var q by rememberSaveable { mutableStateOf("") }
    var id by rememberSaveable { mutableStateOf(toolArg) }
    val d = data ?: run { Screen { item { Head(tr("People and places of the Bible"), "", close) }; item { SkeletonLines() } }; return }
    fun get(i: String) = d.optJSONObject("p")?.optJSONObject(i) ?: d.optJSONObject("l")?.optJSONObject(i)
    fun nm(i: String) = get(i)?.optString("n") ?: i.substringBefore('@')
    fun strs(a: JSONArray?) = a?.let { x -> (0 until x.length()).map(x::getString) } ?: emptyList()
    val x = get(id)
    if (x != null) {
        androidx.activity.compose.BackHandler { id = "" }
        val isP = d.optJSONObject("p")?.has(id) == true
        Screen {
            item { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BackLink(tr(if (isP) "People" else "Places"), close = { id = "" })
                Text((if (isP) x.optString("tr").ifEmpty { x.optString("ty").ifEmpty { "Person" } } else x.optString("area").ifEmpty { "Place" }).uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(x.optString("n"), style = MaterialTheme.typography.displaySmall)
                strs(x.optJSONArray("al")).takeIf { it.isNotEmpty() }?.let { Text(tr("Also:") + " " + it.joinToString(", "), color = p.onSurfaceVariant) }
                if (x.optString("b").isNotEmpty()) Text(x.optString("b"), style = MaterialTheme.typography.titleMedium)
                x.optJSONArray("g")?.let { g -> Text("📍 %.3f, %.3f".format(g.getDouble(0), g.getDouble(1)), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) }
            } }
            if (isP) listOf("Parents" to "fa", "Siblings" to "sib", "Spouses" to "sp", "Children" to "ch").forEach { (lab, k) ->
                val ids = strs(x.optJSONArray(k)); if (ids.isNotEmpty()) item(key = k) { Column { Text(tr(lab), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { ids.forEach { i -> if (get(i) != null) Pill(nm(i)) { id = i } else Text(nm(i), modifier = Modifier.padding(8.dp)) } } } }
            }
            item { Text(x.optString("a").ifEmpty { x.optString("s") }.replace(Regex("\\{\\{[^|}]*\\|([^}]*)\\}\\}"), "$1"), style = MaterialTheme.typography.bodyLarge) }
            item { Text(tr("Mentioned") + " " + x.optInt("rc") + " " + tr(if (x.optInt("rc") == 1) "time" else "times"), style = MaterialTheme.typography.titleMedium) }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                strs(x.optJSONArray("r")).forEach { r -> BibleData.ref(r)?.let { rr -> Pill("${rr.b} ${rr.c}:${rr.v}") { Passage.get(c, rr.b, rr.c, rr.v)?.let { open(it.go) } } } } } }
            item { Text(tr("Data: STEPBible.org TIPNR (Tyndale House, Cambridge), CC BY 4.0. Locations follow OpenBible.info and are often approximate or debated."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(bottom = 32.dp)) }
        }
        return
    }
    val D = d.optJSONObject(kind) ?: JSONObject()
    val n = Search.norm(q)
    val ids = remember(kind, n, d) { D.keys().asSequence().filter { i -> val y = D.getJSONObject(i); n.isEmpty() || Search.norm(y.optString("n")).startsWith(n) || strs(y.optJSONArray("al")).any { Search.norm(it).startsWith(n) } }
        .sortedWith(compareBy<String>({ if (n.isEmpty()) 0 else D.getJSONObject(it).optString("n").length }, { -D.getJSONObject(it).optInt("rc") })).take(if (n.isEmpty()) 48 else 60).toList() }
    Screen {
        item { Head(tr("People and places of the Bible"), "${d.optJSONObject("p")?.length()} " + tr("people and") + " ${d.optJSONObject("l")?.length()} " + tr("places, each with family, story and every mention."), close) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("p" to "People", "l" to "Places").forEach { (k, l) -> Pill((if (kind == k) "✓ " else "") + tr(l)) { kind = k; q = "" } } } }
        item { OutlinedTextField(q, { q = it }, label = { Text(tr("Find a name")) }, placeholder = { Text(if (kind == "p") "Abraham, Mary, Paul…" else "Bethlehem, Jericho, Corinth…") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        if (n.isEmpty()) item { Text(tr("Most mentioned"), style = MaterialTheme.typography.titleMedium) }
        items(ids, key = { it }) { i -> val y = D.getJSONObject(i)
            Card(onClick = { id = i }) {
                Text(y.optString("n"), style = MaterialTheme.typography.titleMedium)
                Text(listOf("b", "bb", "d", "area").map { y.optString(it) }.firstOrNull { it.isNotEmpty() } ?: "", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                Text("${y.optInt("rc")} " + tr(if (y.optInt("rc") == 1) "mention" else "mentions"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp)) }
    }
}

// ---------------------------------------------------------------- Gospel harmony

private val HG = listOf("MAT", "MAR", "LUK", "JOH")
/** "1:1-18", "3:1-4:11, 5:2": [chapter, from, to chapter, to verse] pieces, as hRefs */
internal fun hRefs(s: String): List<IntArray> { var c0 = 0; return s.split(Regex(",\\s*")).mapNotNull { part ->
    Regex("^(?:(\\d+):)?(\\d+)(?:-(?:(\\d+):)?(\\d+))?$").matchEntire(part)?.groupValues?.let { m -> val ch = m[1].toIntOrNull() ?: c0; c0 = ch; val v1 = m[2].toInt(); intArrayOf(ch, v1, m[3].toIntOrNull() ?: ch, m[4].toIntOrNull() ?: v1) } } }

/** Each passage ("1:1-2:3", "3:1-4:11, 5:2") of a book, in the reader's edition when it has the book. */
internal fun accountTexts(c: Context, cols: List<Pair<String, String>>): List<Triple<Bible.Book, String, List<Pair<Int, Bible.Verse>>>> {
    val eds = Bible.editions(c); val pref = BiblePlace.get(c).first
    return cols.mapNotNull { (b, r) -> val e = (eds.filter { it.id == pref } + eds.filter { it.id == "web" } + eds).firstOrNull { e -> e.books.any { it.code == b } } ?: return@mapNotNull null
        val bk = e.books.first { it.code == b }
        Triple(bk, r, hRefs(r).flatMap { x -> (x[0]..x[2]).flatMap { ch -> Bible.chapter(c, bk, ch).orEmpty().filter { v -> (ch > x[0] || v.n >= x[1]) && (ch < x[2] || v.n <= x[3]) }.map { ch to it } } }) }
}

@Composable
internal fun DiffToggle(on: Boolean, label: String, flip: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.tap(shape = RoundedCornerShape(8.dp), onClick = flip)) {
    androidx.compose.material3.Checkbox(on, null); Text(tr(label), style = MaterialTheme.typography.bodyMedium) }

/** Passages side by side as cards, with the wording found in only one of them marked (bible.js harmony / parallels). */
internal fun LazyListScope.accounts(c: Context, texts: List<Triple<Bible.Book, String, List<Pair<Int, Bible.Verse>>>>, diff: Boolean, open: (String) -> Unit) {
    val bags = texts.map { t -> t.third.flatMap { Search.norm(it.second.text).split(Regex("[^\\p{L}\\p{N}]+")) }.toSet() }
    texts.forEachIndexed { i, (bk, r, vs) -> item(key = "a$i") {
        val p = MaterialTheme.colorScheme
        val others = bags.filterIndexed { k, _ -> k != i }
        Card(onClick = { vs.firstOrNull()?.let { open("bible~${BiblePlace.get(c).first}~${bk.code}~${it.first}~${it.second.n}") } }) {
            Text(bk.name + " " + r.replace("-", "–"), style = MaterialTheme.typography.titleMedium, color = p.primary)
            Text(if (vs.isEmpty()) buildAnnotatedString { append(tr("Text not available in this edition.")) } else buildAnnotatedString { vs.forEach { (ch, v) ->
                withStyle(SpanStyle(color = p.onSurfaceVariant, fontWeight = FontWeight.SemiBold)) { append("$ch:${v.n} ") }
                if (!diff || texts.size < 2) append(v.text) else Regex("[\\p{L}\\p{N}’']+|[^\\p{L}\\p{N}’']+").findAll(v.text).forEach { m -> val w = Search.norm(m.value).replace(Regex("[’']"), "")
                    if (w.length > 3 && w[0].isLetterOrDigit() && others.none { w in it }) withStyle(SpanStyle(background = p.tertiaryContainer)) { append(m.value) } else append(m.value) }
                append(" ") } }, style = MaterialTheme.typography.bodyLarge)
        }
    } }
}

@Composable
fun HarmonyScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val H = remember { BibleData.json(c, "native/BIBX2.json").optJSONArray("harmony")?.let { a -> (0 until a.length()).map(a::getJSONArray) } ?: emptyList() }
    var hi by rememberSaveable { mutableIntStateOf(toolArg.toIntOrNull() ?: -1) }
    var diff by rememberSaveable { mutableStateOf(true) }
    if (hi in H.indices) {
        androidx.activity.compose.BackHandler { hi = -1 }
        val ev = H[hi]
        val cols = HG.mapIndexedNotNull { k, b -> ev.optString(2 + k).takeIf { !ev.isNull(2 + k) && it.isNotEmpty() }?.let { b to it } }
        val texts = remember(hi) { accountTexts(c, cols) }
        Screen {
            item { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { BackLink(tr("All events"), close = { hi = -1 })
                Text(ev.getString(0).uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant); Text(ev.getString(1), style = MaterialTheme.typography.displaySmall)
                if (cols.size > 1) DiffToggle(diff, "Highlight wording found in only one Gospel") { diff = !diff } } }
            accounts(c, texts, diff, open)
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 32.dp)) {
                if (hi > 0) Pill("← " + H[hi - 1].getString(1), Modifier.weight(1f)) { hi-- }
                if (hi < H.size - 1) Pill(H[hi + 1].getString(1) + " →", Modifier.weight(1f)) { hi++ } } }
        }
        return
    }
    Screen {
        item { Head(tr("Gospel harmony"), "${H.size} " + tr("events in the life of Jesus, with the accounts of Matthew, Mark, Luke and John side by side."), close) }
        H.withIndex().groupBy { it.value.getString(0) }.forEach { (sec, evs) ->
            item(key = sec) { Text(sec, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            items(evs, key = { "h${it.index}" }) { (i, ev) ->
                Card(onClick = { hi = i }) {
                    Text(ev.getString(1), style = MaterialTheme.typography.titleMedium)
                    Text(HG.indices.filter { !ev.isNull(2 + it) }.joinToString(" · ") { listOf("Mt", "Mk", "Lk", "Jn")[it] + " " + ev.getString(2 + it) }, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp)) }
    }
}

// ---------------------------------------------------------------- Psalter cycles

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PsalterScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val bx = remember { BibleData.json(c, "native/BIBX2.json") }
    val K = bx.optJSONArray("kath") ?: JSONArray(); val B = bx.optJSONArray("bcp30") ?: JSONArray()
    val today = OfficeCal.today(); val dom = minOf(30, OfficeCal.ymd(today)[2])
    val kd = Math.floorMod(today - OfficeCal.day(2026, 1, 1), 20)
    val ed = BiblePlace.get(c).first
    val greek = remember { Bible.editions(c).firstOrNull { it.id == ed }?.books?.firstOrNull { it.code == "PSA" }?.src in setOf("dra", "lxx", "lxxg", "vul") }
    fun hebToGreek(n: Int) = when { n <= 8 || n >= 148 -> n; n == 9 || n == 10 -> 9; n <= 113 -> n - 1; n == 114 || n == 115 -> 113; n == 116 -> 114; n <= 146 -> n - 1; else -> 146 }
    fun greekToHeb(n: Int) = when { n <= 8 || n >= 148 -> n; n == 9 -> 9; n <= 112 -> n + 1; n == 113 -> 114; n <= 115 -> 116; n <= 145 -> n + 1; else -> 147 }
    fun goPs(n: Int, v: Int = 1, isGreek: Boolean) = open("bible~$ed~PSA~${if (isGreek == greek) n else if (isGreek) greekToHeb(n) else hebToGreek(n)}~$v")
    fun rangePs(s: String): List<Pair<String, Int>> = Regex("^(\\d+)(?:-(\\d+))?$").matchEntire(s)?.groupValues?.let { m -> (m[1].toInt()..(m[2].toIntOrNull() ?: m[1].toInt())).map { "$it" to it } }
        ?: s.split(Regex(",\\s*")).mapNotNull { part -> Regex("^(\\d+)").find(part)?.let { part to it.value.toInt() } }
    Screen {
        item { Head(tr("Praying the Psalms"), tr("Two ancient ways of praying the whole Psalter in order."), close) }
        item { Card {
            Text((tr("Book of Common Prayer") + " · " + tr("day") + " $dom").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
            Text(tr("Morning and Evening Prayer"), style = MaterialTheme.typography.titleLarge)
            B.optJSONArray(dom - 1)?.let { tb -> listOf(tr("Morning") to tb.getString(0), tr("Evening") to tb.getString(1)).forEach { (l, s) ->
                Text(l, style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { rangePs(s).forEach { (lab, n) -> Pill(lab) { goPs(n, isGreek = false) } } } } }
            Text(tr("The 1662 Prayer Book divides the 150 psalms over thirty days; on the 31st, day 30 is repeated. Numbers are Hebrew (as in most English Bibles)."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
        } }
        item { Card {
            Text(tr("Orthodox Psalter · a 20-day cycle").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
            Text(tr("Kathisma") + " ${kd + 1}", style = MaterialTheme.typography.titleLarge)
            K.optJSONArray(kd)?.let { k -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { (k.getInt(0)..k.getInt(1)).forEach { n -> Pill("$n") { goPs(n, isGreek = true) } } } }
            Text(tr("The Orthodox Psalter is divided into twenty kathismata (“sessions”), numbered in the Greek way. In church the whole Psalter is read each week (twice in Lent); here, one kathisma a day takes you through it every twenty days."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
        } }
        item { Text(tr("All twenty kathismata"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        items((0 until K.length()).toList()) { i -> val k = K.getJSONArray(i)
            Text((if (i == kd) "● " else "") + tr("Kathisma") + " ${i + 1}  ·  " + tr("Psalms") + " ${k.getInt(0)}" + (if (k.getInt(1) != k.getInt(0)) "–${k.getInt(1)}" else ""),
                style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(8.dp)) { goPs(k.getInt(0), isGreek = true) }.padding(vertical = 8.dp)) }
        item { Text(tr("The thirty-day Prayer Book psalter"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        items((0 until B.length()).toList()) { i -> val x = B.getJSONArray(i)
            Text((if (i == dom - 1) "● " else "") + tr("Day") + " ${i + 1}  ·  " + tr("Morning") + " ${x.getString(0)} · " + tr("Evening") + " ${x.getString(1)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 4.dp)) }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp)) }
    }
}
