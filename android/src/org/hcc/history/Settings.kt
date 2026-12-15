package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** The traditions the reader can choose (native/TRADS.json, from js/look.js): id, name, blurb, Bible edition, readings. */
private fun trads(c: android.content.Context) = try { JSONArray(Widgets.asset(c, "native/TRADS.json")) } catch (_: Exception) { JSONArray() }
    .let { a -> (0 until a.length()).map { a.getJSONArray(it) } }

/** Choosing a tradition sets the Bible edition, the readings and the calendar, as the page's setTrad. */
private fun setTrad(c: android.content.Context, t: JSONArray) {
    Reader.put(c, "hcc.trad", JSONObject.quote(t.getString(0)))
    val bs = Reader.obj(c, "hcc.bible") ?: JSONObject()
    bs.put("ed", t.getString(3)); if (t.optString(4).isNotEmpty()) bs.put("lt", t.getString(4)); Reader.put(c, "hcc.bible", bs.toString())
    Reader.obj(c, "hcc.cal")?.let { cal ->
        cal.put("t", mapOf("catholic" to "R", "orthodox" to "B", "anglican" to "A", "maronite" to "M", "coptic" to "C", "ethiopian" to "T", "armenian" to "H")[t.getString(0)] ?: "")
        Reader.put(c, "hcc.cal", cal.toString())
    }
    BiblePlace.get(c).let { (_, b, ch) -> BiblePlace.put(c, t.getString(3), b, ch) }
}

/** Settings drawn natively, in sections that each sit on their own card: how it looks, what you read, offline, your data, the app. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val trs = remember { trads(c) }
    val packs = remember { Packs(c) }
    var trad by remember { mutableStateOf(Reader.str(c, "hcc.trad")) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            BackLink(close = close, modifier = Modifier.padding(start = 4.dp))
            Text(tr("Settings"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp))
        }
        item {
            Section("Look") {
                Field("Theme") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("auto" to "Auto", "light" to "Light", "sepia" to "Sepia", "night" to "Night").forEach { (k, l) -> Chip(l, Look.theme == k) { Look.set(c, theme = k) } }
                    }
                }
                Field("Accent") {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        val night = p.background == Hcc.Night.paper
                        Look.ACCENTS.forEach { (k, v) ->
                            val ring by androidx.compose.animation.core.animateDpAsState(if (Look.accent == k) 3.dp else 0.dp, label = "ring")
                            Box(Modifier.size(40.dp).semantics { contentDescription = k }.tap(Role.Button, CircleShape) { Look.set(c, accent = k) }
                                .background(Color(if (night) v.second else v.first)).border(ring, p.onSurface, CircleShape))
                        }
                    }
                }
                Field("Text size", last = true) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Look.SIZES.zip(listOf("Small", "Normal", "Large", "Larger")).forEach { (k, l) -> Chip(l, Look.scale == k) { Look.set(c, scale = k) } }
                    }
                }
            }
        }
        item {
            Section("Reading") {
                Field("Your tradition", "Sets the Bible edition, the daily readings and the calendar. Change any time.") {
                    trs.forEach { t ->
                        val on = trad == t.getString(0)
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.RadioButton) { setTrad(c, t); trad = t.getString(0) }.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            androidx.compose.material3.RadioButton(on, null, Modifier.size(24.dp), colors = androidx.compose.material3.RadioButtonDefaults.colors(selectedColor = p.primary))
                            Column(Modifier.weight(1f)) {
                                Text(tr(t.getString(1)), style = MaterialTheme.typography.bodyLarge, color = if (on) p.primary else p.onSurface)
                                Text(tr(t.getString(2)), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                            }
                        }
                    }
                }
                Field("Default Bible", "Used for verses quoted in Studies, Bible references, the verse of the day and links that open the Bible.") {
                    var def by remember { mutableStateOf(Reader.str(c, "hcc.bible.def")) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("The one I am reading", def.isEmpty()) { def = ""; Reader.put(c, "hcc.bible.def", JSONObject.quote("")) }
                        remember { Bible.editions(c) }.forEach { e -> Chip(e.short, def == e.id) { def = e.id; Reader.put(c, "hcc.bible.def", JSONObject.quote(e.id)) } }
                    }
                }
                Field("Language", last = true) { LangRow() }
            }
        }
        item {
            Section("Offline study packs") {
                Text(tr("Kept out of the app to make it smaller. Each part downloads the first time you open it; download a whole pack to use it offline."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                PACKS.filterKeys { it in packs.index }.toList().forEach { (k, l) -> PackRow(packs, k, tr(l.first), tr(l.second)) }
            }
        }
        item {
            Section("Your data") {
                Field("Your reading and notes") { BackupRow() }
                Field("Bible editions from a file", last = true) { EditionsRow() }
            }
        }
        item {
            Section("App") {
                if (Updater.selfManaged(c)) Field("Updates") { UpdateRow() }
                Field("Widgets") { Pill("Customize widgets →", Modifier.fillMaxWidth()) { c.startActivity(android.content.Intent(c, WidgetConfig::class.java)) } }
                Field("About", last = true) {
                    Pill("Editorial charter and privacy →", Modifier.fillMaxWidth()) { open("ref-charter") }
                    Text(tr("Version ") + BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
    }
}

/** A settings section: its name above a card that holds its fields. */
@Composable
private fun Section(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val p = MaterialTheme.colorScheme
    Column {
        Text(tr(title).uppercase(), style = MaterialTheme.typography.labelMedium, color = p.primary, modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 8.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surfaceContainer).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}

/** One field of a section: a label, an optional line on what it does, the controls, and a hairline before the next. */
@Composable
private fun Field(title: String, note: String = "", last: Boolean = false, content: @Composable () -> Unit) {
    val p = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr(title), style = MaterialTheme.typography.titleLarge)
        if (note.isNotEmpty()) Text(tr(note), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        content()
    }
    if (!last) androidx.compose.material3.HorizontalDivider(Modifier.padding(top = 6.dp), color = p.outline.copy(alpha = .18f))
}

