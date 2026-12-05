package com.cortex.ui.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.launch

private const val DAY_MILLIS = 86_400_000L

// render at most 60 groups (300 days); the caption carries the rest
private const val MAX_GROUPS = 60

private val TallyGold = Color(0xFFFFC857)

private val STROKE = 2.5.dp
private val GAP = 6.dp
private val GROUP_GAP = 10.dp
private val ROW_HEIGHT = 20.dp
private val ROW_GAP = 10.dp
private val V_PAD = 10.dp

@Composable
internal fun TallySection(
    targetDays: Long?,
    elapsedMillis: Long,
    onClick: () -> Unit,
) {
    if (targetDays == null) {
        Text(
            text = "SET A TARGET",
            color = CortexMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(12.dp)
                .semantics { contentDescription = "Set a target" },
        )
        return
    }

    val elapsedDays = elapsedMillis / DAY_MILLIS
    val reached = elapsedDays.coerceIn(0L, targetDays)
    val done = reached >= targetDays
    val intoDay = elapsedMillis % DAY_MILLIS
    val dayFraction = intoDay / DAY_MILLIS.toFloat()
    val toNextMillis = DAY_MILLIS - intoDay
    val shownMarks = minOf(targetDays, MAX_GROUPS * 5L).toInt()
    val shownReached = minOf(reached, shownMarks.toLong()).toInt()

    // count-up reveal on open; draw-in + burst when a day ticks over while watching
    val reveal = remember { Animatable(0f) }
    val burst = remember { Animatable(1f) }
    val lastReached = remember { mutableIntStateOf(-1) }
    LaunchedEffect(shownReached) {
        val previous = lastReached.intValue
        lastReached.intValue = shownReached
        when {
            previous < 0 -> reveal.animateTo(
                targetValue = shownReached.toFloat(),
                animationSpec = tween(
                    durationMillis = (500 + 35 * shownReached).coerceAtMost(1800),
                    easing = FastOutSlowInEasing,
                ),
            )
            shownReached > previous -> {
                reveal.snapTo(previous.toFloat())
                launch {
                    reveal.animateTo(shownReached.toFloat(), tween(700, easing = FastOutSlowInEasing))
                }
                if (shownReached - previous == 1) {
                    burst.snapTo(0f)
                    burst.animateTo(1f, tween(1800, easing = LinearOutSlowInEasing))
                }
            }
            else -> reveal.snapTo(shownReached.toFloat())
        }
    }

    val transition = rememberInfiniteTransition(label = "tally")
    val pulse by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 5600, easing = LinearEasing)),
        label = "shimmer",
    )
    val ember by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ember",
    )
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 4200, easing = LinearEasing)),
        label = "twinkle",
    )

    val hoursToNext = (toNextMillis + 3_599_999L) / 3_600_000L
    val description = if (done) {
        "Target reached: $targetDays days. Tap to change target."
    } else {
        "$reached of $targetDays days. Next mark in about $hoursToNext " +
            (if (hoursToNext == 1L) "hour" else "hours") + ". Tap to change target."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val groupWidth = STROKE * 4 + GAP * 3
            val perRow = max(1, ((maxWidth + GROUP_GAP) / (groupWidth + GROUP_GAP)).toInt())
            val groups = (shownMarks + 4) / 5
            val rows = (groups + perRow - 1) / perRow
            val canvasHeight = ROW_HEIGHT * rows + ROW_GAP * (rows - 1) + V_PAD * 2

            Canvas(modifier = Modifier.fillMaxWidth().height(canvasHeight)) {
                val geometry = TallyGeometry(
                    width = size.width,
                    stroke = STROKE.toPx(),
                    gap = GAP.toPx(),
                    groupGap = GROUP_GAP.toPx(),
                    rowHeight = ROW_HEIGHT.toPx(),
                    rowGap = ROW_GAP.toPx(),
                    top = V_PAD.toPx(),
                    perRow = perRow,
                    groups = groups,
                )
                drawTally(
                    geometry = geometry,
                    shownMarks = shownMarks,
                    reached = shownReached,
                    done = done,
                    reveal = reveal.value,
                    dayFraction = dayFraction,
                    glow = if (done) 1f else pulse,
                    shimmer = shimmer,
                    ember = ember,
                    twinkle = twinkle,
                    burst = burst.value,
                )
            }
        }
    }
}

