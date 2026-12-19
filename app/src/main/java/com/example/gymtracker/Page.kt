package com.example.gymtracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * PAGE — the layout of a notebook page, for the tabs that are your own log (Today, History,
 * Progress, Profile). A red margin line runs down the start side; the writing starts just past
 * it, and the margin holds what you'd jot there: numbers, dates, ticks, stamps. Headings are
 * written and underlined, totals sit at the foot of a section over a double rule, and what to do
 * next is a sticky note. These replace the template's parts: bold heading + "See all", rows of
 * number-over-label tiles, a centred icon over a title, a docked full-width bar.
 */

/** Where the red margin line runs, from the page's start edge. */
val MarginLine: Dp = 40.dp

/** Where the writing starts, a little past the margin line. */
val PageStart: Dp = 54.dp

val PageEnd: Dp = 20.dp

/** The notebook's red margin line down this page, on the start side (the right in Hebrew). */
fun Modifier.notebookMargin(at: Dp = MarginLine): Modifier = composed {
    val P = LocalPalette.current
    drawBehind {
        val x = if (layoutDirection == LayoutDirection.Rtl) size.width - at.toPx() else at.toPx()
        drawLine(P.margin, Offset(x, 0f), Offset(x, size.height), 1.3.dp.toPx())
    }
}

/**
 * Hangs this in the margin, left of the line (right in Hebrew), centred there: it takes no room
 * on the line it's in, so the writing beside it stays on the page's edge. For a page whose
 * content starts at [PageStart].
 */
fun Modifier.inMargin(maxWidth: Dp = MarginLine - 4.dp): Modifier = layout { measurable, _ ->
    val p = measurable.measure(Constraints(maxWidth = maxWidth.roundToPx()))
    // Placed by hand on each side: a zero-width node doesn't mirror the way a full-width one does.
    val reach = PageStart.roundToPx() - (MarginLine / 2).roundToPx()
    layout(0, p.height) {
        val x = if (layoutDirection == LayoutDirection.Rtl) reach - p.width / 2 else -reach - p.width / 2
        p.place(x, 0)
    }
}

/**
 * A section's heading, written by hand and underlined in pen. Its action, if any, is a note to
 * the side with an arrow, not a grey "See all".
 */
@Composable
fun PageHeading(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val P = LocalPalette.current
    Row(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
        // Written on the first time it shows this session, then underlined.
        val first = androidx.compose.runtime.remember { FirstSight.claim("heading:$title") }
        Text(
            title,
            style = AppType.handStrong.copy(fontSize = 24.sp, lineHeight = 28.sp),
            color = P.textPrimary,
            modifier = Modifier
                .writeOn("heading:$title")
                .inkUnderline(true, seed = title.hashCode(), width = 1.8.dp, fromStart = first, delayMs = 480)
        )
        Spacer(Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                "$action →",
                style = AppType.hand.copy(fontSize = 16.sp),
                color = P.pen,
                modifier = Modifier.clip(InkShapes.small).pressable(onClick = onAction).padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Totals at the foot of a section, as you'd add them up on paper: a rule over them, the figures
 * typed, what they count in pencil, and the double rule of a total under them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TotalsLine(items: List<Pair<String, String>>, modifier: Modifier = Modifier, label: String? = null) {
    val P = LocalPalette.current
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(P.textTertiary.copy(alpha = 0.6f)))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 5.dp), verticalAlignment = Alignment.Bottom) {
            if (label != null) Text(label, style = AppType.hand.copy(fontSize = 16.sp), color = P.textSecondary, modifier = Modifier.padding(end = 12.dp))
            FlowRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items.forEach { (value, what) ->
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(value, style = AppType.number.copy(fontSize = 19.sp, lineHeight = 22.sp), color = P.textPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text(what, style = AppType.caption, color = P.textSecondary, modifier = Modifier.padding(bottom = 2.dp))
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.2.dp).background(P.textPrimary))
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(1.2.dp).background(P.textPrimary))
    }
}

/** Sticky-note yellow, the same in both themes (a note is the colour it is), and the ink on it. */
private val StickyYellow = Color(0xFFF6E58D)
private val StickyYellowDark = Color(0xFFE3D27E)
val StickyInk = Color(0xFF1E2128)

/**
 * A sticky note stuck on the page, a little crooked, with a soft shadow where it lifts: what to
 * do next (Start, Resume). Text on it is [StickyInk] in both themes.
 */
@Composable
fun StickyNote(modifier: Modifier = Modifier, angle: Float = -1.5f, key: String = "sticky", content: @Composable ColumnScope.() -> Unit) {
    val P = LocalPalette.current
    // Stuck on the page: comes down from a little above, lifted (bigger shadow), and presses flat.
    val stick = rememberStickOn(key, delayMs = 250)
    Column(
        modifier
            .graphicsLayer {
                val s = stick.value
                rotationZ = angle - 4f * (1f - s)
                scaleX = 1.08f - 0.08f * s
                scaleY = 1.08f - 0.08f * s
                translationY = (1f - s) * -14.dp.toPx()
                alpha = (s * 2.5f).coerceAtMost(1f)
                shadowElevation = (8f + 14f * (1f - s)).dp.toPx()
                shape = InkShapes.small
                clip = true
            }
            .background(if (P.isDark) StickyYellowDark else StickyYellow)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        content = content
    )
}

/** The action on a sticky note: written in ink and underlined, with an arrow. */
@Composable
fun StickyAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(InkShapes.button)
            .background(StickyInk)
            .pressable(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("$text →", style = AppType.button, color = Color(0xFFF6E58D), textAlign = TextAlign.Center, maxLines = 1)
    }
}

/**
 * A line on a form: what it is, a dotted leader across to the entry, the entry. The front page of
 * a log book ("Workouts logged ........ 38") or a table of contents ("Training ........ ›").
 */
@Composable
fun LeaderRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    labelStyle: androidx.compose.ui.text.TextStyle = AppType.body,
    labelColor: Color = LocalPalette.current.textPrimary,
    valueStyle: androidx.compose.ui.text.TextStyle = AppType.number.copy(fontSize = 19.sp, lineHeight = 22.sp),
    valueColor: Color = LocalPalette.current.textPrimary,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val P = LocalPalette.current
    Column(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(pressedScale = 0.99f, onClick = onClick) else Modifier)
            .padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label, style = labelStyle, color = labelColor, maxLines = 1, modifier = Modifier.alignByBaseline())
            Box(
                Modifier.weight(1f).height(10.dp).padding(horizontal = 8.dp).drawBehind {
                    val y = size.height - 2.dp.toPx()
                    drawLine(
                        P.textTertiary, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(0.1f, 5.dp.toPx()))
                    )
                }.padding(bottom = 6.dp)
            )
            if (value != null) Text(value, style = valueStyle, color = valueColor, maxLines = 1, modifier = Modifier.alignByBaseline())
            trailing?.invoke()
        }
        if (subtitle != null) Text(subtitle, style = AppType.caption, color = P.textSecondary, modifier = Modifier.padding(top = 2.dp))
    }
}