private val PACKS = linkedMapOf("study" to ("Greek and Hebrew word study" to "Word by word, lexicons and concordance"), "greek" to ("Greek Bible" to "Septuagint and New Testament in Greek"),
    "latin" to ("Latin Vulgate" to "Clementine edition, 1592"), "arabic" to ("Arabic Bible" to "Smith–Van Dyck, 1865"), "spanish" to ("Spanish Bible" to "Reina-Valera, 1909"),
    "french" to ("French Bible" to "Louis Segond, 1910"), "portuguese" to ("Portuguese Bible" to "Bíblia Portuguesa Mundial"))

/** One study pack: its size, how much is here, Download (with progress) and Remove. */
@Composable
private fun PackRow(packs: Packs, k: String, name: String, sub: String) {
    val p = MaterialTheme.colorScheme
    val files = packs.index[k].orEmpty()
    var have by remember { mutableStateOf(files.count { packs.have(it.first) }) }
    var busy by remember { mutableStateOf(-1f) }
    var failed by remember { mutableStateOf(0) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val mb = Math.round(files.sumOf { it.second } / 1e5) / 10.0
    // name and state on the left, the action on the right; the progress bar under them while it downloads
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                Text("$sub · $mb MB · " + tr(when { have >= files.size -> "Downloaded"; have > 0 -> "$have of ${files.size} files"; else -> "Not downloaded" }) +
                    if (failed > 0) " · $failed could not download; try again when online" else "", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
            if (busy < 0f) {
                if (have < files.size) Pill("Download") {
                    busy = 0f; failed = 0
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        packs.downloadAll(k) { d, t, f -> busy = if (t > 0) d.toFloat() / t else 1f; failed = f }
                        have = files.count { packs.have(it.first) }; busy = -1f
                    }
                } else Pill("Remove") { packs.remove(k); have = 0 }
            }
        }
        if (busy >= 0f) androidx.compose.material3.LinearProgressIndicator(progress = { busy }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)))
    }
}

/** Save the reader's data to a file and restore it, as the page's settings; Android's backup keeps a copy as well. */
@Composable
private fun BackupRow() {
    val c = LocalContext.current; val p = MaterialTheme.colorScheme
    var msg by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<JSONObject?>(null) }
    val save = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) msg = try { c.contentResolver.openOutputStream(uri)!!.use { it.write(Backup.snapshot(c).toByteArray()) }; "Saved." } catch (_: Exception) { "The file could not be saved." }
    }
    val load = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { val d = try { c.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) } } catch (_: Exception) { "" }.let(Backup::read)
            if (d == null) msg = "This file is not a Church History backup." else pending = d }
    }
    Text(tr("Bookmarks, notes, highlights, reading plans, chapters read and settings. Save them to a file to move them to another phone; your phone’s backup keeps a copy too."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        Pill("Save to a file", Modifier.weight(1f)) { save.launch("church-history-backup-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".json") }
        Pill("Restore from a file", Modifier.weight(1f)) { load.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
    }
    if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodyMedium, color = p.primary, modifier = Modifier.padding(top = 6.dp))
    pending?.let { d ->
        androidx.compose.material3.AlertDialog(onDismissRequest = { pending = null }, title = { Text(tr("Replace what is on this device?")) },
            text = { Text("Your notes, bookmarks, progress and settings on this device are replaced by the file’s (${d.length()} items).") },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { Backup.restore(c, d); pending = null; msg = "Restored your reading progress." }) { Text(tr("Replace")) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { pending = null }) { Text(tr("Keep mine")) } }, containerColor = p.surface)
    }
}

