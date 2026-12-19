package com.example.gymtracker

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/*
 * What badges unlock: accent colours. Only the accent changes (buttons, progress, the picked bar),
 * so every screen keeps working in each; greys, success green, PR gold and danger red stay as they are.
 */

enum class AccentColor(
    /** The badge that unlocks it; null: always yours. */
    val unlock: Badge?,
    val light: Color, val dark: Color,
    val softLight: Color, val softDark: Color,
    val onDark: Color
) {
    /** The theme's own ink (light) or gel-pen white (dark). Still named ORANGE: that name is what settings store. */
    ORANGE(null, Color(0xFF1E2128), Color(0xFFECEAE4), Color(0xFFE5E7EB), Color(0xFF2A2C31), Color(0xFF131417)),
    BLUE(Badge(BadgeFamily.WORKOUTS, 0), Color(0xFF2563EB), Color(0xFF5B9DFF), Color(0xFFE6EEFD), Color(0xFF15223A), Color(0xFF050E1F)),
    GREEN(Badge(BadgeFamily.STREAK, 0), Color(0xFF15803D), Color(0xFF3CCB82), Color(0xFFE2F3E8), Color(0xFF12261A), Color(0xFF03130A)),
    TEAL(Badge(BadgeFamily.BESTS, 1), Color(0xFF0E7C7B), Color(0xFF2EC4BE), Color(0xFFDDF2F1), Color(0xFF0F2928), Color(0xFF021311)),
    VIOLET(Badge(BadgeFamily.PERFECT_WEEKS, 1), Color(0xFF7C3AED), Color(0xFFA884FF), Color(0xFFEFE8FE), Color(0xFF211A35), Color(0xFF10071F)),
    RED(Badge(BadgeFamily.PLATES, 1), Color(0xFFDC2626), Color(0xFFFF5F5F), Color(0xFFFDE7E7), Color(0xFF2E1616), Color(0xFF1A0404)),
    PINK(Badge(BadgeFamily.WORKOUTS, 2), Color(0xFFDB2777), Color(0xFFFF6FAE), Color(0xFFFCE7F1), Color(0xFF2E1622), Color(0xFF1C0410)),
    GOLD(Badge(BadgeFamily.STREAK, 2), Color(0xFFA16207), Color(0xFFF2B43C), Color(0xFFFBF1DC), Color(0xFF2D2412), Color(0xFF1A1204));

    /** Earned with its badge; the developer has every colour. */
    fun isUnlocked(progress: List<BadgeProgress>, developer: Boolean = false): Boolean =
        developer || unlock == null || progress.firstOrNull { it.family == unlock.family }?.earnedAt?.getOrNull(unlock.tier) != null
}

fun GymPalette.withAccent(a: AccentColor): GymPalette =
    if (a == AccentColor.ORANGE) this
    else copy(
        accentPrimary = if (isDark) a.dark else a.light,
        accentSoft = if (isDark) a.softDark else a.softLight,
        onAccentPrimary = if (isDark) a.onDark else Color.White
    )

/** The accent you picked, kept on this phone (the badges behind it come back from your history anyway). */
object Rewards {
    private const val PREFS = "kilonaut_rewards"
    private const val KEY_ACCENT = "accent"
    private const val KEY_PINNED = "pinned_badges"

    var accent by mutableStateOf(AccentColor.ORANGE)
        private set
    /** Badges you chose to show on your page, at most [MAX_PINNED], as [Badge.id]. */
    var pinned by mutableStateOf<List<String>>(emptyList())
        private set
    private var loaded = false

    const val MAX_PINNED = 3

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        accent = p.getString(KEY_ACCENT, null)?.let { runCatching { AccentColor.valueOf(it) }.getOrNull() } ?: AccentColor.ORANGE
        pinned = p.getString(KEY_PINNED, null)?.split(',')?.filter { it.isNotBlank() }.orEmpty()
    }

    fun setAccent(context: Context, a: AccentColor) {
        accent = a
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ACCENT, a.name).apply()
    }

    /** Pins or unpins; pinning a fourth drops the oldest pin. */
    fun togglePin(context: Context, id: String) {
        pinned = if (id in pinned) pinned - id else (pinned + id).takeLast(MAX_PINNED)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_PINNED, pinned.joinToString(",")).apply()
    }
}

/** A badge id back to its badge, or null for one this version doesn't know. */
fun badgeOf(id: String): Badge? {
    val (f, t) = id.split(':').takeIf { it.size == 2 } ?: return null
    val family = runCatching { BadgeFamily.valueOf(f) }.getOrNull() ?: return null
    val tier = t.toIntOrNull()?.takeIf { it in family.tiers.indices } ?: return null
    return Badge(family, tier)
}
