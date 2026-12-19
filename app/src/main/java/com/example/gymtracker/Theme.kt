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
// COLORS — "Logbook"
// The app is a lifter's notebook. Light is ruled school paper in ink and blue ballpoint; dark is a
// black notebook written in white and blue gel pen. Rules are the notebook's blue lines. Each
// mark means one thing: pen = what you did, stamp red = a record or milestone, highlighter = the
// set you're on, tape = a workout's name, pencil grey = last time and side notes. Plate colours
// still encode weight.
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
    val shadow: Color,
    /** Ballpoint (light) or gel pen (dark): what you wrote, ticks, notes. */
    val pen: Color = Color(0xFF2443BF),
    /** Rubber-stamp red: records, dates, milestones. */
    val stamp: Color = Color(0xFFCC3329),
    /** Highlighter: the set you're on. Drawn see-through over text. */
    val highlighter: Color = Color(0xA6FFE450),
    /** Masking tape and the marker written on it. */
    val tape: Color = Color(0xFFE6DABA),
    val tapeInk: Color = Color(0xFF1E2128),
    /** The red margin line. */
    val margin: Color = Color(0xFFE7A0A0)
)

val DarkPalette = GymPalette(
    isDark = true,
    bgPrimary = Color(0xFF131417),
    bgCard = Color(0xFF1A1B1F),
    bgElevated = Color(0xFF212328),
    bgControl = Color(0xFF26282D),
    textPrimary = Color(0xFFECEAE4),
    textSecondary = Color(0xFFA7AAB1),
    textTertiary = Color(0xFF80848D),
    borderSubtle = Color(0xFF262A31),
    borderStrong = Color(0xFF3A404B),
    accentPrimary = Color(0xFFECEAE4),
    onAccentPrimary = Color(0xFF131417),
    accentSoft = Color(0xFF2A2C31),
    accentSecondary = Color(0xFF86B4FF),
    accentSecondarySoft = Color(0xFF1C2537),
    successSurface = Color(0xFF17291E),
    successText = Color(0xFF5DC58A),
    warningSurface = Color(0xFF2D2B14),
    warningText = Color(0xFFE6DE6A),
    dangerSurface = Color(0xFF35191A),
    dangerText = Color(0xFFFF6E61),
    shadow = Color(0xFF060708),
    pen = Color(0xFF86B4FF),
    stamp = Color(0xFFFF6A5C),
    highlighter = Color(0x4DF2E640),
    tape = Color(0xFFCDC1A2),
    tapeInk = Color(0xFF1A1A1A),
    margin = Color(0xFF5A2A2E)
)

