package org.hcc.history

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.derivedStateOf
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

private fun paras(verses: List<Bible.Verse>, poetry: Boolean, num: SpanStyle, mark: (Int) -> JSONObject? = { null }, red: (Int) -> JSONArray? = { null }, reading: Int = 0, redCol: Color = Color.Unspecified, readCol: Color = Color.Unspecified, fc: (Int) -> Int = { 0 }): List<Para> {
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
                fc(v.n).takeIf { it > 0 }?.let { n -> withStyle(num.copy(color = num.color.copy(alpha = .5f))) { append(" ✠$n") } }
                append(" ")
                val at = length
                // [words] are words the translators supplied, printed in italics (as on the page, js/bible.js fmt)
                var i = 0
                val gone = Regex("\\[([^\\]]{1,80})]").findAll(v.text).flatMap { sequenceOf(it.range.first, it.range.last) }.toList()
                fun out(raw: Int) = at + raw.coerceIn(0, v.text.length) - gone.count { it < raw }
                Regex("\\[([^\\]]{1,80})]").findAll(v.text).forEach { m ->
                    append(v.text.substring(i, m.range.first)); withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(m.groupValues[1]) }; i = m.range.last + 1
                }
                append(v.text.substring(i))
                NOTE_HL[mk?.optString("h")]?.let { addStyle(SpanStyle(background = it.copy(alpha = .45f)), at, length) }
                // the words of Jesus in red (bible/wj.js: character ranges in the verse), and the verse being read aloud
                red(v.n)?.let { r -> for (k in 0 until r.length()) r.optJSONArray(k)?.let { x -> val a0 = out(x.optInt(0)); val a1 = out(x.optInt(1)); if (a1 > a0) addStyle(SpanStyle(color = redCol), a0, minOf(a1, length)) } }
                if (v.n == reading) addStyle(SpanStyle(background = readCol), at, length)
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
    var red by remember { mutableStateOf(c.getSharedPreferences("bible", 0).getBoolean("red", false)) }
    // the words of Jesus: the edition's own ranges (bible/wj.js, by source text), or else the WEB's, borrowed verse by verse
    val wjAll = remember(red) { if (red) BibleData.js(c, "bible/wj.js") as? JSONObject else null }
    val wj = wjAll?.optJSONObject(book.src)
    val webVs by produceState<Map<Int, String>?>(null, wjAll, wj, book.code, ch) { value = if (wjAll == null || wj != null) null else withContext(Dispatchers.IO) {
        Bible.editions(c).firstOrNull { it.id == "web" }?.books?.firstOrNull { it.code == book.code }?.let { b -> Bible.chapter(c, b, ch)?.associate { it.n to it.text } } } }
    val reading = ReadAloud.at.intValue.let { i -> ReadAloud.where.getOrNull(i)?.takeIf { ReadAloud.on.value && ReadAloud.book == "${ed.id}~${book.code}" && it[0] == ch }?.get(1) ?: 0 }
    val redCol = if (p.background.luminance() < .5f) Color(0xFFF08F7C) else Color(0xFFA8261C);   // the page's --wj, day and night
    val readCol = p.primary.copy(alpha = .16f)
    // how many of the Fathers' excerpts cover each verse (bible.js fcount), beside the verse numbers when asked for
    var fcOn by remember { mutableStateOf(c.getSharedPreferences("bible", 0).getBoolean("fc", false)) }
    val fcs by produceState<Map<Int, Int>>(emptyMap(), fcOn, book.code, ch) { value = if (!fcOn) emptyMap() else withContext(Dispatchers.IO) {
        val ob = Study.origBook(book.code) ?: book.code; val hch = Study.engCh(book.src, book.code, ch); val n = HashMap<Int, Int>()
        (Study.pick(Study.file(c, "bible/fath/${Bible.group(c, ob)}.js")[ob], hch) as? JSONArray)?.let { a -> for (i in 0 until a.length()) a.optJSONArray(i)?.let { e -> for (v in e.optInt(0)..minOf(e.optInt(1), e.optInt(0) + 199)) n[v] = (n[v] ?: 0) + 1 } }
        n } }
    val list = remember(verses, notes, wj, webVs, reading, fcs) { verses?.let { paras(it, book.code in Bible.POETRY, num, { v -> notes.optJSONObject(VerseNotes.key(book, ch, v)) },
        { v -> val k = "${book.code}$ch:$v"; wj?.optJSONArray(k) ?: webVs?.get(v)?.let { w -> borrowedRed(wjAll?.optJSONObject("web")?.optJSONArray(k), w, it.firstOrNull { x -> x.n == v }?.text.orEmpty()) } }, reading, redCol, readCol, { v -> fcs[v] ?: 0 }) } }
    val more = remember(book.code, ch) { chapterExtras(c, book, ch) }
    // reading aloud goes on into the next chapters: the page follows it
    LaunchedEffect(ReadAloud.at.intValue) { ReadAloud.where.getOrNull(ReadAloud.at.intValue)?.let { w -> if (ReadAloud.on.value && ReadAloud.book == "${ed.id}~${book.code}" && w[0] != ch) go(ed, book, w[0]) } }
    val scope = rememberCoroutineScope()
    fun listen() = scope.launch {
        val items = withContext(Dispatchers.IO) { (ch..book.chapters).flatMap { n -> Bible.chapter(c, book, n).orEmpty().map { v -> Triple(n, v.n, v.text.replace("[", "").replace("]", "")) } } }
        if (items.isEmpty()) return@launch
        ReadAloud.where = items.map { intArrayOf(it.first, it.second) }; ReadAloud.book = "${ed.id}~${book.code}"
        ReadAloud.queue = ReadAloud.Queue(items.map { arrayOf("${book.name} ${it.first}:${it.second}", it.third) })
        ReadAloud.lang = mapOf("arb" to "ar", "rv1909" to "es", "lsg1910" to "fr", "bpm" to "pt", "lxxg" to "el", "lxx" to "el", "vul" to "la")[ed.id] ?: "en"
        ReadAloud.labels = arrayOf(L10n.tr(c, "Pause"), L10n.tr(c, "Play"), L10n.tr(c, "Stop"), L10n.tr(c, "Listening"))
        ReadAloud.on.value = true; ReadAloud.send(c, "play")
    }
    var verseSheet by remember { mutableStateOf(0) }
    var studying by remember { mutableStateOf(0) }
    val scroll = rememberLazyListState()
    LaunchedEffect(place) { scroll.scrollToItem(0) }
    var sheet by remember { mutableStateOf("") }   // "", "book", "chapter", "edition"

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding()) {
        // the screen stays on while a chapter is read aloud here (with the screen off, reading goes on in the notification)
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.DisposableEffect(ReadAloud.isPlaying.value) { if (ReadAloud.isPlaying.value) view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
        androidx.compose.animation.AnimatedVisibility(!Focus.on.value) {
        // Figma 07: one glass pill: place, edition, listen, search, tools
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).glass(RoundedCornerShape(999.dp), 0.dp).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(RoundedCornerShape(999.dp)).tap(shape = RoundedCornerShape(999.dp)) { sheet = "book" }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${book.name} $ch", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Icon(Icons.down, null, Modifier.padding(start = 4.dp).size(16.dp), tint = p.onSurfaceVariant)
            }
            Text(ed.short, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), modifier = Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, p.outline, RoundedCornerShape(10.dp)).tap(shape = RoundedCornerShape(10.dp)) { sheet = "edition" }.padding(horizontal = 10.dp, vertical = 6.dp))
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.headphones, tr("Listen")) { listen() }
            IconBtn(Icons.search, tr("Search the Bible")) { open("bible-search") }
            Box {
                var menu by remember { mutableStateOf(false) }
                IconBtn(Icons.more, tr("More")) { menu = true }
                androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
                    androidx.compose.material3.DropdownMenuItem(text = { Text("🔊  " + tr("Listen")) }, onClick = { menu = false; listen() })
                    androidx.compose.material3.DropdownMenuItem(text = { Text((if (red) "✓  " else "") + tr("Words of Jesus in red")) }, onClick = { menu = false; red = !red; c.getSharedPreferences("bible", 0).edit().putBoolean("red", red).apply() })
                    androidx.compose.material3.DropdownMenuItem(text = { Text((if (fcOn) "✓  " else "") + tr("Church Fathers counts beside verses")) }, onClick = { menu = false; fcOn = !fcOn; c.getSharedPreferences("bible", 0).edit().putBoolean("fc", fcOn).apply() })
                    androidx.compose.material3.HorizontalDivider()
                    listOf("bible-chmap~${book.code}~$ch" to "Map of this chapter", "bible-words" to "Word by word", "bible-search" to "Search the Bible", "ref-readings" to "Today’s readings", "bible-topics" to "Topics", "bible-names" to "People and places of the Bible",
                        "bible-harmony" to "Gospel harmony", "bible-parallels" to "Parallel passages", "bible-lexicon" to "Greek and Hebrew lexicon", "bible-fathers" to "The Fathers on a passage", "bible-psalter" to "Psalter", "ref-plans" to "Bible reading plans", "ref-notebook" to "Your Bible highlights and notes",
                        "bible-canon" to "Canon", "bible-maps" to "Bible maps", "bible-dcnt" to "The deuterocanon in the New Testament").forEach { (k, l) ->
                        androidx.compose.material3.DropdownMenuItem(text = { Text(tr(l)) }, onClick = { menu = false; open(k) })
                    }
                }
            }
        }
        }
        // what is read aloud plays in the mini-player above the tab bar (Shell.kt)
        LazyColumn(state = scroll, contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp), modifier = Modifier.weight(1f).pointerInput(Unit) { detectTapGestures { Focus.toggle() } }) {
            item {
                Column(Modifier.padding(top = 12.dp, bottom = 12.dp)) {
                    Eyebrow(book.name)
                    Text(ch.toString(), style = MaterialTheme.typography.displayLarge.copy(fontSize = 80.sp, lineHeight = 84.sp), color = p.onSurface)
                    Text(ed.name, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                }
            }
            // the book's introduction, folded, at its first chapter (js/bible.js introCard)
            if (ch == 1) BibleData.json(c, "native/BIBX.json").optJSONObject("intro")?.let { it.optJSONArray(book.code) ?: it.optJSONArray(mapOf("ESG" to "EST", "DNG" to "DAN")[book.code] ?: "") }?.let { x -> item {
                var openI by remember { mutableStateOf(false) }
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).background(p.surfaceContainer, RoundedCornerShape(16.dp)).tap(shape = RoundedCornerShape(16.dp)) { openI = !openI }.padding(16.dp).animateContentSize()) {
                    Text((if (openI) "− " else "+ ") + tr("About") + " " + book.name, style = MaterialTheme.typography.titleSmall, color = p.primary)
                    if (openI) {
                        listOf("Tradition" to 0, "Scholarship" to 1, "Date" to 2).forEach { (l, k) -> Text(tr(l).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp)); Text(x.optString(k), style = MaterialTheme.typography.bodyMedium) }
                        Text(x.optString(3), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
                        Text(tr("In") + " " + eds.filter { e -> e.books.any { it.code == book.code } }.joinToString(" · ") { it.short }, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            } }
            when {
                verses == null && list == null -> item { Spacer(Modifier.height(200.dp)) }
                list.isNullOrEmpty() -> item {
                    Text(tr("This chapter could not be loaded. It may be in a study pack that needs the internet once."), style = MaterialTheme.typography.bodyMedium,
                        color = p.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))
                }
                else -> items(list) { para -> Verses(para) { v -> verseSheet = v } }
            }
            // under the chapter: the same events told elsewhere, and the episodes that cite it (bible-extras chapterExtras)
            if (more.first.isNotEmpty()) item { Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Parallel accounts"), style = MaterialTheme.typography.titleMedium)
                Text(tr("The same events or words elsewhere in the Bible. Open one to read them side by side."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                more.first.take(12).forEach { (t, sub, go) -> Column(Modifier.fillMaxWidth().background(p.surfaceContainer, RoundedCornerShape(14.dp)).tap(shape = RoundedCornerShape(14.dp)) { open(go) }.padding(14.dp)) {
                    Text(t, style = MaterialTheme.typography.titleSmall); Text(sub, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) } }
            } }
            if (more.second.isNotEmpty()) item { Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("In the history"), style = MaterialTheme.typography.titleMedium)
                Text(tr("Episodes and reference pages that cite %s.").replace("%s", book.name + " " + ch), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                more.second.forEach { (id, vs) -> Column(Modifier.fillMaxWidth().background(p.surfaceContainer, RoundedCornerShape(14.dp)).tap(shape = RoundedCornerShape(14.dp)) { open(id) }.padding(14.dp)) {
                    Text(Series.episode(c, id)?.title ?: Titles.of(c, id), style = MaterialTheme.typography.titleSmall)
                    Text((Series.episode(c, id)?.label?.let { "$it · " } ?: "") + tr(if (vs.size > 1) "verses" else "verse") + " " + vs.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) } }
            } }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Pill("← Previous", Modifier.weight(1f)) { step(-1) }
                    Pill("Next →", Modifier.weight(1f)) { step(1) }
                }
                Text(tr("Tap a verse to highlight it, bookmark it or add a note. The original words, the Fathers and cross-references are one tap further."), style = MaterialTheme.typography.bodyMedium,
                    color = p.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
            }
        }
        // where you are, by scope (Apple Books, Kindle): the chapter in its book and the minutes left in it, at about 1,000 letters a minute read
        val left by remember(verses) { derivedStateOf { val n = scroll.layoutInfo.totalItemsCount.coerceAtLeast(1)
            kotlin.math.ceil((verses?.sumOf { it.text.length } ?: 0) / 1000.0 * (1 - (scroll.firstVisibleItemIndex + scroll.layoutInfo.visibleItemsInfo.size).toDouble() / n).coerceIn(0.0, 1.0)).toInt() } }
        Text(tr("Chapter") + " $ch " + tr("of") + " ${book.chapters}" + (if (left > 0) " · $left " + tr("min left") else ""), style = MaterialTheme.typography.labelSmall, color = p.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
    }

    var presenting by remember { mutableStateOf(0) }
    if (verseSheet > 0) {
        val v = verseSheet
        val txt = verses?.firstOrNull { it.n == v }?.text.orEmpty().replace("[", "").replace("]", "")
        VerseSheet(VerseNotes.key(book, ch, v), "${book.name} $ch:$v", txt, ed.id, { verseSheet = 0; notesRev++ }, { verseSheet = 0; presenting = v }) {
            verseSheet = 0; notesRev++; studying = v
        }
    }
    // class mode (js/bible.js present): from this verse to the end of the chapter, three verses a slide
    if (presenting > 0) Present("${book.name} $ch", remember(presenting) { verses.orEmpty().filter { it.n >= presenting }.distinctBy { it.n }.chunked(3).map { g ->
        Slide(ed.short, "${book.name} $ch:${g.first().n}" + (if (g.size > 1) "–${g.last().n}" else ""), g.joinToString("\n\n") { "${it.n} " + it.text.replace("[", "").replace("]", "") }, ed.name) } }) { presenting = 0 }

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
            "book" -> BookPicker(ed, book, ch) { b, n -> go(ed, b, n); sheet = "" }
            else -> LazyVerticalGrid(GridCells.Adaptive(56.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.heightIn(max = 560.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..book.chapters).toList()) { n ->
                    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(if (n == ch) p.primary else p.surfaceContainerHigh)
                        .clickable(role = Role.Button) { go(ed, book, n); sheet = "" }, contentAlignment = Alignment.Center) {
                        Text(n.toString(), style = MaterialTheme.typography.bodyMedium, color = if (n == ch) p.onPrimary else p.onSurface)
                    }
                }
            }
        }
    }
}

