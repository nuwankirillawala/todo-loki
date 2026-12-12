package com.todoloki.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import com.todoloki.app.R
import com.todoloki.app.data.Quadrant
import com.todoloki.app.settings.AppTheme
import com.todoloki.app.settings.DarkMode
import com.todoloki.app.settings.Settings

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun varFont(res: Int, w: Int) = Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Inter = FontFamily(listOf(400, 500, 600, 700, 800).map { varFont(R.font.inter, it) })
val Cinzel = FontFamily(listOf(400, 600, 700).map { varFont(R.font.cinzel, it) })

/** How a quadrant marker is drawn: filled, outlined, half-filled or dashed. */
enum class MarkStyle { FILL, OUTLINE, HALF, DASHED }

@Immutable
data class Palette(
    val isLoki: Boolean,
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val title: Color,
    val titleFont: FontFamily,
    val colorQuadrants: Boolean,
) {
    fun quadColor(q: Quadrant): Color = when {
        isLoki -> when (q) {
            Quadrant.DO_FIRST -> Color(0xFFF08A5D)
            Quadrant.SCHEDULE -> Color(0xFF5CC98F)
            Quadrant.DELEGATE -> Color(0xFFD9B24C)
            Quadrant.ELIMINATE -> Color(0xFF8A9A8F)
        }
        colorQuadrants -> when (q) {
            Quadrant.DO_FIRST -> Color(0xFFEF4444)
            Quadrant.SCHEDULE -> Color(0xFF3B82F6)
            Quadrant.DELEGATE -> Color(0xFFF59E0B)
            Quadrant.ELIMINATE -> Color(0xFF9CA3AF)
        }
        else -> if (q == Quadrant.ELIMINATE) muted else text
    }

    fun markStyle(q: Quadrant): MarkStyle = if (isLoki || colorQuadrants) MarkStyle.FILL else when (q) {
        Quadrant.DO_FIRST -> MarkStyle.FILL
        Quadrant.SCHEDULE -> MarkStyle.OUTLINE
        Quadrant.DELEGATE -> MarkStyle.HALF
        Quadrant.ELIMINATE -> MarkStyle.DASHED
    }
}

val LocalPalette = staticCompositionLocalOf { buildPalette(Settings(), false) }

val accentChoices = listOf(
    "Black" to 0xFF0A0A0A, "Graphite" to 0xFF525252, "Blue" to 0xFF2563EB, "Indigo" to 0xFF4F46E5,
    "Violet" to 0xFF7C3AED, "Pink" to 0xFFDB2777, "Red" to 0xFFDC2626, "Orange" to 0xFFEA580C,
    "Amber" to 0xFFD97706, "Green" to 0xFF16A34A, "Teal" to 0xFF0D9488, "Sky" to 0xFF0284C7,
)

fun buildPalette(s: Settings, systemDark: Boolean): Palette {
    if (s.theme == AppTheme.LOKI) {
        val gold = Color(0xFFD9B24C)
        return Palette(
            isLoki = true, isDark = true,
            bg = Color(0xFF0B1510), surface = Color(0xFF13201A), raised = Color(0xFF1A2B22), line = Color(0xFF263D31),
            text = Color(0xFFF1EBD8), muted = Color(0xFF9FB0A3), faint = Color(0xFF6F8676),
            accent = gold, onAccent = Color(0xFF0B1510), accentSoft = Color(0xFF2C2F1B),
            danger = Color(0xFFF5A47A), dangerSoft = Color(0xFF24160F),
            title = Color(0xFFF3E3A8), titleFont = Cinzel, colorQuadrants = true,
        )
    }
    val dark = when (s.darkMode) { DarkMode.LIGHT -> false; DarkMode.DARK -> true; DarkMode.SYSTEM -> systemDark }
    var accent = Color(s.accent)
    if (dark && s.accent == 0xFF0A0A0A) accent = Color(0xFFF5F5F5)
    val onAccent = if (accent.luminance() > 0.4f) Color(0xFF0A0A0A) else Color.White
    return if (dark) Palette(
        isLoki = false, isDark = true,
        bg = Color(0xFF0A0A0A), surface = Color(0xFF171717), raised = Color(0xFF1F1F1F), line = Color(0xFF262626),
        text = Color(0xFFF5F5F5), muted = Color(0xFFA3A3A3), faint = Color(0xFF6B6B6B),
        accent = accent, onAccent = onAccent, accentSoft = accent.copy(alpha = 0.2f),
        danger = Color(0xFFF87171), dangerSoft = Color(0x33F87171),
        title = Color(0xFFF5F5F5), titleFont = Inter, colorQuadrants = s.colorQuadrants,
    ) else Palette(
        isLoki = false, isDark = false,
        bg = Color.White, surface = Color(0xFFF4F4F4), raised = Color.White, line = Color(0xFFE8E8E8),
        text = Color(0xFF0A0A0A), muted = Color(0xFF6B6B6B), faint = Color(0xFFA3A3A3),
        accent = accent, onAccent = onAccent, accentSoft = accent.copy(alpha = 0.1f),
        danger = Color(0xFFDC2626), dangerSoft = Color(0x1ADC2626),
        title = Color(0xFF0A0A0A), titleFont = Inter, colorQuadrants = s.colorQuadrants,
    )
}

@Composable
fun AppTheme(settings: Settings, content: @Composable () -> Unit) {
    val p = buildPalette(settings, isSystemInDarkTheme())
    val scheme = if (p.isDark) darkColorScheme(
        primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.text,
        surface = p.bg, onSurface = p.text, surfaceVariant = p.surface, onSurfaceVariant = p.muted,
        surfaceContainerHigh = p.raised, surfaceContainer = p.surface, surfaceContainerHighest = p.raised,
        outline = p.line, outlineVariant = p.line, secondaryContainer = p.accentSoft, onSecondaryContainer = p.text,
        primaryContainer = p.accentSoft, onPrimaryContainer = p.text, error = p.danger,
    ) else lightColorScheme(
        primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.text,
        surface = p.bg, onSurface = p.text, surfaceVariant = p.surface, onSurfaceVariant = p.muted,
        surfaceContainerHigh = p.raised, surfaceContainer = p.surface, surfaceContainerHighest = p.surface,
        outline = p.line, outlineVariant = p.line, secondaryContainer = p.accentSoft, onSecondaryContainer = p.text,
        primaryContainer = p.accentSoft, onPrimaryContainer = p.text, error = p.danger,
    )
    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalPalette provides p,
        LocalDensity provides Density(base.density, base.fontScale * settings.textScale),
    ) {
        MaterialTheme(colorScheme = scheme, typography = androidx.compose.material3.Typography().let { t ->
            t.copy(
                bodyLarge = t.bodyLarge.copy(fontFamily = Inter), bodyMedium = t.bodyMedium.copy(fontFamily = Inter),
                bodySmall = t.bodySmall.copy(fontFamily = Inter), titleLarge = t.titleLarge.copy(fontFamily = Inter),
                titleMedium = t.titleMedium.copy(fontFamily = Inter), labelLarge = t.labelLarge.copy(fontFamily = Inter),
                labelMedium = t.labelMedium.copy(fontFamily = Inter), headlineSmall = t.headlineSmall.copy(fontFamily = Inter),
            )
        }, content = content)
    }
}
