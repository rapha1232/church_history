package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedTextField
import org.json.JSONObject
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the native Bible is open: edition, book, chapter. Starts where the reader left the page's Bible (hcc.bible). */
object BiblePlace {
    private fun prefs(c: Context) = c.getSharedPreferences("bible", Context.MODE_PRIVATE)

    fun get(c: Context): Triple<String, String, Int> {
        val p = prefs(c)
        if (p.contains("b")) return Triple(p.getString("ed", "web")!!, p.getString("b", "JOH")!!, p.getInt("c", 1))
        val o = Reader.obj(c, "hcc.bible")
        val ed = o?.optString("ed")?.takeIf { it.isNotEmpty() } ?: Reader.str(c, "hcc.bible.def").ifEmpty { Widgets.defEd(c) }
        return Triple(ed, o?.optString("b")?.takeIf { it.isNotEmpty() } ?: "JOH", o?.optInt("c", 1) ?: 1)
    }

    fun put(c: Context, ed: String, b: String, ch: Int) = prefs(c).edit().putString("ed", ed).putString("b", b).putInt("c", ch).apply()
}

/** One paragraph (or one line of poetry) with each verse's place in the text, to find the verse that was tapped. */
private class Para(val text: AnnotatedString, val starts: List<Pair<Int, Int>>)

