package org.hcc.history

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/**
 * The Series for the native screens: assets/native/ (scripts/prepare_assets.py), built from src/data/SEASONS.json,
 * EP.json and every episode page (scripts/build_native.py).
 */
object Series {
    data class Episode(val id: String, val season: String, val title: String, val label: String, val min: Int, val img: String, val synopsis: String)
    data class Season(val id: String, val label: String, val title: String, val episodes: List<Episode>, val period: String = "", val intro: String = "", val img: String = "")

    private var seasons: List<Season>? = null
    private var byId: Map<String, Episode> = emptyMap()
    private var lang = ""

    /** The series in the reader's language: titles, synopses and season intros from the page's translations. */
    @Synchronized fun seasons(c: Context): List<Season> = seasons?.takeIf { lang == L10n.lang(c) } ?: run {
        lang = L10n.lang(c)
        val ep = try { JSONObject(Widgets.asset(c, "native/EP.json")) } catch (_: Exception) { JSONObject() }
        val all = HashMap<String, Episode>()
        for (id in ep.keys()) ep.getJSONObject(id).let { all[id] = Episode(id, it.optString("s"), L10n.row(c, "ep", id)?.optString(0) ?: it.optString("t"), it.optString("g"), it.optInt("m"), it.optString("i"), L10n.row(c, "ep", id)?.optString(1) ?: it.optString("y")) }
        byId = all
        val se = try { JSONArray(Widgets.asset(c, "native/SEASONS.json")) } catch (_: Exception) { JSONArray() }
        (0 until se.length()).map { se.getJSONObject(it) }.filter { it.optString("id").startsWith("vol-") }.map { s ->
            val e = s.optJSONArray("e") ?: JSONArray()
            val tr = L10n.row(c, "se", s.getString("id"))
            Season(s.getString("id"), s.optString("l"), tr?.optString(0) ?: s.optString("t"), (0 until e.length()).mapNotNull { all[e.getString(it)] }, s.optString("k"), tr?.optString(1) ?: s.optString("y"), s.optString("i"))
        }.also { seasons = it }
    }

    fun episode(c: Context, id: String): Episode? { seasons(c); return byId[id] }
    fun season(c: Context, id: String): Season? = seasons(c).firstOrNull { it.id == id }
    /** A page's blocks, translated whole where the page has a translation (native/pages/<lang>/), else in English. */
    fun page(c: Context, id: String): JSONObject? = L10n.lang(c).let { l -> (if (l == "en") "" else Widgets.asset(c, "native/pages/$l/$id.json")).ifEmpty { Widgets.asset(c, "native/pages/$id.json") } }
        .let { try { JSONObject(it) } catch (_: Exception) { null } }

    /** How far the reader got in each episode, 0..1, and when: the page's own record (hcc.watch) and the native one. */
    fun watched(c: Context): Map<String, Pair<Double, Long>> {
        val out = HashMap<String, Pair<Double, Long>>()
        Reader.obj(c, "hcc.watch")?.let { w -> for (k in w.keys()) w.optJSONObject(k)?.let { out[k] = it.optDouble("p", 0.0) to it.optLong("t", 0) } }
        val p = c.getSharedPreferences("watch", Context.MODE_PRIVATE)
        for ((k, v) in p.all) (v as? String)?.split(',')?.let { a -> val t = a[1].toLong(); if (t > (out[k]?.second ?: 0)) out[k] = a[0].toDouble() to t }
        return out
    }

    fun setWatched(c: Context, id: String, p: Double) {
        val old = watched(c)[id]?.first ?: 0.0
        c.getSharedPreferences("watch", Context.MODE_PRIVATE).edit().putString(id, "${maxOf(old, p)},${System.currentTimeMillis()}").apply()
    }

    /** The episode to continue: the latest one started and not finished, as the page picks it (js/home-nav.js). */
    fun continueId(c: Context): String? = watched(c).filter { it.value.first in 0.02..0.95 && byId.containsKey(it.key) }.maxByOrNull { it.value.second }?.key
}

