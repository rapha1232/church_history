package org.hcc.history

import android.content.Context
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/**
 * The Series for the native screens: assets/native/ (scripts/prepare_assets.py), built from src/data/SEASONS.json,
 * EP.json and every episode page (scripts/build_native.py).
 */
object Series {
    data class Episode(val id: String, val season: String, val title: String, val label: String, val min: Int, val img: String, val synopsis: String)
    data class Season(val id: String, val label: String, val title: String, val episodes: List<Episode>, val period: String = "", val intro: String = "", val img: String = "")

    private var seasons: List<Season>? = null
    private var byId: Map<String, Episode> = emptyMap()
    private var lang = ""

    /** The series in the reader's language: titles, synopses and season intros from the page's translations. */
    @Synchronized fun seasons(c: Context): List<Season> = seasons?.takeIf { lang == L10n.lang(c) } ?: run {
        lang = L10n.lang(c)
        val ep = try { JSONObject(Widgets.asset(c, "native/EP.json")) } catch (_: Exception) { JSONObject() }
        val all = HashMap<String, Episode>()
        for (id in ep.keys()) ep.getJSONObject(id).let { all[id] = Episode(id, it.optString("s"), L10n.row(c, "ep", id)?.optString(0) ?: it.optString("t"), it.optString("g"), it.optInt("m"), it.optString("i"), L10n.row(c, "ep", id)?.optString(1) ?: it.optString("y")) }
        byId = all
        val se = try { JSONArray(Widgets.asset(c, "native/SEASONS.json")) } catch (_: Exception) { JSONArray() }
        (0 until se.length()).map { se.getJSONObject(it) }.filter { it.optString("id").startsWith("vol-") }.map { s ->
            val e = s.optJSONArray("e") ?: JSONArray()
            val tr = L10n.row(c, "se", s.getString("id"))
            Season(s.getString("id"), s.optString("l"), tr?.optString(0) ?: s.optString("t"), (0 until e.length()).mapNotNull { all[e.getString(it)] }, s.optString("k"), tr?.optString(1) ?: s.optString("y"), s.optString("i"))
        }.also { seasons = it }
    }

    fun episode(c: Context, id: String): Episode? { seasons(c); return byId[id] }
    fun season(c: Context, id: String): Season? = seasons(c).firstOrNull { it.id == id }
    /** A page's blocks, translated whole where the page has a translation (native/pages/<lang>/), else in English. */
    fun page(c: Context, id: String): JSONObject? = L10n.lang(c).let { l -> (if (l == "en") "" else Widgets.asset(c, "native/pages/$l/$id.json")).ifEmpty { Widgets.asset(c, "native/pages/$id.json") } }
        .let { try { JSONObject(it) } catch (_: Exception) { null } }

    /** How far the reader got in each episode, 0..1, and when: the page's own record (hcc.watch) and the native one. */
    fun watched(c: Context): Map<String, Pair<Double, Long>> {
        val out = HashMap<String, Pair<Double, Long>>()
        Reader.obj(c, "hcc.watch")?.let { w -> for (k in w.keys()) w.optJSONObject(k)?.let { out[k] = it.optDouble("p", 0.0) to it.optLong("t", 0) } }
        val p = c.getSharedPreferences("watch", Context.MODE_PRIVATE)
        for ((k, v) in p.all) (v as? String)?.split(',')?.let { a -> val t = a[1].toLong(); if (t > (out[k]?.second ?: 0)) out[k] = a[0].toDouble() to t }
        return out
    }

    fun setWatched(c: Context, id: String, p: Double) {
        val old = watched(c)[id]?.first ?: 0.0
        c.getSharedPreferences("watch", Context.MODE_PRIVATE).edit().putString(id, "${maxOf(old, p)},${System.currentTimeMillis()}").apply()
    }

    /** The episode to continue: the latest one started and not finished, as the page picks it (js/home-nav.js). */
    fun continueId(c: Context): String? = watched(c).filter { it.value.first in 0.02..0.95 && byId.containsKey(it.key) }.maxByOrNull { it.value.second }?.key
}

