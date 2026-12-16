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
 * Read and edited natively: every kind of evidence the page's editor adds (AddEvidence), moved, commented and removed.
 */
internal object StudyStore {
    fun load(c: android.content.Context): JSONObject = (Reader.obj(c, "hcc.studies") ?: JSONObject()).apply {
        put("v", 1); if (optJSONArray("list") == null) put("list", JSONArray()); if (optJSONArray("folders") == null) put("folders", JSONArray())
    }
    fun list(s: JSONObject) = s.getJSONArray("list").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
    fun save(c: android.content.Context, s: JSONObject) = Reader.put(c, "hcc.studies", s.toString())
    fun arr(a: JSONArray?) = a?.let { (0 until it.length()).mapNotNull(it::optJSONObject) } ?: emptyList()

    /** Studies in a file: a .study.json ({app, kind: "study", study} or a bare study), or a .zip of them, each then put in a folder named after the zip (js/navigation-studies.js readStudyFile). */
    fun fromFile(b: ByteArray, name: String): List<Pair<JSONObject, String?>> {
        fun one(t: String) = try { JSONObject(t).let { o -> (o.optJSONObject("study") ?: o).takeIf { it.optString("title").isNotBlank() && (it.optJSONArray("sides")?.length() ?: 0) > 0 } } } catch (_: Exception) { null }
        if (b.size < 4 || b[0] != 'P'.code.toByte() || b[1] != 'K'.code.toByte()) return listOfNotNull(one(String(b, Charsets.UTF_8))?.let { it to null })
        val folder = name.substringAfterLast('/').replace(Regex("\\.zip$", RegexOption.IGNORE_CASE), "").ifBlank { "Imported studies" }
        val out = mutableListOf<Pair<JSONObject, String?>>(); var total = 0L
        try { java.util.zip.ZipInputStream(b.inputStream()).use { z ->
            while (true) { val e = z.nextEntry ?: break
                if (e.isDirectory || !e.name.endsWith(".json", true) || Regex("(^|/)(__MACOSX|\\.)").containsMatchIn(e.name)) continue
                // the inflated size is counted as it is read (a zip's own sizes can lie): 5 MB a study, 20 MB in all, 200 studies
                val buf = java.io.ByteArrayOutputStream(); val chunk = ByteArray(8192)
                while (true) { val n = z.read(chunk); if (n < 0) break; buf.write(chunk, 0, n); total += n; if (buf.size() > 5_000_000 || total > 20_000_000) return out }
                one(buf.toString("UTF-8"))?.let { out += it to folder }; if (out.size >= 200) break
            } } } catch (_: Exception) { }
        return out
    }

    /** Add a study from a file or the ready-made set (js/navigation-studies.js addStudy): new item ids with the links between items kept.
     *  One with the same title in the same folder is replaced (its id kept), so opening the same file again does not make a copy. Returns its id. */
    fun add(c: android.content.Context, st0: JSONObject, folder: String?): String {
        val s = load(c); val st = JSONObject(st0.toString()); val now = System.currentTimeMillis(); val remap = HashMap<String, String>()
        val sides = arr(st.optJSONArray("sides")).onEach { if (it.optJSONArray("items") == null) it.put("items", JSONArray()) }
        sides.flatMap { arr(it.optJSONArray("items")) }.let { items ->
            items.forEach { it.optString("id").let { old -> val n = newId(); if (old.isNotEmpty()) remap[old] = n; it.put("id", n) } }
            items.forEach { it.remove("answers")?.let { a -> remap[a.toString()]?.let { n -> it.put("answers", n) } } }
        }
        st.remove("folder")
        if (!folder.isNullOrBlank()) { val fs = s.getJSONArray("folders")
            st.put("folder", arr(fs).firstOrNull { it.optString("name") == folder }?.optString("id") ?: newId().also { fs.put(JSONObject().put("id", it).put("name", folder)) }) }
        val list = list(s).toMutableList(); val at = list.indexOfFirst { it.optString("title") == st.optString("title") && it.optString("folder") == st.optString("folder") }
        if (at >= 0) { st.put("id", list[at].optString("id")).put("created", list[at].optLong("created", now)); list[at] = st }
        else { st.put("id", newId()).put("created", now); list.add(0, st) }
        st.put("updated", now); s.put("list", JSONArray(list)); save(c, s); return st.getString("id")
    }

