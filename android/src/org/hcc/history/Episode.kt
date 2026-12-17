package org.hcc.history

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.border
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import org.json.JSONArray
import org.json.JSONObject

private val LocalInCard = androidx.compose.runtime.compositionLocalOf { false }

/**
 * An episode, drawn natively from its JSON (scripts/build_native.py documents the blocks and runs).
 * Links to another episode stay native; a glossary term, a person or a register row opens over the page.
 */
@Composable
fun EpisodeScreen(at: String, open: (String) -> Unit, close: () -> Unit) {
    val c = LocalContext.current
    // "ref-texts~nicaea325": the page, scrolled to that text and open
    // and the reference pages' sub-routes: "ref-succession~rome" opens at #sc-rome (js/explore.js sub)
    val id = at.substringBefore('~'); val anchor = at.substringAfter('~', "").let { if (it.isEmpty()) "" else (mapOf("ref-succession" to "sc", "ref-buildings" to "gd", "ref-icons" to "ic")[id] ?: "text") + "-$it" }
    val p = MaterialTheme.colorScheme
    val ep = remember(id) { Series.episode(c, id) }
    // the page is read and parsed off the main thread, so the screen slides in without a hitch; until then, the paper
    val loaded by androidx.compose.runtime.produceState<Pair<Boolean, List<JSONObject>?>>(false to null, id) {
        value = true to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            Series.page(c, id)?.let { page ->
                val all = page.optJSONArray("blocks")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.orEmpty().toMutableList()
                if (ep == null) all.firstOrNull { it.optString("t") == "h" }?.put("title", true)   // a reference page's own heading is its title
                // "Scripture in this episode" (bible-extras scriptureList): every passage it cites, in Bible order, before Up next
                val refs = Regex("\"sref\":\"([1-4A-Z]{3})~(\\d+)~(\\d+)\"").findAll(page.optJSONArray("blocks").toString()).map { it.groupValues.drop(1) }.distinct()
                    .sortedWith(compareBy({ StudyX.BOOKORDER.indexOf(it[0]).let { i -> if (i < 0) 99 else i } }, { it[1].toInt() }, { it[2].toInt() })).toList()
                if (ep != null && refs.size >= 2) all.indexOfFirst { it.optString("t") == "upnext" }.let { at -> (all as MutableList).add(if (at < 0) all.size else at,
                    JSONObject().put("t", "scrip").put("refs", JSONArray(refs.map { it.joinToString("~") }))) }
                if (id == "ref-maronite") all.add(minOf(3, all.size), JSONObject().put("t", "widget").put("name", "maronite"))
                if (id == "ref-heresies") all.indexOfFirst { it.optString("kind") == "hx-list" }.takeIf { it >= 0 }?.let { all.add(it, JSONObject().put("t", "widget").put("name", "hxfilter")) }
                // "Meanwhile in the world" (js/explore.js) and "Go further" (js/discover.js goFurther), before Up next
                val at = all.indexOfFirst { it.optString("t") == "upnext" }.let { if (it < 0) all.size else it }
                page.optJSONArray("yr")?.let { yr -> val lo = yr.optInt(0); val hi = yr.optInt(1)
                    val w = try { JSONArray(Widgets.asset(c, "native/WORLD.json")) } catch (_: Exception) { JSONArray() }
                    var ev = (0 until w.length()).map { w.getJSONArray(it) }.filter { it.optInt(0) in lo..hi }
                    if (ev.size > 5) { val step = (ev.size - 1) / 4.0; ev = (0 until 5).map { ev[Math.round(it * step).toInt()] } }
                    if (ev.isNotEmpty()) all.add(at, JSONObject().put("t", "world").put("lo", lo).put("hi", hi).put("ev", JSONArray(ev))) }
                further(c, id, page, all)?.let { all.add(all.indexOfFirst { it.optString("t") == "upnext" }.let { if (it < 0) all.size else it }, it) }
                all
            }
        }
    }
    if (!loaded.first) {   // the cover and title are known already: show them, with the text still to come as a skeleton
        Column(Modifier.fillMaxSize().background(p.background)) {
            if (ep != null && ep.img.isNotEmpty()) Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).shared("ep-${ep.id}").clipToBounds().background(p.surfaceContainerHigh)) {
                assetImage("img/${ep.img}.webp", 1)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            } else Spacer(Modifier.statusBarsPadding().height(56.dp))
            if (ep != null) Text(ep.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 44.dp))
            SkeletonLines()
        }
        return
    }
    val blocks = loaded.second
    if (blocks == null) { Box(Modifier.fillMaxSize().background(p.background)); LaunchedEffect(id) { open(id) }; return }
    var term by remember { mutableStateOf<String?>(null) }
    var rev by remember { mutableStateOf(0) }
    var marking by remember { mutableStateOf<String?>(null) }
    val noteList = remember(id, rev) { try { JSONArray(Reader.data(c).optString("hcc.notes", "[]")).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.optString("art") == id } } } catch (_: Exception) { emptyList() } }
    val marks = remember(noteList) { Marks(noteList) { marking = it } }
    var person by remember { mutableStateOf<String?>(null) }
    // a glossary term or a person opens over the page
    val openHere: (String) -> Unit = { h -> if (h.startsWith("gl:")) term = h.removePrefix("gl:") else if (h.startsWith("reg-")) term = h else if (People.get(c, h) != null) person = h else open(h) }
    val state = rememberLazyListState()
    val hx = remember(id) { mutableStateOf(Triple("", "", false)) }
    // progress through the episode, kept as the page keeps it (hcc.watch): the share of blocks scrolled past
    val seen by remember { derivedStateOf { (state.firstVisibleItemIndex + state.layoutInfo.visibleItemsInfo.size).toDouble() / (blocks.size + 1) } }
    if (anchor.isNotEmpty()) LaunchedEffect(anchor) { blocks.indexOfFirst { it.optString("id") == anchor || "\"id\":\"$anchor\"" in it.toString() }.takeIf { it >= 0 }?.let { state.scrollToItem(it + 1) } }
    if (ep != null) LaunchedEffect(id) { snapshotFlow { (seen.coerceAtMost(1.0) * 20).toInt() }.collect { n -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Series.setWatched(c, id, n / 20.0) } } }   // in steps of 5%, off the main thread

    // swipe between episodes, in series order (js/cast-maps-notebook.js): a long, mostly sideways drag
    val order = remember { Series.seasons(c).flatMap { it.episodes }.map { it.id } }
    val swipe = Modifier.pointerInput(id) { if (ep == null) return@pointerInput; var dx = 0f
        detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = {
            val i = order.indexOf(id) + if (dx < 0) 1 else -1
            if (kotlin.math.abs(dx) > size.width / 3 && i in order.indices) open(order[i]) }) { _, d -> dx += d } }
    Box(Modifier.fillMaxSize().then(swipe)) {
    LazyColumn(state = state, modifier = Modifier.fillMaxSize().background(p.background), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            // a reference page has no episode entry and carries its own eyebrow, title and lede in its blocks
            if (ep == null) { Row(Modifier.statusBarsPadding().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) { BackLink(close = close, modifier = Modifier.weight(1f)); Bookmark(id); PageMenu(id, null, blocks) }; return@item }
            // Figma 11: rubric eyebrow, the title, time left, then the picture as a rounded plate under it
            Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 76.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Eyebrow(ep.label)
                Text(ep.title, style = MaterialTheme.typography.displayMedium)
                Text("${ep.min} min", style = caption, color = p.onSurfaceVariant)
                if (ep.img.isNotEmpty()) Box(Modifier.padding(top = 8.dp).fillMaxWidth().aspectRatio(4f / 3f).shared("ep-${ep.id}").clip(RoundedCornerShape(24.dp)).background(p.surfaceContainerHigh)) {
                    assetImage("img/${ep.img}.webp", 1)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
                // no synopsis line: every episode's synopsis is a sentence from its own text, so it only ever read twice
            }
        }
        items(blocks, contentType = { it.optString("t") }) { b -> Box(Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) { CompositionLocalProvider(LocalMarks provides marks, LocalAnchor provides anchor, LocalHx provides hx) { Block(b, openHere) } } }
    }
    // a glass bar over the page: back, how far you have read, bookmark and the page's menu (Figma 11)
    if (ep != null) Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().glass(RoundedCornerShape(999.dp), 0.dp).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconBtn(Icons.back, tr("Back"), onClick = close)
        Box(Modifier.weight(1f).padding(horizontal = 8.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(p.outlineVariant)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(seen.toFloat().coerceIn(0f, 1f)).background(p.primary))
        }
        Bookmark(id); PageMenu(id, ep, blocks)
    }
    // the year being read, as a chip; a tap lists the dates in the episode to jump to (js/cast-maps-notebook.js trail)
    val years = remember(blocks) { blocks.withIndex().filter { it.value.has("y") }.map { it.index to it.value.optInt("y") } }
    if (ep != null && years.size >= 2) {
        val cur by remember { derivedStateOf { if (state.firstVisibleItemIndex == 0) null else years.lastOrNull { it.first < state.firstVisibleItemIndex }?.second } }
        var rail by remember { mutableStateOf(false) }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        fun fy(y: Int) = if (y < 0) "${-y} BC" else "$y"
        androidx.compose.animation.AnimatedVisibility(cur != null, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 72.dp, end = 16.dp), enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
            Box {
                Text(fy(cur ?: 0) + "  ▾", style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(RoundedCornerShape(50)).background(p.surfaceContainerHigh).clickable(role = Role.Button) { rail = true }.padding(horizontal = 14.dp, vertical = 8.dp))
                androidx.compose.material3.DropdownMenu(rail, { rail = false }) {
                    val uniq = years.distinctBy { it.second }.let { l -> if (l.size > 14) (0 until 14).map { l[it * l.size / 14] } else l }
                    uniq.forEach { (i, y) -> androidx.compose.material3.DropdownMenuItem(text = { Text(fy(y), fontWeight = if (y == cur) FontWeight.SemiBold else null) }, onClick = { rail = false; scope.launch { state.animateScrollToItem(i + 1) } }) }
                }
            }
        }
    }
    // time left in this episode, quietly at the foot of the page, as Kindle shows time left in a chapter
    if (ep != null) {
        val left by remember { derivedStateOf { if (state.firstVisibleItemIndex == 0) -1 else kotlin.math.ceil(ep.min * (1 - seen.coerceIn(0.0, 1.0))).toInt() } }
        // near the end: the next episode as a glass bar (Figma 11 "Up next")
        val nxt = remember(id) { order.getOrNull(order.indexOf(id) + 1)?.let { Series.episode(c, it) } }
        val end by remember { derivedStateOf { seen >= .9 } }
        if (nxt != null) androidx.compose.animation.AnimatedVisibility(end, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp), enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
            Row(Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { open(nxt.id) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(p.surfaceContainerHigh)) { assetImage("img/${nxt.img}.webp", 4)?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) } }
                Column(Modifier.weight(1f)) { Text(tr("Up next") + " · " + nxt.label, style = caption, color = p.onSurfaceVariant); Text(nxt.title, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                androidx.compose.material3.Icon(Icons.chevron, null, Modifier.size(18.dp), tint = p.onSurfaceVariant)
            }
        }
        androidx.compose.animation.AnimatedVisibility(left > 0 && !(nxt != null && end), Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 10.dp), enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
            Text(if (left <= 1) tr("Less than a minute left") else "$left " + tr("min left in this episode"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(p.background.copy(alpha = .9f)).padding(horizontal = 12.dp, vertical = 4.dp))
        }
    }
    }
    person?.let { PersonSheet(it, { k -> person = k }, { person = null }, open) }
    marking?.let { t -> MarkSheet(id, t, noteList.firstOrNull { t.contains(it.optString("text")) }) { marking = null; rev++ } }
    term?.let { t -> (if (t.startsWith("reg-")) Glossary.register(c, t)?.also { if (it.optString(2) == id) it.put(2, "") } else Glossary.entry(c, t))?.let { g -> GlossaryCard(g, { term = null }) { term = null; open(it) } } ?: run { term = null } }
}

