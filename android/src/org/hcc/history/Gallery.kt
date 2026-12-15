package org.hcc.history

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.json.JSONArray
import org.json.JSONObject

/** The image atlas: every picture in the edition, by group, found by name; a tap shows it whole. */
@Composable
fun GalleryScreen(close: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { JSONObject(Widgets.asset(c, "native/GALLERY.json")) }
    val groups = remember { data.getJSONArray("groups").let { g -> (0 until g.length()).associate { g.getJSONArray(it).let { r -> r.getString(0) to r.getString(1) } } } }
    val all = remember { data.getJSONArray("images").let { a -> (0 until a.length()).map { a.getJSONArray(it) } } }
    var big by remember { mutableStateOf<JSONArray?>(null) }
    ToolList("Image atlas", "Find a picture", "No picture by that name.", all, { it.getString(0) }, { it.getString(2) + " " + it.getString(3) },
        { groups[it.getString(1)] ?: "" }, close) { im ->
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Enlarge") { big = im }.padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).background(p.surfaceContainerHigh)) {
                assetImage("img/${im.getString(0)}.webp", 8)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
            }
            Column(Modifier.weight(1f)) {
                Text(im.getString(2), style = MaterialTheme.typography.titleMedium)
                Text(im.getString(3), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 2)
            }
        }
    }
    big?.let { im ->
        Dialog({ big = null }) {
            Column(Modifier.clip(RoundedCornerShape(16.dp)).background(p.surface).clickable(role = Role.Button, onClickLabel = "Close") { big = null }.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                assetImage("img/${im.getString(0)}.webp", 1)?.let { Image(it, contentDescription = im.getString(3), contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))) }
                Text(im.getString(2), style = MaterialTheme.typography.titleMedium)
                Text(im.getString(3), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
    }
}
