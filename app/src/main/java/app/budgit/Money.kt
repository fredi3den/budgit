package app.budgit

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val moneyFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.ROOT).apply {
    groupingSeparator = '\''
    decimalSeparator = '.'
})

/** 600000 -> "6'000.00" */
fun formatCents(cents: Long): String = moneyFormat.format(BigDecimal(cents).movePointLeft(2))

fun formatMoney(cents: Long, currency: String): String =
    if (currency.isBlank()) formatCents(cents) else "$currency ${formatCents(cents)}"

/** Plain value for text fields: 600000 -> "6000", 1250 -> "12.50" */
fun centsToInput(cents: Long): String {
    if (cents == 0L) return ""
    val bd = BigDecimal(cents).movePointLeft(2)
    return if (cents % 100 == 0L) bd.setScale(0).toPlainString() else bd.toPlainString()
}

/** Accepts "6000", "6'000.50", "6 000,5". Returns null if not a valid non-negative amount. */
fun parseCents(text: String): Long? {
    val cleaned = text.trim().replace("'", "").replace(" ", "").replace(",", ".")
    if (cleaned.isEmpty()) return null
    return try {
        val v = BigDecimal(cleaned)
        if (v.signum() < 0) null else v.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
    } catch (_: Exception) {
        null
    }
}

fun formatPercent(part: Long, whole: Long): String =
    if (whole <= 0) "0 %" else String.format(Locale.ROOT, "%.1f %%", part * 100.0 / whole)