/** Keep this page in You, as the page's bookmark button does. */
@Composable
private fun Bookmark(id: String) {
    val c = LocalContext.current
    var on by remember(id) { mutableStateOf(id in Reader.marks(c)) }
    Text(if (on) "★ " + tr("Bookmarked") else "☆ " + tr("Bookmark"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { on = Reader.toggleMark(c, id) }.padding(horizontal = 10.dp, vertical = 8.dp))
}

@Composable
private fun Block(b: JSONObject, open: (String) -> Unit) {
    val p = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    when (b.optString("t")) {
        "h" -> Text(runs(b, p, open), style = if (b.optBoolean("title")) type.displaySmall else if (b.optInt("level") <= 3) type.titleLarge else type.titleLarge.copy(fontSize = type.bodyLarge.fontSize),
            modifier = Modifier.padding(top = 14.dp))
        "p" -> when (b.optString("kind")) {
            "shelf-h", "dk" -> Text(runs(b, p, open), style = type.titleLarge)
            "eyebrow" -> Text(runs(b, p, open).text.uppercase(), style = type.labelMedium, color = p.onSurfaceVariant)
            "lede" -> Text(runs(b, p, open), style = type.bodyLarge, color = p.onSurfaceVariant)
            "caption", "dnote" -> Text(runs(b, p, open), style = type.bodyMedium, color = p.onSurfaceVariant)
            "docrel" -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { b.getJSONArray("runs").let { a -> for (i in 0 until a.length()) a.getJSONObject(i).takeIf { it.has("doc") }?.let { r -> Text(runs(JSONArray().put(r), p, open), style = type.bodyLarge) } } }
            else -> Para(runs(b, p, open))
        }
        "list" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val items = b.getJSONArray("items")
            for (i in 0 until items.length()) Row {
                Text(if (b.optBoolean("ordered")) "${i + 1}." else "•", style = type.bodyLarge, color = p.primary, modifier = Modifier.width(26.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { children(items.getJSONArray(i), open) }
            }
        }
        "quote" -> Row {
            Box(Modifier.width(3.dp).height(24.dp).background(p.primary))
            Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { children(b.getJSONArray("blocks"), open) }
        }
        "box" -> if (b.optJSONObject("data")?.let { d -> d.optString("trad").let { it.isNotEmpty() && it in Trf.off(LocalContext.current) } || LocalHx.current.value.let { (th, era, live) -> (th.isNotEmpty() && d.optString("th") != th) || (era.isNotEmpty() && d.optString("era") != era) || (live && d.optString("live") != "1") } } == true) Unit else when {
            b.optString("kind") == "diagram" || b.getJSONArray("blocks").length() == 0 -> Unit   // drawn by the page's script: nothing to show here
            b.optString("kind").startsWith("details:") -> {
                // a <details>, as on the page: the summary line, the rest on a tap
                val anchor = LocalAnchor.current
                var shown by remember(b) { mutableStateOf(anchor.isNotEmpty() && b.optString("id") == anchor) }
                val all = b.getJSONArray("blocks"); val sum = all.getJSONObject(0)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surfaceContainer)
                    .clickable(role = Role.Button, onClickLabel = if (shown) "Close" else "Open") { shown = !shown }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(buildAnnotatedString { append(if (shown) "▾  " else "▸  "); append(runs(sum.optJSONArray("runs") ?: JSONArray(), p, open)) },
                        style = type.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                    if (shown) CompositionLocalProvider(LocalInCard provides true) { children(JSONArray((1 until all.length()).map { all.get(it) }), open) }
                }
            }
            LocalInCard.current -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { children(b.getJSONArray("blocks"), open) }   // no card in a card
            else -> Card { CompositionLocalProvider(LocalInCard provides true) { children(b.getJSONArray("blocks"), open) } }
        }
        "image" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var big by remember { mutableStateOf(false) }
            assetImage("img/${b.optString("img")}.webp", 2)?.let {
                Image(it, contentDescription = null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Enlarge") { big = true })
            }
            if (big) Lightbox(b.optString("img"), (b.optJSONArray("caption") ?: JSONArray()).let { a -> (0 until a.length()).joinToString("") { a.optJSONObject(it)?.optString("text").orEmpty() } }) { big = false }
            Text(runs(b.optJSONArray("caption") ?: JSONArray(), p, open), style = type.bodyMedium, color = p.onSurfaceVariant)
        }
        "gallery" -> { var big by remember { mutableStateOf<String?>(null) }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val a = b.getJSONArray("images")
            items((0 until a.length()).map { a.getString(it) }) { img ->
                assetImage("img/$img.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(140.dp, 105.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Enlarge") { big = img }) }
            }
            }
            big?.let { Lightbox(it) { big = null } }
        }
        "cast" -> {
            val a = b.getJSONArray("people")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("STARRING"), style = type.labelMedium, color = p.onSurfaceVariant)
                Text(buildAnnotatedString {
                    for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (i > 0) append(" · "); link(o.optString("id"), p, open) { append(People.get(LocalContext.current, o.optString("id"))?.optString("name") ?: o.optString("name")) } }
                }, style = type.bodyMedium)
            }
        }
        "map" -> {
            val a = b.getJSONArray("places")
            Text(tr("Where this episode happens: ") + (0 until a.length()).joinToString(" · ") { a.getString(it) }, style = type.bodyMedium, color = p.onSurfaceVariant)
        }
        "notes" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(b.optString("title", "Notes"), style = type.titleLarge, modifier = Modifier.padding(top = 14.dp))
            val a = b.getJSONArray("items")
            for (i in 0 until a.length()) Text(AnnotatedString("${i + 1}. ") + runs(a.getJSONObject(i), p, open), style = type.bodyMedium, color = p.onSurfaceVariant)
        }
        "sources" -> {
            val a = b.getJSONArray("bib")
            if (a.length() > 0) Text(buildAnnotatedString {
                append("Works cited: ")
                for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (i > 0) append(" · "); link("bib-" + o.optString("id"), p, open) { append(o.optString("text")) } }
            }, style = type.bodyMedium, color = p.onSurfaceVariant)
        }
        "docs" -> {   // the full texts, in Creeds and confessions (ref-texts), open at the text
            val a = b.getJSONArray("items")
            for (i in 0 until a.length()) a.getJSONObject(i).let { d -> Card(onClick = { open("ref-texts~" + d.optString("doc")) }) { Text(runs(d, p, open), style = type.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = p.primary) } }
        }
        "table" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // a phone-width table: one card per row; with a header row, each cell is labelled by its column
            val rows = b.getJSONArray("rows")
            val head = if (b.optBoolean("head")) rows.getJSONArray(0) else null
            // a wide comparison (p3-matrix: 12 traditions): chips pick the columns, as the page's filter bar does
            var hidden by remember(b) { mutableStateOf(emptySet<Int>()) }
            if (head != null && head.length() > 6) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in 1 until head.length()) Chip(runs(head.getJSONArray(k), p, open).text, k !in hidden) { hidden = if (k in hidden) hidden - k else hidden + k }
            }
            for (r in (if (head != null) 1 else 0) until rows.length()) {
                val cells = rows.getJSONArray(r)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surfaceContainer).padding(12.dp)) {
                    for (k in 0 until cells.length()) if (k !in hidden) {
                        val label = if (k > 0) head?.optJSONArray(k)?.let { runs(it, p, open).text } else null
                        Text(if (label.isNullOrEmpty()) runs(cells.getJSONArray(k), p, open) else buildAnnotatedString {
                            withStyle(SpanStyle(color = p.onSurfaceVariant)) { append("$label  ") }; append(runs(cells.getJSONArray(k), p, open)) },
                            style = if (k == 0) type.bodyMedium.copy(fontWeight = FontWeight.SemiBold) else type.bodyMedium)
                    }
                }
            }
        }
        "widget" -> Widget(b.optString("name"), open)
        // a study path's "Session done" box and its "n of m sessions done" (js/paths.js, hcc.paths {done: {"path~episode": 1}})
        "pthdone" -> { val c = LocalContext.current; val k = b.optString("id"); val on = k in Paths.done(c)
            Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Checkbox) { Paths.set(c, k, !on) }.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(on, null, Modifier.padding(12.dp)); Text(tr("Session done"), style = type.bodyLarge) } }
        "pthprog" -> { val ids = b.optJSONArray("ids")?.let { a -> (0 until a.length()).map(a::optString) }.orEmpty(); val n = ids.count { it in Paths.done(LocalContext.current) }
            Text(if (n > 0) "$n " + tr("of") + " ${ids.size} " + tr("sessions done") else "${ids.size} " + tr("sessions"), style = type.labelLarge, color = if (n > 0) p.primary else p.onSurfaceVariant) }
        "plan" -> FloorPlan(b)
        "defs" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val a = b.getJSONArray("items")
            for (i in 0 until a.length()) { val o = a.getJSONObject(i)
                Text(runs(o.getJSONArray("term"), p, open), style = type.titleLarge)
                children(o.getJSONArray("blocks"), open)
            }
        }
        "world" -> Card {
            val ev = b.getJSONArray("ev"); fun fy(y: Int) = if (y < 0) "${-y} BC" else "$y"
            Text(tr("Meanwhile in the world") + " · " + fy(b.optInt("lo")) + "–" + fy(b.optInt("hi")), style = type.titleMedium)
            for (i in 0 until ev.length()) ev.getJSONArray(i).let { w -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(fy(w.optInt(0)), style = type.labelLarge, color = p.primary, modifier = Modifier.width(64.dp))
                Column(Modifier.weight(1f)) { Text(w.optString(1), style = type.bodyMedium); Text(w.optString(2), style = type.bodySmall, color = p.onSurfaceVariant) } } }
        }
        "further" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Go further"), style = type.titleLarge)
            b.optJSONArray("people")?.let { pp -> androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until pp.length()) pp.getJSONArray(i).let { x -> Pill(x.getString(1)) { open(x.getString(0)) } } } }
            b.optJSONArray("go")?.let { g -> androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until g.length()) g.getJSONArray(i).let { x -> Pill(x.getString(1)) { open(x.getString(0)) } } } }
            b.optJSONArray("links")?.let { l -> for (i in 0 until l.length()) l.getJSONArray(i).let { x -> Card(onClick = { open(x.getString(0)) }) {
                Text(tr(x.getString(1)), style = type.titleSmall); Text(tr(x.getString(2)), style = type.bodySmall, color = p.onSurfaceVariant) } } }
        }
        "scrip" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val c = LocalContext.current; val refs = b.getJSONArray("refs")
            Text(tr("Scripture in this episode"), style = type.titleLarge)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until refs.length()) refs.getString(i).split('~').let { r -> Pill(StudyX.name(c, r[0]) + " " + r[1] + ":" + r[2]) { open("sref~" + refs.getString(i)) } } }
        }
        "upnext" -> {
            val next = Series.episode(LocalContext.current, b.optString("id")) ?: return
            // a 10-second countdown once you reach it (js/series.js), with Cancel; not with animations off
            var left by remember(next.id) { mutableStateOf(if (Motion.on) 10 else -1) }
            if (left >= 0) LaunchedEffect(next.id) { while (left > 0) { kotlinx.coroutines.delay(1000); if (left > 0) left-- }; if (left == 0) open(next.id) }
            Card(onClick = { open(next.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("UP NEXT · ") + next.label.uppercase(), style = type.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (left > 0) Text(tr("Starts in") + " $left · " + tr("Cancel"), style = type.labelLarge, color = p.primary, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { left = -1 }.padding(horizontal = 8.dp, vertical = 6.dp))
                }
                Text(next.title, style = type.titleLarge)
                Text(next.synopsis, style = type.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        "hero" -> Unit   // drawn at the top from the episode list
    }
}

private val LocalAnchor = staticCompositionLocalOf { "" }

private object Trf {
    private var set by mutableStateOf<Set<String>?>(null)
    private val ALL = setOf("catholic", "orthodox", "lutheran", "reformed", "anglican", "baptist", "methodist")
    fun off(c: android.content.Context): Set<String> = set ?: (Reader.obj(c, "hcc.trf")?.let { o -> o.keys().asSequence().filter { o.optBoolean(it) }.toSet() } ?: emptySet()).also { set = it }
    fun toggle(c: android.content.Context, k: String) { val o = off(c); set = if (k !in o && (ALL - o).size == 1) emptySet() else if (k in o) o - k else o + k
        Reader.put(c, "hcc.trf", JSONObject(set!!.associateWith { true }).toString()) }
}

internal object Paths {
    private var set by mutableStateOf<Set<String>?>(null)
    fun done(c: android.content.Context): Set<String> = set ?: (Reader.obj(c, "hcc.paths")?.optJSONObject("done")?.let { o -> o.keys().asSequence().toSet() } ?: emptySet()).also { set = it }
    fun set(c: android.content.Context, k: String, on: Boolean) { set = if (on) done(c) + k else done(c) - k
        Reader.put(c, "hcc.paths", JSONObject().put("done", JSONObject(set!!.associateWith { 1 })).toString()) }
}
/** The heresy filters (js/explore.js): subject, period, and "something like it today". */
private val LocalHx = androidx.compose.runtime.compositionLocalOf { mutableStateOf(Triple("", "", false)) }

/** This page's highlights (hcc.notes, shared with the page) and the long-press that makes or edits one. */
private class Marks(val list: List<JSONObject>, val edit: (String) -> Unit)
private val LocalMarks = staticCompositionLocalOf { Marks(emptyList()) {} }

/** A paragraph: highlights shown in their colour; a long press highlights it or adds a note. */
@Composable
private fun Para(t: androidx.compose.ui.text.AnnotatedString) {
    val m = LocalMarks.current
    val shown = remember(t, m.list) {
        androidx.compose.ui.text.AnnotatedString.Builder(t).apply {
            for (n in m.list) { val at = t.text.indexOf(n.optString("text")); if (at >= 0 && n.optString("text").isNotEmpty())
                addStyle(SpanStyle(background = (NOTE_HL[n.optString("c")] ?: NOTE_HL.getValue("y")).copy(alpha = .45f)), at, at + n.optString("text").length) }
        }.toAnnotatedString()
    }
    val noted = m.list.filter { t.text.contains(it.optString("text")) && it.optString("note").isNotEmpty() }
    Column(Modifier.pointerInput(t) { detectTapGestures(onTap = { Focus.toggle() }, onLongPress = { m.edit(t.text) }) }) {
        Text(shown, style = MaterialTheme.typography.bodyLarge)
        noted.forEach { n -> Text(tr("✎ ") + n.optString("note"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp)) }
    }
}

internal val NOTE_HL = mapOf("y" to Color(0xFFF3D36B), "g" to Color(0xFF7FD18C), "b" to Color(0xFF86B6F2), "p" to Color(0xFFF29AC4))

/** Highlight a paragraph in a colour, with an optional note; or remove it. Stored as the page stores a highlight. */
@Composable
private fun MarkSheet(art: String, text: String, old: JSONObject?, done: () -> Unit) {
    val c = LocalContext.current
    var note by remember { mutableStateOf(old?.optString("note") ?: "") }
    var col by remember { mutableStateOf(old?.optString("c")?.takeIf { it.isNotEmpty() } ?: "y") }
    fun save(keep: Boolean) {
        val a = try { JSONArray(Reader.data(c).optString("hcc.notes", "[]")) } catch (_: Exception) { JSONArray() }
        val rest = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.optString("id") != old?.optString("id") }
        val now = System.currentTimeMillis()
        val n = if (keep) listOf(JSONObject().put("id", old?.optString("id") ?: "n$now").put("art", art).put("text", text).put("at", 0).put("c", col).put("note", note.trim()).put("t", now)) else emptyList()
        Reader.put(c, "hcc.notes", JSONArray(rest + n).toString()); done()
    }
    androidx.compose.material3.AlertDialog(onDismissRequest = done,
        title = { Text(if (old == null) "Highlight" else "Your highlight") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NOTE_HL.forEach { (k, v) -> Box(Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(v)
                        .then(if (k == col) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.CircleShape) else Modifier)
                        .clickable(role = Role.RadioButton, onClickLabel = mapOf("y" to "Yellow", "g" to "Green", "b" to "Blue", "p" to "Pink")[k]) { col = k }) }
                }
                androidx.compose.material3.OutlinedTextField(note, { note = it }, label = { Text(tr("Note (optional)")) }, modifier = Modifier.fillMaxWidth())
                // a quote card that names where the words come from (js/quote-cards.js)
                Text(tr("Share as a quote card"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(role = Role.Button) {
                    val e = Series.episode(c, art); Export.share(c, Export.card(c, text, "", e?.title ?: Titles.of(c, art), listOfNotNull(e?.label, Export.SITE).joinToString(" · ")), "image/png") }.padding(vertical = 6.dp))
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ save(true) }) { Text(tr("Save")) } },
        dismissButton = { androidx.compose.material3.TextButton({ if (old != null) save(false) else done() }) { Text(if (old != null) "Remove" else "Cancel") } })
}

