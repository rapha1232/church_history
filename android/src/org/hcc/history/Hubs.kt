package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** Doctrine hubs (js/hubs.js): each doctrine of the comparison matrix on one page, gathered at build time into native/HUBS.json. */
@Composable
fun HubsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val all = remember { try { JSONArray(Widgets.asset(c, "native/HUBS.json")).let { a -> (0 until a.length()).map(a::getJSONObject) } } catch (_: Exception) { emptyList() } }
    var cur by rememberSaveable { mutableStateOf(toolArg) }
    val h = all.firstOrNull { it.optString("id") == cur }
    if (h == null) {
        ToolList(Titles.of(c, "ref-hubs"), "Find a doctrine", "No doctrine by that name.", all, { it.optString("id") }, { it.optString("name") }, { "" }, close) { x ->
            Text(x.optString("name"), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { cur = x.optString("id") }.padding(horizontal = 20.dp, vertical = 14.dp))
        }
        return
    }
    fun rows(k: String) = h.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.get(it) } } ?: emptyList()
    val web = remember { Bible.editions(c).firstOrNull { it.id == "web" } }
    val muted = p.onSurfaceVariant
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        fun head(t: String) = item { Text(t, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp)) }
        item {
            BackLink("All doctrines", { cur = "" })
            Text(h.optString("name"), style = MaterialTheme.typography.displaySmall)
        }
        rows("defs").takeIf { it.isNotEmpty() }?.let { defs ->
            head("Definitions")
            defs.forEach { d -> val r = d as JSONArray
                item { Column(Modifier.fillMaxWidth().then(if (r.optString(2).isNotEmpty()) Modifier.clickable(role = Role.Button) { open(r.optString(2)) } else Modifier)) {
                    Text(r.optString(0), style = MaterialTheme.typography.titleMedium); Text(r.optString(1), style = MaterialTheme.typography.bodyMedium, color = muted)
                } }
            }
        }
        head("What the churches teach")
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows("cells").forEach { d -> val r = d as JSONArray
                    Row { Text(r.optString(0), style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(120.dp)); Text(r.optString(1), style = MaterialTheme.typography.bodyMedium) }
                    HorizontalDivider(color = p.outlineVariant)
                }
                if (h.optString("note").isNotEmpty()) Text(h.optString("note"), style = MaterialTheme.typography.bodySmall, color = muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("The whole matrix") { open("p3-matrix") }
                    if (h.optString("go").isNotEmpty()) Pill("The chapter on it") { open(h.optString("go")) }
                }
            }
        }
        rows("refs").takeIf { it.isNotEmpty() }?.let { refs ->
            head("Key passages")
            refs.forEach { ref ->
                item {
                    val m = Regex("^([1-3A-Z]{3})(\\d+):(\\d+)(?:-(\\d+))?").find(ref as String)
                    if (m != null) {
                        val (b, ch, v, v2) = m.destructured
                        val to = minOf(v2.toIntOrNull() ?: v.toInt(), v.toInt() + 2)
                        val text = remember(ref) { web?.books?.firstOrNull { it.code == b }?.let { bk -> Bible.chapter(c, bk, ch.toInt())?.filter { it.n in v.toInt()..to }?.joinToString(" ") { it.text } } ?: "" }
                        Card(onClick = { open("bible~web~$b~$ch~$v") }) {
                            Text(Mem.title(c, JSONObject().put("k", "v").put("b", b).put("c", ch.toInt()).put("v", v.toInt()).put("v2", v2.toIntOrNull() ?: v.toInt())), style = MaterialTheme.typography.titleMedium)
                            if (text.isNotEmpty()) Text(if (text.length > 260) text.take(250).substringBeforeLast(' ') + "…" else text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item { Text(tr("From the Bible’s topics: ") + rows("tp").joinToString(", "), style = MaterialTheme.typography.bodySmall, color = muted) }
        }
        if (h.optString("dc").isNotEmpty()) {
            head("Witnesses through the centuries")
            item { Pill("The dated witnesses, from Scripture to the confessions") { open("ref-doctrines~" + h.optString("dc")) } }
        }
        rows("councils").takeIf { it.isNotEmpty() }?.let { cs ->
            head("Councils")
            cs.forEach { d -> val r = d as JSONArray
                item { Column { Text(r.optString(0) + "  ·  " + r.optString(1), style = MaterialTheme.typography.titleMedium); Text(r.optString(2), style = MaterialTheme.typography.bodyMedium, color = muted) } }
            }
            item { Pill("All the councils") { open("ref-councils") } }
        }
        rows("eps").takeIf { it.isNotEmpty() }?.let { eps ->
            head("In the history")
            eps.take(14).forEach { id ->
                item { Series.episode(c, id as String)?.let { e -> Card(onClick = { open(id) }) {
                    Text(e.label, style = MaterialTheme.typography.labelLarge, color = muted); Text(e.title, style = MaterialTheme.typography.titleMedium)
                    if (e.synopsis.isNotEmpty()) Text(e.synopsis, style = MaterialTheme.typography.bodyMedium, color = muted)
                } } }
            }
            if (eps.size > 14) item { Text("${eps.size - 14} more episodes: search for “${h.optString("name")}”.", style = MaterialTheme.typography.bodySmall, color = muted) }
        }
        item { Text("", Modifier.padding(12.dp)) }
    }
}
