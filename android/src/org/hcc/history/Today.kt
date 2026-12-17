package org.hcc.history

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Calendar
import java.util.Date

/** One step of Today's path: what kind, its title and line, a picture, where it opens. */
private data class Step(val key: String, val title: String, val sub: String, val img: String, val hash: String)

/** The picture behind Today's hero, by the season of the Church's year (pictures from the app's own library). */
private fun heroImage(season: String, day: Int, seasons: List<Series.Season>): String = when (season) {
    "Advent", "Christmas" -> "i04f400227"
    else -> seasons.filter { it.img.isNotEmpty() }.let { if (it.isEmpty()) "i04f400227" else it[Math.floorMod(day, it.size)].img }
}

/**
 * Today (Figma: 02 Today): a full-bleed picture with the day's word and the way into the calendar, then Today's path,
 * what to continue, the saints and feasts, a word from the Fathers and on this day. Everything that was on Today before
 * is still here or one tap away (the season carousel in Explore, the Church in a Year in You, the prayer for this hour in Pray).
 */
@Composable
internal fun Today(open: (String) -> Unit, search: () -> Unit, openBible: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val ed = remember { Widgets.defEd(c) }
    val verse = remember { Widgets.verse(c) }
    val quote = remember { Daily.today(c) }
    val otd = remember { Widgets.otdAt(c, 0) }
    val lit = remember { Liturgy.of() }
    val seasons = remember { Series.seasons(c) }
    var done by remember { mutableStateOf(NativeActivity.done(c)) }
    val plan = remember { Plans.active(c)?.let { pl -> Plans.state(c, pl).takeIf { it.next != null }?.let { pl to it } } }
    val planEp = plan?.let { Series.episode(c, it.second.next!!) }
    val steps = remember(otd) {
        val pr = Prayers.forHour(c)
        listOfNotNull(
            Step("pray", pr?.title ?: L10n.tr(c, "A prayer for this hour"), L10n.tr(c, Prayers.hourTheme(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)).replaceFirstChar { it.uppercase() }) + " · " + (pr?.trad ?: ""), "ieb3fe8e66", pr?.let { "prayer:" + it.id } ?: "prayers"),
            Step("read", L10n.tr(c, "Today’s readings"), L10n.tr(c, "The lectionary of your tradition"), "i5fc7c1b9f", "ref-readings"),
            planEp?.let { e -> Step("plan", e.title, e.label + " · " + e.min + " min", e.img, e.id) }
                ?: Step("hist", otd?.optString(3)?.takeIf { it.isNotEmpty() } ?: L10n.tr(c, "On this day"), L10n.tr(c, "On this day in the Church"), "i4ad462670", Widgets.otdHash(otd)),
        )
    }
    val next = steps.firstOrNull { it.key !in done }
    val top = rememberScrollState()
    Box(Modifier.fillMaxSize().background(p.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(top), verticalArrangement = Arrangement.spacedBy(32.dp)) {
            // the hero: a picture for the season, the day's word over it, and the day's first step
            Box(Modifier.fillMaxWidth().height(620.dp).background(Color(0xFF0D0B09))) {
                val day = remember { OfficeCal.today() }
                assetImage("img/${remember { heroImage(lit.first, day, seasons) }}.webp", 1)?.let {
                    Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFF0D0B09).copy(.35f), .3f to Color.Transparent, .5f to Color(0xFF0D0B09).copy(.5f), .9f to Color(0xFF0D0B09).copy(.92f), 1f to p.background)))
                Row(Modifier.statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayPill(lit) { open("ref-calendar") }
                    Spacer(Modifier.weight(1f))
                    IconBtn(Icons.search, "Search", glass = true, onClick = search)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (verse != null) {
                        Eyebrow(tr("Verse of the day") + " · " + Widgets.vBy(verse, ed), color = Color(0xFFEBD3A0))
                        Text(Widgets.vText(verse, ed), style = MaterialTheme.typography.displayMedium, color = Color(0xFFFFFDF8), maxLines = 5, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.tap(shape = RoundedCornerShape(12.dp)) { BiblePlace.put(c, Widgets.vEd(verse, ed), verse.optString("b"), Widgets.vNum(verse, ed)[0]); openBible() })
                    } else Text(tr(NativeActivity.greeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))), style = MaterialTheme.typography.displayMedium, color = Color(0xFFFFFDF8))
                    Text(tr("Today’s path") + " · ${steps.size} " + tr("steps") + " · " + tr(lit.first), style = MaterialTheme.typography.bodyMedium, color = Color(0xFFDCD3C2))
                    Row(Modifier.padding(top = 2.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (next != null) Btn(if (done.isEmpty()) "Begin today" else "Continue", icon = Icons.play) { NativeActivity.tick(c, next.key); done = NativeActivity.done(c); open(next.hash) }
                        else Btn("Done for today", style = "glass", icon = Icons.check) { }
                        Btn("Readings", style = "glass") { open("ref-readings") }
                    }
                }
            }

            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 140.dp), verticalArrangement = Arrangement.spacedBy(36.dp)) {
                // Today's path: three steps, the next one raised, with a play button
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeader("Today’s path", "Change") { open("ref-plans") }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(28.dp)).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        steps.forEachIndexed { i, s ->
                            val ok = s.key in done
                            val now = s == next
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (now) p.surfaceContainerHigh else Color.Transparent)
                                .tap(shape = RoundedCornerShape(20.dp)) { NativeActivity.tick(c, s.key); done = NativeActivity.done(c); open(s.hash) }.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Box(Modifier.size(24.dp).clip(CircleShape).background(if (ok) p.primary else Color.Transparent)
                                    .border(1.5.dp, if (ok) Color.Transparent else if (now) p.primary else p.outline, CircleShape), contentAlignment = Alignment.Center) {
                                    if (ok) Icon(Icons.check, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(14.dp))
                                    else Text("${i + 1}", style = caption, color = if (now) p.primary else p.onSurfaceVariant)
                                }
                                Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(p.surfaceContainerHigh)) {
                                    assetImage("img/${s.img}.webp", 8)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(s.title, style = MaterialTheme.typography.titleMedium, color = if (ok) p.onSurfaceVariant else p.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(s.sub, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                if (now) Box(Modifier.size(36.dp).clip(CircleShape).background(p.primary), contentAlignment = Alignment.Center) {
                                    Icon(Icons.play, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(16.dp))
                                } else Icon(Icons.chevron, contentDescription = null, tint = p.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // Continue: the episode being read, the Bible where you left it, and a reading plan
                val cont = remember { Series.continueId(c)?.let { Series.episode(c, it) } }
                val place = remember { BiblePlace.get(c) }
                val book = remember { Bible.editions(c).firstOrNull { it.id == place.first }?.books?.firstOrNull { it.code == place.second } }
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeader("Continue", "Explore") { open("library") }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val e = cont ?: seasons.firstOrNull()?.episodes?.firstOrNull()
                        e?.let { ShelfCard(tr("Episode"), it.title, it.label + " · " + it.min + " min", it.img, Series.watched(c)[it.id]?.first ?: 0.0) { open(it.id) } }
                        ShelfCard(tr("Bible"), "${book?.name ?: place.second} ${place.third}", Bible.editions(c).firstOrNull { it.id == place.first }?.name ?: "", "id20767e6e",
                            book?.let { place.third / it.chapters.toDouble() } ?: 0.0) { openBible() }
                        plan?.let { (pl, st) -> ShelfCard(tr("Reading plans"), pl.title, tr("Day") + " ${st.done + 1} " + tr("of") + " ${pl.eps.size}", planEp?.img ?: "i5fc7c1b9f", st.done / pl.eps.size.toDouble()) { open("ref-plans") } }
                    }
                }

                // Saints and feasts: the season with its colour, then the day's feasts
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SectionHeader("Saints and feasts", "Calendar") { open("ref-calendar") }
                    val feasts = remember { Saints.on(c, Calendar.getInstance()).sortedByDescending { if (it.link.isNotEmpty()) 1 else 0 }.take(3) }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(28.dp)).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(3.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(lit.third))
                            Column {
                                Text(Liturgy.title(c), style = MaterialTheme.typography.titleLarge)
                                Text(tr(lit.second) + " · " + java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(Date()), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                            }
                        }
                        // the reader's fast today, when their tradition keeps one
                        remember { Fasting.mine(c)?.let { Fasting.on(it, OfficeCal.today()) } }?.let { f ->
                            Row(Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(12.dp)) { open("ref-fasting") }, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(tr(f.first), style = MaterialTheme.typography.titleSmall)
                                    Text(tr(f.second), style = caption, color = p.onSurfaceVariant)
                                }
                                Icon(Icons.chevron, contentDescription = null, tint = p.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }
                        // 16–24 December: the day of the Christmas novena and its prayer
                        remember { Prayers.novenaDay()?.let { d -> Prayers.novena(c, d)?.let { d to it } } }?.let { (d, x) ->
                            Row(Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(12.dp)) { open("prayer:christmas-novena") }, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(tr("Christmas novena") + " · " + tr("Day") + " $d " + tr("of") + " 9", style = MaterialTheme.typography.titleSmall)
                                    Text(x, style = caption, color = p.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.chevron, contentDescription = null, tint = p.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (feasts.isEmpty()) Text(tr("No feast or memory in the calendar for this day."), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant)
                        feasts.forEach { f ->
                            androidx.compose.material3.HorizontalDivider(color = p.outlineVariant)
                            Row(Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(12.dp)) { open(f.link.ifEmpty { "ref-calendar" }) }, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(f.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(f.trads, style = caption, color = p.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.chevron, contentDescription = null, tint = p.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // a word from the Fathers, on gold-soft
                if (quote != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.primaryContainer).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.quote, contentDescription = null, tint = p.primary, modifier = Modifier.size(28.dp))
                    Text(quote.optString("q"), style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic, fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.05f, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * .94f), color = p.onSurface)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(Daily.cite(quote), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, modifier = Modifier.weight(1f))
                        IconBtn(Icons.share, "Share card") { Export.share(c, Export.card(c, quote.optString("q"), "", Daily.cite(quote), ""), "image/png") }
                    }
                }

                // on this day
                if (otd != null) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.surfaceContainer).border(1.dp, p.outlineVariant, RoundedCornerShape(24.dp))
                    .tap(shape = RoundedCornerShape(24.dp)) { open(Widgets.otdHash(otd)) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(p.surfaceContainerHigh)) {
                        assetImage("img/i4ad462670.webp", 8)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Eyebrow(tr("On this day") + " · " + Widgets.dayMonth(c, otd))
                        Text(otd.optString(3), style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(Widgets.otdBy(c, otd), style = caption, color = p.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                // the verse of the day as a card to share (it is the hero's word)
                if (verse != null) Btn("Share the verse of the day", style = "secondary", icon = Icons.share, modifier = Modifier.fillMaxWidth()) {
                    Export.share(c, Export.card(c, Widgets.vText(verse, ed), "", Widgets.vBy(verse, ed), ""), "image/png")
                }
            }
        }
        TopTitle(tr(NativeActivity.greeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))), remember { androidx.compose.runtime.derivedStateOf { top.value > 560 } }.value)
    }
}