@Composable
private fun children(a: JSONArray, open: (String) -> Unit) { for (i in 0 until a.length()) Block(a.getJSONObject(i), open) }

private fun runs(o: JSONObject, p: ColorScheme, open: (String) -> Unit) = runs(o.optJSONArray("runs") ?: JSONArray(), p, open)

/** Marked-up text: bold, italics, links, note numbers, evidence labels and glossary terms. */
private fun runs(a: JSONArray, p: ColorScheme, open: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    for (i in 0 until a.length()) {
        val r = a.getJSONObject(i); val t = r.optString("text")
        val st = SpanStyle(
            fontWeight = if (r.has("b")) FontWeight.SemiBold else null,
            fontStyle = if (r.has("i")) FontStyle.Italic else null,
            fontSize = if (r.has("small")) 0.85.em else androidx.compose.ui.unit.TextUnit.Unspecified,
        )
        when {
            r.has("fn") -> withStyle(SpanStyle(fontSize = 0.62.em, baselineShift = BaselineShift.Superscript, color = p.primary, fontWeight = FontWeight.SemiBold)) { append(t) }
            // an evidence label: small capitals in the label's colour (DESIGN.md evidence badges)
            r.has("ev") -> withStyle(SpanStyle(fontSize = 0.72.em, fontWeight = FontWeight.SemiBold, letterSpacing = 0.04.em, color = evColor(r.optString("ev"), p))) { append(t.uppercase()) }
            r.has("doc") -> link("ref-texts~" + r.optString("doc"), p, open) { withStyle(st) { append(t) } }
            r.has("sref") -> link("sref~" + r.optString("sref"), p, open) { withStyle(st) { append(t) } }
            r.has("href") -> link(r.optString("href").removePrefix("#"), p, open) { withStyle(st) { append(t) } }
            r.has("bib") -> link("bib-" + r.optString("bib"), p, open) { withStyle(st) { append(t) } }
            r.has("person") -> link(r.optString("person"), p, open) { withStyle(st) { append(t) } }
            r.has("gl") -> withLink(LinkAnnotation.Clickable("gl:" + r.optString("gl"), TextLinkStyles(st.merge(SpanStyle(textDecoration = TextDecoration.Underline)))) { open("gl:" + r.optString("gl")) }) { append(t) }
            else -> withStyle(st) { append(t) }
        }
    }
}

