package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/** The master chronology (native/TIMELINE.json, from DATA.json): every dated event, by track, oldest first. */
@Composable
fun TimelineScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { try { JSONObject(Widgets.asset(c, "native/TIMELINE.json")) } catch (_: Exception) { JSONObject() } }
    val tracks = remember { data.optJSONArray("tracks")?.let { a -> (0 until a.length()).map { a.getJSONArray(it) }.associate { it.getString(0) to (it.getString(1) to Color(android.graphics.Color.parseColor(it.getString(2)))) } } ?: emptyMap() }
    val items = remember { data.optJSONArray("items")?.let { a -> (0 until a.length()).map { a.getJSONArray(it) } } ?: emptyList() }
    var off by rememberSaveable { mutableStateOf(setOf<String>()) }   // the tracks the reader has hidden
    val shown = items.filter { it.optString(3) !in off }
    // Figma 12b: the tracks as lanes on a canvas of years; pinch to zoom, drag to move, tap an event for its card
    val dens = androidx.compose.ui.platform.LocalDensity.current
    var scale by rememberSaveable { mutableStateOf(3f) }   // dp per year
    var x by rememberSaveable { mutableStateOf(Float.NaN) }   // px from year Y0 at the left edge
    var y by rememberSaveable { mutableStateOf(0f) }
    var picked by remember { mutableStateOf<org.json.JSONArray?>(null) }
    val y0 = remember(items) { (items.minOfOrNull { it.optInt(0) } ?: 0) - 20 }
    val y1 = remember(items) { (items.maxOfOrNull { it.optInt(0) } ?: 2000) + 20 }
    val pxYr = with(dens) { scale.dp.toPx() }
    if (x.isNaN()) x = (0 - y0) * pxYr   // open at the birth of Christ
    // lanes: per track, each event in the first lane where it does not overlap the one before (at this zoom)
    val laneH = with(dens) { 40.dp.toPx() }; val headH = with(dens) { 28.dp.toPx() }
    val laid = remember(shown, scale) {
        var top = with(dens) { 36.dp.toPx() }
        val out = ArrayList<Triple<org.json.JSONArray, Float, Float>>(); val heads = ArrayList<Pair<String, Float>>()
        shown.groupBy { it.optString(3) }.toList().sortedBy { (k, _) -> tracks.keys.indexOf(k) }.forEach { (k, evs) ->
            heads += k to top; top += headH
            val ends = ArrayList<Float>()
            evs.sortedBy { it.optInt(0) }.forEach { e ->
                val x0 = (e.optInt(0) - y0) * pxYr; val w = with(dens) { (minOf(200, 36 + 7 * e.optString(2).length)).dp.toPx() }
                val lane = ends.indexOfFirst { it < x0 }.let { if (it < 0) { ends += 0f; ends.size - 1 } else it }
                ends[lane] = x0 + w + with(dens) { 8.dp.toPx() }
                out += Triple(e, x0, top + lane * laneH)
            }
            top += ends.size.coerceAtLeast(1) * laneH + with(dens) { 12.dp.toPx() }
        }
        Triple(out, heads, top)
    }
    val bottom = androidx.compose.runtime.rememberUpdatedState(laid.third)
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding()) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBtn(Icons.back, tr("Back"), onClick = close)
            Text(tr("Master chronology"), style = MaterialTheme.typography.headlineLarge)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tracks.entries.toList()) { (id, t) -> Chip(t.first, id !in off) { off = if (id in off) off - id else off + id } }
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()
            .pointerInput(y0) { detectTransformGestures { cen, pan, zoom, _ ->
                val ns = (scale * zoom).coerceIn(.25f, 40f); val k = ns / scale
                scale = ns; x = ((x + cen.x) * k - cen.x - pan.x).coerceIn(0f, (y1 - y0) * ns.dp.toPx()); y = (y - pan.y).coerceIn(0f, maxOf(0f, bottom.value - size.height / 2f)); picked = null } }
            .pointerInput(Unit) { detectTapGestures { picked = null } }) {
            // the year ruler, a tick every so many years so labels keep about 64dp apart
            val step = listOf(1, 5, 10, 25, 50, 100, 250, 500, 1000).first { it * scale >= 64 }
            val first = ((y0 + x / pxYr) / step).toInt() * step
            var yr = first
            while ((yr - y0) * pxYr - x < constraints.maxWidth) {
                val px = (yr - y0) * pxYr - x
                Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(px.toInt(), 0) }.width(1.dp).fillMaxHeight().background(p.outlineVariant.copy(.5f)))
                Text(if (yr < 0) "${-yr} BC" else "$yr", style = caption, color = p.onSurfaceVariant, modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset(px.toInt() + 6, 4) })
                yr += step
            }
            laid.second.forEach { (k, top) -> Eyebrow(tracks[k]?.first ?: k, Modifier.offset { androidx.compose.ui.unit.IntOffset(with(dens) { 16.dp.roundToPx() }, (top - y).toInt()) }, p.onSurfaceVariant) }
            laid.first.forEach { (e, ex, ey) ->
                val px = ex - x; if (px > constraints.maxWidth || px < -with(dens) { 220.dp.toPx() }) return@forEach
                val col = tracks[e.optString(3)]?.second ?: p.onSurfaceVariant; val on = picked === e
                Row(Modifier.offset { androidx.compose.ui.unit.IntOffset(px.toInt(), (ey - y).toInt()) }.height(32.dp).widthIn(max = 200.dp).clip(RoundedCornerShape(999.dp))
                    .background(if (on) p.primary else col.copy(.22f)).border(1.dp, if (on) p.primary else col.copy(.7f), RoundedCornerShape(999.dp)).clickable(role = Role.Button) { picked = e }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(if (on) p.onPrimary else col))
                    Text(e.optString(2), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = if (on) p.onPrimary else p.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
            Text(tr("Pinch to zoom") + " · $step " + tr("years"), style = caption, color = p.onSurfaceVariant, modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).clip(RoundedCornerShape(999.dp)).background(p.surfaceContainerHigh).padding(horizontal = 10.dp, vertical = 5.dp))
            // the event's card
            picked?.let { e -> val link = e.optString(4); val col = tracks[e.optString(3)]?.second ?: p.primary
                Column(Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth().glass(RoundedCornerShape(24.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Eyebrow((tracks[e.optString(3)]?.first ?: "") + " · " + e.optString(1), color = p.primary)
                    Text(e.optString(2), style = MaterialTheme.typography.titleMedium)
                    if (link.isNotEmpty()) Text(Titles.of(c, link) + " →", style = MaterialTheme.typography.labelLarge, color = p.primary, modifier = Modifier.clickable(role = Role.Button) { open(link) }.padding(vertical = 6.dp))
                }
            }
        }
    }

}
