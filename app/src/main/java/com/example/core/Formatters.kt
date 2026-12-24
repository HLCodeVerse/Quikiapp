package com.example.core

import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val inrLocale = Locale.forLanguageTag("en-IN")

fun formatRupees(amount: Int): String {
    val nf = NumberFormat.getIntegerInstance(inrLocale)
    return "₹${nf.format(amount)}"
}

fun formatRupees(amount: Long): String = formatRupees(amount.toInt())

fun formatTimestampShort(timestamp: Timestamp?): String {
    val date = (timestamp ?: return "Just now").toDate()
    val fmt = SimpleDateFormat("dd MMM, h:mm a", inrLocale)
    return fmt.format(date)
}

fun formatDateHeader(timestamp: Timestamp?): String {
    val date = (timestamp ?: return "Today").toDate()
    val fmt = SimpleDateFormat("EEE, dd MMM yyyy", inrLocale)
    return fmt.format(date)
}

data class BookingDateOption(
    val dateKey: String,
    val dayShort: String,
    val dayNumber: String,
    val fullLabel: String
)

fun nextBookingDates(count: Int = 7): List<BookingDateOption> {
    val cal = Calendar.getInstance()
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", inrLocale)
    val numFmt = SimpleDateFormat("dd", inrLocale)
    val fullFmt = SimpleDateFormat("EEE, dd MMM", inrLocale)
    return List(count) { idx ->
        val date = cal.time
        val option = BookingDateOption(
            dateKey = keyFmt.format(date),
            dayShort = if (idx == 0) "Today" else if (idx == 1) "Tmrw" else dayFmt.format(date),
            dayNumber = numFmt.format(date),
            fullLabel = if (idx == 0) "Today, ${SimpleDateFormat("dd MMM", inrLocale).format(date)}"
            else fullFmt.format(date)
        )
        cal.add(Calendar.DAY_OF_YEAR, 1)
        option
    }
}

fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun generateOtp4(): String = (1000..9999).random().toString()

fun safeSlotKey(slotLabel: String): String =
    slotLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(20)

fun formatRelativeMinutes(changedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (changedAtMs <= 0L) return "Just now"
    val diffSec = ((nowMs - changedAtMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "${diffSec}s ago"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        else -> SimpleDateFormat("h:mm a", inrLocale).format(Date(changedAtMs))
    }
}

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun buildReferralCode(uid: String): String {
    val clean = uid.filter { it.isLetterOrDigit() }.uppercase(Locale.US)
    val suffix = if (clean.length >= 6) clean.takeLast(6) else clean.padEnd(6, 'X')
    return "QUICKI$suffix"
}