private fun evColor(kind: String, p: ColorScheme): Color = when (kind) {
    "doc", "con" -> p.secondary
    "dis", "unc" -> p.primary
    else -> p.onSurfaceVariant
}

private inline fun AnnotatedString.Builder.link(hash: String, p: ColorScheme, noinline open: (String) -> Unit, body: AnnotatedString.Builder.() -> Unit) {
    if (hash.isEmpty() || hash.startsWith("fn")) { body(); return }
    withLink(LinkAnnotation.Clickable(hash, TextLinkStyles(SpanStyle(color = p.primary))) { open(hash) }) { body() }
}

/** The glossary: a term, its definition and the episode that tells its story (assets/glossary.json, in the app's language). */
object Glossary {
    /** A row of the verification register (native/REG.json), in the glossary card's shape: [title, text, episode]. */
    fun register(c: android.content.Context, id: String): JSONArray? = try { JSONObject(Widgets.asset(c, "native/REG.json")).let { it.optJSONObject(L10n.lang(c)) ?: it.getJSONObject("en") }.optJSONArray(id) } catch (_: Exception) { null }
    // a translated row carries its English term last, so links (by English term) find it
    fun entry(c: android.content.Context, term: String): JSONArray? {
        val g = Widgets.glossary(c)
        return (0 until g.length()).map { g.getJSONArray(it) }.firstOrNull { r -> listOf(r.optString(0), r.optString(3)).any { it.equals(term, true) || it.replace(' ', '-').equals(term, true) } }
    }
}

