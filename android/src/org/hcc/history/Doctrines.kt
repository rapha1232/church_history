package org.hcc.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** How doctrines developed (js/doctrines.js): the dated witnesses to one stated proposition, from bible/doctrines.js. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoctrinesScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var adding by remember { androidx.compose.runtime.mutableStateOf<JSONObject?>(null) }
    adding?.let { AddToStudy(it) { adding = null } }
    val data = remember { try { JSONArray(Bible.unwrap(Widgets.asset(c, "bible/doctrines.js"))) } catch (_: Exception) { JSONArray() } }
    val all = remember { (0 until data.length()).map(data::getJSONObject) }
    var id by rememberSaveable { mutableStateOf(toolArg.takeIf { a -> all.any { it.optString("id") == a } } ?: all.firstOrNull()?.optString("id") ?: "") }
    val d = all.firstOrNull { it.optString("id") == id } ?: return
    val items = (0 until d.getJSONArray("items").length()).map(d.getJSONArray("items")::getJSONObject)
    val web = remember { Bible.editions(c).firstOrNull { it.id == "web" } }
    val st = mapOf("affirms" to ("Affirms" to p.primary), "denies" to ("Denies" to p.error),
        "qualified" to ("Affirms in a limited sense" to p.tertiary), "debated" to ("Read both ways" to p.onSurfaceVariant))
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(Titles.of(c, "ref-doctrines"), style = MaterialTheme.typography.displaySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { all.forEach { Chip(it.optString("title"), it.optString("id") == id) { id = it.optString("id") } } }
                Text(tr("The statement each witness is placed against"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                Text(d.optString("statement"), style = MaterialTheme.typography.titleLarge)
            }
        }
        items(items) { it ->
            val (label, col) = st[it.optString("stance")] ?: ("" to Color.Unspecified)
            val r = it.optJSONArray("ref")
            val go = when (it.optString("type")) {
                "bible" -> "bible~web~${r?.optString(0)}~${r?.optInt(1)}~${r?.optInt(2)}"
                "father" -> "ref-fathers~${it.optString("work")}~${it.optString("n")}"
                else -> "ref-texts~" + it.optString("doc")
            }
            Card(onClick = { open(go) }) {
                Text(it.optString("date"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                val who = if (r != null) Mem.title(c, JSONObject().put("k", "v").put("b", r.optString(0)).put("c", r.optInt(1)).put("v", r.optInt(2)).put("v2", r.optInt(3))) else it.optString("who")
                Text(who, style = MaterialTheme.typography.titleMedium)
                if (it.optString("cite").let { s -> s.isNotEmpty() && s != who }) Text(it.optString("cite"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                Text(label, style = MaterialTheme.typography.labelLarge, color = col, fontWeight = FontWeight.SemiBold)
                val q = if (r != null) remember(r.toString()) {
                    web?.books?.firstOrNull { b -> b.code == r.optString(0) }?.let { b -> Bible.chapter(c, b, r.optInt(1))?.filter { v -> v.n in r.optInt(2)..r.optInt(3) }?.joinToString(" ") { v -> v.text } } ?: ""
                } else it.optString("q")
                if (q.isNotEmpty()) Text(if (r != null) q else "“$q”", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                if (it.optString("note").isNotEmpty()) Text(it.optString("note"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                Text(tr("Add to study"), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) {
                    adding = when (it.optString("type")) {
                        "bible" -> JSONObject().put("type", "verse").put("b", r?.optString(0)).put("c", r?.optInt(1)).put("v", r?.optInt(2)).put("v2", r?.optInt(3)).put("ed", "web").put("text", q)
                        "father" -> JSONObject().put("type", "father").put("author", it.optString("who")).put("work", it.optString("cite")).put("date", it.optString("date")).put("quote", q)
                        else -> JSONObject().put("type", "doc").put("doc", it.optString("doc")).put("title", it.optString("who")).put("quote", q)
                    }.put("note", it.optString("note"))
                }.padding(vertical = 4.dp))
            }
        }
        item {
            Text(tr("Every quotation is checked word for word against the text in this app when the timeline is built. “Read both ways” marks witnesses whose meaning is disputed; they are not counted for either side."),
                style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(bottom = 24.dp))
        }
    }
}