private fun paras(verses: List<Bible.Verse>, poetry: Boolean, num: SpanStyle, mark: (Int) -> JSONObject? = { null }): List<Para> {
    val out = ArrayList<Para>()
    var cur = ArrayList<Bible.Verse>()
    fun flush() {
        if (cur.isEmpty()) return
        val starts = ArrayList<Pair<Int, Int>>()
        val t = buildAnnotatedString {
            for (v in cur) {
                starts += length to v.n
                val mk = mark(v.n)
                withStyle(num) { append(v.n.toString() + if (mk?.optBoolean("k") == true) "★" else "") }
                append(" ")
                val at = length
                // [words] are words the translators supplied, printed in italics (as on the page, js/bible.js fmt)
                var i = 0
                Regex("\\[([^\\]]{1,80})]").findAll(v.text).forEach { m ->
                    append(v.text.substring(i, m.range.first)); withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(m.groupValues[1]) }; i = m.range.last + 1
                }
                append(v.text.substring(i))
                NOTE_HL[mk?.optString("h")]?.let { addStyle(SpanStyle(background = it.copy(alpha = .45f)), at, length) }
                if (mk?.optString("n").orEmpty().isNotEmpty()) withStyle(num) { append(" ✎") }
                append(" ")
            }
        }
        out += Para(t, starts); cur = ArrayList()
    }
    for (v in verses) {
        if (poetry || (v.para && cur.isNotEmpty())) flush()
        cur += v
    }
    flush()
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val eds = remember { Bible.editions(c) }
    if (eds.isEmpty()) { Text(tr("The Bible library is missing from this build."), Modifier.padding(24.dp)); return }
    var place by remember { mutableStateOf(BiblePlace.get(c)) }
    val ed = eds.firstOrNull { it.id == place.first } ?: eds.first { it.id == "web" }
    val book = ed.books.firstOrNull { it.code == place.second } ?: ed.books.first { it.code == "JOH" }
    val ch = place.third.coerceIn(1, book.chapters)
    fun go(e: Bible.Edition, b: Bible.Book, n: Int) { place = Triple(e.id, b.code, n); BiblePlace.put(c, e.id, b.code, n) }
    fun step(d: Int) {
        val i = ed.books.indexOf(book)
        when {
            ch + d in 1..book.chapters -> go(ed, book, ch + d)
            d > 0 && i + 1 < ed.books.size -> go(ed, ed.books[i + 1], 1)
            d < 0 && i > 0 -> ed.books[i - 1].let { go(ed, it, it.chapters) }
        }
    }

    val verses by produceState<List<Bible.Verse>?>(null, ed.id, book.code, ch) { value = withContext(Dispatchers.IO) { Bible.chapter(c, book, ch) } }
    val num = SpanStyle(fontSize = 0.62.em, fontWeight = FontWeight.SemiBold, color = p.primary, baselineShift = BaselineShift.Superscript)
    var notesRev by remember { mutableStateOf(0) }
    val notes = remember(notesRev) { VerseNotes.all(c) }
    val list = remember(verses, notes) { verses?.let { paras(it, book.code in Bible.POETRY, num) { v -> notes.optJSONObject(VerseNotes.key(book, ch, v)) } } }
    var verseSheet by remember { mutableStateOf(0) }
    var studying by remember { mutableStateOf(0) }
    val scroll = rememberLazyListState()
    LaunchedEffect(place) { scroll.scrollToItem(0) }
    var sheet by remember { mutableStateOf("") }   // "", "book", "chapter", "edition"

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("${book.name} $ch", Modifier.weight(1f)) { sheet = "book" }
            Pill(ed.short) { sheet = "edition" }
        }
        LazyColumn(state = scroll, contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp), modifier = Modifier.weight(1f)) {
            item {
                Text(ch.toString(), style = MaterialTheme.typography.displaySmall.copy(fontSize = 64.sp, lineHeight = 72.sp), color = p.primary,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp))
            }
            when {
                verses == null && list == null -> item { Spacer(Modifier.height(200.dp)) }
                list.isNullOrEmpty() -> item {
                    Text(tr("This chapter could not be loaded. It may be in a study pack that needs the internet once."), style = MaterialTheme.typography.bodyMedium,
                        color = p.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))
                }
                else -> items(list) { para -> Verses(para) { v -> verseSheet = v } }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Pill("← Previous", Modifier.weight(1f)) { step(-1) }
                    Pill("Next →", Modifier.weight(1f)) { step(1) }
                }
                Text(tr("Tap a verse to highlight it, bookmark it or add a note. The original words, the Fathers and cross-references are one tap further."), style = MaterialTheme.typography.bodyMedium,
                    color = p.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            }
        }
    }

    if (verseSheet > 0) {
        val v = verseSheet
        val txt = verses?.firstOrNull { it.n == v }?.text.orEmpty().replace("[", "").replace("]", "")
        VerseSheet(VerseNotes.key(book, ch, v), "${book.name} $ch:$v", txt, ed.id, { verseSheet = 0; notesRev++ }) {
            verseSheet = 0; notesRev++; studying = v
        }
    }

    if (studying > 0) VerseStudy(ed, book, ch, studying, { studying = 0 }, open)

    if (sheet.isNotEmpty()) ModalBottomSheet(onDismissRequest = { sheet = "" }, containerColor = p.background) {
        when (sheet) {
            "edition" -> LazyColumn(Modifier.heightIn(max = 560.dp)) {
                items(eds) { e ->
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        val b = e.books.firstOrNull { it.code == book.code } ?: e.books.first()
                        go(e, b, ch.coerceAtMost(b.chapters)); sheet = ""
                    }.padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(e.short, style = MaterialTheme.typography.titleLarge, color = if (e.id == ed.id) p.primary else p.onSurface, modifier = Modifier.widthIn(min = 84.dp))
                        Text(e.name, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                    }
                }
            }
            "book" -> LazyColumn(Modifier.heightIn(max = 560.dp)) {
                items(ed.books) { b ->
                    Text(b.name, style = MaterialTheme.typography.titleLarge, color = if (b == book) p.primary else p.onSurface,
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            if (b.chapters == 1) { go(ed, b, 1); sheet = "" } else { go(ed, b, 1); sheet = "chapter" }
                        }.padding(horizontal = 24.dp, vertical = 10.dp))
                }
            }
            else -> LazyVerticalGrid(GridCells.Adaptive(56.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.heightIn(max = 560.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..book.chapters).toList()) { n ->
                    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(if (n == ch) p.onSurface else p.surfaceContainerHigh)
                        .clickable(role = Role.Button) { go(ed, book, n); sheet = "" }, contentAlignment = Alignment.Center) {
                        Text(n.toString(), style = MaterialTheme.typography.bodyMedium, color = if (n == ch) p.surface else p.onSurface)
                    }
                }
            }
        }
    }
}

/**
 * The reader's verse highlights, bookmarks and notes, shared with the page's Bible (hcc.bnotes, js/bible.js setNote):
 * "JOH.3.16" -> {h: colour, k: bookmarked, n: note, g: tags, t, ed, txt, ref}. Keys use English psalm numbers.
 */
