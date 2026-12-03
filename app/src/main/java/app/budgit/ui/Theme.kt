package app.budgit.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.budgit.R

// Brand palette
val Cream = Color(0xFFFAF7F2)
val Coral = Color(0xFFFF6B6B)
val CoralSoft = Color(0xFFFFE3E1)
val Mint = Color(0xFF4ECDC4)
val MintSoft = Color(0xFFDDF6F3)
val Sunny = Color(0xFFFFE66D)
val SunnySoft = Color(0xFFFFF6CC)
val Lavender = Color(0xFFA78BFA)
val Ink = Color(0xFF2B2522)
val InkSoft = Color(0xFF8C837D)
val Line = Color(0xFFEEE7DF)

private val Colors = lightColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = CoralSoft,
    onPrimaryContainer = Color(0xFF7A1F1F),
    secondary = Mint,
    onSecondary = Color.White,
    secondaryContainer = MintSoft,
    onSecondaryContainer = Color(0xFF0F4E49),
    tertiary = Sunny,
    onTertiary = Ink,
    tertiaryContainer = SunnySoft,
    onTertiaryContainer = Color(0xFF5A4A00),
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF3EEE8),
    onSurfaceVariant = InkSoft,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFF3EEE8),
    outline = Color(0xFFD9D0C7),
    outlineVariant = Line,
    error = Color(0xFFE5484D),
    onError = Color.White,
    errorContainer = Color(0xFFFFE1E1),
    onErrorContainer = Color(0xFF7A1616),
    inverseSurface = Ink,
    inverseOnSurface = Cream,
    inversePrimary = Color(0xFFFFB3AE),
)

val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black),
)

private fun TextStyle.nunito(weight: FontWeight, size: Int? = null, line: Int? = null) = copy(
    fontFamily = Nunito,
    fontWeight = weight,
    fontSize = size?.sp ?: fontSize,
    lineHeight = line?.sp ?: lineHeight,
    letterSpacing = 0.sp,
)

private val Base = Typography()
private val AppTypography = Typography(
    displayLarge = Base.displayLarge.nunito(FontWeight.Black),
    displayMedium = Base.displayMedium.nunito(FontWeight.Black),
    displaySmall = Base.displaySmall.nunito(FontWeight.Black),
    headlineLarge = Base.headlineLarge.nunito(FontWeight.Black, 32, 38),
    headlineMedium = Base.headlineMedium.nunito(FontWeight.ExtraBold, 28, 34),
    headlineSmall = Base.headlineSmall.nunito(FontWeight.ExtraBold, 24, 30),
    titleLarge = Base.titleLarge.nunito(FontWeight.ExtraBold, 20, 26),
    titleMedium = Base.titleMedium.nunito(FontWeight.ExtraBold, 16, 22),
    titleSmall = Base.titleSmall.nunito(FontWeight.Bold, 14, 20),
    bodyLarge = Base.bodyLarge.nunito(FontWeight.SemiBold),
    bodyMedium = Base.bodyMedium.nunito(FontWeight.SemiBold),
    bodySmall = Base.bodySmall.nunito(FontWeight.SemiBold),
    labelLarge = Base.labelLarge.nunito(FontWeight.ExtraBold),
    labelMedium = Base.labelMedium.nunito(FontWeight.Bold),
    labelSmall = Base.labelSmall.nunito(FontWeight.Bold),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Playful light theme: warm cream base with coral, mint and sunny yellow accents. */
@Composable
fun BudgitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = AppTypography, shapes = AppShapes, content = content)
}
