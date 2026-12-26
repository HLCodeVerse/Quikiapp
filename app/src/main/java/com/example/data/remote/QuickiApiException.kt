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
        "TIMEOUT" -> "Server timed out while waking up. Please try again in a moment."
        "NETWORK_RETRY" -> "Connection interrupted while refreshing session. Please try again."
        "SERVER_WAKING", "HTTP_502", "HTTP_503", "HTTP_504" -> "Server is starting up or temporarily busy. Please try again."
        "NO_INTERNET" -> "No internet connection. Check Wi-Fi or mobile data and retry."
        "NETWORK_ERROR" -> message.ifBlank { "Unable to reach Quiki server. Check your internet connection and retry." }
        else -> message.ifBlank { "Something went wrong (HTTP $httpStatus). Please try again." }
    }
}
