package org.hcc.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

/** Language primers (js/primer.js): the alphabet, the most frequent words and a first text, for Greek, Hebrew, Latin and Syriac. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrimerScreen(close: () -> Unit, open: (String) -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val d = remember { try { JSONObject(Widgets.asset(c, "native/PRIMER.json")) } catch (_: Exception) { JSONObject() } }
    fun data(f: String) = try { JSONObject(Bible.unwrap(Widgets.asset(c, "bible/$f.js"))) } catch (_: Exception) { null }
    var k by rememberSaveable { mutableStateOf(toolArg.takeIf { it in listOf("g", "h", "l", "s") } ?: "g") }
    val L = d.optJSONObject("langs")?.optJSONObject(k) ?: JSONObject()
    val rtl = L.optString("dir") == "rtl"
    val alpha = d.optJSONObject("alpha")?.optJSONArray(k)?.let { a -> (0 until a.length()).map(a::getJSONArray) } ?: emptyList()
    val extra = remember(k) { if (k == "l") data("latin") else if (k == "s") data("syriac") else null }
    val muted = p.onSurfaceVariant
    val big = MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp)
    @Composable fun script(t: String, style: androidx.compose.ui.text.TextStyle = big) =
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) { Text(t, style = style) }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        fun head(t: String) = item { Text(t, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackLink(close = close)
                Text(Titles.of(c, "ref-primer"), style = MaterialTheme.typography.displaySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("g", "h", "l", "s").forEach { x -> Chip(d.optJSONObject("langs")?.optJSONObject(x)?.optString("name") ?: x, x == k) { k = x } } }
                Text(L.optString("h"), style = MaterialTheme.typography.bodyLarge, color = muted)
            }
        }
        head(if (k == "l") "Pronunciation" else "The alphabet")
        alpha.forEach { r ->
            item {
                Row {
                    if (k == "l") {
                        Text(r.optString(0), style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(96.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.optString(2), style = MaterialTheme.typography.bodyMedium)
                            Text(listOf(r.optString(1).ifEmpty { "always" }, "as in " + r.optString(3)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    } else {
                        val g = k == "g"
                        Column(Modifier.width(96.dp)) { script(if (g) r.optString(0) + " " + r.optString(1) else r.optString(0)) }
                        Column(Modifier.weight(1f)) {
                            Text(r.optString(if (g) 2 else 1) + "  ·  " + r.optString(if (g) 3 else 2), style = MaterialTheme.typography.titleSmall)
                            Text(r.optString(if (g) 4 else 3), style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(top = 6.dp), color = p.outlineVariant)
            }
        }
        item { Text(L.optString("note"), style = MaterialTheme.typography.bodyMedium, color = muted) }
        head(if (k == "g" || k == "h") "Read a first chapter" else "Read a first text")
        item {
            val r = L.optJSONArray("read") ?: JSONArray()
            when (k) {
                "s" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("The Lord’s Prayer (Matthew 6:9–13) in the Peshitta, word by word: each word as written, how to say it, its dictionary form, and the King James Version beneath."), style = MaterialTheme.typography.bodyMedium)
                    extra?.optJSONArray("prayer")?.let { a -> (0 until a.length()).map(a::getJSONArray) }?.forEach { v ->
                        Card(onClick = { open("bible~kjv~MAT~6~${v.optInt(0)}") }) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    v.getJSONArray(1).let { ws -> (0 until ws.length()).map(ws::getJSONArray) }.forEach { w ->
                                        Column {
                                            Text(w.optString(0), style = big)
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(w.optString(3).ifEmpty { "–" } + if (w.optInt(4) != 0) "*" else "", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = p.primary)
                                            }
                                            Text(w.optString(1), style = MaterialTheme.typography.bodySmall, color = muted)
                                        }
                                    }
                                }
                            }
                            Text("Matthew 6:${v.optInt(0)}  " + v.optString(2), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(when (k) {
                        "l" -> "Open the Lord’s Prayer (Matthew 6:9–13) in the Vulgate."
                        "g" -> "Open John 1 in Greek, in the Septuagint and New Testament edition."
                        else -> "Open Genesis 1; the original words of each verse are a tap away."
                    }, style = MaterialTheme.typography.bodyMedium)
                    Pill("Open " + r.optString(2)) { open(when (k) { "l" -> "bible~vul~MAT~6~9"; "g" -> "bible~lxxg~JOH~1~1"; else -> "bible~web~GEN~1~1" }) }
                }
            }
        }
        head("The 50 most frequent words")
        if (k == "g" || k == "h") {
            val V = d.optJSONObject("vocab")?.optJSONArray(k)?.let { a -> (0 until a.length()).map(a::getJSONArray) } ?: emptyList()
            V.forEachIndexed { i, v ->
                item {
                    Row {
                        Text("${i + 1}", style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.width(28.dp).padding(top = 8.dp))
                        Column(Modifier.width(110.dp)) { script(v.optString(1), MaterialTheme.typography.titleLarge) }
                        Column(Modifier.weight(1f)) {
                            Text(v.optString(2), style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                            Text(v.optString(3) + " · " + "%,d times".format(v.optInt(4)), style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    }
                }
            }
            item {
                Text("Together these ${V.size} words occur " + "%,d".format(V.sumOf { it.optInt(4) }) + " times in the " + (if (k == "g") "New Testament" else "Hebrew Bible") +
                    ", counted in the concordance: learning them first makes most of any page familiar. Counts and glosses: STEPBible.org (Tyndale House, Cambridge), CC BY 4.0.",
                    style = MaterialTheme.typography.bodySmall, color = muted)
            }
        } else {
            val W = extra?.optJSONArray("words")?.let { a -> (0 until a.length()).map(a::getJSONArray) } ?: emptyList()
            W.forEach { w ->
                // Latin [form, count, ref, vulgate, douay, label]; Syriac [lexeme, count, form, verse, ref, kjv, label, translit, say]
                val (ref, a, b, lab) = if (k == "l") listOf(w.optString(2), w.optString(3), w.optString(4), w.optString(5)) else listOf(w.optString(4), w.optString(3), w.optString(5), w.optString(6))
                item {
                    Card(onClick = { ref.split('~').let { r -> if (r.size >= 3) open("bible~" + (if (k == "l") "vul" else "kjv") + "~${r[0]}~${r[1]}~${r[2]}") } }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            script(w.optString(0), MaterialTheme.typography.titleLarge)
                            Text(tr("%,d times").format(w.optInt(1)) + (if (k == "s" && w.optString(8).isNotEmpty()) " · say " + w.optString(8) else ""), style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.padding(top = 6.dp))
                        }
                        script(a, MaterialTheme.typography.bodyLarge)
                        Text("$b  $lab", style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                }
            }
            item {
                val n = W.sumOf { it.optInt(1) }; val t = extra?.optInt("total") ?: 1
                Text("Together these ${W.size} " + (if (k == "l") "forms" else "words") + " make up " + "%,d of the %,d".format(n, t) + " words of the " + (if (k == "l") "Vulgate" else "Peshitta New Testament") + ", more than ${100 * n / maxOf(1, t)} in every hundred.",
                    style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.padding(bottom = 24.dp))
            }
        }
    }
}
