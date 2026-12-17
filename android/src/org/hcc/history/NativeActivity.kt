package org.hcc.history

import androidx.compose.runtime.CompositionLocalProvider
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/**
 * The native app (docs: "Plan: a native Android app beside the website"): tabs as on the page (Today, Bible, Pray,
 * Library, You), all native; what is not ported yet (the reference pages, studies, the notebook) opens in the page.
 *
 * Today, drawn natively (step 2 of the native app, docs: "Plan: a native Android app beside the website").
 * Same content and order as the page's Today (js/today.js): greeting and date, Today's path, the verse and quote of
 * the day, on this day. The data is what the widgets already read (Widgets.java, Daily.java), so both agree.
 * Anything not yet native opens in the page at its address, as agreed for the early release.
 */
class NativeActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        val start = if (intent.getStringExtra("tab") == "bible") 2 else 0
        incoming.value = route(this, intent)
        Motion.read(this)
        L10n.dropLang()   // the phone's language may have changed while the app was away
        warm(applicationContext)
        setContent { HccTheme { Tabs(start, ::openPage, incoming); UpdateOffer(); UndoHost(); if (Build.FINGERPRINT != "robolectric") Onboarding() } }
        if (Build.FINGERPRINT != "robolectric") Updater.checkOnStart(this)   // not in the unit tests: a real release found online would open its offer over every screen
    }

    /** Read the data the tabs draw from once, off the main thread, so the first look at each tab doesn't wait on parsing. */
    private fun warm(c: Context) = Thread {
        runCatching { L10n.tr(c, "Today"); Series.seasons(c); Plans.all(c); Prayers.list(c); Widgets.verse(c); Widgets.otdAt(c, 0); Widgets.saints(c); Daily.today(c); People.all(c); if (UserEds.widgetsStale(c)) UserEds.widgets(c) }
    }.apply { priority = Thread.NORM_PRIORITY }.start()   // not MIN: the first screen waits on the same locks (People.all, Series.seasons…), and a starved thread holding one stalls start-up on slow phones

    /** An address from a widget or a notification (Widgets.HOME), opened natively when its screen is native. */
    internal val incoming = androidx.compose.runtime.mutableStateOf<String?>(null)
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); incoming.value = route(this, i) }

    /** An address no native screen knows (none are left in the pages and data): a web link opens in the browser, anything else says so. */
    private fun openPage(hash: String) {
        if (hash.startsWith("http")) try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(hash))) } catch (_: Exception) { }
        else android.widget.Toast.makeText(this, L10n.tr(this, "This page is not in the app"), android.widget.Toast.LENGTH_SHORT).show()
    }

    companion object {
        private val HASH = Regex("[A-Za-z0-9~_%.:-]{1,200}")
        /** The address a widget or notification asks for ("hash" extra). */
        fun hashOf(i: Intent?): String? = i?.getStringExtra("hash")?.takeIf { HASH.matches(it) }
        /** Where an intent asks to go: words chosen in another app ("Look up in Church History" in the text menu), a study file another app
         *  opened with this one, or an address from a widget, a notification or a launcher shortcut ("continue": the episode being read). */
        fun route(c: Context, i: Intent?): String? {
            i?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim()?.take(120)?.takeIf { it.length >= 2 }?.let { return lookup(c, it) }
            if (i?.action == Intent.ACTION_VIEW) i.data?.let { u -> val n = StudyStore.importUri(c, u)
                android.widget.Toast.makeText(c, StudyStore.added(c, n), android.widget.Toast.LENGTH_SHORT).show()
                return if (n > 0) "studies" else null }
            return hashOf(i)?.let { if (it == "continue") Series.continueId(c) ?: "library" else it }
        }
        /** A Bible reference opens at that chapter; anything else is searched for everywhere. */
        fun lookup(c: Context, q: String): String = Search.reference(c, q)?.let { (b, ch, v) -> "bible~${BiblePlace.get(c).first}~${b.code}~$ch~$v" } ?: ("search~" + android.net.Uri.encode(q))
        /** Steps of Today's path done today, as js/today.js keeps them (hcc.path), here in the app's own prefs. */
        private fun prefs(c: Context) = c.getSharedPreferences("today", Context.MODE_PRIVATE)
        private fun day() = DateFormat.getDateInstance(DateFormat.SHORT).format(Date())
        fun done(c: Context): Set<String> = prefs(c).let { if (it.getString("d", "") == day()) it.getStringSet("done", emptySet())!! else emptySet() }
        fun tick(c: Context, k: String) = prefs(c).edit().putString("d", day()).putStringSet("done", done(c) + k).apply()

        fun greeting(hour: Int) = when (hour) { in 4..11 -> "Good morning"; in 12..17 -> "Good afternoon"; else -> "Good evening" }
    }
}

