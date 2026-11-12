package com.example.gymtracker

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Date
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * How badges look and where they live: a drawn medal per family and tier, a card on Profile, a page
 * with every family and its tiers, a sheet per badge (pin it to your page), and the colour picker.
 */

/** Light and dark shade of each tier's metal: bronze, silver, gold, platinum, diamond. */
private val METALS = listOf(
    Color(0xFFD99A6C) to Color(0xFF8C4F27),
    Color(0xFFDDE1E7) to Color(0xFF79818C),
    Color(0xFFF6CF62) to Color(0xFFB07F0C),
    Color(0xFFA9E1E6) to Color(0xFF3F8C95),
    Color(0xFFC9B8FF) to Color(0xFF6447D6)
)

internal fun tierName(tier: Int): String = when (tier) {
    0 -> tr("Bronze")
    1 -> tr("Silver")
    2 -> tr("Gold")
    3 -> tr("Platinum")
    else -> tr("Diamond")
}

private val BadgeFamily.icon: ImageVector get() = when (this) {
    BadgeFamily.STREAK -> Icons.Rounded.EventRepeat
    BadgeFamily.WORKOUTS -> Icons.Rounded.FitnessCenter
    BadgeFamily.BESTS -> Icons.Rounded.EmojiEvents
    BadgeFamily.PERFECT_WEEKS -> Icons.Rounded.TaskAlt
    BadgeFamily.TONNES -> Icons.Rounded.Scale
    BadgeFamily.PLATES -> Icons.Rounded.Album
    BadgeFamily.EARLY_BIRD -> Icons.Rounded.WbSunny
    BadgeFamily.NIGHT_OWL -> Icons.Rounded.Bedtime
}

internal fun BadgeFamily.title(): String = when (this) {
    BadgeFamily.STREAK -> tr("Weeks in a row")
    BadgeFamily.WORKOUTS -> tr("Workouts")
    BadgeFamily.BESTS -> tr("New bests")
    BadgeFamily.PERFECT_WEEKS -> tr("Perfect weeks")
    BadgeFamily.TONNES -> tr("Weight lifted")
    BadgeFamily.PLATES -> tr("Plates")
    BadgeFamily.EARLY_BIRD -> tr("Early bird")
    BadgeFamily.NIGHT_OWL -> tr("Night owl")
}

/** The weight a plate count stands for, in the unit shown. */
private fun plateWeight(plates: Int): String =
    if (Units.current == WeightUnit.LB) "${listOf(135, 225, 315, 405)[plates - 1]} lb" else "${listOf(60, 100, 140, 180)[plates - 1]} kg"

/** Tonnes as the unit reads: "500 t", or "1,102k lb" (a tonne is 2,204.6 lb). */
private fun tonnes(n: Int): String =
    if (Units.current == WeightUnit.LB) String.format(java.util.Locale.US, "%,dk lb", (n * 2204.62 / 1000).roundToInt()) else String.format(java.util.Locale.US, "%,d t", n)

/** "12 weeks in a row", "2 plates a side". */
internal fun Badge.label(): String {
    val n = target
    return when (family) {
        BadgeFamily.STREAK -> tr("{0} weeks in a row", n)
        BadgeFamily.WORKOUTS -> tr("{0} workouts", n)
        BadgeFamily.BESTS -> if (n == 1) tr("First new best") else tr("{0} new bests", n)
        BadgeFamily.PERFECT_WEEKS -> if (n == 1) tr("First perfect week") else tr("{0} perfect weeks", n)
        BadgeFamily.TONNES -> tr("{0} lifted", tonnes(n))
        BadgeFamily.PLATES -> if (n == 1) tr("1 plate a side") else tr("{0} plates a side", n)
        BadgeFamily.EARLY_BIRD -> tr("{0} early workouts", n)
        BadgeFamily.NIGHT_OWL -> tr("{0} late workouts", n)
    }
}

