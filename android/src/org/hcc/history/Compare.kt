package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.json.JSONObject

/** A word diff (longest common subsequence, words compared without case or punctuation), as the page's diff(): "=", "-", "+" with the word. */
internal fun wordDiff(a: String, b: String): List<Triple<Char, String, String>> {
    val A = a.trim().split(Regex("\\s+")); val B = b.trim().split(Regex("\\s+"))
    fun n(w: String) = w.lowercase().filter(Char::isLetterOrDigit)
    val L = Array(A.size + 1) { IntArray(B.size + 1) }
    for (i in A.indices.reversed()) for (j in B.indices.reversed()) L[i][j] = if (n(A[i]) == n(B[j])) L[i + 1][j + 1] + 1 else maxOf(L[i + 1][j], L[i][j + 1])
    val out = ArrayList<Triple<Char, String, String>>(); var i = 0; var j = 0
    while (i < A.size && j < B.size) when {
        n(A[i]) == n(B[j]) -> { out += Triple('=', A[i], B[j]); i++; j++ }
        L[i + 1][j] >= L[i][j + 1] -> { out += Triple('-', A[i], A[i]); i++ }
        else -> { out += Triple('+', B[j], B[j]); j++ }
    }
    while (i < A.size) { out += Triple('-', A[i], A[i]); i++ }; while (j < B.size) { out += Triple('+', B[j], B[j]); j++ }
    return out
}

/** Compare the creeds (native/CREEDS.json): additions underlined, omissions struck through, the same words plain; side by side or merged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompareScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val data = remember { try { JSONObject(Widgets.asset(c, "native/CREEDS.json")) } catch (_: Exception) { JSONObject() } }
    val tabs = remember { data.optJSONArray("tabs")?.let { a -> (0 until a.length()).map { a.getJSONArray(it).let { r -> r.getString(0) to r.getString(1) } } } ?: emptyList() }
    var key by rememberSaveable { mutableStateOf(tabs.firstOrNull()?.first ?: "") }
    var merged by rememberSaveable { mutableStateOf(false) }
    val cr = data.optJSONObject("creeds")?.optJSONObject(key) ?: return
    val A = cr.getJSONArray("a"); val B = cr.getJSONArray("b")
    val d = remember(key) { wordDiff(A.getString(1), B.getString(1)) }
    val ins = SpanStyle(color = p.primary, textDecoration = TextDecoration.Underline)
    val del = SpanStyle(color = p.onSurfaceVariant, textDecoration = TextDecoration.LineThrough)
    fun text(left: Boolean = false, keep: (Char) -> Boolean) = buildAnnotatedString { d.filter { keep(it.first) }.forEach { (k, wa, wb) -> val w = if (left) wa else wb; withStyle(if (k == '+') ins else if (k == '-') del else SpanStyle()) { append(w) }; append(" ") } }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BackLink(close = close)
        Text(Titles.of(c, "ref-compare"), style = MaterialTheme.typography.displaySmall)
        Text(tr("Additions are underlined, omissions struck through, and identical wording stays plain."), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { tabs.forEach { (k, l) -> Chip(l, k == key) { key = k } } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip("Side by side", !merged) { merged = false }; Chip("Merged", merged) { merged = true } }
        if (cr.optString("note").isNotEmpty()) Text(cr.optString("note"), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
        if (merged) {
            Text(A.getString(0) + " → " + B.getString(0), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            Text(text { true }, style = MaterialTheme.typography.bodyLarge)
        } else {
            Text(A.getString(0), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            Text(text(left = true) { it != '+' }, style = MaterialTheme.typography.bodyLarge)
            Text(B.getString(0), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            Text(text { it != '-' }, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
