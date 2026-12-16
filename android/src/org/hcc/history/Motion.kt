package org.hcc.history

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** When the screen being drawn opened, and how many things have come in on it so far. */
internal class Opening(val at: Long) { var n = 0 }
internal val LocalOpening = compositionLocalOf { Opening(0L) }

/** A screen whose cards come in one after another as it opens (a short rise and fade, as in the best-made apps); once open, nothing animates as you scroll. */
@Composable
internal fun Opens(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalOpening provides remember { Opening(SystemClock.uptimeMillis()) }, content = content)

/** Rise and fade in, staggered by the order things are drawn, but only while the screen is opening (and not when animations are off). */
internal fun Modifier.appear(): Modifier = composed {
    val o = LocalOpening.current
    val k = remember { if (SystemClock.uptimeMillis() - o.at < 450 && Motion.on) o.n++ else -1 }
    if (k < 0) return@composed this
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(420, delayMillis = minOf(k, 7) * 45, easing = FastOutSlowInEasing)) }
    graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 18.dp.toPx() }
}

internal object Motion {
    /** Android's "remove animations" setting (animator duration scale 0) turns the entrance motion off. */
    @Volatile var on = true
    fun read(c: android.content.Context) { on = android.provider.Settings.Global.getFloat(c.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
}

/** Pictures that grow from where you tapped them into the page they open (shared element transitions). */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
internal val LocalShared = compositionLocalOf<androidx.compose.animation.SharedTransitionScope?> { null }
internal val LocalVis = compositionLocalOf<androidx.compose.animation.AnimatedVisibilityScope?> { null }

/** The pictures whose page is open now ("season-…", "ep-…"), and the page a screen is (its own picture's key). */
internal val LocalOpenKeys = compositionLocalOf<Set<String>> { emptySet() }
internal val LocalOwner = compositionLocalOf<String?> { null }

/** On the page that opened, the picture is the landing place; everywhere else it is where the page grew from, hidden while the page is open. */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
internal fun Modifier.shared(key: String): Modifier = composed {
    val s = LocalShared.current; val v = LocalVis.current
    if (s == null || !Motion.on) return@composed this
    val st = s.rememberSharedContentState(key)
    val bounds = androidx.compose.animation.BoundsTransform { _, _ -> androidx.compose.animation.core.spring(dampingRatio = .86f, stiffness = 380f) }
    with(s) {
        if (LocalOwner.current == key && v != null) this@composed.sharedElement(st, v, boundsTransform = bounds)
        else this@composed.sharedElementWithCallerManagedVisibility(st, key !in LocalOpenKeys.current, boundsTransform = bounds)
    }
}

@Composable
internal fun InVis(v: androidx.compose.animation.AnimatedVisibilityScope, owner: String? = null, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalVis provides v, LocalOwner provides owner, content = content)

/** The large title's small twin: a top bar that fades in once the page's own big title has scrolled away (as in iOS and Material large top bars).
 *  Lay it over the scrolling page, in the same Box. */
@Composable
internal fun TopTitle(title: String, shown: Boolean) {
    val a by androidx.compose.animation.core.animateFloatAsState(if (shown) 1f else 0f, tween(180), label = "toptitle")
    if (a == 0f) return
    val p = androidx.compose.material3.MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().graphicsLayer { alpha = a; translationY = (1f - a) * -12f }.background(p.background).statusBarsPadding()) {
        androidx.compose.material3.Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, maxLines = 1,
            modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally).padding(vertical = 14.dp, horizontal = 56.dp))
        androidx.compose.material3.HorizontalDivider(color = p.outlineVariant.copy(alpha = .5f))
    }
}

/** Grey lines shown while a page is read off the main thread (a skeleton), so it never opens on an empty sheet. */
@Composable
internal fun SkeletonLines(n: Int = 9) {
    val p = androidx.compose.material3.MaterialTheme.colorScheme
    // fades in only after a short wait, so a page that reads quickly never flashes it
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(.7f, tween(if (Motion.on) 500 else 0, delayMillis = 150)) }
    androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp).graphicsLayer { alpha = a.value }) {
        repeat(n) { i ->
            androidx.compose.foundation.layout.Box(Modifier.padding(vertical = 7.dp).fillMaxWidth(if (i % 4 == 3) .6f else 1f).height(14.dp)
                .background(p.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(7.dp)))
        }
    }
}