/** A new version found on start (the APK from GitHub): offer it once; Settings → Updates has the rest. */
@androidx.compose.runtime.Composable
private fun UpdateOffer() {
    val o = Updater.state.value.let { try { org.json.JSONObject(it) } catch (_: Exception) { null } } ?: return
    if (o.optString("state") != "available" || !o.optBoolean("auto")) return
    val a = androidx.compose.ui.platform.LocalContext.current as android.app.Activity
    androidx.compose.material3.AlertDialog(onDismissRequest = { Updater.later() },
        title = { androidx.compose.material3.Text(tr("A new version is ready: ") + o.optString("name")) },
        text = { androidx.compose.material3.Text(o.optString("notes")) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { Updater.start(a); Updater.state.value = Updater.state.value.replace("\"auto\":true", "\"auto\":false") }) { androidx.compose.material3.Text(tr("Install")) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { Updater.later() }) { androidx.compose.material3.Text(tr("Later")) } })
}

/** The reference tools drawn natively, by page address: Library's line about each, and the screen (close, open). Any other address opens in the page. */
/** Tools that belong to You, not the Library shelf. */
internal val YOU_TOOLS = setOf("ref-notebook", "ref-plans", "ref-journal", "ref-memory", "studies", "ref-settings")
/** Tools that belong to Pray, not the Library shelf. */
internal val PRAY_TOOLS = setOf("ref-counter", "ref-examen", "ref-rule", "ref-office")

