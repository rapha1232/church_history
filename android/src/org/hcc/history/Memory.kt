package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Learn by heart and recall, shared with the page (js/memory.js): hcc.memory {items: [{id, k: "v", b, c, v, v2} | {id, k: "p", p}, + card]}
 * and hcc.recall {c: {key: card}}. A card is {n, i, e, d}: reviews in a row, interval, ease, day due (SM-2, simplified, as the page).
 */
object Mem {
    val PRAY = listOf("our-father", "apostles-creed", "jesus-prayer", "glory-be", "hail-mary", "trisagion", "kyrie")
    fun today() = Prayers.dayNo().toInt()
    fun due(o: JSONObject?) = o == null || !o.has("d") || o.isNull("d") || o.optInt("d") <= today()

    /** q: 0 again, 3 hard, 4 good, 5 easy. Writes n, i, e, d into the card. */
    fun grade(card: JSONObject, q: Int): JSONObject {
        var n = card.optInt("n"); var i = card.optInt("i"); var e = card.optDouble("e", 2.5).takeIf { !it.isNaN() } ?: 2.5
        if (q < 3) { n = 0; i = 1 } else {
            n += 1
            i = if (n == 1) 1 else if (n == 2) (if (q == 5) 4 else 3) else max(i + 1, (i * e * (if (q == 3) .8 else if (q == 5) 1.3 else 1.0)).roundToInt())
        }
        e = max(1.3, ((e + .1 - (5 - q) * (.08 + (5 - q) * .02)) * 100).roundToInt() / 100.0)
        return card.put("n", n).put("i", i).put("e", e).put("d", today() + i)
    }

    /** "In the beginning, God" -> "I t b, G": each word's first letter, punctuation kept. */
    fun letters(t: String) = t.split(Regex("(?<=\\s)|(?=\\s)")).joinToString("") { w ->
        Regex("^([^\\p{L}]*)(\\p{L})[\\p{L}'’-]*(.*)$").matchEntire(w)?.let { m -> m.groupValues[1] + m.groupValues[2] + m.groupValues[3] } ?: w
    }
    /** Every third longer word hidden. */
    fun gaps(t: String): String { var i = 0; return t.split(" ").joinToString(" ") { w -> i++; if (i % 3 == 0 && w.count(Char::isLetter) > 2) "_".repeat(w.length) else w } }

    fun load(c: Context): JSONObject = (Reader.obj(c, "hcc.memory") ?: JSONObject()).apply { if (optJSONArray("items") == null) put("items", JSONArray()) }
    fun items(m: JSONObject) = m.getJSONArray("items").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
    fun save(c: Context, m: JSONObject) = Reader.put(c, "hcc.memory", m.toString())
    fun recall(c: Context): JSONObject = (Reader.obj(c, "hcc.recall") ?: JSONObject()).apply { if (optJSONObject("c") == null) put("c", JSONObject()) }

    private fun web(c: Context) = Bible.editions(c).firstOrNull { it.id == "web" }
    fun title(c: Context, it: JSONObject): String =
        if (it.optString("k") == "p") Prayers.list(c).firstOrNull { p -> p.id == it.optString("p") }?.title ?: it.optString("p")
        else (web(c)?.books?.firstOrNull { b -> b.code == it.optString("b") }?.name ?: it.optString("b")) + " ${it.optInt("c")}:${it.optInt("v")}" +
            (if (it.optInt("v2") > it.optInt("v")) "-${it.optInt("v2")}" else "")
    fun text(c: Context, it: JSONObject): String =
        if (it.optString("k") == "p") Prayers.list(c).firstOrNull { p -> p.id == it.optString("p") }?.text.orEmpty().replace("[", "").replace("]", "")
        else web(c)?.books?.firstOrNull { b -> b.code == it.optString("b") }?.let { b ->
            val v = it.optInt("v"); val v2 = max(v, it.optInt("v2"))
            Bible.chapter(c, b, it.optInt("c"))?.filter { x -> x.n in v..v2 }?.joinToString(" ") { x -> x.text }?.replace("[", "")?.replace("]", "")
        }.orEmpty()

    /** "Psalm 23:1-4", "john 3:16" -> a verse item, read against the WEB's book names. */
    fun parse(c: Context, s: String): JSONObject? {
        val m = Regex("^\\s*(.+?)\\s+(\\d+)[:.](\\d+)(?:\\s*-\\s*(\\d+))?\\s*$").matchEntire(s) ?: return null
        val q = m.groupValues[1].lowercase().removeSuffix("s").replace(" ", "")
        val b = web(c)?.books?.firstOrNull { it.name.lowercase().replace(" ", "").startsWith(q) } ?: return null
        val v = m.groupValues[3].toInt(); val v2 = m.groupValues[4].toIntOrNull() ?: v
        if (v2 < v || v2 - v > 30) return null
        return JSONObject().put("k", "v").put("b", b.code).put("c", m.groupValues[2].toInt()).put("v", v).apply { if (v2 > v) put("v2", v2) }
    }
    fun id(it: JSONObject) = if (it.optString("k") == "p") "p:" + it.optString("p")
        else "v:${it.optString("b")}.${it.optInt("c")}.${it.optInt("v")}" + (if (it.optInt("v2") > it.optInt("v")) "-${it.optInt("v2")}" else "")
}

