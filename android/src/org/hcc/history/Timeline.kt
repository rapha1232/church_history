package org.hcc.history

import androidx.compose.foundation.background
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
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("← Back", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = p.primary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = close).padding(vertical = 8.dp))
                Text("Master chronology", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tracks.entries.toList()) { (id, t) -> Chip(t.first, id !in off) { off = if (id in off) off - id else off + id } }
            }
        }
        items(shown) { e ->
            val link = e.optString(4)
            Row(Modifier.fillMaxWidth().then(if (link.isNotEmpty()) Modifier.clickable(role = Role.Button) { open(link) } else Modifier)
                .padding(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(tracks[e.optString(3)]?.second ?: p.onSurfaceVariant))
                Column(Modifier.weight(1f)) {
                    Text(e.optString(1), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                    Text(e.optString(2), style = MaterialTheme.typography.bodyLarge)
                    if (link.isNotEmpty()) Text(Titles.of(c, link) + " →", style = MaterialTheme.typography.bodyMedium, color = p.primary)
                }
            }
        }
    }
}
