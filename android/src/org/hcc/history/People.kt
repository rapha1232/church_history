package org.hcc.history

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** The people directory (native/PEOPLE.json, from src/data/X.json): who someone was and how they connect. */
object People {
    private var all: JSONObject? = null
    fun all(c: Context): JSONObject = all ?: (try { JSONObject(Widgets.asset(c, "native/PEOPLE.json")) } catch (_: Exception) { JSONObject() }).also { all = it }
    fun get(c: Context, id: String): JSONObject? = all(c).optJSONObject(id)
    private fun ids(a: JSONArray?) = a?.let { (0 until it.length()).map(it::getString) } ?: emptyList()

    /** Learned from, taught, succeeded, succeeded by, in conflict with: the reverse links are worked out here, as the page does. */
    fun relations(c: Context, id: String): List<Pair<String, List<String>>> {
        val p = all(c); val r = p.optJSONObject(id)?.optJSONObject("rel") ?: JSONObject()
        val back = mapOf("t" to mutableListOf<String>(), "s" to mutableListOf(), "o" to mutableListOf())
        for (k in p.keys()) p.getJSONObject(k).optJSONObject("rel")?.let { q -> for ((x, l) in back) if (id in ids(q.optJSONArray(x))) l += k }
        val opp = ids(r.optJSONArray("o")).let { it + back["o"]!!.filter { k -> k !in it } }
        return listOf("Learned from" to ids(r.optJSONArray("t")), "Taught" to back["t"]!!, "Succeeded" to ids(r.optJSONArray("s")),
            "Succeeded by" to back["s"]!!, "In conflict with" to opp).map { (l, ks) -> l to ks.filter { p.has(it) } }.filter { it.second.isNotEmpty() }
    }
}

/** A person's card, over the page: portrait, dates, summary, episodes and relations. Tapping a relation shows that person. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonSheet(id: String, show: (String) -> Unit, close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val who = remember(id) { People.get(c, id) } ?: return close()
    val rel = remember(id) { People.relations(c, id) }
    val eps = remember(id) { who.optJSONArray("ep")?.let { a -> (0 until a.length()).map(a::getString) } ?: emptyList() }
    val link: @Composable (String, () -> Unit) -> Unit = { label, go ->
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = p.primary,
            modifier = Modifier.clickable(role = Role.Button, onClick = go).padding(vertical = 6.dp))
    }
    ModalBottomSheet(onDismissRequest = close, containerColor = p.background) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(p.surfaceContainerHigh)) {
                    assetImage("img/${who.optString("img")}.webp")?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
                }
                Column(Modifier.weight(1f)) {
                    Text(who.optString("name"), style = MaterialTheme.typography.titleLarge)
                    Text(who.optString("d"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                }
            }
            if (who.optString("sum").isNotEmpty()) Text(who.optString("sum"), style = MaterialTheme.typography.bodyLarge)
            if (eps.isNotEmpty()) Column {
                Text(if (eps.size > 1) "APPEARS IN ${eps.size} EPISODES" else "APPEARS IN 1 EPISODE", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                eps.forEach { e -> link(Titles.of(c, e)) { close(); open(e) } }
            }
            rel.forEach { (label, ks) ->
                Column {
                    Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = p.onSurfaceVariant)
                    ks.forEach { k -> link(People.get(c, k)!!.optString("name")) { show(k) } }
                }
            }
            link("All people →") { close(); open("ref-people") }
        }
    }
}

/** The people directory: everyone in the edition, oldest first, by tradition or by name. */
@Composable
fun PeopleScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val all = remember { People.all(c).let { o -> o.keys().asSequence().map { it to o.getJSONObject(it) }.sortedBy { it.second.optInt("b", 9999) }.toList() } }
    val trads = remember { all.map { it.second.optString("trad") }.filter { it.isNotEmpty() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    var q by rememberSaveable { mutableStateOf("") }
    var trad by rememberSaveable { mutableStateOf("") }
    var shown by rememberSaveable { mutableStateOf<String?>(null) }
    val n = Search.norm(q.trim())
    val list = all.filter { (_, o) -> (trad.isEmpty() || o.optString("trad") == trad) && (n.isEmpty() || n in Search.norm(o.optString("name") + " " + o.optString("d"))) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("← Back", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = p.primary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = close).padding(vertical = 8.dp))
                Text("People", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
                TextField(q, { q = it }, label = { Text("Find a person") }, singleLine = true, shape = RoundedCornerShape(16.dp),
                    colors = TextFieldDefaults.colors(focusedContainerColor = p.surfaceContainerHigh, unfocusedContainerColor = p.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth())
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip("All", trad.isEmpty()) { trad = "" } }
                items(trads) { t -> Chip(t, trad == t) { trad = if (trad == t) "" else t } }
            }
        }
        if (list.isEmpty()) item { Text("No one by that name in this edition.", style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(20.dp)) }
        items(list, key = { it.first }) { (id, o) ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { shown = id }.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(p.surfaceContainerHigh)) {
                    assetImage("img/${o.optString("img")}.webp", 8)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
                }
                Column(Modifier.weight(1f)) {
                    Text(o.optString("name"), style = MaterialTheme.typography.titleLarge)
                    Text(o.optString("d"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                }
            }
        }
    }
    shown?.let { PersonSheet(it, { k -> shown = k }, { shown = null }, open) }
}
