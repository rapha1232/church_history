package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

/** The prayer book (src/data/PRAYERS.json, shipped in assets/native): themes, traditions and 146 prayers. */
object Prayers {
    data class Prayer(val id: String, val title: String, val trad: String, val themes: List<String>, val src: String, val note: String, val text: String, val ref: String)

    private var data: JSONObject? = null
    @Synchronized private fun data(c: Context) = data ?: (try { JSONObject(Widgets.asset(c, "native/PRAYERS.json")) } catch (_: Exception) { JSONObject() }).also { data = it }

    private fun pairs(c: Context, key: String): List<Pair<String, String>> =
        data(c).optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r -> r.getString(0) to L10n.tr(c, r.getString(1)) } } } ?: emptyList()
    fun themes(c: Context) = pairs(c, "themes")
    fun trads(c: Context) = pairs(c, "trads").toMap()

    private var cached: Pair<String, List<Prayer>>? = null
    @Synchronized fun list(c: Context): List<Prayer> = L10n.lang(c).let { l -> cached?.takeIf { it.first == l }?.second ?: load(c).also { cached = l to it } }
    private fun load(c: Context): List<Prayer> = data(c).optJSONArray("list")?.let { a ->
        (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            val th = o.optJSONArray("th") ?: JSONArray()
            val r = L10n.row(c, "prx", o.getString("id"))   // the prayer in the reader's language, where the page has it
            Prayer(o.getString("id"), r?.optString(0) ?: o.optString("t"), o.optString("tr"), (0 until th.length()).map { th.getString(it) }, r?.optString(1) ?: o.optString("src"), r?.optString(2) ?: o.optString("n"), r?.optString(3) ?: o.optString("x"), o.optString("r"))
        }
    } ?: emptyList()

    /** The theme of the hour and the prayer for it, chosen as the page does (js/prayers.js hourTheme, forHour). */
    fun hourTheme(h: Int) = when { h < 5 -> "night"; h < 11 -> "morning"; h < 14 -> "midday"; h < 21 -> "evening"; else -> "night" }

    /** Days since 1970 for today's date, as js/util.js dayNo(). */
    fun dayNo(): Long {
        val now = Calendar.getInstance()
        val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)) }
        return u.timeInMillis / 86_400_000L
    }

    fun forHour(c: Context): Prayer? {
        val all = list(c); val th = hourTheme(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        val l = all.filter { th in it.themes && it.text.isNotEmpty() && it.text.length < 900 }
        return if (l.isEmpty()) all.firstOrNull() else l[(dayNo() % l.size).toInt()]
    }

    /** A prayer from the Bible ("Psalm 23:1-6"), in the WEB, whose numbering the references use. */
    fun scripture(c: Context, ref: String): List<Bible.Verse>? {
        val m = Regex("^(.+) (\\d+):(\\d+)(?:-(\\d+))?$").matchEntire(ref.trim()) ?: return null
        val name = m.groupValues[1].let { if (it == "Psalm") "Psalms" else it }
        val book = Bible.editions(c).firstOrNull { it.id == "web" }?.books?.firstOrNull { it.name == name } ?: return null
        val from = m.groupValues[3].toInt(); val to = m.groupValues[4].toIntOrNull() ?: from
        return Bible.chapter(c, book, m.groupValues[2].toInt())?.filter { it.n in from..to }
    }
}

/** A prayer's text: paragraphs and lines; ℣ and ℟ for versicles and responses; [optional] passages and N. in italics. */
private fun prayerText(x: String, muted: androidx.compose.ui.graphics.Color, accent: androidx.compose.ui.graphics.Color): AnnotatedString = buildAnnotatedString {
    var optional = false
    x.split(Regex("\n\n+")).forEachIndexed { pi, par ->
        if (pi > 0) append("\n\n")
        par.split("\n").forEachIndexed { li, raw ->
            if (li > 0) append("\n")
            var l = raw
            when {
                l.startsWith("V. ") -> { withStyle(SpanStyle(color = accent)) { append("℣ ") }; l = l.drop(3) }
                l.startsWith("R. ") -> { withStyle(SpanStyle(color = accent)) { append("℟ ") }; l = l.drop(3) }
            }
            if (l.startsWith("[")) optional = true
            val style = if (optional) SpanStyle(color = muted, fontStyle = FontStyle.Italic) else SpanStyle()
            withStyle(style) {
                var i = 0
                Regex("\\bN\\.(?=[\\s,.;:]|$)").findAll(l).forEach { m -> append(l.substring(i, m.range.first)); withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = accent)) { append("N.") }; i = m.range.last + 1 }
                append(l.substring(i))
            }
            if (l.endsWith("]")) optional = false
        }
    }
}