/** How to earn it, in a sentence. */
internal fun Badge.how(): String {
    val n = target
    return when (family) {
        BadgeFamily.STREAK -> tr("Train at least once a week, {0} weeks running.", n)
        BadgeFamily.WORKOUTS -> tr("Finish {0} workouts.", n)
        BadgeFamily.BESTS -> if (n == 1) tr("Beat your earlier best on any exercise.") else tr("Beat an earlier best {0} times. Each workout counts once per exercise.", n)
        BadgeFamily.PERFECT_WEEKS -> if (n == 1) tr("Do every workout of your plan in one week.") else tr("Do every workout of your plan in a week, {0} times.", n)
        BadgeFamily.TONNES -> tr("Lift {0} in total, counting work sets.", tonnes(n))
        BadgeFamily.PLATES -> tr("Lift {0} on a barbell for at least one rep.", plateWeight(n))
        BadgeFamily.EARLY_BIRD -> tr("Start {0} workouts before 8:00.", n)
        BadgeFamily.NIGHT_OWL -> tr("Start {0} workouts at 21:00 or later.", n)
    }
}

/** A medal: the tier's metal around the family's sign; grey and quiet while locked. */
@Composable
fun BadgeMedal(badge: Badge, earned: Boolean, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val P = LocalPalette.current
    val (light, dark) = METALS[badge.tier.coerceIn(0, METALS.lastIndex)]
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r = this.size.minDimension / 2f
            if (earned) {
                drawCircle(Brush.linearGradient(listOf(light, dark), start = Offset(0f, 0f), end = Offset(this.size.width, this.size.height)), r)
                drawCircle(if (P.isDark) Color(0xFF1C1C20) else Color.White, r * 0.76f)
                drawCircle(Brush.linearGradient(listOf(light.copy(alpha = 0.55f), dark.copy(alpha = 0.25f)), start = Offset(0f, 0f), end = Offset(this.size.width, this.size.height)), r * 0.76f)
            } else {
                drawCircle(P.borderStrong, r)
                drawCircle(P.bgControl, r * 0.82f)
            }
        }
        Icon(
            badge.family.icon, null,
            tint = if (earned) (if (P.isDark) light else dark) else P.textTertiary,
            modifier = Modifier.size(size * 0.42f)
        )
    }
}

private fun BadgeProgress.isEarned(tier: Int) = earnedAt.getOrNull(tier) != null

/** Profile's way in: how many you have, and your pinned (or newest) badges. */
@Composable
fun BadgesCard(progress: List<BadgeProgress>, onOpen: () -> Unit) {
    val P = LocalPalette.current
    val earned = remember(progress) { earnedBadges(progress) }
    val total = BadgeFamily.entries.sumOf { it.tiers.size }
    val shown = remember(earned, Rewards.pinned) {
        val pinned = Rewards.pinned.mapNotNull { id -> earned.firstOrNull { it.first.id == id }?.first }
        (pinned + earned.map { it.first }.filter { it !in pinned }).take(5)
    }
    AppCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Badges"), style = AppType.headline, color = P.textPrimary)
                Text(tr("{0} of {1} earned", earned.size, total), style = AppType.caption, color = P.textSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = P.textTertiary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        if (shown.isEmpty()) {
            // Nothing yet: the closest one, so there's something to go for.
            val next = progress.filter { it.nextTarget != null }.maxByOrNull { it.value.toFloat() / it.nextTarget!! }
            if (next != null) Row(verticalAlignment = Alignment.CenterVertically) {
                val b = Badge(next.family, next.tiersEarned)
                BadgeMedal(b, earned = false, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Next: {0}", b.label()), style = AppType.bodyStrong, color = P.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    AnimatedProgressBar(next.value.toFloat() / b.target, height = 5.dp)
                }
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            shown.forEach { BadgeMedal(it, earned = true, size = 48.dp) }
        }
    }
}

/** Every family, its tiers and how far you are; the colours they unlock at the top. */
@Composable
fun BadgesPage(progress: List<BadgeProgress>, onClose: () -> Unit) {
    val P = LocalPalette.current
    var open by remember { mutableStateOf<Badge?>(null) }
    FullPage(tr("Badges"), onClose = onClose) {
        BadgesPageContent(progress, Modifier.verticalScroll(rememberScrollState())) { open = it }
    }
    open?.let { b -> BadgeSheet(b, progress.first { it.family == b.family }) { open = null } }
}

@Composable
internal fun BadgesPageContent(progress: List<BadgeProgress>, modifier: Modifier = Modifier, onOpen: (Badge) -> Unit) {
    val P = LocalPalette.current
        Column(modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                tr("Earned from the workouts you log. Some unlock a colour for the app; pin up to three to show on your page."),
                style = AppType.body, color = P.textSecondary
            )
            AppCard(Modifier.fillMaxWidth()) {
                Text(tr("App colour"), style = AppType.headline, color = P.textPrimary)
                Spacer(Modifier.height(12.dp))
                AccentPicker(progress)
            }
            progress.forEach { p -> FamilyCard(p, onOpen) }
        }
}

