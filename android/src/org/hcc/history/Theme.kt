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
    // Vigil, the 2027 redesign (Figma "Church History — Redesign 2027", Theme variables): ink ramp, gold accent, vermilion rubrics
    val VigilNight = Palette(Color(0xFF0D0B09), Color(0xFFEDE6D9), Color(0xFFB8AE9E), Color(0xFFD6AA5C), Color(0xFF0D0B09), Color(0xFFD6AA5C), Color(0xFF14120F))
    val VigilDay = Palette(Color(0xFFF6F1E7), Color(0xFF14120F), Color(0xFF4B443B), Color(0xFF8A6212), Color(0xFFFFFDF8), Color(0xFF8A6212), Color(0xFFFFFDF8))
    /** The rubric red (eyebrows, numerals, the current item), per theme. */
    val RUBRIC_NIGHT = Color(0xFFE36D4E); val RUBRIC_DAY = Color(0xFFB3361D)
    const val CARD_RADIUS = 28
}

/** Literata for reading and titles, Source Sans 3 for the interface (variable fonts in res/font; Android 7 shows their default weight). */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variable(id: Int, italic: Boolean = false) = listOf(400, 500, 600, 700).map { w ->
    androidx.compose.ui.text.font.Font(id, FontWeight(w), if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(w)))
}
internal val display = FontFamily(variable(R.font.literata) + variable(R.font.literata_italic, true))
internal val ui = FontFamily(variable(R.font.source_sans_3))

/**
 * The reader's look, as the page's Settings: theme (auto, light, sepia, night), accent colour (hcc.accent, shared with
 * the page) and text size. Kept in the "look" preferences; state, so every screen redraws when it changes.
 */