@Composable
fun PrayScreen(open: (String) -> Unit, initial: String? = null) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val all = remember { Prayers.list(c) }
    val themes = remember { Prayers.themes(c) }
    val trads = remember { Prayers.trads(c) }
    val now = remember { Prayers.forHour(c) }
    val favs = remember { Reader.data(c).optString("hcc.prayers.fav").let { s -> try { JSONArray(s).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } } catch (_: Exception) { emptySet() } } }
    var theme by rememberSaveable { mutableStateOf("") }
    var reading by rememberSaveable { mutableStateOf(initial) }
    var calendar by rememberSaveable { mutableStateOf(false) }
    if (calendar) { androidx.activity.compose.BackHandler { calendar = false }; CalendarScreen(open) { calendar = false }; return }
    reading?.let { id -> all.firstOrNull { it.id == id }?.let { pr -> androidx.activity.compose.BackHandler { reading = null }; PrayerView(pr, trads[pr.trad] ?: "") { reading = null }; return } }
    var browse by rememberSaveable { mutableStateOf(false) }
    if (!browse) { PrayHome(all, themes, trads, now, favs, open, read = { reading = it }, calendar = { calendar = true }) { t -> theme = t; browse = true }; return }
    androidx.activity.compose.BackHandler { browse = false; theme = "" }

    var query by rememberSaveable { mutableStateOf("") }
    var trad by rememberSaveable { mutableStateOf("") }
    var saved by rememberSaveable { mutableStateOf(false) }
    val q = query.trim().lowercase()
    val shown = remember(theme, trad, saved, q) {
        all.filter { (theme.isEmpty() || theme in it.themes) && (trad.isEmpty() || it.trad == trad) && (!saved || it.id in favs) &&
            (q.isEmpty() || it.title.lowercase().contains(q) || it.src.lowercase().contains(q) || it.ref.lowercase().contains(q) || it.text.lowercase().contains(q)) }
            .sortedByDescending { it.id in favs }   // the reader's favourites first
    }
    val counts = remember { themes.associate { (id, _) -> id to all.count { id in it.themes } } }
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val toList: () -> Unit = { scope.launch { state.animateScrollToItem(3) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), state = state, contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp)) {
                BackLink(close = { browse = false; theme = "" })
                Text(tr("All prayers"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
            }
        }
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp),
                    label = { Text(tr("Search prayers")) }, placeholder = { Text("peace, healing, Psalm 23, Luther…") })
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Chip("All prayers", !saved) { saved = false } }
                    item { Chip(tr("Saved") + " · " + favs.size, saved) { saved = true; toList() } }
                }
            }
        }
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Themes").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                themes.chunked(2).forEach { row ->
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (id, label) ->
                            val on = theme == id
                            androidx.compose.foundation.layout.Row(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (on) p.onSurface else p.surfaceContainer).tap(shape = RoundedCornerShape(12.dp)) { theme = if (on) "" else id; if (!on) toList() }
                                .padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = if (on) p.surface else p.onSurface, modifier = Modifier.weight(1f))
                                Text("${counts[id] ?: 0}", style = MaterialTheme.typography.labelMedium, color = if (on) p.surface else p.onSurfaceVariant)
                            }
                        }
                        if (row.size == 1) Box(Modifier.weight(1f))
                    }
                }
                Text(tr("Traditions").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("All", trad.isEmpty()) { trad = "" }
                    trads.forEach { (id, label) -> Chip(label, trad == id) { trad = if (trad == id) "" else id; if (trad.isNotEmpty()) toList() } }
                }
            }
        }
        item {
            Text("${shown.size} " + tr("prayers"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 4.dp))
        }
        items(shown, key = { it.id }) { pr ->
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { reading = pr.id }.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text((trads[pr.trad] ?: "").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text((if (pr.id in favs) "★ " else "") + pr.title, style = MaterialTheme.typography.titleLarge)
                Text(pr.text.replace(Regex("[*_]"), "").lineSequence().firstOrNull { it.isNotBlank() } ?: "", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}

/** Pray's front page, short and swipeable (in the manner of prayer apps such as Hallow): the prayer for now, your practices,
 *  shelves of prayers and needs, and everything else one tap away in All prayers. */
@Composable
private fun PrayHome(all: List<Prayers.Prayer>, themes: List<Pair<String, String>>, trads: Map<String, String>, now: Prayers.Prayer?, favs: Set<String>,
                     open: (String) -> Unit, read: (String) -> Unit, calendar: () -> Unit, browse: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val hour = Prayers.hourTheme(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    val label = themes.toMap()
    fun of(t: String) = all.filter { t in it.themes && it.text.isNotEmpty() }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item(key = "head") {
            androidx.compose.foundation.layout.Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Pray"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                SearchPill { browse("") }
            }
        }
        if (now != null) item(key = "now") {
            // the prayer for now, as a large picture card
            val img = mapOf("morning" to "i1be427aa1", "midday" to "ic9bdfaaf4", "evening" to "i6b5c73800").getOrElse(hour) { "i4a3aaf7ef" }
            Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(260.dp).clip(RoundedCornerShape(24.dp)).background(p.surfaceContainerHigh)
                .tap(shape = RoundedCornerShape(24.dp)) { read(now.id) }) {
                assetImage("img/$img.webp", 2)?.let { androidx.compose.foundation.Image(it, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to androidx.compose.ui.graphics.Color.Black.copy(.05f), .4f to androidx.compose.ui.graphics.Color.Black.copy(.55f), 1f to androidx.compose.ui.graphics.Color.Black.copy(.9f))))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr(when (hour) { "morning" -> "A prayer for this morning"; "evening" -> "A prayer for this evening"; else -> "A prayer for this hour" }).uppercase(),
                        style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFFE0B45A))
                    Text(now.title, style = MaterialTheme.typography.displaySmall, color = androidx.compose.ui.graphics.Color.White, maxLines = 2)
                    Text((trads[now.trad] ?: "") + " · " + now.text.length.let { maxOf(1, it / 700) } + " min", style = MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.ui.graphics.Color.White.copy(.8f))
                    Box(Modifier.padding(top = 6.dp).height(44.dp).background(androidx.compose.ui.graphics.Color(0xFFF3ECE0), RoundedCornerShape(14.dp)).padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center) { Text("▶  " + tr("Pray"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = androidx.compose.ui.graphics.Color(0xFF1B1714)) }
                }
            }
        }
        item(key = "practices") {
            Shelf("Your practices") {
                listOf("ref-office" to "i1be427aa1", "ref-rule" to "ic9bdfaaf4", "ref-counter" to "i4a3aaf7ef", "ref-examen" to "i9f7647333", "ref-calendar" to "i6b5c73800", "ref-otd" to "i4ad462670")
                    .forEach { (id, img) ->
                        val name = when (id) { "ref-calendar" -> tr("Church calendar and fasts"); "ref-otd" -> tr("On this day"); else -> Titles.of(c, id) }
                        Tile(name, img, Modifier.width(150.dp)) { if (id == "ref-calendar") calendar() else open(id) }
                    }
            }
        }
        if (favs.isNotEmpty()) item(key = "saved") { Shelf("Saved") { all.filter { it.id in favs }.forEach { PrayerCard(it, trads, read) } } }
        item(key = "times") {
            Shelf("Through the day") { listOf("morning", "midday", "evening", "night", "meals").forEach { t -> ThemeCard(label[t] ?: t, of(t).size, t == hour) { browse(t) } } }
        }
        item(key = "needs") {
            Shelf("When you need it") { listOf("trouble", "sick", "peace", "guidance", "protection", "family", "mourning", "work", "travel").forEach { t -> ThemeCard(label[t] ?: t, of(t).size, false) { browse(t) } } }
        }
        item(key = "short") { Shelf("Short prayers", { browse("short") }) { of("short").take(12).forEach { PrayerCard(it, trads, read) } } }
        item(key = "praise") { Shelf("Praise", { browse("praise") }) { of("praise").take(12).forEach { PrayerCard(it, trads, read) } } }
        item(key = "faith") { Shelf("Creeds and faith", { browse("faith") }) { of("faith").take(12).forEach { PrayerCard(it, trads, read) } } }
        item(key = "all") {
            Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Card(onClick = { browse("") }) {
                    Text(tr("All prayers") + " · ${all.size}", style = MaterialTheme.typography.titleLarge)
                    Text(tr("Search prayers") + " · " + tr("Themes") + " · " + tr("Traditions"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                }
            }
        }
    }
}