object VerseNotes {
    private val GREEK = setOf("dra", "lxx", "lxxg", "vul")
    private fun heb(c: Int) = when { c <= 9 || c >= 148 -> c; c <= 112 -> c + 1; c == 113 -> 114; c <= 115 -> 116; c <= 145 -> c + 1; else -> 147 }
    fun key(b: Bible.Book, ch: Int, v: Int) = "${b.code}.${if (b.code == "PSA" && b.src in GREEK) heb(ch) else ch}.$v"
    fun all(c: Context): JSONObject = Reader.obj(c, "hcc.bnotes") ?: JSONObject()
    fun set(c: Context, key: String, ref: String, txt: String, ed: String, patch: JSONObject.() -> Unit) {
        val all = all(c); val n = all.optJSONObject(key) ?: JSONObject()
        n.patch(); n.put("t", System.currentTimeMillis()).put("ed", ed).put("txt", txt).put("ref", ref)
        if (n.optString("h").isEmpty()) n.remove("h")
        if (n.optString("n").isEmpty()) n.remove("n")
        if (!n.optBoolean("k")) n.remove("k")
        if (!n.has("h") && !n.has("n") && !n.has("k") && (n.optJSONArray("g")?.length() ?: 0) == 0) all.remove(key) else all.put(key, n)
        Reader.put(c, "hcc.bnotes", all.toString())
    }
}

/** A verse's sheet: highlight colours, bookmark and a note (as the page's verse sheet), and a way on to the study tools. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VerseSheet(key: String, ref: String, txt: String, ed: String, close: () -> Unit, study: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var n by remember(key) { mutableStateOf(VerseNotes.all(c).optJSONObject(key) ?: JSONObject()) }
    var note by remember(key) { mutableStateOf(n.optString("n")) }
    fun set(patch: JSONObject.() -> Unit) { VerseNotes.set(c, key, ref, txt, ed, patch); n = VerseNotes.all(c).optJSONObject(key) ?: JSONObject() }
    fun save() { if (note.trim() != n.optString("n")) set { put("n", note.trim()) } }
    var adding by remember { mutableStateOf(false) }
    if (adding) key.split('.').let { k ->   // the note key: BOOK.chapter.verse, psalms in the Hebrew numbering, as studies keep them
        AddToStudy(JSONObject().put("type", "verse").put("b", k[0]).put("c", k[1].toInt()).put("v", k[2].toInt()).put("v2", k[2].toInt()).put("ed", ed).put("text", txt).put("note", "")) { adding = false }
        return   // one sheet at a time
    }
    ModalBottomSheet(onDismissRequest = { save(); close() }, containerColor = p.background) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(ref, style = MaterialTheme.typography.titleLarge, color = p.primary)
            Text(txt, style = MaterialTheme.typography.bodyLarge, maxLines = 6)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                NOTE_HL.forEach { (k, col) ->
                    val on = n.optString("h") == k
                    Box(Modifier.size(36.dp).clip(CircleShape).background(col).then(if (on) Modifier.border(3.dp, p.onSurface, CircleShape) else Modifier)
                        .clickable(role = Role.Button) { set { put("h", if (on) "" else k) } })
                }
                Spacer(Modifier.weight(1f))
                Pill(if (n.optBoolean("k")) "★ Bookmarked" else "☆ Bookmark") { set { put("k", !optBoolean("k")) } }
            }
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text(tr("Your note on this verse")) }, minLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Pill("Done", Modifier.weight(1f)) { save(); close() }
                Pill("Original words, Fathers →", Modifier.weight(1.6f)) { save(); study() }
            }
            Pill("Add to study", Modifier.fillMaxWidth()) { save(); adding = true }
        }
    }
}

/** A paragraph of verses; a tap names the verse under the finger. */
@Composable
private fun Verses(para: Para, tap: (Int) -> Unit) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(para.text, style = MaterialTheme.typography.bodyLarge, onTextLayout = { layout = it },
        modifier = Modifier.padding(bottom = 12.dp).pointerInput(para) {
            detectTapGestures { pos ->
                val off = layout?.getOffsetForPosition(pos) ?: return@detectTapGestures
                para.starts.lastOrNull { it.first <= off }?.let { tap(it.second) }
            }
        })
}

/** A pill button, tonal (polish.css .btn-sm). */
@Composable
internal fun Pill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(tr(label), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}
