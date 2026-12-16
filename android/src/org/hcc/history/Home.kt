package org.hcc.history

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.absoluteValue

/** Today's richer blocks, as on the page: the season carousel (series hero), The Church in a Year (js/year-plan.js),
 *  Today in the Church's year (js/calendar.js mountHome) and a prayer for this hour (js/prayers.js). */

private val GOLD = Color(0xFFE0B45A)

/** The seasons, one card each, swiped sideways; the picture drifts a little slower than the card. */
@Composable
internal fun SeasonHero(open: (String) -> Unit) {
    val c = LocalContext.current
    val seasons = remember { Series.seasons(c) }
    if (seasons.isEmpty()) return
    val pager = rememberPagerState { seasons.size }
    Column(Modifier.fillMaxWidth()) {
        HorizontalPager(pager, pageSpacing = 12.dp, key = { seasons[it].id }) { i ->
            val s = seasons[i]
            Box(Modifier.fillMaxWidth().height(420.dp).appear().clip(RoundedCornerShape(24.dp)).background(Color(0xFF221D18))
                .tap(shape = RoundedCornerShape(24.dp)) { open(s.id) }) {
                assetImage("img/${s.img}.webp", 2)?.let {
                    Image(it, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().shared("season-${s.id}").graphicsLayer { translationX = (pager.currentPage - i + pager.currentPageOffsetFraction) * size.width / 3; scaleX = 1.12f; scaleY = 1.12f })
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(.15f), .45f to Color.Black.copy(.55f), 1f to Color.Black.copy(.92f))))
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text((s.label + if (s.period.isNotEmpty()) "  ·  " + s.period else "").uppercase(), style = MaterialTheme.typography.labelMedium, color = GOLD)
                    Text(s.title, style = MaterialTheme.typography.displaySmall, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (s.intro.isNotEmpty()) Text(s.intro, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(.82f), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        s.episodes.firstOrNull()?.let { e ->
                            HeroButton("▶  " + tr("Play") + " " + e.label.replace(" · ", " "), Color(0xFFF3ECE0), Color(0xFF1B1714)) { open(e.id) }
                        }
                        HeroButton(tr("Episodes"), Color.White.copy(.18f), Color.White) { open(s.id) }
                    }
                }
            }
        }
        // where you are among the seasons: the current dash grows
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
            repeat(seasons.size) { i ->
                val on = i == pager.currentPage
                val w by animateDpAsState(if (on) 20.dp else 6.dp, label = "dot")
                Box(Modifier.width(w).height(4.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(.18f)))
            }
        }
    }
}

@Composable
private fun HeroButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(Modifier.height(46.dp).tap(shape = RoundedCornerShape(14.dp), onClick = onClick).background(bg, RoundedCornerShape(14.dp)).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center) { Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = fg) }
}

/** The Church in a Year (js/year-plan.js): 365 days, each an episode, a Bible chapter, a psalm and a prayer. Progress is the page's own (hcc.year). */
object Year {
    const val DAYS = 365
    private val BOOKS = listOf("MAT" to 28, "MAR" to 16, "LUK" to 24, "JOH" to 21, "ACT" to 28, "ROM" to 16, "1CO" to 16, "2CO" to 13, "GAL" to 6, "EPH" to 6, "PHI" to 4,
        "COL" to 4, "1TH" to 5, "2TH" to 3, "1TI" to 6, "2TI" to 4, "TIT" to 3, "PHM" to 1, "HEB" to 13, "JAM" to 5, "1PE" to 5, "2PE" to 3, "1JO" to 5, "2JO" to 1, "3JO" to 1,
        "JUD" to 1, "REV" to 22, "GEN" to 50, "PRO" to 31, "RUT" to 4, "JON" to 4, "MIC" to 7, "MAL" to 4, "HAB" to 3, "HAG" to 2)
    private val NAMES = listOf("Matthew", "Mark", "Luke", "John", "Acts", "Romans", "1 Corinthians", "2 Corinthians", "Galatians", "Ephesians", "Philippians", "Colossians",
        "1 Thessalonians", "2 Thessalonians", "1 Timothy", "2 Timothy", "Titus", "Philemon", "Hebrews", "James", "1 Peter", "2 Peter", "1 John", "2 John", "3 John", "Jude",
        "Revelation", "Genesis", "Proverbs", "Ruth", "Jonah", "Micah", "Malachi", "Habakkuk", "Haggai")
    /** The 365 chapters: [code, name, chapter]. */
    val CH: List<Triple<String, String, Int>> = BOOKS.flatMapIndexed { i, (b, n) -> (1..n).map { Triple(b, NAMES[i], it) } }
    class Day(val n: Int, val ep: Series.Episode?, val epNew: Boolean, val ch: Triple<String, String, Int>, val ps: Int, val pr: Prayers.Prayer?)