/** One recall question: when did it happen (timeline), or which term is this (glossary). */
private class Q(val key: String, val ask: String, val right: String, val opts: List<String>, val ep: String)

private fun hash(s: String): String { var h = 0; for (ch in s) h = h * 31 + ch.code; return (h.toLong() and 0xffffffffL).toString(36) }

private fun questions(c: Context, kind: String, rc: JSONObject): List<Q> {
    val all: List<Q> = if (kind == "tl") {
        val a = (try { JSONObject(Widgets.asset(c, "native/TIMELINE.json")) } catch (_: Exception) { JSONObject() }).optJSONArray("items") ?: JSONArray()
        val T = (0 until a.length()).map { a.getJSONArray(it) }.filter { it.optString(4).isNotEmpty() }
        val seen = Reader.obj(c, "hcc.seen")
        val mine = T.filter { seen?.has(it.optString(4)) == true }
        (if (mine.size >= 4) mine else T).map { e ->
            val y = e.optInt(0)
            val near = T.filter { abs(it.optInt(0) - y) in 15..400 }.map { it.optString(1) }.shuffled()
            val opts = (listOf(e.optString(1)) + near + T.map { it.optString(1) }.shuffled()).distinct().take(4).shuffled()
            Q("tl:" + hash(e.optInt(0).toString() + e.optString(2)), e.optString(2), e.optString(1), opts, e.optString(4))
        }
    } else {
        val g = Widgets.glossary(c)
        val G = (0 until g.length()).map { g.getJSONArray(it) }.filter { it.optString(1).length in 20..400 }
        G.map { t ->
            val term = t.optString(0)
            val masked = t.optString(1).replace(Regex("\\b" + Regex.escape(term.removeSuffix("s")) + "\\w*", RegexOption.IGNORE_CASE), "____")
            Q("gl:$term", masked, term, (listOf(term) + G.map { it.optString(0) }.filter { it != term }.shuffled().take(3)).shuffled(), t.optString(2))
        }
    }
    val cards = rc.getJSONObject("c")
    return (all.filter { cards.has(it.key) && Mem.due(cards.optJSONObject(it.key)) }.shuffled() + all.filter { !cards.has(it.key) }.shuffled()).take(10)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    var sess by remember { mutableStateOf("") }   // "", "learn", "tl", "gl"
    val m = remember(rev) { Mem.load(c) }
    val items = Mem.items(m).sortedBy { it.optInt("d") }
    if (sess.isNotEmpty()) { Practise(sess, open) { sess = ""; rev++ }; return }
    val nDue = items.count(Mem::due)
    val have = items.map(Mem::id).toSet()
    val bms = remember(rev) { VerseNotes.all(c).let { n -> n.keys().asSequence().filter { n.optJSONObject(it)?.optBoolean("k") == true }.toList() } }
        .map { k -> k.split('.').let { JSONObject().put("k", "v").put("b", it[0]).put("c", it.getOrElse(1) { "1" }.toInt()).put("v", it.getOrElse(2) { "1" }.toInt()) } }
        .filter { Mem.id(it) !in have }.take(20)
    val prs = Mem.PRAY.map { JSONObject().put("k", "p").put("p", it) }.filter { Mem.id(it) !in have && Prayers.list(c).any { p -> p.id == it.optString("p") } }
    var ref by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    fun add(it: JSONObject) { it.put("id", Mem.id(it)).put("d", Mem.today()); m.getJSONArray("items").put(it); Mem.save(c, m); rev++ }

    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BackLink(close = close)
            Text(Titles.of(c, "ref-memory"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
            Text(tr("Verses and prayers"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
            if (items.isEmpty()) Text(tr("Choose verses and prayers to learn. Each comes back when it is due: soon at first, then less often as you remember it."),
                style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            else Pill(if (nDue > 0) "Practise now ($nDue)" else "Nothing due today") { if (nDue > 0) sess = "learn" }
        }
        items(items, key = { Mem.id(it) }) { it ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(Mem.title(c, it), style = MaterialTheme.typography.bodyLarge)
                    val n = it.optInt("d", Mem.today()) - Mem.today()
                    Text(if (n <= 0) "Due today" else if (n == 1) "Due tomorrow" else "Due in $n days", style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                }
                Text(tr("Remove"), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) {
                    Undo.keep(c, "hcc.memory", "Removed") { rev++ }
                    val a = m.getJSONArray("items"); (0 until a.length()).firstOrNull { i -> Mem.id(a.getJSONObject(i)) == Mem.id(it) }?.let(a::remove); Mem.save(c, m); rev++
                }.padding(8.dp))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                OutlinedTextField(ref, { ref = it; err = "" }, Modifier.weight(1f), label = { Text(tr("Add a verse, e.g. Psalm 23:1-4")) }, singleLine = true,
                    isError = err.isNotEmpty(), supportingText = if (err.isEmpty()) null else ({ Text(err) }))
                Pill("Add") {
                    val it = Mem.parse(c, ref)
                    when { it == null -> err = "Type a reference with a verse, such as John 3:16 (at most 30 verses)"; Mem.id(it) in have -> err = "Already in your list"; else -> { add(it); ref = "" } }
                }
            }
            if (bms.isNotEmpty()) {
                Text(tr("From your Bible bookmarks"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { bms.forEach { b -> Chip("+ " + Mem.title(c, b), false) { add(b) } } }
            }
            if (prs.isNotEmpty()) {
                Text(tr("Prayers and the creed"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { prs.forEach { b -> Chip("+ " + Mem.title(c, b), false) { add(b) } } }
            }
            Text(tr("Recall"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 24.dp, bottom = 4.dp))
            Text(tr("Questions on the history, made from the timeline and the glossary. Each answer links to where it is told."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                Pill("When did it happen?", Modifier.weight(1f)) { sess = "tl" }
                Pill("Which term?", Modifier.weight(1f)) { sess = "gl" }
            }
            Text(tr("There are no scores, streaks or badges. Everything stays on this device and goes into your backups."), style = MaterialTheme.typography.bodySmall,
                color = p.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

/** A practice session: the verses and prayers due (learn), or ten recall questions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Practise(kind: String, open: (String) -> Unit, done: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val m = remember { Mem.load(c) }
    val rc = remember { Mem.recall(c) }
    val learn = remember { Mem.items(m).filter(Mem::due).sortedBy { it.optInt("d") } }
    val qs = remember { if (kind == "learn") emptyList() else questions(c, kind, rc) }
    val total = if (kind == "learn") learn.size else qs.size
    var at by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf("") }
    fun next() { at++; shown = false; picked = null; mode = ""; if (at >= total) done() }
    if (total == 0 || at >= total) { androidx.compose.runtime.LaunchedEffect(Unit) { done() }; return }

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BackLink("Close", done)
        if (kind == "learn") {
            val it = learn[at]
            val txt by produceState("", it) { value = withContext(Dispatchers.IO) { Mem.text(c, it) } }
            val md = mode.ifEmpty { when { it.optInt("n") == 0 -> "letters"; it.optInt("n") < 3 -> "gaps"; else -> "memory" } }
            Text("Learn by heart · ${at + 1} of $total", style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
            Text(Mem.title(c, it), style = MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("letters" to "First letters", "gaps" to "Gaps", "memory" to "From memory").forEach { (k, l) -> Chip(l, md == k) { mode = k; shown = false } }
            }
            Text(when { txt.isEmpty() -> ""; shown -> txt; md == "letters" -> Mem.letters(txt); md == "gaps" -> Mem.gaps(txt); else -> "Say it from memory, then show the text." },
                style = MaterialTheme.typography.bodyLarge, color = if (!shown && md == "memory") p.onSurfaceVariant else p.onSurface)
            if (!shown) Pill("Show the text") { shown = true }
            else {
                Text(tr("How well did you know it?"), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Again", 3 to "Hard", 4 to "Good", 5 to "Easy").forEach { (q, l) ->
                        Pill(l, Modifier.weight(1f)) {
                            val a = m.getJSONArray("items")
                            (0 until a.length()).map(a::getJSONObject).firstOrNull { x -> Mem.id(x) == Mem.id(it) }?.let { x -> Mem.grade(x, q); Mem.save(c, m) }
                            next()
                        }
                    }
                }
            }
        } else {
            val q = qs[at]
            Text((if (kind == "tl") "When did it happen?" else "Which term?") + " · ${at + 1} of $total", style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
            Text(q.ask, style = MaterialTheme.typography.titleLarge)
            q.opts.forEach { o ->
                val bg = when { picked == null -> p.surfaceContainerHigh; o == q.right -> NOTE_HL.getValue("g").copy(alpha = .5f); o == picked -> NOTE_HL.getValue("p").copy(alpha = .5f); else -> p.surfaceContainerHigh }
                Text(o, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg)
                    .clickable(enabled = picked == null, role = Role.Button) {
                        picked = o
                        val cards = rc.getJSONObject("c"); cards.put(q.key, Mem.grade(cards.optJSONObject(q.key) ?: JSONObject(), if (o == q.right) 4 else 0))
                        Reader.put(c, "hcc.recall", rc.toString())
                    }.padding(horizontal = 16.dp, vertical = 12.dp))
            }
            picked?.let { pk ->
                Text(if (pk == q.right) "Right." else "The answer is ${q.right}.", style = MaterialTheme.typography.titleMedium)
                if (q.ep.isNotEmpty()) Text(tr("Told in ") + (Series.episode(c, q.ep)?.title ?: Titles.of(c, q.ep)) + " →", style = MaterialTheme.typography.labelLarge, color = p.primary,
                    modifier = Modifier.clickable(role = Role.Button) { done(); open(q.ep) }.padding(vertical = 4.dp))
                Pill(if (at == total - 1) "Finish" else "Next") { next() }
            }
        }
    }
}