@Composable
private fun FamilyCard(p: BadgeProgress, onOpen: (Badge) -> Unit) {
    val P = LocalPalette.current
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.family.title(), style = AppType.headline, color = P.textPrimary)
                val next = p.nextTarget
                Text(
                    if (next == null) tr("All earned") else tr("Next: {0}", Badge(p.family, p.tiersEarned).label()),
                    style = AppType.caption, color = P.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            p.nextTarget?.let { next ->
                Text("⁦${minOf(p.value, next)} / $next⁩", style = AppType.label.copy(fontFeatureSettings = "tnum"), color = P.textSecondary)
            }
        }
        p.nextTarget?.let { next ->
            Spacer(Modifier.height(8.dp))
            AnimatedProgressBar(p.value.toFloat() / next, height = 5.dp)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            p.family.tiers.indices.forEach { t ->
                val b = Badge(p.family, t)
                Column(
                    Modifier.clip(RoundedCornerShape(10.dp)).pressable(pressedScale = 0.92f) { onOpen(b) }.padding(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box {
                        BadgeMedal(b, p.isEarned(t), size = 48.dp)
                        if (b.id in Rewards.pinned && p.isEarned(t)) Box(
                            Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(P.accentPrimary),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.PushPin, null, tint = P.onAccentPrimary, modifier = Modifier.size(11.dp)) }
                    }
                    Text(
                        compact(b.target, p.family), style = AppType.caption.copy(fontFeatureSettings = "tnum"),
                        color = if (p.isEarned(t)) P.textPrimary else P.textTertiary
                    )
                }
            }
        }
    }
}

/** The number under a small medal. */
private fun compact(n: Int, f: BadgeFamily): String = when (f) {
    BadgeFamily.TONNES -> tonnes(n)
    BadgeFamily.PLATES -> plateWeight(n)
    else -> "$n"
}

