package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

private val ERAS = listOf(Triple(0, 199, "The first two centuries"), Triple(200, 299, "The third century"), Triple(300, 399, "The fourth century"),
    Triple(400, 499, "The fifth century"), Triple(500, 9998, "Later writers, and the medieval catena"), Triple(9999, 99999, "Undated"))
private val DC = mapOf("TOB" to "Tobit", "JDT" to "Judith", "WIS" to "Wisdom", "SIR" to "Sirach", "BAR" to "Baruch", "1MA" to "1 Maccabees", "2MA" to "2 Maccabees", "SUS" to "Susanna", "BEL" to "Bel and the Dragon")
private fun rows(a: JSONArray?) = a?.let { (0 until it.length()).map(it::getJSONArray) } ?: emptyList()

/** The Church Fathers (js/writers.js, data/FATHERS.json): every writer by century, then what they wrote on the Bible. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WritersScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val ws = remember { (try { JSONObject(Widgets.asset(c, "native/FATHERS.json")).getJSONArray("writers") } catch (_: Exception) { JSONArray() }).let { a -> (0 until a.length()).map(a::getJSONObject) } }
    val names = remember { Bible.editions(c).sortedBy { it.id == "web" }.flatMap { it.books }.associate { it.code to it.name } }   // the WEB's names win
    fun bk(b: String) = DC[b] ?: names[b] ?: b
    fun dates(w: JSONObject) = People.get(c, w.optString("p"))?.optString("d") ?: w.optJSONArray("d")?.let { d -> (if (d.optString(1) == "w") "wrote " else "") + d.optString(0) } ?: ""
    val texts = remember { try { JSONArray(Bible.unwrap(Widgets.asset(c, "bible/texts/index.js"))).let { a -> (0 until a.length()).map(a::getJSONObject).associateBy { it.optString("id") } } } catch (_: Exception) { emptyMap() } }
    var cur by rememberSaveable { mutableStateOf(toolArg) }
    val w = ws.firstOrNull { it.optString("id") == cur }
    val ch = { b: String, n: Int -> open("bible~web~$b~$n~1") }
    val era = { x: JSONObject -> ERAS.first { x.optInt("y") in it.first..it.second }.third }
    if (w == null) {
        ToolList(Titles.of(c, "ref-writers"), "Find a writer", "No writer by that name.", ws, { it.optString("id") }, { it.optString("n") }, era, close) { x ->
            val tx = x.optJSONArray("tx")?.length() ?: 0
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { cur = x.optString("id") }.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text(x.optString("n"), style = MaterialTheme.typography.titleMedium)
                Text(dates(x) + " · " + "%,d excerpts on the Bible".format(x.optInt("c")) + (if (tx > 0) " · " + (if (tx == 1) "a work to read in full" else "works to read in full") else ""),
                    style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        run {
            val person = People.get(c, w.optString("p"))
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BackLink("All writers", { cur = "" })
                    Text(person?.optString("name")?.ifEmpty { null } ?: w.optString("n"), style = MaterialTheme.typography.displaySmall)
                    Text(dates(w), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
                    person?.optString("sum")?.takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    if (person != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("Who they learned from and taught") { open(w.optString("p")) }
                        person.optString("link").takeIf { it.isNotEmpty() }?.let { l -> Pill("Read: " + (Series.episode(c, l)?.title ?: Titles.of(c, l))) { open(l) } }
                    }
                }
            }
            w.optJSONArray("tx")?.let { tx ->
                item { Text(tr("Read in full"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp)) }
                // a set of books (Augustine's Confessions) shows once, as on the page
                items((0 until tx.length()).map(tx::getString).distinctBy { t -> texts[t]?.optString("set")?.ifEmpty { null } ?: t }) { t ->
                    val m = texts[t]
                    Card(onClick = { open("ref-fathers~$t") }) {
                        Text(m?.optString("set")?.ifEmpty { null } ?: m?.optString("title") ?: t, style = MaterialTheme.typography.titleMedium)
                        m?.let { Text(it.optString("date") + " · trans. " + it.optString("tr"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
                    }
                }
            }
            val bks = rows(w.optJSONArray("bk"))
            val max = bks.maxOfOrNull { it.getInt(1) } ?: 1
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("On the Bible"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
                    Text(tr("%,d excerpts on %d %s. Choose a book or a chapter to read it.").format(w.optInt("c"), bks.size, if (bks.size == 1) "book" else "books"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                    val top = bks.sortedByDescending { it.getInt(1) }.take(12)
                    bks.filter { it in top }.forEach { r ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { ch(r.getString(0), 1) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(bk(r.getString(0)), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(110.dp))
                            Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(p.surfaceContainer)) {
                                Box(Modifier.fillMaxWidth(maxOf(0.02f, r.getInt(1).toFloat() / max)).fillMaxHeight().background(p.primary))
                            }
                            Text(tr("%,d").format(r.getInt(1)), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.width(56.dp).padding(start = 8.dp))
                        }
                    }
                    if (bks.size > 12) Text("And ${bks.size - 12} other books: " + bks.filter { it !in top }.joinToString(", ") { bk(it.getString(0)) } + ".", style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                    Text(tr("The chapters they comment on most"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows(w.optJSONArray("ch")).forEach { r -> Pill("${bk(r.getString(0))} ${r.getInt(1)} · ${r.getInt(2)}") { ch(r.getString(0), r.getInt(1)) } }
                    }
                    Text(tr("Most quoted works"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    rows(w.optJSONArray("wk")).forEach { r -> Text("${r.getString(0)}  ·  %,d".format(r.getInt(1)), style = MaterialTheme.typography.bodyMedium) }
                    Box(Modifier.height(24.dp))
                }
            }
        }
    }
}
