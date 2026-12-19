package com.example.gymtracker

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * INK — the marks a person makes in a training notebook, drawn instead of typeset: pen ticks,
 * loops round a record, a highlighter streak, a rubber stamp, masking tape, tally marks.
 * Every wobble is seeded, so a mark looks the same on every frame and every visit (a pen line
 * that shimmers would read as an effect). Marks that appear because you did something are drawn
 * on once, as a pen would; nothing loops.
 */

/** How long the pen takes to draw a mark. */
private const val PEN_MS = 340

/**
 * A pen line through [points]: each point nudged off true by up to [wobble] px (seeded) and
 * joined with smooth curves, so straight lines bow a little and corners round off like a stroke.
 */
fun inkPath(points: List<Offset>, wobble: Float, seed: Int): Path {
    val r = Random(seed)
    val p = points.map { Offset(it.x + (r.nextFloat() - 0.5f) * 2f * wobble, it.y + (r.nextFloat() - 0.5f) * 2f * wobble) }
    return Path().apply {
        if (p.isEmpty()) return@apply
        moveTo(p[0].x, p[0].y)
        if (p.size == 2) { lineTo(p[1].x, p[1].y); return@apply }
        for (i in 1 until p.size - 1) {
            val mid = Offset((p[i].x + p[i + 1].x) / 2f, (p[i].y + p[i + 1].y) / 2f)
            quadraticTo(p[i].x, p[i].y, mid.x, mid.y)
        }
        lineTo(p.last().x, p.last().y)
    }
}

/** [steps] points evenly along a straight line, for [inkPath] to bow. */
fun inkLine(a: Offset, b: Offset, steps: Int = 4): List<Offset> =
    (0..steps).map { i -> val t = i / steps.toFloat(); Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t) }

/**
 * A loose loop round a box, the way you circle something on paper: it starts at the upper left,
 * goes round once and overshoots past its own start, drifting inward a touch.
 */
fun inkLoop(size: Size, seed: Int, pad: Float = 0f): Path {
    val r = Random(seed)
    val cx = size.width / 2f
    val cy = size.height / 2f
    // Wider words get a little more room at the ends, where an ellipse hugs text tightest.
    val rx = size.width / 2f + pad + size.width * 0.07f
    val ry = size.height / 2f + pad
    val start = (PI * (1.05 + r.nextDouble() * 0.15)).toFloat()
    val turns = (2 * PI + 0.45 + r.nextDouble() * 0.25).toFloat()
    val n = 22
    val pts = (0..n).map { i ->
        val t = i / n.toFloat()
        val a = start + turns * t
        val drift = 1.04f - 0.09f * t + (r.nextFloat() - 0.5f) * 0.03f
        Offset(cx + cos(a) * rx * drift, cy + sin(a) * ry * drift)
    }
    return inkPath(pts, 0f, seed)
}

/** The tick you make next to a done set. */
fun inkTick(size: Size, seed: Int): Path {
    val w = size.width
    val h = size.height
    return inkPath(
        listOf(Offset(w * 0.12f, h * 0.52f), Offset(w * 0.28f, h * 0.68f), Offset(w * 0.42f, h * 0.86f), Offset(w * 0.6f, h * 0.5f), Offset(w * 0.9f, h * 0.12f)),
        w * 0.025f, seed
    )
}

/** A box drawn freehand: four strokes that don't quite meet. */
fun inkBox(size: Size, seed: Int, inset: Float): Path {
    val r = Random(seed)
    fun j() = (r.nextFloat() - 0.5f) * inset * 0.8f
    val l = inset; val t = inset; val rt = size.width - inset; val b = size.height - inset
    return Path().apply {
        addPath(inkPath(inkLine(Offset(l + j(), t + j()), Offset(rt + j(), t + j()), 3), inset * 0.2f, seed))
        addPath(inkPath(inkLine(Offset(rt + j(), t + j()), Offset(rt + j(), b + j()), 3), inset * 0.2f, seed + 1))
        addPath(inkPath(inkLine(Offset(rt + j(), b + j()), Offset(l + j(), b + j()), 3), inset * 0.2f, seed + 2))
        addPath(inkPath(inkLine(Offset(l + j(), b + j()), Offset(l + j(), t + j()), 3), inset * 0.2f, seed + 3))
    }
}

