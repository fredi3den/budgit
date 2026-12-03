package app.budgit.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import app.budgit.Category

/** Icons the user can pick for a budget or goal, stored by key. */
val PickableIcons: List<Pair<String, ImageVector>> = listOf(
    "home" to Icons.Filled.Home,
    "cart" to Icons.Filled.ShoppingCart,
    "food" to Icons.Filled.Restaurant,
    "car" to Icons.Filled.DirectionsCar,
    "fuel" to Icons.Filled.LocalGasStation,
    "train" to Icons.Filled.Train,
    "health" to Icons.Filled.Favorite,
    "doctor" to Icons.Filled.LocalHospital,
    "insurance" to Icons.Filled.Shield,
    "internet" to Icons.Filled.Wifi,
    "phone" to Icons.Filled.PhoneAndroid,
    "power" to Icons.Filled.Lightbulb,
    "bolt" to Icons.Filled.Bolt,
    "water" to Icons.Filled.WaterDrop,
    "subscriptions" to Icons.Filled.Subscriptions,
    "movie" to Icons.Filled.Movie,
    "games" to Icons.Filled.SportsEsports,
    "fitness" to Icons.Filled.FitnessCenter,
    "clothes" to Icons.Filled.Checkroom,
    "school" to Icons.Filled.School,
    "child" to Icons.Filled.ChildCare,
    "pets" to Icons.Filled.Pets,
    "gift" to Icons.Filled.CardGiftcard,
    "party" to Icons.Filled.Celebration,
    "travel" to Icons.Filled.Flight,
    "beach" to Icons.Filled.BeachAccess,
    "laptop" to Icons.Filled.Laptop,
    "tools" to Icons.Filled.Build,
    "tax" to Icons.Filled.AccountBalance,
    "bill" to Icons.Filled.Receipt,
    "savings" to Icons.Filled.Savings,
    "other" to Icons.Filled.MoreHoriz,
)

private val iconMap = PickableIcons.toMap()

fun iconFor(key: String): ImageVector = iconMap[key] ?: Icons.Filled.MoreHoriz

/** Playful colors the user can pick, as ARGB. */
val PickableColors: List<Long> = listOf(
    0xFFFF6B6B, // coral
    0xFF4ECDC4, // mint
    0xFFFFD93D, // sunny
    0xFFA78BFA, // lavender
    0xFF60A5FA, // sky
    0xFFFF9F68, // peach
    0xFFF472B6, // pink
    0xFF6BCB77, // green
    0xFF2EC4B6, // teal
    0xFFFB923C, // orange
    0xFFC08457, // caramel
    0xFF94A3B8, // slate
)

val NotBudgetedColor = Color(0xFFFFE66D)
val SavingsColor = Color(0xFF4ECDC4)

/** Text/icon color that reads well on top of [background]. */
fun contentOn(background: Color): Color = if (background.luminance() > 0.55f) Ink else Color.White

fun categoryColor(c: Category): Color = when (c) {
    Category.FIXED -> Coral
    Category.LIVING -> Mint
    Category.FUN -> Color(0xFFFFC93C)
    Category.OTHER -> Lavender
}

fun categoryIcon(c: Category): ImageVector = when (c) {
    Category.FIXED -> Icons.Filled.Home
    Category.LIVING -> Icons.Filled.ShoppingCart
    Category.FUN -> Icons.Filled.Celebration
    Category.OTHER -> Icons.Filled.MoreHoriz
}

/** First palette color not used yet, so new items get distinct colors. */
fun nextColor(used: List<Long>): Long =
    PickableColors.firstOrNull { it !in used } ?: PickableColors[used.size % PickableColors.size]
