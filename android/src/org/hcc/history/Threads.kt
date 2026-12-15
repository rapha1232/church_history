package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Threads (js/threads.js): follow a person or a place through every episode that names them, with the paragraphs. */
private data class Thread(val id: String, val person: Boolean, val name: String, val d: String, val sum: String, val ep: List<String>)

private val STOP = setOf("of", "the", "st", "st.", "saint", "pope", "and", "de", "von", "van", "da", "la", "le", "al", "ibn", "bar")
/** The words that find a name in a paragraph: the full name, then the place after "of" or the surname, never a first name alone. */
private fun words(n0: String): List<String> {
    val n = n0.replace(Regex("\\s*\\(.*?\\)\\s*"), " ").trim()
    val parts = n.split(Regex("[\\s,]+")).filter { it.isNotEmpty() && it.lowercase() !in STOP && !it.matches(Regex("[IVX]+")) }
    return (listOf(n) + (if (" of " in n) listOf(n.substringAfterLast(" of ").trim()) else listOfNotNull(parts.lastOrNull()))).filter { it.length > 3 }.distinct()
}
/** An episode's narrative paragraphs as plain text: no notes, sources, footnote markers or evidence labels. */
private fun paras(c: Context, ep: String): List<String> {
    val out = ArrayList<String>()
    fun walk(x: Any?) {
        when (x) {
            is JSONArray -> for (i in 0 until x.length()) walk(x.opt(i))
            is JSONObject -> if (x.optString("t") !in setOf("notes", "sources", "upnext", "cast", "hero", "gallery", "image", "map")) {
                val runs = x.optJSONArray("runs")
                if (runs != null && x.optString("t") == "p") (0 until runs.length()).map(runs::getJSONObject).filter { !it.has("fn") && !it.has("ev") }
                    .joinToString("") { it.optString("text") }.replace(Regex("\\s+"), " ").trim().takeIf { it.length > 40 }?.let(out::add)
                else x.keys().forEach { k -> if (k != "runs") walk(x.opt(k)) }
            }
        }
    }
    walk(Series.page(c, ep)?.optJSONArray("blocks"))
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreadsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val order = remember { Series.seasons(c).flatMap { it.episodes }.mapIndexed { i, e -> e.id to i }.toMap() }
    val all = remember {
        val pe = People.all(c)
        val pl = try { JSONObject(Widgets.asset(c, "native/PLACES.json")).getJSONObject("places") } catch (_: Exception) { JSONObject() }
        (pe.keys().asSequence().map { id -> pe.getJSONObject(id).let { x -> Thread(id, true, x.optString("name"), x.optString("d"), x.optString("sum"), x.optJSONArray("ep")?.let { a -> (0 until a.length()).map(a::getString) } ?: emptyList()) } } +
            pl.keys().asSequence().map { id -> pl.getJSONObject(id).let { x -> Thread("pl-$id", false, x.optString("n"), "Place", x.optJSONArray("t")?.optJSONArray(0)?.optString(0) ?: "",
                x.optJSONArray("ep")?.let { a -> (0 until a.length()).map { a.getJSONArray(it).getString(0) } } ?: emptyList()) } })
            .map { it.copy(ep = it.ep.filter(order::containsKey).sortedBy(order::getValue)) }.filter { it.ep.isNotEmpty() }.sortedByDescending { it.ep.size }.toList()
    }
    var cur by rememberSaveable { mutableStateOf(toolArg) }
    val x = all.firstOrNull { it.id == cur }
    if (x == null) {
        ToolList(Titles.of(c, "ref-threads"), "Follow a person or a place", "No person or place by that name.", all, { it.id }, { it.name }, { if (it.person) "People" else "Places" }, close) { t ->
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { cur = t.id }.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text(t.name, style = MaterialTheme.typography.titleMedium)
                Text(t.d + " · " + t.ep.size + if (t.ep.size == 1) " episode" else " episodes", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        return
    }
    // connections: who and where share the most episodes with this thread (nothing inferred beyond the episode lists)
    val links = remember(cur) {
        val mine = x.ep.toSet()
        all.filter { it !== x }.map { it to it.ep.count(mine::contains) }.filter { it.second >= 2 }.sortedWith(compareByDescending<Pair<Thread, Int>> { it.second }.thenBy { it.first.ep.size })
            .let { l -> (l.filter { it.first.person }.take(8) + l.filter { !it.first.person }.take(4)).sortedByDescending { it.second } }
    }
    val w = remember(cur) { words(x.name).map { Regex("\\b" + Regex.escape(it) + "\\b", RegexOption.IGNORE_CASE) } }
    val found by produceState<Map<String, List<String>>?>(null, cur) {
        value = withContext(Dispatchers.IO) { x.ep.associateWith { ep -> paras(c, ep).let { ps -> w.firstNotNullOfOrNull { r -> ps.filter(r::containsMatchIn).take(2).takeIf { it.isNotEmpty() } } ?: emptyList() } } }
    }
    val mark = SpanStyle(fontWeight = FontWeight.SemiBold, background = p.primary.copy(alpha = 0.14f))
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BackLink("All threads", { cur = "" })
                Text((if (x.person) "Person" else "Place") + " · ${x.ep.size} episode" + (if (x.ep.size == 1) "" else "s"), style = MaterialTheme.typography.labelLarge, color = p.primary)
                Text(x.name, style = MaterialTheme.typography.displaySmall)
                if (x.person && x.d.isNotEmpty()) Text(x.d, style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                if (x.sum.isNotEmpty()) Text(x.sum, style = MaterialTheme.typography.bodyLarge)
                Pill(if (x.person) "In the people directory" else "In the gazetteer") { open(if (x.person) x.id else "ref-places~" + x.id.removePrefix("pl-")) }
                if (links.isNotEmpty()) {
                    Text(tr("Connections"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                    Text("The people and places in the most episodes with ${x.name}. Tap one to follow it.", style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        links.forEach { (t, n) -> Pill("${t.name} · $n") { cur = t.id } }
                    }
                }
                Text(tr("Through the history"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            }
        }
        items(x.ep) { id ->
            val e = Series.episode(c, id)
            Card(onClick = { open(id) }) {
                Text(e?.label ?: "", style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                Text(e?.title ?: Titles.of(c, id), style = MaterialTheme.typography.titleMedium)
                val ps = found?.get(id)
                when {
                    ps == null -> Text(tr("…"), color = p.onSurfaceVariant)
                    ps.isEmpty() -> Text(tr("Summary of the episode: ") + (e?.synopsis ?: ""), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                    else -> ps.forEach { t0 ->
                        val r = w.first { it.containsMatchIn(t0) }
                        val t = if (t0.length <= 420) t0 else r.find(t0)!!.range.first.let { i -> val s = maxOf(0, i - 150); (if (s > 0) "…" else "") + t0.substring(s, minOf(t0.length, s + 420)).let { if (s > 0) it.substringAfter(' ') else it }.substringBeforeLast(' ') + "…" }
                        Text(buildAnnotatedString {
                            var i = 0
                            r.findAll(t).forEach { m -> append(t.substring(i, m.range.first)); withStyle(mark) { append(m.value) }; i = m.range.last + 1 }
                            append(t.substring(i))
                        }, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        item { Text("", Modifier.padding(12.dp)) }
    }
}
