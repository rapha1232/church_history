package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/** Side by side, as the page (js/sidebyside.js): two people, two councils or two traditions, row by row, and where they meet. */
@Composable
fun SideBySideScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val P = remember { People.all(c) }
    val cm = remember { Maps.data(c).getJSONObject("councils") }
    val CO = remember { cm.getJSONObject("list") }
    val TR = remember { cm.getJSONArray("trads").let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r -> r.getString(0) to r.getString(1) } } } }
    val REC = remember { cm.getJSONObject("rec") }
    val DEF = mapOf("p" to ("p-athanasius" to "p-arius"), "c" to ("nic1" to "chalc"), "t" to ("C" to "EO"))
    var k by rememberSaveable { mutableStateOf("p") }
    var a by rememberSaveable { mutableStateOf("p-athanasius") }
    var b by rememberSaveable { mutableStateOf("p-arius") }
    var picking by remember { mutableStateOf(0) }
    fun ids(kind: String) = when (kind) {
        "p" -> P.keys().asSequence().toList().sortedBy { P.getJSONObject(it).optString("name") }
        "c" -> CO.keys().asSequence().toList().sortedBy { CO.getJSONObject(it).optInt("s") }
        else -> TR.map { it.first }
    }
    fun name(id: String) = when (k) { "p" -> P.optJSONObject(id)?.optString("name"); "c" -> CO.optJSONObject(id)?.let { it.optString("n") + " (" + it.optInt("s") + ")" }; else -> TR.firstOrNull { it.first == id }?.second } ?: id
    fun yr(y: Int) = if (y < 0) "${-y} BC" else "$y"
    fun ep(e: String) = Series.episode(c, e)?.title ?: Titles.of(c, e)
    fun rec(v: String) = REC.optString(v, "—").ifEmpty { "—" }

    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            BackLink(close = close)
            Text(Titles.of(c, "ref-sidebyside"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 10.dp)) {
                listOf("p" to "People", "c" to "Councils", "t" to "Traditions").forEach { (x, l) -> Chip(l, k == x) { k = x; a = DEF.getValue(x).first; b = DEF.getValue(x).second } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill(name(a), Modifier.weight(1f)) { picking = 1 }
                Text(tr("⇄"), style = MaterialTheme.typography.titleLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { val t = a; a = b; b = t }.padding(8.dp))
                Pill(name(b), Modifier.weight(1f)) { picking = 2 }
            }
        }
        @Composable fun Cell(label: String, x: String, y: String, onX: (() -> Unit)? = null, onY: (() -> Unit)? = null, cx: Color? = null, cy: Color? = null) {
            Column(Modifier.fillMaxWidth().background(if (x == y && x.isNotEmpty()) p.surfaceContainer else Color.Transparent).padding(vertical = 8.dp, horizontal = 4.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(Triple(x, onX, cx), Triple(y, onY, cy)).forEach { (v, on, col) ->
                        Text(v.ifEmpty { "—" } + if (on != null) " →" else "", style = MaterialTheme.typography.bodyMedium, color = col ?: if (on != null) p.primary else p.onSurface,
                            modifier = Modifier.weight(1f).then(if (on != null) Modifier.clickable(role = Role.Button, onClick = on) else Modifier))
                    }
                }
            }
        }
        if (a == b) { item { Text(tr("Choose two different ones."), color = p.onSurfaceVariant) }; return@LazyColumn }
        when (k) {
            "p" -> { val pa = P.optJSONObject(a) ?: return@LazyColumn; val pb = P.optJSONObject(b) ?: return@LazyColumn
                fun l(o: JSONObject, key: String) = o.optJSONArray(key)?.let { x -> (0 until x.length()).map(x::getString) } ?: emptyList()
                item {
                    Cell("Who", pa.optString("name"), pb.optString("name"), { open(a) }, { open(b) })
                    Cell("Dates and role", pa.optString("d"), pb.optString("d"))
                    Cell("In short", pa.optString("sum"), pb.optString("sum"))
                    Cell("Tradition", pa.optString("trad"), pb.optString("trad"))
                    Cell("Roles", l(pa, "roles").joinToString(", "), l(pb, "roles").joinToString(", "))
                    Cell("Main episode", pa.optString("link").let { if (it.isEmpty()) "" else ep(it) }, pb.optString("link").let { if (it.isEmpty()) "" else ep(it) },
                        pa.optString("link").takeIf { it.isNotEmpty() }?.let { { open(it) } }, pb.optString("link").takeIf { it.isNotEmpty() }?.let { { open(it) } })
                    Cell("Episodes", "${l(pa, "ep").size}", "${l(pb, "ep").size}")
                    Text(tr("Where their stories meet"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                    val meet = ArrayList<String>()
                    if (pa.has("b") && pa.has("dd") && pb.has("b") && pb.has("dd")) {
                        val lo = maxOf(pa.getInt("b"), pb.getInt("b")); val hi = minOf(pa.getInt("dd"), pb.getInt("dd"))
                        meet += if (lo <= hi) "Their lives overlapped for about ${hi - lo} years (${yr(lo)}–${yr(hi)})."
                            else if (pa.getInt("dd") < pb.getInt("b")) "${pa.optString("name")} died about ${pb.getInt("b") - pa.getInt("dd")} years before ${pb.optString("name")} was born."
                            else "${pb.optString("name")} died about ${pa.getInt("b") - pb.getInt("dd")} years before ${pa.optString("name")} was born."
                    }
                    val ra = pa.optJSONObject("rel") ?: JSONObject(); val rb = pb.optJSONObject("rel") ?: JSONObject()
                    fun has(r: JSONObject, kk: String, id: String) = l(r, kk).contains(id)
                    if (has(ra, "t", b)) meet += "${pa.optString("name")} learned from ${pb.optString("name")}."
                    if (has(rb, "t", a)) meet += "${pb.optString("name")} learned from ${pa.optString("name")}."
                    if (has(ra, "s", b)) meet += "${pa.optString("name")} succeeded ${pb.optString("name")}."
                    if (has(rb, "s", a)) meet += "${pb.optString("name")} succeeded ${pa.optString("name")}."
                    if (has(ra, "o", b) || has(rb, "o", a)) meet += "They were in conflict."
                    listOf("t" to "Both learned from ", "o" to "Both opposed ").forEach { (kk, s) -> l(ra, kk).filter { it in l(rb, kk) && P.has(it) }.forEach { meet += s + P.getJSONObject(it).optString("name") + "." } }
                    meet.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    val both = l(pa, "ep").filter { it in l(pb, "ep") }
                    Text(if (both.isEmpty()) "No episode tells both their stories." else "Both appear in ${both.size} episode${if (both.size > 1) "s" else ""}:", style = MaterialTheme.typography.bodyLarge)
                    both.forEach { e -> Text(ep(e) + " →", color = p.primary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.clickable(role = Role.Button) { open(e) }.padding(vertical = 4.dp)) }
                }
            }
            "c" -> { val ca = CO.optJSONObject(a) ?: return@LazyColumn; val cb = CO.optJSONObject(b) ?: return@LazyColumn
                fun w(x: JSONObject) = if (x.optInt("s") == x.optInt("e")) "${x.optInt("s")}" else "${x.optInt("s")}–${x.optInt("e")}"
                item {
                    Cell("When", w(ca), w(cb)); Cell("Where", ca.optString("pl"), cb.optString("pl")); Cell("Called by", ca.optString("by"), cb.optString("by"))
                    Cell("Bishops present", ca.optString("b"), cb.optString("b")); Cell("Kind", ca.optString("k"), cb.optString("k")); Cell("What it decided", ca.optString("d"), cb.optString("d"))
                    TR.forEach { (t, n) -> val x = ca.optJSONObject("r")?.optString(t).orEmpty(); val y = cb.optJSONObject("r")?.optString(t).orEmpty()
                        Cell("Received by the $n", rec(x), rec(y), cx = CREC[x]?.let(::Color), cy = CREC[y]?.let(::Color)) }
                    Cell("Read", ca.optString("ep").let { if (it.isEmpty()) "" else ep(it) }, cb.optString("ep").let { if (it.isEmpty()) "" else ep(it) },
                        ca.optString("ep").takeIf { it.isNotEmpty() }?.let { { open(it) } }, cb.optString("ep").takeIf { it.isNotEmpty() }?.let { { open(it) } })
                    val gap = kotlin.math.abs(cb.optInt("s") - ca.optInt("s"))
                    val agree = TR.count { (t, _) -> ca.optJSONObject("r")?.optString(t).orEmpty() == cb.optJSONObject("r")?.optString(t).orEmpty() }
                    Text(tr("Between them"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                    Text((if (gap > 0) "$gap years apart." else "The same year.") + " The traditions receive them alike in $agree of ${TR.size} cases.", style = MaterialTheme.typography.bodyLarge)
                }
            }
            else -> { val ids = ids("c")
                fun r(id: String, t: String) = CO.getJSONObject(id).optJSONObject("r")?.optString(t).orEmpty()
                val diff = ids.count { r(it, a) != r(it, b) }
                fun count(t: String) = ids.count { r(it, t) in setOf("E", "A") }
                item { Text("Of the ${ids.size} councils in this edition, ${count(a)} are received as ecumenical or accepted in the ${name(a)} tradition and ${count(b)} in the ${name(b)}. The two differ on $diff.", style = MaterialTheme.typography.bodyLarge) }
                items(ids) { id -> val x = CO.getJSONObject(id)
                    Cell(x.optString("n") + " · " + x.optInt("s"), rec(r(id, a)), rec(r(id, b)), cx = CREC[r(id, a)]?.let(::Color), cy = CREC[r(id, b)]?.let(::Color))
                }
            }
        }
    }
    if (picking > 0) {
        var q by remember { mutableStateOf("") }
        val n = Search.norm(q.trim())
        AlertDialog(onDismissRequest = { picking = 0 }, confirmButton = { TextButton(onClick = { picking = 0 }) { Text(tr("Cancel")) } }, containerColor = p.surface,
            title = { Text(if (picking == 1) "First" else "Second") },
            text = {
                Column {
                    if (k != "t") OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text(tr("Find")) }, singleLine = true)
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(ids(k).filter { n.isEmpty() || n in Search.norm(name(it)) }) { id ->
                            Text(name(id), style = MaterialTheme.typography.bodyLarge, fontWeight = if (id == a || id == b) FontWeight.Bold else null,
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { if (picking == 1) a = id else b = id; picking = 0 }.padding(vertical = 10.dp))
                        }
                    }
                }
            })
    }
}