/**
 * A rounded box drawn in one go round, as you'd ring a word: the corners soft, the sides bowed a
 * little, and the end running just past the start instead of closing neatly.
 */
fun inkRoundBox(size: Size, radius: Float, seed: Int, wobble: Float, tail: Boolean = true): Path {
    val w = size.width
    val h = size.height
    val r = radius.coerceAtMost(minOf(w, h) / 2f)
    val pts = ArrayList<Offset>()
    fun side(a: Offset, b: Offset) { val n = maxOf(2, ((b - a).getDistance() / 40f).toInt()); for (i in 0 until n) pts += Offset(a.x + (b.x - a.x) * i / n, a.y + (b.y - a.y) * i / n) }
    fun corner(cx: Float, cy: Float, from: Double) { for (i in 0 until 3) { val a = from + (PI / 2) * i / 3; pts += Offset(cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r) } }
    side(Offset(r, 0f), Offset(w - r, 0f)); corner(w - r, r, -PI / 2)
    side(Offset(w, r), Offset(w, h - r)); corner(w - r, h - r, 0.0)
    side(Offset(w - r, h), Offset(r, h)); corner(r, h - r, PI / 2)
    side(Offset(0f, h - r), Offset(0f, r)); corner(r, r, PI)
    // Past the start, drifting a hair outward: the stroke didn't stop exactly where it began.
    if (tail) { pts += Offset(r + 2f, -1.5f); pts += Offset(minOf(r + w * 0.12f, w / 2f), -2.5f) } else pts += Offset(r, 0f)
    return inkPath(pts, wobble, seed)
}

/** Draws [fraction] of [path] from its start, the way a pen lays it down. */
fun DrawScope.drawInk(path: Path, color: Color, width: Float, fraction: Float = 1f) {
    if (fraction <= 0f) return
    val stroke = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (fraction >= 1f) { drawPath(path, color, style = stroke); return }
    val measure = PathMeasure().apply { setPath(path, false) }
    val part = Path()
    measure.getSegment(0f, measure.length * fraction, part, true)
    drawPath(part, color, style = stroke)
}

/**
 * A bar of a chart filled in by hand: hatched on a slant, outlined freehand. The shared look of
 * every bar chart, so a chart reads as something counted up and drawn, not printed.
 */
fun DrawScope.drawHatchedBar(topLeft: Offset, size: Size, color: Color, seed: Int, dense: Boolean = false) {
    if (size.width <= 0f || size.height <= 0f) return
    val step = (if (dense) 2.6.dp else 4.dp).toPx()
    clipRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height) {
        var x = topLeft.x - size.width
        val rise = size.width * 0.8f
        while (x < topLeft.x + size.width) {
            var y = topLeft.y + size.height
            while (y > topLeft.y - rise) {
                drawLine(color, Offset(x, y), Offset(x + size.width, y - rise), 1.3.dp.toPx())
                y -= step * 2.2f
            }
            x += size.width
        }
    }
    translate(topLeft.x, topLeft.y) {
        drawInk(inkBox(size, seed, 0.6.dp.toPx()), color, 1.6.dp.toPx())
    }
}

/**
 * How much of a mark is drawn: 1 when it was already there on arrival, drawn on (0 → 1) when
 * [shown] turns true while you watch, rubbed out at once when it turns false.
 */
@Composable
fun rememberPenStroke(shown: Boolean, delayMs: Int = 0, fromStart: Boolean = false): Float {
    val drawn = remember { Animatable(if (shown && !fromStart) 1f else 0f) }
    LaunchedEffect(shown) {
        if (shown) drawn.animateTo(1f, tween(PEN_MS, delayMs, FastOutSlowInEasing)) else drawn.snapTo(0f)
    }
    return drawn.value
}

/** A pen tick, drawn on when [done] turns true. Nothing is drawn while not done. */
@Composable
fun InkTick(done: Boolean, modifier: Modifier = Modifier, color: Color = LocalPalette.current.pen, seed: Int = 7) {
    val drawn = rememberPenStroke(done)
    Canvas(modifier) {
        drawInk(inkTick(size, seed), color, size.minDimension * 0.11f, drawn)
    }
}