object Look {
    val ACCENTS = listOf("orange" to (0xFFB3361D to 0xFFEA7D5F), "blue" to (0xFF24448F to 0xFF9FB5EC), "green" to (0xFF2C6A59 to 0xFF7DC0AC),
        "gold" to (0xFF835E10 to 0xFFD8B068), "rose" to (0xFFA02F4E to 0xFFE79AAE), "purple" to (0xFF6C2F72 to 0xFFCFA3D4))
    val SIZES = listOf(.9f, 1f, 1.12f, 1.25f)
    var theme by mutableStateOf("auto")
    var look by mutableStateOf("vigil")   // vigil (the 2027 redesign), codex, lumen, stillness (hcc.look, shared with the page)
    var accent by mutableStateOf("orange")
    var scale by mutableFloatStateOf(1f)
    private var loaded = false
    private fun prefs(c: Context) = c.getSharedPreferences("look", Context.MODE_PRIVATE)
    fun load(c: Context) {
        if (loaded) return; loaded = true
        val p = prefs(c)
        theme = p.getString("theme", "auto")!!; look = Reader.str(c, "hcc.look").ifEmpty { "vigil" }; scale = p.getFloat("scale", 1f)
        // the redesign comes in once as everyone's look; a look chosen after that stays
        if (!p.getBoolean("vigil27", false)) { p.edit().putBoolean("vigil27", true).apply(); setLook(c, "vigil") }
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
        "codex" -> if (night) Hcc.Night else if (Look.theme == "sepia") Hcc.Sepia else Hcc.Day
        else -> if (night) Hcc.VigilNight else if (Look.theme == "sepia") Hcc.Sepia.copy(accent = Color(0xFF7D5711), panel = Color(0xFFFBF5E6)) else Hcc.VigilDay
    }
    val acc = Look.ACCENTS.firstOrNull { it.first == Look.accent }?.second
    val p = if (acc == null || Look.accent == "orange") base else base.copy(accent = Color(if (night) acc.second else acc.first), accentInk = if (night) Color(0xFF14110C) else Color.White)
    val colors0 = (if (night) darkColorScheme() else lightColorScheme()).copy(
        primary = p.accent, onPrimary = p.accentInk, background = p.paper, onBackground = p.ink,
        surface = p.paper, onSurface = p.ink, surfaceVariant = p.card, onSurfaceVariant = p.muted,
        surfaceContainer = p.card, surfaceContainerHigh = p.card2, secondary = p.gold, outline = p.muted,
        tertiary = if (night) Hcc.RUBRIC_NIGHT else Hcc.RUBRIC_DAY, outlineVariant = lerp(p.paper, p.ink, .14f),
        primaryContainer = if (night) Color(0xFF3A2A0A) else Color(0xFFEBD3A0), onPrimaryContainer = if (night) Color(0xFFEBD3A0) else Color(0xFF3A2A0A),
        surfaceContainerLowest = if (night) Color(0xFF070605) else Color(0xFFEDE6D9),
    )
    val colors = if (Look.look !in setOf("codex", "lumen", "stillness") && Look.theme != "sepia") colors0.copy(   // Vigil's exact steps: raised, borders, tertiary text
        surfaceContainerHigh = if (night) Color(0xFF1B1814) else Color(0xFFEDE6D9), outlineVariant = if (night) Color(0xFF302B25) else Color(0xFFDCD3C2),
        outline = if (night) Color(0xFF4B443B) else Color(0xFF8F8678), inverseSurface = if (night) Color(0xFFF6F1E7) else Color(0xFF14120F),
        inverseOnSurface = if (night) Color(0xFF14120F) else Color(0xFFF6F1E7)) else colors0
    (c as? android.app.Activity)?.window?.let { w -> androidx.compose.runtime.SideEffect {
        androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).run { isAppearanceLightStatusBars = !night; isAppearanceLightNavigationBars = !night }
    } }
    val k = Look.scale
    // the type scale of the Figma design system (Display, Title, Reading, UI): Literata to read, Source Sans 3 to use
    val type = Typography(
        displayLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 40.sp * k, lineHeight = 44.sp * k, letterSpacing = (-1).sp),          // Display/XL
        displayMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 32.sp * k, lineHeight = 38.sp * k, letterSpacing = (-.5).sp),        // Display/L
        displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 32.sp * k, lineHeight = 38.sp * k, letterSpacing = (-.5).sp),
        headlineLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 26.sp * k, lineHeight = 32.sp * k, letterSpacing = (-.3).sp),       // Title/L
        headlineMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 26.sp * k, lineHeight = 32.sp * k, letterSpacing = (-.3).sp),
        headlineSmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Medium, fontSize = 21.sp * k, lineHeight = 28.sp * k),                                  // Title/M
        titleLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Medium, fontSize = 21.sp * k, lineHeight = 28.sp * k),
        titleMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 17.sp * k, lineHeight = 23.sp * k),                                  // Title/S
        titleSmall = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 15.sp * k, lineHeight = 20.sp * k),                                        // UI/Label
        bodyLarge = TextStyle(fontFamily = display, fontSize = 19.sp * k, lineHeight = 32.sp * k),                                                                       // Reading/Body
        bodyMedium = TextStyle(fontFamily = ui, fontSize = 16.sp * k, lineHeight = 24.sp * k),                                                                           // UI/Body
        bodySmall = TextStyle(fontFamily = ui, fontSize = 14.sp * k, lineHeight = 20.sp * k),                                                                            // UI/Body S
        labelLarge = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 15.sp * k, lineHeight = 20.sp * k),                                        // UI/Label
        labelMedium = TextStyle(fontFamily = ui, fontWeight = FontWeight.Bold, fontSize = 12.sp * k, lineHeight = 16.sp * k, letterSpacing = 1.2.sp),                  // UI/Eyebrow
        labelSmall = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 11.sp * k, lineHeight = 14.sp * k, letterSpacing = .2.sp),                // UI/Tab
    )
    MaterialTheme(colorScheme = colors, typography = type) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides colors.onBackground, content = content)
    }
}
