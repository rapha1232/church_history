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
internal class Entry(val key: String, val bible: Boolean, val where: String, val sub: String, val text: String, val note: String, val colour: String, val t: Long, val open: String,
    val mark: Boolean = false, val tags: List<String> = emptyList(), val ed: String = "")

internal fun entries(c: android.content.Context): List<Entry> {
    val out = ArrayList<Entry>()
    val d = Reader.data(c)
    try { JSONArray(d.optString("hcc.notes", "[]")) } catch (_: Exception) { JSONArray() }.let { a ->
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { n -> val art = n.optString("art")
            out += Entry(n.optString("id"), false, Series.episode(c, art)?.title ?: Titles.of(c, art), Series.episode(c, art)?.label ?: "",
                n.optString("text"), n.optString("note"), n.optString("c"), n.optLong("t"), art) }
    }
    try { JSONObject(d.optString("hcc.bnotes", "{}")) } catch (_: Exception) { JSONObject() }.let { b ->
        for (k in b.keys()) b.optJSONObject(k)?.let { n -> val p = k.split('.')
            val g = n.optJSONArray("g")?.let { a -> (0 until a.length()).map(a::getString) } ?: emptyList()
            if (n.optString("n").isNotEmpty() || n.optString("h").isNotEmpty() || n.optBoolean("k") || g.isNotEmpty())
                out += Entry(k, true, n.optString("ref").ifEmpty { p.getOrElse(0) { "" } + " " + p.getOrElse(1) { "" } + ":" + p.getOrElse(2) { "" } }, "Bible", n.optString("txt"), n.optString("n"), n.optString("h"), n.optLong("t"),
                    StudyX.go(c, p.getOrElse(0) { "JOH" }, p.getOrElse(1) { "1" }.toIntOrNull() ?: 1, p.getOrElse(2) { "1" }.toIntOrNull() ?: 1), n.optBoolean("k"), g, n.optString("ed"))
        }
    }
    return out.sortedByDescending { it.t }
}

private val HCN = mapOf("y" to "yellow", "g" to "green", "b" to "blue", "p" to "pink")
private fun toMD(list: List<Entry>): String = buildString {
    append("# My highlights and notes\n\n_${list.size} item${if (list.size == 1) "" else "s"}, saved ${java.time.LocalDate.now()} from History of the Christian Church_\n\n")
    list.forEach { e -> append("## ${e.where}${if (e.ed.isNotEmpty()) " (${e.ed.uppercase()})" else if (e.sub.isNotEmpty() && !e.bible) " (${e.sub})" else ""}\n\n")
        if (e.text.isNotEmpty()) append("> ${e.text}\n\n"); if (e.note.isNotEmpty()) append("${e.note}\n\n")
        listOfNotNull(HCN[e.colour]?.let { "Highlight: $it" }, "Bookmarked".takeIf { e.mark }, e.tags.takeIf { it.isNotEmpty() }?.joinToString(" ", "Tags: ") { "#" + it.replace(Regex("\\s+"), "-") })
            .takeIf { it.isNotEmpty() }?.let { append("_${it.joinToString(" · ")}_\n\n") } }
}

/** The notebook: every highlight and note, newest first, found by its words; a tap opens where it was made. */
@Composable
fun NotebookScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    val every = remember(rev) { entries(c) }
    var tag by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf("") }
    var bibleOrder by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val tags = remember(every) { every.flatMap { it.tags }.distinct().sorted() }
    val all = every.filter { tag.isEmpty() || tag in it.tags }.let { l -> if (!bibleOrder) l else l.sortedWith(compareBy({ !it.bible }, { StudyX.BOOKORDER.indexOf(it.key.substringBefore('.')) },
        { it.key.split('.').getOrNull(1)?.toIntOrNull() ?: 0 }, { it.key.split('.').getOrNull(2)?.toIntOrNull() ?: 0 })) }
    ToolList("Notebook", "Find in your notes", if (every.isEmpty()) "Long-press a paragraph in any episode, or tap a verse in the Bible, to highlight it, bookmark it, tag it or add a note." else "Nothing matches.",
        all, { it.key }, { it.where + " " + it.text + " " + it.note + " " + it.tags.joinToString(" ") },
        { when { !it.bible -> "Episodes"; it.note.isNotEmpty() -> "Bible notes"; it.colour.isNotEmpty() -> "Bible highlights"; else -> "Bookmarks and tags" } }, close, extra = {
            if (every.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { g -> Chip("#$g", tag == g) { tag = if (tag == g) "" else g } }
                Chip(tr("Bible order"), bibleOrder) { bibleOrder = !bibleOrder }
                Pill("Share as Markdown") { c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/markdown")
                    .putExtra(android.content.Intent.EXTRA_SUBJECT, "My highlights and notes").putExtra(android.content.Intent.EXTRA_TEXT, toMD(all)), null)) }
            } }) { e ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clickable(role = Role.Button) { open(e.open) }.padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(NOTE_HL[e.colour] ?: p.outlineVariant))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text((e.sub.takeIf { it.isNotEmpty() }?.let { "$it · " } ?: "") + e.where, style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                if (e.text.isNotEmpty()) Text(tr("“") + e.text + "”", style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic))
                if (e.note.isNotEmpty()) Text(e.note, style = MaterialTheme.typography.bodyMedium)
                if (e.mark || e.tags.isNotEmpty()) Text((if (e.mark) "★ " else "") + e.tags.joinToString(" ") { "#$it" }, style = MaterialTheme.typography.labelMedium, color = p.primary)
                if (!e.bible) Text(tr("Delete"), style = MaterialTheme.typography.labelLarge, color = p.primary,
                    modifier = Modifier.clickable(role = Role.Button) {
                        Undo.keep(c, "hcc.notes", "Highlight deleted") { rev++ }
                        val a = try { JSONArray(Reader.data(c).optString("hcc.notes", "[]")) } catch (_: Exception) { JSONArray() }
                        Reader.put(c, "hcc.notes", JSONArray((0 until a.length()).map { a.get(it) }.filter { (it as? JSONObject)?.optString("id") != e.key }).toString()); rev++
                    }.padding(vertical = 4.dp))
            }
        }
    }
}
