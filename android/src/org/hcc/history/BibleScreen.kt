package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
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

private fun paras(verses: List<Bible.Verse>, poetry: Boolean, num: SpanStyle): List<Para> {
    val out = ArrayList<Para>()
    var cur = ArrayList<Bible.Verse>()
    fun flush() {
        if (cur.isEmpty()) return
        val starts = ArrayList<Pair<Int, Int>>()
        val t = buildAnnotatedString {
            for (v in cur) {
                starts += length to v.n
                withStyle(num) { append(v.n.toString()) }
                append(" ")
                // [words] are words the translators supplied, printed in italics (as on the page, js/bible.js fmt)
                var i = 0
                Regex("\\[([^\\]]{1,80})]").findAll(v.text).forEach { m ->
                    append(v.text.substring(i, m.range.first)); withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(m.groupValues[1]) }; i = m.range.last + 1
                }
                append(v.text.substring(i)); append(" ")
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
    if (eds.isEmpty()) { Text("The Bible library is missing from this build.", Modifier.padding(24.dp)); return }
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
    val list = remember(verses) { verses?.let { paras(it, book.code in Bible.POETRY, num) } }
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
                    Text("This chapter could not be loaded. It may be in a study pack that needs the internet once.", style = MaterialTheme.typography.bodyMedium,
                        color = p.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))
                }
                else -> items(list) { para -> Verses(para) { v -> open("bible~${ed.id}~${book.code}~$ch~$v") } }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Pill("← Previous", Modifier.weight(1f)) { step(-1) }
                    Pill("Next →", Modifier.weight(1f)) { step(1) }
                }
                Text("Tap a verse for notes, the original words, the Fathers and cross-references.", style = MaterialTheme.typography.bodyMedium,
                    color = p.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            }
        }
    }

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
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}
