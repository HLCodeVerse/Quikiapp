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

/**
 * Lightweight offline Indian postal PIN prefix lookup to catch city/PIN mismatches
 * (e.g., PIN 761108 is in Ganjam, Odisha — never Bengaluru).
 */
data class PinRegionInfo(
    val suggestedCity: String,
    val state: String,
    val validCityKeywords: List<String>
)

fun inferRegionFromPin(rawPin: String): PinRegionInfo? {
    val pin = rawPin.filter { it.isDigit() }
    if (pin.length < 3) return null
    val p3 = pin.take(3)
    val p2 = pin.take(2)
    return when {
        p3 == "761" || p3 == "760" -> PinRegionInfo("Ganjam", "Odisha", listOf("ganjam", "berhampur", "brahmapur", "asika", "aska", "chatrapur", "bhanjanagar", "hukumpeta", "odisha"))
        p3 == "751" || p3 == "752" -> PinRegionInfo("Bhubaneswar", "Odisha", listOf("bhubaneswar", "khordha", "puri", "odisha"))
        p3 == "753" -> PinRegionInfo("Cuttack", "Odisha", listOf("cuttack", "odisha"))
        p2 in listOf("75", "76", "77") -> PinRegionInfo("Bhubaneswar", "Odisha", listOf("odisha", "bhubaneswar", "cuttack", "ganjam", "rourkela", "sambalpur", "puri", "balasore", "berhampur"))
        p3 in listOf("560", "561", "562") -> PinRegionInfo("Bengaluru", "Karnataka", listOf("bengaluru", "bangalore", "karnataka"))
        p3 in listOf("380", "382") -> PinRegionInfo("Ahmedabad", "Gujarat", listOf("ahmedabad", "gandhinagar", "gujarat"))
        p3 in listOf("400", "401") -> PinRegionInfo("Mumbai", "Maharashtra", listOf("mumbai", "thane", "navi mumbai", "maharashtra"))
        p3 in listOf("411", "412") -> PinRegionInfo("Pune", "Maharashtra", listOf("pune", "pimpri", "maharashtra"))
        p3 == "110" -> PinRegionInfo("New Delhi", "Delhi", listOf("delhi", "new delhi"))
        p3 == "500" -> PinRegionInfo("Hyderabad", "Telangana", listOf("hyderabad", "secunderabad", "telangana"))
        p3 == "600" -> PinRegionInfo("Chennai", "Tamil Nadu", listOf("chennai", "madras", "tamil nadu"))
        p3 == "700" -> PinRegionInfo("Kolkata", "West Bengal", listOf("kolkata", "calcutta", "howrah", "west bengal"))
        else -> null
    }
}

/**
 * Returns an error message when [city] clearly conflicts with the 6-digit Indian [pin],
 * or null if valid or region is unknown.
 */
fun validateCityForPin(city: String, pin: String): String? {
    val cleanPin = pin.filter { it.isDigit() }
    if (cleanPin.length != 6) return "Enter a valid 6-digit PIN code."
    val cleanCity = city.trim()
    if (cleanCity.isBlank()) return "Enter your city or town."
    val info = inferRegionFromPin(cleanPin) ?: return null
    val cityLower = cleanCity.lowercase(Locale.US)
    val matches = info.validCityKeywords.any { cityLower.contains(it) }
    return if (matches) {
        null
    } else {
        "PIN $cleanPin belongs to ${info.suggestedCity}, ${info.state} — not $cleanCity."
    }
}

