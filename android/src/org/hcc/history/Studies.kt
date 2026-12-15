package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Studies, shared with the page (js/navigation-studies.js): hcc.studies {v: 1, list: [{id, title, overview, folder, sides: [{label, items}]}], folders}.
 * Read natively, with notes added and items removed; the other kinds of evidence are added in the page's editor ("studies~id").
 */
private object StudyStore {
    fun load(c: android.content.Context): JSONObject = (Reader.obj(c, "hcc.studies") ?: JSONObject()).apply {
        put("v", 1); if (optJSONArray("list") == null) put("list", JSONArray()); if (optJSONArray("folders") == null) put("folders", JSONArray())
    }
    fun list(s: JSONObject) = s.getJSONArray("list").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
    fun save(c: android.content.Context, s: JSONObject) = Reader.put(c, "hcc.studies", s.toString())
    fun arr(a: JSONArray?) = a?.let { (0 until it.length()).mapNotNull(it::optJSONObject) } ?: emptyList()

    /** Heading, subline and body of one item, as each kind's plain() on the page. */
    fun plain(c: android.content.Context, it: JSONObject): Triple<String, String, String> = when (it.optString("type")) {
        "verse" -> Triple(Mem.title(c, JSONObject().put("k", "v").put("b", it.optString("b")).put("c", it.optInt("c")).put("v", it.optInt("v")).put("v2", it.optInt("v2"))), it.optString("ed"), it.optString("text"))
        "father" -> Triple(it.optString("author").ifEmpty { "Church Father" }, listOf(it.optString("work"), it.optString("date")).filter(String::isNotEmpty).joinToString(", "), it.optString("quote"))
        "text" -> Triple(it.optString("work").ifEmpty { "Early Christian text" }, it.optString("author"), it.optString("quote"))
        "teach" -> Triple(it.optString("tradName").ifEmpty { it.optString("trad") } + ": " + it.optString("title"), it.optString("src"), it.optString("quote").let { q -> if (q.isNotEmpty()) "“$q”" else it.optString("text") })
        "ep" -> Triple(Series.episode(c, it.optString("ep"))?.title ?: Titles.of(c, it.optString("ep")), "Episode", "")
        "note" -> Triple(it.optString("title").ifEmpty { "Note" }, "", it.optString("text"))
        "link" -> Triple(it.optString("title").ifEmpty { it.optString("url") }, it.optString("url"), "")
        else -> Triple(it.optString("title").ifEmpty { Titles.of(c, it.optString("doc").ifEmpty { it.optString("council") }) }, it.optString("type").replaceFirstChar(Char::uppercase), it.optString("quote"))
    }
    /** Where an item leads: its episode or Bible passage. */
    fun target(it: JSONObject) = when (it.optString("type")) {
        "ep" -> it.optString("ep")
        "verse" -> "bible~web~${it.optString("b")}~${it.optInt("c")}~${it.optInt("v")}"
        "father" -> it.optString("ft").let { f -> if (f.isEmpty()) "" else "ref-fathers~$f" }
        else -> ""
    }
}

