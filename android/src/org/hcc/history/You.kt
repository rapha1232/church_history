package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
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
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Text(tr("You"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, top = 12.dp))
            Text(tr("Your notes, studies, plans and bookmarks, kept on this device. Back them up to a file in Settings."), style = MaterialTheme.typography.bodyMedium,
                color = p.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
        item { Heading("Your work") }
        items(work) { (id, title, sub) -> Row(title, sub) { open(id) } }
        item { Heading("Bookmarks") }
        if (marks.isEmpty()) item { Text(tr("Tap the bookmark on any page to keep it here."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp)) }
        items(marks) { id -> val ep = Series.episode(c, id); Row(ep?.title ?: Titles.of(c, id), ep?.label ?: "") { open(id) } }
        item { Heading("Settings") }
        items(settings) { (id, title, sub) -> Row(title, sub) { open(id) } }
    }
}

@Composable
private fun Heading(t: String) = Text(tr(t), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 4.dp))

@Composable
private fun Row(title: String, sub: String, onClick: () -> Unit) {
    Column(Modifier.padding(horizontal = 8.dp).fillMaxWidth().tap(shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(tr(title), style = MaterialTheme.typography.bodyLarge)
        if (sub.isNotEmpty()) Text(tr(sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}
