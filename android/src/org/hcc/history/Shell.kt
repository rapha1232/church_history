package org.hcc.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The shell of the 2027 redesign (Figma "Church History — Redesign 2027", Design System page): the floating glass pill
 * tab bar with its round search button beside it, the mini-player above them, the full player, and the line icons.
 */

/** A 24-unit line drawing, stroke 1.8, round caps: the icon style of the design system. */
internal fun lineIcon(d: String, fill: Boolean = false): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes(d), fill = if (fill) SolidColor(Color.Black) else null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()

internal object Icons {
    val today = lineIcon("M12 3v2.2 M12 18.8V21 M3 12h2.2 M18.8 12H21 M5.6 5.6l1.6 1.6 M16.8 16.8l1.6 1.6 M5.6 18.4l1.6-1.6 M16.8 7.2l1.6-1.6 M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8")
    val pray = lineIcon("M12 3.5c1.4 1.6 1.4 3 0 4.5-1.4-1.5-1.4-2.9 0-4.5z M9.5 10h5v10.5h-5z M7 20.5h10")
    val bible = lineIcon("M5 4.5A1.5 1.5 0 0 1 6.5 3H19v15H6.5A1.5 1.5 0 0 0 5 19.5z M5 19.5A1.5 1.5 0 0 0 6.5 21H19 M12 6.5v7M9.5 9h5")
    val explore = lineIcon("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18 M15.6 8.4l-2.1 5.1-5.1 2.1 2.1-5.1z")
    val you = lineIcon("M8.5 8.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0 M5 20a7 7 0 0 1 14 0")
    val search = lineIcon("M10.5 4a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13 M15.4 15.4L20 20")
    val play = lineIcon("M8 5.5v13l10.5-6.5z", fill = true)
    val pause = lineIcon("M8.5 5.5v13 M15.5 5.5v13")
    val close = lineIcon("M6.5 6.5l11 11 M17.5 6.5l-11 11")
    val prev = lineIcon("M6.5 6v12 M18 6l-8.5 6 8.5 6z", fill = true)
    val next = lineIcon("M17.5 6v12 M6 6l8.5 6L6 18z", fill = true)
    val down = lineIcon("M6 9.5l6 6 6-6")
    val chevron = lineIcon("M9.5 6l6 6-6 6")
    val back = lineIcon("M14.5 6l-6 6 6 6")
    val headphones = lineIcon("M4 15v-3a8 8 0 0 1 16 0v3 M4 15h3v5H5.5A1.5 1.5 0 0 1 4 18.5z M20 15h-3v5h1.5a1.5 1.5 0 0 0 1.5-1.5z")
    val type = lineIcon("M3.5 18l4.5-12 4.5 12 M5.2 13.5h5.6 M14.5 18v-.5a2.75 2.75 0 0 1 5.5 0V18 M14.5 13.2a2.75 2.75 0 0 1 5.5 0V18")
    val bookmark = lineIcon("M6.5 4h11v16l-5.5-4-5.5 4z")
    val calendar = lineIcon("M4.5 6.5h15v13h-15z M4.5 10.5h15 M8.5 4v4 M15.5 4v4")
    val more = lineIcon("M6 12h.01 M12 12h.01 M18 12h.01")
    val share = lineIcon("M12 15V4 M8 7.5L12 4l4 3.5 M6 11v8.5h12V11")
    val note = lineIcon("M6.5 3.5h8l3.5 3.5v13.5h-11.5z M14.5 3.5V7H18 M9 11.5h6 M9 15h6")
    val highlight = lineIcon("M5 19.5h14 M7.5 15.5l9.5-9.5 2 2-9.5 9.5H7.5z")
    val heart = lineIcon("M12 19.5s-7.5-4.4-7.5-9.7A4.1 4.1 0 0 1 12 7.5a4.1 4.1 0 0 1 7.5 2.3c0 5.3-7.5 9.7-7.5 9.7z")
    val layers = lineIcon("M12 4l8.5 4.5L12 13 3.5 8.5z M3.5 12.5L12 17l8.5-4.5 M3.5 16.5L12 21l8.5-4.5")
    val book = lineIcon("M3.5 5.5h6a2.5 2.5 0 0 1 2.5 2.5v11.5a2 2 0 0 0-2-2H3.5z M20.5 5.5h-6A2.5 2.5 0 0 0 12 8v11.5a2 2 0 0 1 2-2h6.5z")
    val timeline = lineIcon("M4 12h16 M7 8v8 M12 6v12 M17 9v6")
    val people = lineIcon("M9 11a3 3 0 1 0 0-6a3 3 0 1 0 0 6 M3.5 19a5.5 5.5 0 0 1 11 0 M16 5.3a3 3 0 0 1 0 5.4 M17.5 14a5.5 5.5 0 0 1 3 5")
    val map = lineIcon("M3.5 6.5l5.5-2 6 2 5.5-2v13l-5.5 2-6-2-5.5 2z M9 4.5v13 M15 6.5v13")
    val church = lineIcon("M12 2.5v4 M10.5 4h3 M6 21v-8.5l6-5 6 5V21z M10 21v-4a2 2 0 0 1 4 0v4 M3.5 21h17")
    val globe = lineIcon("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18 M3 12h18 M12 3c2.5 2.6 3.8 5.6 3.8 9s-1.3 6.4-3.8 9c-2.5-2.6-3.8-5.6-3.8-9S9.5 5.6 12 3z")
    val beads = lineIcon("M12 3.5a2 2 0 1 0 0 4a2 2 0 1 0 0-4 M12 7.5v3 M9 13.5a3 3 0 1 0 6 0a3 3 0 1 0-6 0 M12 16.5v4 M10.5 19h3")
    val quote = lineIcon("M5 17.5c2.5-1 3.5-3 3.5-5.5H5V6.5h5.5V12c0 3.5-1.8 6-5.5 7 M13.5 17.5c2.5-1 3.5-3 3.5-5.5h-3.5V6.5H19V12c0 3.5-1.8 6-5.5 7")
    val sliders = lineIcon("M4 7h10 M18 7h2 M14 4.5v5 M4 17h2 M10 17h10 M6 14.5v5")
    val clock = lineIcon("M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17 M12 7.5V12l3 2")
    val moon = lineIcon("M19.5 14.5A8 8 0 0 1 9.5 4.5a8 8 0 1 0 10 10z")
    val sun = lineIcon("M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8 M12 2.5v2 M12 19.5v2 M2.5 12h2 M19.5 12h2 M5.3 5.3l1.4 1.4 M17.3 17.3l1.4 1.4 M5.3 18.7l1.4-1.4 M17.3 6.7l1.4-1.4")
    val plus = lineIcon("M12 5v14 M5 12h14")
    val check = lineIcon("M5.5 12.5l4 4 9-9")
    val download = lineIcon("M12 4v11 M7.5 11L12 15.5 16.5 11 M5 19.5h14")
    val replay = lineIcon("M5 12a7 7 0 1 0 2-4.9 M5 4.5v3.5h3.5")
    val forward = lineIcon("M19 12a7 7 0 1 1-2-4.9 M19 4.5v3.5h-3.5")
    val tabs = listOf(today, pray, bible, explore, you)
}