/** An action on the verse sheet: an icon over its name, on a raised tile; gold-soft when on. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.SheetTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean = false, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    Column(Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(18.dp)).background(if (on) p.primaryContainer else p.surfaceContainerHigh).clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, Modifier.size(22.dp), tint = if (on) p.primary else p.onSurface)
        Text(tr(label), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), modifier = Modifier.padding(top = 6.dp), maxLines = 1)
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
private fun VerseSheet(key: String, ref: String, txt: String, ed: String, close: () -> Unit, present: () -> Unit, study: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var n by remember(key) { mutableStateOf(VerseNotes.all(c).optJSONObject(key) ?: JSONObject()) }
    var note by remember(key) { mutableStateOf(n.optString("n")) }
    val tags0 = remember(key) { n.optJSONArray("g")?.let { a -> (0 until a.length()).joinToString(", ") { a.getString(it) } }.orEmpty() }
    var tags by remember(key) { mutableStateOf(tags0) }
    fun set(patch: JSONObject.() -> Unit) { VerseNotes.set(c, key, ref, txt, ed, patch); n = VerseNotes.all(c).optJSONObject(key) ?: JSONObject() }
    fun save() { if (note.trim() != n.optString("n")) set { put("n", note.trim()) }
        if (tags != tags0) set { put("g", JSONArray(tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }.distinct())) } }
    var adding by remember { mutableStateOf(false) }
    if (adding) key.split('.').let { k ->   // the note key: BOOK.chapter.verse, psalms in the Hebrew numbering, as studies keep them
        AddToStudy(JSONObject().put("type", "verse").put("b", k[0]).put("c", k[1].toInt()).put("v", k[2].toInt()).put("v2", k[2].toInt()).put("ed", ed).put("text", txt).put("note", "")) { adding = false }
        return   // one sheet at a time
    }
    // Figma 08: the reference, highlight pigments, four action tiles, your note, then further rows
    ModalBottomSheet(onDismissRequest = { save(); close() }, containerColor = p.surfaceContainer) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text(ref, style = MaterialTheme.typography.headlineMedium)
                Text(txt, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 4, modifier = Modifier.padding(top = 6.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                NOTE_HL.forEach { (k, col) ->
                    val on = n.optString("h") == k
                    Box(Modifier.size(36.dp).clip(CircleShape).background(col).then(if (on) Modifier.border(3.dp, p.onSurface, CircleShape) else Modifier)
                        .clickable(role = Role.Button) { set { put("h", if (on) "" else k) } })
                }
                Text(tr("Highlight"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val marked = n.optBoolean("k")
                SheetTile(Icons.bookmark, if (marked) "Bookmarked" else "Bookmark", marked) { set { put("k", !optBoolean("k")) } }
                SheetTile(Icons.book, "Study") { save(); study() }
                SheetTile(Icons.share, "Share") { c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, "“$txt” — $ref"), null)) }
                SheetTile(Icons.layers, "Present") { save(); present() }
            }
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text(tr("Your note on this verse")) }, minLines = 2, shape = RoundedCornerShape(20.dp))
            OutlinedTextField(tags, { tags = it }, Modifier.fillMaxWidth(), label = { Text(tr("Tags")) }, placeholder = { Text(tr("faith, prayer")) }, singleLine = true, shape = RoundedCornerShape(20.dp))
            ListRow(tr("Add to study"), tr("Original words, Fathers →").removeSuffix(" →"), Icons.layers) { save(); adding = true }
            Btn("Done", modifier = Modifier.fillMaxWidth()) { save(); close() }
        }
    }
}

/** Quotations in a verse, as ranges: “…”, «…» or "…"; one still open at the end runs to it, one closed with no opening runs from the start. */
internal fun quotes(t: String): List<IntRange> {
    val out = ArrayList<IntRange>(); var open = -1
    t.forEachIndexed { i, ch -> when {
        ch == '“' || ch == '«' || (ch == '"' && open < 0) -> if (open < 0) open = i
        ch == '”' || ch == '»' || ch == '"' -> { out += (if (open < 0) 0 else open)..i; open = -1 }
    } }
    if (open >= 0) out += open until t.length
    return out
}

