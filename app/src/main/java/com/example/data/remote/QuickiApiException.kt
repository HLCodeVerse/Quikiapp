package com.example.data.remote

class QuickiApiException(
    val httpStatus: Int,
    val code: String,
    override val message: String,
    val requestId: String? = null
) : Exception(message) {

    fun toUserFriendlyMessage(): String = when (code.uppercase()) {
        "VALIDATION_ERROR" -> message.ifBlank { "Please check the entered details and try again." }
        "INVALID_SIGNATURE" -> "Payment signature verification failed. Please contact support if money was debited."
        "FORBIDDEN", "MFA_REQUIRED" -> "You do not have permission to perform this action."
        "NOT_FOUND" -> message.ifBlank { "The requested item could not be found." }
        "CONFLICT" -> message.ifBlank { "This action conflicts with the current status. Please refresh and try again." }
        "STORE_CLOSED" -> "This store is currently closed or outside operating hours."
        "ITEM_NOT_SERVED_NOW" -> "One or more items in your cart are outside their serving window right now."
        "ADDON_SELECTION_INVALID" -> "Please review required add-ons or selection limits for your item."
        "NOT_SERVICEABLE", "OUT_OF_RANGE" -> "Selected location is outside the 2 km store delivery or provider service radius."
        "INSUFFICIENT_STOCK" -> "Some items went out of stock. Please update item quantities and try again."
        "INSUFFICIENT_BALANCE" -> "Insufficient Quiki Wallet balance for this order."
        "COINS_LOCKED" -> message.ifBlank { "Quiki Coins can be redeemed after completing 5 delivered orders." }
        "SLOT_TAKEN" -> "That time slot was just booked. Please pick another slot."
        "OTP_LOCKED" -> "Too many incorrect OTP attempts. Please wait a few minutes and request a new OTP."
        "RATE_LIMITED" -> "Too many attempts. Please wait a moment and try again."
        "UNAUTHENTICATED", "UNAUTHORIZED" -> "Your session has expired. Please sign in again."
        "MAINTENANCE", "SERVICE_PAUSED" -> message.ifBlank { "Quiki is briefly paused for maintenance. Please try again shortly." }
        "GATEWAY_NOT_CONFIGURED" -> "Online payment gateway is currently unavailable. Please choose Wallet or Pay on Delivery."
        "TICKET_CLOSED" -> "This support ticket is closed. Reopen it to send a new message."
        "REFUND_EXCEEDS_CAPTURED" -> "Refund amount exceeds the remaining refundable payment balance."
        "MAKER_CHECKER_VIOLATION" -> "This action requires approval from another team member."
        "COOLING_OFF_ACTIVE" -> "Bank account is within the 24-hour security cooling-off window."
        "TIMEOUT" -> "Quiki took too long to respond. Please retry in a moment."
        "NETWORK_RETRY" -> "Connection interrupted while refreshing session. Please try again."
        "SERVER_WAKING", "HTTP_502", "HTTP_503", "HTTP_504" -> "Quiki is temporarily unavailable or starting up. Please try again shortly."
        "NO_INTERNET" -> "No network connection is available. Check Wi-Fi or mobile data and retry."
        "NETWORK_ERROR" -> message.ifBlank { "Couldn't reach Quiki. Check your connection or try again shortly." }
        else -> when (httpStatus) {
            400, 422 -> message.ifUseful() ?: "Please review the details and try again."
            401 -> "Your session may have expired. Sign in again and retry."
            403 -> message.ifUseful() ?: "You don't have permission to perform this action."
            404 -> message.ifUseful() ?: "This item is no longer available. Refresh and try again."
            408 -> "Quiki took too long to respond. Check the latest status before retrying."
            409 -> message.ifUseful() ?: "This has changed on the server. Refresh and try again."
            429 -> "Too many requests. Wait a moment, then try again."
            in 500..599 -> "Quiki is temporarily unavailable. Please try again shortly."
            else -> message.ifUseful() ?: "Something went wrong. Please try again."
        }
    }

    private fun String?.ifUseful(): String? = this
        ?.takeIf { it.isNotBlank() && !it.startsWith("Request failed", ignoreCase = true) }
}
