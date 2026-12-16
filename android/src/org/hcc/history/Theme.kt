package org.hcc.history

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The design tokens of src/css/design.css and polish.css (DESIGN.md §3 and §11) as a Compose theme, so the native
 * screens look like the page: paper and ink, the rubric red, soft cards (ink 4.5% over paper) with 20dp corners.
 * Keep these in step with design.css when its colours change.
 */
object Hcc {
    data class Palette(val paper: Color, val ink: Color, val muted: Color, val accent: Color, val accentInk: Color, val gold: Color, val panel: Color? = null) {
        val card get() = panel ?: lerp(paper, ink, .045f)
        val card2 get() = lerp(paper, ink, .09f)
    }
    val Day = Palette(Color(0xFFF5F1E8), Color(0xFF1E1B16), Color(0xFF655D52), Color(0xFFB3361D), Color.White, Color(0xFF835E10))
    val Sepia = Palette(Color(0xFFF3EAD6), Color(0xFF33281D), Color(0xFF6A5A45), Color(0xFF9C3519), Color.White, Color(0xFF7D5711))
    val Night = Palette(Color(0xFF15130F), Color(0xFFEDE6D8), Color(0xFFA99F90), Color(0xFFEA7D5F), Color(0xFF1D0D07), Color(0xFFD8B068))
    // the looks (css/looks.css): Lumen clean and modern, white cards and a gold accent; Stillness quiet, one paper and an umber accent
    val LumenDay = Palette(Color(0xFFF5F4F0), Color(0xFF141414), Color(0xFF5F5B53), Color(0xFF7D5F18), Color.White, Color(0xFF7D5F18), Color.White)
    val LumenNight = Palette(Color(0xFF141312), Color(0xFFF2F0EA), Color(0xFFA8A49B), Color(0xFFD9B866), Color(0xFF1C1503), Color(0xFFD9B866), Color(0xFF1B1A19))
    val StillDay = Palette(Color(0xFFF6F3EE), Color(0xFF2A2723), Color(0xFF675F55), Color(0xFF7A5A3A), Color.White, Color(0xFF7A5A3A), Color(0xFFEFEBE4))
    val StillNight = Palette(Color(0xFF12110F), Color(0xFFE6E0D4), Color(0xFFA0988A), Color(0xFFC9A77C), Color(0xFF1A1309), Color(0xFFC9A77C), Color(0xFF1C1A17))
    const val CARD_RADIUS = 20
}

// ponytail: system serif and sans until the bundled Literata and Source Sans 3 (woff2, which Android can't load) are
// also shipped as .ttf; then FontFamily(Font(...)) here.
private val display = FontFamily.Serif
private val ui = FontFamily.SansSerif

/**
 * The reader's look, as the page's Settings: theme (auto, light, sepia, night), accent colour (hcc.accent, shared with
 * the page) and text size. Kept in the "look" preferences; state, so every screen redraws when it changes.
 */
object Look {
    val ACCENTS = listOf("orange" to (0xFFB3361D to 0xFFEA7D5F), "blue" to (0xFF24448F to 0xFF9FB5EC), "green" to (0xFF2C6A59 to 0xFF7DC0AC),
        "gold" to (0xFF835E10 to 0xFFD8B068), "rose" to (0xFFA02F4E to 0xFFE79AAE), "purple" to (0xFF6C2F72 to 0xFFCFA3D4))
    val SIZES = listOf(.9f, 1f, 1.12f, 1.25f)
    var theme by mutableStateOf("auto")
    var look by mutableStateOf("codex")   // codex, lumen, stillness (hcc.look, shared with the page)
    var accent by mutableStateOf("orange")
    var scale by mutableFloatStateOf(1f)
    private var loaded = false
    private fun prefs(c: Context) = c.getSharedPreferences("look", Context.MODE_PRIVATE)
    fun load(c: Context) {
        if (loaded) return; loaded = true
        val p = prefs(c)
        theme = p.getString("theme", "auto")!!; look = Reader.str(c, "hcc.look").ifEmpty { "codex" }; scale = p.getFloat("scale", 1f)
        accent = p.getString("accent", null) ?: Reader.str(c, "hcc.accent").ifEmpty { "orange" }
    }
    fun setLook(c: Context, l: String) { look = l; Reader.put(c, "hcc.look", org.json.JSONObject.quote(l)) }
    fun set(c: Context, theme: String = this.theme, accent: String = this.accent, scale: Float = this.scale) {
        if (accent != this.accent) Reader.put(c, "hcc.accent", org.json.JSONObject.quote(accent))
        this.theme = theme; this.accent = accent; this.scale = scale
        prefs(c).edit().putString("theme", theme).putString("accent", accent).putFloat("scale", scale).apply()
    }
}

@Composable
fun HccTheme(content: @Composable () -> Unit) {
    val c = LocalContext.current
    remember { Look.load(c) }
    val night = when (Look.theme) { "night" -> true; "light", "sepia" -> false; else -> isSystemInDarkTheme() }
    val base = when (Look.look) {
        "lumen" -> if (night) Hcc.LumenNight else if (Look.theme == "sepia") Hcc.Sepia.copy(accent = Color(0xFF7A5512), panel = Color(0xFFFBF5E6)) else Hcc.LumenDay
        "stillness" -> if (night) Hcc.StillNight else if (Look.theme == "sepia") Hcc.Sepia.copy(accent = Color(0xFF7A5A3A)) else Hcc.StillDay
        else -> if (night) Hcc.Night else if (Look.theme == "sepia") Hcc.Sepia else Hcc.Day
    }
    val acc = Look.ACCENTS.firstOrNull { it.first == Look.accent }?.second
    val p = if (acc == null || Look.accent == "orange") base else base.copy(accent = Color(if (night) acc.second else acc.first), accentInk = if (night) Color(0xFF14110C) else Color.White)
    val colors = (if (night) darkColorScheme() else lightColorScheme()).copy(
        primary = p.accent, onPrimary = p.accentInk, background = p.paper, onBackground = p.ink,
        surface = p.paper, onSurface = p.ink, surfaceVariant = p.card, onSurfaceVariant = p.muted,
        surfaceContainer = p.card, surfaceContainerHigh = p.card2, secondary = p.gold, outline = p.muted,
    )
    (c as? android.app.Activity)?.window?.let { w -> androidx.compose.runtime.SideEffect {
        androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).run { isAppearanceLightStatusBars = !night; isAppearanceLightNavigationBars = !night }
    } }
    val k = Look.scale
    val type = Typography(
        displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 32.sp * k, lineHeight = 38.sp * k),
        titleLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 19.sp * k, lineHeight = 25.sp * k),
        bodyLarge = TextStyle(fontFamily = display, fontSize = 18.sp * k, lineHeight = 28.sp * k),
        bodyMedium = TextStyle(fontFamily = ui, fontSize = 15.sp * k, lineHeight = 21.sp * k),
        labelMedium = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 12.sp * k, lineHeight = 16.sp * k, letterSpacing = .6.sp),
    )
    MaterialTheme(colorScheme = colors, typography = type) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides colors.onBackground, content = content)
    }
}
