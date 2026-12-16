package org.hcc.history

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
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
    /** The reader's saved prayers, shared with the page (hcc.prayers.fav). */
    fun saved(c: Context): List<String> = try { JSONArray(Reader.data(c).optString("hcc.prayers.fav", "[]")).let { a -> (0 until a.length()).map { a.getString(it) } } } catch (_: Exception) { emptyList() }
    fun toggleSaved(c: Context, id: String): Boolean { val l = saved(c).toMutableList(); val on = !l.remove(id); if (on) l.add(id); Reader.put(c, "hcc.prayers.fav", JSONArray(l).toString()); return on }
    fun trads(c: Context) = pairs(c, "trads").toMap() + ("own" to "My prayers")
    /** Prayers of your own (js/prayers.js OWN): hcc.prayers.own [{id: "own-…", t, x, src, th, c, u}], newest first, in the backup. */
    fun own(c: Context): List<Prayer> = try { JSONArray(Reader.data(c).optString("hcc.prayers.own", "[]")).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.optString("t").isNotEmpty() && it.optString("x").isNotEmpty() }
        .map { o -> Prayer(o.getString("id"), o.optString("t"), "own", o.optJSONArray("th")?.let { t -> (0 until t.length()).map(t::optString) }.orEmpty(), o.optString("src"), "", o.optString("x"), "") } } } catch (_: Exception) { emptyList() }
    private fun ownRaw(c: Context) = try { JSONArray(Reader.data(c).optString("hcc.prayers.own", "[]")) } catch (_: Exception) { JSONArray() }
    /** Add or replace one; null text deletes it. Returns the old list so a delete can be undone. */
    fun putOwn(c: Context, id: String, o: JSONObject?): String { val a = ownRaw(c); val old = a.toString(); val l = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.toMutableList()
        val i = l.indexOfFirst { it.optString("id") == id }
        if (o == null) { if (i >= 0) l.removeAt(i) } else if (i >= 0) l[i] = o.put("c", l[i].optLong("c")).put("u", System.currentTimeMillis()) else l.add(0, o.put("c", System.currentTimeMillis()))
        Reader.put(c, "hcc.prayers.own", JSONArray(l).toString()); return old }
    fun restoreOwn(c: Context, raw: String) = Reader.put(c, "hcc.prayers.own", raw)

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
    var rev by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val all = remember(rev) { Prayers.own(c) + Prayers.list(c) }
    val themes = remember { Prayers.themes(c) }
    var writing by remember { mutableStateOf<Prayers.Prayer?>(null) }   // a blank prayer for a new one
    val trads = remember { Prayers.trads(c) }
    val now = remember { Prayers.forHour(c) }
    var theme by rememberSaveable { mutableStateOf("") }
    var reading by rememberSaveable { mutableStateOf(initial) }
    var undo by remember { mutableStateOf<String?>(null) }
    writing?.let { w -> WritePrayer(w, themes, { writing = null }) { id -> writing = null; rev++; reading = id }; return }
    val favs = remember(reading) { Prayers.saved(c).toSet() }
    var calendar by rememberSaveable { mutableStateOf(false) }
    if (calendar) { androidx.activity.compose.BackHandler { calendar = false }; CalendarScreen(open) { calendar = false }; return }
    reading?.let { id -> all.firstOrNull { it.id == id }?.let { pr -> androidx.activity.compose.BackHandler { reading = null }; PrayerView(pr, trads[pr.trad] ?: "", if (pr.trad == "own") { -> writing = pr } else null, if (pr.trad == "own") { -> val old = Prayers.putOwn(c, pr.id, null); undo = old; reading = null; rev++ } else null) { reading = null }; return } }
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
    val toList: () -> Unit = { scope.launch { state.animateScrollToItem(2) } }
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
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pick("Theme", themes.map { (id, l) -> id to "$l · ${counts[id] ?: 0}" }, theme) { theme = it }
                    Pick("Tradition", trads.toList(), trad) { trad = it }
                    Pick("Show", listOf("saved" to tr("Saved") + " · " + favs.size), if (saved) "saved" else "", all = "All") { saved = it.isNotEmpty() }
                    Pill("+ " + tr("Write a prayer")) { writing = Prayers.Prayer("", "", "own", emptyList(), "", "", "", "") }
                }
                undo?.let { raw -> Row(verticalAlignment = Alignment.CenterVertically) { Text(tr("Prayer deleted"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f)); Pill(tr("Undo")) { Prayers.restoreOwn(c, raw); undo = null; rev++ } } }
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
    val top = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.foundation.layout.Box {
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), state = top, contentPadding = PaddingValues(bottom = 28.dp)) {
        item(key = "head") {
            androidx.compose.foundation.layout.Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Pray"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                SearchPill { browse("") }
            }
        }
        if (now != null) item(key = "now") {
            // the prayer for now, as a large picture card
            val img = mapOf("morning" to "i1be427aa1", "midday" to "ic9bdfaaf4", "evening" to "i6b5c73800").getOrElse(hour) { "i4a3aaf7ef" }
            Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(260.dp).appear().clip(RoundedCornerShape(24.dp)).background(p.surfaceContainerHigh)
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
    TopTitle(tr("Pray"), remember { androidx.compose.runtime.derivedStateOf { top.firstVisibleItemIndex > 0 } }.value)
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
    Column(Modifier.width(220.dp).height(150.dp).appear().clip(RoundedCornerShape(18.dp)).background(p.surfaceContainer).tap(shape = RoundedCornerShape(18.dp)) { read(pr.id) }.padding(16.dp),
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
    Column(Modifier.width(132.dp).height(92.dp).appear().clip(RoundedCornerShape(18.dp)).background(if (now) p.onSurface else p.surfaceContainer)
        .tap(shape = RoundedCornerShape(18.dp), onClick = onClick).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = if (now) p.surface else p.onSurface, maxLines = 2)
        Text("$n " + tr("prayers"), style = MaterialTheme.typography.labelMedium, color = if (now) p.surface.copy(.7f) else p.onSurfaceVariant)
    }
}

