package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray

/** Reading plans: short paths through the series. A day is done when its episode is read (as on the page: 90% scrolled). */
object Plans {
    class Plan(val id: String, val title: String, val blurb: String, val eps: List<String>)
    class State(val done: Int, val next: String?)

    private var all: List<Plan>? = null
    @Synchronized fun all(c: Context): List<Plan> = all ?: JSONArray(Widgets.asset(c, "native/PLANS.json")).let { a ->
        (0 until a.length()).map { a.getJSONArray(it).let { r -> Plan(r.getString(0), r.getString(1), r.getString(2), r.getJSONArray(3).let { e -> (0 until e.length()).map(e::getString) }) } }
    }.also { all = it }

    /** The plan in progress: whichever of the page's (hcc.plan) and the app's was started last. */
    fun active(c: Context): Plan? {
        val web = Reader.obj(c, "hcc.plan")
        val p = c.getSharedPreferences("plans", Context.MODE_PRIVATE)
        val id = if ((web?.optLong("t") ?: 0) > p.getLong("t", 0)) web?.optString("id") else p.getString("id", null)
        return all(c).firstOrNull { it.id == id }
    }

    fun state(c: Context, plan: Plan, w: Map<String, Pair<Double, Long>> = Series.watched(c)): State {
        val read = plan.eps.filter { (w[it]?.first ?: 0.0) >= 0.9 }
        return State(read.size, plan.eps.firstOrNull { it !in read })
    }

    /** Start (or resume) a plan; the widgets and the daily reminder show its next day, as the page's setPlanNote does. */
    fun start(c: Context, plan: Plan) {
        c.getSharedPreferences("plans", Context.MODE_PRIVATE).edit().putString("id", plan.id).putLong("t", System.currentTimeMillis()).apply()
        note(c)
    }

    fun note(c: Context) {
        val p = active(c); val s = p?.let { state(c, it) }
        val n = if (p != null && s?.next != null) p.title + " · day " + (s.done + 1) + ": " + (Series.episode(c, s.next)?.title ?: "") else ""
        c.getSharedPreferences(Daily.PREFS, Context.MODE_PRIVATE).edit().putString("plan", n).apply()
        Widgets.all(c)
    }
}

@Composable
fun PlansScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val plans = remember { Plans.all(c) }
    val w = remember { Series.watched(c) }
    var active by remember { mutableStateOf(Plans.active(c)?.id) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column {
                BackLink(close = close)
                Text(tr("Reading plans"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 8.dp))
                Text(tr("Short guided paths through the series, one episode a day. A day is done when you have read its episode."),
                    style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        }
        items(plans, key = { it.id }) { plan ->
            val s = Plans.state(c, plan, w)
            val on = plan.id == active
            Card {
                Text((if (on) "IN PROGRESS · " else "") + "${plan.eps.size} DAYS", style = MaterialTheme.typography.labelMedium, color = if (on) p.primary else p.onSurfaceVariant)
                Text(plan.title, style = MaterialTheme.typography.titleLarge)
                if (plan.blurb.isNotEmpty()) Text(plan.blurb, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                Progress(s.done.toDouble() / plan.eps.size)
                plan.eps.forEachIndexed { i, id ->
                    val read = (w[id]?.first ?: 0.0) >= 0.9
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open(id) }.padding(vertical = 6.dp)) {
                        Text(if (read) "✓" else "${i + 1}", style = MaterialTheme.typography.bodyMedium, color = if (read) p.primary else p.onSurfaceVariant, modifier = Modifier.width(28.dp))
                        Text(Series.episode(c, id)?.title ?: Titles.of(c, id), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (on && id == s.next) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (read) p.onSurfaceVariant else p.onSurface, modifier = Modifier.weight(1f))
                    }
                }
                Pill(when { s.next == null -> "Read again"; on -> "Continue: day ${s.done + 1}"; s.done > 0 -> "Resume plan"; else -> "Start plan" }, Modifier.fillMaxWidth()) {
                    Plans.start(c, plan); active = plan.id; open(s.next ?: plan.eps.first())
                }
            }
        }
    }
}