internal val TOOLS: Map<String, Pair<String, @Composable (() -> Unit, (String) -> Unit) -> Unit>> = linkedMapOf(
    "ref-people" to ("Everyone in the edition: who they were, where they appear, and who they learned from and opposed." to { x, o -> PeopleScreen(x, o) }),
    "ref-timeline" to ("Every dated event from Volumes I–XV, by track." to { x, o -> TimelineScreen(x, o) }),
    "ref-glossary" to ("Every term the edition explains, with the episode that tells its story." to { x, o -> GlossaryScreen(x, o) }),
    "ref-plans" to ("Short guided paths through the series, one episode a day." to { x, o -> PlansScreen(x, o) }),
    "ref-calendar" to ("The saints and feasts of every tradition, day by day." to { x, o -> CalendarScreen(o, x) }),
    "ref-fasting" to ("The fasting and abstinence rules of every tradition, with their sources." to { x, o -> FastingScreen(x, o) }),
    "ref-tree" to ("How the churches branched, from the apostles to today." to { x, o -> TreeScreen(x, o) }),
    "ref-notebook" to ("Your highlights and notes." to { x, o -> NotebookScreen(x, o) }),
    "ref-settings" to ("Theme, accent, text size and your tradition." to { x, o -> SettingsScreen(x, o) }),
    "ref-counter" to ("The Rosary and a prayer rope." to { x, o -> BeadsScreen(x, o) }),
    "ref-rule" to ("Your own rule of prayer, prayed one item at a time." to { x, o -> RuleScreen(x, o) }),
    "ref-office" to ("Morning and Evening Prayer, Compline and the hours of the Roman, Byzantine, Armenian and Coptic churches, for any day." to { x, o -> OfficeScreen(x, o) }),
    "ref-examen" to ("Examination of conscience in three forms." to { x, o -> ExamenScreen(x, o) }),
    "studies" to ("Questions with the evidence for and against." to { x, o -> StudiesScreen(x, o) }),
    "ref-memory" to ("Learn verses and prayers by heart, and recall the history." to { x, o -> MemoryScreen(x, o) }),
    "ref-journal" to ("Intentions to pray for, and a dated journal." to { x, o -> JournalScreen(x, o) }),
    "ref-atlas" to ("Three maps of the early Church: sees, councils, monasteries and missions." to { x, o -> AtlasScreen(x, o) }),
    "ref-spread" to ("Two thousand years of the faith's spread on one map." to { x, o -> SpreadScreen(x, o) }),
    "ref-places" to ("Ninety cities, monasteries and sees: what happened there, who lived there, and its pictures." to { x, o -> PlacesScreen(x, o) }),
    "ref-councilmap" to ("Thirty councils through time: where they met, what they decided, who receives them." to { x, o -> CouncilMapScreen(x, o) }),
    "bible-maps" to ("Abraham, the Exodus, the tribes, the ministry of Jesus and the journeys of Paul." to { x, o -> BibleMapsScreen(x, o) }),
    "bible-arcs" to ("Every strong cross-reference between chapters, as arcs." to { x, o -> ArcsScreen(x, o) }),
    "ref-compare" to ("The great creeds word by word: what was added and what was left out." to { x, o -> CompareScreen(x, o) }),
    "ref-workspaces" to ("A passage and the pages you study with it, kept under one name and one tap apart." to { x, o -> WorkspacesScreen(x, o) }),
    "ref-tools" to ("Every page and tool in one list, with the ones you have not opened yet marked." to { x, o -> EverythingScreen(x, o) }),
    "bible-dcnt" to ("Where New Testament writers echo Wisdom, Sirach, Tobit and Maccabees, with the evidence from the Greek." to { x, o -> DcntScreen(x, o) }),
    "ref-zoom" to ("Every episode, council, person and anniversary on one line you pinch to zoom." to { x, o -> ZoomScreen(x, o) }),
    "search" to ("Every result for your words." to { x, o -> SearchAllScreen(x, o) }),
    "bible-chmap" to ("Every place named in the chapter you are reading, on a map." to { x, o -> ChapterMapScreen(x, o) }),
    "bible-search" to ("Every verse with your words, in the edition you are reading." to { x, o -> BibleSearchScreen(x, o) }),
    "bible-topics" to ("Verses gathered by subject: grace, prayer, forgiveness and hundreds more." to { x, o -> TopicsScreen(x, o) }),
    "bible-names" to ("Three thousand people and a thousand places, with families, stories and every mention." to { x, o -> NamesScreen(x, o) }),
    "bible-harmony" to ("The life of Jesus event by event, with the four Gospels side by side." to { x, o -> HarmonyScreen(x, o) }),
    "bible-parallels" to ("The same events or words told twice or more in the Bible, side by side." to { x, o -> ParallelsScreen(x, o) }),
    "bible-lexicon" to ("Every Greek and Hebrew word: its meaning, how it is translated and where it is used." to { x, o -> LexiconScreen(x, o) }),
    "bible-word" to ("A Greek or Hebrew word through the whole Bible." to { x, o -> WordStudyScreen(x, o) }),
    "bible-fathers" to ("The Church Fathers on a chapter or passage, oldest first." to { x, o -> FathersPassageScreen(x, o) }),
    "bible-words" to ("The chapter you are reading word by word, in its Hebrew or Greek." to { x, o -> WordsScreen(x, o) }),
    "bible-psalter" to ("The Psalms arranged for daily prayer, as the churches pray them." to { x, o -> PsalterScreen(x, o) }),
    "ref-readings" to ("The day’s readings for Catholics, Maronites, the Orthodox and Anglicans, with the coming Sundays." to { x, o -> ReadingsScreen(x, o) }),
    "ref-doctrines" to ("How three disputed doctrines developed: Scripture, Fathers, councils and confessions, each in its own words." to { x, o -> DoctrinesScreen(x, o) }),
    "ref-primer" to ("Greek, Hebrew, Latin and Syriac: the alphabets, the words that occur most often, and a first text to read." to { x, o -> PrimerScreen(x, o) }),
    "ref-hubs" to ("Each doctrine on one page: definitions, what the churches teach, key passages, councils and episodes." to { x, o -> HubsScreen(x, o) }),
    "ref-threads" to ("Follow a person or a place through every episode that names them." to { x, o -> ThreadsScreen(x, o) }),
    "ref-fathers" to ("Complete early Christian texts in public-domain translations, chapter by chapter." to { x, o -> FathersScreen(x, o) }),
    "ref-writers" to ("The Church Fathers by century, and what each wrote on the Bible." to { x, o -> WritersScreen(x, o) }),
    "ref-sidebyside" to ("Two people, two councils or two traditions, side by side." to { x, o -> SideBySideScreen(x, o) }),
    "ref-gallery" to ("Every picture in the edition: portraits, icons, manuscripts, buildings and art." to { x, _ -> GalleryScreen(x) }),
)

