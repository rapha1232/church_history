package org.hcc.history

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
    data class Palette(val paper: Color, val ink: Color, val muted: Color, val accent: Color, val accentInk: Color, val gold: Color) {
        val card get() = lerp(paper, ink, .045f)
        val card2 get() = lerp(paper, ink, .09f)
    }
    val Day = Palette(Color(0xFFF5F1E8), Color(0xFF1E1B16), Color(0xFF655D52), Color(0xFFB3361D), Color.White, Color(0xFF835E10))
    val Night = Palette(Color(0xFF15130F), Color(0xFFEDE6D8), Color(0xFFA99F90), Color(0xFFEA7D5F), Color(0xFF1D0D07), Color(0xFFD8B068))
    const val CARD_RADIUS = 20
}

// ponytail: system serif and sans until the bundled Literata and Source Sans 3 (woff2, which Android can't load) are
// also shipped as .ttf; then FontFamily(Font(...)) here.
private val display = FontFamily.Serif
private val ui = FontFamily.SansSerif

@Composable
fun HccTheme(content: @Composable () -> Unit) {
    // ponytail: follows the system's dark setting; the page's own Day / Night / Sepia choice moves over with the
    // reader's data (plan §3).
    val p = if (isSystemInDarkTheme()) Hcc.Night else Hcc.Day
    val colors = (if (p === Hcc.Night) darkColorScheme() else lightColorScheme()).copy(
        primary = p.accent, onPrimary = p.accentInk, background = p.paper, onBackground = p.ink,
        surface = p.paper, onSurface = p.ink, surfaceVariant = p.card, onSurfaceVariant = p.muted,
        surfaceContainer = p.card, surfaceContainerHigh = p.card2, secondary = p.gold, outline = p.muted,
    )
    val type = Typography(
        displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 38.sp),
        titleLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp),
        bodyLarge = TextStyle(fontFamily = display, fontSize = 18.sp, lineHeight = 28.sp),
        bodyMedium = TextStyle(fontFamily = ui, fontSize = 15.sp, lineHeight = 21.sp),
        labelMedium = TextStyle(fontFamily = ui, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = .6.sp),
    )
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
