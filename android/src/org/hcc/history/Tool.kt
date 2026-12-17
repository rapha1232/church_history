package org.hcc.history

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn

/** The shape every native reference list shares: back, title, a labelled find field, group chips, the rows. */
@Composable
fun <T> ToolList(
    title: String, find: String, empty: String, all: List<T>, key: (T) -> Any,
    text: (T) -> String, group: (T) -> String, close: () -> Unit, extra: @Composable () -> Unit = {}, row: @Composable (T) -> Unit,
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
            if (groups.size > 1) androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) { Pick("Show", groups.map { it to it }, g) { g = it } } else Text("", Modifier.padding(6.dp))
            extra()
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
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current   // a light tick under the finger, as native buttons give
    val k by androidx.compose.animation.core.animateFloatAsState(if (pressed) .95f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = .55f, stiffness = 700f), label = "press")
    return this.graphicsLayer { scaleX = k; scaleY = k }.clip(shape)
        .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), role = role, onClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.ContextClick); onClick() })
}

/** A compact filter: one pill showing the choice ("Theme: Morning ▾") that opens a menu, instead of a long row of chips.
 *  all: the "no filter" entry, shown first (null when one option must be chosen). */
@Composable
internal fun Pick(label: String, options: List<Pair<String, String>>, value: String, all: String? = "All", onPick: (String) -> Unit) {
    val p = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val set = value.isNotEmpty() && options.any { it.first == value }
    val cur = options.firstOrNull { it.first == value }?.second ?: tr(all ?: options.firstOrNull()?.second ?: "")
    androidx.compose.foundation.layout.Box {
        androidx.compose.foundation.layout.Row(Modifier.heightIn(min = 40.dp).tap { open = true }
            .background(if (set && all != null) p.primary else p.surfaceContainerHigh, RoundedCornerShape(999.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            val fg = if (set && all != null) p.onPrimary else p.onSurface
            Text(tr(label) + "  ", style = MaterialTheme.typography.labelMedium, color = fg.copy(.7f))
            Text(cur, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = fg, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
            Text("  ▾", style = MaterialTheme.typography.bodyMedium, color = fg)
        }
        androidx.compose.material3.DropdownMenu(open, { open = false }, Modifier.heightIn(max = 440.dp), shape = RoundedCornerShape(16.dp), containerColor = p.surfaceContainer) {
            (listOfNotNull(all?.let { "" to tr(it) }) + options).forEach { (k, l) ->
                androidx.compose.material3.DropdownMenuItem(text = { Text(l, fontWeight = if (k == value || (k.isEmpty() && !set)) FontWeight.SemiBold else null) },
                    trailingIcon = if (k == value || (k.isEmpty() && !set)) ({ Text("✓", color = p.primary) }) else null,
                    onClick = { open = false; onPick(k) })
            }
        }
    }
}

/** "Deleted · Undo" for a few seconds after a delete (js/ux.js HCCToast with an action): keep() snapshots the stored key first. */
object Undo {
    var msg by androidx.compose.runtime.mutableStateOf<String?>(null); private set
    private var restore: (() -> Unit)? = null
    fun keep(c: android.content.Context, key: String, msg: String, refresh: () -> Unit) {
        val old = Reader.data(c).optString(key, "")
        restore = { if (old.isNotEmpty()) Reader.put(c, key, old); refresh() }; this.msg = msg
    }
    fun run() { restore?.invoke(); restore = null; msg = null }
    fun drop() { restore = null; msg = null }
}

@Composable
fun UndoHost() {
    val m = Undo.msg
    androidx.compose.runtime.LaunchedEffect(m) { if (m != null) { kotlinx.coroutines.delay(6000); Undo.drop() } }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 88.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
        androidx.compose.animation.AnimatedVisibility(m != null, enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.onSurface).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(m ?: ""), color = MaterialTheme.colorScheme.background, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(tr("Undo"), color = MaterialTheme.colorScheme.inversePrimary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(role = Role.Button) { Undo.run() }.padding(12.dp))
            }
        }
    }
}
