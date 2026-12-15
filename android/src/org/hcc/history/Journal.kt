package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

/** Intentions and journal, shared with the page (js/journal.js): hcc.journal {int: [{id, t, at, ans}], ent: [{id, at, t, ln: {h, l}}]}. */
private object JournalStore {
    fun load(c: android.content.Context): JSONObject = (Reader.obj(c, "hcc.journal") ?: JSONObject()).apply {
        if (optJSONArray("int") == null) put("int", JSONArray()); if (optJSONArray("ent") == null) put("ent", JSONArray())
    }
    fun list(j: JSONObject, k: String) = j.getJSONArray(k).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
    fun edit(c: android.content.Context, k: String, f: (MutableList<JSONObject>) -> Unit) {
        val j = load(c); val l = list(j, k).toMutableList(); f(l); j.put(k, JSONArray(l)); Reader.put(c, "hcc.journal", j.toString())
    }
    fun uid() = System.currentTimeMillis().toString(36) + (0..4).map { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")
}

private fun date(t: Long) = DateFormat.getDateInstance(DateFormat.LONG).format(Date(t))

/** Intentions to pray for (marked answered with the date) and dated journal entries. Kept on this device and in backups. */
@Composable
fun JournalScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    val j = remember(rev) { JournalStore.load(c) }
    val ints = JournalStore.list(j, "int")
    val ents = JournalStore.list(j, "ent").sortedByDescending { it.optLong("at") }
    var newInt by rememberSaveable { mutableStateOf("") }
    var newEnt by rememberSaveable { mutableStateOf("") }
    var showDone by remember { mutableStateOf(false) }
    fun edit(k: String, f: (MutableList<JSONObject>) -> Unit) { JournalStore.edit(c, k, f); rev++ }
    @Composable fun Act(label: String, f: () -> Unit) = Text(label, style = MaterialTheme.typography.labelLarge, color = p.primary,
        modifier = Modifier.clickable(role = Role.Button, onClick = f).padding(vertical = 6.dp))

    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BackLink(close = close)
            Text(Titles.of(c, "ref-journal"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
            Text("Intentions", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(newInt, { newInt = it }, Modifier.weight(1f), label = { Text("Someone to pray for") }, singleLine = true)
                Pill("Add") {
                    val t = newInt.trim(); if (t.isNotEmpty()) { edit("int") { it += JSONObject().put("id", JournalStore.uid()).put("t", t).put("at", System.currentTimeMillis()).put("ans", JSONObject.NULL) }; newInt = "" }
                }
            }
        }
        val open0 = ints.filter { it.isNull("ans") || it.optLong("ans") == 0L }
        val done = ints - open0.toSet()
        if (open0.isEmpty()) item { Text("Nothing here yet. The people and needs you add stay on this device.", color = p.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
        items(open0, key = { "i" + it.optString("id") }) { x ->
            Column {
                Text(x.optString("t"), style = MaterialTheme.typography.bodyLarge)
                Text("Since " + date(x.optLong("at")), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Act("Answered") { edit("int") { l -> l.find { it.optString("id") == x.optString("id") }?.put("ans", System.currentTimeMillis()) } }
                    Act("Remove") { edit("int") { l -> l.removeAll { it.optString("id") == x.optString("id") } } }
                }
            }
        }
        if (done.isNotEmpty()) item { Act((if (showDone) "▾ " else "▸ ") + "Answered (${done.size})") { showDone = !showDone } }
        if (showDone) items(done, key = { "a" + it.optString("id") }) { x ->
            Column {
                Text(x.optString("t"), style = MaterialTheme.typography.bodyLarge)
                Text(date(x.optLong("at")) + " – answered " + date(x.optLong("ans")), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                Act("Not yet answered") { edit("int") { l -> l.find { it.optString("id") == x.optString("id") }?.put("ans", JSONObject.NULL) } }
            }
        }
        item {
            Text("Journal", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
            OutlinedTextField(newEnt, { newEnt = it }, Modifier.fillMaxWidth(), label = { Text("New entry") }, minLines = 3)
            Pill("Save entry", Modifier.padding(top = 8.dp)) {
                val t = newEnt.trim(); if (t.isNotEmpty()) { edit("ent") { it += JSONObject().put("id", JournalStore.uid()).put("at", System.currentTimeMillis()).put("t", t).put("ln", JSONObject.NULL) }; newEnt = "" }
            }
        }
        items(ents, key = { "e" + it.optString("id") }) { x ->
            Column(Modifier.padding(top = 8.dp)) {
                Text(date(x.optLong("at")), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(x.optString("t"), style = MaterialTheme.typography.bodyLarge)
                x.optJSONObject("ln")?.let { ln -> Act("On " + ln.optString("l") + " →") { open(ln.optString("h").removePrefix("#")) } }
                Act("Delete") { edit("ent") { l -> l.removeAll { it.optString("id") == x.optString("id") } } }
            }
        }
        item { Text("Kept on this device only and in your own backups. Nothing is sent anywhere.", style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp)) }
    }
}
