package org.hcc.history

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/**
 * The fast of a day in each tradition, by the rules in src/data/FASTING.json (the Fasting page shows them in full).
 * Codes as the calendar's: R Catholic, B Orthodox (new calendar), J Orthodox (old calendar), M Maronite, A Anglican,
 * C Coptic and Ethiopian, H Armenian. P (Protestant) has no fast days. Days are OfficeCal day numbers.
 */
object Fasting {
    val NAMES = linkedMapOf('R' to "Catholic", 'B' to "Orthodox (New calendar)", 'J' to "Orthodox (Old calendar)", 'M' to "Maronite",
        'A' to "Anglican", 'C' to "Coptic and Ethiopian", 'H' to "Armenian")
    /** The reader's tradition (Settings) as a code, or null for one without a calendar of fasts. */
    fun mine(c: Context): Char? = mapOf("catholic" to 'R', "orthodox" to 'B', "maronite" to 'M', "anglican" to 'A', "coptic" to 'C',
        "ethiopian" to 'C', "armenian" to 'H')[Reader.str(c, "hcc.trad")]

    private const val STRICT = "No meat, dairy, eggs, fish, wine or oil"
    private const val OIL = "Wine and oil allowed; no meat, dairy, eggs or fish"
    private const val FISH = "Fish, wine and oil allowed; no meat, dairy or eggs"
    private const val VEGAN = "No meat, fish, eggs or dairy; many eat nothing until midday or later"

    private fun pascha(y: Int, west: Boolean) = (if (west) Feasts.westernEaster(y) else Feasts.orthodoxEaster(y)).let { OfficeCal.day(y, it[0], it[1]) }

    /** Ember Wednesday, Friday and Saturday: after the first Sunday of Lent, Pentecost, 14 September and 13 December. */
    private fun ember(n: Int, y: Int, pw: Int): Boolean {
        if (pw in listOf(-39, -37, -36, 52, 54, 55)) return true
        return listOf(OfficeCal.day(y, 9, 14), OfficeCal.day(y, 12, 13)).any { a ->
            val wed = a + Math.floorMod(3 - OfficeCal.dow(a), 7).let { if (it == 0) 7 else it }
            n == wed || n == wed + 2 || n == wed + 3
        }
    }

    /** [the fast, what it asks] for tradition [t] on day [n], or null on a day without one. */
    fun on(t: Char, n: Int): Pair<String, String>? {
        val ymd = OfficeCal.ymd(n); val y = ymd[0]; val m = ymd[1]; val d = ymd[2]; val dow = OfficeCal.dow(n)
        val pw = n - pascha(y, true)
        fun md(a: Int, b: Int) = m == a && d == b
        // solemnities and great feasts that lift a Friday's penance
        val great = listOf(12 to 25, 1 to 1, 1 to 6, 3 to 19, 3 to 25, 6 to 24, 6 to 29, 8 to 15, 11 to 1, 12 to 8).any { md(it.first, it.second) } || pw == 5 || pw == 68
        return when (t) {
            'R' -> when {
                pw == -46 || pw == -2 -> "Fast and abstinence" to "One full meal and two small ones (ages 18–59); no meat (from 14)"
                pw == -1 -> "Paschal fast" to "Recommended until the Easter Vigil"
                dow == 5 && !great && pw in -44..-3 -> "Abstinence from meat" to "Friday of Lent"
                dow == 5 && !great -> "Friday penance" to "Abstinence from meat, or another penance where the bishops allow it"
                ember(n, y, pw) -> "Ember day" to "Traditional fast and prayer, kept by devotion"
                else -> null
            }
            'M' -> when {
                pw == -48 || pw == -2 -> "Fast and abstinence" to "Nothing from midnight until noon, then no meat"
                pw in -47..-3 && dow in 1..5 && listOf(2 to 9, 3 to 9, 3 to 19, 3 to 25).none { md(it.first, it.second) } ->
                    (if (dow == 5) "Abstinence from meat" else "Lenten fast") to "Traditionally nothing until noon, then no meat or dairy"
                dow == 5 && pw !in 0..49 && !great -> "Abstinence from meat" to "Friday"
                else -> null
            }
            'A' -> when {
                pw == -46 || pw == -2 -> "Fast and abstinence" to "Common Worship"
                pw in -45..-1 && dow != 0 && !md(3, 25) -> "Day of discipline and self-denial" to "A weekday of Lent"
                dow == 5 && pw !in 0..49 && !(m == 12 && d >= 25) && !(m == 1 && d <= 6) && !great && !md(2, 2) ->
                    "Day of discipline and self-denial" to "Friday"
                pw in 36..38 -> "Rogation day" to "Prayer and fasting (Book of Common Prayer)"
                ember(n, y, pw) -> "Ember day" to "Prayer for those to be ordained (Book of Common Prayer)"
                else -> null
            }
            'B', 'J' -> orthodox(n, pascha(y, false), if (t == 'J') OfficeCal.ymd(n - (y / 100 - y / 400 - 2)) else ymd, dow)
            'C' -> coptic(n, y, m, d, dow)
            'H' -> when {
                pw in -48..-1 -> "Great Lent" to "No meat, dairy or eggs"
                (dow == 3 || dow == 5) && pw !in 0..49 && !(m == 1 && d in 6..13) -> "Wednesday and Friday fast" to "No meat, dairy or eggs"
                else -> null
            }
            else -> null
        }
    }

