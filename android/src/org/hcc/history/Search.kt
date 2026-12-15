package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer

/**
 * Search across what the native app holds: episodes (title and full text), prayers, every page's title and lede,
 * and Bible references ("John 3:16", "Ps 23"). The page's own search (js/search.js) also covers the Bible's text,
 * the Fathers and the reference data; "Search everything" hands the words to it.
 */
object Search {
    data class Hit(val kind: String, val target: String, val title: String, val text: String)
    private class Entry(val hit: Hit, val title: String, val body: String)

    private var index: List<Entry>? = null

    /** Lower case without accents, so "Ephrem" finds "Ephrém" and "theotokos" finds "Theotókos". */
    fun norm(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    private fun text(o: Any?, out: StringBuilder) {
        when (o) {
            is JSONObject -> for (k in o.keys()) if (k in setOf("text", "runs", "blocks", "items", "rows", "term", "caption", "title")) text(o.opt(k), out)
            is JSONArray -> for (i in 0 until o.length()) text(o.opt(i), out)
            is String -> out.append(o).append(' ')
        }
    }

    @Synchronized private fun index(c: Context): List<Entry> = index ?: run {
        val out = ArrayList<Entry>()
        for (s in Series.seasons(c)) for (e in s.episodes) {
            val sb = StringBuilder(e.synopsis).append(' ')
            Series.page(c, e.id)?.let { text(it.opt("blocks"), sb) }
            val body = sb.toString().replace(Regex("\\s+"), " ")
            out += Entry(Hit("Episode · ${e.label}", e.id, e.title, body), norm(e.title), norm(body))
        }
        for (p in Prayers.list(c)) out += Entry(Hit("Prayer", "prayer:" + p.id, p.title, p.text.ifEmpty { p.ref }), norm(p.title), norm(p.text + " " + p.src))
        val t = try { JSONObject(Widgets.asset(c, "native/titles.json")) } catch (_: Exception) { JSONObject() }
        for (id in t.keys()) {
            if (Series.episode(c, id) != null) continue
            val r = t.getJSONArray(id)
            out += Entry(Hit("Page", id, r.optString(0), r.optString(1)), norm(r.optString(0)), norm(r.optString(1)))
        }
        People.all(c).let { o -> for (id in o.keys()) o.getJSONObject(id).let { q -> out += Entry(Hit("Person", id, q.optString("name"), q.optString("d")), norm(q.optString("name")), norm(q.optString("d") + " " + q.optString("sum"))) } }
        out.also { index = it }
    }

    /** "John 3:16", "1 Cor 13", "ps 23": a book whose name starts with the words given, a chapter, perhaps a verse. */
    fun reference(c: Context, q: String): Triple<Bible.Book, Int, Int>? = reference(Bible.editions(c).firstOrNull { it.id == "web" }?.books ?: emptyList(), q)

    fun reference(books: List<Bible.Book>, q: String): Triple<Bible.Book, Int, Int>? {
        val m = Regex("^(\\d?\\s*[\\p{L} ]+?)\\.?\\s+(\\d+)(?::(\\d+))?$").matchEntire(q.trim()) ?: return null
        val name = norm(m.groupValues[1]).replace(" ", "")
        val b = books.firstOrNull { norm(it.name).replace(" ", "").startsWith(name) } ?: return null
        val ch = m.groupValues[2].toInt().takeIf { it in 1..b.chapters } ?: return null
        return Triple(b, ch, m.groupValues[3].toIntOrNull() ?: 0)
    }

    fun find(c: Context, q: String): List<Hit> {
        val words = norm(q).split(Regex("\\W+")).filter { it.length > 1 }
        if (words.isEmpty()) return emptyList()
        val all = index(c)
        val inTitle = all.filter { e -> words.all { it in e.title } }
        val inBody = all.filter { e -> e !in inTitle && words.all { it in e.title || it in e.body } }
        return (inTitle + inBody).take(60).map { e -> e.hit.copy(text = snippet(e.hit.text, words.first())) }
    }

    /** About 140 characters of the text around the first match. */
    private fun snippet(t: String, w: String): String {
        val i = norm(t).indexOf(w)
        if (i < 0) return t.take(140)
        val a = (i - 60).coerceAtLeast(0)
        return (if (a > 0) "…" else "") + t.substring(a, (a + 140).coerceAtMost(t.length)).trim() + if (a + 140 < t.length) "…" else ""
    }
}

@Composable
fun SearchScreen(open: (String) -> Unit, openBible: (Bible.Book, Int) -> Unit, openPrayer: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var q by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val ref = remember(q) { Search.reference(c, q) }
    val hits by produceState(emptyList<Search.Hit>(), q) { value = if (q.trim().length < 2) emptyList() else withContext(Dispatchers.Default) { Search.find(c, q) } }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding()) {
        TextField(
            q, { q = it }, placeholder = { Text(tr("Search episodes, prayers, pages, or a verse such as John 3:16")) }, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), shape = RoundedCornerShape(999.dp),
            colors = TextFieldDefaults.colors(focusedContainerColor = p.surfaceContainerHigh, unfocusedContainerColor = p.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth().padding(16.dp).focusRequester(focus),
        )
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (ref != null) item { Result("Bible", "${ref.first.name} ${ref.second}" + if (ref.third > 0) ":${ref.third}" else "", "Open in the Bible") { openBible(ref.first, ref.second) } }
            items(hits) { h ->
                Result(h.kind, h.title, h.text) {
                    when {
                        h.target.startsWith("prayer:") -> openPrayer(h.target.removePrefix("prayer:"))
                        else -> open(h.target)
                    }
                }
            }
            if (q.trim().length >= 2) item {
                Result("", "Search everything for “${q.trim()}”", "The Bible's text, the Fathers, people, places and the reference pages") { open("search~" + android.net.Uri.encode(q.trim())) }
            }
        }
    }
}

@Composable
private fun Result(kind: String, title: String, text: String, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp)) {
        if (kind.isNotEmpty()) Text(kind.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
