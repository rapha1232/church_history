package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** Every page's title and lede (assets/native/titles.json: {id: [title, lede]}), for rows and bookmarks that open pages. */
object Titles {
    private var t: JSONObject? = null
    @Synchronized private fun row(c: android.content.Context, id: String) =
        (t ?: (try { JSONObject(Widgets.asset(c, "native/titles.json")) } catch (_: Exception) { JSONObject() }).also { t = it }).optJSONArray(id)
    fun of(c: android.content.Context, id: String): String = (L10n.row(c, "ep", id) ?: L10n.row(c, "se", id))?.optString(0) ?: row(c, id)?.optString(0)?.let { L10n.tr(c, it) } ?: id
    fun lede(c: android.content.Context, id: String): String = row(c, id)?.optString(1)?.let { L10n.tr(c, it) } ?: ""
}

/** You: the reader's own things, as on the page (js/navigation-studies.js renderYou). The tools open in the page. */
@Composable
fun YouScreen(open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { Reader.data(c) }
    val marks = remember { try { JSONArray(data.optString("marks", "[]")).let { a -> (0 until a.length()).map { a.getString(it) } } } catch (_: Exception) { emptyList() } }
    val studies = remember { try { JSONObject(data.optString("hcc.studies", "{}")).optJSONArray("list")?.length() ?: 0 } catch (_: Exception) { 0 } }
    val work = listOf(
        Triple("ref-notebook", Titles.of(c, "ref-notebook"), Titles.lede(c, "ref-notebook")),
        Triple("studies", "Studies", "$studies · " + L10n.tr(c, "questions with the evidence for and against")),
        Triple("ref-plans", Titles.of(c, "ref-plans"), Titles.lede(c, "ref-plans")),
        Triple("ref-memory", Titles.of(c, "ref-memory"), Titles.lede(c, "ref-memory")),
        Triple("ref-journal", Titles.of(c, "ref-journal"), Titles.lede(c, "ref-journal")),
        Triple("ref-workspaces", Titles.of(c, "ref-workspaces"), Titles.lede(c, "ref-workspaces")),
    )
    val settings = listOf(
        Triple("ref-settings", "Settings", "Look, tradition, language, backup, Bible editions, offline packs and updates"),
        Triple("ref-charter", Titles.of(c, "ref-charter"), "How texts are chosen and corrected; the app collects nothing."),
    )
    val notes = remember { entries(c) }
    val top = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var year by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), state = top, contentPadding = PaddingValues(bottom = 24.dp)) {
        // Figma 15: "Kept on this phone" over the title, search at the right
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Kept on this phone"), style = caption, color = p.onSurfaceVariant)
                    Text(tr("You"), style = MaterialTheme.typography.displayMedium)
                }
                IconBtn(Icons.search, tr("Search")) { open("search") }
            }
        }
        // The Church in a Year as a ring; a tap opens the day's readings
        item {
            val done = remember(year) { Year.done(c) }
            val f = done.size / Year.DAYS.toFloat()
            Column(Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.primaryContainer).animateContentSize()) {
                Row(Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(28.dp)) { year = !year }.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    val gold = p.primary; val track = p.primary.copy(.25f)
                    Box(Modifier.size(84.dp).drawBehind {
                        val st = Stroke(7.dp.toPx(), cap = StrokeCap.Round); val inset = 3.5.dp.toPx()
                        drawArc(track, 0f, 360f, false, topLeft = Offset(inset, inset), size = Size(size.width - 2 * inset, size.height - 2 * inset), style = st)
                        drawArc(gold, -90f, 360f * f, false, topLeft = Offset(inset, inset), size = Size(size.width - 2 * inset, size.height - 2 * inset), style = st)
                    }, contentAlignment = Alignment.Center) { Text("${(f * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = p.primary) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("The Church in a Year"), style = MaterialTheme.typography.titleLarge, color = p.onPrimaryContainer)
                        Text(tr("Day") + " ${Year.current(done)} " + tr("of") + " ${Year.DAYS}", style = MaterialTheme.typography.bodySmall, color = p.onPrimaryContainer.copy(.8f))
                        Text(tr("No streaks. Pick up where you stopped."), style = caption, color = p.primary)
                    }
                }
                if (year) Box(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) { YearCard(open) }
            }
        }
        // your work as a grid of cards (Figma 15)
        item {
            val tiles = listOf(
                Triple("ref-notebook", Icons.highlight, "${notes.size}"), Triple("bookmarks", Icons.bookmark, "${marks.size}"),
                Triple("studies", Icons.layers, "$studies"), Triple("ref-journal", Icons.note, ""),
                Triple("ref-memory", Icons.heart, ""), Triple("ref-plans", Icons.book, ""))
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tiles.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { (id, ic, n) ->
                    val t = when (id) { "bookmarks" -> tr("Bookmarks"); "studies" -> tr("Studies"); else -> Titles.of(c, id) }
                    Column(Modifier.weight(1f).height(112.dp).clip(RoundedCornerShape(20.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(20.dp))
                        .tap(shape = RoundedCornerShape(20.dp)) { if (id == "bookmarks") scope.launch { top.animateScrollToItem(5) } else open(id) }.padding(16.dp)) {
                        androidx.compose.material3.Icon(ic, null, Modifier.size(22.dp), tint = p.onSurface)
                        Box(Modifier.weight(1f))
                        Text(t, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (n.isNotEmpty() && n != "0") Text(n, style = caption, color = p.onSurfaceVariant)
                    }
                } } }
            }
        }
        // the newest notes, with a gold rule, as in the design
        val recent = notes.filter { it.note.isNotEmpty() || it.text.isNotEmpty() }.take(2)
        item { SectionHeader(tr("Recent notes"), if (notes.isNotEmpty()) tr("All") else null, Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 12.dp)) { open("ref-notebook") } }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (recent.isEmpty()) Card { Text(tr("Highlights and notes you make in the Bible and the episodes appear here."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) }
                recent.forEach { e -> Card({ open(e.open) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(3.dp, 14.dp).background(p.primary, RoundedCornerShape(2.dp)))
                        Text(e.where, style = caption, color = p.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
                    }
                    Text(e.note.ifEmpty { e.text }, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                } }
            }
        }
        item { Heading("Bookmarks") }
        item {
            if (marks.isEmpty()) Box(Modifier.padding(horizontal = 16.dp)) { Card { Text(tr("Tap the bookmark on any page to keep it here."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant) } }
            else Group(marks.map { id -> val ep = Series.episode(c, id); Triple(ep?.title ?: Titles.of(c, id), ep?.label ?: "") { open(id) } })
        }
        item { Heading("On this phone") }
        item { Group((work.filter { it.first == "ref-workspaces" } + settings).map { (id, t, sub) -> Triple(t, sub) { open(id) } }) }
    }
    TopTitle(tr("You"), remember { androidx.compose.runtime.derivedStateOf { top.firstVisibleItemIndex > 0 } }.value)
    }
}

/** Rows in one card with thin rules between them, as on the page (.ed21-rows). */
@Composable
private fun Group(rows: List<Triple<String, String, () -> Unit>>) = Box(Modifier.padding(horizontal = 16.dp)) {
    Card {
        rows.forEachIndexed { i, (t, sub, go) ->
            if (i > 0) androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(.08f))
            Go(t, tr(sub), go)
        }
    }
}

@Composable
private fun Heading(t: String) = Text(tr(t), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 16.dp, top = 28.dp, bottom = 12.dp))