/**
 * The words of Jesus in an edition that does not mark them (BSB, Douay-Rheims, Reina-Valera, Arabic, Latin, Greek, an
 * edition the reader added), borrowed from the WEB's ranges for the same verse (red: the WEB's, w: the WEB verse, t: this
 * edition's): a verse the WEB gives wholly to Jesus is red throughout; in one he speaks only in part, the same quotations
 * are red when both editions quote the same number of times.
 */
// ponytail: verse-level transfer; a verse Jesus only partly speaks, in an edition without quotation marks, stays black
internal fun borrowedRed(red: JSONArray?, w: String, t: String): JSONArray? {
    if (red == null || t.isEmpty()) return null
    val rs = (0 until red.length()).mapNotNull { red.optJSONArray(it) }.map { it.optInt(0) until it.optInt(1) }
    if (w.indices.none { i -> w[i].isLetterOrDigit() && rs.none { i in it } }) return JSONArray().put(JSONArray().put(0).put(t.length))
    val wq = quotes(w); val tq = quotes(t)
    if (wq.size != tq.size) return null
    return JSONArray().apply { wq.forEachIndexed { k, q -> if (rs.any { it.first <= q.last && q.first <= it.last }) put(JSONArray().put(tq[k].first).put(tq[k].last + 1)) } }.takeIf { it.length() > 0 }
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
    // the secondary button of the 2027 design: raised, a hairline rule, label type
    Box(modifier.heightIn(min = 44.dp).tap(onClick = onClick).background(MaterialTheme.colorScheme.surfaceContainerHigh).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
        .padding(horizontal = 18.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(tr(label), style = MaterialTheme.typography.labelLarge)
    }
}

internal val NT = setOf("MAT", "MAR", "LUK", "JOH", "ACT", "ROM", "1CO", "2CO", "GAL", "EPH", "PHI", "COL", "1TH", "2TH", "1TI", "2TI", "TIT", "PHM", "HEB", "JAM",
    "1PE", "2PE", "1JO", "2JO", "3JO", "JUD", "REV")
internal val DEUT = setOf("TOB", "JDT", "ESG", "WIS", "SIR", "BAR", "LJE", "DNG", "1MA", "2MA", "3MA", "4MA", "1ES", "2ES", "MAN", "PS2", "ODA", "PSS", "S3Y", "SUS", "BEL", "EZA", "5EZ", "6EZ", "DAG", "LAO")

/** Choosing a passage in one place: find a book by typing or by testament, tap it to open its chapters right under it, tap a chapter to go. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun BookPicker(ed: Bible.Edition, book: Bible.Book, ch: Int, pick: (Bible.Book, Int) -> Unit) {
    val p = MaterialTheme.colorScheme
    var q by remember { mutableStateOf("") }
    var part by remember { mutableStateOf(if (book.code in NT) "nt" else "ot") }
    var openBook by remember { mutableStateOf(book.code) }
    val parts = listOf("ot" to tr("Old Testament"), "nt" to tr("New Testament")) + if (ed.books.any { it.code in DEUT }) listOf("dc" to tr("Deuterocanon")) else emptyList()
    fun partOf(b: Bible.Book) = if (b.code in NT) "nt" else if (b.code in DEUT) "dc" else "ot"
    val shown = remember(q, part) { ed.books.filter { if (q.isBlank()) partOf(it) == part else it.name.contains(q.trim(), ignoreCase = true) || it.code.contains(q.trim(), ignoreCase = true) } }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(Unit) { shown.indexOfFirst { it.code == book.code }.takeIf { it > 2 }?.let { list.scrollToItem(it - 1) } }
    Column(Modifier.heightIn(max = 620.dp).padding(horizontal = 20.dp)) {
        androidx.compose.material3.OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp),
            placeholder = { Text(tr("Find a book")) })
        if (q.isBlank()) Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(999.dp)).background(p.surfaceContainerHigh).padding(4.dp)) {
            parts.forEach { (k, l) ->
                val on = k == part
                Box(Modifier.weight(1f).clip(RoundedCornerShape(999.dp)).background(if (on) p.background else Color.Transparent).clickable(role = Role.Tab) { part = k }
                    .padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text(l, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (on) FontWeight.SemiBold else null), color = if (on) p.onSurface else p.onSurfaceVariant, maxLines = 1)
                }
            }
        } else Spacer(Modifier.height(10.dp))
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
            items(shown, key = { it.code }) { b ->
                val open = b.code == openBook
                Column(Modifier.fillMaxWidth().animateContentSize()) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { if (b.chapters == 1) pick(b, 1) else openBook = if (open) "" else b.code }
                        .padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(b.name, style = MaterialTheme.typography.titleLarge, color = if (b.code == book.code) p.primary else p.onSurface, modifier = Modifier.weight(1f))
                        Text(if (b.chapters == 1) "1" else "${b.chapters}  " + if (open) "▴" else "▾", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                    }
                    if (open && b.chapters > 1) androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (n in 1..b.chapters) {
                            val here = b.code == book.code && n == ch
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(if (here) p.primary else p.surfaceContainerHigh).clickable(role = Role.Button) { pick(b, n) },
                                contentAlignment = Alignment.Center) { Text("$n", style = MaterialTheme.typography.bodyMedium, color = if (here) p.onPrimary else p.onSurface) }
                        }
                    }
                }
            }
        }
    }
}

/** Under a chapter: the harmony's events and the parallel passages that include it (title, the other passages, where it opens),
 *  and the episodes and pages citing it, in series order (REFIDX.json from scripts/prepare_assets.py). */
private fun chapterExtras(c: Context, book: Bible.Book, ch0: Int): Pair<List<Triple<String, String, String>>, List<Pair<String, List<Int>>>> {
    val b = Study.origBook(book.code) ?: book.code; val ch = Study.engCh(book.src, book.code, ch0)
    fun covers(cb: String, spec: String) = cb == b && hRefs(spec).any { ch in it[0]..it[2] }
    val par = ArrayList<Triple<String, String, String>>()
    val HG = listOf("MAT", "MAR", "LUK", "JOH")
    BibleData.json(c, "native/BIBX2.json").optJSONArray("harmony")?.let { H -> for (i in 0 until H.length()) { val ev = H.getJSONArray(i); val k = HG.indexOf(b)
        if (k >= 0 && !ev.isNull(2 + k) && covers(b, ev.optString(2 + k))) HG.indices.filter { it != k && !ev.isNull(2 + it) }.takeIf { it.isNotEmpty() }?.let { o ->
            par += Triple(ev.getString(1), o.joinToString(" · ") { StudyX.name(c, HG[it]) + " " + ev.getString(2 + it).replace("-", "–") }, "bible-harmony~$i") } } }
    StudyX.parallels(c).forEachIndexed { i, x -> val others = x.c.filter { !covers(it.first, it.second) }
        if (others.size < x.c.size) par += Triple(x.t, others.ifEmpty { x.c }.joinToString(" · ") { StudyX.name(c, it.first) + " " + it.second.replace("-", "–") }, "bible-parallels~$i") }
    val idx = BibleData.json(c, "native/REFIDX.json").optJSONObject("$b.$ch")
    val order = Series.seasons(c).flatMap { s -> s.episodes.map { it.id } }
    val hist = idx?.keys()?.asSequence()?.map { id -> id to idx.getJSONArray(id).let { a -> (0 until a.length()).map(a::getInt).sorted() } }?.toList().orEmpty()
        .sortedBy { order.indexOf(it.first).let { i -> if (i < 0) 9999 else i } }
    return par to hist
}
