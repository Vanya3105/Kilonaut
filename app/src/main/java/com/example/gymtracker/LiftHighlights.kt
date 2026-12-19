package com.example.gymtracker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Progress's lifts, not one more list: the strongest lift gets the room (its number, how far it has
 * come, the line of every session), the next ones sit two to a row as tiles with their own line.
 */

/** How much stronger: against three months ago, or against the first session when there's no earlier one. */
internal data class LiftGain(val kg: Float, val sinceStart: Boolean)

internal fun liftGain(sessionsNewestFirst: List<ExerciseSession>, nowMillis: Long = System.currentTimeMillis()): LiftGain? {
    if (sessionsNewestFirst.size < 2) return null
    val best = sessionsNewestFirst.maxOf { it.estimated1RmKg }
    if (best <= 0f) return null
    val cutoff = nowMillis - 91L * 86_400_000L
    val before = sessionsNewestFirst.filter { it.workoutId < cutoff }.maxOfOrNull { it.estimated1RmKg }
    return if (before != null && before > 0f) LiftGain(best - before, sinceStart = false)
    else LiftGain(best - sessionsNewestFirst.last().estimated1RmKg, sinceStart = true)
}

@Composable
private fun gainText(gain: LiftGain?): Pair<String, Color>? {
    val P = LocalPalette.current
    gain ?: return null
    if (gain.kg < 0.25f) return tr("Holding steady") to P.textTertiary
    val amount = "⁦+${formatWeightKg(gain.kg)}⁩"
    return (if (gain.sinceStart) tr("{0} since you started", amount) else tr("{0} in 3 months", amount)) to P.pen
}

/** A session-by-session line, drawn in once when it first shows. Higher is better unless [lowerIsBetter]. */
@Composable
internal fun Sparkline(values: List<Float>, modifier: Modifier, color: Color, strokeWidth: Dp = 2.dp, fill: Boolean = true, lowerIsBetter: Boolean = false) {
    if (values.size < 2) return
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(900, delayMillis = 150, easing = FastOutSlowInEasing)) }
    Canvas(modifier) {
        val lo = values.min()
        val hi = values.max()
        val span = (hi - lo).takeIf { it > 0f } ?: 1f
        val pad = strokeWidth.toPx() * 2
        val stepX = (size.width - pad * 2) / (values.size - 1)
        fun y(v: Float): Float {
            val t = (v - lo) / span
            val shown = if (lowerIsBetter) t else 1f - t
            // A flat line sits in the middle rather than on the floor.
            return if (hi == lo) size.height / 2 else pad + shown * (size.height - pad * 2)
        }
        val points = values.mapIndexed { i, v -> Offset(pad + i * stepX, y(v)) }
        val line = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                // Smooth between sessions without overshooting: control points at the midpoint's x.
                val a = points[i - 1]; val b = points[i]
                val mx = (a.x + b.x) / 2
                cubicTo(mx, a.y, mx, b.y, b.x, b.y)
            }
        }
        clipRect(right = size.width * reveal.value) {
            if (fill) {
                val area = Path().apply {
                    addPath(line)
                    lineTo(points.last().x, size.height)
                    lineTo(points.first().x, size.height)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0f))))
            }
            drawPath(line, color, style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (reveal.value >= 1f) {
            // The latest session circled, as you'd ring the newest number in the log.
            val last = points.last()
            val r = strokeWidth.toPx() * 3.2f
            drawCircle(color, radius = strokeWidth.toPx() * 1.1f, center = last)
            translate(last.x - r, last.y - r) { drawInk(inkLoop(Size(r * 2, r * 2), 3), color, strokeWidth.toPx() * 0.7f) }
        }
    }
}

/**
 * The top of the record board, like the PR board on a gym wall: the strongest lift's name and
 * number large on the page (no card), its line underneath on a rule.
 */
@Composable
internal fun FeaturedLift(lift: BestLift, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val P = LocalPalette.current
    Column(modifier.fillMaxWidth().pressable(pressedScale = 0.99f, onClick = onOpen)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(P.borderStrong))
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Top) {
            Text("1", style = AppType.handStrong, color = P.textTertiary, modifier = Modifier.width(34.dp).padding(top = 2.dp))
            Column(Modifier.weight(1f)) {
                Text(shown(lift.name), style = AppType.title, color = P.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(tr("Best set {0}", lift.bestSet?.let { formatSet(it, lift.type) } ?: "—"), style = AppType.caption, color = P.textSecondary)
                gainText(lift.gain)?.let { (text, color) -> Text(text, style = AppType.hand.copy(fontSize = 16.sp), color = color) }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(lift.headline, style = AppType.heroNumber.copy(fontSize = 44.sp, lineHeight = 46.sp), color = P.textPrimary)
                Text(lift.headlineLabel, style = AppType.caption, color = P.textTertiary)
            }
        }
        Spacer(Modifier.height(8.dp))
        Sparkline(lift.trend, Modifier.fillMaxWidth().height(64.dp).padding(start = 34.dp), P.pen, strokeWidth = 2.5.dp, fill = false, lowerIsBetter = lift.type == ExerciseType.ASSISTED)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(P.borderSubtle))
    }
}

/** A line on the record board: rank, lift, how far it has come, its line, the number. */
@Composable
internal fun LiftBoardRow(rank: Int, lift: BestLift, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val P = LocalPalette.current
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(InkShapes.small).pressable(pressedScale = 0.99f, onClick = onOpen).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(rank.toString(), style = AppType.handStrong, color = P.textTertiary, modifier = Modifier.width(34.dp))
            Column(Modifier.weight(1f)) {
                Text(shown(lift.name), style = AppType.headline, color = P.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val gain = gainText(lift.gain)
                Text(gain?.first ?: lift.headlineLabel, style = if (gain != null) AppType.hand.copy(fontSize = 15.sp, lineHeight = 18.sp) else AppType.caption, color = gain?.second ?: P.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Sparkline(lift.trend, Modifier.size(56.dp, 24.dp), P.textTertiary, strokeWidth = 1.5.dp, fill = false, lowerIsBetter = lift.type == ExerciseType.ASSISTED)
            Spacer(Modifier.width(10.dp))
            Text(lift.headline, style = AppType.bigNumber.copy(fontSize = 26.sp, lineHeight = 28.sp), color = P.textPrimary, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(P.borderSubtle))
    }
}
