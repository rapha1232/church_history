package org.hcc.history

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/** Authenticity labels (js/authenticity.js, native/AUTH.json): what is known of a work's authorship and date, with
 *  its sources; and the code each Fathers' excerpt on the Bible carries. */
internal object Auth {
    private var d: JSONObject? = null
    @Synchronized private fun data(c: Context) = d ?: (try { JSONObject(Widgets.asset(c, "native/AUTH.json")) } catch (_: Exception) { JSONObject() }).also { d = it }
    fun get(c: Context, id: String): JSONObject? = data(c).optJSONObject("A")?.optJSONObject(id)
    fun work(c: Context, id: String) = data(c).optJSONObject("WORKS")?.optString(id).orEmpty()
    fun chapter(c: Context, id: String, n: String) = data(c).optJSONObject("CHAPTERS")?.optString("$id~$n").orEmpty()
    /** A Church Father item in a study, from its author and work (free text). */
    fun match(author: String, work: String): String {
        val a = author; val w = work; val both = "$a $w"; fun r(p: String, s: String) = Regex(p, RegexOption.IGNORE_CASE).containsMatchIn(s)
        return when {
            r("pseudo-?dionys|dionysius the areopagite|areopagite", both) -> "dionysius"
            r("donation of constantine|constitutum constantini", both) -> "donation"
            r("pseudo-?isidor|isidorian|false decretals", both) -> "pseudoisidore"
            r("clement", a) && r("\\b(2|ii|second)\\s*clem|second (epistle|letter)|homily", w) -> "2clem"
            r("clement", a) && r("\\b(1|i|first)\\s*clem|corinthians", w) -> "1clem"
            r("ignatius", a) && r("longer|interpolat|spurious", w) -> "ignlong"
            r("ignatius", a) && r("ephes|magnes|trall|roman|philadelph|smyrn|polycarp", w) -> "ign7"
            r("ignatius", a) && r("tarsians|antiochians|philippians|\\bhero\\b|cassob|to (st\\.? )?john|to (the )?(blessed )?virgin|to mary|from mary", w) -> "ignlong"
            r("polycarp", a) && r("philipp", w) -> "pol-phil"
            r("martyrdom of polycarp", both) -> "mart-pol"
            r("didache|teaching of the twelve", both) -> "didache"
            r("justin", a) && r("apolog", w) -> "justin-1apol"
            r("iren", a) && r("heres|haer", w) -> "iren-ah3"
            r("cyprian", a) && r("unity|unitate", w) -> "cyp-unity"
            else -> ""
        }
    }
    /** The code of a Fathers' excerpt: kind, label, what it means. */
    val FCODE = mapOf("g" to Triple("genuine", "Genuine work", "The work is by the writer named."),
        "v" to Triple("debated", "Quoted in a later anthology", "These words come to us through a later compilation (such as Aquinas’ Catena Aurea), often abridged, not from the writer’s own work."),
        "d" to Triple("disputed", "Authorship disputed", "Scholars disagree about who wrote this work."),
        "s" to Triple("spurious", "Pseudonymous", "Written later under this name; not evidence for the named writer’s own views."))
    fun colour(kind: String) = when (kind) { "genuine" -> Color(0xFF2E7D32); "debated" -> Color(0xFF8D6E00); "disputed" -> Color(0xFFB26A00); else -> Color(0xFFB3261E) }
}

/** A small label on a Fathers' excerpt (authenticity.js fchip); nothing for a genuine work. */
@Composable
internal fun AuthChip(code: String) {
    val x = Auth.FCODE[code.ifEmpty { "g" }] ?: return
    if (x.first == "genuine") return
    Text(tr(x.second), style = MaterialTheme.typography.labelSmall, color = Auth.colour(x.first), fontWeight = FontWeight.SemiBold)
}

/** The authenticity box of a work: its label, folded; open, the evidence and the sources. */
@Composable
internal fun AuthBox(id: String) {
    val c = LocalContext.current
    val e = remember(id) { Auth.get(c, id) } ?: return
    var open by remember(id) { mutableStateOf(false) }
    val p = MaterialTheme.colorScheme; val col = Auth.colour(e.optString("kind")); val uri = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().background(col.copy(alpha = .08f), RoundedCornerShape(12.dp)).tap(shape = RoundedCornerShape(12.dp)) { open = !open }.padding(12.dp).animateContentSize()) {
        Text(tr("Authenticity").uppercase() + " · " + e.optString("label"), style = MaterialTheme.typography.labelLarge, color = col)
        if (open) {
            Text(e.optString("text"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            Text(tr("Sources"), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            e.optJSONArray("src")?.let { a -> for (i in 0 until a.length()) a.getJSONObject(i).let { s -> Text("• " + s.optString("t") + if (s.has("u")) " ↗" else "", style = MaterialTheme.typography.bodySmall,
                color = if (s.has("u")) p.primary else p.onSurfaceVariant, modifier = if (s.has("u")) Modifier.tap { uri.openUri(s.optString("u")) } else Modifier) } }
        }
    }
}