@Composable
fun StudiesScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    var cur by rememberSaveable { mutableStateOf("") }
    var naming by remember { mutableStateOf(false) }
    val s = remember(rev) { StudyStore.load(c) }
    val all = StudyStore.list(s)
    all.firstOrNull { it.optString("id") == cur }?.let { st -> Study(st, s, { cur = ""; rev++ }, open); return }
    val folders = StudyStore.arr(s.optJSONArray("folders")).associate { it.optString("id") to it.optString("name") }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            ToolList("Studies", "Find a study", "Gather the evidence on a question, for and against, without a verdict. Start one below.",
                all, { it.optString("id") }, { it.optString("title") + " " + it.optString("overview") }, { folders[it.optString("folder")].orEmpty() }, close) { st ->
                val n = StudyStore.arr(st.optJSONArray("sides")).sumOf { it.optJSONArray("items")?.length() ?: 0 }
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { cur = st.optString("id") }.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text(st.optString("title"), style = MaterialTheme.typography.bodyLarge)
                    Text("$n ${if (n == 1) "piece" else "pieces"} of evidence" + (folders[st.optString("folder")]?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Pill("+ New study", Modifier.fillMaxWidth().padding(16.dp)) { naming = true }
    }
    if (naming) Ask("New study", "Question or title", { naming = false }) { t ->
        val id = newId()
        val st = JSONObject().put("id", id).put("title", t).put("overview", "").put("created", System.currentTimeMillis()).put("updated", System.currentTimeMillis())
            .put("sides", JSONArray().put(JSONObject().put("label", "For").put("items", JSONArray())).put(JSONObject().put("label", "Against").put("items", JSONArray())))
        s.put("list", JSONArray(listOf(st) + all)); StudyStore.save(c, s); naming = false; cur = id; rev++
    }
}

/** A new id, as js/util.js uid(). */
internal fun newId() = System.currentTimeMillis().toString(36) + (0..4).map { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")

/** A one-field dialog: a name or a note. */
@Composable
private fun Ask(title: String, label: String, dismiss: () -> Unit, multi: Boolean = false, ok: (String) -> Unit) {
    var v by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) },
        text = { OutlinedTextField(v, { v = it }, label = { Text(label) }, singleLine = !multi, minLines = if (multi) 3 else 1, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { if (v.isNotBlank()) ok(v.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
        containerColor = MaterialTheme.colorScheme.surface)
}

/** One study: its overview, then each side with its evidence; a tap on a verse or an episode opens it. */
@Composable
private fun Study(st: JSONObject, s: JSONObject, close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(-1) }
    var deleting by remember { mutableStateOf(false) }
    val sides = remember(rev) { StudyStore.arr(st.optJSONArray("sides")) }
    fun save() { st.put("updated", System.currentTimeMillis()); StudyStore.save(c, s); rev++ }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BackLink("Studies", close)
            Text(st.optString("title"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
            if (st.optString("overview").isNotEmpty()) Text(st.optString("overview"), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            val counts = sides.map { it.optJSONArray("items")?.length() ?: 0 }
            Text(sides.zip(counts).joinToString(" · ") { (sd, n) -> "${sd.optString("label")}: $n" }, style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
        sides.forEachIndexed { si, sd ->
            item(key = "h$si") { Text(sd.optString("label"), style = MaterialTheme.typography.titleLarge, color = p.primary, modifier = Modifier.padding(top = 16.dp)) }
            val items = StudyStore.arr(sd.optJSONArray("items"))
            if (items.isEmpty()) item(key = "e$si") { Text("No evidence yet.", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
            items.forEachIndexed { ii, it ->
                item(key = "i$si.${it.optString("id")}.$ii") {
                    val (h, sub, body0) = StudyStore.plain(c, it)
                    // a verse added without its words (the page's seed) shows the WEB's
                    val body by androidx.compose.runtime.produceState(body0, it) {
                        if (body0.isEmpty() && it.optString("type") == "verse") value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            Mem.text(c, JSONObject().put("k", "v").put("b", it.optString("b")).put("c", it.optInt("c")).put("v", it.optInt("v")).put("v2", it.optInt("v2"))) }
                    }
                    val to = StudyStore.target(it)
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).then(if (to.isEmpty()) Modifier else Modifier.clickable(role = Role.Button) { open(to) }),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.width(3.dp).fillMaxHeight().background(p.outlineVariant))
                        Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(h + if (to.isNotEmpty()) " →" else "", style = MaterialTheme.typography.titleMedium)
                            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                            if (body.isNotEmpty()) Text(body, style = MaterialTheme.typography.bodyLarge.copy(fontStyle = if (it.optString("type") == "note") FontStyle.Normal else FontStyle.Italic))
                            if (it.optString("note").isNotEmpty()) Text(it.optString("note"), style = MaterialTheme.typography.bodyMedium)
                            Text("Remove", style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) {
                                sd.optJSONArray("items")?.remove(ii); save()
                            }.padding(vertical = 4.dp))
                        }
                    }
                }
            }
            item(key = "a$si") { Text("+ Add a note", style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { adding = si }.padding(vertical = 6.dp)) }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
                Pill("Edit in full →", Modifier.weight(1f)) { open("page:studies~" + st.optString("id")) }
                Pill("Delete study", Modifier.weight(1f)) { deleting = true }
            }
            Text("Add verses and the Fathers from the Bible with “Add to study”; documents, councils and the churches' teaching are added in the full editor.", style = MaterialTheme.typography.bodySmall,
                color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
    if (adding >= 0) Ask("Add a note to “${sides[adding].optString("label")}”", "Note", { adding = -1 }, multi = true) { t ->
        sides[adding].optJSONArray("items")?.put(JSONObject().put("id", newId()).put("type", "note").put("title", "").put("text", t)); adding = -1; save()
    }
    if (deleting) AlertDialog(onDismissRequest = { deleting = false }, title = { Text("Delete “${st.optString("title")}”?") },
        text = { Text("The study and all its evidence go. This cannot be undone.") },
        confirmButton = { TextButton(onClick = {
            val a = s.getJSONArray("list"); (0 until a.length()).firstOrNull { a.getJSONObject(it).optString("id") == st.optString("id") }?.let(a::remove)
            StudyStore.save(c, s); deleting = false; close()
        }) { Text("Delete study") } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("Keep it") } }, containerColor = MaterialTheme.colorScheme.surface)
}

/** "Add to study" from anywhere: pick a study and a side, or start a new study; the item goes at the end of that side. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun AddToStudy(item: JSONObject, close: () -> Unit) {
    val c = LocalContext.current; val p = MaterialTheme.colorScheme
    val s = remember { StudyStore.load(c) }; val all = remember { StudyStore.list(s) }
    var pick by remember { mutableStateOf(all.firstOrNull()?.optString("id") ?: "") }
    var side by remember { mutableStateOf(0) }
    var naming by remember { mutableStateOf(all.isEmpty()) }
    var done by remember { mutableStateOf("") }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = close, containerColor = p.background) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add to a study", style = MaterialTheme.typography.titleLarge)
            Text(StudyStore.plain(c, item).first, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            if (done.isNotEmpty()) { Text("Added to “$done”.", style = MaterialTheme.typography.bodyLarge, color = p.primary); Pill("Done", Modifier.fillMaxWidth(), onClick = close); return@Column }
            all.forEach { st ->
                Text((if (st.optString("id") == pick) "✓ " else "") + st.optString("title"), style = MaterialTheme.typography.bodyLarge, color = if (st.optString("id") == pick) p.primary else p.onSurface,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { pick = st.optString("id"); side = 0 }.padding(vertical = 8.dp))
            }
            val st = all.firstOrNull { it.optString("id") == pick }
            if (st != null) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudyStore.arr(st.optJSONArray("sides")).forEachIndexed { i, sd -> Chip(sd.optString("label"), i == side) { side = i } }
            }
            if (naming) {   // in the sheet, not a dialog over it
                var t by remember { mutableStateOf("") }
                OutlinedTextField(t, { t = it }, label = { Text("New study: question or title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Pill("Start it and add", Modifier.fillMaxWidth()) {
                    if (t.isNotBlank()) {
                        val ns = JSONObject().put("id", newId()).put("title", t.trim()).put("overview", "").put("created", System.currentTimeMillis()).put("updated", System.currentTimeMillis())
                            .put("sides", JSONArray().put(JSONObject().put("label", "For").put("items", JSONArray().put(JSONObject(item.toString()).put("id", newId())))).put(JSONObject().put("label", "Against").put("items", JSONArray())))
                        s.put("list", JSONArray(listOf(ns) + StudyStore.list(s))); StudyStore.save(c, s); naming = false; done = t.trim()
                    }
                }
            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("+ New study", Modifier.weight(1f)) { naming = true }
                if (st != null) Pill("Add", Modifier.weight(1f)) {
                    StudyStore.arr(st.optJSONArray("sides")).getOrNull(side)?.optJSONArray("items")?.put(JSONObject(item.toString()).put("id", newId()))
                    st.put("updated", System.currentTimeMillis()); StudyStore.save(c, s); done = st.optString("title")
                }
            }
        }
    }
}