@Composable
fun LibraryScreen(openEpisode: (String) -> Unit, open: (String) -> Unit, search: () -> Unit = {}) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val seasons = remember { Series.seasons(c) }
    val watched = remember { Series.watched(c) }
    val cont = remember { Series.continueId(c)?.let { Series.episode(c, it) } }
    LazyColumn(Modifier.fillMaxSize().background(p.background).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(tr("Library"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                SearchPill(search)
            }
        }
        if (cont != null) item {
            Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Card(onClick = { openEpisode(cont.id) }) {
                    Text(tr("CONTINUE · ") + cont.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                    Text(cont.title, style = MaterialTheme.typography.titleLarge)
                    Progress(watched[cont.id]?.first ?: 0.0)
                }
            }
        }
        items(seasons) { s ->
            Column(Modifier.padding(top = 20.dp)) {
                Text(s.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))
                Text(s.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp).clickable(role = Role.Button) { open(s.id) })
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(s.episodes) { e -> Poster(e, watched[e.id]?.first ?: 0.0) { openEpisode(e.id) } }
                }
            }
        }
        item {
            // the native reference tools
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TOOLS.filterKeys { it !in YOU_TOOLS && it !in PRAY_TOOLS }.forEach { (id, t) -> val sub = t.first
                    Card(onClick = { open(id) }) {
                        Text(Titles.of(LocalContext.current, id), style = MaterialTheme.typography.titleLarge)
                        Text(sub, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Text(tr("The rest of the reference shelf and the studies open in the full app."), style = MaterialTheme.typography.bodyMedium,
                color = p.onSurfaceVariant, modifier = Modifier.padding(20.dp).clickable(role = Role.Button) { open("library") })
        }
    }
}

@Composable
private fun Poster(e: Series.Episode, progress: Double, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    Column(Modifier.width(168.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(16.dp)).background(p.surfaceContainerHigh)) {
            assetImage("img/${e.img}.webp", 2)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                ?: Text(e.label, style = MaterialTheme.typography.titleLarge, color = p.onSurfaceVariant, modifier = Modifier.align(androidx.compose.ui.Alignment.Center))
            if (progress > 0) Box(Modifier.align(androidx.compose.ui.Alignment.BottomStart).fillMaxWidth().padding(8.dp)) { Progress(progress) }
        }
        Text(e.label + " · " + e.min + " min", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        Text(e.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun Progress(f: Double) {
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f.toFloat().coerceIn(0f, 1f)).background(MaterialTheme.colorScheme.primary))
    }
}

/** A season's own page: cover, dates, introduction, a play button and its episodes with your progress. */
@Composable
fun SeasonScreen(id: String, openEpisode: (String) -> Unit, close: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val s = remember(id) { Series.season(c, id) } ?: return
    val watched = remember { Series.watched(c) }
    val next = s.episodes.firstOrNull { (watched[it.id]?.first ?: 0.0) < 0.9 } ?: s.episodes.firstOrNull()
    LazyColumn(Modifier.fillMaxSize().background(p.background), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            if (s.img.isEmpty()) BackLink(close = close, modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp))
            else Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(p.surfaceContainerHigh)) {
                assetImage("img/${s.img}.webp", 1)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                BackLink(close = close, modifier = Modifier.statusBarsPadding().padding(12.dp)
                    .background(p.background.copy(alpha = .85f), RoundedCornerShape(50)).padding(horizontal = 12.dp))
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text((s.label + if (s.period.isNotEmpty()) " · " + s.period else "").uppercase(), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                Text(s.title, style = MaterialTheme.typography.displaySmall)
                Text("${s.episodes.size} episodes · ${s.episodes.sumOf { it.min }} min", style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant)
                if (s.intro.isNotEmpty()) Text(s.intro, style = MaterialTheme.typography.bodyLarge)
                next?.let { e -> Pill((if ((watched[e.id]?.first ?: 0.0) > 0) "Continue: " else "Play: ") + e.title, Modifier.fillMaxWidth().padding(top = 8.dp)) { openEpisode(e.id) } }
            }
        }
        items(s.episodes, key = { it.id }) { e ->
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { openEpisode(e.id) }.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.width(112.dp).aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp)).background(p.surfaceContainerHigh)) {
                    assetImage("img/${e.img}.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    val w = watched[e.id]?.first ?: 0.0
                    if (w > 0) Box(Modifier.align(androidx.compose.ui.Alignment.BottomStart).fillMaxWidth().padding(6.dp)) { Progress(w) }
                }
                Column(Modifier.weight(1f)) {
                    Text(e.label + " · " + e.min + " min", style = MaterialTheme.typography.labelMedium, color = p.onSurfaceVariant)
                    Text(e.title, style = MaterialTheme.typography.titleMedium)
                    Text(e.synopsis, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
