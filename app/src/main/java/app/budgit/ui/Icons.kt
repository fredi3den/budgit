package app.budgit.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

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

/** Colors the user can pick, as ARGB. */
val PickableColors: List<Long> = listOf(
    0xFFE57373, // red
    0xFF64B5F6, // blue
    0xFF81C784, // green
    0xFFBA68C8, // purple
    0xFFFF8A65, // orange
    0xFF4DB6AC, // teal
    0xFFF06292, // pink
    0xFF9575CD, // violet
    0xFF4FC3F7, // light blue
    0xFFAED581, // lime
    0xFFA1887F, // brown
    0xFF90A4AE, // grey
)

val NotBudgetedColor = Color(0xFFFFD54F)
val SavingsColor = Color(0xFF7986CB)

/** First palette color not used yet, so new items get distinct colors. */
fun nextColor(used: List<Long>): Long =
    PickableColors.firstOrNull { it !in used } ?: PickableColors[used.size % PickableColors.size]
