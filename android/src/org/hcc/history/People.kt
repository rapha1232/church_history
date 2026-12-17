package org.hcc.history

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    private var all: JSONObject? = null; private var lang = ""
    /** Everyone, with name, dates and summary in the reader's language where the page has them (l10n "pe"). */
    @Synchronized fun all(c: Context): JSONObject = all?.takeIf { lang == L10n.lang(c) } ?: (try { JSONObject(Widgets.asset(c, "native/PEOPLE.json")) } catch (_: Exception) { JSONObject() }).also { a ->
        lang = L10n.lang(c); all = a
        for (k in a.keys()) L10n.row(c, "pe", k)?.let { r -> a.getJSONObject(k).put("name", r.optString(0)).put("d", r.optString(1)).put("sum", r.optString(2)) }
    }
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
    // Figma 14: the portrait in a gold ring, name and dates centred, then the life, the episodes and the connections
    ModalBottomSheet(onDismissRequest = close, containerColor = p.surfaceContainer) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(128.dp).clip(CircleShape).border(3.dp, p.primary, CircleShape).padding(5.dp).clip(CircleShape).background(p.surfaceContainerHigh)) {
                    assetImage("img/${who.optString("img")}.webp", 2)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
                }
                Text(who.optString("name"), style = MaterialTheme.typography.headlineLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                Text(who.optString("d"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                who.optString("trad").takeIf { it.isNotEmpty() }?.let { t -> Text(tr(t), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), modifier = Modifier.padding(top = 6.dp).border(1.dp, p.outline, RoundedCornerShape(999.dp)).padding(horizontal = 14.dp, vertical = 7.dp)) }
            }
            if (who.optString("sum").isNotEmpty()) Text(who.optString("sum"), style = MaterialTheme.typography.bodyLarge)
            // the works, and the days the calendar keeps for them
            who.optJSONArray("wk")?.let { w -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Eyebrow(tr("Works"), color = p.onSurfaceVariant)
                for (i in 0 until w.length()) Text("· " + w.getString(i), style = MaterialTheme.typography.bodyMedium)
            } }
            who.optJSONArray("fd")?.let { f -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Eyebrow(tr("Feast days"), color = p.onSurfaceVariant)
                val fmt = java.text.SimpleDateFormat("d MMMM", java.util.Locale.forLanguageTag(L10n.lang(c)))
                for (i in 0 until f.length()) { val r = f.getJSONArray(i)
                    val date = java.util.Calendar.getInstance().apply { set(2001, r.getInt(0) - 1, r.getInt(1)) }
                    val oldCal = if ('B' in r.getString(2)) " · " + tr("Old calendar") + " " + fmt.format(java.util.Calendar.getInstance().apply { set(2001, r.getInt(0) - 1, r.getInt(1)); add(java.util.Calendar.DAY_OF_MONTH, 13) }.time) else ""
                    Text(fmt.format(date.time) + " · " + Saints.trads(c, r.getString(2)) + oldCal, style = MaterialTheme.typography.bodyMedium)
                }
            } }
            if (eps.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Eyebrow(if (eps.size > 1) "APPEARS IN ${eps.size} EPISODES" else "APPEARS IN 1 EPISODE", color = p.onSurfaceVariant)
                eps.forEach { e -> ListRow(Titles.of(c, e), Series.episode(c, e)?.label ?: "", Icons.book, Series.episode(c, e)?.img) { close(); open(e) } }
            }
            rel.forEach { (label, ks) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Eyebrow(label, color = p.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ks.forEach { k -> val o = People.get(c, k)!!
                            Column(Modifier.width(76.dp).clickable(role = Role.Button) { show(k) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(60.dp).clip(CircleShape).background(p.surfaceContainerHigh)) {
                                    assetImage("img/${o.optString("img")}.webp", 8)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
                                }
                                Text(o.optString("name"), style = caption, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            }
            Btn("All people →", "secondary", modifier = Modifier.fillMaxWidth()) { close(); open("ref-people") }
        }
    }
}

/** The people directory: everyone in the edition, oldest first, by tradition or by name. */
@Composable
fun PeopleScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val all = remember { People.all(c).let { o -> o.keys().asSequence().map { it to o.getJSONObject(it) }.sortedBy { it.second.optInt("b", 9999) }.toList() } }
    var shown by rememberSaveable { mutableStateOf<String?>(null) }
    ToolList("People", "Find a person", "No one by that name in this edition.", all, { it.first },
        { it.second.optString("name") + " " + it.second.optString("d") }, { it.second.optString("trad") }, close) { (id, o) ->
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
    shown?.let { PersonSheet(it, { k -> shown = k }, { shown = null }, open) }
}
