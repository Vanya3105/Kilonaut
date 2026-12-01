package com.example.gymtracker

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// COLORS — "Chalk & Iron"
// The gym's own materials: slate-graphite iron, chalk-white type. Actions are chalk (dark) or
// slate ink (light) rather than a brand accent. Colour that isn't neutral means something: the
// competition plate colours below encode weight, and green/yellow/red encode how a set went.
// ============================================================================

@Immutable
data class GymPalette(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val bgControl: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val accentSoft: Color,
    val accentSecondary: Color,
    val accentSecondarySoft: Color,
    val successSurface: Color,
    val successText: Color,
    val warningSurface: Color,
    val warningText: Color,
    val dangerSurface: Color,
    val dangerText: Color,
    val shadow: Color
)

val DarkPalette = GymPalette(
    isDark = true,
    bgPrimary = Color(0xFF1A2029),
    bgCard = Color(0xFF232A35),
    bgElevated = Color(0xFF2A3240),
    bgControl = Color(0xFF313A49),
    textPrimary = Color(0xFFEDEBE6),
    textSecondary = Color(0xFFAAB1BC),
    textTertiary = Color(0xFF8A93A1),
    borderSubtle = Color(0xFF2E3644),
    borderStrong = Color(0xFF475266),
    accentPrimary = Color(0xFFEDEBE6),
    onAccentPrimary = Color(0xFF1A2029),
    accentSoft = Color(0xFF353F4F),
    accentSecondary = Color(0xFF7FA6F0),
    accentSecondarySoft = Color(0xFF26344C),
    successSurface = Color(0xFF1F3329),
    successText = Color(0xFF5CC184),
    warningSurface = Color(0xFF3A3322),
    warningText = Color(0xFFF2C14E),
    dangerSurface = Color(0xFF3D2329),
    dangerText = Color(0xFFF26B7C),
    shadow = Color(0xFF0B0F14)
)

val LightPalette = GymPalette(
    isDark = false,
    bgPrimary = Color(0xFFE7EAEE),
    bgCard = Color(0xFFFFFFFF),
    bgElevated = Color(0xFFFFFFFF),
    bgControl = Color(0xFFDCE1E7),
    textPrimary = Color(0xFF1A2029),
    textSecondary = Color(0xFF4C5666),
    textTertiary = Color(0xFF687283),
    borderSubtle = Color(0xFFD5DBE2),
    borderStrong = Color(0xFFB4BDC9),
    accentPrimary = Color(0xFF1F2733),
    onAccentPrimary = Color(0xFFEDEBE6),
    accentSoft = Color(0xFFDCE3EC),
    accentSecondary = Color(0xFF2B59C3),
    accentSecondarySoft = Color(0xFFDFE7F7),
    successSurface = Color(0xFFDDEFE3),
    successText = Color(0xFF1C7342),
    warningSurface = Color(0xFFF6EBCB),
    warningText = Color(0xFF7D5800),
    dangerSurface = Color(0xFFF8DFE2),
    dangerText = Color(0xFFB21C31),
    shadow = Color(0xFF1A2029)
)

/**
 * Competition plate colours (25 red, 20 blue, 15 yellow, 10 green, 5 and under white/steel).
 * The same in both themes: they are the plates, not the theme. Pound plates take the colour of
 * the kilo plate nearest in size.
 */
object Plates {
    val red = Color(0xFFD7263D)
    val blue = Color(0xFF2B59C3)
    val yellow = Color(0xFFF2C14E)
    val green = Color(0xFF3A9D5D)
    val white = Color(0xFFEDEBE6)
    val steel = Color(0xFF9AA3AF)

    fun colorFor(plate: Float, unit: WeightUnit): Color {
        val kg = if (unit == WeightUnit.KG) plate else plate * 0.4536f
        return when {
            kg >= 22f -> red
            kg >= 17.5f -> blue
            kg >= 12.5f -> yellow
            kg >= 7.5f -> green
            kg >= 4f -> white
            kg >= 2.25f -> red
            kg >= 1.75f -> blue
            kg >= 1.4f -> yellow
            kg >= 0.9f -> green
            else -> steel
        }
    }
}

fun isSystemDark(context: Context): Boolean =
    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

/** Resolves "System / Light / Dark" to a palette. */
fun paletteFor(themeChoice: String, systemDark: Boolean): GymPalette = when (themeChoice) {
    THEME_LIGHT -> LightPalette
    THEME_DARK -> DarkPalette
    else -> if (systemDark) DarkPalette else LightPalette
}

fun paletteFor(context: Context, themeChoice: String): GymPalette = paletteFor(themeChoice, isSystemDark(context))

val LocalPalette = staticCompositionLocalOf { DarkPalette }

// ============================================================================
// TYPE — Barlow Condensed for headings and the numbers you lift (gym-signage voice, fits big
// weights on one line); Inter for reading. Both bundled, OFL (licenses/). Sentence case.
// ============================================================================

