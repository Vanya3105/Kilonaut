package com.example.gymtracker

import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/*
 * The top of Profile, like a player card: a banner in your colour, your photo ringed in the metal
 * of your best badge (foil for the developer), your name, a showcase of the badges you pinned, and
 * your totals. Tapping your name opens your page (or the account); the showcase opens Badges.
 */

private val FOIL = listOf(Color(0xFF5EF2FF), Color(0xFF8B7CFF), Color(0xFFFF6FD8), Color(0xFFFF9F45), Color(0xFFFFF27A), Color(0xFF5EF2FF))

@Composable
fun ProfileHero(
    history: List<CompletedWorkout>,
    weeklyGoal: Int,
    progress: List<BadgeProgress>,
    onOpenAccount: () -> Unit,
    onOpenBadges: () -> Unit,
    onEditProfile: (() -> Unit)? = null,
    developer: Boolean = Friends.isDeveloper
) {
    val P = LocalPalette.current
    val user = Account.user
    val sync = CloudSync.status
    val context = androidx.compose.ui.platform.LocalContext.current
    // Your profile (username, the developer badge) once signed in, whichever tab you opened first.
    LaunchedEffect(user?.uid) { if (user != null) runCatching { Friends.loadMe(context) } }
    val earned = remember(progress) { earnedBadges(progress) }
    val best = earned.maxByOrNull { it.first.tier }?.first
    val c = remember(history) { computeConsistency(history, weeks = 1) }
    val thisWeek = remember(history) {
        val start = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
            if (timeInMillis > System.currentTimeMillis()) add(java.util.Calendar.WEEK_OF_YEAR, -1)
        }.timeInMillis
        history.count { it.id >= start }
    }
    // The badges you pinned that you still hold; until you pin any, your three best (highest tier, then newest).
    val showcase = remember(earned, Rewards.pinned) {
        val pinned = Rewards.pinned.mapNotNull { id -> earned.firstOrNull { it.first.id == id }?.first }
        pinned.ifEmpty { earned.sortedWith(compareByDescending<Pair<Badge, Long>> { it.first.tier }.thenByDescending { it.second }).map { it.first } }
            .take(Rewards.MAX_PINNED)
    }

    // On the page, not a card with a banner: your photo beside your name, like an ID badge.
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                AvatarRing(developer, best?.tier, Modifier.matchParentSize().padding(2.dp))
                EditablePhoto { Avatar(user, 70.dp) }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Column(Modifier.fillMaxWidth().clip(InkShapes.control).pressable(pressedScale = 0.98f, onClick = onOpenAccount).padding(vertical = 2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            user?.let { Friends.myName?.takeIf { n -> n.isNotBlank() } ?: it.name ?: it.email ?: tr("Signed in") } ?: tr("You"),
                            style = AppType.title, color = P.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                        )
                        if (developer) { Spacer(Modifier.width(8.dp)); DeveloperTag() }
                        // Your name leads somewhere: your page, or the account before you have one.
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = P.textTertiary, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        when {
                            user == null -> tr("Sign in to save your training and add friends")
                            sync.running -> tr("Syncing…")
                            sync.error != null -> tr("Not synced")
                            Friends.myHandle != null -> "@${Friends.myHandle}"
                            sync.waiting -> tr("Syncs after your workout")
                            sync.lastSyncAt > 0L -> syncedText(sync.lastSyncAt)
                            else -> user.email ?: ""
                        },
                        style = AppType.caption,
                        color = when {
                            user == null -> P.accentPrimary
                            sync.error != null && !sync.running -> P.dangerText
                            else -> P.textSecondary
                        }
                    )
                }
                if (onEditProfile != null) {
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(tr("Edit profile"), onClick = onEditProfile, height = 40.dp)
                }
            }
        }
        Column(Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(16.dp))
            // The showcase: the developer's medal first, then the pinned ones; empty slots invite a pin.
            Row(
                Modifier.fillMaxWidth()
                    .drawBehind {
                        drawRect(P.borderStrong, size = androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx()))
                        drawRect(P.borderSubtle, topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - 1.dp.toPx()), size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
                    }
                    .pressable(pressedScale = 0.99f, onClick = onOpenBadges).padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                if (developer) ShowcaseSlot(tr("Developer")) { DeveloperMedal(58.dp) }
                showcase.forEach { b -> ShowcaseSlot(b.label()) { BadgeMedal(b, earned = true, size = 58.dp) } }
                repeat(Rewards.MAX_PINNED - showcase.size) {
                    ShowcaseSlot(if (earned.isEmpty()) tr("Earn badges") else tr("Pin a badge")) { EmptySlot() }
                }
            }
            Spacer(Modifier.height(14.dp))
            // The front page of the log book: each count filled in on its own line.
            Column(Modifier.fillMaxWidth()) {
                LeaderRow(tr("Workouts logged"), value = "${c.total}")
                LeaderRow(tr("This week"), value = tr("{0} of {1}", thisWeek, weeklyGoal))
                LeaderRow(tr("Weeks in a row"), value = "${c.weekStreak}")
                LeaderRow(tr("Badges"), value = "${earned.size + if (developer) 1 else 0} →", valueColor = P.pen, onClick = onOpenBadges)
            }
        }
    }
}

