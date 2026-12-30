package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

/**
 * Formats numbers with Bangladeshi/Indian lakh & crore comma grouping (e.g. 1,25,000).
 */
fun formatIndianGrouping(value: Double, decimals: Int = 0): String {
    val safe = if (value.isFinite()) abs(value) else 0.0
    val pattern = if (decimals > 0) "0.${"0".repeat(decimals)}" else "0"
    val raw = DecimalFormat(pattern).format(safe)
    val parts = raw.split('.')
    val intPart = parts[0]
    val fracPart = if (parts.size > 1) ".${parts[1]}" else ""

    if (intPart.length <= 3) return "$intPart$fracPart"
    val lastThree = intPart.takeLast(3)
    val rest = intPart.dropLast(3)
    val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
    return "$grouped,$lastThree$fracPart"
}

fun formatBDT(amount: Double, showSign: Boolean = false, compact: Boolean = false): String {
    val safe = if (amount.isFinite()) amount else 0.0
    val absVal = abs(safe)
    val sign = when {
        safe < -0.004 -> "−"
        showSign && safe > 0.004 -> "+"
        else -> ""
    }

    if (compact) {
        if (absVal >= 10_000_000.0) {
            return "${sign}৳${String.format(Locale.US, "%.2f", absVal / 10_000_000.0)}Cr"
        }
        if (absVal >= 100_000.0) {
            return "${sign}৳${String.format(Locale.US, "%.1f", absVal / 100_000.0)}L"
        }
        if (absVal >= 1_000.0) {
            val k = absVal / 1_000.0
            val formattedK = if (abs(k - round(k)) < 0.05) {
                round(k).toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", k)
            }
            return "${sign}৳${formattedK}k"
        }
    }

    val hasFraction = abs(absVal - round(absVal)) > 0.004
    val formatted = if (hasFraction) {
        formatIndianGrouping(absVal, decimals = 2)
    } else {
        formatIndianGrouping(round(absVal), decimals = 0)
    }
    return "${sign}৳$formatted"
}

fun formatPlainAmountInput(amount: Double): String {
    if (!amount.isFinite() || amount == 0.0) return ""
    return if (abs(amount - round(amount)) < 0.005) {
        round(amount).toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
}

fun getLocalDateKey(date: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

fun getMonthPrefix(date: Date = Date()): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(date)

fun getDaysInCurrentMonth(date: Date = Date()): Int {
    val cal = Calendar.getInstance()
    cal.time = date
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

fun getTodayDayOfMonth(date: Date = Date()): Int {
    val cal = Calendar.getInstance()
    cal.time = date
    return cal.get(Calendar.DAY_OF_MONTH)
}

fun getCurrentIsoTimestamp(date: Date = Date()): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(date)

fun formatDisplayDate(dateKey: String): String {
    val todayKey = getLocalDateKey()
    if (dateKey == todayKey) return "Today"
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -1)
    if (dateKey == getLocalDateKey(cal.time)) return "Yesterday"
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)
        if (parsed != null) SimpleDateFormat("d MMM", Locale.ENGLISH).format(parsed) else dateKey
    } catch (_: Exception) {
        dateKey
    }
}

fun formatShortTime(iso: String): String {
    if (iso.isBlank()) return ""
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
    )
    for (p in patterns) {
        try {
            val d = SimpleDateFormat(p, Locale.US).parse(iso)
            if (d != null) return SimpleDateFormat("h:mm a", Locale.US).format(d)
        } catch (_: Exception) {
        }
    }
    return ""
}

fun formatMonthYear(date: Date = Date()): String =
    SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(date)

fun computeAutoDailyBudget(
    monthlyBudget: Double,
    monthlySavingsTarget: Double,
    date: Date = Date(),
): Double {
    val days = getDaysInCurrentMonth(date).coerceAtLeast(1)
    val spendable = max(0.0, monthlyBudget - monthlySavingsTarget)
    return round(spendable / days)
}

fun generateId(prefix: String): String =
    "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}"

fun daysAgoPair(daysAgo: Int, hour: Int, minute: Int): Pair<String, String> {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return getLocalDateKey(cal.time) to getCurrentIsoTimestamp(cal.time)
}
