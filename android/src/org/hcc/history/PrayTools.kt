package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

// ponytail: the mysteries and the examen forms are copied from js/beads.js and js/examen.js; generate them in
// prepare_assets.py if those lists start to change.
private class Mysteries(val id: String, val title: String, val days: String, val m: List<Pair<String, String>>)
private val SETS = listOf(
    Mysteries("joyful", "The Joyful Mysteries", "Monday and Saturday", listOf("The Annunciation" to "Luke 1:26-38", "The Visitation" to "Luke 1:39-56", "The Nativity" to "Luke 2:1-20", "The Presentation in the Temple" to "Luke 2:22-38", "The Finding in the Temple" to "Luke 2:41-52")),
    Mysteries("luminous", "The Luminous Mysteries", "Thursday", listOf("The Baptism in the Jordan" to "Matthew 3:13-17", "The Wedding at Cana" to "John 2:1-11", "The Proclamation of the Kingdom" to "Mark 1:14-15", "The Transfiguration" to "Matthew 17:1-8", "The Institution of the Eucharist" to "Matthew 26:26-29")),
    Mysteries("sorrowful", "The Sorrowful Mysteries", "Tuesday and Friday", listOf("The Agony in the Garden" to "Matthew 26:36-46", "The Scourging at the Pillar" to "John 19:1", "The Crowning with Thorns" to "Matthew 27:27-31", "The Carrying of the Cross" to "Luke 23:26-32", "The Crucifixion" to "Luke 23:33-46")),
    Mysteries("glorious", "The Glorious Mysteries", "Wednesday and Sunday", listOf("The Resurrection" to "Matthew 28:1-10", "The Ascension" to "Acts 1:6-11", "The Descent of the Holy Spirit" to "Acts 2:1-13", "The Assumption of Mary" to "", "The Coronation of Mary" to "")),
)
private val BYDAY = listOf("glorious", "joyful", "sorrowful", "glorious", "luminous", "sorrowful", "joyful")   // Sunday … Saturday
private fun todaySet() = BYDAY[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1]
private const val CROSS = "In the name of the Father, and of the Son, and of the Holy Spirit. Amen."

/** One step of the Rosary: the cross, a prayer (bead i of a run), or a mystery announced. */
private class Bead(val k: String, val id: String = "", val i: Int = 0, val of: Int = 0, val dec: Int = 0)
private fun rosary(): List<Bead> = buildList {
    add(Bead("cross")); add(Bead("p", "apostles-creed")); add(Bead("p", "our-father"))
    for (i in 1..3) add(Bead("p", "hail-mary", i, 3)); add(Bead("p", "glory-be"))
    for (d in 1..5) { add(Bead("myst", dec = d)); add(Bead("p", "our-father", dec = d)); for (i in 1..10) add(Bead("p", "hail-mary", i, 10, d)); add(Bead("p", "glory-be", dec = d)) }
    add(Bead("p", "salve-regina")); add(Bead("cross"))
}

@Composable
private fun Scripture(ref: String) {
    val c = LocalContext.current
    val v by produceState<List<Bible.Verse>?>(null, ref) { value = withContext(Dispatchers.IO) { Prayers.scripture(c, ref) } }
    v?.let { Text(it.joinToString(" ") { x -> x.text.replace("[", "").replace("]", "") }, style = MaterialTheme.typography.bodyLarge) }
}

