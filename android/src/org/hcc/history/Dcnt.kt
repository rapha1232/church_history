package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** A passage by book code in the reader's edition, or the first edition that has the book: its label, text, and address. */
internal object Passage {
    class P(val label: String, val text: String, val ed: String, val go: String)
    fun get(c: Context, code: String, ch: Int, v: Int, v2: Int = v): P? {
        val eds = Bible.editions(c); val pref = BiblePlace.get(c).first
        // the first edition that has the book and whose text is on this device (a study pack may not be)
        val cands = (eds.filter { it.id == pref } + eds.filter { it.id == "web" } + eds).distinct().filter { e -> e.books.any { it.code == code } }
        if (cands.isEmpty()) return null
        val hit = cands.firstNotNullOfOrNull { e -> val bk = e.books.first { it.code == code }; Bible.chapter(c, bk, ch)?.takeIf { it.isNotEmpty() }?.let { Triple(e, bk, it) } }
        val ed = hit?.first ?: cands[0]; val b = hit?.second ?: ed.books.first { it.code == code }
        val t = hit?.third?.filter { it.n in v..maxOf(v, v2) }?.joinToString(" ") { it.text }.orEmpty()
        return P(b.name + " $ch:$v" + (if (v2 > v) "–$v2" else ""), t, ed.short, "bible~${ed.id}~$code~$ch~$v")
    }
}

private val DC_KIND = linkedMapOf(
    "strong" to ("Strong verbal parallel" to "A rare word, or a combination of words, found together only in these passages"),
    "history" to ("Historical reference" to "The New Testament refers to something the deuterocanonical book records"),
    "event" to ("Reference to the events" to "The New Testament alludes to events told in the deuterocanonical book"),
    "partial" to ("Shared language, also found elsewhere" to "The same combination of words also occurs in other books"),
    "weak" to ("Weak parallel" to "Common words; possibly a shared idiom rather than a borrowing"))

/** The deuterocanon in the New Testament (js/deuterocanon.js): parallels with the evidence from the Greek texts (bible/dcnt.js). */
@Composable
fun DcntScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val d = remember { try { JSONObject(Bible.unwrap(Widgets.asset(c, "bible/dcnt.js"))) } catch (_: Exception) { JSONObject() } }
    val pairs = remember { d.optJSONArray("pairs")?.let { a -> (0 until a.length()).map(a::getJSONObject) } ?: emptyList() }
    fun arr(o: JSONObject, k: String) = o.optJSONArray(k)
    fun refStr(r: String) = r.split(" ").let { x -> x.getOrNull(1)?.split(":")?.let { cv -> Passage.get(c, x[0], cv[0].toInt(), cv.getOrElse(1) { "1" }.toInt())?.label } ?: r }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(tr("The deuterocanon in the New Testament"), style = MaterialTheme.typography.displaySmall)
                Text(tr("Ten places where New Testament writers echo Wisdom, Sirach, Tobit and Maccabees, each with the evidence from the Greek texts, from strong verbal parallels to weak ones."), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant)
                Text(tr("An echo shows that a writer knew a book or its language. On its own it does not settle whether he counted the book as Scripture; readers on both sides of the canon question draw different conclusions. Parallels often claimed elsewhere but with no shared wording in these Greek texts are not listed."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        DC_KIND.forEach { (k, kv) ->
            val ps = pairs.filter { it.optString("kind") == k }
            if (ps.isNotEmpty()) {
                item(key = "h$k") { Column { Text(tr(kv.first), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)); Text(tr(kv.second), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) } }
                items(ps, key = { it.optString("id") }) { pr ->
                    var greek by remember { mutableStateOf(false) }
                    val e = pr.optJSONObject("ev") ?: JSONObject()
                    val found = arr(e, "found")?.let { a -> (0 until a.length()).map(a::getString) } ?: emptyList()
                    fun side(k2: String) = arr(pr, k2)?.let { a -> Passage.get(c, a.getString(0), a.getInt(1), a.getInt(2), a.optInt(3, a.getInt(2))) }
                    val nt = side("nt"); val dc = side("dc"); val dc2 = side("dc2")
                    Card {
                        Text(pr.optString("title"), style = MaterialTheme.typography.titleMedium)
                        listOf("New Testament" to listOfNotNull(nt), "Deuterocanon" to listOfNotNull(dc, dc2)).forEach { (lab, xs) ->
                            Text(tr(lab).uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                            xs.forEach { x ->
                                Text(x.label, style = MaterialTheme.typography.titleSmall, color = p.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.tap { open(x.go) }.padding(vertical = 4.dp))
                                Text(x.text.ifEmpty { tr("Not in the editions on this device.") } + "  " + x.ed, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        val other = found.filter { r -> r.substringBefore(' ').let { it != arr(pr, "nt")?.optString(0) && it != arr(pr, "dc")?.optString(0) } }
                        val ev = e.optString("gloss") + ". " + when (e.optString("type")) {
                            "rare" -> "In the whole Greek Bible this word occurs only in " + found.joinToString(", ", transform = ::refStr) + "."
                            "combo" -> if (other.isNotEmpty()) "Together, these words also occur near " + other.joinToString(", ", transform = ::refStr) + "." else "In the whole Greek Bible these words occur together only in these two passages."
                            "history" -> "The word occurs in " + found.joinToString(", ", transform = ::refStr) + "."
                            else -> "In the Greek Bible this form occurs only in " + found.joinToString(", ", transform = ::refStr) + "."
                        }
                        Text(tr("Evidence.") + " " + ev, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                        listOf("text", "note").forEach { if (e.optString(it).isNotEmpty()) Text(e.optString(it), style = MaterialTheme.typography.bodyMedium) }
                        Text((if (greek) "− " else "+ ") + tr("Greek of both passages"), style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.tap { greek = !greek }.padding(vertical = 6.dp))
                        if (greek) pr.optJSONObject("grk")?.let { g -> listOf("nt", "dc").forEach { s -> arr(g, s)?.let { a -> (0 until a.length()).forEach { i -> a.getJSONArray(i).let { v ->
                            Text("${v.optInt(0)} ${v.optString(1)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp)) } } } } }
                    }
                }
            }
        }
        item { d.optJSONObject("meta")?.let { m -> Text(m.optString("method") + " " + m.optString("sources"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(bottom = 32.dp)) } }
    }
}