/** Library as on the page (js/navigation-studies.js LIB): the series, then the reference shelf grouped by the question you are asking. */
private val LIB = listOf(
    "Who?" to listOf("ref-people", "ref-writers", "ref-succession", "ref-tree", "ref-churches"),
    "When?" to listOf("ref-zoom", "ref-timeline", "ref-otd", "ref-councils", "ref-easter"),
    "Where?" to listOf("ref-atlas", "ref-spread", "ref-places", "ref-councilmap", "bible-maps"),
    "What do the churches teach?" to listOf("ref-traditions", "ref-doctrines", "ref-compare", "ref-heresies", "ref-debates", "ref-controversies", "ref-myths", "ref-glossary"),
    "Read the sources" to listOf("ref-fathers", "ref-texts", "ref-docs", "ref-originals", "ref-sidebyside", "ref-bib"),
    "Worship and art" to listOf("ref-rites", "ref-maronite", "ref-buildings", "ref-icons", "ref-gallery", "ref-images"),
    "Bible companions" to listOf("bible-dcnt", "bible-canon", "bible-arcs"),
    "About this app" to listOf("method", "ref-charter", "ref-register", "ref-report", "ref-tools"),
)
/** Each group's cover (js/polish.js LIBART). */
private val LIBART = mapOf("Who?" to "i1acc8a938", "When?" to "ib10328d5d", "Where?" to "m359608290", "What do the churches teach?" to "i1db3819e1",
    "Read the sources" to "iea78a9984", "Worship and art" to "i5114db7cc", "Bible companions" to "id20767e6e")

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(openEpisode: (String) -> Unit, open: (String) -> Unit, search: () -> Unit = {}) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val seasons = remember { Series.seasons(c) }
    val cont = remember { Series.continueId(c)?.let { Series.episode(c, it) } }
    // every native tool has a place: those the page's groups leave out go under "More tools"
    val groups = remember { LIB.map { (g, ids) -> g to ids }.let { gs -> val placed = gs.flatMap { it.second }.toSet()
        gs + ("More tools" to TOOLS.keys.filter { it !in placed && it !in YOU_TOOLS && it !in PRAY_TOOLS }) }.filter { it.second.isNotEmpty() } }
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val sections = listOf("The Series") + groups.map { it.first }
    // the list's items: 0 header, 1 the tabs, 2 the series, then one per group
    val at = androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { (state.firstVisibleItemIndex - 2).coerceIn(0, sections.size - 1) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), state = state, contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "head") { Column {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(tr("Explore"), style = MaterialTheme.typography.displayMedium)
                // a search field that opens search everywhere (Figma: Explore)
                Row(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp)).background(p.surfaceContainer).tap(shape = RoundedCornerShape(24.dp), onClick = search)
                    .padding(horizontal = 16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.Icon(Icons.search, contentDescription = null, tint = p.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text(tr("Search people, councils, verses…"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                }
            }
            // Figma 12: the season you are in, as a hero card
            val hs = cont?.let { e -> seasons.firstOrNull { s -> s.episodes.any { it.id == e.id } } } ?: seasons.firstOrNull()
            if (hs != null) {
                val w = remember { Series.watched(c) }
                val done = hs.episodes.count { (w[it.id]?.first ?: 0.0) >= 0.9 }
                Box(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).fillMaxWidth().height(260.dp).appear().clip(RoundedCornerShape(28.dp)).background(p.surfaceContainerHigh)
                    .tap(shape = RoundedCornerShape(28.dp)) { open(hs.id) }) {
                    assetImage("img/${hs.img}.webp", 2)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(.35f to androidx.compose.ui.graphics.Color.Transparent, 1f to androidx.compose.ui.graphics.Color.Black.copy(.85f))))
                    Column(Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Eyebrow(tr("The Series") + " · " + hs.label, color = androidx.compose.ui.graphics.Color(0xFFEBD3A0))
                        Text(hs.title, style = MaterialTheme.typography.headlineLarge, color = androidx.compose.ui.graphics.Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.width(120.dp)) { Progress(done.toDouble() / hs.episodes.size.coerceAtLeast(1)) }
                            Text("$done / ${hs.episodes.size} " + tr("episodes"), style = caption, color = androidx.compose.ui.graphics.Color.White.copy(.8f))
                        }
                    }
                }
            }
            SectionHeader(tr("The Series"), tr("All"), Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp)) { scope.launch { state.animateScrollToItem(2) } }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(seasons, key = { it.id }) { s -> Cover(s) { open(s.id) } }
            }
            // Figma 12 "Ways in": the eight ways into the history, as icon cards
            SectionHeader(tr("Ways in"), modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("ref-timeline" to Icons.timeline, "ref-people" to Icons.people, "ref-places" to Icons.map, "ref-doctrines" to Icons.church,
                    "ref-fathers" to Icons.book, "ref-calendar" to Icons.calendar, "ref-spread" to Icons.globe, "ref-glossary" to Icons.quote)
                    .chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { (id, ic) -> WayIn(Titles.of(c, id), TOOLS[id]?.first?.let { tr(it) } ?: Titles.lede(c, id), ic, Modifier.weight(1f)) { open(id) } } } }
            }
        } }
        stickyHeader(key = "tabs") {
            val row = androidx.compose.foundation.lazy.rememberLazyListState()
            androidx.compose.runtime.LaunchedEffect(at.value) { row.animateScrollToItem((at.value - 1).coerceAtLeast(0)) }
            LazyRow(Modifier.fillMaxWidth().background(p.background), state = row, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.size) { i -> Chip(sections[i], i == at.value) { scope.launch { state.animateScrollToItem(i + 2) } } }
            }
        }
        item(key = "series") {
            Column(Modifier.padding(top = 12.dp)) {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    Card {
                        val e = cont ?: seasons.firstOrNull()?.episodes?.firstOrNull()
                        if (e != null) Go(if (cont != null) "Continue" else "Start the story", e.title) { openEpisode(e.id) }
                    }
                }
            }
        }
        items(groups, key = { it.first }) { (g, ids) ->
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 28.dp)) {
                LIBART[g]?.let { img -> Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(20.dp)).background(p.surfaceContainerHigh)) {
                    assetImage("img/$img.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                } }
                Text(tr(g), style = MaterialTheme.typography.titleLarge.copy(fontSize = androidx.compose.ui.unit.TextUnit(26f, androidx.compose.ui.unit.TextUnitType.Sp)), modifier = Modifier.padding(top = 12.dp, bottom = 10.dp))
                Card {
                    ids.forEachIndexed { i, id ->
                        if (i > 0) androidx.compose.material3.HorizontalDivider(color = p.onSurface.copy(.08f))
                        Go(Titles.of(c, id), (TOOLS[id]?.first?.let { tr(it) } ?: Titles.lede(c, id))) { open(id) }
                    }
                }
            }
        }
    }
}

