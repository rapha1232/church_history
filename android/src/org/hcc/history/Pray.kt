package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

/** The prayer book (src/data/PRAYERS.json, shipped in assets/native): themes, traditions and 146 prayers. */
object Prayers {
    data class Prayer(val id: String, val title: String, val trad: String, val themes: List<String>, val src: String, val note: String, val text: String, val ref: String)

    private var data: JSONObject? = null
    @Synchronized private fun data(c: Context) = data ?: (try { JSONObject(Widgets.asset(c, "native/PRAYERS.json")) } catch (_: Exception) { JSONObject() }).also { data = it }

    private fun pairs(c: Context, key: String): List<Pair<String, String>> =
        data(c).optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r -> r.getString(0) to L10n.tr(c, r.getString(1)) } } } ?: emptyList()
    fun themes(c: Context) = pairs(c, "themes")
    fun trads(c: Context) = pairs(c, "trads").toMap()

    private var cached: Pair<String, List<Prayer>>? = null
    @Synchronized fun list(c: Context): List<Prayer> = L10n.lang(c).let { l -> cached?.takeIf { it.first == l }?.second ?: load(c).also { cached = l to it } }
    private fun load(c: Context): List<Prayer> = data(c).optJSONArray("list")?.let { a ->
        (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            val th = o.optJSONArray("th") ?: JSONArray()
            val r = L10n.row(c, "prx", o.getString("id"))   // the prayer in the reader's language, where the page has it
            Prayer(o.getString("id"), r?.optString(0) ?: o.optString("t"), o.optString("tr"), (0 until th.length()).map { th.getString(it) }, r?.optString(1) ?: o.optString("src"), r?.optString(2) ?: o.optString("n"), r?.optString(3) ?: o.optString("x"), o.optString("r"))
        }
    } ?: emptyList()

    /** The theme of the hour and the prayer for it, chosen as the page does (js/prayers.js hourTheme, forHour). */
    fun hourTheme(h: Int) = when { h < 5 -> "night"; h < 11 -> "morning"; h < 14 -> "midday"; h < 21 -> "evening"; else -> "night" }

    /** Days since 1970 for today's date, as js/util.js dayNo(). */
    fun dayNo(): Long {
        val now = Calendar.getInstance()
        val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)) }
        return u.timeInMillis / 86_400_000L
    }

    fun forHour(c: Context): Prayer? {
        val all = list(c); val th = hourTheme(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        val l = all.filter { th in it.themes && it.text.isNotEmpty() && it.text.length < 900 }
        return if (l.isEmpty()) all.firstOrNull() else l[(dayNo() % l.size).toInt()]
    }

    /** A prayer from the Bible ("Psalm 23:1-6"), in the WEB, whose numbering the references use. */
    fun scripture(c: Context, ref: String): List<Bible.Verse>? {
        val m = Regex("^(.+) (\\d+):(\\d+)(?:-(\\d+))?$").matchEntire(ref.trim()) ?: return null
        val name = m.groupValues[1].let { if (it == "Psalm") "Psalms" else it }
        val book = Bible.editions(c).firstOrNull { it.id == "web" }?.books?.firstOrNull { it.name == name } ?: return null
        val from = m.groupValues[3].toInt(); val to = m.groupValues[4].toIntOrNull() ?: from
        return Bible.chapter(c, book, m.groupValues[2].toInt())?.filter { it.n in from..to }
    }
}

/** A prayer's text: paragraphs and lines; ℣ and ℟ for versicles and responses; [optional] passages and N. in italics. */
private fun prayerText(x: String, muted: androidx.compose.ui.graphics.Color, accent: androidx.compose.ui.graphics.Color): AnnotatedString = buildAnnotatedString {
    var optional = false
    x.split(Regex("\n\n+")).forEachIndexed { pi, par ->
        if (pi > 0) append("\n\n")
        par.split("\n").forEachIndexed { li, raw ->
            if (li > 0) append("\n")
            var l = raw
            when {
                l.startsWith("V. ") -> { withStyle(SpanStyle(color = accent)) { append("℣ ") }; l = l.drop(3) }
                l.startsWith("R. ") -> { withStyle(SpanStyle(color = accent)) { append("℟ ") }; l = l.drop(3) }
            }
            if (l.startsWith("[")) optional = true
            val style = if (optional) SpanStyle(color = muted, fontStyle = FontStyle.Italic) else SpanStyle()
            withStyle(style) {
                var i = 0
                Regex("\\bN\\.(?=[\\s,.;:]|$)").findAll(l).forEach { m -> append(l.substring(i, m.range.first)); withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = accent)) { append("N.") }; i = m.range.last + 1 }
                append(l.substring(i))
            }
            if (l.endsWith("]")) optional = false
        }
    }
}