@Composable
private fun RowScope.HeroStat(value: String, label: String, onClick: (() -> Unit)? = null) {
    val P = LocalPalette.current
    Column(
        Modifier.weight(1f).clip(InkShapes.small).then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier).padding(vertical = 4.dp)
    ) {
        Text(value, style = AppType.bigNumber.copy(fontSize = 28.sp, lineHeight = 30.sp), color = P.textPrimary, maxLines = 1)
        Text(label, style = AppType.caption, color = P.textSecondary, maxLines = 1)
    }
}

/** The banner: your accent, deep, with two soft rings; for the developer, obsidian with a foil sheen. */
@Composable
private fun Banner(developer: Boolean, modifier: Modifier) {
    val P = LocalPalette.current
    val a = P.accentPrimary
    if (developer) {
        val t = rememberInfiniteTransition(label = "banner")
        val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse), label = "banner_x")
        Canvas(modifier) {
            drawRect(Brush.linearGradient(listOf(Color(0xFF1B1A24), Color(0xFF07070A)), start = Offset.Zero, end = Offset(size.width, size.height)))
            drawRect(
                Brush.linearGradient(
                    FOIL.dropLast(2).map { it.copy(alpha = 0.32f) },
                    start = Offset(size.width * (x - 0.6f), 0f), end = Offset(size.width * (x + 0.9f), size.height)
                )
            )
            // A faint grid, like a board.
            val g = size.height / 4f
            var gx = 0f
            while (gx < size.width) { drawLine(Color.White.copy(alpha = 0.05f), Offset(gx, 0f), Offset(gx, size.height), 1f); gx += g }
            var gy = 0f
            while (gy < size.height) { drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, gy), Offset(size.width, gy), 1f); gy += g }
        }
    } else Canvas(modifier) {
        drawRect(Brush.linearGradient(listOf(lerp(a, Color.White, 0.1f), lerp(a, Color.Black, 0.45f)), start = Offset.Zero, end = Offset(size.width, size.height)))
        drawCircle(Color.White.copy(alpha = 0.10f), size.height * 1.1f, Offset(size.width * 0.88f, -size.height * 0.2f))
        drawCircle(Color.White.copy(alpha = 0.07f), size.height * 0.8f, Offset(size.width * 0.62f, size.height * 1.25f))
    }
}

/** A ring in the metal of your best badge; turning foil for the developer; a hairline before any badge. */
@Composable
private fun AvatarRing(developer: Boolean, tier: Int?, modifier: Modifier) {
    val P = LocalPalette.current
    if (developer) {
        val t = rememberInfiniteTransition(label = "ring")
        val turn by t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "ring_turn")
        Canvas(modifier) { rotate(turn) { drawCircle(Brush.sweepGradient(FOIL), style = Stroke(width = 3.5.dp.toPx())) } }
    } else Canvas(modifier) {
        if (tier != null) {
            val m = tierColor(tier)
            drawCircle(Brush.sweepGradient(listOf(lerp(m, Color.White, 0.55f), m, lerp(m, Color.Black, 0.3f), m, lerp(m, Color.White, 0.55f))), style = Stroke(width = 3.5.dp.toPx()))
        } else drawCircle(P.borderStrong, style = Stroke(width = 1.dp.toPx()))
    }
}

/** "Developer" in foil letters on obsidian. */
@Composable
fun DeveloperTag(modifier: Modifier = Modifier) {
    Row(
        modifier.clip(InkShapes.control).background(Color(0xFF111016))
            .border(1.dp, Brush.linearGradient(FOIL.dropLast(2)), InkShapes.control)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Code, null, tint = Color(0xFF8BE9FF), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(tr("Developer"), style = AppType.label.copy(brush = holoBrush), maxLines = 1)
    }
}

@Composable
private fun RowScope.ShowcaseSlot(label: String, medal: @Composable () -> Unit) {
    val P = LocalPalette.current
    Column(Modifier.weight(1f).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        medal()
        Spacer(Modifier.height(6.dp))
        Text(label, style = AppType.caption, color = P.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** A dashed hexagon with a plus: room for a badge. */
@Composable
private fun EmptySlot() {
    val P = LocalPalette.current
    Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension / 2f * 0.9f
            val c = Offset(size.width / 2f, size.height / 2f)
            val path = Path().apply {
                for (i in 0 until 6) {
                    val a = Math.toRadians(-90.0 + 60.0 * i)
                    val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(path, P.borderStrong, style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
        }
        Icon(Icons.Rounded.Add, null, tint = P.textTertiary, modifier = Modifier.size(20.dp))
    }
}