/** The liturgical colour of a day (Western calendar, as the Office reckons it): the dot beside Today's date. */
internal object Liturgy {
    val VIOLET = Color(0xFF8A5FB8); val WHITE = Color(0xFFE9DFC6); val RED = Color(0xFFC2392E); val GREEN = Color(0xFF4F8F5E); val ROSE = Color(0xFFD98CA6)
    /** The season and its week for the day pill: "Advent, week 3" (the week only where the Office numbers it). */
    fun title(c: android.content.Context, d: Int = OfficeCal.today()): String {
        val s = L10n.tr(c, of(d).first)
        val n = Regex("^Week of (\\d+) ").find(OfficeCal.where(d).week)?.groupValues?.get(1)
        return if (n != null && of(d).first != "Ordinary Time") s + ", " + L10n.tr(c, "week") + " " + n else s
    }
    /** [season name, colour name, colour] for day [d] (OfficeCal day number). */
    fun of(d: Int = OfficeCal.today()): Triple<String, String, Color> {
        val w = OfficeCal.where(d)
        val dw = OfficeCal.dow(d)
        return when (OfficeCal.mpSeason(d, "")) {
            "Advent" -> if (dw == 0 && w.week.startsWith("Week of 3")) Triple("Advent", "Rose", ROSE) else Triple("Advent", "Violet", VIOLET)
            "Christmas" -> Triple("Christmas", "White", WHITE)
            "Epiphany" -> if (w.week == "The Epiphany and Following") Triple("Christmas", "White", WHITE) else Triple("Ordinary Time", "Green", GREEN)
            "Holy Week" -> Triple("Holy Week", "Red", RED)
            "Lent" -> Triple("Lent", "Violet", VIOLET)
            "Easter Season" -> if (d == w.pent) Triple("Pentecost", "Red", RED) else Triple("Easter", "White", WHITE)
            "Trinity Sunday" -> Triple("Trinity Sunday", "White", WHITE)
            else -> if (d == w.pent) Triple("Pentecost", "Red", RED) else Triple("Ordinary Time", "Green", GREEN)
        }
    }
}