/** A titled row that scrolls sideways. All its cards are drawn, so a tap or the tests can reach any of them. */
@Composable
private fun Shelf(title: String, more: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 22.dp)) {
        androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr(title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (more != null) Text(tr("See all") + " ›", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.tap(onClick = more).padding(horizontal = 8.dp, vertical = 6.dp))
        }
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun PrayerCard(pr: Prayers.Prayer, trads: Map<String, String>, read: (String) -> Unit) {
    val p = MaterialTheme.colorScheme
    Column(Modifier.width(220.dp).height(150.dp).clip(RoundedCornerShape(18.dp)).background(p.surfaceContainer).tap(shape = RoundedCornerShape(18.dp)) { read(pr.id) }.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text((trads[pr.trad] ?: "").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.primary, maxLines = 1)
        Text(pr.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Text(pr.text.replace(Regex("[*_]"), "").replace('\n', ' '), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable
private fun ThemeCard(label: String, n: Int, now: Boolean, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    Column(Modifier.width(132.dp).height(92.dp).clip(RoundedCornerShape(18.dp)).background(if (now) p.onSurface else p.surfaceContainer)
        .tap(shape = RoundedCornerShape(18.dp), onClick = onClick).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = if (now) p.surface else p.onSurface, maxLines = 2)
        Text("$n " + tr("prayers"), style = MaterialTheme.typography.labelMedium, color = if (now) p.surface.copy(.7f) else p.onSurfaceVariant)
    }
}

/** A tool as a picture with its name over it (polish.css .pray-tiles). */
@Composable
private fun Tile(label: String, img: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(124.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).tap(shape = RoundedCornerShape(16.dp), onClick = onClick)) {
        assetImage("img/$img.webp", 4)?.let { androidx.compose.foundation.Image(it, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(.35f to androidx.compose.ui.graphics.Color.Transparent, 1f to androidx.compose.ui.graphics.Color.Black.copy(.75f))))
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
    }
}

@Composable
private fun PrayerView(pr: Prayers.Prayer, trad: String, close: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val verses by produceState<List<Bible.Verse>?>(null, pr.ref) { if (pr.ref.isNotEmpty()) value = withContext(Dispatchers.IO) { Prayers.scripture(c, pr.ref) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(24.dp)) {
        item {
            BackLink("Pray", close)
            Text(trad.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
            Text(pr.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 4.dp, bottom = 20.dp))
            when {
                pr.text.isNotEmpty() -> Text(prayerText(pr.text, p.onSurfaceVariant, p.primary), style = MaterialTheme.typography.bodyLarge)
                verses != null -> Text(verses!!.joinToString(" ") { it.text.replace(Regex("[\\[\\]]"), "") }, style = MaterialTheme.typography.bodyLarge)
            }
            Text((if (pr.ref.isNotEmpty()) pr.ref + " · WEB" else pr.src), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 20.dp))
            if (pr.note.isNotEmpty()) Text(pr.note, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** A filter chip: tonal, ink when chosen (polish.css). */
@Composable
internal fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    val bg by androidx.compose.animation.animateColorAsState(if (on) p.onSurface else p.surfaceContainerHigh, label = "chip")
    val fg by androidx.compose.animation.animateColorAsState(if (on) p.surface else p.onSurface, label = "chipText")
    Box(Modifier.heightIn(min = 40.dp).tap(onClick = onClick).background(bg).padding(horizontal = 16.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(tr(label), style = MaterialTheme.typography.bodyMedium, color = fg)
    }
}
