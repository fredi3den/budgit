package app.budgit

/** Common Swiss budget items offered on first start. Amounts are typical values to adjust. */
data class Template(
    val name: String,
    val hint: String,
    val amountCents: Long,
    val frequency: Frequency,
    val category: Category,
    val icon: String,
    val color: Long,
)

val SwissTemplates = listOf(
    Template("Rent", "Miete incl. Nebenkosten", 150_000, Frequency.MONTHLY, Category.FIXED, "home", 0xFFFF6B6B),
    Template("Health insurance", "Krankenkasse", 40_000, Frequency.MONTHLY, Category.FIXED, "health", 0xFF4ECDC4),
    Template("Public transport", "ÖV-Abo / Halbtax", 8_000, Frequency.MONTHLY, Category.FIXED, "train", 0xFF60A5FA),
    Template("Serafe", "Radio & TV fee", 33_500, Frequency.YEARLY, Category.FIXED, "subscriptions", 0xFFA78BFA),
    Template("Taxes", "Steuern", 600_000, Frequency.YEARLY, Category.FIXED, "tax", 0xFF94A3B8),
    Template("Household insurance", "Hausrat & Haftpflicht", 30_000, Frequency.YEARLY, Category.FIXED, "insurance", 0xFFFF9F68),
    Template("Electricity", "Strom", 9_000, Frequency.QUARTERLY, Category.FIXED, "power", 0xFFFFD93D),
    Template("Mobile phone", "Handy-Abo", 3_000, Frequency.MONTHLY, Category.FIXED, "phone", 0xFF2EC4B6),
    Template("Internet", "Internet & TV", 5_000, Frequency.MONTHLY, Category.FIXED, "internet", 0xFF6BCB77),
    Template("Groceries", "Lebensmittel", 60_000, Frequency.MONTHLY, Category.LIVING, "cart", 0xFF6BCB77),
    Template("Clothes", "Kleider", 10_000, Frequency.MONTHLY, Category.LIVING, "clothes", 0xFFF472B6),
    Template("Going out", "Restaurants & Ausgang", 20_000, Frequency.MONTHLY, Category.FUN, "food", 0xFFFF9F68),
    Template("Hobbies & fitness", "Sport, Hobbys", 8_000, Frequency.MONTHLY, Category.FUN, "fitness", 0xFFA78BFA),
    Template("Holidays", "Ferien", 250_000, Frequency.YEARLY, Category.FUN, "travel", 0xFF60A5FA),
)