/** The day pill (Figma: Today's top bar): the liturgical colour, the date and the season; it opens the calendar. */
@Composable
private fun DayPill(lit: Triple<String, String, Color>, onClick: () -> Unit) {
    val c = LocalContext.current
    Row(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF0D0B09).copy(.35f)).tap(shape = RoundedCornerShape(18.dp), onClick = onClick)
        .padding(start = 14.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(lit.third))
        Text(java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.forLanguageTag(L10n.lang(c))).format(Date()) + " · " + Liturgy.title(c), style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = Color(0xFFFFFDF8), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(Icons.down, contentDescription = null, tint = Color(0xFFFFFDF8), modifier = Modifier.size(16.dp))
    }
}

/** A picture card on a sideways shelf (Figma: Continue): kind, title, a line, and how far you are. */
@Composable
internal fun ShelfCard(kind: String, title: String, sub: String, img: String, progress: Double, onClick: () -> Unit) {
    Box(Modifier.width(272.dp).height(180.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).tap(shape = RoundedCornerShape(24.dp), onClick = onClick)) {
        assetImage("img/$img.webp", 4)?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.3f to Color.Transparent, 1f to Color(0xFF0D0B09).copy(.88f))))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Eyebrow(kind, color = Color(0xFFEBD3A0))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFFDF8), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = caption, color = Color(0xFFDCD3C2), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (progress > 0) Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(.25f))) {
                Box(Modifier.fillMaxWidth(progress.toFloat().coerceIn(0f, 1f)).height(3.dp).background(MaterialTheme.colorScheme.primary))
            }
        }
    }
}
