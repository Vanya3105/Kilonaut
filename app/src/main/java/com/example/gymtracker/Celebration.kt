package com.example.gymtracker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class ConfettiPiece(
    val originX: Float,
    val originY: Float,
    val angle: Float,
    val speed: Float,
    val spin: Float,
    val width: Float,
    val height: Float,
    val color: Color,
    val drift: Float,
    /** Which doodle: 0 tick, 1 star, 2 squiggle, 3 loop, 4 scrap of tape. */
    val kind: Int,
    /** Seconds after the start that this piece is fired. */
    val delay: Float
)

private const val CONFETTI_SECONDS = 3.2f

/**
 * A one-off burst of the notebook's own marks, not party confetti: pen ticks, stars, squiggles
 * and loops in pen, stamp red and highlighter, and scraps of tape, over [modifier]'s area. They
 * fly out, then flutter down under gravity and fade:
 * from the top, and with [cannons] also from both bottom corners, aimed up and in. Draws nothing
 * once it's over. Doesn't take touches.
 */
@Composable
fun ConfettiBurst(modifier: Modifier = Modifier, pieces: Int = 80, cannons: Boolean = false) {
    val P = LocalPalette.current
    val colors = listOf(P.pen, P.stamp, Color(0xFFF2D43C), P.pen, P.stamp, Plates.blue, P.textPrimary)
    val parts = remember {
        val rnd = Random(System.nanoTime())
        fun piece(originX: Float, originY: Float, angleDeg: Double, spreadDeg: Double, speed: Float, delay: Float) = ConfettiPiece(
            originX = originX,
            originY = originY,
            angle = Math.toRadians(angleDeg + (rnd.nextFloat() - 0.5f) * spreadDeg).toFloat(),
            speed = speed * (0.7f + rnd.nextFloat() * 0.6f),
            spin = (rnd.nextFloat() - 0.5f) * 3f,
            width = 6f + rnd.nextFloat() * 6f,
            height = 10f + rnd.nextFloat() * 8f,
            color = colors[rnd.nextInt(colors.size)],
            drift = (rnd.nextFloat() - 0.5f) * 2f,
            kind = rnd.nextInt(5),
            delay = delay
        )
        val top = List(pieces) { piece(0.3f + rnd.nextFloat() * 0.4f, 0.08f, -90.0, 130.0, 700f, 0f) }
        // The corner cannons fire a moment later, so the two bursts read as one celebration.
        val sides = if (cannons) List(pieces) { i ->
            val left = i % 2 == 0
            piece(if (left) -0.02f else 1.02f, 1.0f, if (left) -62.0 else -118.0, 26.0, 2600f, 0.15f + rnd.nextFloat() * 0.12f)
        } else emptyList()
        top + sides
    }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(CONFETTI_SECONDS, tween((CONFETTI_SECONDS * 1000).toInt(), easing = LinearEasing)) }
    if (time.value >= CONFETTI_SECONDS) return

    Canvas(modifier) {
        val scale = density / 2.6f
        val gravity = 520f * scale
        val fade = (1f - (time.value / CONFETTI_SECONDS).let { it * it * it }).coerceIn(0f, 1f)
        parts.forEach { p ->
            val t = time.value - p.delay
            if (t <= 0f) return@forEach
            // Air drag: the burst slows quickly, then the pieces flutter down.
            val travel = (1f - kotlin.math.exp(-2.2f * t)) / 2.2f
            val x = size.width * p.originX + cos(p.angle) * p.speed * scale * travel + sin(t * 4f + p.drift * 3f) * 14f * scale * p.drift
            val y = size.height * p.originY + sin(p.angle) * p.speed * scale * travel + 0.5f * gravity * t * t
            val w = p.width * scale * 1.6f
            val h = p.height * scale * 1.6f
            val color = p.color.copy(alpha = fade)
            val r = (w + h) * 0.5f
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.16f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            // Doodles turn slowly as they fall (paper scraps tumble faster).
            rotate(degrees = p.spin * t * (if (p.kind == 4) 360f else 120f), pivot = Offset(x, y)) {
                when (p.kind) {
                    0 -> drawPath(androidx.compose.ui.graphics.Path().apply {
                        moveTo(x - r * 0.5f, y); lineTo(x - r * 0.12f, y + r * 0.4f); lineTo(x + r * 0.6f, y - r * 0.5f)
                    }, color, style = stroke)
                    1 -> drawPath(androidx.compose.ui.graphics.Path().apply {
                        for (i in 0 until 10) {
                            val a = Math.toRadians(-90.0 + i * 36.0)
                            val rr = if (i % 2 == 0) r * 0.6f else r * 0.26f
                            val px = x + cos(a).toFloat() * rr; val py = y + sin(a).toFloat() * rr
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }, color, style = stroke)
                    2 -> drawPath(androidx.compose.ui.graphics.Path().apply {
                        moveTo(x - r * 0.7f, y)
                        quadraticTo(x - r * 0.35f, y - r * 0.5f, x, y)
                        quadraticTo(x + r * 0.35f, y + r * 0.5f, x + r * 0.7f, y)
                    }, color, style = stroke)
                    3 -> drawCircle(color, r * 0.42f, Offset(x, y), style = stroke)
                    else -> drawRect(P.tape.copy(alpha = fade * 0.95f), topLeft = Offset(x - w * 0.9f, y - h * 0.3f), size = Size(w * 1.8f, h * 0.6f))
                }
            }
        }
    }
}

/** Like [StatTile], but the number counts up from zero after [delayMillis]. */
@Composable
fun CountUpTile(
    target: Float,
    format: (Float) -> String,
    label: String,
    modifier: Modifier = Modifier,
    delayMillis: Long = 0L,
    valueColor: Color? = null
) {
    val P = LocalPalette.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(target) {
        delay(delayMillis)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    Column(
        modifier = modifier
            .clip(InkShapes.control)
            .background(P.bgControl)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(format(target * progress.value), style = AppType.number.copy(fontSize = AppType.headline.fontSize), color = valueColor ?: P.textPrimary, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, style = AppType.caption, color = P.textSecondary, maxLines = 1)
    }
}
