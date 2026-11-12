package com.example.gymtracker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/*
 * The medals, drawn: a hexagon of metal with a bevelled rim, an engraved face, the family's sign
 * embossed in the middle and a mark per tier at the bottom. Gold and up get rays behind the sign,
 * platinum rivets at the corners, diamond a cut face. A shine crosses once where a medal is the
 * point of the screen (its sheet, the finish screen). The developer's medal is its own thing.
 */

/** One metal: highlight, light, mid and dark shades, and the face in light and dark themes. */
private class Metal(val hi: Color, val light: Color, val mid: Color, val dark: Color, val faceLight: Color, val faceDark: Color)

private val METALS = listOf(
    Metal(Color(0xFFF6C9A0), Color(0xFFD99A6C), Color(0xFFB06A3B), Color(0xFF6E3B1A), Color(0xFFF3DCC8), Color(0xFF3A2416)), // bronze
    Metal(Color(0xFFFFFFFF), Color(0xFFDDE2E8), Color(0xFFA9B1BC), Color(0xFF5F6773), Color(0xFFEEF1F4), Color(0xFF2A2E34)), // silver
    Metal(Color(0xFFFFF4C2), Color(0xFFF6CF62), Color(0xFFD9A520), Color(0xFF8A5F06), Color(0xFFFBEFC6), Color(0xFF3A2E0E)), // gold
    Metal(Color(0xFFE9FBFC), Color(0xFFA9E1E6), Color(0xFF6FB7BF), Color(0xFF2F6F77), Color(0xFFE3F6F7), Color(0xFF13302F)), // platinum
    Metal(Color(0xFFF3EEFF), Color(0xFFC9B8FF), Color(0xFF9078F0), Color(0xFF4A31B0), Color(0xFFECE6FF), Color(0xFF221A44))  // diamond
)

/** The tier's metal as one colour (a ring, a dot): its mid shade. */
internal fun tierColor(tier: Int): Color = METALS[tier.coerceIn(0, METALS.lastIndex)].mid

/** A pointy-top hexagon around (cx, cy) with rounded corners ([round] of each edge). */
private fun hexagon(cx: Float, cy: Float, r: Float, round: Float = 0.22f): Path {
    val pts = (0 until 6).map { i ->
        val a = Math.toRadians(-90.0 + 60.0 * i)
        Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
    }
    return Path().apply {
        for (i in 0 until 6) {
            val p = pts[i]
            val a = p + (pts[(i + 5) % 6] - p) * round
            val b = p + (pts[(i + 1) % 6] - p) * round
            if (i == 0) moveTo(a.x, a.y) else lineTo(a.x, a.y)
            quadraticTo(p.x, p.y, b.x, b.y)
        }
        close()
    }
}

private fun DrawScope.shadow(path: Path, r: Float, dark: Boolean) =
    translate(top = r * 0.07f) { drawPath(path, Color.Black.copy(alpha = if (dark) 0.45f else 0.16f)) }

/** A light band crossing the medal once, at [t] from 0 to 1. */
private fun DrawScope.shine(path: Path, t: Float) {
    if (t <= 0f || t >= 1f) return
    val w = size.width
    val x = -w * 0.6f + t * w * 2.2f
    clipPath(path) {
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                start = Offset(x - w * 0.25f, 0f), end = Offset(x + w * 0.25f, size.height * 0.6f)
            )
        )
    }
}

