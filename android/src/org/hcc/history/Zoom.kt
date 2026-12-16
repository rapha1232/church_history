package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** The interactive timeline (js/look.js, #ref-zoom): every episode, New Testament book, council, person, step of the faith's spread,
 *  dated event and one chosen doctrine's witnesses on one line you pinch to zoom and drag to travel (native/ZOOM.json). */
object Zoom {
    class It(val lane: String, val a: Int, val b: Int, val t: String, val g: String, val go: String, val disp: Boolean)
    const val Y0 = -1050; const val Y1 = 2030
    val LANES = listOf("ep" to "Episodes", "nt" to "New Testament written", "co" to "Councils", "dc" to "Doctrine", "pe" to "People", "sp" to "Spread", "ev" to "Events")
    val KIND = mapOf("ep" to "Episode", "nt" to "New Testament book", "co" to "Council", "dc" to "Witness to a doctrine", "pe" to "Person", "sp" to "The spread of the faith", "ev" to "Event")
    private var d: JSONObject? = null
    @Synchronized fun data(c: Context): JSONObject = d ?: (try { JSONObject(Widgets.asset(c, "native/ZOOM.json")) } catch (_: Exception) { JSONObject() }).also { d = it }
    fun items(c: Context): List<It> = data(c).optJSONArray("items")?.let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r ->
        val l = r.getString(0); It(l, r.getInt(1), r.getInt(2), if (l == "ep") Titles.of(c, r.getString(5)) else r.getString(3), L10n.tr(c, r.getString(4)), r.getString(5), r.optInt(6) == 1) } } } ?: emptyList()
    fun fy(y: Int) = if (y < 0) "${-y} BC" else if (y < 1000) "AD $y" else "$y"
    fun lanesOn(c: Context): MutableSet<String> = c.getSharedPreferences("zoom", 0).getStringSet("on", null)?.toMutableSet() ?: mutableSetOf("ep", "nt", "co", "pe", "sp", "ev")
    fun saveLanes(c: Context, s: Set<String>) = c.getSharedPreferences("zoom", 0).edit().putStringSet("on", s).apply()
}