/** A tool as a picture with its name over it (polish.css .pray-tiles). */
@Composable
private fun Tile(label: String, img: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(124.dp).appear().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).tap(shape = RoundedCornerShape(16.dp), onClick = onClick)) {
        assetImage("img/$img.webp", 4)?.let { androidx.compose.foundation.Image(it, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(.35f to androidx.compose.ui.graphics.Color.Transparent, 1f to androidx.compose.ui.graphics.Color.Black.copy(.75f))))
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
    }
}

/** A prayer as a session (in the manner of guided-prayer apps): full screen over a dim picture, read aloud on request with the
 *  current part lit and followed, the others faded; save it, and the screen stays awake while it is open. */
@Composable
private fun PrayerView(pr: Prayers.Prayer, trad: String, edit: (() -> Unit)? = null, delete: (() -> Unit)? = null, close: () -> Unit) {
    val c = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val verses by produceState<List<Bible.Verse>?>(null, pr.ref) { if (pr.ref.isNotEmpty()) value = withContext(Dispatchers.IO) { Prayers.scripture(c, pr.ref) } }
    val parts = remember(pr, verses) { if (pr.text.isNotEmpty()) pr.text.split(Regex("\n+")).filter { it.isNotBlank() } else verses?.map { it.text.replace(Regex("[\\[\\]]"), "") } ?: emptyList() }
    var at by remember { androidx.compose.runtime.mutableIntStateOf(-1) }   // the part being read aloud, -1 when silent
    var saved by remember { mutableStateOf(Prayers.saved(c).contains(pr.id)) }
    val tts = remember { arrayOfNulls<android.speech.tts.TextToSpeech>(1) }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false; tts[0]?.stop(); tts[0]?.shutdown() }
    }
    fun speak(i: Int) {
        val t = tts[0] ?: return
        if (i !in parts.indices) { at = -1; return }
        at = i; t.speak(parts[i].replace(Regex("^[VR]\\. "), "").replace(Regex("[\\[\\]*_]"), ""), android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "$i")
    }
    fun play(from: Int) {
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        if (tts[0] == null) tts[0] = android.speech.tts.TextToSpeech(c) { ok ->
            if (ok == android.speech.tts.TextToSpeech.SUCCESS) {
                tts[0]?.language = java.util.Locale(L10n.lang(c)); tts[0]?.setSpeechRate(.9f)
                tts[0]?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { view.post { if (at == id?.toIntOrNull()) speak(at + 1) } }
                    @Deprecated("Deprecated in Java") override fun onError(id: String?) { view.post { at = -1 } }
                })
                speak(from)
            }
        } else speak(from)
    }
    androidx.compose.runtime.LaunchedEffect(at) { if (at >= 0) list.animateScrollToItem(at + 1, -320) }
    val dark = androidx.compose.ui.graphics.Color(0xFF14110E)
    val ink = androidx.compose.ui.graphics.Color(0xFFF3ECE0)
    val img = mapOf("morning" to "i1be427aa1", "midday" to "ic9bdfaaf4", "evening" to "i6b5c73800").getOrElse(pr.themes.firstOrNull { it in setOf("morning", "midday", "evening") } ?: "") { "i4a3aaf7ef" }
    Box(Modifier.fillMaxSize().background(dark)) {
        assetImage("img/$img.webp", 8)?.let { androidx.compose.foundation.Image(it, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = .35f }.blur(24.dp)) }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to dark.copy(.55f), .5f to dark.copy(.8f), 1f to dark)))
        LazyColumn(state = list, modifier = Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 8.dp, bottom = 140.dp)) {
            item {
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("✕", color = ink, style = MaterialTheme.typography.titleLarge, modifier = Modifier.tap(onClick = close).padding(12.dp))
                    Box(Modifier.weight(1f))
                    if (edit != null) Text(tr("Edit"), color = ink, style = MaterialTheme.typography.labelLarge, modifier = Modifier.tap(onClick = edit).padding(12.dp))
                    if (delete != null) Text(tr("Delete"), color = ink, style = MaterialTheme.typography.labelLarge, modifier = Modifier.tap(onClick = delete).padding(12.dp))
                    Text(if (saved) "★" else "☆", color = if (saved) androidx.compose.ui.graphics.Color(0xFFE0B45A) else ink, style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.tap { saved = Prayers.toggleSaved(c, pr.id); haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick) }.padding(12.dp))
                }
                Text(trad.uppercase(), style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFFE0B45A), modifier = Modifier.padding(top = 28.dp).appear())
                Text(pr.title, style = MaterialTheme.typography.displaySmall, color = ink, modifier = Modifier.padding(top = 6.dp, bottom = 28.dp).appear())
            }
            items(parts.size) { i ->
                val lit by androidx.compose.animation.core.animateFloatAsState(if (at < 0 || at == i) 1f else .38f, label = "lit")
                Text(prayerText(parts[i], ink.copy(.6f), androidx.compose.ui.graphics.Color(0xFFE0B45A)), color = ink,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.15f, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.15f),
                    modifier = Modifier.fillMaxWidth().appear().graphicsLayer { alpha = lit }.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { if (at >= 0) speak(i) }.padding(vertical = 4.dp))
            }
            item {
                Text((if (pr.ref.isNotEmpty()) pr.ref + " · WEB" else pr.src), style = MaterialTheme.typography.bodyMedium, color = ink.copy(.6f), modifier = Modifier.padding(top = 24.dp))
                if (pr.note.isNotEmpty()) Text(pr.note, style = MaterialTheme.typography.bodyMedium, color = ink.copy(.6f), modifier = Modifier.padding(top = 8.dp))
            }
        }
        // the player: play or pause, and how far through
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to androidx.compose.ui.graphics.Color.Transparent, .35f to dark))
            .navigationBarsPadding().padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val f by androidx.compose.animation.core.animateFloatAsState(if (parts.isEmpty() || at < 0) 0f else (at + 1f) / parts.size, label = "f")
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(.18f))) { Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(ink)) }
            Box(Modifier.padding(top = 14.dp).size(64.dp).clip(androidx.compose.foundation.shape.CircleShape).background(ink).tap(shape = androidx.compose.foundation.shape.CircleShape) {
                if (at >= 0) { tts[0]?.stop(); at = -1 } else play(0)
            }, contentAlignment = Alignment.Center) {
                Text(if (at >= 0) "❚❚" else "▶", color = dark, style = MaterialTheme.typography.titleLarge)
            }
            Text(tr(if (at >= 0) "Reading aloud" else "Read aloud"), style = MaterialTheme.typography.labelMedium, color = ink.copy(.7f), modifier = Modifier.padding(top = 8.dp))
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

