package app.budgit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

/** [id] must be unique; it keeps a slice's animation when the list changes. */
data class Slice(val id: String, val label: String, val value: Long, val color: Color)

private class AnimatedSlice(val slice: Slice, val fraction: Float, val selected: Float)

/**
 * Animated donut chart. Slices sweep in on first show and resize smoothly when values change.
 * Tap a slice to show its details in the middle; tap the hole or the same slice to reset.
 * [centerText] gives (title, amount, percent) for a slice, or for the default view when null.
 */
@Composable
fun DonutChart(
    slices: List<Slice>,
    centerText: (Slice?) -> Triple<String, String, String>,
    modifier: Modifier = Modifier,
) {
    var selectedId by remember { mutableStateOf<String?>(null) }
    // Ignore a selection whose slice was removed.
    val shownId = selectedId?.takeIf { id -> slices.any { it.id == id } }
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val animated = slices.map { s ->
        key(s.id) {
            val target = s.value.toFloat() / total
            val fraction = remember { Animatable(0f) }
            LaunchedEffect(target) {
                fraction.animateTo(target, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessVeryLow))
            }
            val sel by animateFloatAsState(
                if (s.id == shownId) 1f else 0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "selected",
            )
            AnimatedSlice(s, fraction.value, sel)
        }
    }
    val dim by animateFloatAsState(if (shownId == null) 0f else 1f, tween(250), label = "dim")
    val currentSlices by rememberUpdatedState(slices)

    Box(modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val list = currentSlices
                        val sum = list.sumOf { it.value }.coerceAtLeast(1)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outer = min(cx, cy)
                        val stroke = outer * 0.26f
                        val dist = hypot(pos.x - cx, pos.y - cy)
                        if (dist < outer - stroke * 1.6f || dist > outer) {
                            selectedId = null
                            return@detectTapGestures
                        }
                        // 0° at 12 o'clock, growing clockwise
                        var angle = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat() + 90f
                        if (angle < 0) angle += 360f
                        var start = 0f
                        for (s in list) {
                            val sweep = s.value * 360f / sum
                            if (angle >= start && angle < start + sweep) {
                                selectedId = if (selectedId == s.id) null else s.id
                                return@detectTapGestures
                            }
                            start += sweep
                        }
                    }
                },
        ) {
            val outer = size.minDimension / 2f
            val stroke = outer * 0.26f
            val baseR = outer - stroke * 0.65f
            val gap = if (animated.size > 1) 2f else 0f

            // faint track behind the slices
            drawCircle(trackColor, radius = baseR, style = Stroke(width = stroke * 0.5f))

            var start = -90f
            animated.forEach { a ->
                val sweep = a.fraction * 360f
                val w = stroke * (1f + 0.25f * a.selected)
                val r = baseR + stroke * 0.12f * a.selected
                val drawSweep = sweep - gap
                if (drawSweep > 0.2f) {
                    val alpha = 1f - 0.6f * dim * (1f - a.selected)
                    drawArc(
                        color = a.slice.color.copy(alpha = alpha),
                        startAngle = start + gap / 2f,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2, r * 2),
                        style = Stroke(width = w),
                    )
                }
                start += sweep
            }
        }

        AnimatedContent(
            targetState = shownId,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(220, delayMillis = 60), initialScale = 0.9f))
                    .togetherWith(fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.9f))
            },
            label = "center",
        ) { id ->
            val (title, amount, percent) = centerText(slices.firstOrNull { it.id == id })
            Column(
                Modifier.fillMaxWidth(0.55f).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    amount,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
                if (percent.isNotEmpty()) {
                    Text(
                        percent,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