/** Prayer beads, as the page (js/beads.js): the Rosary with the mysteries of the day, and a prayer rope. Choices kept in hcc.beads; nothing counted is kept. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeadsScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val o = remember { Reader.obj(c, "hcc.beads") ?: JSONObject() }
    var set by remember { mutableStateOf(o.optString("set").takeIf { s -> SETS.any { it.id == s } } ?: todaySet()) }
    var knots by remember { mutableIntStateOf(o.optInt("n", 33).takeIf { it in listOf(33, 50, 100) } ?: 33) }
    var rp by remember { mutableStateOf(o.optString("rp").takeIf { it in listOf("jesus-prayer", "kyrie") } ?: "jesus-prayer") }
    var vib by remember { mutableStateOf(o.optBoolean("vib", true)) }
    var mode by remember { mutableStateOf("") }
    fun save() = Reader.put(c, "hcc.beads", JSONObject().put("set", if (set == todaySet()) "" else set).put("n", knots).put("vib", vib).put("rp", rp).toString())
    val prayers = remember { Prayers.list(c).associateBy { it.id } }
    val S = SETS.first { it.id == set }
    if (mode.isNotEmpty()) { Praying(mode, S, knots, prayers[rp], prayers, vib) { mode = "" }; return }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BackLink(close = close)
        Text(Titles.of(c, "ref-counter"), style = MaterialTheme.typography.displaySmall)
        Text(tr("The Rosary"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
        Text(tr("Five decades, each a mystery from the life of Christ and of Mary, with the passage to read before it."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SETS.forEach { s -> Chip(s.title.removePrefix("The ") + if (s.id == todaySet()) " · today" else "", s.id == set) { set = s.id; save() } }
        }
        S.m.forEachIndexed { i, (t, r) ->
            Column { Text("${i + 1}. $t", style = MaterialTheme.typography.bodyLarge); Text(r.replace("-", "–").ifEmpty { "Tradition, not narrated in Scripture" }, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant) }
        }
        Text("Prayed on ${S.days}.", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        Pill("Pray the Rosary") { mode = "rosary" }
        Text(tr("Prayer rope"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
        Text(tr("The Jesus Prayer, said once for each knot. Tap anywhere to count."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33, 50, 100).forEach { n -> Chip("$n knots", n == knots) { knots = n; save() } }
            listOf("jesus-prayer", "kyrie").forEach { id -> prayers[id]?.let { Chip(it.title.removePrefix("The "), id == rp) { rp = id; save() } } }
        }
        Pill("Start counting") { mode = "rope" }
        Row(Modifier.clickable(role = Role.Checkbox) { vib = !vib; save() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Checkbox(vib, null); Text(tr("Vibrate on each bead"), style = MaterialTheme.typography.bodyMedium)
        }
        Text(tr("Nothing is recorded: there is no count of days and no history. The days for each set of mysteries follow Rosarium Virginis Mariae (2002), which added the Luminous Mysteries."),
            style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
    }
}

/** Praying: the whole screen is one large button that moves to the next bead. */
@Composable
private fun Praying(mode: String, S: Mysteries, knots: Int, rope: Prayers.Prayer?, prayers: Map<String, Prayers.Prayer>, vib: Boolean, done: () -> Unit) {
    val p = MaterialTheme.colorScheme
    val hap = LocalHapticFeedback.current
    val steps = remember { rosary() }
    var at by remember { mutableIntStateOf(0) }
    val end = if (mode == "rope") knots else steps.size - 1
    fun step(d: Int) {
        if (mode == "rosary" && at + d > end) { done(); return }
        val n = (at + d).coerceIn(0, end); if (n == at) return
        at = n; if (d > 0 && vib) hap.performHapticFeedback(if (mode == "rope" && at == knots) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
    }
    // Figma 05b: a ring of beads round the count, on a candle glow, and the prayer on a card; a tap anywhere moves on
    Column(Modifier.fillMaxSize().background(p.background).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.primary.copy(.16f), Color.Transparent), radius = 900f, center = androidx.compose.ui.geometry.Offset(540f, 700f)))
        .statusBarsPadding().clickable(role = Role.Button, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { step(1) }.padding(20.dp)) {
        val (head, body, meta) = if (mode == "rope") Triple(rope?.title ?: "Prayer rope", rope?.text.orEmpty(), "") else steps[at].let { s ->
            when (s.k) {
                "cross" -> Triple("The Sign of the Cross", CROSS, "")
                "myst" -> Triple(S.m[s.dec - 1].first, "", S.m[s.dec - 1].second)
                else -> Triple(prayers[s.id]?.title ?: s.id, prayers[s.id]?.text.orEmpty(), "")
            }
        }
        val s = if (mode == "rosary") steps[at] else null
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.close, tr("Close"), onClick = done)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (mode == "rope") tr("Prayer rope") else tr("The Rosary"), style = MaterialTheme.typography.titleMedium)
                Text(if (mode == "rope") "$knots knots" else "${S.title} · ${at + 1} / ${steps.size}", style = caption, color = p.onSurfaceVariant)
            }
            Box(Modifier.size(44.dp))
        }
        val (cur, of) = if (mode == "rope") at to knots else (s?.i ?: 0) to (s?.of ?: 0)
        Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
            if (of in 1..10) for (i in 1..of) {
                val ang = Math.toRadians(-90.0 + (i - 1) * 360.0 / of); val r = 115f
                val now = i == cur
                Box(Modifier.offset((r * kotlin.math.cos(ang)).dp, (r * kotlin.math.sin(ang)).dp).size(if (now) 30.dp else 20.dp).clip(CircleShape)
                    .background(if (i <= cur) p.primary else Color.Transparent).border(if (i <= cur) 0.dp else 2.dp, p.outline, CircleShape))
            } else if (of > 10) androidx.compose.material3.CircularProgressIndicator({ cur / of.toFloat() }, Modifier.size(240.dp), color = p.primary, trackColor = p.outlineVariant, strokeWidth = 6.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (of > 0) Text("$cur", style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 76.sp), color = p.primary)
                Text(if (of > 0) "/ $of · " + head else head, style = caption, color = p.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.widthIn(max = 180.dp))
            }
        }
        if (mode == "rosary") Row(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (d in 1..5) Box(Modifier.size(if (d == s?.dec) 26.dp else 7.dp, 7.dp).clip(CircleShape).background(if (d <= (s?.dec ?: 0)) p.primary else p.outline))
        }
        Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(28.dp))
            .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if ((s?.dec ?: 0) > 0) Eyebrow("Decade ${s!!.dec} of 5" + if (meta.isNotEmpty()) " · " + meta.replace("-", "–") else "", color = p.primary)
            Text(head, style = MaterialTheme.typography.headlineMedium)
            if (meta.isNotEmpty()) Scripture(meta)
            else if (s?.k == "myst") Text(tr("Tradition, not narrated in Scripture"), color = p.onSurfaceVariant)
            if (body.isNotEmpty()) Text(body.replace("[", "").replace("]", ""), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant)
            if (mode == "rope" && at >= knots) Text(tr("Amen. The rope is finished."), style = MaterialTheme.typography.titleMedium, color = p.primary)
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(if (mode == "rope") "−1" else "←", "secondary", modifier = Modifier.weight(1f)) { step(-1) }
            if (mode == "rope" && at >= knots) Btn("Again", modifier = Modifier.weight(2f)) { at = 0 }
            else Btn(if (mode == "rope") "+1" else if (at == end) "Amen" else "Next bead", modifier = Modifier.weight(2f)) { step(1) }
        }
        Text(tr("Tap anywhere for the next bead"), style = caption, color = p.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
    }
}