@Composable
private fun Tabs(start: Int, openPage: (String) -> Unit, incoming: androidx.compose.runtime.MutableState<String?>) {
    val c = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(start) }
    var episode by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var prayer by rememberSaveable { mutableStateOf<String?>(null) }
    // an address opens natively when its screen is native, and in the page otherwise
    var tool by rememberSaveable { mutableStateOf<String?>(null) }   // a native reference tool open over the tabs, by its page address
    var person by rememberSaveable { mutableStateOf<String?>(null) }
    var season by rememberSaveable { mutableStateOf<String?>(null) }
    val hubs = mapOf("home" to 0, "prayers" to 1, "bible" to 2, "library" to 3, "series" to 3, "explore" to 3, "you" to 4)
    var bibleRev by remember { mutableIntStateOf(0) }
    var wsRev by remember { mutableIntStateOf(0) }
    // "bible~ed~BOOK~ch~v": the native Bible at that chapter (an edition this build lacks falls back in BibleScreen)
    fun bibleAt(h: String): Boolean {
        val r = h.split('~'); if (r.size < 4 || r[3].toIntOrNull() == null) return false
        BiblePlace.put(c, r[1], r[2], r[3].toInt()); bibleRev++; tab = 2; episode = null; tool = null; season = null; return true
    }
    val open: (String) -> Unit = { h0 -> val h = if (h0.startsWith("sref~")) h0.split('~').let { StudyX.go(c, it[1], it.getOrNull(2)?.toIntOrNull() ?: 1, it.getOrNull(3)?.toIntOrNull() ?: 1) } else h0; Features.mark(c, h.substringBefore('~')); if (h == "widgets") c.startActivity(Intent(c, WidgetConfig::class.java)) else if (h in hubs) { tab = hubs.getValue(h); episode = null; tool = null; season = null } else if (h.startsWith("bible~") && bibleAt(h)) Unit else if (h == "search") searching = true else if (h.startsWith("prayer:")) { prayer = h.removePrefix("prayer:"); tab = 1; episode = null; tool = null; season = null } else if (h.substringBefore('~') in TOOLS) tool = h else if (People.get(c, h) != null) person = h else if (h.startsWith("page:")) openPage(h.removePrefix("page:")) else if (Series.season(c, h) != null) season = h else if (Series.episode(c, h) != null || Series.page(c, h.substringBefore('~')) != null) episode = h else openPage(h) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val tabs = listOf("Today" to "home", "Pray" to "prayers", "Bible" to "bible", "Explore" to "library", "You" to "you")
    var player by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(incoming.value) {
        incoming.value?.let { h -> incoming.value = null; episode = null; tool = null; season = null; tabs.indexOfFirst { it.second == h }.takeIf { it >= 0 }?.let { tab = it } ?: open(h) }
    }
    // reading with nothing else on screen (a tap on the page, as in Apple Books and Kindle): the bars come back on any move away
    androidx.compose.runtime.LaunchedEffect(tab, episode, tool, season, searching) { Focus.on.value = false }
    var chrome by remember { mutableIntStateOf(0) }   // the floating chrome's height in px: the page ends above it
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.LaunchedEffect(Focus.on.value) { (c as? android.app.Activity)?.window?.let { w -> androidx.core.view.WindowCompat.getInsetsController(w, view).run {
        systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (Focus.on.value) hide(androidx.core.view.WindowInsetsCompat.Type.systemBars()) else show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) } } }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val pad = androidx.compose.foundation.layout.PaddingValues(bottom = if (Focus.on.value) 0.dp else with(density) { chrome.toDp() })

        @OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
        androidx.compose.animation.SharedTransitionLayout(Modifier.padding(pad)) { CompositionLocalProvider(LocalShared provides this,
            LocalOpenKeys provides setOfNotNull(season?.let { "season-$it" }, episode?.let { "ep-" + it.substringBefore('~') })) {
            val search = { searching = true }
            // the tabs slide the way you move along the bar, with a short fade (Android shortens or drops it when animations are turned down)
            val kept = androidx.compose.runtime.saveable.rememberSaveableStateHolder()   // each tab keeps its scroll position when you come back to it
            androidx.compose.animation.AnimatedContent(tab, label = "tab", transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                val ease = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = .9f, stiffness = 500f)
                (androidx.compose.animation.slideInHorizontally(ease) { dir * it / 6 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, 60)))
                    .togetherWith(androidx.compose.animation.slideOutHorizontally(ease) { -dir * it / 6 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
            }) { t -> kept.SaveableStateProvider(t) { InVis(this) { Opens { when (t) {
                0 -> Today(open, search) { tab = 2 }
                1 -> key(prayer) { PrayScreen(open, prayer) }
                2 -> androidx.compose.runtime.key(bibleRev) { BibleScreen(open) }
                3 -> LibraryScreen({ episode = it }, open, search)
                else -> YouScreen(open)
            } } } } }
            if (searching) {
                BackHandler { searching = false }
                SearchScreen(
                    open = { h -> searching = false; open(h) },
                    openBible = { b, n -> BiblePlace.put(c, BiblePlace.get(c).first, b.code, n); searching = false; episode = null; tab = 2 },
                    openPrayer = { id -> prayer = id; searching = false; episode = null; tab = 1 },
                    close = { searching = false },
                )
            }
            Overlay(season, { season = null }, { "season-$it" }) { id -> SeasonScreen(id, { episode = it }, { season = null }) { h -> season = null; open(h) } }
            androidx.compose.runtime.LaunchedEffect(episode) { if (episode == null) Plans.note(c) }   // a day read: the plan's next day on the widgets
            Overlay(episode, { episode = null }, { "ep-" + it.substringBefore('~') }) { id -> EpisodeScreen(id, open) { episode = null } }
            Overlay(tool, { tool = null }) { t ->
                val go: (String) -> Unit = { h -> tool = null; open(h) }
                toolArg = t.substringAfter('~', ""); TOOLS[t.substringBefore('~')]?.second?.invoke({ tool = null }, go)
            }
            person?.let { PersonSheet(it, { k -> person = k }, { person = null }, open) }
        } }
        // the floating chrome (Figma: tab bar, mini-player): the workspace strip, what is read aloud, the glass pill and search
        androidx.compose.animation.AnimatedVisibility(!Focus.on.value && !player, Modifier.align(Alignment.BottomCenter),
            enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut()) {
            Column(Modifier.fillMaxWidth().onSizeChanged { chrome = it.height }.navigationBarsPadding().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceBar(wsRev, tool ?: episode ?: season ?: (if (tab == 2) Workspaces.bibleHere(c) else null), open) { wsRev++ }
                MiniPlayer { player = true }
                GlassTabBar(tabs.map { it.first }, tab, { i ->
                    if (tab != i) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
                    tab = i; episode = null; searching = false; prayer = null; tool = null; season = null
                })
            }
        }
        androidx.compose.animation.AnimatedVisibility(player, enter = androidx.compose.animation.slideInVertically { it / 2 } + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically { it / 2 } + androidx.compose.animation.fadeOut()) {
            PlayerScreen({ player = false }) { tab = 2; episode = null; tool = null; season = null; searching = false }
        }
    }
}