/** A small capitalised label in the rubric red: the eyebrow over every section of the redesign. */
@Composable
internal fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.tertiary) =
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)

/** Material/Glass and Elevation/Float: the raised colour, a hairline border (border/subtle) and the float shadow. */
@Composable
internal fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape, elevation: Dp = 16.dp): Modifier {
    val p = MaterialTheme.colorScheme
    return shadow(elevation, shape, ambientColor = Color.Black.copy(.32f), spotColor = Color.Black.copy(.32f))
        .clip(shape).background(p.surfaceContainerHigh.copy(alpha = .96f)).border(1.dp, p.outlineVariant, shape)
}

/** The tab bar (Figma: TabBar): one floating pill, five tabs; the chosen one gold, its icon in a gold-soft indicator. */
@Composable
internal fun GlassTabBar(labels: List<String>, tab: Int, select: (Int) -> Unit) {
    val p = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(68.dp).glass(RoundedCornerShape(34.dp)).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEachIndexed { i, l ->
            val on = i == tab
            val fg by animateColorAsState(if (on) p.primary else p.onSurfaceVariant, label = "tab")
            val ind by animateColorAsState(if (on) p.primaryContainer else Color.Transparent, label = "tabbg")
            Column(Modifier.width(64.dp).height(56.dp).clip(RoundedCornerShape(16.dp)).tap(role = Role.Tab, shape = RoundedCornerShape(16.dp)) { select(i) }.semantics { selected = on },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
                Box(Modifier.width(56.dp).height(30.dp).clip(RoundedCornerShape(15.dp)).background(ind), contentAlignment = Alignment.Center) {
                    Icon(Icons.tabs[i], contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                }
                Text(tr(l), style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1, overflow = TextOverflow.Clip)
            }
        }
    }
}

/** IconButton (Figma): 44dp round; Glass over pictures, Surface on the page. */
@Composable
internal fun IconBtn(icon: ImageVector, label: String, glass: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    val said = tr(label)
    Box(modifier.size(44.dp).clip(CircleShape).background(if (glass) Color(0xFF0D0B09).copy(.35f) else p.surfaceContainerHigh).tap(shape = CircleShape, onClick = onClick)
        .semantics { contentDescription = said }, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = if (glass) Color(0xFFFFFDF8) else p.onSurface, modifier = Modifier.size(22.dp))
    }
}