/** Updates for the APK from GitHub (not the Play build): check, download with progress, install; as the page's settings. */
@Composable
internal fun UpdateRow() {
    val c = LocalContext.current; val a = c as android.app.Activity; val p = MaterialTheme.colorScheme
    val o = Updater.state.value.let { try { JSONObject(it) } catch (_: Exception) { JSONObject() } }
    val msg = when (o.optString("state")) {
        "available" -> tr("A new version is ready: ") + o.optString("name")
        "progress" -> tr("Downloading…") + (o.optLong("len").takeIf { it > 0 }?.let { " " + (o.optLong("got") * 100 / it) + "%" } ?: "")
        "installing" -> tr("Installing…")
        "allow" -> tr("Allow this app to install updates, then tap Install again.")
        "latest" -> tr("You have the latest version.")
        "offline" -> tr("Could not reach the update server. Try again later.")
        "key" -> tr("This update is signed differently. Uninstall the app, then install the new version from GitHub.")
        "failed" -> tr("The update failed. Try again later.")
        else -> ""
    }
    if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        when (o.optString("state")) {
            "available", "failed" -> Pill("Install", Modifier.weight(1f)) { Updater.start(a) }
            "allow" -> { Pill("Allow", Modifier.weight(1f)) { Updater.allow(a) }; Pill("Install", Modifier.weight(1f)) { Updater.start(a) } }
            "progress", "installing" -> {}
            else -> Pill("Check for updates", Modifier.weight(1f)) { Updater.checkNow(a) }
        }
    }
}

/** Add a Bible from a JSON file (the page's three formats), list the added ones with Remove. */
@Composable
private fun EditionsRow() {
    val c = LocalContext.current; val p = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }; var short by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }; var eds by remember { mutableStateOf(UserEds.list(c)) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { msg = "Reading the file…"; scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            msg = try { val b = UserEds.parse(c, org.json.JSONTokener(c.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }).nextValue())
                if (b.isEmpty()) "No books were recognised in this file." else { UserEds.add(c, name.trim().ifEmpty { "My Bible" }, short.trim().ifEmpty { "MINE" }, b); eds = UserEds.list(c); name = ""; short = ""
                    "Added: ${b.size} books · ${b.values.sumOf { a -> (0 until a.length()).sumOf { a.getJSONArray(it).getJSONArray(1).length() } }} verses." }
            } catch (_: Exception) { "This file could not be read as a Bible." } } }
    }
    Text(tr("Add a Bible you have as a JSON file. It stays on this phone and shows with the other editions."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        androidx.compose.material3.OutlinedTextField(name, { name = it }, Modifier.weight(2f), label = { Text(tr("Name")) }, singleLine = true)
        androidx.compose.material3.OutlinedTextField(short, { short = it.take(8) }, Modifier.weight(1f), label = { Text(tr("Short")) }, singleLine = true)
    }
    Pill("Choose a file", Modifier.fillMaxWidth().padding(top = 8.dp)) { pick.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
    if (msg.isNotEmpty()) Text(msg, style = MaterialTheme.typography.bodyMedium, color = p.primary, modifier = Modifier.padding(top = 6.dp))
    eds.forEach { e -> Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("${e.name} (${e.short}) · ${e.books.size} books", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Pill("Remove") { UserEds.remove(c, e.id); eds = UserEds.list(c) }
    } }
}

/** The reader's language, shared with the page (hcc.lang) and Android's per-app language. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LangRow() {
    val c = LocalContext.current
    var l by remember { mutableStateOf(Reader.str(c, "hcc.lang").ifEmpty { Lang.get(c) }.ifEmpty { "en" }) }
    Text(tr("The menus, the episodes and most pages change, translated with AI help. The Bible opens in a public-domain Bible in your language unless you pick another edition; footnotes and some data stay in English."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        listOf("en" to "English", "es" to "Español", "pt" to "Português", "fr" to "Français", "ar" to "العربية").forEach { (k, n) ->
            Chip(n, l == k) { l = k; Reader.put(c, "hcc.lang", JSONObject.quote(k)); Lang.set(c, if (k == "en") "" else k)
                if (Reader.str(c, "hcc.bible.def").isEmpty()) { val (_, b, ch) = BiblePlace.get(c); val e = LANGED[k] ?: Widgets.defEd(c)   // the Bible follows, as the page's followLang
                    if (Bible.editions(c).any { x -> x.id == e && x.books.any { it.code == b } }) BiblePlace.put(c, e, b, ch) }
                (c as? android.app.Activity)?.recreate() }   // every screen redrawn in the new language
        }
    }
}

private val LANGED = mapOf("es" to "rv1909", "fr" to "lsg1910", "pt" to "bpm", "ar" to "arb")