/** Examination of conscience, as the page (js/examen.js): three forms, then prayers of confession. Only the form is kept (hcc.examen). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamenScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val forms = listOf(
        Triple("ignatius", "The General Examen", "St Ignatius of Loyola"),
        Triple("commandments", "The Ten Commandments", "Exodus 20:1-17"),
        Triple("beatitudes", "The Beatitudes", "Matthew 5:3-12"),
    )
    val ign = listOf(
        "First Point" to "The first Point is to give thanks to God our Lord for the benefits received.",
        "Second Point" to "The second, to ask grace to know our sins and cast them out.",
        "Third Point" to "The third, to ask account of our soul from the hour that we rose up to the present Examen, hour by hour, or period by period: and first as to thoughts, and then as to words, and then as to acts, in the same order as was mentioned in the Particular Examen.",
        "Fourth Point" to "The fourth, to ask pardon of God our Lord for the faults.",
        "Fifth Point" to "The fifth, to purpose amendment with His grace.",
    )
    val prefs = remember { c.getSharedPreferences("examen", android.content.Context.MODE_PRIVATE) }
    var cur by remember { mutableStateOf(prefs.getString("f", "ignatius")!!) }
    var shown by remember { mutableStateOf("") }
    val conf = remember { Prayers.list(c).associateBy { it.id }.let { m -> listOf("general-confession", "act-of-contrition", "ephrem", "jesus-prayer").mapNotNull(m::get) } }
    val f = forms.first { it.first == cur }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BackLink(close = close)
        Text(Titles.of(c, "ref-examen"), style = MaterialTheme.typography.displaySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            forms.forEach { (k, t, _) -> Chip(t, k == cur) { cur = k; prefs.edit().putString("f", k).apply() } }
        }
        Text(f.second, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
        Text(f.third.replace("-", "–"), style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant)
        if (cur == "ignatius") {
            ign.forEach { (h, t) -> Text(androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)); append("$h. "); pop(); append(t) }, style = MaterialTheme.typography.bodyLarge) }
            Text(tr("Our Father."), style = MaterialTheme.typography.bodyLarge)
            Text(tr("Spiritual Exercises §43, translated by Father Elder Mullan, S.J. (New York, 1914)"), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
        } else {
            Text(if (cur == "commandments") "Read slowly; stop at each commandment and ask where your life has kept it and where it has not. Churches number the commandments differently, so no numbers are shown."
                else "Read slowly; stop at each blessing and ask where it is, and is not, true of you.", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            Scripture(f.third)
        }
        if (conf.isNotEmpty()) Text(tr("Then pray"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
        conf.forEach { pr ->
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { shown = if (shown == pr.id) "" else pr.id }.padding(vertical = 6.dp)) {
                Text((if (shown == pr.id) "▾ " else "▸ ") + pr.title, style = MaterialTheme.typography.titleMedium)
                if (pr.src.isNotEmpty()) Text(pr.src, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                if (shown == pr.id) Text(pr.text.replace("[", "").replace("]", ""), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
            }
        }
        Text(tr("Nothing here is saved or sent anywhere. There is no place to write, so what you call to mind stays between you and God."),
            style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
    }
}

/** My rule of prayer, shared with the page (js/rule.js): hcc.prayers.rule {items: [{k: "p", id} | {k: "office"} | {k: "psalm"} | {k: "silence", m}]}. */
@Composable
fun RuleScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    var rev by remember { mutableIntStateOf(0) }
    val r = remember(rev) { (Reader.obj(c, "hcc.prayers.rule") ?: JSONObject()).apply { if (optJSONArray("items") == null) put("items", org.json.JSONArray()) } }
    val items = r.getJSONArray("items").let { a -> (0 until a.length()).mapNotNull(a::optJSONObject) }
    val prayers = remember { Prayers.list(c) }
    val byId = remember { prayers.associateBy { it.id } }
    val psalm = (Prayers.dayNo() % 150 + 1).toInt()
    var q by remember { mutableStateOf("") }
    var praying by remember { mutableIntStateOf(-1) }
    fun label(it: JSONObject) = when (it.optString("k")) {
        "p" -> byId[it.optString("id")]?.title ?: "A prayer that is no longer here"
        "office" -> "Evening Prayer"; "psalm" -> "The psalm of the day (Psalm $psalm)"
        else -> "Silence · ${it.optInt("m")} min"
    }
    fun kind(it: JSONObject) = when (it.optString("k")) { "p" -> byId[it.optString("id")]?.src.orEmpty(); "office" -> "Book of Common Prayer (1979)"; "psalm" -> "Through the Psalter, one a day"; else -> "A quiet pause" }
    fun save(l: List<JSONObject>) { Reader.put(c, "hcc.prayers.rule", JSONObject().put("items", org.json.JSONArray(l)).toString()); rev++ }
    fun add(it: JSONObject) { if (items.size < 30 && (it.optString("k") == "silence" || items.none { x -> x.optString("k") == it.optString("k") && x.optString("id") == it.optString("id") })) save(items + it) }

    if (praying >= 0 && praying < items.size) {
        val it = items[praying]
        var left by remember(praying) { mutableIntStateOf(it.optInt("m") * 60) }
        var running by remember(praying) { mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(praying, running) { while (running && left > 0) { kotlinx.coroutines.delay(1000); left-- }; if (running && left <= 0) praying++ }
        Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("My rule · ${praying + 1} of ${items.size}", style = MaterialTheme.typography.labelLarge, color = p.onSurfaceVariant, modifier = Modifier.weight(1f))
                BackLink("Close", { praying = -1 })
            }
            Text(label(it), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 12.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (it.optString("k")) {
                    "p" -> Text(byId[it.optString("id")]?.text?.replace("[", "")?.replace("]", "") ?: "This prayer is no longer in the app. You can remove it from your rule.", style = MaterialTheme.typography.bodyLarge)
                    "psalm" -> Scripture("Psalm $psalm:1-200")
                    "office" -> { Text(tr("Tonight’s Evening Prayer, put together for the day."), style = MaterialTheme.typography.bodyLarge); Pill("Open Evening Prayer") { open("ref-office~ep") } }
                    else -> { Text(tr("%d:%02d").format(left / 60, left % 60), style = MaterialTheme.typography.displaySmall); Pill(if (running) "Pause" else if (left < it.optInt("m") * 60) "Resume" else "Start") { running = !running } }
                }
                Text(kind(it), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                Pill("←", Modifier.weight(1f)) { if (praying > 0) praying-- }
                Pill(if (praying == items.size - 1) "Amen" else "Next", Modifier.weight(2f)) { praying = if (praying == items.size - 1) -1 else praying + 1 }
            }
        }
        return
    }
    val n = Search.norm(q.trim())
    val found = prayers.filter { n.isEmpty() || n in Search.norm(it.title + " " + it.src + " " + it.themes.joinToString(" ")) }.take(if (n.isEmpty()) 6 else 12)
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            BackLink(close = close)
            Text(Titles.of(c, "ref-rule"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
            if (items.isEmpty()) Text(tr("Your rule is empty. Add the prayers you want to pray each day, in the order you want to pray them."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
            else Pill("Pray my rule · ${items.size} ${if (items.size == 1) "item" else "items"}") { praying = 0 }
        }
        items.forEachIndexed { i, it ->
            item(key = "r$i") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(label(it), style = MaterialTheme.typography.bodyLarge)
                        if (kind(it).isNotEmpty()) Text(kind(it), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                    }
                    listOf("↑" to -1, "↓" to 1).forEach { (l, d) ->
                        val j = i + d
                        Text(l, style = MaterialTheme.typography.titleLarge, color = if (j in items.indices) p.primary else p.outlineVariant,
                            modifier = Modifier.clickable(enabled = j in items.indices, role = Role.Button) { save(items.toMutableList().also { m -> m[i] = items[j]; m[j] = items[i] }) }.padding(10.dp))
                    }
                    Text(tr("✕"), style = MaterialTheme.typography.titleLarge, color = p.primary,
                        modifier = Modifier.clickable(role = Role.Button) { save(items.filterIndexed { k, _ -> k != i }) }.padding(10.dp))
                }
            }
        }
        item {
            Text(tr("Add to your rule"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                Chip("+ Evening Prayer", false) { add(JSONObject().put("k", "office")) }
                Chip("+ The psalm of the day", false) { add(JSONObject().put("k", "psalm")) }
                Chip("+ Silence, 2 min", false) { add(JSONObject().put("k", "silence").put("m", 2)) }
                Chip("+ Silence, 5 min", false) { add(JSONObject().put("k", "silence").put("m", 5)) }
            }
            androidx.compose.material3.OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text(tr("Find a prayer")) }, singleLine = true)
        }
        found.forEach { pr ->
            item(key = "f" + pr.id) {
                val on = items.any { it.optString("k") == "p" && it.optString("id") == pr.id }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pr.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(if (on) "Added" else "Add", style = MaterialTheme.typography.labelLarge, color = if (on) p.onSurfaceVariant else p.primary,
                        modifier = Modifier.clickable(enabled = !on, role = Role.Button) { add(JSONObject().put("k", "p").put("id", pr.id)) }.padding(10.dp))
                }
            }
        }
    }
}