/** A screen over the tabs: it slides in, and the back gesture pulls it with the finger (shrinking a little, corners rounding) before it slides away. */
@Composable
private fun <T : Any> Overlay(v: T?, back: () -> Unit, owner: (T) -> String? = { null }, content: @Composable (T) -> Unit) {
    var last by remember { mutableStateOf(v) }
    if (v != null) last = v
    var pull by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }   // 0..1, how far the back gesture has gone
    var fromLeft by remember { mutableStateOf(true) }
    if (v != null) androidx.activity.compose.PredictiveBackHandler { events ->
        try { events.collect { e -> pull = e.progress; fromLeft = e.swipeEdge == androidx.activity.BackEventCompat.EDGE_LEFT }; back() }
        catch (_: kotlin.coroutines.cancellation.CancellationException) { }
        finally { pull = 0f }
    }
    val spring = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = .88f, stiffness = 420f)
    // a shared picture carries the motion, so the page itself only fades; otherwise it slides in
    val grows = last?.let(owner) != null
    androidx.compose.animation.AnimatedVisibility(v != null,
        enter = if (grows) androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220))
            else androidx.compose.animation.slideInHorizontally(spring) { it / 3 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)),
        exit = if (grows) androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200))
            else androidx.compose.animation.slideOutHorizontally(spring) { it / 3 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))) {
        val k by androidx.compose.animation.core.animateFloatAsState(pull, label = "pull")
        Box(Modifier.fillMaxSize().graphicsLayer {
            val s = 1f - .1f * k; scaleX = s; scaleY = s
            translationX = (if (fromLeft) 1 else -1) * k * size.width * .08f
            shape = androidx.compose.foundation.shape.RoundedCornerShape((28 * k).dp); clip = k > 0f
        }) { last?.let { key(it) { InVis(this@AnimatedVisibility, owner(it)) { Opens { content(it) } } } } }
    }
}

