package org.hcc.history

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The shape every native reference list shares: back, title, a labelled find field, group chips, the rows. */
@Composable
fun <T> ToolList(
    title: String, find: String, empty: String, all: List<T>, key: (T) -> Any,
    text: (T) -> String, group: (T) -> String, close: () -> Unit, row: @Composable (T) -> Unit,
) {
    val p = MaterialTheme.colorScheme
    val groups = remember(all) { all.map(group).filter { it.isNotEmpty() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    var q by rememberSaveable { mutableStateOf("") }
    var g by rememberSaveable { mutableStateOf("") }
    val n = Search.norm(q.trim())
    val list = all.filter { (g.isEmpty() || group(it) == g) && (n.isEmpty() || n in Search.norm(text(it))) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                BackLink(close = close)
                Text(tr(title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
                TextField(q, { q = it }, label = { Text(tr(find)) }, singleLine = true, shape = RoundedCornerShape(16.dp),
                    colors = TextFieldDefaults.colors(focusedContainerColor = p.surfaceContainerHigh, unfocusedContainerColor = p.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth())
            }
            if (groups.size > 1) LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip("All", g.isEmpty()) { g = "" } }
                items(groups) { t -> Chip(t, g == t) { g = if (g == t) "" else t } }
            } else Text("", Modifier.padding(6.dp))
        }
        if (list.isEmpty()) item { Text(empty, style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(20.dp)) }
        items(list, key = key) { row(it) }
    }
}

/** The "← Back" link at the top of every native sub-screen. */
@Composable
fun BackLink(label: String = "Back", close: () -> Unit, modifier: Modifier = Modifier) =
    Text("← " + tr(label), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary,
        modifier = modifier.clickable(role = Role.Button, onClick = close).padding(vertical = 8.dp))


/** Clickable with a little give: the control sinks a touch while pressed and springs back (the app's one press feedback). */
@Composable
fun Modifier.tap(role: Role = Role.Button, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(999.dp), onClick: () -> Unit): Modifier {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val k by androidx.compose.animation.core.animateFloatAsState(if (pressed) .95f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = .55f, stiffness = 700f), label = "press")
    return this.graphicsLayer { scaleX = k; scaleY = k }.clip(shape)
        .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), role = role, onClick = onClick)
}
