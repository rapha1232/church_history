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