    fun day(c: Context, n: Int): Day {
        val eps = Series.seasons(c).flatMap { it.episodes }
        fun epOf(k: Int) = eps.getOrNull(minOf(eps.size - 1, (k - 1) * eps.size / DAYS))
        val pr = Prayers.list(c).filter { it.text.isNotEmpty() }
        val ep = epOf(n)
        return Day(n, ep, n == 1 || epOf(n - 1)?.id != ep?.id, CH[(n - 1) % CH.size], (n - 1) % 150 + 1, pr.getOrNull((n - 1) * 7 % maxOf(1, pr.size)))
    }
    fun done(c: Context): List<Int> = Reader.obj(c, "hcc.year")?.optJSONArray("done")?.let { a -> (0 until a.length()).map { a.optInt(it) }.filter { it in 1..DAYS } } ?: emptyList()
    fun started(c: Context) = Reader.obj(c, "hcc.year") != null
    fun current(d: List<Int>) = (1..DAYS).firstOrNull { it !in d } ?: DAYS
    fun toggle(c: Context, n: Int) {
        val d = done(c).toMutableSet().apply { if (!remove(n)) add(n) }.sorted()
        Reader.put(c, "hcc.year", JSONObject().put("done", JSONArray(d)).toString())
    }
}

@Composable
internal fun YearCard(open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    val done = remember(rev) { Year.done(c) }
    val started = remember(rev) { Year.started(c) }
    val cur = Year.current(done)
    var view by rememberSaveable { mutableIntStateOf(0) }
    val n = if (view == 0) cur else view
    val d = remember(n) { Year.day(c, n) }
    val isDone = n in done
    val ed = remember { BiblePlace.get(c).first }
    Card {
        Column(Modifier.animateContentSize()) {
            Text(tr("The Church in a Year") + " · " + tr("Day") + " $n " + tr("of") + " ${Year.DAYS}", style = MaterialTheme.typography.titleLarge)
            if (!started) Text(tr("A year through the whole story, one short episode at a time, with a Bible chapter, a psalm and a prayer each day. No streaks: skip a day and pick up where you left off."),
                style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            d.ep?.let { e -> YearRow(if (d.epNew) "Episode" else "Episode, continued", listOf(e.title to { open(e.id) }), e.label + " · " + e.min + " min") }
            YearRow("Bible", listOf("${d.ch.second} ${d.ch.third}" to { open("bible~$ed~${d.ch.first}~${d.ch.third}~1") }, tr("Psalm") + " ${d.ps}" to { open("bible~$ed~PSA~${d.ps}~1") }))
            d.pr?.let { pr -> YearRow("Prayer", listOf(pr.title to { open("prayer:" + pr.id) })) }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val label = if (isDone) "Read ✓" else if (started) "Mark as read" else "Start: mark day 1 as read"
                Box(Modifier.height(44.dp).tap { Year.toggle(c, n); if (!isDone && view == n) view = 0; rev++ }
                    .background(if (isDone) p.surfaceContainerHigh else p.onSurface, RoundedCornerShape(999.dp)).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text(tr(label), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = if (isDone) p.onSurface else p.surface)
                }
                Box(Modifier.weight(1f))
                if (view != 0 && view != cur) RoundIcon(tr("Today")) { view = 0 }
                RoundIcon("‹", n > 1) { view = (n - 1).let { if (it == cur) 0 else it } }
                RoundIcon("›", n < Year.DAYS) { view = (n + 1).let { if (it == cur) 0 else it } }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val f by animateFloatAsState(done.size / Year.DAYS.toFloat(), label = "year")
                Box(Modifier.weight(1f)) { Progress(f.toDouble()) }
                Text("${done.size} " + tr("of") + " ${Year.DAYS} " + tr("days read"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun YearRow(kind: String, links: List<Pair<String, () -> Unit>>, sub: String = "") {
    val p = MaterialTheme.colorScheme
    HorizontalDivider(Modifier.padding(top = 12.dp), color = p.onSurface.copy(.08f))
    Text(tr(kind).uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        links.forEachIndexed { i, (t, go) ->
            if (i > 0) Text("·", color = p.onSurfaceVariant)
            Text(t, style = MaterialTheme.typography.titleMedium, color = p.primary, modifier = Modifier.clip(RoundedCornerShape(6.dp)).tap(shape = RoundedCornerShape(6.dp), onClick = go))
        }
    }
    if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
}

@Composable
private fun RoundIcon(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    Box(Modifier.height(44.dp).then(if (label.length == 1) Modifier.width(44.dp) else Modifier).then(if (enabled) Modifier.tap(onClick = onClick) else Modifier)
        .background(p.surfaceContainerHigh.copy(if (enabled) 1f else .4f), RoundedCornerShape(999.dp)).padding(horizontal = if (label.length == 1) 0.dp else 16.dp),
        contentAlignment = Alignment.Center) { Text(label, style = MaterialTheme.typography.titleMedium, color = if (enabled) p.onSurface else p.onSurfaceVariant) }
}

/** Today in the Church's year: the day's feasts and saints, those with an episode first (js/calendar.js mountHome). */
@Composable
internal fun ChurchDayCard(open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val now = remember { Calendar.getInstance() }
    val feasts = remember { Saints.on(c, now).sortedByDescending { if (it.link.isNotEmpty()) 1 else 0 }.take(3) }
    Card {
        Text(tr("Today in the Church’s year") + " · " + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(now.time), style = MaterialTheme.typography.titleLarge)
        if (feasts.isEmpty()) Text(tr("No feast or memory in the calendar for this day."), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant)
        feasts.forEach { f ->
            val go = f.link.takeIf { it.isNotEmpty() }
            Column(Modifier.fillMaxWidth().then(if (go != null) Modifier.tap(shape = RoundedCornerShape(12.dp)) { open(go) } else Modifier).padding(vertical = 6.dp)) {
                Text(f.trads.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(f.name, style = MaterialTheme.typography.titleMedium)
                if (f.note.isNotEmpty()) Text(f.note, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (go != null) Text(tr("Read the episode →"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = p.primary)
            }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Today’s readings") { open("ref-readings") }
            Pill("Saints and feasts") { open("ref-calendar") }
        }
    }
}

/** A prayer for this hour, the beginning of its text fading out, as on the page. */
@Composable
internal fun PrayerCard(open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val pr = remember { Prayers.forHour(c) } ?: return
    val theme = Prayers.hourTheme(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    var all by remember { mutableStateOf(false) }
    Card {
        Text(tr(when (theme) { "morning" -> "A prayer for this morning"; "evening" -> "A prayer for this evening"; else -> "A prayer for this hour" }), style = MaterialTheme.typography.titleLarge)
        Box(Modifier.padding(top = 4.dp).width(28.dp).height(2.dp).background(p.primary))
        Text(pr.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
        Box(Modifier.animateContentSize().tap(shape = RoundedCornerShape(12.dp)) { all = !all }) {
            Text(pr.text.replace(Regex("[*_]"), ""), style = MaterialTheme.typography.bodyLarge, maxLines = if (all) Int.MAX_VALUE else 6, overflow = TextOverflow.Clip)
            if (!all) Box(Modifier.matchParentSize().background(Brush.verticalGradient(.55f to Color.Transparent, 1f to p.surfaceContainer)))
        }
        if (pr.src.isNotEmpty()) Text(pr.src, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Open") { open("prayer:" + pr.id) }
            Pill("All prayers") { open("prayers") }
        }
    }
}
