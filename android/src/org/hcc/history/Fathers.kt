package org.hcc.history

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** The early Christian texts library (js/texts-reader.js, bible/texts/): the catalog, then a work chapter by chapter. */
object Texts {
    private var cat: List<JSONObject>? = null
    fun catalog(c: Context): List<JSONObject> = cat ?: (try { JSONArray(Bible.unwrap(Widgets.asset(c, "bible/texts/index.js"))).let { a -> (0 until a.length()).map(a::getJSONObject) } } catch (_: Exception) { emptyList() }).also { cat = it }
    fun meta(c: Context, id: String) = catalog(c).firstOrNull { it.optString("id") == id }
    fun chapters(c: Context, id: String): List<JSONObject> = try { JSONObject(Bible.unwrap(Widgets.asset(c, "bible/texts/$id.js"))).getJSONArray("ch").let { a -> (0 until a.length()).map(a::getJSONObject) } } catch (_: Exception) { emptyList() }
    fun chName(m: JSONObject, n: String) = when {
        n == "0" -> m.optString("zero").ifEmpty { if (m.has("book")) "Preface" else "Greeting" }
        n.startsWith("App") -> n.replace("App.", "Appended document")
        m.optString("unit") == "section" -> (if ('–' in n) "Sections " else "Section ") + n
        else -> "Chapter $n"
    }
    fun cite(m: JSONObject, n: String) = m.optString("cite") + when {
        n == "0" -> if (m.optString("zero").isNotEmpty()) " " + m.optString("zero").lowercase().take(4) + "." else if (m.has("book")) " " + m.optString("book") + " pref." else " greeting"
        n.startsWith("App") -> ", " + n.replace("App.", "appendix")
        m.has("book") -> " " + m.optString("book") + "." + n
        else -> " $n"
    }
    /** One paragraph's markup (i, sup data-fn, a data-sref, b.ft-sec) as styled text; scripture references open the Bible. */
    fun para(html: String, link: SpanStyle, open: (String) -> Unit, note: (Int) -> Unit): AnnotatedString = buildAnnotatedString {
        val tag = Regex("<(/?)(\\w+)([^>]*)>")
        var i = 0; val stack = ArrayList<Int>()
        for (m in tag.findAll(html)) {
            append(unescape(html.substring(i, m.range.first))); i = m.range.last + 1
            val (close, name, attrs) = m.destructured
            if (close.isNotEmpty()) { if (stack.isNotEmpty()) pop(stack.removeAt(stack.size - 1)); continue }
            val a = { k: String -> Regex("$k=\"([^\"]*)\"").find(attrs)?.groupValues?.get(1) ?: "" }
            stack += when (name) {
                "i" -> pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                "b" -> pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                "sup" -> a("data-fn").toIntOrNull()?.let { n -> pushLink(LinkAnnotation.Clickable("fn$n", TextLinkStyles(link.merge(SpanStyle(fontSize = 0.7.em, baselineShift = BaselineShift.Superscript)))) { note(n) }) }
                    ?: pushStyle(SpanStyle(fontSize = 0.7.em, baselineShift = BaselineShift.Superscript))
                "a" -> a("data-sref").split('~').let { r -> pushLink(LinkAnnotation.Clickable("s" + m.range.first, TextLinkStyles(link)) { if (r.size >= 3) open("bible~web~${r[0]}~${r[1]}~${r[2]}") }) }
                else -> pushStyle(SpanStyle())
            }
        }
        append(unescape(html.substring(i)))
    }
    private fun unescape(s: String) = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
}