/** A card of the design system: the surface colour, a hairline border (border/subtle) and 28dp corners. */
@Composable
internal fun Card(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(Hcc.CARD_RADIUS.dp)
    Column(
        Modifier.fillMaxWidth().appear().clip(shape).background(MaterialTheme.colorScheme.surfaceContainer).border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .then(if (onClick != null) Modifier.tap(shape = shape, onClick = onClick) else Modifier).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/** A picture from the app's own library (assets/img), or null while it decodes or when the build left it out.
 *  Decoded off the main thread and kept in a memory cache, so lists scroll without stopping to decode each picture. */
@Composable
internal fun assetImage(path: String, sample: Int = 4): ImageBitmap? {
    val c = LocalContext.current
    val key = "$path@$sample"
    return androidx.compose.runtime.produceState(Pictures.cache.get(key), key) {
        if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try { c.assets.open(path).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap() } } catch (_: Exception) { null }
        }?.also { Pictures.cache.put(key, it) }
    }.value
}

internal object Pictures {
    /** Up to a sixth of the app's memory in decoded pictures (by bytes), least recently used out first. */
    val cache = object : android.util.LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 6).toInt()) {
        override fun sizeOf(key: String, v: ImageBitmap) = v.width * v.height * 4
    }
}

/** The search button in a tab's header. */
@Composable
internal fun SearchPill(onClick: () -> Unit) {
    Box(Modifier.tap(onClick = onClick).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(999.dp))
        .padding(horizontal = 16.dp, vertical = 8.dp)) { Text(tr("Search"), style = MaterialTheme.typography.bodyMedium) }
}

/** Focus reading: the tab bar and the phone's bars hidden while a page is read; a tap on the page shows or hides them. */
internal object Focus { val on = androidx.compose.runtime.mutableStateOf(false); fun toggle() { on.value = !on.value } }
