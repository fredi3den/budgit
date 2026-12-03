package app.budgit.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

private class Piece(
    val x: Float,        // start x, fraction of width
    val vx: Float,       // horizontal drift, fraction of width per second
    val vy: Float,       // upward launch speed, fraction of height per second
    val delay: Float,    // seconds
    val spin: Float,     // degrees per second
    val wobble: Float,
    val w: Float,
    val h: Float,
    val color: Color,
    val round: Boolean,
)

private val ConfettiColors = listOf(Coral, Mint, Sunny, Lavender, Color(0xFF60A5FA), Color(0xFFFF9F68), Color(0xFFF472B6))
private const val DURATION_S = 3.2f

/** A burst of confetti from the bottom of the screen. Plays again each time [trigger] changes (0 = nothing). */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger == 0) return
    val pieces = remember(trigger) {
        val r = Random(trigger * 7919)
        List(140) {
            Piece(
                x = 0.1f + r.nextFloat() * 0.8f,
                vx = (r.nextFloat() - 0.5f) * 0.6f,
                vy = 1.0f + r.nextFloat() * 0.6f,
                delay = r.nextFloat() * 0.35f,
                spin = (r.nextFloat() - 0.5f) * 720f,
                wobble = r.nextFloat() * 6f,
                w = 6f + r.nextFloat() * 6f,
                h = 10f + r.nextFloat() * 8f,
                color = ConfettiColors[r.nextInt(ConfettiColors.size)],
                round = r.nextFloat() < 0.3f,
            )
        }
    }
    val time = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        time.animateTo(DURATION_S, tween((DURATION_S * 1000).toInt(), easing = LinearEasing))
    }
    Canvas(modifier.fillMaxSize()) {
        val t0 = time.value
        if (t0 >= DURATION_S) return@Canvas
        val gravity = 1.4f // fraction of height per s²
        val density = density
        pieces.forEach { p ->
            val t = t0 - p.delay
            if (t <= 0f) return@forEach
            // Launched upward from the bottom, then falling back down.
            val yFrac = 1.05f - p.vy * t + 0.5f * gravity * t * t
            val xFrac = p.x + p.vx * t + sin((t * p.wobble).toDouble()).toFloat() * 0.02f
            val fade = ((DURATION_S - t0) / 0.6f).coerceIn(0f, 1f)
            val center = Offset(xFrac * size.width, yFrac * size.height)
            val w = p.w * density
            val h = p.h * density
            rotate(p.spin * t, pivot = center) {
                if (p.round) {
                    drawCircle(p.color.copy(alpha = fade), radius = w / 2, center = center)
                } else {
                    drawRect(
                        p.color.copy(alpha = fade),
                        topLeft = Offset(center.x - w / 2, center.y - h / 2),
                        size = Size(w, h),
                    )
                }
            }
        }
    }
}