@Composable
fun PrayScreen(open: (String) -> Unit, initial: String? = null) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val all = remember { Prayers.list(c) }
    val themes = remember { Prayers.themes(c) }
    val trads = remember { Prayers.trads(c) }
    val now = remember { Prayers.forHour(c) }
    val favs = remember { Reader.data(c).optString("hcc.prayers.fav").let { s -> try { JSONArray(s).let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } } catch (_: Exception) { emptySet() } } }
    var theme by rememberSaveable { mutableStateOf("") }
    var reading by rememberSaveable { mutableStateOf(initial) }
    var calendar by rememberSaveable { mutableStateOf(false) }
    if (calendar) { androidx.activity.compose.BackHandler { calendar = false }; CalendarScreen(open) { calendar = false }; return }
    reading?.let { id -> all.firstOrNull { it.id == id }?.let { pr -> androidx.activity.compose.BackHandler { reading = null }; PrayerView(pr, trads[pr.trad] ?: "") { reading = null }; return } }

    val shown = all.filter { theme.isEmpty() || theme in it.themes }.sortedByDescending { it.id in favs }   // the reader's favourites first
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Text(tr("Pray"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 16.dp)) }
        if (now != null) item {
            Box(Modifier.padding(horizontal = 20.dp)) {
                Card(onClick = { reading = now.id }) {
                    Text(tr("FOR THIS HOUR"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                    Text(now.title, style = MaterialTheme.typography.titleLarge)
                    Text(prayerText(now.text.lineSequence().take(3).joinToString("\n"), p.onSurfaceVariant, p.primary), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant)
                }
            }
        }
        item {
            // the prayer tools
            val more = listOf("The Daily Office" to "ref-office", "My rule of prayer" to "ref-rule", "Prayer beads" to "ref-counter",
                "Examination of conscience" to "ref-examen")
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip("Church calendar", false) { calendar = true } }
                items(more) { (label, hash) -> Chip(label, false) { open(hash) } }
            }
        }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Chip("All", theme.isEmpty()) { theme = "" } }
                items(themes) { (id, label) -> Chip(label, theme == id) { theme = if (theme == id) "" else id } }
            }
        }
        items(shown) { pr ->
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { reading = pr.id }.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text((if (pr.id in favs) "★ " else "") + pr.title, style = MaterialTheme.typography.titleLarge)
                Text(trads[pr.trad] ?: "", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PrayerView(pr: Prayers.Prayer, trad: String, close: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val verses by produceState<List<Bible.Verse>?>(null, pr.ref) { if (pr.ref.isNotEmpty()) value = withContext(Dispatchers.IO) { Prayers.scripture(c, pr.ref) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(24.dp)) {
        item {
            BackLink("Pray", close)
            Text(trad.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
            Text(pr.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 4.dp, bottom = 20.dp))
            when {
                pr.text.isNotEmpty() -> Text(prayerText(pr.text, p.onSurfaceVariant, p.primary), style = MaterialTheme.typography.bodyLarge)
                verses != null -> Text(verses!!.joinToString(" ") { it.text.replace(Regex("[\\[\\]]"), "") }, style = MaterialTheme.typography.bodyLarge)
            }
            Text((if (pr.ref.isNotEmpty()) pr.ref + " · WEB" else pr.src), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 20.dp))
            if (pr.note.isNotEmpty()) Text(pr.note, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

/** A filter chip: tonal, ink when chosen (polish.css). */
@Composable
internal fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    val bg by androidx.compose.animation.animateColorAsState(if (on) p.onSurface else p.surfaceContainerHigh, label = "chip")
    val fg by androidx.compose.animation.animateColorAsState(if (on) p.surface else p.onSurface, label = "chipText")
    Box(Modifier.heightIn(min = 40.dp).tap(onClick = onClick).background(bg).padding(horizontal = 16.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(tr(label), style = MaterialTheme.typography.bodyMedium, color = fg)
    }
}