private fun DrawScope.medal(tier: Int, dark: Boolean, shineAt: Float) {
    val markDark = dark
    val m = METALS[tier.coerceIn(0, METALS.lastIndex)]
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension / 2f * 0.94f
    val outer = hexagon(c.x, c.y, r)
    shadow(outer, r, dark)
    // Rim: brushed metal, light from the top left.
    drawPath(outer, Brush.sweepGradient(listOf(m.light, m.hi, m.light, m.mid, m.dark, m.mid, m.light), center = c))
    drawPath(outer, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.25f)), start = Offset.Zero, end = Offset(size.width, size.height)))
    // Bevel: the inner edge catches the light the other way, so the face sits lower.
    val bevel = hexagon(c.x, c.y, r * 0.84f)
    drawPath(bevel, Brush.linearGradient(listOf(m.dark, m.mid, m.hi), start = Offset(0f, 0f), end = Offset(size.width, size.height)))
    // Face.
    val faceR = r * 0.77f
    val face = hexagon(c.x, c.y, faceR)
    val faceColor = if (dark) m.faceDark else m.faceLight
    drawPath(face, Brush.radialGradient(listOf(lerp(faceColor, Color.White, if (dark) 0.06f else 0.5f), faceColor), center = c - Offset(r * 0.2f, r * 0.25f), radius = r * 1.1f))
    clipPath(face) {
        // Gold and up: rays behind the sign.
        if (tier >= 2) for (i in 0 until 12) rotate(i * 30f, c) {
            val ray = Path().apply { moveTo(c.x, c.y); lineTo(c.x - r * 0.08f, c.y - faceR); lineTo(c.x + r * 0.08f, c.y - faceR); close() }
            drawPath(ray, m.mid.copy(alpha = if (dark) 0.16f else 0.14f))
        }
        // Diamond: a cut face, alternate facets lit.
        if (tier >= 4) for (i in 0 until 6) {
            val a1 = Math.toRadians(-90.0 + 60.0 * i); val a2 = Math.toRadians(-90.0 + 60.0 * (i + 1))
            val facet = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + faceR * cos(a1).toFloat(), c.y + faceR * sin(a1).toFloat())
                lineTo(c.x + faceR * cos(a2).toFloat(), c.y + faceR * sin(a2).toFloat()); close()
            }
            drawPath(facet, (if (i % 2 == 0) Color.White else m.mid).copy(alpha = if (i % 2 == 0) 0.18f else 0.10f))
        }
    }
    // An engraved line inside the face.
    drawPath(hexagon(c.x, c.y, r * 0.66f), m.mid.copy(alpha = 0.45f), style = Stroke(width = r * 0.025f))
    // Platinum and up: a rivet at each corner of the rim.
    if (tier >= 3) for (i in 0 until 6) {
        val a = Math.toRadians(-90.0 + 60.0 * i)
        val p = Offset(c.x + r * 0.9f * cos(a).toFloat(), c.y + r * 0.9f * sin(a).toFloat())
        drawCircle(m.dark, r * 0.045f, p)
        drawCircle(m.hi, r * 0.025f, p - Offset(r * 0.01f, r * 0.01f))
    }
    // A mark per tier, low on the face.
    val n = tier + 1
    val step = r * 0.15f
    for (i in 0 until n) {
        val x = c.x + (i - (n - 1) / 2f) * step
        val y = c.y + r * 0.52f
        val d = r * 0.05f
        val mark = Path().apply { moveTo(x, y - d); lineTo(x + d, y); lineTo(x, y + d); lineTo(x - d, y); close() }
        drawPath(mark, if (markDark) m.light else m.dark)
    }
    // Gloss on the upper left of the rim.
    clipPath(outer) {
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent), center = c - Offset(r * 0.55f, r * 0.7f), radius = r * 0.7f), r * 0.7f, c - Offset(r * 0.55f, r * 0.7f))
    }
    shine(outer, shineAt)
}

private fun DrawScope.lockedMedal(P: GymPalette) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension / 2f * 0.94f
    drawPath(hexagon(c.x, c.y, r), P.borderStrong)
    drawPath(hexagon(c.x, c.y, r * 0.84f), P.bgControl)
    drawPath(hexagon(c.x, c.y, r * 0.66f), P.borderStrong.copy(alpha = 0.7f), style = Stroke(width = r * 0.025f))
}

/** A shine that crosses once, [delayMillis] after it shows; 0 when [play] is false. */
@Composable
private fun rememberShine(play: Boolean, delayMillis: Int = 250): Float {
    if (!play) return 0f
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(1100, delayMillis = delayMillis, easing = FastOutSlowInEasing)) }
    return t.value
}

/** A medal: the tier's metal around the family's sign; a plain grey hexagon while locked. */
@Composable
fun BadgeMedal(badge: Badge, earned: Boolean, size: Dp = 48.dp, modifier: Modifier = Modifier, shine: Boolean = false) {
    val P = LocalPalette.current
    val m = METALS[badge.tier.coerceIn(0, METALS.lastIndex)]
    val shineAt = rememberShine(shine && earned)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) { if (earned) medal(badge.tier, P.isDark, shineAt) else lockedMedal(P) }
        val iconSize = size * 0.38f
        if (earned) {
            // Embossed: a light edge under the sign, the sign in the metal's dark.
            Icon(badgeIcon(badge.family), null, tint = (if (P.isDark) Color.Black.copy(alpha = 0.55f) else m.hi.copy(alpha = 0.9f)), modifier = Modifier.size(iconSize).graphicsLayer { translationY = -size.toPx() * 0.03f + size.toPx() * 0.012f })
            Icon(badgeIcon(badge.family), null, tint = if (P.isDark) m.light else m.dark, modifier = Modifier.size(iconSize).graphicsLayer { translationY = -size.toPx() * 0.03f })
        } else {
            Icon(badgeIcon(badge.family), null, tint = P.textTertiary, modifier = Modifier.size(iconSize).graphicsLayer { translationY = -size.toPx() * 0.03f })
        }
    }
}

