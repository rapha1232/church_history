package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import java.text.SimpleDateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar as Cal

/** One feast or memory: name, traditions, note, link (an episode id or empty). */
data class Feast(val name: String, val trads: String, val note: String, val link: String)

object Saints {
    // Widgets.trads names the four traditions it knows; the Alexandrian rows add Coptic and Ethiopian
    private val extra = mapOf('C' to "Coptic", 'T' to "Ethiopian", 'H' to "Armenian", 'P' to "Protestant", 'J' to "Orthodox (Old calendar)")
    fun trads(c: Context, t: String) = (listOf(Widgets.trads(c, t)) + t.mapNotNull { extra[it]?.let { x -> L10n.tr(c, x) } }).filter { it.isNotEmpty() }.joinToString(" · ")
    /** The day's feasts, then the Byzantine feasts the Old-calendar churches keep that day. */
    fun on(c: Context, day: Cal) = Widgets.saints(c).let { s -> (Feasts.on(s, day) + Feasts.oldStyle(s, day)).map { Feast(it[0], trads(c, it[1]), it[2], it[3]) } }
}

/** The church calendar: the feasts and saints of a day, in every tradition, a day at a time. */
@Composable
fun CalendarScreen(open: (String) -> Unit, close: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    // Figma 10: a month of liturgical colours, then the chosen day's feasts with a bar in the day's colour
    var offset by rememberSaveable { mutableIntStateOf(0) }   // the chosen day, from today
    var month by rememberSaveable { mutableIntStateOf(0) }    // the month shown, from this one
    val day = remember(offset) { Cal.getInstance().apply { add(Cal.DAY_OF_YEAR, offset) } }
    val feasts = remember(offset) { Saints.on(c, day) }
    fun dn(k: Cal) = OfficeCal.day(k.get(Cal.YEAR), k.get(Cal.MONTH) + 1, k.get(Cal.DAY_OF_MONTH))
    val first = remember(month) { Cal.getInstance().apply { set(Cal.DAY_OF_MONTH, 1); add(Cal.MONTH, month) } }
    val today = remember { dn(Cal.getInstance()) }
    val chosen = dn(day)
    val lit = Liturgy.of(chosen)
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBtn(Icons.back, tr("Back"), onClick = close)
                Column(Modifier.weight(1f)) {
                    Text(SimpleDateFormat("LLLL yyyy", java.util.Locale.getDefault()).format(first.time).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.headlineLarge)
                    Text(Liturgy.title(c, dn(first).let { if (month == 0) today else it }), style = caption, color = p.onSurfaceVariant)
                }
                IconBtn(Icons.back, tr("Previous month")) { month-- }
                IconBtn(Icons.chevron, tr("Next month")) { month++ }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(28.dp)).padding(12.dp)) {
                val names = remember { java.text.DateFormatSymbols.getInstance().shortWeekdays.let { w -> (0..6).map { i -> w[Cal.SUNDAY + i].take(1).uppercase() } } }
                Row { names.forEach { Text(it, style = caption, color = p.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(vertical = 8.dp)) } }
                val lead = first.get(Cal.DAY_OF_WEEK) - Cal.SUNDAY
                val n = first.getActualMaximum(Cal.DAY_OF_MONTH)
                val d0 = dn(first)
                (0 until (lead + n + 6) / 7).forEach { w -> Row {
                    (0..6).forEach { i -> val k = w * 7 + i - lead
                        Box(Modifier.weight(1f).height(56.dp), contentAlignment = Alignment.Center) {
                            if (k in 0 until n) {
                                val dd = d0 + k; val on = dd == chosen
                                Column(Modifier.size(44.dp).clip(CircleShape).background(if (on) p.primary else Color.Transparent).clickable(role = Role.Button) { offset += dd - chosen },
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text("${k + 1}", style = MaterialTheme.typography.labelLarge, color = if (on) p.onPrimary else if (dd == today) p.primary else p.onSurface)
                                    Box(Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape).background(if (on) p.onPrimary else Liturgy.of(dd).third))
                                }
                            }
                        }
                    }
                } }
                // the legend: what each colour of the dots marks
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Triple("Violet", Liturgy.VIOLET, "Advent and Lent"), Triple("Rose", Liturgy.ROSE, "Gaudete and Laetare Sundays"),
                        Triple("White", Liturgy.WHITE, "Christmas, Easter, feasts of the Lord, of Mary and of saints who were not martyrs"),
                        Triple("Red", Liturgy.RED, "Pentecost, the Passion and the martyrs"), Triple("Green", Liturgy.GREEN, "Ordinary Time")).forEach { (l, col, what) ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 5.dp).size(7.dp).clip(CircleShape).background(col))
                            Text(tr(l) + " · " + tr(what), style = caption, color = p.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
        item {
            Text(DateFormat.getDateInstance(DateFormat.FULL).format(day.time), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 16.dp))
            Text(tr(lit.first), style = caption, color = p.onSurfaceVariant)
        }
        // the day's fast in each tradition, the reader's own first, and the rules behind it
        item {
            val fasts = remember(offset) { Fasting.all(c, chosen) }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(20.dp))
                .clickable(role = Role.Button) { open("ref-fasting") }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Eyebrow(tr("Fasting"), color = p.onSurfaceVariant)
                if (fasts.isEmpty()) Text(tr("No fast day in any tradition."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                fasts.forEach { (_, who, f) ->
                    Column {
                        Text(tr(who) + " · " + tr(f.first), style = MaterialTheme.typography.titleSmall)
                        Text(tr(f.second), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                    }
                }
                Text(tr("The rules of every tradition →"), style = MaterialTheme.typography.labelLarge, color = p.primary)
            }
        }
        if (feasts.isEmpty()) item {
            Text(tr("No feast or memory in the calendar for this day."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        }
        items(feasts) { f ->
            val go = f.link.takeIf { it.isNotEmpty() }
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).clip(RoundedCornerShape(20.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(20.dp))
                .then(if (go != null) Modifier.clickable(role = Role.Button) { open(go) } else Modifier).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(lit.third))
                Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Eyebrow(f.trads, color = p.onSurfaceVariant)
                    Text(f.name, style = MaterialTheme.typography.titleMedium)
                    if (f.note.isNotEmpty()) Text(f.note, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                }
                if (go != null) androidx.compose.material3.Icon(Icons.chevron, tr("Read the episode →"), Modifier.size(18.dp), tint = p.onSurfaceVariant)
            }
        }
    }
}
