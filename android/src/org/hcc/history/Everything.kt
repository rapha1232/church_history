package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** Every page and tool (js/discover.js FEATURES, as native/FEATURES.json), and what the reader has opened (hcc.seen, as the page keeps it). */
object Features {
    class F(val id: String, val group: Int, val title: String, val what: String, val words: String)
    private var all: Pair<List<String>, List<F>>? = null
    @Synchronized fun get(c: Context): Pair<List<String>, List<F>> = all ?: try {
        val o = JSONObject(Widgets.asset(c, "native/FEATURES.json"))
        val g = o.getJSONArray("groups").let { a -> (0 until a.length()).map(a::getString) }
        g to o.getJSONArray("list").let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r -> F(r.getString(0), r.getInt(1), r.getString(2), r.getString(3), r.optString(4)) } } }
    } catch (_: Exception) { emptyList<String>() to emptyList() }.also { all = it }
    fun seen(c: Context): JSONObject = Reader.obj(c, "hcc.seen") ?: JSONObject()
    fun mark(c: Context, id: String) { val s = seen(c); if (!s.has(id)) Reader.put(c, "hcc.seen", s.put(id, System.currentTimeMillis()).toString()) }
    /** Where a feature opens in the native app; null for what only a browser has (installing the web app, keyboard shortcuts). */
    fun go(id: String): String? = when {
        id == "bible:today" -> "ref-readings"
        id in setOf("bible:search", "bible:topics", "bible:names", "bible:harmony", "bible:psalter", "bible:parallels", "bible:lexicon", "bible:fathers") -> "bible-" + id.removePrefix("bible:")
        id == "bible:plans" -> "ref-plans"
        id == "bible:notes" -> "ref-notebook"
        id == "bible:places" -> "bible-names"
        id.startsWith("bible:") -> "bible"
        id == "do:sync" || id == "do:look" -> "ref-settings"
        id == "do:widgets" -> "widgets"
        id == "do:all" -> "series"
        id == "do:install" || id == "do:keys" || id == "do:print" || id == "do:cite" -> null
        else -> id
    }
}

@Composable
fun EverythingScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val (groups, list) = remember { Features.get(c) }
    val seen = remember { Features.seen(c) }
    var q by remember { mutableStateOf("") }
    val shown = remember(q) { val n = q.trim().lowercase(); list.filter { Features.go(it.id) != null && (n.isEmpty() || (tr0(c, it.title) + " " + tr0(c, it.what) + " " + it.words + " " + it.title).lowercase().contains(n)) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(tr("Everything in the app"), style = MaterialTheme.typography.displaySmall)
                Text(tr("Every page and tool in one list. Those you have not opened yet are marked, so nothing stays hidden."), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant)
                OutlinedTextField(q, { q = it }, label = { Text(tr("Find a tool")) }, placeholder = { Text(tr("Map, harmony, widget, backup…")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }
        shown.groupBy { it.group }.toSortedMap().forEach { (g, fs) ->
            item(key = "g$g") { Text(tr(groups.getOrElse(g) { "" }), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 10.dp)) }
            items(fs, key = { it.id }) { f ->
                Card(onClick = { Features.mark(c, f.id); Features.go(f.id)?.let(open) }) {
                    Text(tr(f.title) + if (!seen.has(f.id)) "  ·  " + tr("New to you") else "", style = MaterialTheme.typography.titleMedium)
                    Text(tr(f.what), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                }
            }
        }
        if (shown.isEmpty()) item { Text(tr("Nothing matches. Try another word."), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant) }
        item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 24.dp)) }
    }
}

private fun tr0(c: Context, s: String) = L10n.tr(c, s)
