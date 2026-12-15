package org.hcc.history

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** The gazetteer: ninety-odd places by region, found by name; each opens a card with its map, history, people and pictures. */
@Composable
fun PlacesScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { JSONObject(Widgets.asset(c, "native/PLACES.json")) }
    val regions = remember { data.getJSONArray("regions").let { a -> (0 until a.length()).map(a::getString) } }
    val all = remember { data.getJSONObject("places").let { o -> o.keys().asSequence().map { it to o.getJSONObject(it) }.sortedBy { it.second.getString("n") }.toList() } }
    var picked by remember { mutableStateOf(data.getJSONObject("places").optJSONObject(toolArg)) }
    ToolList("Places", "Find a place", "No place by that name.", all, { it.first }, { it.second.getString("n") + " " + it.second.optJSONArray("aka")?.join(" ") },
        { regions.getOrElse(it.second.optInt("r")) { "" } }, close) { (_, pl) ->
        Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { picked = pl }.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text(pl.getString("n"), style = MaterialTheme.typography.titleMedium)
            pl.optJSONArray("t")?.optJSONArray(0)?.optString(0)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 2) }
        }
    }
    picked?.let { PlaceSheet(it, { picked = null }) { h -> picked = null; open(h) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceSheet(pl: JSONObject, close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val land = remember { Maps.data(c).getString("landR") }
    val at = Maps.geoXY(pl.getDouble("lat"), pl.getDouble("lon"))
    ModalBottomSheet(close) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(pl.getString("n"), style = MaterialTheme.typography.displaySmall)
            pl.optJSONArray("aka")?.let { Text(tr("Also: ") + (0 until it.length()).joinToString(", ") { i -> it.getString(i) }, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
            SvgMap(land, floatArrayOf(at.x - 110, at.y - 70, 220f, 140f), listOf(Pin(at, p.primary, pl.getString("n"), big = true)))
            Text(tr("%.2f°N, %.2f°E").format(pl.getDouble("lat"), pl.getDouble("lon")), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
            rows(pl.optJSONArray("t")).forEach { r -> Linked(r.getString(0), r.optString(1), open) }
            val dated = rows(pl.optJSONArray("tl")).map { it.getString(0) to (it.getString(1) to it.optString(2)) } + rows(pl.optJSONArray("sp")).map { it.get(0).toString() to (it.getString(1) to it.optString(2)) }
            if (dated.isNotEmpty()) {
                Text(tr("Through time"), style = MaterialTheme.typography.titleLarge)
                dated.sortedBy { it.first.filter(Char::isDigit).toIntOrNull() ?: 0 }.forEach { (y, r) -> Linked("$y · ${r.first}", r.second, open) }
            }
            pl.optJSONArray("pe")?.let { pe ->
                Text(tr("People"), style = MaterialTheme.typography.titleLarge)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0 until pe.length()) People.get(c, pe.getString(i))?.let { who -> Chip(who.optString("name"), false) { open(pe.getString(i)) } }
                }
            }
            pl.optJSONArray("im")?.let { im ->
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items((0 until im.length()).map(im::getString)) { id -> assetImage("img/$id.webp", 4)?.let {
                        Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(160.dp, 120.dp).clip(RoundedCornerShape(12.dp))) } }
                }
            }
            pl.optJSONArray("ep")?.let { ep ->
                Text(tr("Told in"), style = MaterialTheme.typography.titleLarge)
                for (i in 0 until minOf(8, ep.length())) ep.getJSONArray(i).getString(0).let { id ->
                    Text((Series.episode(c, id)?.let { it.label + " · " + it.title } ?: Titles.of(c, id)) + " →", style = MaterialTheme.typography.bodyLarge, color = p.primary,
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { open(id) }.padding(vertical = 4.dp))
                }
            }
        }
    }
}

private fun rows(a: JSONArray?) = a?.let { (0 until it.length()).mapNotNull(it::optJSONArray) } ?: emptyList()

@Composable
private fun Linked(text: String, ep: String, open: (String) -> Unit) {
    val c = LocalContext.current
    Column(Modifier.fillMaxWidth().then(if (ep.isNotEmpty()) Modifier.clickable(role = Role.Button) { open(ep) } else Modifier)) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
        if (ep.isNotEmpty()) Text((Series.episode(c, ep)?.title ?: Titles.of(c, ep)) + " →", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}
