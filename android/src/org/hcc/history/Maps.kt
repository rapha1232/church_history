package org.hcc.history

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.tan

/** The page's map data (assets/native/MAPS.json): the atlas's maps, the two shared land outlines and the spread of the faith. */
object Maps {
    private var data: JSONObject? = null
    private val paths = HashMap<String, Path>()
    @Synchronized fun data(c: Context): JSONObject = data ?: JSONObject(Widgets.asset(c, "native/MAPS.json")).also { data = it }
    @Synchronized fun path(d: String): Path = paths.getOrPut(d) { PathParser().parsePathString(d).toPath() }

    /** The page's two projections (js/spread.js): geoXY for the Mediterranean outline (landR), worldXY for the world (landW). */
    fun geoXY(lat: Double, lon: Double): Offset { val k = cos(40 * PI / 180); val s = 1000 / (74 * k); return Offset(((lon + 12) * k * s).toFloat(), ((60.5 - lat) * s).toFloat()) }
    fun worldXY(lat: Double, lon: Double) = Offset((2.759 * lon + 474.9).toFloat(), (293.2 - 159.4 * ln(tan(PI / 4 + lat * PI / 360))).toFloat())
}

/** A point on a map: where, colour, label, and whether it is shown. */
class Pin(val at: Offset, val colour: Color, val label: String, val on: Boolean = true, val big: Boolean = false)

/**
 * A map drawn from an SVG outline in its own coordinates (viewBox x, y, w, h), with pins.
 * Pinch to zoom, drag to move, tap a pin to pick it.
 */
