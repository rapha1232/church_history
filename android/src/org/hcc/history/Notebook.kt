package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** One highlight or note: from an episode (hcc.notes) or a Bible verse (hcc.bnotes), as the page's notebook lists them. */
private class Entry(val key: String, val bible: Boolean, val where: String, val sub: String, val text: String, val note: String, val colour: String, val t: Long, val open: String)

private fun entries(c: android.content.Context): List<Entry> {
    val out = ArrayList<Entry>()
    val d = Reader.data(c)
    try { JSONArray(d.optString("hcc.notes", "[]")) } catch (_: Exception) { JSONArray() }.let { a ->
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { n -> val art = n.optString("art")
            out += Entry(n.optString("id"), false, Series.episode(c, art)?.title ?: Titles.of(c, art), Series.episode(c, art)?.label ?: "",
                n.optString("text"), n.optString("note"), n.optString("c"), n.optLong("t"), art) }
    }
    try { JSONObject(d.optString("hcc.bnotes", "{}")) } catch (_: Exception) { JSONObject() }.let { b ->
        for (k in b.keys()) b.optJSONObject(k)?.let { n -> val p = k.split('.')
            if (n.optString("n").isNotEmpty() || n.optString("h").isNotEmpty())
                out += Entry(k, true, n.optString("ref").ifEmpty { p.getOrElse(0) { "" } + " " + p.getOrElse(1) { "" } + ":" + p.getOrElse(2) { "" } }, "Bible", n.optString("txt"), n.optString("n"), n.optString("h"), n.optLong("t"), "bible~" + (n.optString("ed").ifEmpty { "web" }) + "~" + k.replace('.', '~'))
        }
    }
    return out.sortedByDescending { it.t }
}

/** The notebook: every highlight and note, newest first, found by its words; a tap opens where it was made. */
@Composable
fun NotebookScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    val all = remember(rev) { entries(c) }
    ToolList("Notebook", "Find in your notes", if (all.isEmpty()) "Long-press a paragraph in any episode to highlight it or add a note." else "Nothing matches.",
        all, { it.key }, { it.where + " " + it.text + " " + it.note }, { if (it.bible) "Bible" else "Episodes" }, close) { e ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clickable(role = Role.Button) { open(e.open) }.padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(NOTE_HL[e.colour] ?: p.outlineVariant))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text((e.sub.takeIf { it.isNotEmpty() }?.let { "$it · " } ?: "") + e.where, style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                if (e.text.isNotEmpty()) Text(tr("“") + e.text + "”", style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic))
                if (e.note.isNotEmpty()) Text(e.note, style = MaterialTheme.typography.bodyMedium)
                if (!e.bible) Text(tr("Delete"), style = MaterialTheme.typography.labelLarge, color = p.primary,
                    modifier = Modifier.clickable(role = Role.Button) {
                        val a = try { JSONArray(Reader.data(c).optString("hcc.notes", "[]")) } catch (_: Exception) { JSONArray() }
                        Reader.put(c, "hcc.notes", JSONArray((0 until a.length()).map { a.get(it) }.filter { (it as? JSONObject)?.optString("id") != e.key }).toString()); rev++
                    }.padding(vertical = 4.dp))
            }
        }
    }
}
