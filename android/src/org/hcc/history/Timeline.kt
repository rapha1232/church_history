package org.hcc.history

import androidx.compose.foundation.background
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
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            // Figma 12b: back, the title, the tracks as chips, then each event as a pill in its track's pigment on a spine of years
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBtn(Icons.back, tr("Back"), onClick = close)
                Text(tr("Master chronology"), style = MaterialTheme.typography.headlineLarge)
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tracks.entries.toList()) { (id, t) -> Chip(t.first, id !in off) { off = if (id in off) off - id else off + id } }
            }
        }
        items(shown) { e ->
            val link = e.optString(4)
            val col = tracks[e.optString(3)]?.second ?: p.onSurfaceVariant
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(e.optString(1), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = p.primary, modifier = Modifier.width(72.dp).padding(top = 14.dp))
                Box(Modifier.width(1.dp).fillMaxHeight().background(p.outlineVariant))
                Column(Modifier.weight(1f).padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp)).background(col.copy(.14f)).border(1.dp, col.copy(.55f), RoundedCornerShape(16.dp))
                    .then(if (link.isNotEmpty()) Modifier.clickable(role = Role.Button) { open(link) } else Modifier).padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(e.optString(2), style = MaterialTheme.typography.bodyMedium)
                    if (link.isNotEmpty()) Text(Titles.of(c, link) + " →", style = caption, color = p.primary, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
