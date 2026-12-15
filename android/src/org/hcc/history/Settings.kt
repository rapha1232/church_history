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

/** Settings drawn natively: theme, accent, text size and tradition. Language, backup, editions, packs and updates open in the page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val tr = remember { trads(c) }
    var trad by remember { mutableStateOf(Reader.str(c, "hcc.trad")) }
    @Composable fun H(t: String) = Text(t, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
        item {
            BackLink(close = close)
            Text("Settings", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
            H("Theme")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to "Auto", "light" to "Light", "sepia" to "Sepia", "night" to "Night").forEach { (k, l) -> Chip(l, Look.theme == k) { Look.set(c, theme = k) } }
            }
            H("Accent")
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val night = p.background == Hcc.Night.paper
                Look.ACCENTS.forEach { (k, v) ->
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color(if (night) v.second else v.first))
                        .then(if (Look.accent == k) Modifier.border(3.dp, p.onSurface, CircleShape) else Modifier)
                        .semantics { contentDescription = k }.clickable(role = Role.Button) { Look.set(c, accent = k) })
                }
            }
            H("Text size")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Look.SIZES.zip(listOf("Small", "Normal", "Large", "Larger")).forEach { (k, l) -> Chip(l, Look.scale == k) { Look.set(c, scale = k) } }
            }
            H("Your tradition")
            Text("Sets the Bible edition, the daily readings and the calendar. Change any time.", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        }
        items(tr) { t ->
            val on = trad == t.getString(0)
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { setTrad(c, t); trad = t.getString(0) }.padding(vertical = 10.dp)) {
                Text((if (on) "✓ " else "") + t.getString(1), style = MaterialTheme.typography.bodyLarge, color = if (on) p.primary else p.onSurface)
                Text(t.getString(2), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        item {
            H("More")
            Pill("Language, backup, Bible editions, offline packs and updates →", Modifier.fillMaxWidth()) { open("page:ref-settings") }
        }
    }
}