/** Button (Figma): a 52dp pill. primary gold, secondary raised, glass over pictures, ghost gold text. */
@Composable
internal fun Btn(label: String, style: String = "primary", icon: ImageVector? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    val (bg, fg) = when (style) {
        "primary" -> p.primary to p.onPrimary
        "secondary" -> p.surfaceContainerHigh to p.onSurface
        "glass" -> Color.White.copy(.16f) to Color(0xFFFFFDF8)
        else -> Color.Transparent to p.primary
    }
    Row(modifier.height(52.dp).clip(shape).background(bg).then(if (style == "glass") Modifier.border(1.dp, Color.White.copy(.22f), shape) else Modifier)
        .tap(shape = shape, onClick = onClick).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(tr(label), style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** SectionHeader (Figma): a Title/L heading and a gold action on the right. */
@Composable
internal fun SectionHeader(title: String, action: String? = null, modifier: Modifier = Modifier, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Text(tr(title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        if (action != null) Text(tr(action), style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize), color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.tap(onClick = onAction).padding(horizontal = 4.dp, vertical = 6.dp))
    }
}

/** ListRow (Figma): a 44dp gold-soft tile with an icon (or a picture), title, a line under it, and a chevron. */
@Composable
internal fun ListRow(title: String, sub: String = "", icon: ImageVector? = null, img: String? = null, trailing: ImageVector? = Icons.chevron, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().tap(shape = RoundedCornerShape(16.dp), onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (img != null || icon != null) Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(p.primaryContainer), contentAlignment = Alignment.Center) {
            val pic = img?.let { assetImage("img/$it.webp", 8) }
            if (pic != null) androidx.compose.foundation.Image(pic, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else if (icon != null) Icon(icon, contentDescription = null, tint = p.primary, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tr(title), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) Icon(trailing, contentDescription = null, tint = p.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

/** UI/Caption: 12/16 for the small print under things. */
internal val caption @Composable get() = MaterialTheme.typography.bodySmall.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize, lineHeight = MaterialTheme.typography.labelMedium.lineHeight, letterSpacing = .1.sp)

/** MiniPlayer (Figma): what is read aloud, above the tab bar; artwork, title, time left, play or pause, and a gold progress line. Tap for the player. */
@Composable
internal fun MiniPlayer(expand: () -> Unit) {
    if (!ReadAloud.on.value) return
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    val i = ReadAloud.at.intValue.coerceAtLeast(0)
    val n = ReadAloud.queue.size.coerceAtLeast(1)
    val shape = RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(64.dp).glass(shape).tap(shape = shape, onClick = expand)) {
        Row(Modifier.fillMaxSize().padding(start = 10.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(p.primaryContainer)) {
                assetImage("img/${ReadAloud.art}.webp", 8)?.let { androidx.compose.foundation.Image(it, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(ReadAloud.queue.label(i), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tr("Read aloud") + " · " + left(n - i), style = caption, color = p.onSurfaceVariant, maxLines = 1)
            }
            PlayerButton(if (ReadAloud.isPlaying.value) Icons.pause else Icons.play, if (ReadAloud.isPlaying.value) "Pause" else "Play", 44.dp) { toggle(c) }
        }
        Box(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 18.dp, bottom = 2.dp).fillMaxWidth((i + 1f) / n).height(2.dp).background(p.primary, RoundedCornerShape(1.dp)))
    }
}

/** About six seconds a verse at the normal rate. */
@Composable
private fun left(verses: Int): String = maxOf(1, (verses * 6 / ReadAloud.rate / 60).toInt()).let { "$it " + tr("min left") }

private fun toggle(c: android.content.Context) {
    ReadAloud.send(c, if (ReadAloud.isPlaying.value) "pause" else "resume"); ReadAloud.isPlaying.value = !ReadAloud.isPlaying.value
}
private fun jump(c: android.content.Context, k: Int) {
    ReadAloud.queue.i = k.coerceIn(0, maxOf(0, ReadAloud.queue.size - 1)); ReadAloud.send(c, "play")
}

@Composable
private fun PlayerButton(icon: ImageVector, label: String, size: Dp, filled: Boolean = false, light: Boolean = false, onClick: () -> Unit) {
    val p = MaterialTheme.colorScheme
    val said = tr(label)
    Box(Modifier.size(size).clip(CircleShape).background(if (filled) p.primary else Color.Transparent).tap(shape = CircleShape, onClick = onClick)
        .semantics { contentDescription = said }, contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = if (filled) p.onPrimary else if (light) Color(0xFFFFFDF8) else p.onSurface, modifier = Modifier.size(if (filled) size * .4f else 24.dp))
    }
}

/** The player (Figma: 06 Now praying): the picture behind, dimmed; the artwork; the verse being read with the next one faded;
 *  where you are; replay, play or pause, forward; then text size, speed, voice and stop. */
@Composable
internal fun PlayerScreen(close: () -> Unit, openBible: () -> Unit) {
    val c = LocalContext.current
    val p = MaterialTheme.colorScheme
    androidx.activity.compose.BackHandler(onBack = close)
    androidx.compose.runtime.LaunchedEffect(ReadAloud.on.value) { if (!ReadAloud.on.value) close() }
    val i = ReadAloud.at.intValue.coerceAtLeast(0)
    val n = ReadAloud.queue.size.coerceAtLeast(1)
    val pic = assetImage("img/${ReadAloud.art}.webp", 2)
    val ink = Color(0xFFFFFDF8)
    var big by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xFF0D0B09))) {
        pic?.let { androidx.compose.foundation.Image(it, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = .55f; scaleX = 1.15f; scaleY = 1.15f }) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xFF0D0B09).copy(.55f), .45f to Color(0xFF0D0B09).copy(.75f), 1f to Color(0xFF0D0B09))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.down, "Close", glass = true, onClick = close)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Eyebrow(tr("Read aloud"), color = Color(0xFFEBD3A0))
                    Text(tr("verse") + " ${i + 1} " + tr("of") + " $n", style = caption, color = Color(0xFFDCD3C2))
                }
                IconBtn(Icons.book, "Open in the Bible", glass = true) { close(); openBible() }
            }
            Box(Modifier.padding(top = 20.dp).size(236.dp).shadow(24.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(p.primaryContainer)) {
                pic?.let { androidx.compose.foundation.Image(it, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            }
            Text(ReadAloud.queue.label(i), style = MaterialTheme.typography.headlineMedium, color = ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 20.dp))
            Column(Modifier.weight(1f).padding(top = 12.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                val st = MaterialTheme.typography.bodyLarge.let { if (big) it.copy(fontSize = it.fontSize * 1.2f, lineHeight = it.lineHeight * 1.2f) else it }
                Text(ReadAloud.queue.text(i).orEmpty(), style = st, color = ink, textAlign = TextAlign.Center)
                ReadAloud.queue.text(i + 1)?.let { Text(it, style = st, color = ink.copy(.4f), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)) }
            }
            Slider(value = i.toFloat(), onValueChange = { ReadAloud.at.intValue = it.toInt() }, onValueChangeFinished = { jump(c, ReadAloud.at.intValue) },
                valueRange = 0f..maxOf(1f, n - 1f), colors = SliderDefaults.colors(thumbColor = ink, activeTrackColor = p.primary, inactiveTrackColor = ink.copy(.2f)))
            Row(Modifier.fillMaxWidth()) {
                Text("${i + 1}", style = caption, color = Color(0xFFDCD3C2), modifier = Modifier.weight(1f))
                Text("−" + left(n - i), style = caption, color = Color(0xFFDCD3C2))
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally)) {
                PlayerButton(Icons.replay, "Previous verse", 56.dp, light = true) { jump(c, i - 1) }
                PlayerButton(if (ReadAloud.isPlaying.value) Icons.pause else Icons.play, if (ReadAloud.isPlaying.value) "Pause" else "Play", 76.dp, filled = true) { toggle(c) }
                PlayerButton(Icons.forward, "Next verse", 56.dp, light = true) { jump(c, i + 1) }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                PlayerTool(Icons.type, "Text") { big = !big }
                PlayerTool(Icons.headphones, "${ReadAloud.rate}×") {
                    ReadAloud.rate = listOf(.75f, 1f, 1.25f, 1.5f).let { r -> r[(r.indexOf(ReadAloud.rate) + 1) % r.size] }; if (ReadAloud.isPlaying.value) ReadAloud.send(c, "play") }
                PlayerTool(Icons.globe, "Voice") { open(c, "ref-settings") }
                PlayerTool(Icons.close, "Stop") { ReadAloud.send(c, "stop"); close() }
            }
        }
    }
}

private fun open(c: android.content.Context, h: String) = (c as? NativeActivity)?.incoming?.let { it.value = h }

@Composable
private fun PlayerTool(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.width(64.dp).tap(shape = RoundedCornerShape(12.dp), onClick = onClick).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = Color(0xFFFFFDF8), modifier = Modifier.size(22.dp))
        Text(tr(label), style = caption, color = Color(0xFFDCD3C2))
    }
}