@Composable
fun ZoomScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val base = remember { Zoom.items(c) }
    val seasons = remember { Zoom.data(c).optJSONArray("seasons")?.let { a -> (0 until a.length()).map(a::getJSONArray) } ?: emptyList() }
    val doctrines = remember { try { JSONArray(Bible.unwrap(Widgets.asset(c, "bible/doctrines.js"))).let { a -> (0 until a.length()).map(a::getJSONObject) } } catch (_: Exception) { emptyList() } }
    var doc by remember { mutableStateOf("") }
    var on by remember { mutableStateOf(Zoom.lanesOn(c).toSet()) }
    var scale by remember { mutableFloatStateOf(.45f) }   // dp per year
    var sel by remember { mutableStateOf<Zoom.It?>(null) }
    var showAll by remember { mutableStateOf(setOf<String>()) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val dens = LocalDensity.current
    var widthPx by remember { mutableFloatStateOf(1080f) }
    val stn = mapOf("affirms" to "affirms", "denies" to "denies", "qualified" to "affirms in a limited sense", "debated" to "read both ways")
    val items = remember(doc) { base + (doctrines.firstOrNull { it.optString("id") == doc }?.let { d -> d.getJSONArray("items").let { a -> (0 until a.length()).map(a::getJSONObject) }.filter { it.has("year") }.map { it ->
        val who = if (it.optString("type") == "bible") it.optJSONArray("ref")?.let { r -> Passage.get(c, r.getString(0), r.getInt(1), r.getInt(2), r.optInt(3))?.label } ?: "" else it.optString("who")
        Zoom.It("dc", it.getInt("year"), it.getInt("year"), who, d.optString("title") + ": " + stn[it.optString("stance")] + ". " + it.optString("note"), "ref-doctrines~" + d.optString("id"), false) } } ?: emptyList()) }
    val lanes = Zoom.LANES.filter { it.first in on || (it.first == "dc" && doc.isNotEmpty()) }
    fun x(y: Int) = (y - Zoom.Y0) * scale
    fun pxPerDp() = with(dens) { 1.dp.toPx() }
    fun goYear(y: Int) = scope.launch { scroll.scrollTo(((x(y)) * pxPerDp() - widthPx / 2).toInt().coerceAtLeast(0)) }
    fun zoomBy(f: Float, cx: Float = widthPx / 2) { val old = scale; val yAt = (scroll.value + cx) / (old * pxPerDp()); scale = (scale * f).coerceIn(.12f, 14f)
        scope.launch { scroll.scrollTo((yAt * scale * pxPerDp() - cx).toInt().coerceAtLeast(0)) } }
    LaunchedEffect(Unit) { goYear(300) }
    // rows: as the page lays them out, each lane's items packed into rows that do not overlap, at most 10 (28 for the 27 books)
    val layout = remember(items, on, doc, scale) { lanes.map { (l, _) ->
        val rows = mutableListOf<Float>(); val cap = if (l == "nt") 28 else 10
        l to items.filter { it.lane == l }.sortedBy { it.a }.mapNotNull { it2 -> val x0 = x(it2.a); val w = maxOf(8f, x(it2.b) - x0); val lw = minOf(w, 2000f) + 6 + minOf(280f, it2.t.length * 7f) + 16
            var r = 0; while (r < rows.size && rows[r] > x0 - 4) r++; if (r == rows.size) rows += x0 + lw else rows[r] = x0 + lw; if (r > cap - 1) null else Triple(it2, r, w) } } }
    // the span in view, in steps of five years so the list below is not redrawn on every frame of a drag
    val inView by remember { androidx.compose.runtime.derivedStateOf { val a = (scroll.value / pxPerDp() / scale + Zoom.Y0).toInt() / 5 * 5; val b = ((scroll.value + widthPx) / pxPerDp() / scale + Zoom.Y0).toInt() / 5 * 5; a to b } }
    val laneCol = mapOf("ep" to p.primary, "nt" to Color(0xFF6E5BA6), "co" to Color(0xFFB0662B), "dc" to Color(0xFF2F7D6D), "pe" to Color(0xFF3F6FA8), "sp" to Color(0xFF7A8F2E), "ev" to p.tertiary)
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(tr("Interactive timeline"), style = MaterialTheme.typography.displaySmall)
                Text(tr("Every episode, council, person and anniversary in one zoomable line, beside when the New Testament books were written, how the faith spread, and the witnesses to a doctrine you choose. Pinch or use the buttons to zoom; drag or scroll sideways to travel; tap anything to open it."),
                    style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Zoom.LANES.filter { it.first != "dc" }.forEach { (k, n) -> val o = k in on
                    Text(tr(n), style = MaterialTheme.typography.labelLarge, color = if (o) p.onPrimary else p.onSurface,
                        modifier = Modifier.background(if (o) laneCol.getValue(k) else p.surfaceContainerHigh, RoundedCornerShape(50)).tap { on = if (o) on - k else on + k; Zoom.saveLanes(c, on) }.padding(horizontal = 12.dp, vertical = 7.dp)) }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Pick(tr("Follow a doctrine"), doctrines.map { it.optString("id") to it.optString("title") }, doc, all = tr("None")) { doc = it }
                Pill("−") { zoomBy(1 / 1.5f) }; Pill("+") { zoomBy(1.5f) }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All" to (-1050 to 2030), "Jesus & apostles" to (-200 to 150), "Fathers & councils" to (100 to 800), "Middle Ages" to (800 to 1500), "Reformation" to (1480 to 1700), "Modern" to (1700 to 2030)).forEach { (n, r) ->
                    Pill(tr(n)) { scale = (widthPx / pxPerDp() / (r.second - r.first)).coerceIn(.12f, 14f); scope.launch { scroll.scrollTo((x(r.first) * pxPerDp()).toInt()) } }
                }
            }
        }
        item {
            val total = (Zoom.Y1 - Zoom.Y0) * scale
            val step = if (scale > 3) 10 else if (scale > 1.2f) 25 else if (scale > .5f) 50 else 100
            var top = 0f
            val laneTops = lanes.map { (l, _) -> val rows = layout.first { it.first == l }.second.maxOfOrNull { it.second + 1 } ?: 0; val t0 = top; top += 22 + rows * 26 + 12; t0 }
            // seasons overlap in time, so they are packed into rows as the page does
            val srow = mutableListOf<Float>()
            val sRows = seasons.map { s -> val l = x(s.getInt(2).coerceAtLeast(Zoom.Y0)); val w = maxOf(4f, x(s.getInt(3)) - l)
                var r = 0; while (r < srow.size && srow[r] > l) r++; if (r == srow.size) srow += l + maxOf(w, 90f) else srow[r] = l + maxOf(w, 90f); r }
            val seasonsTop = 22f; val bodyTop = seasonsTop + srow.size * 26 + 8
            Box(Modifier.fillMaxWidth().height((bodyTop + top + 8).dp).background(p.surfaceContainerLow)
                .onSizeChanged { widthPx = it.width.toFloat() }
                .pointerInput(Unit) { awaitEachGesture {   // two fingers zoom about their midpoint; one finger is left to the sideways scroll
                    awaitFirstDown(requireUnconsumed = false)
                    var d0 = 0f
                    do { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); val ps = e.changes.filter { it.pressed }
                        if (ps.size >= 2) { val dd = (ps[0].position - ps[1].position).getDistance(); if (d0 > 0f && kotlin.math.abs(dd / d0 - 1) > .04f) { zoomBy(dd / d0, (ps[0].position.x + ps[1].position.x) / 2); d0 = dd } else if (d0 == 0f) d0 = dd; ps.forEach { it.consume() } }
                    } while (e.changes.any { it.pressed })
                } }
                .horizontalScroll(scroll)) {
                Box(Modifier.width(total.dp).height((bodyTop + top + 8).dp)) {
                    var y = (kotlin.math.ceil(Zoom.Y0 / step.toDouble()) * step).toInt()
                    while (y <= Zoom.Y1) { if (y % (step * 2) == 0) Text(Zoom.fy(y), style = MaterialTheme.typography.labelSmall, color = p.onSurfaceVariant, modifier = Modifier.offset(x(y).dp, 2.dp))
                        Box(Modifier.offset(x(y).dp, 18.dp).width(1.dp).height((bodyTop + top - 18).dp).background(p.outlineVariant.copy(alpha = if (y % (step * 2) == 0) .5f else .2f))); y += step }
                    seasons.forEachIndexed { i, s -> val l = x(s.getInt(2).coerceAtLeast(Zoom.Y0)); val w = maxOf(4f, x(s.getInt(3)) - l)
                        Text(L10n.tr(c, s.getString(1)), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = p.onSurface,
                            modifier = Modifier.offset(l.dp, (seasonsTop + sRows[i] * 26).dp).width(w.dp).background((if (i % 2 == 0) p.primary else p.tertiary).copy(alpha = .16f), RoundedCornerShape(4.dp))
                                .tap(shape = RoundedCornerShape(4.dp)) { open(s.getString(0)) }.padding(horizontal = 4.dp, vertical = 3.dp)) }
                    lanes.forEachIndexed { li, (l, n) -> val t0 = bodyTop + laneTops[li]; val col = laneCol.getValue(l)
                        Text(tr(n).uppercase(), style = MaterialTheme.typography.labelSmall, color = col, modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset(scroll.value + 8.dp.roundToPx(), t0.dp.roundToPx()) })
                        layout.first { it.first == l }.second.forEach { (it2, r, w) ->
                            Row(Modifier.offset(x(it2.a).dp, (t0 + 20 + r * 26).dp).tap(shape = RoundedCornerShape(6.dp)) { sel = it2 }, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Box(Modifier.width(minOf(w, 2000f).dp).height(8.dp).background(if (it2.disp) col.copy(alpha = .45f) else col, RoundedCornerShape(4.dp)))
                                Text(it2.t, style = MaterialTheme.typography.labelMedium, maxLines = 1, color = if (sel === it2) col else p.onSurface, modifier = Modifier.padding(start = 6.dp).width(minOf(280f, it2.t.length * 7f + 10).dp))
                            }
                        }
                    }
                }
            }
        }
        sel?.let { s -> item(key = "sel") {
            Box(Modifier.padding(horizontal = 20.dp)) { Card {
                Text((tr(Zoom.KIND.getValue(s.lane)) + (if (s.disp) " · " + tr("dating disputed") else "") + " · " + Zoom.fy(s.a) + if (s.b != s.a) "–" + Zoom.fy(s.b).removePrefix("AD ") else "").uppercase(),
                    style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(s.t, style = MaterialTheme.typography.titleLarge)
                if (s.g.isNotEmpty()) Text(s.g, style = MaterialTheme.typography.bodyMedium)
                val go = when { s.lane == "nt" -> s.go.replace("bible~~", "bible~" + BiblePlace.get(c).first + "~"); else -> s.go }
                if (go.isNotEmpty()) Pill(tr(when (s.lane) { "pe" -> "Life & times"; "co" -> "Open on the council map"; else -> "Open" }) + " →") { open(go) }
            } }
        } }
        item { Text(tr("{a} to {b}, side by side").replace("{a}", Zoom.fy(inView.first)).replace("{b}", Zoom.fy(inView.second).removePrefix("AD ")),
            style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) }
        lanes.forEach { (l, n) ->
            val its = items.filter { it.lane == l && it.b >= inView.first && it.a <= inView.second }.sortedBy { it.a }
            if (its.isNotEmpty()) {
                item(key = "lh$l") { Text(tr(n) + "  " + its.size, style = MaterialTheme.typography.titleSmall, color = laneCol.getValue(l), modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                items((if (l in showAll) its else its.take(8)), key = { "r$l${it.a}${it.t}" }) { it2 ->
                    Text(Zoom.fy(it2.a).removePrefix("AD ") + (if (it2.b != it2.a) "–" + Zoom.fy(it2.b).removePrefix("AD ") else "") + "  " + it2.t + if (it2.disp) "  (" + tr("disputed") + ")" else "",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(8.dp)) { sel = it2 }.padding(horizontal = 20.dp, vertical = 6.dp))
                }
                if (its.size > 8 && l !in showAll) item(key = "more$l") { Box(Modifier.padding(horizontal = 20.dp)) { Pill(tr("Show all {n}").replace("{n}", its.size.toString())) { showAll = showAll + l } } }
            }
        }
        item { Box(Modifier.size(32.dp)) }
    }
}