@Composable
private fun GlossaryCard(g: JSONArray, close: () -> Unit, open: (String) -> Unit) {
    val ep = g.optString(2)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = close,
        title = { Text(g.optString(0)) },
        text = { Text(g.optString(1), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = close) { Text(tr("Close")) } },
        dismissButton = if (ep.isEmpty()) null else ({ androidx.compose.material3.TextButton(onClick = { open(ep) }) { Text(tr("Read the episode")) } }),
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

/** A page script drawn natively (build_native.py's WIDGETS). */
@Composable
private fun Widget(name: String, open: (String) -> Unit) {
    when (name) {
        // which traditions are shown, so two or three can be compared (js/traditions.js, hcc.trf {trad: true} for those hidden)
        "trfilter" -> { val c = LocalContext.current; val off = Trf.off(c)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("catholic" to "Catholic", "orthodox" to "Orthodox", "lutheran" to "Lutheran", "reformed" to "Reformed", "anglican" to "Anglican", "baptist" to "Baptist", "methodist" to "Methodist")
                    .forEach { (k, l) -> item { Chip(tr(l), k !in off) { Trf.toggle(c, k) } } } } }
        "hxfilter" -> {
            val f = LocalHx.current; val (th, era, live) = f.value
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pick("Subject", listOf("god" to "God and the Trinity", "christ" to "Christ", "grace" to "Sin and grace", "church" to "Church and sacraments", "scripture" to "Scripture and revelation",
                    "dualism" to "Matter and dualism", "images" to "Images").map { it.first to tr(it.second) }, th, "All subjects") { f.value = Triple(it, era, live) }
                Pick("Period", listOf("1" to "To 300", "2" to "300–800", "3" to "800–1500", "4" to "After 1500").map { it.first to tr(it.second) }, era, "All periods") { f.value = Triple(th, it, live) }
                Chip(tr("Something like it today"), live) { f.value = Triple(th, era, !live) }
            }
        }
        // today's Maronite celebration and readings, the next Sunday's, and this year's seasons (js/maronite.js)
        "maronite" -> {
            val c = LocalContext.current; val p = MaterialTheme.colorScheme; val ty = MaterialTheme.typography
            val today = remember { OfficeCal.today() }
            val days = remember { listOfNotNull(Lect.day(c, "maro", today)?.let { "Today" to (today to it) },
                (1..7).map { today + it }.firstOrNull { OfficeCal.dow(it) == 0 }?.let { d -> Lect.day(c, "maro", d)?.let { "Next Sunday" to (d to it) } }) }
            val seasons = remember { Lect.maroSeasons(c, OfficeCal.ymd(today)[0]) }
            val fmt = { d: Int -> OfficeCal.ymd(d).let { java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(Feasts.date(it[0], it[1], it[2]).time) } }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (days.isEmpty()) Text(tr("The Maronite calendar data covers 2023 to 2040."), style = ty.bodyMedium, color = p.onSurfaceVariant)
                days.forEach { (l, x) -> val (d, day) = x; Card(onClick = { open("ref-readings~maro") }) {
                    Text(tr(l).uppercase() + " · " + fmt(d), style = ty.labelMedium, color = p.onSurfaceVariant)
                    Text(day.title.ifEmpty { "—" }, style = ty.titleMedium); day.meta.firstOrNull()?.let { Text(it, style = ty.bodySmall, color = p.primary) }
                    day.rows.forEach { (k, r) -> Text("$k: $r", style = ty.bodyMedium) }
                    if (day.also.isNotEmpty()) Text(day.alsoLabel + ": " + day.also, style = ty.bodySmall, color = p.onSurfaceVariant)
                } }
                if (seasons.isNotEmpty()) Card { Text(tr("This year's seasons"), style = ty.titleSmall)
                    seasons.forEach { (n, ds) -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Text(n, style = ty.bodyMedium, modifier = Modifier.weight(1f)); Text(ds.joinToString(", ") { fmt(it) }, style = ty.bodySmall, color = p.onSurfaceVariant) } } }
            }
        }
        "easter" -> {
            val p = MaterialTheme.colorScheme
            var y by remember { mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)) }
            val fmt = { d: IntArray -> java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(Feasts.date(y, d[0], d[1]).time) }
            val w = Feasts.westernEaster(y); val o = Feasts.orthodoxEaster(y)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip("← ${y - 1}", false) { y-- }
                    Text("$y", style = MaterialTheme.typography.titleLarge)
                    Chip("${y + 1} →", false) { y++ }
                }
                Text(tr("Western Easter: ") + fmt(w), style = MaterialTheme.typography.bodyLarge)
                Text(tr("Orthodox Pascha: ") + fmt(o), style = MaterialTheme.typography.bodyLarge)
                if (w.contentEquals(o)) Text(tr("This year the churches keep Easter on the same day."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
    }
}

