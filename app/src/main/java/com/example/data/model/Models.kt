package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class Vertical(val label: String) {
    FOOD("Food"),
    GROCERY("Grocery"),
    SERVICES("Services")
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Placed", 0),
    ACCEPTED("Accepted", 1),
    PREPARING("Preparing", 2),
    PICKED_UP("Picked Up", 3),
    DELIVERED("Delivered", 4),
    CANCELLED("Cancelled", -1);

    val active: Boolean get() = this != DELIVERED && this != CANCELLED
    fun nextDemoStatus(): OrderStatus? = when (this) {
        PLACED -> ACCEPTED
        ACCEPTED -> PREPARING
        PREPARING -> PICKED_UP
        PICKED_UP -> DELIVERED
        else -> null
    }
}

enum class BookingStatus(val label: String, val stepIndex: Int) {
    REQUESTED("Requested", 0),
    CONFIRMED("Confirmed", 1),
    IN_PROGRESS("In Progress", 2),
    COMPLETED("Completed", 3),
    CANCELLED("Cancelled", -1);

    val active: Boolean get() = this != COMPLETED && this != CANCELLED
    fun nextDemoStatus(): BookingStatus? = when (this) {
        REQUESTED -> CONFIRMED
        CONFIRMED -> IN_PROGRESS
        IN_PROGRESS -> COMPLETED
        else -> null
    }
}

enum class PaymentMethod(val label: String, val subtitle: String) {
    WALLET("Quiki Wallet", "Instant 1-tap payment from balance"),
    CASH_ON_DELIVERY("Cash on Delivery", "Pay with cash at your doorstep"),
    UPI_ON_DELIVERY("UPI on Delivery", "Scan rider QR code on arrival"),
    RAZORPAY("Pay Online", "UPI, Credit & Debit Cards, Netbanking")
}

enum class OnlinePaymentCategory(
    val rzpMethod: String,
    val label: String,
    val subtitle: String,
    val badge: String
) {
    UPI(
        rzpMethod = "upi",
        label = "UPI",
        subtitle = "Google Pay, PhonePe, Paytm, BHIM & UPI ID",
        badge = "Instant"
    ),
    CARD(
        rzpMethod = "card",
        label = "Credit & Debit Cards",
        subtitle = "Visa, Mastercard, RuPay & Maestro",
        badge = "Secured"
    ),
    OTHER(
        rzpMethod = "",
        label = "Netbanking & More",
        subtitle = "All major banks, wallets & pay later",
        badge = "Online"
    )
}

