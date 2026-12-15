package org.hcc.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

/** The family tree of the churches, drawn from the page's own SVG (assets/native/TREE.json). A tap on a branch, or its row, tells its story. */
@Composable
fun TreeScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { JSONObject(Widgets.asset(c, "native/TREE.json")) }
    val branches = remember { data.getJSONArray("branches").let { a -> (0 until a.length()).map { a.getJSONArray(it) } } }
    val paths = remember { branches.map { PathParser().parsePathString(it.getString(1)).toPath() } }
    var on by rememberSaveable { mutableStateOf("apostolic") }
    val measurer = rememberTextMeasurer()
    val ink = p.onSurfaceVariant
    val unit = .75f   // dp per SVG unit: the 1000-wide tree (labels to ~1060) scrolls a little sideways on a phone
    val w = (1080 * unit).dp; val h = (528 * unit).dp
    val px = with(LocalDensity.current) { unit.dp.toPx() }

    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                BackLink(close = close)
                Text(tr("Family tree of the churches"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
                Text(tr("From one apostolic movement to the families of churches today. Each line is a tradition; it branches where communion broke. Tap a branch to read its story."),
                    style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
            }
            Box(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                Canvas(Modifier.size(w, h).pointerInput(Unit) {
                    detectTapGestures { t ->
                        val x = t.x / px; val y = t.y / px
                        // the nearest branch run: its horizontal stretch, or its label after it
                        branches.minByOrNull { b -> val r = b.getJSONArray(3)
                            val dx = if (x < r.getDouble(0)) r.getDouble(0) - x else if (x > r.getDouble(1) + 200) x - r.getDouble(1) - 200 else 0.0
                            dx + Math.abs(y - r.getDouble(2)) * 2 }?.let { on = it.getString(0) }
                    }
                }) {
                    scale(px, Offset.Zero) {
                        val splits = data.getJSONArray("splits")
                        for (i in 0 until splits.length()) splits.getJSONArray(i).let { s ->
                            drawLine(ink.copy(alpha = .25f), Offset(s.getDouble(0).toFloat(), s.getDouble(1).toFloat() + 6), Offset(s.getDouble(0).toFloat(), 506f), 1f)
                        }
                        branches.forEachIndexed { i, b ->
                            val col = Color(android.graphics.Color.parseColor(b.getString(2)))
                            val sel = b.getString(0) == on
                            drawPath(paths[i], col.copy(alpha = if (sel) 1f else .55f), style = Stroke(if (sel) 7f else 4f, cap = StrokeCap.Round))
                            if (b.isNull(7)) b.getJSONArray(3).let { r -> drawCircle(col, if (sel) 6f else 4f, Offset(r.getDouble(1).toFloat(), r.getDouble(2).toFloat())) }
                        }
                    }
                    // text at screen scale, so it stays crisp
                    fun label(s: String, x: Double, y: Double, color: Color, size: Int = 13) =
                        drawText(measurer, s, Offset(x.toFloat() * px, y.toFloat() * px - size * 1.1f * density), TextStyle(color = color, fontSize = size.sp))
                    val splits = data.getJSONArray("splits")
                    for (i in 0 until splits.length()) splits.getJSONArray(i).let { s -> label(s.getString(2), s.getDouble(0) + 4, s.getDouble(1) + 4, ink, 9) }
                    val axis = data.getJSONArray("axis")
                    for (i in 0 until axis.length()) axis.getJSONArray(i).let { a -> label(a.getString(1), a.getDouble(0) - 12, 524.0, ink, 11) }
                    branches.forEach { b -> b.getJSONArray(4).let { l -> label(b.getString(5), l.getDouble(0), l.getDouble(1) + 2, if (b.getString(0) == on) p.onSurface else ink, 11) } }
                }
            }
            branches.firstOrNull { it.getString(0) == on }?.let { b -> Box(Modifier.padding(20.dp)) { BranchCard(b, open) } }
        }
        items(branches, key = { it.getString(0) }) { b ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { on = b.getString(0) }.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(b.getString(2)))))
                Text(b.getString(5), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(years(b), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
        item {
            Text(tr("Simplified: churches have often re-united, split again, or exist in partial communion. Dates mark the conventional turning points, not the whole process."),
                style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(20.dp))
        }
    }
}

private fun years(b: JSONArray) = "${b.getInt(6)} – " + (if (b.isNull(7)) "today" else b.getInt(7).toString())

@Composable
private fun BranchCard(b: JSONArray, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val ep = b.getString(9)
    Card(onClick = { open(ep) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(b.getString(2)))))
            Text(b.getString(5), style = MaterialTheme.typography.titleLarge)
        }
        Text(years(b), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        Text(b.getString(8), style = MaterialTheme.typography.bodyLarge)
        Text(tr("Read: ") + (Series.episode(c, ep)?.let { it.label + " " + it.title } ?: Titles.of(c, ep)) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary)
    }
}