@Composable
private fun BadgeSheet(b: Badge, p: BadgeProgress, onDismiss: () -> Unit) {
    val P = LocalPalette.current
    val context = LocalContext.current
    val earnedAt = p.earnedAt.getOrNull(b.tier)
    val unlocks = AccentColor.entries.firstOrNull { it.unlock == b }
    val scope = rememberCoroutineScope()
    fun togglePin() {
        Rewards.togglePin(context, b.id)
        if (Account.user != null) scope.launch { Friends.saveBadges(Rewards.pinned) }
    }
    AppBottomSheet(onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BadgeMedal(b, earnedAt != null, size = 96.dp)
            Spacer(Modifier.height(14.dp))
            Text(b.label(), style = AppType.title, color = P.textPrimary, textAlign = TextAlign.Center)
            Text("${p.family.title()} · ${tierName(b.tier)}", style = AppType.caption, color = P.textSecondary)
            Spacer(Modifier.height(12.dp))
            Text(b.how(), style = AppType.body, color = P.textSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            if (earnedAt != null) {
                Pill(tr("Earned {0}", DateUtils.formatShortDayYear(Date(earnedAt))), icon = Icons.Rounded.Check, color = P.successText, container = P.successSurface)
            } else {
                Text("⁦${minOf(p.value, b.target)} / ${b.target}⁩", style = AppType.label.copy(fontFeatureSettings = "tnum"), color = P.textSecondary)
                Spacer(Modifier.height(6.dp))
                AnimatedProgressBar(p.value.toFloat() / b.target, Modifier.width(180.dp), height = 5.dp)
            }
            if (unlocks != null) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(if (P.isDark) unlocks.dark else unlocks.light))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Unlocks the {0} colour", unlocks.label().lowercase()), style = AppType.label, color = P.textPrimary)
                }
            }
            if (earnedAt != null) {
                Spacer(Modifier.height(20.dp))
                val pinned = b.id in Rewards.pinned
                if (pinned) SecondaryButton(tr("Shown on your page"), { togglePin() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PushPin)
                else PrimaryButton(tr("Show on my page"), { togglePin() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PushPin)
                Text(
                    tr("Up to three badges show on your page for friends."),
                    style = AppType.caption, color = P.textTertiary, modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center
                )
            }
        }
    }
}

internal fun AccentColor.label(): String = when (this) {
    AccentColor.ORANGE -> tr("Orange")
    AccentColor.BLUE -> tr("Blue")
    AccentColor.GREEN -> tr("Green")
    AccentColor.TEAL -> tr("Teal")
    AccentColor.VIOLET -> tr("Violet")
    AccentColor.RED -> tr("Red")
    AccentColor.PINK -> tr("Pink")
    AccentColor.GOLD -> tr("Gold")
}

/** The colours, locked ones with a padlock; tapping one says what it is and what unlocks it. */
@Composable
fun AccentPicker(progress: List<BadgeProgress>) {
    val P = LocalPalette.current
    val context = LocalContext.current
    var tapped by remember { mutableStateOf(Rewards.accent) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentColor.entries.forEach { a ->
            val unlocked = a.isUnlocked(progress)
            val chosen = a == Rewards.accent
            val ring by animateColorAsState(if (chosen) P.textPrimary else Color.Transparent, label = "accent_ring")
            Box(
                Modifier.size(44.dp).clip(CircleShape).border(2.dp, ring, CircleShape).padding(4.dp).clip(CircleShape)
                    .background(if (P.isDark) a.dark else a.light)
                    .pressable(pressedScale = 0.9f) {
                        tapped = a
                        if (unlocked) Rewards.setAccent(context, a)
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!unlocked) Box(Modifier.matchParentSize().background(P.bgCard.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lock, tr("Locked"), tint = P.textPrimary, modifier = Modifier.size(16.dp))
                } else if (chosen) Icon(Icons.Rounded.Check, null, tint = if (P.isDark) a.onDark else Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    val t = tapped
    Text(
        when {
            t.isUnlocked(progress) -> t.label()
            else -> tr("{0}: earn “{1}” to unlock", t.label(), t.unlock!!.label())
        },
        style = AppType.caption, color = if (t.isUnlocked(progress)) P.textSecondary else P.textTertiary
    )
}

/** Your pinned badges, for your page (and friends' pages once they share theirs). */
@Composable
fun PinnedBadges(ids: List<String>, modifier: Modifier = Modifier) {
    val badges = ids.mapNotNull { badgeOf(it) }.take(Rewards.MAX_PINNED)
    if (badges.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        badges.forEach { BadgeMedal(it, earned = true, size = 36.dp) }
    }
}

/** For screens that only have history: everything computed once per change. */
@Composable
fun rememberAchievements(history: List<CompletedWorkout>, weeklyGoal: Int): List<BadgeProgress> {
    val unit = Units.current
    return remember(history, weeklyGoal, unit) { computeAchievements(history, weeklyGoal, unit) }
}