    private fun orthodox(n: Int, p: Int, j: IntArray, dow: Int): Pair<String, String>? {
        val pe = n - p; val m = j[1]; val d = j[2]
        fun md(a: Int, b: Int) = m == a && d == b
        val weekend = dow == 0 || dow == 6
        return when {
            pe in 0..6 -> "Fast-free week" to "Bright Week"
            pe in 50..55 -> "Fast-free week" to "The week after Pentecost"
            pe in -69..-64 -> "Fast-free week" to "After the Publican and the Pharisee"
            (m == 12 && d >= 25) || (m == 1 && d <= 4) -> "Fast-free" to "From the Nativity to the eve of Theophany"
            pe in -55..-50 -> "Cheesefare week" to "No meat; dairy, eggs and fish allowed"
            pe == -2 -> "Great and Holy Friday" to "No food, as strength allows"
            pe == -1 -> "Great and Holy Saturday" to "Wine allowed; no oil"
            pe in -48..-3 -> "Great Lent" to when {
                pe == -7 || md(3, 25) -> FISH
                pe == -8 -> "Fish roe, wine and oil allowed"
                weekend -> OIL
                else -> STRICT
            }
            md(1, 5) || md(8, 29) || md(9, 14) -> "Fast day" to OIL
            pe >= 57 && (m == 5 || (m == 6 && d <= 28)) -> "Apostles’ fast" to if (dow == 3 || dow == 5) STRICT else FISH
            m == 8 && d in 1..14 -> "Dormition fast" to if (md(8, 6)) FISH else if (weekend) OIL else STRICT
            (m == 11 && d >= 15) || (m == 12 && d <= 24) -> "Nativity fast" to when {
                md(11, 21) -> FISH
                m == 12 && d >= 20 -> if (weekend) OIL else STRICT
                dow == 3 || dow == 5 -> STRICT
                else -> FISH
            }
            md(1, 6) -> null
            dow == 3 || dow == 5 -> "Wednesday and Friday fast" to
                if (listOf(2 to 2, 6 to 24, 6 to 29, 8 to 15, 9 to 8, 11 to 21).any { md(it.first, it.second) }) FISH else "No meat, dairy, eggs or fish; many allow wine and oil"
            else -> null
        }
    }

    private fun coptic(n: Int, y: Int, m: Int, d: Int, dow: Int): Pair<String, String>? {
        val pe = n - pascha(y, false)
        fun day(k: java.util.Calendar) = OfficeCal.day(k.get(java.util.Calendar.YEAR), k.get(java.util.Calendar.MONTH) + 1, k.get(java.util.Calendar.DAY_OF_MONTH))
        val g = if (m >= 9) y else y - 1                                     // the Alexandrian year that began in g
        val nativity = day(Feasts.alex(g, 4, 29, true)); val theophany = day(Feasts.alex(g, 5, 11, false))
        return when {
            pe in 1..49 -> null
            pe in -69..-67 -> "Fast of Nineveh" to VEGAN
            pe in -7..-1 -> "Holy Week (Pascha Week)" to "The strictest fast of the year"
            pe in -55..-8 -> "Great Lent" to VEGAN
            pe >= 50 && n < OfficeCal.day(y, 7, 12) -> "Apostles’ fast" to "No meat, eggs or dairy; fish allowed by Coptic custom"
            m == 8 && d in 7..21 -> "Fast of the Virgin" to VEGAN
            n == nativity - 1 || n == theophany - 1 -> "Paramoun" to "A strict fast on the eve of the feast"
            n >= day(Feasts.alex(g, 3, 16, false)) && n < nativity -> "Nativity fast" to "No meat, eggs or dairy; fish allowed on many days"
            (dow == 3 || dow == 5) && n != nativity && n != theophany -> "Wednesday and Friday fast" to VEGAN
            else -> null
        }
    }

    /** Every tradition's fast on day [n], the reader's own first. */
    fun all(c: Context, n: Int): List<Triple<Char, String, Pair<String, String>>> {
        val me = mine(c)
        return NAMES.keys.sortedBy { if (it == me) 0 else 1 }.mapNotNull { t -> on(t, n)?.let { Triple(t, NAMES[t]!!, it) } }
    }
}

/** The Fasting page: each tradition's rules, with their sources. */
@Composable
fun FastingScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { try { JSONObject(Widgets.asset(c, "native/FASTING.json")) } catch (_: Exception) { JSONObject() } }
    val trads = remember { data.optJSONArray("trads")?.let { a -> (0 until a.length()).map(a::getJSONObject) } ?: emptyList() }
    val me = remember { Fasting.mine(c)?.toString() }
    val shown = remember { trads.sortedBy { if (it.optString("id") == me) 0 else 1 } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBtn(Icons.back, tr("Back"), onClick = close)
                Text(tr("Fasting"), style = MaterialTheme.typography.headlineLarge)
            }
            Text(data.optString("note"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
        items(shown) { t ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(24.dp)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(t.optString("name")), style = MaterialTheme.typography.titleLarge)
                val rules = t.optJSONArray("rules") ?: JSONArray()
                for (i in 0 until rules.length()) { val r = rules.getJSONArray(i)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(r.optString(0), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(r.optString(1), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                    }
                }
                val src = t.optJSONArray("src") ?: JSONArray()
                if (src.length() > 0) Eyebrow(tr("Sources"), color = p.onSurfaceVariant)
                for (i in 0 until src.length()) { val s = src.getJSONArray(i); val url = s.optString(1)
                    Text(s.optString(0), style = caption, color = if (url.isNotEmpty()) p.primary else p.onSurfaceVariant,
                        modifier = if (url.isNotEmpty()) Modifier.tap(shape = RoundedCornerShape(8.dp)) { open(url) } else Modifier)
                }
            }
        }
    }
}