/**
 * Fixed weights of Inter rather than its variable font: laying out text with a variable font
 * (each weight computed from one file at run time) measured ~40% slower, and every screen lays
 * out dozens of texts on its first frame. The files are instances of the variable font at these
 * weights, trimmed to Latin, Cyrillic, Greek and the symbols the app uses.
 */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

/** Headings and big numbers: Inter's display cut, tighter and crisper when large. */
val InterDisplay = FontFamily(
    Font(R.font.inter_display_regular, FontWeight.Normal),
    Font(R.font.inter_display_semibold, FontWeight.SemiBold),
    Font(R.font.inter_display_bold, FontWeight.Bold),
    Font(R.font.inter_display_extrabold, FontWeight.ExtraBold)
)

/** Headings and big numbers. Scripts it lacks (Hebrew) fall back to the system font. */
val Condensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold)
)

object AppType {
    val display = TextStyle(fontFamily = Condensed, fontSize = 36.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp)
    /** A tab's own name at its top: smaller than [display], so the tab's content starts higher. */
    val screenTitle = TextStyle(fontFamily = Condensed, fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp)
    val title = TextStyle(fontFamily = Condensed, fontSize = 25.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp)
    // List titles (exercise names, rows) in the condensed face too: signage, not a web app.
    val headline = TextStyle(fontFamily = Condensed, fontSize = 20.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp)
    val body = TextStyle(fontFamily = Inter, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.1).sp)
    val bodyStrong = TextStyle(fontFamily = Inter, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp)
    val label = TextStyle(fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val caption = TextStyle(fontFamily = Inter, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val overline = TextStyle(fontFamily = Inter, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
    /** Button labels: condensed and a touch spaced, like lettering stamped on equipment. */
    val button = TextStyle(fontFamily = Condensed, fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp)
    val number = TextStyle(fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val bigNumber = TextStyle(fontFamily = Condensed, fontSize = 34.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
    /** The next set's weight on the loaded bar: the one loud number on the workout screen. */
    val heroNumber = TextStyle(fontFamily = Condensed, fontSize = 56.sp, lineHeight = 56.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
}

@Composable
fun GymTheme(palette: GymPalette, content: @Composable () -> Unit) {
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accentPrimary,
            onPrimary = palette.onAccentPrimary,
            background = palette.bgPrimary,
            onBackground = palette.textPrimary,
            surface = palette.bgCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgControl,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLow = palette.bgCard,
            surfaceContainer = palette.bgElevated,
            surfaceContainerHigh = palette.bgElevated,
            outline = palette.borderStrong,
            outlineVariant = palette.borderSubtle,
            error = palette.dangerText
        )
    } else {
        lightColorScheme(
            primary = palette.accentPrimary,
            onPrimary = palette.onAccentPrimary,
            background = palette.bgPrimary,
            onBackground = palette.textPrimary,
            surface = palette.bgCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgControl,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLow = palette.bgCard,
            surfaceContainer = palette.bgElevated,
            surfaceContainerHigh = palette.bgElevated,
            outline = palette.borderStrong,
            outlineVariant = palette.borderSubtle,
            error = palette.dangerText
        )
    }
    // Every Material slot in the app's two families, so text fields, menus and dialogs match the rest.
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Condensed),
        displayMedium = base.displayMedium.copy(fontFamily = Condensed),
        displaySmall = base.displaySmall.copy(fontFamily = Condensed),
        headlineLarge = base.headlineLarge.copy(fontFamily = Condensed),
        headlineMedium = base.headlineMedium.copy(fontFamily = Condensed),
        headlineSmall = AppType.title,
        titleLarge = AppType.title,
        titleMedium = AppType.headline,
        titleSmall = base.titleSmall.copy(fontFamily = Inter),
        bodyLarge = AppType.body,
        bodyMedium = AppType.body,
        bodySmall = base.bodySmall.copy(fontFamily = Inter),
        labelLarge = AppType.label,
        labelMedium = base.labelMedium.copy(fontFamily = Inter),
        labelSmall = base.labelSmall.copy(fontFamily = Inter)
    )
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = colorScheme, typography = typography, content = content)
    }
}

// ============================================================================
// SHAPES — machined, not soft. Containers are tags with one corner cut (the top end, so it
// mirrors in Hebrew); controls have all four corners chamfered like a stamped plate; chips are
// long hexagons, the shape of a hex dumbbell's head. Round is kept for things that are round in a
// gym: plates, rings, faces.
// ============================================================================

object IronShapes {
    val card = androidx.compose.foundation.shape.CutCornerShape(topEnd = 14.dp)
    val control = androidx.compose.foundation.shape.CutCornerShape(6.dp)
    val small = androidx.compose.foundation.shape.CutCornerShape(4.dp)
    val hex = androidx.compose.foundation.shape.CutCornerShape(percent = 30)
    val sheet = androidx.compose.foundation.shape.CutCornerShape(topStart = 20.dp, topEnd = 20.dp)
}
