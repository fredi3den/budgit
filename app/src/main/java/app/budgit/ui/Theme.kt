package app.budgit.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF6E5676),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF7D8FF),
    secondaryContainer = Color(0xFFF2DAEF),
    background = Color(0xFFFFF7FA),
    surface = Color(0xFFFFF7FA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFDABDE2),
    primaryContainer = Color(0xFF553F5D),
    secondaryContainer = Color(0xFF52414F),
)

/** Follows the phone's light/dark mode and, on Android 12+, its wallpaper colors. */
@Composable
fun BudgitTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