val LightPalette = GymPalette(
    isDark = false,
    bgPrimary = Color(0xFFF7F7F3),
    bgCard = Color(0xFFFFFFFF),
    bgElevated = Color(0xFFFFFFFF),
    bgControl = Color(0xFFECEDE8),
    textPrimary = Color(0xFF1E2128),
    textSecondary = Color(0xFF535965),
    textTertiary = Color(0xFF7F858F),
    borderSubtle = Color(0xFFD5E2EF),
    borderStrong = Color(0xFFA6BED8),
    accentPrimary = Color(0xFF1E2128),
    onAccentPrimary = Color(0xFFF7F7F3),
    accentSoft = Color(0xFFE5E7EB),
    accentSecondary = Color(0xFF2443BF),
    accentSecondarySoft = Color(0xFFE2E7F8),
    successSurface = Color(0xFFDDEFE3),
    successText = Color(0xFF1C7342),
    warningSurface = Color(0xFFFFF1A6),
    warningText = Color(0xFF735600),
    dangerSurface = Color(0xFFFAE1DE),
    dangerText = Color(0xFFC0302A),
    shadow = Color(0xFF1E2128)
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
// TYPE — four hands, like a real notebook: IBM Plex Sans for reading (printed), Courier Prime for
// every number (typewriter: one width, so digits don't jump as they change), Kalam for what's
// written by hand (page titles, notes), Permanent Marker on masking tape (workout names). All
// bundled, OFL / Apache (licenses/). Hebrew writes by hand in Playpen Sans Hebrew.
// ============================================================================

/**
 * IBM Plex Sans, in its Hebrew build: the same Latin as Plex Sans plus a Hebrew drawn to match.
 * Its engineered shapes read like the printed lines of a log book. Fixed weights, not a variable
 * font (laying out a variable font measured ~40% slower).
 */
val Plex = FontFamily(
    Font(R.font.plex_sans_regular, FontWeight.Normal),
    Font(R.font.plex_sans_medium, FontWeight.Medium),
    Font(R.font.plex_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plex_sans_bold, FontWeight.Bold)
)

/** Typewriter digits for weights, reps, times. Hebrew letters in a number line fall back to the system face. */
val Typewriter = FontFamily(
    Font(R.font.courier_prime_regular, FontWeight.Normal),
    Font(R.font.courier_prime_bold, FontWeight.Bold)
)

/** Handwriting (Latin, subset): page titles and notes in the margin. */
private val Kalam = FontFamily(
    Font(R.font.kalam_regular, FontWeight.Normal),
    Font(R.font.kalam_bold, FontWeight.Bold)
)

/** Handwriting with a Hebrew drawn by the same idea, instanced to two static weights. */
private val PlaypenHebrew = FontFamily(
    Font(R.font.playpen_hebrew_regular, FontWeight.Normal),
    Font(R.font.playpen_hebrew_bold, FontWeight.Bold)
)

/** Marker on masking tape. Latin only. */
private val MarkerFace = FontFamily(Font(R.font.permanent_marker, FontWeight.Normal))

/**
 * Kalam and the marker have no Hebrew, and a system font in their place breaks the hand-written
 * look: in Hebrew, handwriting and tape use Playpen Sans Hebrew, a step smaller (its letters run
 * larger). The app restarts when the language changes, so reading it once is enough.
 */
private val hebrewHand by lazy { hebrewOn() }

/** The face for handwriting in the current language. */
val HandFamily: FontFamily get() = if (hebrewHand) PlaypenHebrew else Kalam

private fun hand(size: Float, line: Float, weight: FontWeight): TextStyle =
    if (hebrewHand) TextStyle(fontFamily = PlaypenHebrew, fontSize = (size * 0.86f).sp, lineHeight = line.sp, fontWeight = weight)
    else TextStyle(fontFamily = Kalam, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private fun typewriter(size: Float, line: Float, spacing: Float = 0f): TextStyle =
    TextStyle(fontFamily = Typewriter, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold, letterSpacing = spacing.sp)

/** Kept for older call sites: headings are Plex now, numbers [Typewriter]. */
val HeadingFamily: FontFamily get() = Plex

object AppType {
    /** A page's title, written by hand at the top of the page. */
    val display = hand(36f, 40f, FontWeight.Bold)
    /** A tab's own name at its top: smaller than [display], so the tab's content starts higher. */
    val screenTitle = hand(32f, 36f, FontWeight.Bold)
    val title = TextStyle(fontFamily = Plex, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp)
    /** List titles (exercise names, rows): printed, a little heavier than reading text. */
    val headline = TextStyle(fontFamily = Plex, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val body = TextStyle(fontFamily = Plex, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    val bodyStrong = TextStyle(fontFamily = Plex, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
    val label = TextStyle(fontFamily = Plex, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val caption = TextStyle(fontFamily = Plex, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val overline = TextStyle(fontFamily = Plex, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
    val button = TextStyle(fontFamily = Plex, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val number = typewriter(16f, 20f)
    val bigNumber = typewriter(32f, 34f, -1f)
    /** The next set's weight: the one loud number on the workout screen. */
    val heroNumber = typewriter(54f, 56f, -2.5f)
    /** A note in the margin, by hand in pen. */
    val hand = hand(17f, 22f, FontWeight.Normal)
    val handStrong = hand(19f, 24f, FontWeight.Bold)
    /** Marker on masking tape: a workout's name. */
    val marker: TextStyle
        get() = if (hebrewHand) TextStyle(fontFamily = PlaypenHebrew, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
        else TextStyle(fontFamily = MarkerFace, fontSize = 28.sp, lineHeight = 34.sp)
    /** Typed column heads and stamp lettering. */
    val typed = typewriter(11f, 14f, 1f)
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
        displayLarge = base.displayLarge.copy(fontFamily = HandFamily),
        displayMedium = base.displayMedium.copy(fontFamily = HandFamily),
        displaySmall = base.displaySmall.copy(fontFamily = HandFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = Plex),
        headlineMedium = base.headlineMedium.copy(fontFamily = Plex),
        headlineSmall = AppType.title,
        titleLarge = AppType.title,
        titleMedium = AppType.headline,
        titleSmall = base.titleSmall.copy(fontFamily = Plex),
        bodyLarge = AppType.body,
        bodyMedium = AppType.body,
        bodySmall = base.bodySmall.copy(fontFamily = Plex),
        labelLarge = AppType.label,
        labelMedium = base.labelMedium.copy(fontFamily = Plex),
        labelSmall = base.labelSmall.copy(fontFamily = Plex)
    )
    CompositionLocalProvider(LocalPalette provides palette) {
        // Dialogs, menus and fields cut by hand like the rest.
        val shapes = androidx.compose.material3.Shapes(
            extraSmall = InkShapes.small,
            small = InkShapes.small,
            medium = InkShapes.control,
            large = InkShapes.card,
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 20.dp, topEnd = 24.dp, bottomEnd = 20.dp, bottomStart = 22.dp)
        )
        MaterialTheme(colorScheme = colorScheme, typography = typography, shapes = shapes, content = content)
    }
}

// ============================================================================
// SHAPES — cut by hand, not machined: each corner a slightly different radius, the way a slip of
// paper or a strip of tape is never quite square. Buttons have one tight corner, like the end of a
// pen stroke. Round stays round (plates, rings, faces).
// ============================================================================

object InkShapes {
    val card = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 12.dp, topEnd = 16.dp, bottomEnd = 12.dp, bottomStart = 14.dp)
    val control = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 12.dp, topEnd = 10.dp, bottomEnd = 12.dp, bottomStart = 9.dp)
    val button = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 20.dp, topEnd = 18.dp, bottomEnd = 20.dp, bottomStart = 6.dp)
    val small = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 8.dp, topEnd = 7.dp, bottomEnd = 8.dp, bottomStart = 6.dp)
    val hex = androidx.compose.foundation.shape.RoundedCornerShape(percent = 50)
    val sheet = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 22.dp)
}