/** The glossary as a list: every term, its definition and its episode. */
@Composable
fun GlossaryScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val all = remember { Widgets.glossary(c).let { g -> (0 until g.length()).map { g.getJSONArray(it) } } }
    ToolList("Glossary", "Find a term", "No term by that name.", all, { it.optString(0) }, { it.optString(0) + " " + it.optString(1) }, { "" }, close) { g ->
        val ep = g.optString(2)
        Column(Modifier.fillMaxWidth().then(if (ep.isNotEmpty()) Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) { open(ep) } else Modifier)
            .padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text(g.optString(0), style = MaterialTheme.typography.titleLarge)
            Text(g.optString(1), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            if (ep.isNotEmpty()) Text(Titles.of(c, ep) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary)
        }
    }
}

/** A floor plan from the page's SVG (build_native.py 'plan'): walls, colonnades, altars, numbered places, styled as explore.css styles them. */
@Composable
private fun FloorPlan(b: JSONObject) {
    val p = MaterialTheme.colorScheme
    val vb = b.getJSONArray("vb").let { a -> FloatArray(4) { a.getDouble(it).toFloat() } }
    val shapes = remember(b) { b.getJSONArray("shapes").let { a -> (0 until a.length()).map { a.getJSONArray(it) } } }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val gold = Color(0xFFB08A2E); val ink = p.onSurface; val muted = p.onSurfaceVariant; val rubric = p.primary
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().aspectRatio(vb[2] / vb[3]).semantics { contentDescription = b.optString("label") }) {
        val k = size.width / vb[2]
        fun f(o: JSONObject, n: String) = o.optString(n).toFloatOrNull() ?: 0f
        fun xy(o: JSONObject, x: String, y: String) = androidx.compose.ui.geometry.Offset((f(o, x) - vb[0]) * k, (f(o, y) - vb[1]) * k)
        for (s in shapes) {
            val tag = s.getString(0); val cls = s.getString(1); val a = s.getJSONObject(2); val text = s.getString(3)
            val dashed = cls == "fp-c" || cls == "dash"
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = when (cls) { "fp-s" -> 3f; "fp-c", "dash" -> .8f; else -> 1.6f } * k,
                pathEffect = if (dashed) androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3 * k, 3 * k)) else null)
            val line = when (cls) { "fp-s" -> rubric; "fp-c", "dash" -> muted; else -> ink }
            when (tag) {
                "rect" -> { val tl = xy(a, "x", "y"); val sz = androidx.compose.ui.geometry.Size(f(a, "width") * k, f(a, "height") * k)
                    if (cls == "fp-d") drawRect(gold, tl, sz) else { if (cls == "fp-w") drawRect(ink.copy(alpha = .05f), tl, sz); drawRect(line, tl, sz, style = stroke) } }
                "circle" -> { val o = xy(a, "cx", "cy"); val r = f(a, "r") * k
                    when (cls) {
                        "fp-n" -> { drawCircle(rubric, r, o); drawCircle(p.surface, r, o, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * k)) }
                        "fp-d" -> drawCircle(gold, r, o)
                        "fp-ch" -> { drawCircle(ink.copy(alpha = .05f), r, o); drawCircle(ink, r, o, style = androidx.compose.ui.graphics.drawscope.Stroke(1.4f * k)) }
                        else -> drawCircle(line, r, o, style = stroke)
                    } }
                "path" -> withTransform({ translate(-vb[0] * k, -vb[1] * k); scale(k, k, androidx.compose.ui.geometry.Offset.Zero) }) {
                    drawPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString(a.optString("d")).toPath(), line,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke.width / k, pathEffect = if (dashed) androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3f, 3f)) else null)) }
                "line" -> drawLine(line, xy(a, "x1", "y1"), xy(a, "x2", "y2"), stroke.width, pathEffect = stroke.pathEffect)
                "text" -> if (text.isNotEmpty()) {
                    val st = TextStyle(color = if (cls == "fp-n") Color.White else muted, fontSize = (9 * k / density).sp, fontWeight = FontWeight.Bold)
                    val m = measurer.measure(text, st); val o = xy(a, "x", "y")
                    // the page anchors numbers at their middle and the compass at its end, on the baseline
                    val x = if (cls == "fp-e") o.x - m.size.width else o.x - m.size.width / 2
                    drawText(m, topLeft = androidx.compose.ui.geometry.Offset(x, o.y - m.firstBaseline))
                }
            }
        }
    }
}


