package org.hcc.history

import android.content.Context
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
        item(key = "head") {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(tr("Library"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                    SearchPill(search)
                }
                Text(tr("The series, and reference tools grouped by the question you are asking: who, when, where, what the churches teach, and the sources themselves."),
                    style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
        stickyHeader(key = "tabs") {
            val row = androidx.compose.foundation.lazy.rememberLazyListState()
            androidx.compose.runtime.LaunchedEffect(at.value) { row.animateScrollToItem((at.value - 1).coerceAtLeast(0)) }
            LazyRow(Modifier.fillMaxWidth().background(p.background), state = row, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.size) { i -> Chip(sections[i], i == at.value) { scope.launch { state.animateScrollToItem(i + 2) } } }
            }
        }
        item(key = "series") {
            Column(Modifier.padding(top = 12.dp)) {
                Text(tr("The Series"), style = MaterialTheme.typography.titleLarge.copy(fontSize = androidx.compose.ui.unit.TextUnit(26f, androidx.compose.ui.unit.TextUnitType.Sp)), modifier = Modifier.padding(horizontal = 20.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(seasons, key = { it.id }) { s -> Cover(s) { open(s.id) } }
                }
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
fun SeasonScreen(id: String, openEpisode: (String) -> Unit, close: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val s = remember(id) { Series.season(c, id) } ?: return
    val watched = remember { Series.watched(c) }
    val next = s.episodes.firstOrNull { (watched[it.id]?.first ?: 0.0) < 0.9 } ?: s.episodes.firstOrNull()
    LazyColumn(Modifier.fillMaxSize().background(p.background), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            if (s.img.isEmpty()) BackLink(close = close, modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp))
            else Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).shared("season-${s.id}").background(p.surfaceContainerHigh)) {
                assetImage("img/${s.img}.webp", 1)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                BackLink(close = close, modifier = Modifier.statusBarsPadding().padding(12.dp)
                    .background(p.background.copy(alpha = .85f), RoundedCornerShape(50)).padding(horizontal = 12.dp))
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text((s.label + if (s.period.isNotEmpty()) " · " + s.period else "").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(s.title, style = MaterialTheme.typography.displaySmall)
                Text("${s.episodes.size} episodes · ${s.episodes.sumOf { it.min }} min", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                if (s.intro.isNotEmpty()) Text(s.intro, style = MaterialTheme.typography.bodyLarge)
                next?.let { e -> Pill((if ((watched[e.id]?.first ?: 0.0) > 0) "Continue: " else "Play: ") + e.title, Modifier.fillMaxWidth().padding(top = 8.dp)) { openEpisode(e.id) } }
            }
        }
        items(s.episodes, key = { it.id }) { e ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { openEpisode(e.id) }.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.width(112.dp).aspectRatio(4f / 3f).shared("ep-${e.id}").clip(RoundedCornerShape(12.dp)).background(p.surfaceContainerHigh)) {
                    assetImage("img/${e.img}.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    val w = watched[e.id]?.first ?: 0.0
                    if (w > 0) Box(Modifier.align(androidx.compose.ui.Alignment.BottomStart).fillMaxWidth().padding(6.dp)) { Progress(w) }
                }
                Column(Modifier.weight(1f)) {
                    Text(e.label + " · " + e.min + " min", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                    Text(e.title, style = MaterialTheme.typography.titleMedium)
                    Text(e.synopsis, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