enum class ServiceType(val label: String, val subtitle: String, val accentHex: String) {
    ELECTRICIAN("Electrician", "Wiring, switches, fans & repairs", "#E23744"),
    PLUMBER("Plumber", "Leaks, taps, pipes & fittings", "#1D70B8"),
    AC_REPAIR("AC Repair", "Service, gas refill & cooling fix", "#0B8691"),
    SALON("Salon", "Haircut, grooming & spa at home", "#C2407A"),
    CLEANING("Cleaning", "Deep home, kitchen & bath clean", "#0B7A43"),
    PANDIT("Pandit", "Puja, havan & housewarming rituals", "#C76B10")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    val deliveryFee: Long = 25L,
    val freeDeliveryAbove: Long = 299L,
    val platformFee: Long = 5L,
    val servicePlatformFee: Long = 29L,
    val coinValuePaise: Long = 100L,
    val maxCoinRedeemPerOrder: Long = 50L,
    val maxCoinRedeemPct: Long = 20L,
    val coinEarnPct: Long = 5L,
    val maxTipRupees: Long = 200L,
    val supportPhone: String? = null,
    val supportEmail: String? = null,
    val razorpayKeyId: String? = null,
    val razorpayMode: String? = null,
    val demoMode: Boolean = false,
    val latestVersionCode: Long = 1L,
    val minVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val updateTitle: String = "Update Available",
    val updateMessage: String = "You're on the latest version of Quiki.",
    val updateUrl: String = "",
    val forceUpdate: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String? = null,
    val pausedVerticals: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationPrefs(
    val orderUpdates: Boolean = true,
    val promotional: Boolean = true,
    val sms: Boolean = true,
    val push: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String? = null,
    val profileComplete: Boolean = false,
    val defaultAddressId: String? = null,
    val defaultAddressText: String? = null,
    val favoriteStoreIds: List<String> = emptyList(),
    val favoriteItemKeys: List<String> = emptyList(),
    val coinsBalance: Long = 0L,
    val walletBalance: Long = 0L,
    val walletFrozen: Boolean = false,
    val walletFrozenReason: String? = null,
    val notificationPrefs: NotificationPrefs = NotificationPrefs(),
    val referralCode: String = "",
    val referredBy: String? = null,
    val referralCount: Long = 0L,
    val lastCheckInDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Address(
    @DocumentId val id: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val fullAddress: String = "",
    val landmark: String? = null,
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val defaultAddress: Boolean = false,
    val lat: Double? = null,
    val lng: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val formattedLine: String
        get() = listOfNotNull(
            fullAddress.takeIf { it.isNotBlank() },
            landmark?.takeIf { it.isNotBlank() },
            "$city - $pincode".takeIf { city.isNotBlank() || pincode.isNotBlank() }
        ).joinToString(", ")

    val hasValidCoordinates: Boolean
        get() = lat != null && lng != null &&
            !lat.isNaN() && !lng.isNaN() &&
            lat in -90.0..90.0 && lng in -180.0..180.0 &&
            !(lat == 0.0 && lng == 0.0)

    val hasValidPincode: Boolean
        get() = Regex("^[1-9][0-9]{5}$").matches(pincode.filter(Char::isDigit).take(6))

    val missingCheckoutFields: List<String>
        get() = buildList {
            if (recipientName.trim().length < 2) add("Receiver name")
            if (fullAddress.trim().length < 3) add("Delivery address")
            if (city.trim().length < 2) add("City")
            if (!hasValidPincode) add("6-digit PIN code")
            if (!hasValidCoordinates) add("Exact map pin")
        }

    val isCheckoutComplete: Boolean
        get() = missingCheckoutFields.isEmpty()
}

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val name: String = "",
    val vertical: String = Vertical.FOOD.name,
    val tagline: String? = null,
    val cuisineOrCategory: String = "",
    val rating: Double = 0.0,
    val reviewCount: Long = 0L,
    val etaMinutes: Long = 0L,
    val distanceKm: Double = 0.0,
    val costForTwo: Long = 0L,
    val vegOnly: Boolean = false,
    val offerBadge: String? = null,
    val imageKey: String = "",
    val imageUrl: String? = null,
    val accentHex: String? = null,
    val address: String? = null,
    val open: Boolean = true,
    val lat: Double? = null,
    val lng: Double? = null,
    val minOrderPaise: Long = 0L,
    val packingFee: Long = 0L,
    val deliveryRadiusKm: Double? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ItemAddOn(
    val name: String = "",
    val price: Long = 0L,
    val id: String = ""
)

@Keep
@IgnoreExtraProperties
data class ItemVariant(
    val id: String = "",
    val name: String = "",
    val price: Long = 0L,
    val mrp: Long = 0L,
    val stock: Long = 25L,
    val isDefault: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class StoreItem(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val vertical: String = Vertical.FOOD.name,
    val name: String = "",
    val description: String? = null,
    val category: String = "",
    val categoryId: String? = null,
    val unitLabel: String? = null,
    val price: Long = 0L,
    val mrp: Long = 0L,
    val veg: Boolean = true,
    val recommended: Boolean = false,
    val stock: Long = 0L,
    val maxQtyPerOrder: Int = 20,
    val taxPct: Double = 0.0,
    val rating: Double = 0.0,
    val imageKey: String? = null,
    val imageUrl: String? = null,
    val defaultVariantId: String? = null,
    val variants: List<ItemVariant> = emptyList(),
    val addOns: List<ItemAddOn> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val favoriteKey: String get() = "$storeId:$id"
}

@Keep
@IgnoreExtraProperties
data class ServiceProvider(
    @DocumentId val id: String = "",
    val name: String = "",
    val serviceType: String = ServiceType.ELECTRICIAN.name,
    val serviceTypeLabel: String = "Electrician",
    val rating: Double = 4.6,
    val reviewCount: Long = 0L,
    val experienceYears: Long = 5L,
    val priceStart: Long = 199L,
    val visitingFee: Long = 99L,
    val etaMinutes: Long = 45L,
    val bio: String? = null,
    val skills: List<String> = emptyList(),
    val packageIds: List<String> = emptyList(),
    val isAvailable: Boolean = true,
    val verified: Boolean = true,
    val imageKey: String? = null,
    val imageUrl: String? = null,
    val accentHex: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val serviceRadiusKm: Double? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderSubstitutionDto(
    val id: String = "",
    val orderItemId: String = "",
    val originalName: String = "",
    val suggestedItemId: String = "",
    val suggestedName: String = "",
    val suggestedPrice: Long = 0L,
    val status: String = "PENDING",
    val reason: String? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val itemId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val unitPrice: Long = 0L,
    val addOnTotal: Long = 0L,
    val addOnNames: List<String> = emptyList(),
    val veg: Boolean = true,
    val unitLabel: String = "",
    val orderItemId: String = "",
    val variantId: String? = null,
    val substitution: OrderSubstitutionDto? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val vertical: String = Vertical.FOOD.name,
    val items: List<OrderLineItem> = emptyList(),
    val subtotal: Long = 0L,
    val packingFee: Long = 0L,
    val taxAmount: Long = 0L,
    val tipAmount: Long = 0L,
    val deliveryFee: Long = 0L,
    val platformFee: Long = 0L,
    val discount: Long = 0L,
    val couponCode: String? = null,
    val coinsRedeemed: Long = 0L,
    val coinDiscount: Long = 0L,
    val coinsEarned: Long = 0L,
    val paymentStatus: String = "PENDING",
    val paymentId: String? = null,
    val total: Long = 0L,
    val addressText: String = "",
    val paymentMethod: String = PaymentMethod.CASH_ON_DELIVERY.name,
    val status: String = OrderStatus.PLACED.name,
    val deliveryOtp: String = "",
    val etaMinutes: Long = 0L,
    val distanceKm: Double? = null,
    val speedKmh: Double? = null,
    val statusChangedAtMs: Long = 0L,
    val reviewed: Boolean = false,
    val userRating: Long? = null,
    val orderNo: String? = null,
    val riderName: String? = null,
    val riderPhone: String? = null,
    val riderLat: Double? = null,
    val riderLng: Double? = null,
    val pickupLat: Double? = null,
    val pickupLng: Double? = null,
    val dropLat: Double? = null,
    val dropLng: Double? = null,
    val trackingChannel: String? = null,
    val riderChannel: String? = null,
    val substitutions: List<OrderSubstitutionDto> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookingExtraDto(
    val id: String = "",
    val title: String = "",
    val description: String? = null,
    val amount: Long = 0L,
    val status: String = "PENDING"
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val serviceType: String = ServiceType.ELECTRICIAN.name,
    val serviceTypeLabel: String = "Electrician",
    val dateKey: String = "",
    val dateLabel: String = "",
    val slot: String = "",
    val slotKey: String = "",
    val slotLockId: String = "",
    val scheduledStart: String? = null,
    val packageId: String = "",
    val addressText: String = "",
    val notes: String? = null,
    val visitingFee: Long = 0L,
    val estimatedPrice: Long = 0L,
    val platformFee: Long = 0L,
    val total: Long = 0L,
    val paymentMethod: String = PaymentMethod.CASH_ON_DELIVERY.name,
    val coinsRedeemed: Long = 0L,
    val coinDiscount: Long = 0L,
    val coinsEarned: Long = 0L,
    val paymentStatus: String = "PENDING",
    val paymentId: String? = null,
    val status: String = BookingStatus.REQUESTED.name,
    val otp: String = "0000",
    val statusChangedAtMs: Long = 0L,
    val reviewed: Boolean = false,
    val userRating: Long? = null,
    val bookingNo: String? = null,
    val providerPhone: String? = null,
    val providerLat: Double? = null,
    val providerLng: Double? = null,
    val dropLat: Double? = null,
    val dropLng: Double? = null,
    val trackingChannel: String? = null,
    val extras: List<BookingExtraDto> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SlotLock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerId: String = "",
    val dateKey: String = "",
    val slot: String = "",
    val bookingId: String = "",
    val locked: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String? = null,
    val discountType: String = "FLAT",
    val discountValue: Long = 0L,
    val minOrder: Long = 0L,
    val maxDiscount: Long = 0L,
    val category: String = "ALL",
    val stackableWithCoins: Boolean = true,
    val firstOrderOnly: Boolean = false,
    val perUserLimit: Long? = null,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun computeDiscount(subtotal: Int, vertical: String): Int {
        if (!active || subtotal < minOrder.toInt()) return 0
        if (category != "ALL" && !category.equals(vertical, ignoreCase = true)) return 0
        return if (discountType.equals("PERCENT", ignoreCase = true)) {
            ((subtotal * discountValue.toInt()) / 100).coerceAtMost(maxDiscount.toInt())
        } else {
            discountValue.toInt().coerceAtMost(subtotal)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val ctaLabel: String = "Explore",
    val vertical: String = Vertical.FOOD.name,
    val badge: String? = null,
    val imageKey: String = "banner_food",
    val imageUrl: String? = null,
    val accentHex: String? = null,
    val couponCode: String? = null,
    val actionType: String? = null,
    val actionValue: String? = null,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    val id: String = "",
    val name: String = "",
    val slug: String = "",
    val vertical: String = Vertical.FOOD.name,
    val imageUrl: String? = null,
    val imageKey: String? = null,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    val itemCount: Int = 0,
    val storeCount: Int = 0
)

data class CategoryBrowseResult(
    val category: CategoryItem,
    val stores: List<Store>,
    val items: List<StoreItem>
)

data class ServicePackage(
    val id: String,
    val serviceType: ServiceType,
    val categoryTag: String,
    val name: String,
    val description: String,
    val price: Int,
    val mrp: Int,
    val durationMins: Int,
    val visitingFee: Int = 99,
    val categoryId: String? = null,
    val imageUrl: String? = null,
    val providerIds: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val targetType: String = "ORDER",
    val sourceId: String = "",
    val rating: Long = 5L,
    val comment: String? = null,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SYSTEM",
    val referenceId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val type: String = "EARN",
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class OrderInvoiceDto(
    val orderId: String = "",
    val invoiceNo: String = "",
    val issuedAt: String? = null,
    val storeName: String = "",
    val customerName: String = "",
    val addressText: String = "",
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val subtotal: Long = 0L,
    val packingFee: Long = 0L,
    val deliveryFee: Long = 0L,
    val platformFee: Long = 0L,
    val taxAmount: Long = 0L,
    val tipAmount: Long = 0L,
    val discount: Long = 0L,
    val coinDiscount: Long = 0L,
    val total: Long = 0L,
    val lineItems: List<OrderLineItem> = emptyList()
)

data class BookingInvoiceExtraDto(
    val id: String = "",
    val description: String = "",
    val qty: Long = 1L,
    val unitCost: Long = 0L,
    val amount: Long = 0L,
    val status: String = "REQUESTED"
)

data class BookingInvoiceDto(
    val bookingId: String = "",
    val bookingNo: String = "",
    val status: String = "",
    val issuedAt: String? = null,
    val providerName: String = "",
    val packageName: String = "",
    val serviceType: String = "",
    val addressText: String = "",
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val packagePrice: Long = 0L,
    val visitingFee: Long = 0L,
    val taxAmount: Long = 0L,
    val platformFee: Long = 0L,
    val extrasTotal: Long = 0L,
    val discount: Long = 0L,
    val total: Long = 0L,
    val extras: List<BookingInvoiceExtraDto> = emptyList()
)

data class OrderContactsDto(
    val orderId: String = "",
    val riderName: String? = null,
    val riderPhoneMasked: String? = null,
    val storeName: String? = null,
    val storePhoneMasked: String? = null,
    val supportPhone: String? = null
)

data class WarrantyClaimDto(
    val id: String = "",
    val bookingId: String = "",
    val reason: String = "",
    val description: String? = null,
    val status: String = "OPEN",
    val resolutionNote: String? = null,
    val createdAt: Timestamp? = null
)

data class RefundRecord(
    val id: String = "",
    val entityType: String = "order",
    val entityId: String = "",
    val amount: Long = 0L,
    val status: String = "PENDING",
    val reason: String? = null,
    val method: String? = null,
    val createdAt: Timestamp? = null
)

data class TicketMessage(
    val id: String = "",
    val senderRole: String = "customer",
    val senderName: String? = null,
    val message: String = "",
    val createdAt: Timestamp? = null
)

data class SupportTicket(
    val id: String = "",
    val ticketNo: String? = null,
    val category: String = "order_issue",
    val subject: String = "",
    val description: String = "",
    val status: String = "OPEN",
    val priority: String = "NORMAL",
    val orderId: String? = null,
    val bookingId: String? = null,
    val messages: List<TicketMessage> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class ConsentRecord(
    val id: String = "",
    val purpose: String = "",
    val granted: Boolean = false,
    val version: String? = null,
    val updatedAt: Timestamp? = null
)

data class PrivacyRequestDto(
    val id: String = "",
    val requestType: String = "ACCESS",
    val status: String = "SUBMITTED",
    val details: String? = null,
    val resolutionNote: String? = null,
    val createdAt: Timestamp? = null
)

data class ReferralHistoryItem(
    val id: String = "",
    val friendName: String = "",
    val status: String = "COMPLETED",
    val rewardCoins: Long = 50L,
    val createdAt: Timestamp? = null
)

data class ReferralsSummaryDto(
    val referralCode: String = "",
    val referralCount: Long = 0L,
    val bonusEarnedCoins: Long = 0L,
    val referrals: List<ReferralHistoryItem> = emptyList()
)

// --- Local Cart State ---

data class CartItem(
    val key: String,
    val itemId: String,
    val name: String,
    val unitPrice: Int,
    val addOnTotal: Int,
    val selectedAddOns: List<String>,
    val quantity: Int,
    val maxStock: Int,
    val veg: Boolean,
    val unitLabel: String,
    val variantId: String? = null,
    val addonIds: List<String> = emptyList()
) {
    val lineTotal: Int get() = (unitPrice + addOnTotal) * quantity
}

data class CartState(
    val storeId: String? = null,
    val storeName: String = "",
    val vertical: Vertical = Vertical.FOOD,
    val items: List<CartItem> = emptyList(),
    val appliedCoupon: Coupon? = null,
    val redeemCoins: Boolean = false
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
    val subtotal: Int get() = items.sumOf { it.lineTotal }
    val empty: Boolean get() = items.isEmpty()

    fun deliveryFee(config: AppConfig): Int {
        if (empty) return 0
        return if (subtotal >= config.freeDeliveryAbove.toInt()) 0 else config.deliveryFee.toInt()
    }

    fun platformFee(config: AppConfig): Int = if (empty) 0 else config.platformFee.toInt()

    fun discount(config: AppConfig): Int =
        appliedCoupon?.computeDiscount(subtotal, vertical.name) ?: 0

    fun grandTotal(config: AppConfig): Int =
        (subtotal + deliveryFee(config) + platformFee(config) - discount(config)).coerceAtLeast(0)

    fun maxRedeemableCoins(config: AppConfig, availableCoins: Long): Int {
        if (empty || availableCoins <= 0L) return 0
        if (appliedCoupon?.stackableWithCoins == false) return 0
        val afterCoupon = (subtotal - discount(config)).coerceAtLeast(0)
        val pctCap = (afterCoupon * config.maxCoinRedeemPct.toInt().coerceIn(0, 100)) / 100
        val maxPerOrder = config.maxCoinRedeemPerOrder.toInt().coerceAtLeast(0)
        val preCoinPayable = grandTotal(config)
        return availableCoins.toInt().coerceAtMost(minOf(maxPerOrder, pctCap, preCoinPayable)).coerceAtLeast(0)
    }

    fun coinDiscount(config: AppConfig, availableCoins: Long): Int =
        if (!redeemCoins) 0 else maxRedeemableCoins(config, availableCoins)

    fun payableTotal(config: AppConfig, availableCoins: Long): Int =
        (grandTotal(config) - coinDiscount(config, availableCoins)).coerceAtLeast(0)

    fun coinsToEarn(config: AppConfig, availableCoins: Long): Long {
        if (empty) return 0L
        val pct = config.coinEarnPct.coerceAtLeast(0L)
        if (pct <= 0L) return 0L
        return ((payableTotal(config, availableCoins) * pct) / 100L).coerceAtLeast(10L)
    }
}

val DEFAULT_SERVICE_SLOTS = listOf(
    "09:00 AM",
    "11:00 AM",
    "01:00 PM",
    "03:00 PM",
    "05:00 PM",
    "07:00 PM"
)

// --- Quicki Wallet Models ---

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val type: String = "CREDIT", // CREDIT, DEBIT, REFUND
    val paymentMethod: String = "TEST_PAY",
    val paymentId: String? = null,
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ResolvedOrderCoordinates(
    val pickupLat: Double?,
    val pickupLng: Double?,
    val dropLat: Double?,
    val dropLng: Double?,
    val riderLat: Double?,
    val riderLng: Double?
)

private fun isValidCoordinatePair(lat: Double?, lng: Double?): Boolean =
    lat != null && lng != null &&
        lat.isFinite() && lng.isFinite() &&
        lat in -85.0..85.0 && lng in -180.0..180.0 &&
        !(lat == 0.0 && lng == 0.0)

fun resolveOrderMapCoordinates(
    order: Order,
    stores: List<Store>,
    addresses: List<Address>
): ResolvedOrderCoordinates {
    val hasOrderPickup = isValidCoordinatePair(order.pickupLat, order.pickupLng)
    val matchedStore = if (!hasOrderPickup) {
        stores.firstOrNull {
            (order.storeId.isNotBlank() && it.id == order.storeId) ||
                (order.storeName.isNotBlank() && it.name.equals(order.storeName, ignoreCase = true))
        }?.takeIf { isValidCoordinatePair(it.lat, it.lng) }
    } else null

    val hasOrderDrop = isValidCoordinatePair(order.dropLat, order.dropLng)
    val normalizedOrderAddr = order.addressText.trim().lowercase()
    val matchedAddress = if (!hasOrderDrop) {
        addresses.firstOrNull { addr ->
            isValidCoordinatePair(addr.lat, addr.lng) && (
                (normalizedOrderAddr.isNotBlank() && (
                    addr.formattedLine.equals(order.addressText, ignoreCase = true) ||
                        (addr.fullAddress.isNotBlank() && normalizedOrderAddr.contains(addr.fullAddress.trim().lowercase()))
                    ))
                )
        } ?: addresses.firstOrNull { it.defaultAddress && isValidCoordinatePair(it.lat, it.lng) }
            ?: addresses.firstOrNull { isValidCoordinatePair(it.lat, it.lng) }
    } else null

    val riderValid = isValidCoordinatePair(order.riderLat, order.riderLng)
    return ResolvedOrderCoordinates(
        pickupLat = if (hasOrderPickup) order.pickupLat else matchedStore?.lat,
        pickupLng = if (hasOrderPickup) order.pickupLng else matchedStore?.lng,
        dropLat = if (hasOrderDrop) order.dropLat else matchedAddress?.lat,
        dropLng = if (hasOrderDrop) order.dropLng else matchedAddress?.lng,
        riderLat = if (riderValid) order.riderLat else null,
        riderLng = if (riderValid) order.riderLng else null
    )
}