/** A tool as a picture with its name over a dark fade (Figma: Pray and Explore tiles). */
@Composable
internal fun Tile(title: String, img: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.height(112.dp).appear().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).tap(shape = RoundedCornerShape(18.dp), onClick = onClick)) {
        assetImage("img/$img.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to androidx.compose.ui.graphics.Color.Black.copy(.05f), 1f to androidx.compose.ui.graphics.Color.Black.copy(.78f))))
        Text(tr(title), style = MaterialTheme.typography.titleMedium, color = androidx.compose.ui.graphics.Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(12.dp))
    }
}

/** A way into the history: an icon tile, its name and a line about it (Figma 12). */
@Composable
private fun WayIn(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    Column(modifier.height(148.dp).clip(RoundedCornerShape(20.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(20.dp)).tap(shape = RoundedCornerShape(20.dp), onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(p.primaryContainer), contentAlignment = androidx.compose.ui.Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, Modifier.size(22.dp), tint = p.primary)
        }
        Text(tr(title), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, style = caption, color = p.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** A row that opens something: title, a line about it, and a chevron. */
@Composable
internal fun Go(title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(12.dp), onClick = onClick).padding(vertical = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tr(title), style = MaterialTheme.typography.titleMedium)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp))
    }
}

/** A season's cover on the series shelf. */
@Composable
private fun Cover(s: Series.Season, onClick: () -> Unit) {
    Column(Modifier.width(150.dp).appear().tap(shape = RoundedCornerShape(16.dp), onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f).shared("season-${s.id}").clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            assetImage("img/${s.img}.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        }
        Text(s.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun Progress(f: Double) {
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f.toFloat().coerceIn(0f, 1f)).background(MaterialTheme.colorScheme.primary))
    }
}

/** A season's own page: cover, dates, introduction, a play button and its episodes with your progress. */
@Composable
fun SeasonScreen(id: String, openEpisode: (String) -> Unit, close: () -> Unit, open: (String) -> Unit = {}) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val s = remember(id) { Series.season(c, id) } ?: return
    val watched = remember { Series.watched(c) }
    val next = s.episodes.firstOrNull { (watched[it.id]?.first ?: 0.0) < 0.9 } ?: s.episodes.firstOrNull()
    var tab by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    val eids = remember(id) { s.episodes.map { it.id }.toSet() }
    // who, where and from which books: everyone and everywhere the season's episodes name, and the works its episodes cite
    val people = remember(id) { People.all(c).let { o -> o.keys().asSequence().map { it to o.getJSONObject(it) }.filter { (_, v) -> v.optJSONArray("ep")?.let { a -> (0 until a.length()).any { a.getString(it) in eids } } == true }.sortedBy { it.second.optInt("b", 9999) }.toList() } }
    val places = remember(id) { try { JSONObject(Widgets.asset(c, "native/PLACES.json")).getJSONObject("places") } catch (_: Exception) { JSONObject() }.let { o -> o.keys().asSequence().map { it to o.getJSONObject(it) }
        .filter { (_, v) -> v.optJSONArray("ep")?.let { a -> (0 until a.length()).any { a.optJSONArray(it)?.optString(0) in eids } } == true }.sortedBy { it.second.optString("n") }.toList() } }
    val sources = remember(id) { s.episodes.flatMap { e -> Series.page(c, e.id)?.optJSONArray("blocks")?.let { bl -> (0 until bl.length()).mapNotNull { bl.optJSONObject(it) }.filter { it.optString("t") == "sources" }
        .flatMap { b -> b.optJSONArray("bib")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("text")?.takeIf { t -> t.isNotEmpty() }?.let { t -> t to e.id } } }.orEmpty() } }.orEmpty() }.distinctBy { it.first }.sortedBy { it.first } }
    // Figma 13: full-bleed picture with the title over it, Continue, the introduction, then the episodes
    LazyColumn(Modifier.fillMaxSize().background(p.background), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(440.dp).shared("season-${s.id}").background(p.surfaceContainerHigh)) {
                if (s.img.isNotEmpty()) assetImage("img/${s.img}.webp", 1)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to androidx.compose.ui.graphics.Color.Black.copy(.35f), .3f to androidx.compose.ui.graphics.Color.Transparent, .6f to androidx.compose.ui.graphics.Color.Transparent, 1f to p.background)))
                IconBtn(Icons.back, tr("Back"), glass = true, modifier = Modifier.statusBarsPadding().padding(16.dp), onClick = close)
                Column(Modifier.align(androidx.compose.ui.Alignment.BottomStart).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Eyebrow((s.label + if (s.period.isNotEmpty()) " · " + s.period else ""), color = p.primary)
                    Text(s.title, style = MaterialTheme.typography.displaySmall)
                    Text("${s.episodes.size} " + tr("episodes") + " · ${s.episodes.sumOf { it.min }} min", style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                next?.let { e -> Btn(tr(if ((watched[e.id]?.first ?: 0.0) > 0) "Continue" else "Play") + " · " + e.title, icon = Icons.play, modifier = Modifier.fillMaxWidth()) { openEpisode(e.id) } }
                if (s.intro.isNotEmpty()) Text(s.intro, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                // Figma 13: Episodes, People, Places, Sources as a segmented control
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(999.dp)).padding(4.dp)) {
                    listOf("Episodes", "People", "Places", "Sources").forEachIndexed { i, l ->
                        Text(tr(l), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = if (tab == i) p.onSurface else p.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(999.dp)).background(if (tab == i) p.surfaceContainerHigh else androidx.compose.ui.graphics.Color.Transparent).tap(shape = RoundedCornerShape(999.dp)) { tab = i }.padding(vertical = 10.dp))
                    }
                }
            }
        }
        when (tab) {
            1 -> items(people, key = { it.first }) { (id, o) -> Box(Modifier.padding(horizontal = 16.dp)) { ListRow(o.optString("name"), o.optString("d"), Icons.people, o.optString("img").ifEmpty { null }) { open(id) } } }
            2 -> items(places, key = { it.first }) { (id, o) -> Box(Modifier.padding(horizontal = 16.dp)) { ListRow(o.optString("n"), o.optJSONArray("t")?.optJSONArray(0)?.optString(0).orEmpty(), Icons.map) { open("ref-places~$id") } } }
            3 -> items(sources) { (t, ep) -> Box(Modifier.padding(horizontal = 16.dp)) { ListRow(t, Series.episode(c, ep)?.let { it.label + " · " + it.title }.orEmpty(), Icons.book) { openEpisode(ep) } } }
        }
        if (tab == 0) items(s.episodes, key = { it.id }) { e ->
            val w = watched[e.id]?.first ?: 0.0
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { openEpisode(e.id) }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(64.dp).shared("ep-${e.id}").clip(RoundedCornerShape(14.dp)).background(p.surfaceContainerHigh), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    assetImage("img/${e.img}.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    if (w >= .9) { Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(.45f))); androidx.compose.material3.Icon(Icons.check, tr("Read"), tint = androidx.compose.ui.graphics.Color.White) }
                }
                Column(Modifier.weight(1f)) {
                    Text(e.label + " · " + e.min + " min", style = caption, color = p.onSurfaceVariant)
                    Text(e.title, style = MaterialTheme.typography.titleMedium)
                    if (w in .02..0.9) Box(Modifier.padding(top = 6.dp)) { Progress(w) }
                }
                androidx.compose.material3.Icon(Icons.chevron, null, Modifier.size(18.dp), tint = p.onSurfaceVariant)
            }
        }
    }
}