/** An empty box drawn freehand: a set still to do. */
@Composable
fun InkBox(modifier: Modifier = Modifier, color: Color = LocalPalette.current.textPrimary, seed: Int = 3) {
    Canvas(modifier) { drawInk(inkBox(size, seed, size.minDimension * 0.12f), color, 1.8.dp.toPx()) }
}

/** Circles this content by hand while [circled]; the loop is drawn on when it turns true. */
fun Modifier.inkCircle(circled: Boolean, color: Color? = null, seed: Int = 11, pad: Dp = 4.dp, width: Dp = 1.8.dp): Modifier = composed {
    val c = color ?: LocalPalette.current.pen
    val drawn = rememberPenStroke(circled)
    drawWithContent {
        drawContent()
        if (drawn > 0f) drawInk(inkLoop(size, seed, pad.toPx()), c, width.toPx(), drawn)
    }
}

/** A pen line under this content, drawn on when [shown] turns true. */
fun Modifier.inkUnderline(shown: Boolean = true, color: Color? = null, seed: Int = 5, width: Dp = 2.dp, fromStart: Boolean = false, delayMs: Int = 0): Modifier = composed {
    val c = color ?: LocalPalette.current.pen
    val drawn = rememberPenStroke(shown, delayMs, fromStart)
    drawWithContent {
        drawContent()
        if (drawn > 0f) {
            val y = size.height + 1.dp.toPx()
            drawInk(inkPath(inkLine(Offset(-2.dp.toPx(), y), Offset(size.width + 2.dp.toPx(), y - 1.5.dp.toPx()), 5), 1.dp.toPx(), seed), c, width.toPx(), drawn)
        }
    }
}

/**
 * A highlighter streak behind this content: a slanted band, wider at one end, edges a little
 * uneven, as a chisel tip leaves it.
 */
fun Modifier.highlighter(color: Color? = null, seed: Int = 2, drawKey: String? = null): Modifier = composed {
    val c = color ?: LocalPalette.current.highlighter
    // Swept on (left to right) the first time [drawKey] is highlighted this session: when the
    // mark moves on to the next set, not when a list scrolls it back.
    val sweep = remember { drawKey != null && FirstSight.claim("hl:$drawKey") }
    val drawn = rememberPenStroke(true, fromStart = sweep)
    drawBehind {
        val r = Random(seed)
        val h = size.height
        val w = size.width * drawn
        if (w <= 0f) return@drawBehind
        val top = h * 0.2f
        val bottom = h * 0.84f
        // A chisel tip: ends cut on a slant, the long edges never quite straight.
        val path = Path().apply {
            moveTo(-2.dp.toPx(), top + 3.dp.toPx())
            lineTo(w * 0.33f, top + (r.nextFloat() - 0.5f) * 3f)
            lineTo(w * 0.7f, top + 1f + (r.nextFloat() - 0.5f) * 3f)
            lineTo(w + 4.dp.toPx(), top - 1.dp.toPx())
            lineTo(w + 1.dp.toPx(), bottom - 2.dp.toPx())
            lineTo(w * 0.66f, bottom + (r.nextFloat() - 0.5f) * 3f)
            lineTo(w * 0.3f, bottom - 1f + (r.nextFloat() - 0.5f) * 3f)
            lineTo(-6.dp.toPx(), bottom + 1.dp.toPx())
            close()
        }
        drawPath(path, c)
    }
}

/**
 * A rubber stamp: typed capitals in a double-ruled frame, set at an angle, the ink a little
 * patchy where the stamp didn't take. Stamped once (a quick press) when it first shows.
 */