private class TallyGeometry(
    val width: Float,
    val stroke: Float,
    val gap: Float,
    val groupGap: Float,
    val rowHeight: Float,
    val rowGap: Float,
    val top: Float,
    val perRow: Int,
    val groups: Int,
) {
    private val groupWidth = stroke * 4 + gap * 3

    /** Start (bottom / bottom-left) and end (top / top-right) of mark [i]. */
    fun ends(i: Int): Pair<Offset, Offset> {
        val group = i / 5
        val slot = i % 5
        val row = group / perRow
        val col = group % perRow
        val inRow = minOf(perRow, groups - row * perRow)
        val rowWidth = inRow * groupWidth + (inRow - 1) * groupGap
        val left = (width - rowWidth) / 2f + col * (groupWidth + groupGap)
        val rowTop = top + row * (rowHeight + rowGap)
        val bottom = rowTop + rowHeight
        // deterministic wobble so the marks look scratched by hand
        val j1 = jitter(i, 1)
        val j2 = jitter(i, 2)
        val j3 = jitter(i, 3)
        return if (slot < 4) {
            val x = left + stroke / 2f + slot * (stroke + gap)
            Offset(x - j1 * stroke * 0.3f, bottom - j2 * stroke * 0.4f) to
                Offset(x + j1 * stroke * 0.6f, rowTop + j3 * stroke * 0.6f)
        } else {
            Offset(left - stroke * 1.2f, bottom - stroke * (0.8f + 0.4f * j1)) to
                Offset(left + groupWidth + stroke * 1.2f, rowTop + stroke * (0.8f + 0.4f * j2))
        }
    }
}