@Composable
fun SvgMap(land: String, box: FloatArray, pins: List<Pin>, modifier: Modifier = Modifier, grat: String? = null, route: Boolean = false, pick: (Int) -> Unit = {}) {
    val p = MaterialTheme.colorScheme
    var zoom by remember(land) { mutableFloatStateOf(1f) }
    var pan by remember(land) { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { z, o, _ -> zoom = (zoom * z).coerceIn(1f, 8f); pan += o }
    val measurer = rememberTextMeasurer()
    val landPath = remember(land) { Maps.path(land) }
    val gratPath = remember(grat) { grat?.let { Maps.path(it) } }
    Canvas(modifier.fillMaxWidth().aspectRatio(box[2] / box[3]).clip(RoundedCornerShape(16.dp)).background(p.surfaceContainer).clipToBounds()
        .transformable(state)
        .pointerInput(pins) {
            detectTapGestures { t ->
                val k = size.width / box[2] * zoom
                val x = (t.x - pan.x) / k + box[0]; val y = (t.y - pan.y) / k + box[1]
                pins.withIndex().filter { it.value.on }.minByOrNull { (it.value.at - Offset(x, y)).getDistance() }
                    ?.takeIf { (it.value.at - Offset(x, y)).getDistance() * k < 28.dp.toPx() }?.let { pick(it.index) }
            }
        }) {
        val k = size.width / box[2] * zoom
        translate(pan.x, pan.y) {
            scale(k, Offset.Zero) {
                translate(-box[0], -box[1]) {
                    gratPath?.let { drawPath(it, p.outlineVariant.copy(alpha = .4f), style = Stroke(.6f)) }
                    drawPath(landPath, p.onSurface.copy(alpha = .10f))
                    drawPath(landPath, p.onSurface.copy(alpha = .28f), style = Stroke(.8f / k))
                }
            }
            // pins and labels at screen size, so they stay legible when zoomed
            if (route && pins.size > 1) drawPath(androidx.compose.ui.graphics.Path().apply {
                pins.forEachIndexed { i, pin -> val o = Offset((pin.at.x - box[0]) * k, (pin.at.y - box[1]) * k); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
            }, p.primary.copy(alpha = .7f), style = Stroke(2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
            pins.forEach { pin -> if (pin.on) {
                val o = Offset((pin.at.x - box[0]) * k, (pin.at.y - box[1]) * k)
                drawCircle(pin.colour, (if (pin.big) 7 else 5).dp.toPx(), o)
                drawCircle(Color.White, (if (pin.big) 7 else 5).dp.toPx(), o, style = Stroke(1.5.dp.toPx()))
                if (pin.big || zoom > 1.8f) drawText(measurer, pin.label, o + Offset(8.dp.toPx(), -8.dp.toPx()), TextStyle(color = p.onSurface, fontSize = 11.sp))
            } }
        }
    }
}

private val KIND = linkedMapOf("early" to ("Apostolic & early Church" to 0xFF0E7490), "later" to ("Medieval & modern" to 0xFFB45309),
    "see" to ("Patriarchal sees" to 0xFF7A2A3F), "council" to ("Council sites" to 0xFF24448F), "east" to ("Eastern Churches & Syriac world" to 0xFF835E10),
    "west" to ("Latin West" to 0xFF1F6B45), "monastic" to ("Monastic centres" to 0xFF6B3F8F))

/** The atlas: three maps of the early Church's places, by kind; a tap on a place tells its history. */
@Composable
fun AtlasScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val atlas = remember { Maps.data(c).getJSONObject("atlas") }
    var which by rememberSaveable { mutableStateOf("med") }
    var off by rememberSaveable { mutableStateOf(setOf<String>()) }
    var picked by remember(which) { mutableStateOf<JSONObject?>(null) }
    val m = atlas.getJSONObject(which)
    val places = remember(which) { m.getJSONArray("places").let { a -> (0 until a.length()).map { a.getJSONObject(it) } } }
    val pins = places.map { pl -> Pin(Offset(pl.getDouble("x").toFloat(), pl.getDouble("y").toFloat()), Color(KIND[pl.optString("k")]?.second ?: 0xFF7A6A55),
        pl.getString("n"), pl.optString("k") !in off, pl.optString("k") == "see") }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(tr("Atlas"), style = MaterialTheme.typography.displaySmall)
                Text(tr("Pinch to zoom; tap a place for its history. Coastlines are modern: ancient borders were fluid and are not drawn."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
            Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) { Pick("Map", listOf("med" to "Mediterranean & Near East", "levant" to "Holy Land & Syria", "asia" to "Asia (Church of the East)").map { (k, l) -> k to tr(l) }, which, all = null) { which = it } }
            Box(Modifier.padding(horizontal = 12.dp)) { SvgMap(m.getString("land"), floatArrayOf(0f, 0f, m.getDouble("W").toFloat(), m.getDouble("H").toFloat()), pins, grat = m.optString("grat")) { picked = places[it] } }
            picked?.let { pl -> Box(Modifier.padding(20.dp)) { Card(onClick = pl.optString("s").takeIf { it.isNotEmpty() }?.let { s -> { open(s) } }) {
                Text(pl.getString("n"), style = MaterialTheme.typography.titleLarge)
                Text(KIND[pl.optString("k")]?.first ?: "", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(pl.optString("t"), style = MaterialTheme.typography.bodyLarge)
                pl.optString("s").takeIf { it.isNotEmpty() }?.let { Text(tr("Read: ") + (Series.episode(c, it)?.title ?: Titles.of(c, it)) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary) }
            } } }
        }
        item {
            androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KIND.forEach { (k, v) -> Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Box(Modifier.padding(end = 6.dp).size(12.dp).clip(CircleShape).background(Color(v.second).copy(alpha = if (k in off) .25f else 1f)))
                    Chip(v.first, k !in off) { off = if (k in off) off - k else off + k }
                } }
            }
        }
    }
}

/** How Christianity spread: every dated arrival on one map; drag the year or press play. */
@Composable
fun SpreadScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val all = remember { Maps.data(c).getJSONArray("spread").let { a -> (0 until a.length()).map { a.getJSONArray(it) } } }
    val land = remember { Maps.data(c).let { it.getString("landR") to it.getString("landW") } }
    var year by rememberSaveable { mutableFloatStateOf(toolArg.toFloatOrNull()?.coerceIn(30f, 2025f) ?: 100f) }
    var playing by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<JSONArray?>(null) }
    LaunchedEffect(playing) { while (playing && year < 2025) { delay(120); year = (year + 15).coerceAtMost(2025f) }; playing = false }
    val world = year >= 1450
    val shown = all.filter { it.getInt(0) <= year }
    val pins = shown.mapIndexed { i, r -> Pin(if (world) Maps.worldXY(r.getDouble(2), r.getDouble(3)) else Maps.geoXY(r.getDouble(2), r.getDouble(3)), p.primary, r.getString(1), big = i >= shown.size - 3) }   // the three newest labelled
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(tr("How Christianity spread"), style = MaterialTheme.typography.displaySmall)
                Text(tr("Drag the year or press play. Each point marks where the faith is first attested; the newest are labelled."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
            Box(Modifier.padding(12.dp)) {
                SvgMap(if (world) land.second else land.first, if (world) floatArrayOf(-28f, 62f, 1000f, 420f) else floatArrayOf(-20f, -80f, 1000f, 940f), pins) { picked = shown[it] }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("AD ${year.toInt()}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Chip(if (playing) "Pause" else "Play", playing) { if (!playing && year >= 2025) year = 30f; playing = !playing }
                }
                Slider(year, { year = it; playing = false }, valueRange = 30f..2025f)
                Text("${shown.size} places by AD ${year.toInt()}", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
            (picked ?: shown.lastOrNull())?.let { r -> Box(Modifier.padding(20.dp)) { Card(onClick = { open(r.optString(5)) }) {
                Text("${r.getInt(0)} · ${r.getString(1)}", style = MaterialTheme.typography.titleLarge)
                Text(r.getString(4), style = MaterialTheme.typography.bodyLarge)
                Text(tr("Read: ") + (Series.episode(c, r.optString(5))?.title ?: Titles.of(c, r.optString(5))) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary)
            } } }
        }
    }
}

private val CKIND = mapOf("ecumenical" to 0xFFB3262E, "western" to 0xFF2C5B8C, "disputed" to 0xFF8A6D3B, "local" to 0xFF5B6E4A, "orthodox" to 0xFF6B3A7A, "protestant" to 0xFF2F7D4A)
internal val CREC = mapOf("E" to 0xFF2E8B57, "A" to 0xFF2C5B8C, "P" to 0xFFB8860B, "R" to 0xFFB0413E)

/** The councils through time: where they met, who called them, what they decided and who receives them; drag the year or play them in order. */
@Composable
fun CouncilMapScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val cm = remember { Maps.data(c).getJSONObject("councils") }
    val land = remember { Maps.data(c).getString("landR") }
    val box = remember { cm.getJSONArray("box").let { b -> FloatArray(4) { b.getDouble(it).toFloat() } } }
    val list = remember { cm.getJSONObject("list").let { o -> o.keys().asSequence().map { it to o.getJSONObject(it) }.sortedBy { it.second.getInt("s") }.toList() } }
    val kinds = remember { cm.getJSONArray("kinds").let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r -> r.getString(0) to r.getString(1) } } } }
    var kind by rememberSaveable { mutableStateOf("") }
    var year by rememberSaveable { mutableFloatStateOf(2016f) }
    var sel by rememberSaveable { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    val shown = list.filter { (kind.isEmpty() || it.second.optString("k") == kind) }
    LaunchedEffect(playing) {
        if (playing) { for ((id, x) in shown) { if (!playing) break; year = x.getInt("s").toFloat(); sel = id; delay(1400) }; playing = false }
    }
    val visible = shown.filter { it.second.getInt("s") <= year }
    val pins = visible.map { (id, x) -> cm.getJSONObject("pins").getJSONArray(id).let { a -> Pin(Offset(a.getDouble(0).toFloat(), a.getDouble(1).toFloat()), Color(CKIND[x.optString("k")] ?: 0xFF7A6A55), x.optString("pl"), big = id == sel) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(tr("Map of the councils"), style = MaterialTheme.typography.displaySmall)
                Text(tr("Thirty councils from Jerusalem to Vatican II and Crete: where they met, who called them, what they decided, and which churches receive them today."),
                    style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
            Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) { Pick("Show", kinds.map { (k, l) -> k to tr(l) }, kind) { kind = it } }
            Box(Modifier.padding(horizontal = 12.dp)) { SvgMap(land, box, pins) { sel = visible[it].first } }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("To ${year.toInt()}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Chip(if (playing) "Pause" else "Play in order", playing) { playing = !playing }
                }
                Slider(year, { year = it; playing = false }, valueRange = 49f..2016f)
            }
            sel?.let { id -> list.firstOrNull { it.first == id }?.second }?.let { x -> Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) { CouncilCard(cm, x, open) } }
        }
        items(visible.reversed(), key = { it.first }) { (id, x) ->
            Row(Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button) { sel = id }.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(CKIND[x.optString("k")] ?: 0xFF7A6A55)))
                Text(x.getString("n"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(x.getInt("s").toString(), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CouncilCard(cm: JSONObject, x: JSONObject, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val ep = x.optString("ep")
    Card(onClick = if (ep.isNotEmpty()) ({ open(ep) }) else null) {
        Text((if (x.getInt("s") == x.getInt("e")) "${x.getInt("s")}" else "${x.getInt("s")}–${x.getInt("e")}") + " · " + x.optString("pl"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
        Text(x.getString("n"), style = MaterialTheme.typography.titleLarge)
        for ((l, k) in listOf("Present" to "b", "Called by" to "by", "Decided" to "d")) if (x.optString(k).isNotEmpty()) Column {
            Text(l, style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant); Text(x.optString(k), style = MaterialTheme.typography.bodyLarge)
        }
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val tr = cm.getJSONArray("trads"); val rec = cm.getJSONObject("rec"); val r = x.optJSONObject("r") ?: JSONObject()
            for (i in 0 until tr.length()) { val t = tr.getJSONArray(i); val v = r.optString(t.getString(0)); if (v.isNotEmpty())
                Text(t.getString(1) + ": " + rec.optString(v), style = MaterialTheme.typography.labelLarge, color = Color(CREC[v] ?: 0xFF7A6A55),
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(CREC[v] ?: 0xFF7A6A55).copy(alpha = .12f)).padding(horizontal = 10.dp, vertical = 5.dp)) }
        }
        if (ep.isNotEmpty()) Text(tr("Read: ") + (Series.episode(c, ep)?.title ?: Titles.of(c, ep)) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary)
    }
}

/** Bible maps (BIBX.json maps, as the page's bible.js): Abraham, the Exodus, the tribes, Jesus and Paul. Play traces the route; a tap on a stop reads its verse. */
@Composable
fun BibleMapsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val maps = remember { Maps.data(c).getJSONArray("bible").let { a -> (0 until a.length()).map(a::getJSONObject) } }
    val land = remember { Maps.data(c).getString("landR") }
    var mi by rememberSaveable { mutableStateOf(0) }
    var sel by remember(mi) { mutableStateOf(-1) }
    var playing by remember(mi) { mutableStateOf(true) }
    val m = maps[mi]
    val stops = remember(mi) { m.getJSONArray("p").let { a -> (0 until a.length()).map(a::getJSONArray) } }
    val box = remember(mi) { m.getString("vb").split(" ").map { it.toFloat() }.toFloatArray() }
    LaunchedEffect(mi, playing) { if (playing && m.optBoolean("route")) { for (i in stops.indices) { if (!playing) break; sel = i; delay(1500) }; playing = false } }
    val shownStops = if (m.optBoolean("route") && playing) stops.take(sel + 1) else stops
    val pins = shownStops.mapIndexed { i, s -> Pin(Offset(s.getDouble(1).toFloat(), s.getDouble(2).toFloat()), p.primary, s.getString(0), big = i == sel) }
    val ref = stops.getOrNull(sel)?.getString(3)?.split(" ")
    val book = remember(ref) { ref?.let { r -> Bible.editions(c).firstOrNull { it.id == "web" }?.books?.firstOrNull { it.code == r[0] } } }
    val verse by androidx.compose.runtime.produceState<String?>(null, ref) {
        value = if (book == null || ref == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            Bible.chapter(c, book, ref[1].toInt())?.firstOrNull { it.n == ref[2].toInt() }?.text?.replace("[", "")?.replace("]", "") }
    }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(Titles.of(c, "bible-maps"), style = MaterialTheme.typography.displaySmall)
            }
            Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) { Pick("Map", (0 until maps.size).map { "$it" to tr(maps[it].getString("t")) }, "$mi", all = null) { mi = it.toInt() } }
            SvgMap(land, box, pins, Modifier.padding(horizontal = 20.dp), route = m.optBoolean("route")) { playing = false; sel = it }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.getString("s"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                        Text(m.getString("t"), style = MaterialTheme.typography.titleLarge)
                    }
                    if (m.optBoolean("route")) Chip(if (playing) "Stop" else "▶ Play", playing) { if (!playing) sel = -1; playing = !playing }
                }
                if (ref != null && book != null) Card(onClick = { open("bible~web~${ref[0]}~${ref[1]}~${ref[2]}") }) {
                    Text("${stops[sel].getString(0)} · ${book.name} ${ref[1]}:${ref[2]}", style = MaterialTheme.typography.labelMedium, color = p.primary)
                    verse?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    Text(tr("Read the chapter →"), style = MaterialTheme.typography.labelLarge, color = p.primary)
                }
                Text(m.optString("note"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        items(stops.size) { i ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { playing = false; sel = i }.background(if (i == sel) p.surfaceContainer else Color.Transparent)
                .padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (m.optBoolean("route")) Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.width(24.dp))
                Text(stops[i].getString(0), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(stops[i].getString(3).replace(Regex("^(\\w+) (\\d+) (\\d+)$"), "$1 $2:$3"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
            }
        }
    }
}

/** The Bible's web of connections (bible/arcs.js, as the page's arc chart): every strong chapter-to-chapter link as an arc; tap the bar to pick a chapter. */
@Composable
fun ArcsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { try { JSONObject(Bible.unwrap(Widgets.asset(c, "bible/arcs.js"))) } catch (_: Exception) { JSONObject() } }
    val ch = remember { data.optJSONArray("books")?.let { b -> (0 until b.length()).flatMap { i -> b.getJSONArray(i).let { r -> (1..r.getInt(1)).map { r.getString(0) to it } } } } ?: emptyList() }
    val arcs = remember { data.optJSONArray("a")?.let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r -> Triple(r.getInt(0), r.getInt(1), r.getInt(2)) } } } ?: emptyList() }
    val names = remember { Bible.editions(c).firstOrNull { it.id == "web" }?.books?.associate { it.code to it.name } ?: emptyMap() }
    var sel by rememberSaveable { mutableStateOf(-1) }
    if (ch.isEmpty()) { Text(tr("The connections chart is missing from this build."), Modifier.padding(24.dp)); return }
    val maxN = arcs.firstOrNull()?.third ?: 1
    fun idx(b: String) = ch.indexOfFirst { it.first == b }.coerceAtLeast(0)
    fun name(i: Int) = (names[ch[i].first] ?: ch[i].first) + " " + ch[i].second
    val links = if (sel < 0) emptyList() else arcs.filter { it.first == sel || it.second == sel }.sortedByDescending { it.third }.take(10)
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
        item {
            BackLink(close = close)
            Text(tr("The Bible’s web of connections"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
            Text(tr("Every arc joins two chapters that readers and the Treasury of Scripture Knowledge link together. Colour shows distance: short arcs within a book, long arcs between the Testaments."),
                style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            val ink = p.onSurface; val label = p.onSurfaceVariant
            val measurer = rememberTextMeasurer()
            Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f).padding(vertical = 12.dp).pointerInput(ch) {
                detectTapGestures { t -> sel = ((t.x / size.width) * ch.size).toInt().coerceIn(0, ch.size - 1) }
            }) {
                val axis = size.height - 30.dp.toPx(); val w = size.width
                fun x(i: Int) = (i + .5f) / ch.size * w
                arcs.forEach { (a, b, n) ->
                    val on = sel < 0 || a == sel || b == sel; if (!on) return@forEach
                    val x1 = x(a); val x2 = x(b); val r = (x2 - x1) / 2; val h = minOf(axis - 4, r)
                    val hue = (200 + 160 * kotlin.math.abs(b - a).toFloat() / ch.size) % 360
                    drawArc(Color.hsl(hue, .7f, .5f, alpha = if (sel < 0) minOf(.5f, .06f + n.toFloat() / maxN * .6f) else .85f), 180f, 180f, false,
                        Offset(x1, axis - h), androidx.compose.ui.geometry.Size(2 * r, 2 * h), style = Stroke(if (sel < 0) .6f else 1.6f))
                }
                var bx = 0
                (data.getJSONArray("books")).let { bk -> for (k in 0 until bk.length()) { val n = bk.getJSONArray(k).getInt(1)
                    drawRect(Color(if (k < 39) (if (k % 2 == 1) 0xFF8A6D3B else 0xFFB0905A) else (if (k % 2 == 1) 0xFF2C5B8C else 0xFF5A86B5)), Offset(bx.toFloat() / ch.size * w, axis + 4), androidx.compose.ui.geometry.Size(n.toFloat() / ch.size * w, 8.dp.toPx()))
                    bx += n } }
                listOf("Genesis" to 0, "Psalms" to idx("PSA"), "Matthew" to idx("MAT"), "Revelation" to ch.size - 1).forEach { (l, i) ->
                    val tl = measurer.measure(l, TextStyle(fontSize = 11.sp, color = label))
                    drawText(tl, topLeft = Offset((x(i) - tl.size.width / 2f).coerceIn(0f, w - tl.size.width), axis + 14.dp.toPx()))
                }
                if (sel >= 0) drawRect(ink, Offset(x(sel) - 1, axis - 4), androidx.compose.ui.geometry.Size(2.dp.toPx(), 18.dp.toPx()))
            }
            if (sel < 0) {
                Text(tr("Tap anywhere along the bar to pick a chapter, or try:"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                LazyRow(contentPadding = PaddingValues(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("GEN" to 1, "ISA" to 53, "PSA" to 22, "JOH" to 1, "HEB" to 1)) { (b, n) -> Chip((names[b] ?: b) + " $n", false) { sel = idx(b) + n - 1 } }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name(sel) + " · ${links.size} strongest links", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Chip("Clear", false) { sel = -1 }
                }
            }
        }
        items(links.size) { k ->
            val o = links[k].let { if (it.first == sel) it.second else it.first }
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open("bible~web~${ch[o].first}~${ch[o].second}") }.padding(vertical = 10.dp)) {
                Text(name(o) + " →", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text("${links[k].third} links", style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
            }
        }
        item { Text(tr("Data: OpenBible.info cross-references (CC BY), aggregated by chapter."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp)) }
    }
}

/** "Map of this chapter" (js/bible-places.js): every place the chapter (or its whole book) names, numbered in the order the text first names them, on one map. */
@Composable
fun ChapterMapScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current; val p = MaterialTheme.colorScheme
    val (b, ch0) = remember { toolArg.split('~').takeIf { it.size >= 2 }?.let { it[0] to (it[1].toIntOrNull() ?: 1) } ?: BiblePlace.get(c).let { it.second to it.third } }   // no address: the chapter being read
    val ed = remember { BiblePlace.get(c).first }
    val book = remember { (Bible.editions(c).firstOrNull { it.id == ed } ?: Bible.editions(c).first()).books.firstOrNull { it.code == b } }
    val ob = remember { Study.origBook(b) ?: b }; val ch = remember { Study.engCh(book?.src ?: "", b, ch0) }
    var whole by rememberSaveable { mutableStateOf(false) }
    var sel by remember(whole) { mutableStateOf(-1) }
    val names by androidx.compose.runtime.produceState<JSONObject?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { BibleData.js(c, "bible/names.js") as? JSONObject ?: JSONObject() } }
    val n = names
    // places with their references in this chapter (or book), in the order the text first names them
    val list = remember(n, whole) { n?.optJSONObject("l")?.let { L -> L.keys().asSequence().mapNotNull { id -> val x = L.getJSONObject(id)
        val rs = x.optJSONArray("r")?.let { a -> (0 until a.length()).mapNotNull { BibleData.ref(a.getString(it)) } }.orEmpty().filter { it.b == ob && (whole || it.c == ch) }.map { it.c to it.v }.sortedWith(compareBy({ it.first }, { it.second }))
        if (rs.isEmpty()) null else Triple(id, x, rs) }.sortedWith(compareBy({ it.third[0].first }, { it.third[0].second })).toList() }.orEmpty() }
    val on = list.filter { it.second.optJSONArray("g") != null }
    val pts = on.map { val g = it.second.getJSONArray("g"); Maps.geoXY(g.getDouble(0), g.getDouble(1)) }
    val box = remember(pts) { if (pts.isEmpty()) floatArrayOf(0f, 0f, 1f, 1f) else { val x0 = pts.minOf { it.x }; val x1 = pts.maxOf { it.x }; val y0 = pts.minOf { it.y }; val y1 = pts.maxOf { it.y }
        var w = maxOf(70f, (x1 - x0) * 1.3f + 24); var h = maxOf(52f, (y1 - y0) * 1.3f + 24); if (w / h > 1.8f) h = w / 1.8f; if (h / w > 1.1f) w = h / 1.1f
        floatArrayOf((x0 + x1) / 2 - w / 2, (y0 + y1) / 2 - h / 2, w, h) } }
    val name = book?.name ?: b
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BackLink(close = close); Text(tr("Map of this chapter"), style = MaterialTheme.typography.displaySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("$name $ch0", !whole) { whole = false }; Chip(tr("The whole book"), whole) { whole = true } } } }
        if (n == null) item { SkeletonLines() }
        else if (list.isEmpty()) item { Text(tr("No place is named in") + " " + (if (whole) name else "$name $ch0") + ".", modifier = Modifier.padding(20.dp), color = p.onSurfaceVariant) }
        else {
            if (pts.isNotEmpty()) item { SvgMap(Maps.data(c).getString("landR"), box, on.mapIndexed { i, f -> Pin(pts[i], p.primary, "${list.indexOf(f) + 1}", big = list.indexOf(f) == sel) }, Modifier.padding(20.dp)) { sel = list.indexOf(on[it]) }
                Text("${on.size} " + tr(if (on.size == 1) "place on the map" else "places on the map") + if (list.size > on.size) " · ${list.size - on.size} " + tr("without a known location") else "", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp)) }
            items(list.size) { i -> val (id, x, rs) = list[i]
                Column(Modifier.fillMaxWidth().background(if (i == sel) p.surfaceContainer else Color.Transparent).clickable(role = Role.Button) { sel = i }.padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("${i + 1}  ", style = MaterialTheme.typography.labelLarge, color = p.primary)
                        Text(x.optString("n"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).clickable(role = Role.Button) { open("bible-names~$id") })
                        if (x.optString("area").isNotEmpty()) Text(x.optString("area"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) }
                    x.optString("b").ifEmpty { x.optString("s") }.takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(rs.take(24).size) { k -> val (cc, v) = rs[k]
                        Chip(if (whole) "$cc:$v" else "v. $v", false) { open(StudyX.go(c, ob, cc, v)) } } }
                }
            }
            item { Text(tr("Places: STEPBible.org TIPNR (Tyndale House, Cambridge), CC BY 4.0. Locations follow OpenBible.info and are often approximate or debated; some places cannot be located at all."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(20.dp)) }
        }
    }
}