@Composable
fun InkStamp(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalPalette.current.stamp,
    angle: Float = -8f,
    big: Boolean = false,
    seed: Int = text.hashCode(),
    /**
     * Stamped down (a quick press) the first time this key shows in the session; null: just
     * there. Lists pass a key per item, so scrolling back doesn't stamp it again.
     */
    pressKey: String? = null
) {
    val pressing = remember { pressKey != null && FirstSight.claim("stamp:$pressKey") }
    val press = remember { Animatable(if (pressing) 1.35f else 1f) }
    LaunchedEffect(Unit) { if (pressing) press.animateTo(1f, tween(180, easing = FastOutSlowInEasing)) }
    val style = if (big) AppType.typed.copy(fontSize = 26.sp, lineHeight = 28.sp, letterSpacing = 4.sp) else AppType.typed
    Box(
        modifier
            .graphicsLayer {
                rotationZ = angle
                scaleX = press.value
                scaleY = press.value
                alpha = (2.35f - press.value) .coerceAtMost(0.92f)
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                val line = (if (big) 2.6.dp else 1.6.dp).toPx()
                val gap = (if (big) 2.dp else 1.4.dp).toPx()
                val corner = androidx.compose.ui.geometry.CornerRadius((if (big) 6.dp else 3.dp).toPx())
                drawRoundRect(color, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), corner, style = Stroke(line))
                val inner = line + gap
                drawRoundRect(color, Offset(inner + line / 4, inner + line / 4), Size(size.width - 2 * inner - line / 2, size.height - 2 * inner - line / 2), corner, style = Stroke(line / 2))
                drawContent()
                // Where the stamp didn't take: small specks knocked out of the ink.
                val r = Random(seed)
                // Small stamps get fewer, finer specks, or the letters stop reading ("PR" turned into "PK").
                repeat(if (big) 46 else 7) {
                    val radius = if (big) 0.4f + r.nextFloat() * 1.1f else 0.3f + r.nextFloat() * 0.45f
                    drawCircle(Color.Black, radius * density, Offset(r.nextFloat() * size.width, r.nextFloat() * size.height), blendMode = BlendMode.DstOut)
                }
            }
            .padding(horizontal = if (big) 14.dp else 7.dp, vertical = if (big) 9.dp else 5.dp)
    ) {
        Text(text.uppercase(), style = style, color = color, maxLines = 1)
    }
}

/** Masking tape: torn at both ends, faint fibres along it. */
private val TapeShape = GenericShape { size, _ ->
    val r = Random(41)
    val w = size.width
    val h = size.height
    val teeth = 7
    moveTo(0f, 0f)
    lineTo(w, 0f)
    for (i in 1..teeth) lineTo(w - (if (i % 2 == 1) 3f + r.nextFloat() * 4f else 0f), h * i / teeth)
    lineTo(0f, h)
    for (i in teeth - 1 downTo 0) lineTo(if (i % 2 == 1) 3f + r.nextFloat() * 4f else 0f, h * i / teeth)
    close()
}

/** A workout's name in marker on a strip of masking tape, stuck on a little crooked. */
@Composable
fun TapeLabel(text: String, modifier: Modifier = Modifier, style: TextStyle = AppType.marker, angle: Float = -2f) {
    val P = LocalPalette.current
    // Pressed onto the page the first time it shows this session: lands from a little above, turned
    // further, and settles at its angle.
    val stick = rememberStickOn("tape:$text")
    Box(
        modifier
            .graphicsLayer {
                val s = stick.value
                rotationZ = angle - 5f * (1f - s)
                scaleX = 1.12f - 0.12f * s
                scaleY = 1.12f - 0.12f * s
                alpha = (s * 3f).coerceAtMost(1f)
                shape = TapeShape
                clip = true
            }
            .drawBehind {
                drawRect(P.tape)
                val fibre = Color.White.copy(alpha = 0.07f)
                var x = 0f
                val step = 6.dp.toPx()
                while (x < size.width) { drawLine(fibre, Offset(x, 0f), Offset(x + 2.dp.toPx(), size.height), 1.5.dp.toPx()); x += step }
            }
            .padding(start = 14.dp, end = 16.dp, top = 2.dp, bottom = 0.dp)
    ) {
        Text(text, style = style, color = P.tapeInk, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/**
 * The week counted the way you'd count it on paper: a pen mark per workout, every fifth struck
 * across the four before it; marks still to make are dotted in pencil up to [goal]. When the goal
 * is met a stamp-red line goes through them all, drawn on as it happens.
 */
@Composable
fun TallyMarks(done: Int, goal: Int, modifier: Modifier = Modifier, height: Dp = 30.dp) {
    val P = LocalPalette.current
    val total = maxOf(done, goal)
    val met = goal > 0 && done >= goal
    val strike = rememberPenStroke(met, delayMs = 200)
    val markGap = 9.dp
    val groupGap = 8.dp
    val groups = (total + 4) / 5
    val width = markGap * total + groupGap * groups + 6.dp
    Canvas(modifier.size(width, height)) {
        val gap = markGap.toPx()
        val pen = 2.4.dp.toPx()
        val top = size.height * 0.1f
        val bottom = size.height * 0.92f
        var x = 4.dp.toPx()
        var groupStart = x
        for (i in 0 until total) {
            val inGroup = i % 5
            if (inGroup == 0) groupStart = x
            val isDone = i < done
            if (inGroup == 4) {
                val a = Offset(groupStart - 3.dp.toPx(), bottom - size.height * 0.2f)
                val b = Offset(x - gap + 5.dp.toPx(), top + size.height * 0.22f)
                if (isDone) drawInk(inkPath(inkLine(a, b, 3), 1.dp.toPx(), 90 + i), P.pen, pen)
                else drawLine(P.textTertiary, a, b, 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())))
                x += groupGap.toPx()
                continue
            }
            val slant = (i % 3 - 1) * 1.dp.toPx()
            val a = Offset(x + slant, top)
            val b = Offset(x - slant, bottom)
            if (isDone) drawInk(inkPath(inkLine(a, b, 3), 1.dp.toPx(), 30 + i), P.pen, pen)
            else drawLine(P.textTertiary, a, b, 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())))
            x += gap
        }
        if (strike > 0f) {
            drawInk(inkPath(inkLine(Offset(0f, size.height * 0.78f), Offset(size.width, size.height * 0.24f), 4), 1.5.dp.toPx(), 7), P.stamp, pen, strike)
        }
    }
}