/** "Go further" at the end of a page (js/discover.js goFurther): the people in it, where the Church was then, the period on the
 *  timeline, and the tools that go with its topics (or, for a reference page, with the page). */
private fun further(c: android.content.Context, id: String, page: JSONObject, all: List<JSONObject>): JSONObject? {
    val isEp = Series.episode(c, id) != null
    if (!isEp && !Regex("^ref-|^bible-").containsMatchIn(id)) return null
    val F = try { JSONObject(Widgets.asset(c, "native/FEATURES.json")) } catch (_: Exception) { return null }
    val list = F.optJSONArray("list") ?: JSONArray(); val byId = (0 until list.length()).associate { list.getJSONArray(it).let { r -> r.getString(0) to r } }
    val ids = LinkedHashSet<String>()
    if (isEp) page.optJSONArray("topics")?.let { t -> for (i in 0 until t.length()) F.optJSONObject("topic")?.optJSONArray(t.getString(i))?.let { a -> for (j in 0 until a.length()) ids += a.getString(j) } }
    else F.optJSONObject("related")?.optJSONArray(id)?.let { a -> for (j in 0 until a.length()) ids += a.getString(j) }
    val links = ids.filter { it != id }.mapNotNull { k -> byId[k]?.let { r -> JSONArray().put(Features.go(k) ?: k).put(r.getString(2)).put(r.getString(3)) } }.take(5)
    val out = JSONObject().put("t", "further")
    if (isEp) {
        all.firstOrNull { it.optString("t") == "cast" }?.optJSONArray("people")?.let { pp -> out.put("people", JSONArray((0 until minOf(10, pp.length())).map { pp.getJSONObject(it).let { x -> JSONArray().put(x.optString("id")).put(x.optString("name")) } })) }
        val yr = Regex("-?\\d+").find(page.optString("period").replace("BC", "-"))?.value?.toIntOrNull()
        out.put("go", JSONArray(listOfNotNull(yr?.takeIf { it >= 30 }?.let { JSONArray().put("ref-spread~${minOf(2000, it)}").put(L10n.tr(c, "Where the Church was in") + " $it") }, JSONArray().put("ref-zoom").put(L10n.tr(c, "This period on the timeline")))))
    }
    if (links.isNotEmpty()) out.put("links", JSONArray(links))
    return if (out.length() > 1) out else null
}

