package app.budgit.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.budgit.formatMoney

/** Counts smoothly from the previous value to [target] (exact at the end, no float rounding). */
@Composable
fun animatedCents(target: Long, durationMs: Int = 700): Long {
    var from by remember { mutableLongStateOf(target) }
    var to by remember { mutableLongStateOf(target) }
    val fraction = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (target == to) return@LaunchedEffect
        from = from + ((to - from) * fraction.value).toLong()
        to = target
        fraction.snapTo(0f)
        fraction.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
    }
    return from + ((to - from) * fraction.value).toLong()
}

@Composable
fun AnimatedMoney(
    cents: Long,
    currency: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    alignEnd: Boolean = false,
) {
    Text(
        formatMoney(animatedCents(cents), currency),
        modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        textAlign = if (alignEnd) TextAlign.End else null,
    )
}

/** Slightly shrinks a card while it is pressed. */
@Composable
fun Modifier.pressScale(source: InteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pressScale",
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}