private fun DrawScope.drawTally(
    geometry: TallyGeometry,
    shownMarks: Int,
    reached: Int,
    done: Boolean,
    reveal: Float,
    dayFraction: Float,
    glow: Float,
    shimmer: Float,
    ember: Float,
    twinkle: Float,
    burst: Float,
) {
    val stroke = geometry.stroke
    val base = if (done) TallyGold else CortexAccent
    val burstIndex = if (burst < 1f && reached > 0) reached - 1 else -1
    val inProgress = if (!done && reached < shownMarks && reveal >= reached - 0.001f) reached else -1

    // shimmer band sweeps across earned marks during the first 60% of each cycle, then rests
    val sweep = shimmer / 0.6f
    val band = if (sweep <= 1f) sweep * (reached + 8) - 4 else Float.NaN

    // placeholders first so glows from earned marks sit on top
    for (i in 0 until shownMarks) {
        val (start, end) = geometry.ends(i)
        drawLine(
            color = base.copy(alpha = 0.14f),
            start = start,
            end = end,
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }

    for (i in 0 until reached) {
        val progress = (reveal - i).coerceIn(0f, 1f)
        if (progress <= 0f) continue
        val (start, end) = geometry.ends(i)
        val tip = lerp(start, end, progress)
        val boost = if (band.isNaN()) 0f else (1f - abs(i - band) / 2.5f).coerceAtLeast(0f)
        val flash = if (i == burstIndex) (1f - burst) else 0f
        val intensity = glow + boost * 1.4f + flash * 2.5f
        val core = lerp(base, Color.White, (boost * 0.65f + flash * 0.8f).coerceAtMost(1f))
        glowLine(start, tip, stroke, core, base, intensity)
        // fresh stroke being drawn in gets a hot tip
        if (progress < 1f) {
            drawCircle(Color.White.copy(alpha = 0.9f), radius = stroke * 0.9f, center = tip)
        }
    }

    if (inProgress >= 0) {
        val (start, end) = geometry.ends(inProgress)
        val tip = lerp(start, end, dayFraction.coerceIn(0.02f, 1f))
        glowLine(start, tip, stroke, base.copy(alpha = 0.6f), base, 0.45f + 0.35f * ember)
        drawCircle(base.copy(alpha = 0.12f + 0.12f * ember), radius = stroke * (3.2f + 1.6f * ember), center = tip)
        drawCircle(base.copy(alpha = 0.35f + 0.25f * ember), radius = stroke * 1.6f, center = tip)
        drawCircle(Color.White.copy(alpha = 0.75f + 0.25f * ember), radius = stroke * 0.7f, center = tip)
    }

    if (burstIndex >= 0) {
        val (start, end) = geometry.ends(burstIndex)
        drawBurst(center = lerp(start, end, 0.5f), t = burst, color = base, seed = burstIndex)
    }

    if (done) {
        for (i in 0 until reached) {
            if (jitter(i, 7) < 0.2f || reveal < i + 1) continue
            val phase = (twinkle + (jitter(i, 9) + 1f) / 2f) % 1f
            val bright = sin(phase * PI).toFloat().pow(12)
            if (bright < 0.02f) continue
            drawSparkle(center = geometry.ends(i).second, size = stroke * 2.6f * bright, alpha = bright)
        }
    }
}

private fun DrawScope.glowLine(
    start: Offset,
    end: Offset,
    stroke: Float,
    core: Color,
    halo: Color,
    intensity: Float,
) {
    drawLine(halo.copy(alpha = (0.07f * intensity).coerceAtMost(1f)), start, end, stroke * 6f, StrokeCap.Round)
    drawLine(halo.copy(alpha = (0.18f * intensity).coerceAtMost(1f)), start, end, stroke * 3f, StrokeCap.Round)
    drawLine(core, start, end, stroke, StrokeCap.Round)
}

private fun DrawScope.drawBurst(center: Offset, t: Float, color: Color, seed: Int) {
    val fade = 1f - t
    val reach = 34.dp.toPx()
    drawCircle(
        color = color.copy(alpha = 0.6f * fade),
        radius = reach * (0.15f + 0.85f * t),
        center = center,
        style = Stroke(width = 2.dp.toPx() * fade + 0.5f),
    )
    drawCircle(color = Color.White.copy(alpha = 0.35f * fade * fade), radius = reach * 0.5f * t + 4f, center = center)
    repeat(14) { k ->
        val angle = (k / 14f + jitter(seed * 31 + k, 5) * 0.03f) * 2f * PI.toFloat()
        val distance = reach * t * (0.75f + 0.35f * (jitter(seed * 31 + k, 6) + 1f) / 2f)
        val p = center + Offset(cos(angle) * distance, sin(angle) * distance)
        drawCircle(
            color = lerp(Color.White, color, t).copy(alpha = fade),
            radius = 2.2.dp.toPx() * fade + 0.5f,
            center = p,
        )
    }
}

private fun DrawScope.drawSparkle(center: Offset, size: Float, alpha: Float) {
    val color = Color.White.copy(alpha = alpha)
    val width = (size / 5f).coerceAtLeast(1f)
    drawLine(color, center - Offset(size, 0f), center + Offset(size, 0f), width, StrokeCap.Round)
    drawLine(color, center - Offset(0f, size), center + Offset(0f, size), width, StrokeCap.Round)
    drawCircle(TallyGold.copy(alpha = 0.3f * alpha), radius = size * 0.8f, center = center)
}

/** Stable pseudo-random value in [-1, 1] for mark [i]. */
private fun jitter(i: Int, salt: Int): Float {
    var h = i * 374_761_393 + salt * 668_265_263
    h = (h xor (h ushr 13)) * 1_274_126_177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65_535f * 2f - 1f
}