// ============================================================================
// The developer's medal: one of one.
// ============================================================================

/** Holographic foil: the colours a hologram throws, around and around. */
private val HOLO = listOf(
    Color(0xFF5EF2FF), Color(0xFF8B7CFF), Color(0xFFFF6FD8), Color(0xFFFF9F45), Color(0xFFFFF27A), Color(0xFF7DFFB2), Color(0xFF5EF2FF)
)

internal val holoBrush: Brush get() = Brush.linearGradient(HOLO)

private fun DrawScope.sparkle(at: Offset, s: Float, alpha: Float) {
    val star = Path().apply {
        moveTo(at.x, at.y - s); quadraticTo(at.x, at.y, at.x + s, at.y); quadraticTo(at.x, at.y, at.x, at.y + s)
        quadraticTo(at.x, at.y, at.x - s, at.y); quadraticTo(at.x, at.y, at.x, at.y - s); close()
    }
    drawPath(star, Color.White.copy(alpha = alpha))
}

/**
 * Obsidian in a holographic rim, the code sign in foil. The rim's colours turn slowly where the
 * medal is large (Profile, its sheet); small copies stay still.
 */
@Composable
fun DeveloperMedal(size: Dp = 48.dp, modifier: Modifier = Modifier, shine: Boolean = false) {
    val moving = size >= 56.dp
    val turn = if (moving) {
        val t = rememberInfiniteTransition(label = "holo")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "holo_turn").value
    } else 30f
    val twinkle = if (moving) {
        val t = rememberInfiniteTransition(label = "twinkle")
        t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "twinkle_a").value
    } else 0.8f
    val shineAt = rememberShine(shine)
    val P = LocalPalette.current
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension / 2f * 0.94f
            val outer = hexagon(c.x, c.y, r)
            shadow(outer, r, P.isDark)
            // Foil rim, turning.
            clipPath(outer) { rotate(turn, c) { drawCircle(Brush.sweepGradient(HOLO, center = c), r * 1.5f, c) } }
            drawPath(outer, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.3f)), start = Offset.Zero, end = Offset(this.size.width, this.size.height)))
            // Obsidian.
            drawPath(hexagon(c.x, c.y, r * 0.84f), Brush.linearGradient(listOf(Color(0xFF2A2833), Color(0xFF050507)), start = Offset.Zero, end = Offset(this.size.width, this.size.height)))
            val face = hexagon(c.x, c.y, r * 0.78f)
            drawPath(face, Brush.radialGradient(listOf(Color(0xFF1E1B2E), Color(0xFF07070A)), center = c - Offset(r * 0.15f, r * 0.2f), radius = r))
            // A faint foil line inside, and a grid like a circuit board.
            clipPath(face) {
                val g = r * 0.22f
                var x = c.x - r
                while (x < c.x + r) { drawLine(Color.White.copy(alpha = 0.035f), Offset(x, c.y - r), Offset(x, c.y + r), strokeWidth = 1f); x += g }
                var y = c.y - r
                while (y < c.y + r) { drawLine(Color.White.copy(alpha = 0.035f), Offset(c.x - r, y), Offset(c.x + r, y), strokeWidth = 1f); y += g }
            }
            rotate(turn, c) { drawPath(hexagon(c.x, c.y, r * 0.66f), Brush.sweepGradient(HOLO, center = c), alpha = 0.55f, style = Stroke(width = r * 0.03f)) }
            // Gloss and sparkles.
            clipPath(outer) {
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent), center = c - Offset(r * 0.55f, r * 0.7f), radius = r * 0.7f), r * 0.7f, c - Offset(r * 0.55f, r * 0.7f))
            }
            // On the rim, where the foil catches the light.
            sparkle(c + Offset(r * 0.44f, -r * 0.74f), r * 0.15f, twinkle)
            sparkle(c + Offset(-r * 0.8f, r * 0.36f), r * 0.1f, 1.35f - twinkle)
            shine(outer, shineAt)
        }
        // The code sign in foil.
        Icon(
            Icons.Rounded.Code, null, tint = Color.White,
            modifier = Modifier.size(size * 0.44f)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    rotate(turn) { drawRect(Brush.sweepGradient(HOLO), topLeft = Offset(-this.size.width, -this.size.height), size = this.size * 3f, blendMode = BlendMode.SrcAtop) }
                }
        )
    }
}
