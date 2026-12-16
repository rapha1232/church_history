package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** Workspaces (js/workspaces.js): named sets of places to study together, kept as hcc.workspaces ([{id, n, at, pages: [{h, l}]}])
 *  and hcc.ws.cur (the open one), so they go into backups and stay shared with the page's own. Addresses keep the page's "#". */
object Workspaces {
    const val MAX = 12
    fun all(c: Context): MutableList<JSONObject> = try { JSONArray(Reader.data(c).optString("hcc.workspaces", "[]")).let { a -> (0 until a.length()).map(a::getJSONObject).toMutableList() } } catch (_: Exception) { mutableListOf() }
    fun save(c: Context, w: List<JSONObject>) = Reader.put(c, "hcc.workspaces", JSONArray(w).toString())
    fun cur(c: Context): JSONObject? = Reader.str(c, "hcc.ws.cur").let { id -> all(c).firstOrNull { it.optString("id") == id } }
    fun setCur(c: Context, id: String) = Reader.put(c, "hcc.ws.cur", JSONObject.quote(id))
    fun pages(w: JSONObject): List<Pair<String, String>> = w.optJSONArray("pages")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).let { p -> p.optString("h") to p.optString("l") } } } ?: emptyList()
    /** A place for an address the app opens (episode, tool, Bible chapter), with what it is called. */
    fun place(c: Context, h: String): Pair<String, String> {
        val r = h.split('~')
        val l = if (r[0] == "bible" && r.size >= 4) Bible.editions(c).firstOrNull { it.id == r[1] }?.let { e -> (e.books.firstOrNull { it.code == r[2] }?.name ?: r[2]) + " " + r[3] + " (" + e.short + ")" } ?: "${r[2]} ${r[3]}"
            else Titles.of(c, r[0])
        return "#$h" to l
    }
    fun bibleHere(c: Context) = BiblePlace.get(c).let { (ed, b, ch) -> "bible~$ed~$b~$ch" }
}

@Composable
fun WorkspacesScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    val all = remember(rev) { Workspaces.all(c) }
    val cur = remember(rev) { Reader.str(c, "hcc.ws.cur") }
    val seeds = remember { listOfNotNull(Workspaces.place(c, Workspaces.bibleHere(c)), Series.continueId(c)?.let { Workspaces.place(c, it) }) }
    var name by remember { mutableStateOf("") }
    val picked = remember { androidx.compose.runtime.mutableStateListOf(*seeds.indices.toList().toTypedArray()) }
    var undo by remember { mutableStateOf<Pair<Int, JSONObject>?>(null) }
    fun save(w: List<JSONObject>) { Workspaces.save(c, w); rev++ }
    fun go(w: JSONObject) { Workspaces.setCur(c, w.optString("id")); rev++; Workspaces.pages(w).firstOrNull()?.let { open(it.first.removePrefix("#")) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(Titles.of(c, "ref-workspaces"), style = MaterialTheme.typography.displaySmall)
                Text(Titles.lede(c, "ref-workspaces"), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant)
            }
        }
        item {
            Card {
                Text(tr("New workspace"), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(name, { name = it.take(60) }, label = { Text(tr("Name")) }, placeholder = { Text(tr("e.g. Nicaea and John 1")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (seeds.isNotEmpty()) Text(tr("Start it with"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                seeds.forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(8.dp)) { if (i in picked) picked.remove(i) else picked.add(i) }) {
                        Checkbox(i in picked, null); Text(s.second, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Pill(tr("Create and open"), Modifier.fillMaxWidth()) {
                    if (name.isBlank()) return@Pill
                    val w = JSONObject().put("id", java.util.UUID.randomUUID().toString().take(12)).put("n", name.trim()).put("at", System.currentTimeMillis())
                        .put("pages", JSONArray(picked.sorted().map { JSONObject().put("h", seeds[it].first).put("l", seeds[it].second) }))
                    save(listOf(w) + all); name = ""; go(w)
                }
            }
        }
        item { Text(tr("Your workspaces"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
        undo?.let { (k, w) -> item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Workspace deleted"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Pill(tr("Undo")) { save(all.toMutableList().apply { add(k.coerceAtMost(size), w) }); undo = null }
            }
        } }
        if (all.isEmpty()) item { Text(tr("No workspace yet."), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant) }
        items(all, key = { it.optString("id") }) { w ->
            val pages = Workspaces.pages(w)
            Card {
                Text(w.optString("n") + if (w.optString("id") == cur) " · " + tr("open") else "", style = MaterialTheme.typography.titleMedium)
                Text("${pages.size} " + tr(if (pages.size == 1) "place" else "places"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                pages.forEachIndexed { i, (h, l) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(l, style = MaterialTheme.typography.bodyLarge, color = p.primary, modifier = Modifier.weight(1f).tap(shape = RoundedCornerShape(8.dp)) { open(h.removePrefix("#")) }.padding(vertical = 6.dp))
                        Text(tr("Remove"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.tap {
                            w.optJSONArray("pages")?.remove(i); save(all) }.padding(8.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(tr("Open"), Modifier.weight(1f)) { go(w) }
                    Pill(tr("Delete"), Modifier.weight(1f)) {
                        val k = all.indexOf(w); if (w.optString("id") == cur) Workspaces.setCur(c, ""); save(all.filter { it !== w }); undo = k to w }
                }
            }
        }
        item { Text(tr("Kept on this device and in your backups. A workspace keeps addresses only, so it opens whatever those pages hold today."),
            style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(bottom = 32.dp)) }
    }
}

/** The open workspace's bar, over every screen: its places in one tap, "Add this page" for the one in view, and ✕ to close the bar
 *  (the workspace stays saved). here: the address in view, or null where nothing can be added. */
@Composable
fun WorkspaceBar(rev: Int, here: String?, open: (String) -> Unit, changed: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val w = Workspaces.cur(c) ?: return   // read each time: Reader keeps the data in memory
    val pages = Workspaces.pages(w)
    val hereP = here?.let { Workspaces.place(c, it) }
    Row(Modifier.fillMaxWidth().background(p.surfaceContainerHigh).padding(horizontal = 12.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(w.optString("n"), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.tap { open("ref-workspaces") }.padding(6.dp))
        pages.forEach { (h, l) ->
            val on = hereP?.first == h
            Text(l, style = MaterialTheme.typography.labelLarge, color = if (on) p.onPrimary else p.onSurface, maxLines = 1,
                modifier = Modifier.background(if (on) p.primary else p.surfaceContainer, RoundedCornerShape(50)).tap { open(h.removePrefix("#")) }.padding(horizontal = 12.dp, vertical = 6.dp))
        }
        if (hereP != null && pages.none { it.first == hereP.first } && pages.size < Workspaces.MAX)
            Text("+ " + tr("Add this page"), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.tap {
                val all = Workspaces.all(c); all.firstOrNull { it.optString("id") == w.optString("id") }?.optJSONArray("pages")?.put(JSONObject().put("h", hereP.first).put("l", hereP.second))
                Workspaces.save(c, all); changed() }.padding(8.dp))
        Text("✕", style = MaterialTheme.typography.titleMedium, color = p.onSurfaceVariant, modifier = Modifier.tap { Workspaces.setCur(c, ""); changed() }.padding(8.dp))
    }
}