    /** A file another app opened with this one, or one picked in Studies: how many studies it added. */
    fun importUri(c: android.content.Context, u: android.net.Uri): Int = try {
        val name = c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: u.lastPathSegment.orEmpty()
        val b = c.contentResolver.openInputStream(u)!!.use { i -> val o = java.io.ByteArrayOutputStream(); val k = ByteArray(8192)
            while (true) { val n = i.read(k); if (n < 0) break; o.write(k, 0, n); if (o.size() > 20_000_000) break }; o.toByteArray() }
        fromFile(b, name).onEach { (st, f) -> add(c, st, f) }.size
    } catch (_: Exception) { 0 }

    fun added(c: android.content.Context, n: Int) = if (n == 0) L10n.tr(c, "No study was found in this file.") else if (n == 1) L10n.tr(c, "Study added") else "$n " + L10n.tr(c, "studies added")

    /** The ready-made studies (bible/studies.js, built and checked by tools/studies.py): [{id, title, blurb, study}]. */
    fun ready(c: android.content.Context): List<JSONObject> = try { Widgets.asset(c, "bible/studies.js").let { t -> arr(JSONArray(t.substring(t.indexOf('(') + 1, t.lastIndexOf(')')))) } } catch (_: Exception) { emptyList() }

    /** Heading, subline and body of one item, as each kind's plain() on the page. */
    fun plain(c: android.content.Context, it: JSONObject): Triple<String, String, String> = when (it.optString("type")) {
        "verse" -> Triple(Mem.title(c, JSONObject().put("k", "v").put("b", it.optString("b")).put("c", it.optInt("c")).put("v", it.optInt("v")).put("v2", it.optInt("v2"))), it.optString("ed"), it.optString("text"))
        "father" -> Triple(it.optString("author").ifEmpty { "Church Father" }, listOf(it.optString("work"), it.optString("date")).filter(String::isNotEmpty).joinToString(", "), it.optString("quote"))
        "text" -> Triple(it.optString("work").ifEmpty { "Early Christian text" }, it.optString("author"), it.optString("quote"))
        "teach" -> Triple(it.optString("tradName").ifEmpty { it.optString("trad") } + ": " + it.optString("title"), it.optString("src"), it.optString("quote").let { q -> if (q.isNotEmpty()) "“$q”" else it.optString("text") })
        "ep" -> Triple(Series.episode(c, it.optString("ep"))?.title ?: Titles.of(c, it.optString("ep")), "Episode", "")
        "note" -> Triple(it.optString("title").ifEmpty { "Note" }, "", it.optString("text"))
        "link" -> Triple(it.optString("title").ifEmpty { it.optString("url") }, it.optString("url"), "")
        "doc" -> Kinds.doc(c, it.optString("doc")).let { d -> Triple(d?.optString(1) ?: it.optString("title").ifEmpty { "Document" }, d?.optString(2).orEmpty(), it.optString("quote")) }
        "council" -> Kinds.council(c, it.optString("council")).let { k -> Triple(k?.optString(1) ?: it.optString("title").ifEmpty { "Council" },
            listOfNotNull(it.optString("title").takeIf { t -> t.isNotEmpty() && k != null }, k?.let { x -> (if (x.optInt(2) == x.optInt(3)) "${x.optInt(2)}" else "${x.optInt(2)}–${x.optInt(3)}") + x.optString(4).let { pl -> if (pl.isEmpty()) "" else ", $pl" } }).joinToString(" · "),
            it.optString("quote").ifEmpty { if (it.optString("note").isEmpty()) k?.optString(5).orEmpty() else "" }) }
        else -> Triple(it.optString("title").ifEmpty { Titles.of(c, it.optString("doc").ifEmpty { it.optString("council") }) }, it.optString("type").replaceFirstChar(Char::uppercase), it.optString("quote"))
    }
    /** Slides for class mode, as js/navigation-studies.js present() builds them. */
    fun slides(c: android.content.Context, st: JSONObject): List<Slide> = buildList {
        add(Slide("Study", st.optString("title"), listOf(st.optString("overview"), st.optString("lead")).filter(String::isNotEmpty).joinToString("\n\n")))
        for (sd in arr(st.optJSONArray("sides"))) { val items = arr(sd.optJSONArray("items")); val l = sd.optString("label")
            add(Slide(l, l, "${items.size} " + if (items.size == 1) "piece of evidence" else "pieces of evidence"))
            for (it in items) plain(c, it).let { (h, sub, body) -> add(Slide(l, h, listOf(body, it.optString("note")).filter(String::isNotEmpty).joinToString("\n\n"), sub)) } }
        st.optJSONArray("qs")?.takeIf { it.length() > 0 }?.let { a -> add(Slide("Discussion", "Questions", list = (0 until a.length()).map(a::optString))) }
    }
    /** The study as Markdown (toMD) and as headed paragraphs for Word. */
    fun md(c: android.content.Context, st: JSONObject) = buildString {
        append("# ${st.optString("title")}\n\n"); if (st.optString("overview").isNotEmpty()) append(st.optString("overview") + "\n\n")
        if (st.optString("lead").isNotEmpty()) append("## For the class\n\n${st.optString("lead")}\n\n")
        st.optJSONArray("qs")?.takeIf { it.length() > 0 }?.let { a -> append("## Questions for discussion\n\n"); for (i in 0 until a.length()) append("${i + 1}. ${a.optString(i)}\n"); append("\n") }
        for (sd in arr(st.optJSONArray("sides"))) { append("## ${sd.optString("label")}\n\n")
            for (it in arr(sd.optJSONArray("items"))) plain(c, it).let { (h, sub, body) -> append("- **$h**" + (if (sub.isNotEmpty()) " ($sub)" else "") + "\n"); if (body.isNotEmpty()) append("  > $body\n"); if (it.optString("note").isNotEmpty()) append("  ${it.optString("note")}\n") }
            append("\n") }
    }
    fun body(c: android.content.Context, st: JSONObject): Pair<String, List<Pair<Int, String>>> = st.optString("overview") to buildList {
        if (st.optString("lead").isNotEmpty()) { add(2 to "For the class"); add(0 to st.optString("lead")) }
        st.optJSONArray("qs")?.takeIf { it.length() > 0 }?.let { a -> add(2 to "Questions for discussion"); for (i in 0 until a.length()) add(0 to "${i + 1}. ${a.optString(i)}") }
        for (sd in arr(st.optJSONArray("sides"))) { add(2 to sd.optString("label"))
            for (it in arr(sd.optJSONArray("items"))) plain(c, it).let { (h, sub, b) -> add(3 to h + if (sub.isNotEmpty()) " ($sub)" else ""); if (b.isNotEmpty()) add(0 to b); if (it.optString("note").isNotEmpty()) add(0 to it.optString("note")) } }
    }
    /** Where an item leads: its episode or Bible passage. */
    fun target(it: JSONObject): String = when (it.optString("type")) {
        "ep" -> it.optString("ep")
        "verse" -> "bible~web~${it.optString("b")}~${it.optInt("c")}~${it.optInt("v")}"
        "father", "text" -> it.optString("ft").let { f -> if (f.isEmpty()) "" else "ref-fathers~$f" }
        "doc" -> "ref-texts~" + it.optString("doc")
        "council" -> it.optString("council").let { k -> Kinds.council(null, k)?.optString(6)?.ifEmpty { null } ?: "ref-councils" }
        "teach" -> "ref-traditions"
        "link" -> it.optString("url").takeIf { u -> Regex("^https?://\\S+\\.\\S+").containsMatchIn(u) } ?: ""
        else -> ""
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun StudiesScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    var cur by rememberSaveable { mutableStateOf("") }
    var naming by remember { mutableStateOf(false) }
    var readyOpen by remember { mutableStateOf(false) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { val n = StudyStore.importUri(c, u); rev++
            android.widget.Toast.makeText(c, StudyStore.added(c, n), android.widget.Toast.LENGTH_SHORT).show() } }
    val s = remember(rev) { StudyStore.load(c) }
    val all = StudyStore.list(s)
    all.firstOrNull { it.optString("id") == cur }?.let { st -> Study(st, s, { cur = ""; rev++ }, open); return }
    val folders = StudyStore.arr(s.optJSONArray("folders")).associate { it.optString("id") to it.optString("name") }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("+ New study", Modifier.weight(1f)) { naming = true }
            Pill("Ready-made", Modifier.weight(1f)) { readyOpen = true }
            Pill("Import", Modifier.weight(1f)) { pick.launch(arrayOf("application/json", "application/zip", "text/plain", "application/octet-stream")) }
        }
    }
    if (readyOpen) androidx.compose.material3.ModalBottomSheet(onDismissRequest = { readyOpen = false }, containerColor = MaterialTheme.colorScheme.background) {
        val have = all.map { it.optString("title") }.toSet(); val ready = remember { StudyStore.ready(c) }
        LazyColumn(Modifier.padding(bottom = 24.dp)) {
            item { Text(tr("Each gathers the main texts cited on both sides, from the Bible, the early Christian texts and each church’s own confessions and catechisms. Every quotation is checked against its source. Adding one makes your own copy to edit."),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
            items(ready.size) { i -> val r = ready[i]; val st = r.optJSONObject("study") ?: return@items
                val n = StudyStore.arr(st.optJSONArray("sides")).sumOf { it.optJSONArray("items")?.length() ?: 0 }
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { cur = StudyStore.add(c, st, null); readyOpen = false; rev++ }.padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text(r.optString("title"), style = MaterialTheme.typography.bodyLarge)
                    Text(r.optString("blurb") + " · $n items" + (if (r.optString("title") in have) " · " + tr("you already have a copy") else ""), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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
private fun Ask(title: String, label: String, dismiss: () -> Unit, multi: Boolean = false, init: String = "", ok: (String) -> Unit) {
    var v by remember { mutableStateOf(init) }
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) },
        text = { OutlinedTextField(v, { v = it }, label = { Text(label) }, singleLine = !multi, minLines = if (multi) 3 else 1, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { if (v.isNotBlank()) ok(v.trim()) }) { Text(tr("Save")) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(tr("Cancel")) } },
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
    var presenting by remember { mutableStateOf(false) }
    if (presenting) Present(st.optString("title"), remember { StudyStore.slides(c, st) }) { presenting = false }
    var editing by remember { mutableStateOf("") }   // "title", "overview", "side<i>", "note<si>.<ii>"
    val sides = remember(rev) { StudyStore.arr(st.optJSONArray("sides")) }
    fun save() { st.put("updated", System.currentTimeMillis()); StudyStore.save(c, s); rev++ }
    if (adding >= 0) { AddEvidence(sides[adding].optString("label"), { adding = -1 }, open) { item -> sides[adding].optJSONArray("items")?.put(item.put("id", newId())); adding = -1; save() }; return }
    fun move(si: Int, ii: Int, toSide: Int, toIndex: Int) {
        val from = sides[si].getJSONArray("items"); val it = from.getJSONObject(ii); from.remove(ii)
        val to = sides[toSide].getJSONArray("items"); val l = StudyStore.arr(to).toMutableList(); l.add(toIndex.coerceIn(0, l.size), it)
        sides[toSide].put("items", JSONArray(l)); save()
    }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BackLink("Studies", close)
            Text(st.optString("title"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp).clickable(role = Role.Button, onClickLabel = "Rename") { editing = "title" })
            Text(st.optString("overview").ifEmpty { "+ Add an overview" }, style = MaterialTheme.typography.bodyLarge, color = if (st.optString("overview").isEmpty()) p.primary else p.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp).clickable(role = Role.Button, onClickLabel = "Edit the overview") { editing = "overview" })
            val counts = sides.map { it.optJSONArray("items")?.length() ?: 0 }
            Text(sides.zip(counts).joinToString(" · ") { (sd, n) -> "${sd.optString("label")}: $n" }, style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
        sides.forEachIndexed { si, sd ->
            item(key = "h$si") { Text(sd.optString("label"), style = MaterialTheme.typography.titleLarge, color = p.primary, modifier = Modifier.padding(top = 16.dp).clickable(role = Role.Button, onClickLabel = "Rename the side") { editing = "side$si" }) }
            val items = StudyStore.arr(sd.optJSONArray("items"))
            if (items.isEmpty()) item(key = "e$si") { Text(tr("No evidence yet."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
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
                            if (it.optString("type") == "father") Auth.match(it.optString("author"), it.optString("work")).takeIf { k -> k.isNotEmpty() }?.let { k -> AuthBox(k) }
                            val n = items.size; val other = if (si == 0) 1 else 0
                            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                @Composable fun A(l: String, desc: String = l, f: () -> Unit) = Text(l, style = MaterialTheme.typography.labelLarge, color = p.primary,
                                    modifier = Modifier.clickable(role = Role.Button, onClickLabel = desc, onClick = f).padding(vertical = 6.dp))
                                A(if (it.optString("type") == "note") "Edit" else if (it.optString("note").isEmpty()) "Add a comment" else "Edit comment") { editing = "note$si.$ii" }
                                if (sides.size > 1) A("Move to ${sides[other].optString("label")}") { move(si, ii, other, Int.MAX_VALUE) }
                                if (ii > 0) A("↑", "Move up") { move(si, ii, si, ii - 1) }
                                if (ii < n - 1) A("↓", "Move down") { move(si, ii, si, ii + 1) }
                                A("Remove") { sd.optJSONArray("items")?.remove(ii); save() }
                            }
                        }
                    }
                }
            }
            item(key = "a$si") { Text(tr("+ Add evidence"), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { adding = si }.padding(vertical = 6.dp)) }
        }
        item {
            // for a class (js/navigation-studies.js): notes and questions that go into Present and the files
            Text(tr("FOR A CLASS"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
            Text(st.optString("lead").ifEmpty { tr("+ Notes for the people you teach") }, style = MaterialTheme.typography.bodyMedium, color = if (st.optString("lead").isEmpty()) p.primary else p.onSurface,
                modifier = Modifier.padding(top = 6.dp).clickable(role = Role.Button) { editing = "lead" })
            val qs = st.optJSONArray("qs")?.let { a -> (0 until a.length()).map(a::optString) }.orEmpty()
            Text(if (qs.isEmpty()) tr("+ Questions for discussion") else qs.mapIndexed { i, q -> "${i + 1}. $q" }.joinToString("\n"), style = MaterialTheme.typography.bodyMedium, color = if (qs.isEmpty()) p.primary else p.onSurface,
                modifier = Modifier.padding(top = 6.dp).clickable(role = Role.Button) { editing = "qs" })
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
                Pill("Present") { presenting = true }
                Pill("Save as Word") { StudyStore.body(c, st).let { (sub, body) -> Export.share(c, Export.docx(c, st.optString("title"), sub, body), "application/vnd.openxmlformats-officedocument.wordprocessingml.document", st.optString("title")) } }
                Pill("Share as Markdown") { c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/markdown").putExtra(android.content.Intent.EXTRA_SUBJECT, st.optString("title")).putExtra(android.content.Intent.EXTRA_TEXT, StudyStore.md(c, st)), null)) }
                Pill("Delete study") { deleting = true }
            }
            Text(tr("Tap the title, the overview or a side’s name to change it. Verses and the Fathers can also be added from the Bible with “Add to study”."), style = MaterialTheme.typography.bodySmall,
                color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
    when {
        editing == "title" -> Ask("Rename the study", "Question or title", { editing = "" }, init = st.optString("title")) { st.put("title", it); editing = ""; save() }
        editing == "lead" -> Ask("For a class", "Notes for the people you teach", { editing = "" }, multi = true, init = st.optString("lead")) { st.put("lead", it); editing = ""; save() }
        editing == "qs" -> Ask("Questions for discussion", "One question a line", { editing = "" }, multi = true, init = st.optJSONArray("qs")?.let { a -> (0 until a.length()).joinToString("\n", transform = a::optString) }.orEmpty()) {
            st.put("qs", JSONArray(it.lines().map(String::trim).filter(String::isNotEmpty))); editing = ""; save() }
        editing == "overview" -> Ask("Overview", "What the study asks, and why", { editing = "" }, multi = true, init = st.optString("overview")) { st.put("overview", it); editing = ""; save() }
        editing.startsWith("side") -> editing.removePrefix("side").toInt().let { i -> Ask("Rename the side", "Name", { editing = "" }, init = sides[i].optString("label")) { sides[i].put("label", it); editing = ""; save() } }
        editing.startsWith("note") -> editing.removePrefix("note").split(".").map(String::toInt).let { (si, ii) ->
            val it = sides[si].getJSONArray("items").getJSONObject(ii); val k = if (it.optString("type") == "note") "text" else "note"
            Ask(if (k == "text") "Edit the note" else "Your comment", if (k == "text") "Note" else "Comment", { editing = "" }, multi = true, init = it.optString(k)) { v -> it.put(k, v); editing = ""; save() } }
    }
    if (deleting) AlertDialog(onDismissRequest = { deleting = false }, title = { Text("Delete “${st.optString("title")}”?") },
        text = { Text(tr("The study and all its evidence go. This cannot be undone.")) },
        confirmButton = { TextButton(onClick = {
            val a = s.getJSONArray("list"); (0 until a.length()).firstOrNull { a.getJSONObject(it).optString("id") == st.optString("id") }?.let(a::remove)
            StudyStore.save(c, s); deleting = false; close()
        }) { Text(tr("Delete study")) } },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text(tr("Keep it")) } }, containerColor = MaterialTheme.colorScheme.surface)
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
            Text(tr("Add to a study"), style = MaterialTheme.typography.titleLarge)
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
                OutlinedTextField(t, { t = it }, label = { Text(tr("New study: question or title")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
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

/** The study editor's choices, from the page (scripts/prepare_assets.py): documents, councils, and what each church teaches. */
internal object Kinds {
    private var d: JSONObject? = null
    @Synchronized fun all(c: android.content.Context?): JSONObject = d ?: (c?.let { try { JSONObject(Widgets.asset(it, "native/STUDYK.json")) } catch (_: Exception) { null } } ?: JSONObject()).also { if (c != null) d = it }
    private fun rows(c: android.content.Context?, k: String) = all(c).optJSONArray(k)?.let { a -> (0 until a.length()).map(a::getJSONArray) }.orEmpty()
    fun docs(c: android.content.Context) = rows(c, "docs")
    fun councils(c: android.content.Context) = rows(c, "councils")
    fun doc(c: android.content.Context?, id: String) = rows(c, "docs").firstOrNull { it.optString(0) == id }
    fun council(c: android.content.Context?, id: String) = rows(c, "councils").firstOrNull { it.optString(0) == id }
    fun teach(c: android.content.Context) = StudyStore.arr(all(c).optJSONArray("teach"))
}

private val KINDS = linkedMapOf("note" to "Note", "verse" to "Scripture", "doc" to "Document", "council" to "Council", "teach" to "Church teaching", "father" to "Church Father", "ep" to "Episode", "link" to "Link")

/** Add one piece of evidence of any kind, as the page's add sheet: the kind, then its fields or a choice from a list. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AddEvidence(side: String, close: () -> Unit, open: (String) -> Unit, add: (JSONObject) -> Unit) {
    val c = LocalContext.current; val p = MaterialTheme.colorScheme
    var kind by rememberSaveable { mutableStateOf("note") }
    val f = remember(kind) { androidx.compose.runtime.mutableStateMapOf<String, String>() }
    var err by remember(kind) { mutableStateOf("") }
    var q by remember(kind) { mutableStateOf("") }
    androidx.activity.compose.BackHandler(onBack = close)
    @Composable fun F(k: String, label: String, multi: Boolean = false, hint: String = "") = OutlinedTextField(f[k].orEmpty(), { f[k] = it }, label = { Text(label) },
        placeholder = if (hint.isEmpty()) null else ({ Text(hint) }), singleLine = !multi, minLines = if (multi) 3 else 1, modifier = Modifier.fillMaxWidth())
    // the choices of the list kinds: id, line, subline
    val choices: List<Triple<String, String, String>> = remember(kind) { when (kind) {
        "doc" -> Kinds.docs(c).map { Triple(it.optString(0), it.optString(1) + it.optString(2).let { d -> if (d.isEmpty()) "" else " ($d)" }, it.optString(3)) }
        "council" -> Kinds.councils(c).map { Triple(it.optString(0), it.optString(1) + " (${it.optInt(2)})", it.optString(4)) }
        "teach" -> Kinds.teach(c).flatMap { t -> val r = t.getJSONArray("rows"); (0 until r.length()).map { i -> val x = r.getJSONArray(i); Triple(t.optString("id") + "~" + x.optString(0), x.optString(1) + ": " + t.optString("title"), x.optString(2)) } }
        "ep" -> Series.seasons(c).flatMap { se -> se.episodes.map { e -> Triple(e.id, e.label + " · " + e.title, (if (se.label.isNotEmpty()) se.label + ": " else "") + se.title) } }
        else -> emptyList() } }
    fun item(): JSONObject? {
        val o = JSONObject().put("type", kind); fun v(k: String) = f[k].orEmpty().trim()
        listOf("title", "text", "quote", "author", "work", "date", "url").forEach { if (v(it).isNotEmpty()) o.put(it, v(it)) }
        err = when (kind) {
            "note" -> if (v("text").isEmpty() && v("title").isEmpty()) "Write the note first." else ""
            "verse" -> Mem.parse(c, v("ref"))?.let { r -> o.put("b", r.optString("b")).put("c", r.optInt("c")).put("v", r.optInt("v")).put("v2", r.optInt("v2", r.optInt("v"))).put("ed", "").put("text", ""); "" } ?: "Enter a Bible reference, e.g. John 21:15-17."
            "father" -> if (v("author").isEmpty() && v("quote").isEmpty()) "Add at least the author or the quotation." else ""
            "link" -> if (Regex("^https?://\\S+\\.\\S+").containsMatchIn(v("url"))) "" else "Enter a full web address starting with https://"
            "doc" -> if (v("pick").isEmpty()) "Choose a document." else { o.put("doc", v("pick")); "" }
            "council" -> if (v("pick").isEmpty()) "Choose a council." else { o.put("council", v("pick")); "" }
            "ep" -> if (v("pick").isEmpty()) "Choose an episode." else { o.put("ep", v("pick")); "" }
            "teach" -> v("pick").split("~").let { (tp, tr) -> Kinds.teach(c).firstOrNull { it.optString("id") == tp }?.let { t -> val r = t.getJSONArray("rows").let { a -> (0 until a.length()).map(a::getJSONArray) }.first { it.optString(0) == tr }
                o.put("topic", tp).put("trad", tr).put("tradName", r.optString(1)).put("title", t.optString("title")).put("text", r.optString(2)).put("quote", r.optString(3)).put("src", r.optString(4)); "" } ?: "Choose a topic and a church." }
            else -> ""
        }
        return if (err.isEmpty()) o else null
    }
    val shown = choices.filter { q.isBlank() || (it.second + " " + it.third).contains(q.trim(), ignoreCase = true) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BackLink("Study", close)
            Text("Add evidence to “$side”", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                KINDS.forEach { (k, l) -> Chip(l, k == kind) { kind = k } }
            }
        }
        item(key = "fields$kind") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (kind) {
                    "note" -> { F("title", "Title (optional)"); F("text", "Note", multi = true) }
                    "verse" -> F("ref", "Bible reference", hint = "Matthew 16:18-19")
                    "father" -> { F("author", "Author", hint = "Irenaeus of Lyons"); F("work", "Work and passage", hint = "Against Heresies 3.3.2"); F("date", "Date", hint = "c. 180"); F("quote", "Quotation", multi = true)
                        Text(tr("Or find a Father’s comment from a verse in the Bible: Original words, Fathers → Add to study."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) }
                    "link" -> { F("title", "Title", hint = "Article or book title"); F("url", "Web address", hint = "https://") }
                    else -> OutlinedTextField(q, { q = it }, label = { Text(tr("Find ") + KINDS[kind]!!.lowercase()) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (choices.isNotEmpty()) items(shown.size, key = { "c" + shown[it].first }) { i -> val (id, l, sub) = shown[i]; val on = f["pick"] == id
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { f["pick"] = id; err = "" }.padding(vertical = 6.dp)) {
                Text((if (on) "✓ " else "") + l, style = MaterialTheme.typography.bodyLarge, color = if (on) p.primary else p.onSurface)
                if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 2)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kind == "doc") F("quote", "Excerpt (optional)", multi = true)
                if (kind == "council") { F("title", "Canon or session (optional)", hint = "Canon 6"); F("quote", "Text (optional)", multi = true) }
                if (choices.isNotEmpty() || kind == "verse" || kind == "link" || kind == "father") F("note", "Your comment (optional)", multi = true)
                if (err.isNotEmpty()) Text(err, style = MaterialTheme.typography.bodyMedium, color = p.error)
                Pill("Add to “$side”", Modifier.fillMaxWidth()) { item()?.let { o -> f["note"]?.trim()?.takeIf { it.isNotEmpty() }?.let { o.put("note", it) }; add(o) } }
            }
        }
    }
}
