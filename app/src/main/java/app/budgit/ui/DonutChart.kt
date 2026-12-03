package app.budgit.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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

data class Slice(val label: String, val value: Long, val color: Color)

/**
 * Donut chart. Tap a slice to show its details in the middle; tap the hole to reset.
 * [centerText] gives (title, amount, percent) for a slice, or for the default view when null.
 */
@Composable
fun DonutChart(
    slices: List<Slice>,
    centerText: (Slice?) -> Triple<String, String, String>,
    modifier: Modifier = Modifier,
) {
    var selected by remember(slices) { mutableIntStateOf(-1) }
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    val gapDegrees = if (slices.size > 1) 1.5f else 0f

    Box(modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(slices) {
                    detectTapGestures { pos ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outer = min(cx, cy)
                        val stroke = outer * 0.34f
                        val dist = hypot(pos.x - cx, pos.y - cy)
                        if (dist < outer - stroke * 1.1f || dist > outer) {
                            selected = -1
                            return@detectTapGestures
                        }
                        // 0° at 12 o'clock, growing clockwise
                        var angle = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat() + 90f
                        if (angle < 0) angle += 360f
                        var start = 0f
                        slices.forEachIndexed { i, s ->
                            val sweep = s.value * 360f / total
                            if (angle >= start && angle < start + sweep) {
                                selected = if (selected == i) -1 else i
                                return@detectTapGestures
                            }
                            start += sweep
                        }
                    }
                },
        ) {
            val outer = size.minDimension / 2f
            val stroke = outer * 0.34f
            var start = -90f
            slices.forEachIndexed { i, s ->
                val sweep = s.value * 360f / total
                val isSel = i == selected
                val w = if (isSel) stroke * 1.12f else stroke
                val r = outer - w / 2f
                val drawSweep = (sweep - gapDegrees).coerceAtLeast(0.8f)
                drawArc(
                    color = if (selected == -1 || isSel) s.color else s.color.copy(alpha = 0.35f),
                    startAngle = start + gapDegrees / 2f,
                    sweepAngle = drawSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = w),
                )
                start += sweep
            }
        }

        val (title, amount, percent) = centerText(slices.getOrNull(selected))
        Column(
            Modifier.fillMaxWidth(0.55f).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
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
            Text(
                percent,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