/** Write or edit a prayer of your own (js/prayers.js openWrite): title, words, source, themes. */
@Composable
private fun WritePrayer(pr: Prayers.Prayer, themes: List<Pair<String, String>>, close: () -> Unit, done: (String) -> Unit) {
    val c = LocalContext.current
    androidx.activity.compose.BackHandler(onBack = close)
    var t by remember { mutableStateOf(pr.title) }; var x by remember { mutableStateOf(pr.text) }; var src by remember { mutableStateOf(pr.src) }
    var th by remember { mutableStateOf(pr.themes.toSet()) }; var tried by remember { mutableStateOf(false) }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().imePadding(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { BackLink(close = close) }
        item { Text(tr(if (pr.id.isEmpty()) "Write a prayer" else "Edit your prayer"), style = MaterialTheme.typography.displaySmall) }
        item { Text(tr("Your own words, or a prayer you love that is not here. It stays on this device, is included in the backup, and can be searched, saved and prayed like the others."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { androidx.compose.material3.OutlinedTextField(t, { t = it.take(120) }, Modifier.fillMaxWidth(), label = { Text(tr("Title")) }, singleLine = true, isError = tried && t.isBlank(),
            supportingText = if (tried && t.isBlank()) { { Text(tr("Give the prayer a title.")) } } else null) }
        item { androidx.compose.material3.OutlinedTextField(x, { x = it.take(6000) }, Modifier.fillMaxWidth(), label = { Text(tr("Prayer")) }, minLines = 6, isError = tried && x.isBlank(),
            supportingText = { Text(tr(if (tried && x.isBlank()) "Write the words of the prayer." else "Leave an empty line between paragraphs. Start a line with V. or R. for a versicle and response.")) }) }
        item { androidx.compose.material3.OutlinedTextField(src, { src = it.take(160) }, Modifier.fillMaxWidth(), label = { Text(tr("Written by or source (optional)")) }, singleLine = true) }
        item { Text(tr("Themes (optional)"), style = MaterialTheme.typography.labelLarge) }
        item { @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            themes.forEach { (id, l) -> Chip(l, id in th) { th = if (id in th) th - id else th + id } } } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill(if (pr.id.isEmpty()) "Add prayer" else "Save changes", Modifier.weight(1f)) {
                tried = true; if (t.isBlank() || x.isBlank()) return@Pill
                val id = pr.id.ifEmpty { "own-" + newId() }
                Prayers.putOwn(c, id, JSONObject().put("id", id).put("t", t.trim()).put("x", x.replace(Regex("[ \\t]+$", RegexOption.MULTILINE), "").trim()).put("src", src.trim()).put("th", JSONArray(th.toList())))
                done(id) }
            Pill("Cancel", Modifier.weight(1f), onClick = close) } }
    }
}