/** Where a native tool should start ("ref-fathers~1clem~5" → "1clem~5"), set as it opens. */
internal var toolArg = ""

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FathersScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val cat = remember { Texts.catalog(c) }
    val start = remember { toolArg.split('~') }
    var id by rememberSaveable { mutableStateOf(start[0].takeIf { s -> cat.any { it.optString("id") == s } } ?: "") }
    if (id.isEmpty()) {
        // a work in several books (the Confessions) is one row, with a link to each book
        val rows = remember { cat.filter { it.optString("set").isEmpty() || cat.first { x -> x.optString("set") == it.optString("set") } === it } }
        ToolList(Titles.of(c, "ref-fathers"), "Find a text or writer", "No text by that name.", rows, { it.optString("id") },
            { it.optString("title") + " " + it.optString("set") + " " + it.optString("author") }, { it.optString("author") }, close) { w ->
            val set = w.optString("set")
            val books = if (set.isEmpty()) listOf(w) else cat.filter { it.optString("set") == set }
            val words = books.sumOf { it.optInt("words") }
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { id = w.optString("id") }.padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(set.ifEmpty { w.optString("title") }, style = MaterialTheme.typography.titleMedium)
                Auth.work(c, w.optString("id")).takeIf { it.isNotEmpty() }?.let { k -> Auth.get(c, k)?.let { Text(it.optString("label"), style = MaterialTheme.typography.labelMedium, color = Auth.colour(it.optString("kind"))) } }
                val n = w.optJSONArray("chapters")?.let { a -> (0 until a.length()).count { a.getJSONArray(it).let { r -> r.optString(0) != "0" && !r.optBoolean(2) } } } ?: 0
                Text(listOf(w.optString("author"), w.optString("date"),
                    if (set.isEmpty()) "$n ${if (w.optString("unit") == "section") "sections" else "chapters"} · about ${maxOf(1, words / 230)} min" else "${books.size} books · about ${"%.1f".format(words / 230.0 / 60)} hours",
                    "trans. " + w.optString("tr")).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                if (books.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    books.forEach { b -> Pill(b.optString("title").substringAfterLast(", Book ")) { id = b.optString("id") } }
                }
            }
        }
        return
    }
    val m = Texts.meta(c, id) ?: return
    val chs = remember(id) { Texts.chapters(c, id) }
    val books = cat.filter { m.optString("set").isNotEmpty() && it.optString("set") == m.optString("set") && it.optString("author") == m.optString("author") }
    val bi = books.indexOfFirst { it.optString("id") == id }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val notes = remember(id) { mutableStateOf(setOf<String>()) }
    var jump by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        val k = if (start[0] == id) chs.indexOfFirst { it.optString("n") == start.getOrNull(1) } else -1
        list.scrollToItem(if (k >= 0) k + 1 else 0)
    }
    val link = SpanStyle(color = p.primary)
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), state = list) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BackLink("All texts", { id = "" })
                Text(m.optString("author"), style = MaterialTheme.typography.labelLarge, color = p.primary)
                Text(m.optString("title"), style = MaterialTheme.typography.headlineMedium)
                Text(m.optString("date"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                Text("Translated by ${m.optString("tr")}. From ${m.optString("ed")}. ${m.optString("brackets")}", style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                Auth.work(c, id).takeIf { it.isNotEmpty() }?.let { AuthBox(it) }
                if (books.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    books.getOrNull(bi - 1)?.let { b -> Pill("← " + b.optString("title").substringAfterLast(", ")) { id = b.optString("id") } }
                    books.getOrNull(bi + 1)?.let { b -> Pill(b.optString("title").substringAfterLast(", ") + " →") { id = b.optString("id") } }
                }
                Box { Pill("Go to a chapter") { jump = true }
                    DropdownMenu(jump, { jump = false }) {
                        chs.forEachIndexed { i, ch -> DropdownMenuItem({ Text(Texts.chName(m, ch.optString("n")) + ch.optString("t").let { t -> if (t.isNotEmpty() && t != Texts.chName(m, ch.optString("n"))) " · " + t.take(50) else "" }) },
                            { jump = false; scope.launch { list.scrollToItem(i + 1) } }) }
                    }
                }
            }
        }
        chs.forEach { ch ->
            item(key = ch.optString("n")) {
                val n = ch.optString("n")
                val fn = ch.optJSONArray("fn")?.let { a -> (0 until a.length()).map(a::getString) } ?: emptyList()
                val paras = ch.optJSONArray("p")?.let { a -> (0 until a.length()).map(a::getString) } ?: emptyList()
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(Texts.chName(m, n), style = MaterialTheme.typography.titleLarge)
                    ch.optString("t").takeIf { it.isNotEmpty() && it != Texts.chName(m, n) }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
                    Auth.chapter(c, id, n).takeIf { it.isNotEmpty() }?.let { AuthBox(it) }
                    paras.forEach { Text(Texts.para(it, link, open) { notes.value = notes.value + n }, style = MaterialTheme.typography.bodyLarge) }
                    if (fn.isNotEmpty()) {
                        val shown = n in notes.value
                        Text((if (shown) "Hide notes" else "Notes (${fn.size})"), style = MaterialTheme.typography.labelLarge, color = p.primary,
                            modifier = Modifier.clickable(role = Role.Button) { notes.value = if (shown) notes.value - n else notes.value + n }.padding(vertical = 6.dp))
                        if (shown) fn.forEachIndexed { i, f -> Text(buildAnnotatedString { append("${i + 1}. "); append(Texts.para(f, link, open) {}) }, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("Share card") {
                            val text = paras.joinToString(" ") { Texts.para(it, link, {}, {}).text.replace(Regex("\\s+"), " ") }
                            Export.share(c, Export.card(c, text, m.optString("author"), Texts.cite(m, n), "trans. ${m.optString("tr")}; ${m.optString("ed")}"), "image/png")
                        }
                        Pill("Share") {
                            val text = paras.joinToString(" ") { Texts.para(it, link, {}, {}).text.replace(Regex("\\s+"), " ") }.let { if (it.length > 1200) it.take(1200).substringBeforeLast(' ') + " …" else it }
                            c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, "“$text”\n\n${m.optString("author")}, ${Texts.cite(m, n)} (trans. ${m.optString("tr")}; ${m.optString("ed")})"), null))
                        }
                    }
                }
            }
        }
        item { Box(Modifier.padding(24.dp)) }
    }
}
