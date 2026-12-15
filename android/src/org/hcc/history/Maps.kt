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
fun SvgMap(land: String, box: FloatArray, pins: List<Pin>, modifier: Modifier = Modifier, grat: String? = null, pick: (Int) -> Unit = {}) {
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
                Text("Atlas", style = MaterialTheme.typography.displaySmall)
                Text("Pinch to zoom; tap a place for its history. Coastlines are modern: ancient borders were fluid and are not drawn.", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("med" to "Mediterranean & Near East", "levant" to "Holy Land & Syria", "asia" to "Asia (Church of the East)")) { (k, l) -> Chip(l, which == k) { which = k } }
            }
            Box(Modifier.padding(horizontal = 12.dp)) { SvgMap(m.getString("land"), floatArrayOf(0f, 0f, m.getDouble("W").toFloat(), m.getDouble("H").toFloat()), pins, grat = m.optString("grat")) { picked = places[it] } }
            picked?.let { pl -> Box(Modifier.padding(20.dp)) { Card(onClick = pl.optString("s").takeIf { it.isNotEmpty() }?.let { s -> { open(s) } }) {
                Text(pl.getString("n"), style = MaterialTheme.typography.titleLarge)
                Text(KIND[pl.optString("k")]?.first ?: "", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(pl.optString("t"), style = MaterialTheme.typography.bodyLarge)
                pl.optString("s").takeIf { it.isNotEmpty() }?.let { Text("Read: " + (Series.episode(c, it)?.title ?: Titles.of(c, it)) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary) }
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
    var year by rememberSaveable { mutableFloatStateOf(100f) }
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
                Text("How Christianity spread", style = MaterialTheme.typography.displaySmall)
                Text("Drag the year or press play. Each point marks where the faith is first attested; the newest are labelled.", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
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
                Text("Read: " + (Series.episode(c, r.optString(5))?.title ?: Titles.of(c, r.optString(5))) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary)
            } } }
        }
    }
}

private val CKIND = mapOf("ecumenical" to 0xFFB3262E, "western" to 0xFF2C5B8C, "disputed" to 0xFF8A6D3B, "local" to 0xFF5B6E4A, "orthodox" to 0xFF6B3A7A, "protestant" to 0xFF2F7D4A)
private val CREC = mapOf("E" to 0xFF2E8B57, "A" to 0xFF2C5B8C, "P" to 0xFFB8860B, "R" to 0xFFB0413E)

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
                Text("Map of the councils", style = MaterialTheme.typography.displaySmall)
                Text("Thirty councils from Jerusalem to Vatican II and Crete: where they met, who called them, what they decided, and which churches receive them today.",
                    style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip("All", kind.isEmpty()) { kind = "" } }
                items(kinds) { (k, l) -> Chip(l, kind == k) { kind = if (kind == k) "" else k } }
            }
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
        if (ep.isNotEmpty()) Text("Read: " + (Series.episode(c, ep)?.title ?: Titles.of(c, ep)) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary)
    }
}
