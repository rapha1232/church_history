package org.hcc.history

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

/** One slide (js/present.js): an eyebrow, a heading, the text, a foot line, or a numbered list. */
data class Slide(val k: String, val h: String, val body: String = "", val foot: String = "", val list: List<String> = emptyList())

/** Class mode (js/present.js): full screen, big type, a slide at a time; swipe or tap a side to move. */
@Composable
fun Present(title: String, slides: List<Slide>, close: () -> Unit) {
    if (slides.isEmpty()) { close(); return }
    val pager = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF14120F))) {
            HorizontalPager(pager, Modifier.weight(1f).pointerInput(Unit) {
                detectTapGestures { o -> scope.launch { pager.animateScrollToPage((pager.currentPage + if (o.x < size.width / 3) -1 else 1).coerceIn(0, slides.size - 1)) } }
            }) { i -> val s = slides[i]
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding().padding(horizontal = 32.dp, vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)) {
                    if (s.k.isNotEmpty()) Text(s.k.uppercase(), style = MaterialTheme.typography.labelLarge, color = Color(0xFFC9A961))
                    if (s.h.isNotEmpty()) Text(s.h, fontFamily = FontFamily.Serif, fontSize = 34.sp, lineHeight = 40.sp, color = Color.White)
                    s.body.split(Regex("\\n\\s*\\n")).filter(String::isNotBlank).forEach { Text(it.trim(), fontFamily = FontFamily.Serif, fontSize = 22.sp, lineHeight = 32.sp, color = Color(0xFFEDE6D8)) }
                    s.list.forEachIndexed { n, q -> Text("${n + 1}. $q", fontFamily = FontFamily.Serif, fontSize = 22.sp, lineHeight = 32.sp, color = Color(0xFFEDE6D8)) }
                    if (s.foot.isNotEmpty()) Text(s.foot, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFA89F8E))
                }
            }
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = Color(0xFFA89F8E), maxLines = 1, modifier = Modifier.weight(1f))
                Text("${pager.currentPage + 1} / ${slides.size}", style = MaterialTheme.typography.labelLarge, color = Color(0xFFA89F8E), modifier = Modifier.padding(horizontal = 12.dp))
                Text("✕ " + tr("End"), style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.tap(onClick = close).padding(8.dp))
            }
        }
    }
}

/** A picture full screen (js/media.js lightbox): pinch to zoom, drag to pan, double-tap to reset or zoom in, tap the ✕ to close. */
@Composable
fun Lightbox(img: String, caption: String = "", close: () -> Unit) {
    var zoom by remember { mutableFloatStateOf(1f) }; var pan by remember { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { z, o, _ -> zoom = (zoom * z).coerceIn(1f, 6f); pan = if (zoom == 1f) Offset.Zero else pan + o }
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            assetImage("img/$img.webp", 1)?.let { Image(it, contentDescription = caption.ifEmpty { null }, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onDoubleTap = { if (zoom > 1f) { zoom = 1f; pan = Offset.Zero } else zoom = 2.5f }) }
                    .transformable(state).graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y }) }
            Text("✕", fontSize = 22.sp, color = Color.White, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp).tap(onClick = close).padding(12.dp))
            if (caption.isNotEmpty()) Text(caption, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFEDE6D8), modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(20.dp))
        }
    }
}