/** The page's ⋯: cite it, share it, save it as Word or PDF (js/cite.js, print.js, docx.js). */
@Composable
private fun PageMenu(id: String, ep: Series.Episode?, blocks: List<JSONObject>) {
    val c = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var citing by remember { mutableStateOf(false) }
    val title = ep?.title ?: blocks.firstOrNull { it.optString("t") == "h" }?.optJSONArray("runs")?.let { a -> (0 until a.length()).joinToString("") { a.getJSONObject(it).optString("text") } } ?: Titles.of(c, id)
    val part = ep?.let { e -> Series.season(c, e.season)?.let { "${it.label}: ${it.title}" } }.orEmpty()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun save(kind: String) = scope.launch { val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { val body = Export.text(blocks)
        if (kind == "docx") Export.docx(c, title, part, body) else Export.pdf(c, title, part, body) }
        Export.share(c, f, if (kind == "docx") "application/vnd.openxmlformats-officedocument.wordprocessingml.document" else "application/pdf", title) }
    Box {
        Text("⋯", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { menu = true }.padding(horizontal = 12.dp, vertical = 4.dp))
        androidx.compose.material3.DropdownMenu(menu, { menu = false }) {
            listOf("Cite this page" to { citing = true },
                "Share" to { c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_SUBJECT, title)
                    .putExtra(android.content.Intent.EXTRA_TEXT, "$title — ${Export.SITE}\n${Export.WEB}#$id"), null)) },
                "Save as Word" to { save("docx"); Unit }, "Save as PDF or print" to { save("pdf"); Unit }).forEach { (l, f) ->
                androidx.compose.material3.DropdownMenuItem(text = { Text(tr(l)) }, onClick = { menu = false; f() }) }
        }
    }
    if (citing) {
        val cm = androidx.compose.ui.platform.LocalClipboardManager.current
        androidx.compose.material3.AlertDialog(onDismissRequest = { citing = false }, confirmButton = { androidx.compose.material3.TextButton({ citing = false }) { Text(tr("Done")) } },
            title = { Text(tr("Cite this page")) }, text = { Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Export.cite(title, part, id).forEach { (k, v) -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text(k, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text(tr("Copy"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(role = Role.Button) {
                            cm.setText(androidx.compose.ui.text.AnnotatedString(v)); android.widget.Toast.makeText(c, L10n.tr(c, "Copied"), android.widget.Toast.LENGTH_SHORT).show() }.padding(6.dp)) }
                    Text(v, style = MaterialTheme.typography.bodySmall.copy(fontFamily = if (k == "BibTeX") androidx.compose.ui.text.font.FontFamily.Monospace else null)) } }
            } })
    }
}