/**
 * Marks that play once per app session: a heading is written the first time you see it, not
 * every time a list scrolls it back into view or a tab is revisited.
 */
object FirstSight {
    private val seen = HashSet<String>()
    /** True the first time [key] is asked about this session. */
    fun claim(key: String): Boolean = seen.add(key)
}

/** 0 → 1 the first time [key] shows this session (a quick press, slightly springy); 1 after that. */
@Composable
fun rememberStickOn(key: String, delayMs: Int = 0): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val first = remember { FirstSight.claim(key) }
    val a = remember { Animatable(if (first) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!first) return@LaunchedEffect
        if (delayMs > 0) kotlinx.coroutines.delay(delayMs.toLong())
        a.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 420f, visibilityThreshold = 0.001f))
    }
    return a
}

/**
 * Handwriting written on: the words appear from their start to their end (right to left in
 * Hebrew), as a pen moves, the first time [key] shows this session.
 */
fun Modifier.writeOn(key: String, durationMs: Int = 520, delayMs: Int = 0): Modifier = composed {
    val first = remember { FirstSight.claim("write:$key") }
    val p = remember { Animatable(if (first) 0f else 1f) }
    LaunchedEffect(Unit) { if (first) p.animateTo(1f, tween(durationMs, delayMs, androidx.compose.animation.core.LinearOutSlowInEasing)) }
    drawWithContent {
        val v = p.value
        if (v >= 1f) drawContent()
        else if (v > 0f) {
            val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
            // A little past the glyphs at both ends so descenders and loops aren't cut.
            val pad = 8.dp.toPx()
            if (rtl) clipRect(left = size.width * (1f - v), top = -pad, right = size.width + pad, bottom = size.height + pad) { this@drawWithContent.drawContent() }
            else clipRect(left = -pad, top = -pad, right = size.width * v, bottom = size.height + pad) { this@drawWithContent.drawContent() }
        }
    }
}

/** A short note in the margin, in pen. */
@Composable
fun PenNote(text: String, modifier: Modifier = Modifier, color: Color = LocalPalette.current.pen, angle: Float = -2f) {
    Text(text, style = AppType.hand, color = color, modifier = modifier.graphicsLayer { rotationZ = angle })
}

/** A small "record" stamp beside a set or lift. */
@Composable
fun RecordStamp(modifier: Modifier = Modifier, pressKey: String? = null) = InkStamp(tr("PR"), modifier, angle = -9f, pressKey = pressKey)
