package com.example.data.remote

import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingExtraDto
import com.example.data.model.BookingInvoiceDto
import com.example.data.model.BookingInvoiceExtraDto
import com.example.data.model.BookingStatus
import com.example.data.model.CategoryItem
import com.example.data.model.CategoryBrowseResult
import com.example.data.model.CoinTransaction
import com.example.data.model.ConsentRecord
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.ItemVariant
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.OrderContactsDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.OrderSubstitutionDto
import com.example.data.model.PaymentMethod
import com.example.data.model.PrivacyRequestDto
import com.example.data.model.ReferralHistoryItem
import com.example.data.model.ReferralsSummaryDto
import com.example.data.model.RefundRecord
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.SupportTicket
import com.example.data.model.TicketMessage
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.model.WalletTransaction
import com.example.data.model.WarrantyClaimDto
import com.example.data.model.ServicePackage
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class OtpSendResult(
    val otpId: String,
    val phoneMasked: String,
    val purpose: String,
    val expiresIn: Long,
    val autofillEnabled: Boolean,
    val otpAutofill: String?
)

data class OtpVerifyResult(
    val verified: Boolean,
    val isNewUser: Boolean,
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val user: UserProfile
)

data class PaymentCreateResult(
    val paymentId: String,
    val razorpayKeyId: String,
    val razorpayOrderId: String,
    val amountPaise: Long,
    val currency: String = "INR"
)

data class PaymentVerifyResult(
    val verified: Boolean,
    val paymentId: String,
    val status: String
)

data class QuoteResult(
    val quoteId: String,
    val subtotalRupees: Long,
    val deliveryFeeRupees: Long,
    val platformFeeRupees: Long,
    val discountRupees: Long,
    val coinDiscountRupees: Long,
    val totalRupees: Long,
    val totalPaise: Long,
    val packingFeeRupees: Long = 0L,
    val taxRupees: Long = 0L,
    val tipRupees: Long = 0L,
    val coinEarnEstimate: Long = 0L,
    val couponCode: String? = null,
    val expiresAt: String? = null
)

data class ServiceSlotOption(
    val label: String,
    val startIso: String?,
    val endIso: String?,
    val available: Boolean = true
)

data class HomeHeaderDto(
    val id: String = "",
    val vertical: String = "FOOD",
    val title: String = "",
    val subtitle: String? = null,
    val textColor: String? = null,
    val statusBarIcons: String = "light",
    val bgType: String = "gradient",
    val bgColors: List<String> = emptyList(),
    val bgImageUrl: String? = null,
    val ctaLabel: String? = null,
    val ctaDeepLink: String? = null,
    val searchHints: List<String> = emptyList()
)

data class OrderShareLinkDto(
    val orderId: String,
    val shareUrl: String,
    val appDeepLink: String? = null,
    val expiresAt: String? = null
)

data class SearchSuggestionsDto(
    val mealPeriod: String = "",
    val mealPeriodLabel: String = "",
    val recentSearches: List<String> = emptyList(),
    val popularSearches: List<String> = emptyList(),
    val timeBasedSuggestions: List<StoreItem> = emptyList(),
    val bestSellers: List<StoreItem> = emptyList()
)

data class HomeResponseDto(
    val banners: List<Banner>,
    val categories: List<CategoryItem> = emptyList(),
    val stores: List<Store>,
    val items: List<StoreItem>,
    val providers: List<ServiceProvider>,
    val packages: List<ServicePackage>,
    val serviceable: Boolean,
    val serviceabilityReason: String?,
    val header: HomeHeaderDto? = null
)

data class CategoryItemsResponseDto(
    val category: CategoryItem,
    val stores: List<Store>,
    val items: List<StoreItem>
) {
    fun toBrowseResult() = CategoryBrowseResult(category, stores, items)
}

data class SearchResponseDto(
    val stores: List<Store>,
    val items: List<StoreItem>,
    val providers: List<ServiceProvider>,
    val packages: List<ServicePackage>,
    val coupons: List<Coupon> = emptyList()
)

data class TrackingSnapshotDto(
    val entityId: String,
    val status: String,
    val etaMinutes: Long?,
    val distanceKm: Double? = null,
    val speedKmh: Double? = null,
    val riderName: String?,
    val riderPhone: String?,
    val riderLat: Double?,
    val riderLng: Double?,
    val pickupLat: Double?,
    val pickupLng: Double?,
    val dropLat: Double?,
    val dropLng: Double?,
    val trackingChannel: String?,
    val riderChannel: String?,
    val deliveryOtp: String? = null
)

data class WsEvent(
    val channel: String,
    val type: String,
    val payload: JSONObject
)

data class ServiceabilityResultDto(
    val serviceable: Boolean,
    val foodServiceable: Boolean = true,
    val groceryServiceable: Boolean = true,
    val servicesServiceable: Boolean = true,
    val zoneName: String? = null,
    val reason: String? = null
)

data class ZoneDto(
    val id: String,
    val name: String,
    val city: String = "",
    val radiusKm: Double? = null,
    val active: Boolean = true
)

data class PaymentStatusDto(
    val paymentId: String,
    val status: String,
    val amountPaise: Long = 0L,
    val purpose: String = "",
    val razorpayOrderId: String? = null,
    val razorpayPaymentId: String? = null
)

data class ImageUploadResultDto(
    val fileId: String,
    val url: String,
    val thumbnailUrl: String? = null
)

data class StorageUploadIntentDto(
    val uploadUrl: String,
    val objectKey: String,
    val mimeType: String,
    val maxBytes: Long = 0L
)

object ApiJsonMapper {
    fun formatServiceSlot(iso: String): String =
        parseTimestamp(iso)?.toDate()?.let { date ->
            SimpleDateFormat("hh:mm a", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }.format(date)
        } ?: "Scheduled"

    fun paiseToRupees(paise: Long): Long = (paise / 100L).coerceAtLeast(0L)

    fun rupeesToPaise(rupees: Long): Long = (rupees * 100L).coerceAtLeast(0L)

    fun parseTimestamp(raw: String?): Timestamp? {
        if (raw.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date: Date? = sdf.parse(raw)
                if (date != null) return Timestamp(date)
            }
        }
        return null
    }

    fun JSONObject.optStringOrNull(vararg keys: String): String? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val v = optString(key, "").trim()
                if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) return v
            }
        }
        return null
    }

    fun JSONObject.optLongCompat(vararg keys: String, default: Long = 0L): Long {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val value = opt(key)
                when (value) {
                    is Number -> return value.toLong()
                    is String -> value.toLongOrNull()?.let { return it }
                }
            }
        }
        return default
    }

    fun JSONObject.optDoubleOrNull(vararg keys: String): Double? {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val value = opt(key)
                when (value) {
                    is Number -> {
                        val d = value.toDouble()
                        if (!d.isNaN()) return d
                    }
                    is String -> value.toDoubleOrNull()?.let { return it }
                }
            }
        }
        return null
    }

    fun JSONObject.optBooleanCompat(vararg keys: String, default: Boolean = false): Boolean {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val value = opt(key)
                when (value) {
                    is Boolean -> return value
                    is Number -> return value.toInt() != 0
                    is String -> {
                        if (value.equals("true", ignoreCase = true) || value == "1") return true
                        if (value.equals("false", ignoreCase = true) || value == "0") return false
                    }
                }
            }
        }
        return default
    }

    fun JSONArray.toStringList(): List<String> = buildList {
        for (i in 0 until length()) {
            optString(i).trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }?.let(::add)
        }
    }

    private fun extractGeoPair(obj: JSONObject?): Pair<Double?, Double?> {
        if (obj == null) return null to null
        val directLat = obj.optDoubleOrNull("lat", "latitude", "y")
        val directLng = obj.optDoubleOrNull("lng", "lon", "longitude", "x")
        if (directLat != null && directLng != null) return directLat to directLng
        val coords = obj.optJSONArray("coordinates")
        if (coords != null && coords.length() >= 2) {
            val lng = coords.optDouble(0)
            val lat = coords.optDouble(1)
            if (!lat.isNaN() && !lng.isNaN()) return lat to lng
        }
        return null to null
    }

    fun mapVertical(raw: String?): Vertical = when (raw?.trim()?.lowercase()) {
        "grocery" -> Vertical.GROCERY
        "services", "home_services" -> Vertical.SERVICES
        else -> Vertical.FOOD
    }

    fun toBackendVertical(vertical: Vertical): String = when (vertical) {
        Vertical.FOOD -> "food"
        Vertical.GROCERY -> "grocery"
        Vertical.SERVICES -> "services"
    }

    fun mapOrderStatus(raw: String?): OrderStatus = when (raw?.trim()?.lowercase()) {
        "pending_payment", "placed" -> OrderStatus.PLACED
        "accepted" -> OrderStatus.ACCEPTED
        "preparing", "ready_for_pickup" -> OrderStatus.PREPARING
        "picked_up" -> OrderStatus.PICKED_UP
        "delivered" -> OrderStatus.DELIVERED
        "cancelled", "rejected" -> OrderStatus.CANCELLED
        else -> OrderStatus.PLACED
    }

    fun mapBookingStatus(raw: String?): BookingStatus = when (raw?.trim()?.lowercase()) {
        "pending_payment", "requested" -> BookingStatus.REQUESTED
        "confirmed", "on_the_way" -> BookingStatus.CONFIRMED
        "in_progress" -> BookingStatus.IN_PROGRESS
        "completed" -> BookingStatus.COMPLETED
        "cancelled", "rejected" -> BookingStatus.CANCELLED
        else -> BookingStatus.REQUESTED
    }

    fun mapPaymentMethod(raw: String?): PaymentMethod = when (raw?.trim()?.lowercase()) {
        "razorpay" -> PaymentMethod.RAZORPAY
        "wallet" -> PaymentMethod.WALLET
        "upi_on_delivery" -> PaymentMethod.UPI_ON_DELIVERY
        "cod", "cash_on_delivery" -> PaymentMethod.CASH_ON_DELIVERY
        else -> PaymentMethod.CASH_ON_DELIVERY
    }

    fun toBackendPaymentMethod(method: PaymentMethod): String = when (method) {
        PaymentMethod.RAZORPAY -> "razorpay"
        PaymentMethod.WALLET -> "wallet"
        PaymentMethod.CASH_ON_DELIVERY -> "cod"
        PaymentMethod.UPI_ON_DELIVERY -> "upi_on_delivery"
    }

    fun mapServiceType(raw: String?): ServiceType {
        val clean = raw?.trim()?.uppercase().orEmpty()
        return ServiceType.entries.firstOrNull {
            it.name == clean ||
                it.label.equals(raw, ignoreCase = true) ||
                clean.contains(it.name) ||
                (it == ServiceType.AC_REPAIR && clean.contains("AC")) ||
                (it == ServiceType.PANDIT && clean.contains("PUJA"))
        } ?: ServiceType.ELECTRICIAN
    }

    fun parseAppConfig(obj: JSONObject): AppConfig {
        val fees = obj.optJSONObject("fees")
        val version = obj.optJSONObject("version") ?: obj.optJSONObject("app_version")
        val payments = obj.optJSONObject("payments")
        val coinsObj = obj.optJSONObject("coins") ?: obj.optJSONObject("rewards")
        val supportObj = obj.optJSONObject("support")
        val pausesArr = obj.optJSONArray("pauses") ?: obj.optJSONArray("active_pauses")
        val pausedVerticals = buildList {
            if (pausesArr != null) {
                for (i in 0 until pausesArr.length()) {
                    val p = pausesArr.optJSONObject(i) ?: continue
                    val scope = p.optStringOrNull("scope", "vertical")
                    if (!scope.isNullOrBlank()) add(scope.uppercase())
                }
            }
        }
        val deliveryPaise = fees?.optLongCompat("delivery_fee_paise", "deliveryFeePaise", default = -1L)
            ?: obj.optLongCompat("delivery_fee_paise", "deliveryFeePaise", default = -1L)
        val freeAbovePaise = fees?.optLongCompat("free_delivery_above_paise", "freeDeliveryAbovePaise", default = -1L)
            ?: obj.optLongCompat("free_delivery_above_paise", "freeDeliveryAbovePaise", default = -1L)
        val platformPaise = fees?.optLongCompat("platform_fee_paise", "platformFeePaise", default = -1L)
            ?: obj.optLongCompat("platform_fee_paise", "platformFeePaise", default = -1L)
        val svcPlatformPaise = fees?.optLongCompat("service_platform_fee_paise", "servicePlatformFeePaise", default = -1L)
            ?: obj.optLongCompat("service_platform_fee_paise", "servicePlatformFeePaise", default = -1L)
        val maxTipPaise = fees?.optLongCompat("max_tip_paise", "maxTipPaise", default = -1L)
            ?: obj.optLongCompat("max_tip_paise", "maxTipPaise", default = -1L)

        return AppConfig(
            deliveryFee = if (deliveryPaise >= 0L) paiseToRupees(deliveryPaise) else obj.optLongCompat("delivery_fee", "deliveryFee", default = 25L),
            freeDeliveryAbove = if (freeAbovePaise >= 0L) paiseToRupees(freeAbovePaise) else obj.optLongCompat("free_delivery_above", "freeDeliveryAbove", default = 299L),
            platformFee = if (platformPaise >= 0L) paiseToRupees(platformPaise) else obj.optLongCompat("platform_fee", "platformFee", default = 5L),
            servicePlatformFee = if (svcPlatformPaise >= 0L) paiseToRupees(svcPlatformPaise) else obj.optLongCompat("service_platform_fee", "servicePlatformFee", default = 29L),
            coinValuePaise = coinsObj?.optLongCompat("coin_value_paise", "coinValuePaise", default = 100L)
                ?: obj.optLongCompat("coin_value_paise", "coinValuePaise", default = 100L),
            maxCoinRedeemPerOrder = coinsObj?.optLongCompat("max_coin_redeem_per_order", "maxCoinRedeemPerOrder", default = 50L)
                ?: obj.optLongCompat("max_coin_redeem_per_order", "maxCoinRedeemPerOrder", default = 50L),
            maxCoinRedeemPct = coinsObj?.optLongCompat("max_coin_redeem_pct", "maxCoinRedeemPct", default = 20L)
                ?: obj.optLongCompat("max_coin_redeem_pct", "maxCoinRedeemPct", default = 20L),
            coinEarnPct = coinsObj?.optLongCompat("coin_earn_pct", "coinEarnPct", default = 5L)
                ?: obj.optLongCompat("coin_earn_pct", "coinEarnPct", default = 5L),
            maxTipRupees = if (maxTipPaise >= 0L) paiseToRupees(maxTipPaise) else obj.optLongCompat("max_tip", "maxTip", default = 200L),
            supportPhone = supportObj?.optStringOrNull("phone", "support_phone")
                ?: obj.optStringOrNull("support_phone", "supportPhone"),
            supportEmail = supportObj?.optStringOrNull("email", "support_email")
                ?: obj.optStringOrNull("support_email", "supportEmail"),
            razorpayKeyId = payments?.optStringOrNull("razorpay_key_id", "razorpayKeyId", "key_id")
                ?: obj.optStringOrNull("razorpay_key_id", "razorpayKeyId"),
            razorpayMode = payments?.optStringOrNull("razorpay_mode", "razorpayMode", "mode")
                ?: obj.optStringOrNull("razorpay_mode", "razorpayMode"),
            demoMode = false,
            latestVersionCode = (version?.optLongCompat("latest_version_code", "latestVersionCode", default = 0L) ?: 0L)
                .takeIf { it > 0L } ?: obj.optLongCompat("latest_version_code", "latestVersionCode", default = 1L),
            minVersionCode = (version?.optLongCompat("min_version_code", "minVersionCode", default = 0L) ?: 0L)
                .takeIf { it > 0L } ?: obj.optLongCompat("min_version_code", "minVersionCode", default = 1L),
            latestVersionName = version?.optStringOrNull("latest_version_name", "latestVersionName")
                ?: obj.optStringOrNull("latest_version_name", "latestVersionName")
                ?: "1.0",
            updateTitle = version?.optStringOrNull("update_title", "updateTitle")
                ?: obj.optStringOrNull("update_title", "updateTitle")
                ?: "Update Available",
            updateMessage = version?.optStringOrNull("update_message", "updateMessage")
                ?: obj.optStringOrNull("update_message", "updateMessage")
                ?: "A newer version of Quiki is available.",
            updateUrl = version?.optStringOrNull("update_url", "updateUrl")
                ?: obj.optStringOrNull("update_url", "updateUrl")
                ?: "",
            forceUpdate = version?.optBooleanCompat("force_update", "forceUpdate", default = false)
                ?: obj.optBooleanCompat("force_update", "forceUpdate", default = false),
            maintenanceMode = obj.optBooleanCompat("maintenance_mode", "maintenanceMode", default = false),
            maintenanceMessage = obj.optStringOrNull("maintenance_message", "maintenanceMessage", "message"),
            pausedVerticals = pausedVerticals
        )
    }

    fun sanitizeSyntheticEmail(rawEmail: String?): String {
        val clean = rawEmail?.trim().orEmpty()
        if (clean.endsWith("@phone.quiki.local", ignoreCase = true) ||
            clean.endsWith("@quiki.local", ignoreCase = true)
        ) {
            return ""
        }
        return clean
    }

    fun parseUserProfile(obj: JSONObject, fallbackPhone: String = "", fallbackName: String = ""): UserProfile {
        val rawUser = obj.optJSONObject("user") ?: obj.optJSONObject("profile") ?: obj
        val walletObj = obj.optJSONObject("wallet") ?: rawUser.optJSONObject("wallet")
        val id = rawUser.optStringOrNull("id", "uid", "user_id", "userId").orEmpty()
        val rawPhone = rawUser.optStringOrNull("phone", "mobile").orEmpty()
        val cleanPhone = rawPhone.filter { it.isDigit() }.takeLast(10).ifBlank { fallbackPhone }
        val fullName = rawUser.optStringOrNull("full_name", "fullName", "name", "display_name", "displayName") ?: fallbackName
        val email = sanitizeSyntheticEmail(rawUser.optStringOrNull("email"))
        val avatarUrl = rawUser.optStringOrNull("avatar_url", "avatarUrl", "photo_url", "photoUrl")
        val walletBalancePaise = walletObj?.optLongCompat(
            "balance_paise", "balancePaise", "cash_balance_paise", "cashBalancePaise", default = -1L
        ) ?: rawUser.optLongCompat("wallet_balance_paise", "walletBalancePaise", "balancePaise", "balance_paise", default = -1L)
        val walletRupees = if (walletBalancePaise >= 0L) paiseToRupees(walletBalancePaise)
        else rawUser.optLongCompat("wallet_balance", "walletBalance", default = 0L)
        val coins = walletObj?.optLongCompat("coins_balance", "coinsBalance", "coins", "coin_balance", default = -1L)
            ?.takeIf { it >= 0L }
            ?: rawUser.optLongCompat("coins_balance", "coinsBalance", "coins", default = 0L)
        val prefsObj = rawUser.optJSONObject("notification_prefs") ?: rawUser.optJSONObject("notificationPrefs")
        val notifPrefs = if (prefsObj != null) {
            NotificationPrefs(
                orderUpdates = prefsObj.optBooleanCompat("order_updates", "orderUpdates", default = true),
                promotional = prefsObj.optBooleanCompat("marketing", "promotional", default = true),
                sms = prefsObj.optBooleanCompat("sms", default = true),
                push = prefsObj.optBooleanCompat("push", default = true)
            )
        } else NotificationPrefs()

        return UserProfile(
            id = id,
            uid = id,
            name = fullName,
            email = email,
            phone = cleanPhone,
            photoUrl = avatarUrl,
            profileComplete = fullName.isNotBlank(),
            defaultAddressId = rawUser.optStringOrNull("default_address_id", "defaultAddressId"),
            defaultAddressText = rawUser.optStringOrNull("default_address_text", "defaultAddressText"),
            coinsBalance = coins,
            walletBalance = walletRupees,
            walletFrozen = walletObj?.optBooleanCompat("is_frozen", "isFrozen", default = false) ?: false,
            walletFrozenReason = walletObj?.optStringOrNull("frozen_reason", "frozenReason"),
            notificationPrefs = notifPrefs,
            referralCode = rawUser.optStringOrNull("referral_code", "referralCode").orEmpty(),
            referredBy = rawUser.optStringOrNull("referred_by", "referredBy"),
            referralCount = rawUser.optLongCompat("referral_count", "referralCount", default = 0L),
            lastCheckInDate = rawUser.optStringOrNull("last_check_in_date", "lastCheckInDate"),
            createdAt = parseTimestamp(rawUser.optStringOrNull("created_at", "createdAt")),
            updatedAt = parseTimestamp(rawUser.optStringOrNull("updated_at", "updatedAt"))
        )
    }

    fun parseAddress(obj: JSONObject): Address {
        val (nestedLat, nestedLng) = extractGeoPair(obj.optJSONObject("location"))
        val lat = obj.optDoubleOrNull("lat", "latitude") ?: nestedLat
        val lng = obj.optDoubleOrNull("lng", "lon", "longitude") ?: nestedLng
        val flatHouse = obj.optStringOrNull("flat_house", "flatHouse")
        val line1 = obj.optStringOrNull("line1", "full_address", "fullAddress", "address").orEmpty()
        val line2 = obj.optStringOrNull("line2")
        val combinedLine = listOfNotNull(
            flatHouse?.takeIf { it.isNotBlank() && !line1.contains(it, ignoreCase = true) },
            line1.takeIf { it.isNotBlank() },
            line2?.takeIf { it.isNotBlank() && !line1.contains(it, ignoreCase = true) }
        ).joinToString(", ")
        val isDef = obj.optBooleanCompat("isDefault", "is_default", "defaultAddress", default = false)
        return Address(
            id = obj.optStringOrNull("id", "address_id", "addressId").orEmpty(),
            label = obj.optStringOrNull("label") ?: "Home",
            recipientName = obj.optStringOrNull("contact_name", "contactName", "recipient_name", "recipientName", "receiver_name", "receiverName").orEmpty(),
            recipientPhone = obj.optStringOrNull("contact_phone", "contactPhone", "recipient_phone", "recipientPhone", "receiver_phone", "receiverPhone").orEmpty(),
            fullAddress = combinedLine,
            landmark = obj.optStringOrNull("landmark"),
            city = obj.optStringOrNull("city") ?: "",
            state = obj.optStringOrNull("state") ?: "",
            pincode = obj.optStringOrNull("pincode") ?: "",
            defaultAddress = isDef,
            lat = lat,
            lng = lng,
            createdAt = parseTimestamp(obj.optStringOrNull("createdAt", "created_at")),
            updatedAt = parseTimestamp(obj.optStringOrNull("updatedAt", "updated_at"))
        )
    }

    fun parseCategory(obj: JSONObject, index: Int = 0): CategoryItem {
        val vertical = mapVertical(obj.optStringOrNull("vertical"))
        val name = obj.optStringOrNull("name", "title") ?: "Category"
        val slug = obj.optStringOrNull("slug") ?: name.lowercase().replace(Regex("[^a-z0-9]+"), "-")
        return CategoryItem(
            id = obj.optStringOrNull("id").orEmpty().ifBlank { slug },
            name = name,
            slug = slug,
            vertical = vertical.name,
            imageUrl = obj.optStringOrNull("image_url", "imageUrl", "icon_url", "iconUrl"),
            imageKey = obj.optStringOrNull("image_key", "imageKey"),
            sortOrder = obj.optLongCompat("sort_order", "sortOrder", default = index.toLong()),
            active = obj.optBooleanCompat("is_active", "isActive", "active", default = true),
            itemCount = obj.optLongCompat("item_count", "itemCount", default = 0L).toInt().coerceAtLeast(0),
            storeCount = obj.optLongCompat("store_count", "storeCount", default = 0L).toInt().coerceAtLeast(0)
        )
    }

    fun parseCategoryItemsResponse(data: JSONObject, fallbackCategoryId: String): CategoryItemsResponseDto {
        val categoryObject = data.optJSONObject("category") ?: JSONObject()
        val category = parseCategory(categoryObject).let { parsed ->
            if (parsed.id.isBlank()) parsed.copy(id = fallbackCategoryId) else parsed
        }
        val stores = buildList {
            val array = data.optJSONArray("stores") ?: return@buildList
            for (index in 0 until array.length()) {
                array.optJSONObject(index)?.let { add(parseStore(it)) }
            }
        }
        val storeIds = stores.map { it.id }.toSet()
        val items = buildList {
            val array = data.optJSONArray("items") ?: return@buildList
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val storeId = item.optStringOrNull("store_id", "storeId").orEmpty()
                val parsedItem = parseStoreItem(
                    item,
                    fallbackStoreId = storeId,
                    fallbackVertical = mapVertical(category.vertical),
                    categoryNameById = mapOf(category.id to category.name)
                )
                if (storeIds.isEmpty() || parsedItem.storeId in storeIds) add(parsedItem)
            }
        }
        return CategoryItemsResponseDto(category, stores, items)
    }

    fun parseStore(obj: JSONObject): Store {
        val vertical = mapVertical(obj.optStringOrNull("vertical"))
        val (nestedLat, nestedLng) = extractGeoPair(obj.optJSONObject("location"))
        val lat = obj.optDoubleOrNull("lat", "latitude") ?: nestedLat
        val lng = obj.optDoubleOrNull("lng", "lon", "longitude") ?: nestedLng
        val distanceKm = obj.optDoubleOrNull("distance_km", "distanceKm") ?: 0.0
        val imageUrl = obj.optStringOrNull("cover_url", "coverUrl", "logo_url", "logoUrl", "image_url", "imageUrl")
        val costTwoPaise = obj.optLongCompat("cost_for_two_paise", "costForTwoPaise", default = -1L)
        val costTwo = if (costTwoPaise > 0L) paiseToRupees(costTwoPaise)
        else obj.optLongCompat("cost_for_two", "costForTwo", default = 0L)
        val openFlag = obj.optBooleanCompat("is_effectively_open", "isEffectivelyOpen", "is_open", "isOpen", "open", default = true)
        val packingPaise = obj.optLongCompat("packing_fee_paise", "packingFeePaise", default = 0L)

        return Store(
            id = obj.optStringOrNull("id").orEmpty(),
            name = obj.optStringOrNull("name").orEmpty(),
            vertical = vertical.name,
            tagline = obj.optStringOrNull("tagline", "description"),
            cuisineOrCategory = obj.optStringOrNull("cuisine_or_category", "cuisineOrCategory", "cuisines", "category", "tagline", "description").orEmpty(),
            rating = obj.optDoubleOrNull("rating_avg", "ratingAvg", "rating") ?: 0.0,
            reviewCount = obj.optLongCompat("rating_count", "ratingCount", "review_count", "reviewCount", default = 0L),
            etaMinutes = obj.optLongCompat("avg_prep_minutes", "avgPrepMinutes", "eta_minutes", "etaMinutes", default = 0L),
            distanceKm = distanceKm,
            costForTwo = costTwo,
            vegOnly = obj.optBooleanCompat("veg_only", "vegOnly", default = false),
            offerBadge = if (!openFlag) (obj.optStringOrNull("store_status_label", "storeStatusLabel") ?: "Closed • Opens soon") else obj.optStringOrNull("offer_badge", "offerBadge"),
            imageKey = obj.optStringOrNull("image_key", "imageKey").orEmpty(),
            imageUrl = imageUrl,
            accentHex = obj.optStringOrNull("accent_hex", "accentHex"),
            address = obj.optStringOrNull("address", "address_line"),
            open = openFlag,
            lat = lat,
            lng = lng,
            minOrderPaise = obj.optLongCompat("min_order_paise", "minOrderPaise", default = 0L),
            packingFee = paiseToRupees(packingPaise),
            deliveryRadiusKm = obj.optDoubleOrNull("delivery_radius_km", "deliveryRadiusKm"),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at", "updatedAt"))
        )
    }

    fun parseStoreItem(
        obj: JSONObject,
        fallbackStoreId: String = "",
        fallbackVertical: Vertical = Vertical.FOOD,
        categoryNameById: Map<String, String> = emptyMap()
    ): StoreItem {
        val storeId = obj.optStringOrNull("store_id", "storeId") ?: fallbackStoreId
        val vertical = mapVertical(obj.optStringOrNull("vertical") ?: fallbackVertical.name)
        val pricePaise = obj.optLongCompat("price_paise", "pricePaise", default = -1L)
        val mrpPaise = obj.optLongCompat("mrp_paise", "mrpPaise", default = -1L)
        val price = if (pricePaise >= 0L) paiseToRupees(pricePaise) else obj.optLongCompat("price", default = 0L)
        val mrp = if (mrpPaise >= 0L) paiseToRupees(mrpPaise) else obj.optLongCompat("mrp", default = price)

        val variantsArr = obj.optJSONArray("variants")
        val variantsList = buildList {
            if (variantsArr != null) {
                for (i in 0 until variantsArr.length()) {
                    val v = variantsArr.optJSONObject(i) ?: continue
                    val vpPaise = v.optLongCompat("price_paise", "pricePaise", default = -1L)
                    val vPrice = if (vpPaise >= 0L) paiseToRupees(vpPaise) else v.optLongCompat("price", default = price)
                    val vmPaise = v.optLongCompat("mrp_paise", "mrpPaise", default = -1L)
                    val vMrp = if (vmPaise >= 0L) paiseToRupees(vmPaise) else v.optLongCompat("mrp", default = vPrice)
                    add(
                        ItemVariant(
                            id = v.optStringOrNull("id").orEmpty(),
                            name = v.optStringOrNull("name", "label") ?: "Option ${i + 1}",
                            price = vPrice,
                            mrp = vMrp.coerceAtLeast(vPrice),
                            stock = v.optLongCompat("stock_qty", "stockQty", "stock", default = 25L),
                            isDefault = v.optBooleanCompat("is_default", "isDefault", default = i == 0)
                        )
                    )
                }
            }
        }
        val defaultVariantId = obj.optStringOrNull("default_variant_id", "defaultVariantId", "variant_id")
            ?: variantsList.firstOrNull { it.isDefault }?.id
            ?: variantsList.firstOrNull()?.id

        val addOns = mutableListOf<ItemAddOn>()
        val directAddOns = obj.optJSONArray("addons") ?: obj.optJSONArray("add_ons") ?: obj.optJSONArray("addOns")
        if (directAddOns != null) {
            for (i in 0 until directAddOns.length()) {
                val a = directAddOns.optJSONObject(i) ?: continue
                val aPricePaise = a.optLongCompat("price_paise", "pricePaise", default = -1L)
                val aPrice = if (aPricePaise >= 0L) paiseToRupees(aPricePaise) else a.optLongCompat("price", default = 0L)
                addOns.add(
                    ItemAddOn(
                        id = a.optStringOrNull("id").orEmpty(),
                        name = a.optStringOrNull("name") ?: "Add-on",
                        price = aPrice
                    )
                )
            }
        }
        val groupsArr = obj.optJSONArray("addon_groups") ?: obj.optJSONArray("addonGroups")
        if (groupsArr != null) {
            for (gIdx in 0 until groupsArr.length()) {
                val grp = groupsArr.optJSONObject(gIdx) ?: continue
                val grpItems = grp.optJSONArray("addons") ?: grp.optJSONArray("items") ?: continue
                for (i in 0 until grpItems.length()) {
                    val a = grpItems.optJSONObject(i) ?: continue
                    val aPricePaise = a.optLongCompat("price_paise", "pricePaise", default = -1L)
                    val aPrice = if (aPricePaise >= 0L) paiseToRupees(aPricePaise) else a.optLongCompat("price", default = 0L)
                    addOns.add(
                        ItemAddOn(
                            id = a.optStringOrNull("id").orEmpty(),
                            name = a.optStringOrNull("name") ?: "Add-on",
                            price = aPrice
                        )
                    )
                }
            }
        }

        val available = obj.optBooleanCompat("is_available", "isAvailable", "available", default = true)
        val trackStock = obj.optBooleanCompat("track_inventory", "trackInventory", "track_stock", default = false)
        val rawStock = obj.optLongCompat("stock_qty", "stockQty", "stock", default = if (available) 25L else 0L)
        val effectiveStock = if (!available) 0L else if (!trackStock && rawStock <= 0L) 25L else rawStock
        val categoryId = obj.optStringOrNull("category_id", "categoryId")
        val resolvedCategory = obj.optStringOrNull("category_name", "categoryName", "category", "menu_section", "menuSection")
            ?: categoryId?.let { categoryNameById[it] }
            ?: ""

        return StoreItem(
            id = obj.optStringOrNull("id").orEmpty(),
            storeId = storeId,
            vertical = vertical.name,
            name = obj.optStringOrNull("name").orEmpty(),
            description = obj.optStringOrNull("description"),
            category = resolvedCategory,
            categoryId = categoryId,
            unitLabel = obj.optStringOrNull("unit_label", "unitLabel"),
            price = price,
            mrp = mrp.coerceAtLeast(price),
            veg = obj.optBooleanCompat("is_veg", "isVeg", "veg", default = true),
            recommended = obj.optBooleanCompat("is_recommended", "isRecommended", "recommended", default = false),
            stock = effectiveStock,
            maxQtyPerOrder = obj.optLongCompat("max_qty_per_order", "maxQtyPerOrder", default = 20L).toInt().coerceAtLeast(1),
            taxPct = obj.optDoubleOrNull("tax_pct", "taxPct") ?: 0.0,
            rating = obj.optDoubleOrNull("rating_avg", "ratingAvg", "rating") ?: 0.0,
            imageKey = obj.optStringOrNull("image_key", "imageKey"),
            imageUrl = obj.optStringOrNull("image_url", "imageUrl"),
            defaultVariantId = defaultVariantId,
            variants = variantsList,
            addOns = addOns,
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at", "updatedAt"))
        )
    }

    fun parseProvider(obj: JSONObject): ServiceProvider {
        val rawSkills = obj.optJSONArray("skills")
        val skills = rawSkills?.toStringList().orEmpty()
        val pkgIds = (obj.optJSONArray("package_ids") ?: obj.optJSONArray("packageIds"))?.toStringList().orEmpty()
        val svcTypeRaw = obj.optStringOrNull("service_type", "serviceType", "category_slug", "category_name")
            ?: skills.firstOrNull()
            ?: "ELECTRICIAN"
        val svcType = mapServiceType(svcTypeRaw)
        val visitPaise = obj.optLongCompat("visiting_fee_paise", "visitingFeePaise", default = -1L)
        val visitRupees = if (visitPaise >= 0L) paiseToRupees(visitPaise)
        else obj.optLongCompat("visiting_fee", "visitingFee", default = 0L)
        val startPaise = obj.optLongCompat("price_start_paise", "priceStartPaise", "base_price_paise", "basePricePaise", default = -1L)
        val startRupees = if (startPaise >= 0L) paiseToRupees(startPaise)
        else obj.optLongCompat("price_start", "priceStart", default = visitRupees)
        val (lat, lng) = extractGeoPair(obj.optJSONObject("location"))

        return ServiceProvider(
            id = obj.optStringOrNull("id").orEmpty(),
            name = obj.optStringOrNull("display_name", "displayName", "name", "full_name", "fullName").orEmpty(),
            serviceType = svcType.name,
            serviceTypeLabel = obj.optStringOrNull("service_type_label", "serviceTypeLabel") ?: svcType.label,
            rating = obj.optDoubleOrNull("rating_avg", "ratingAvg", "rating") ?: 0.0,
            reviewCount = obj.optLongCompat("rating_count", "ratingCount", "review_count", "reviewCount", default = 0L),
            experienceYears = obj.optLongCompat("experience_years", "experienceYears", default = 0L),
            priceStart = startRupees,
            visitingFee = visitRupees,
            etaMinutes = obj.optLongCompat("eta_minutes", "etaMinutes", default = 0L),
            bio = obj.optStringOrNull("bio"),
            skills = skills,
            packageIds = pkgIds,
            isAvailable = obj.optBooleanCompat("is_available", "isAvailable", "available", default = true),
            verified = obj.optBooleanCompat("verified", "is_verified", default = true),
            imageKey = obj.optStringOrNull("image_key", "imageKey"),
            imageUrl = obj.optStringOrNull("photo_url", "avatar_url", "image_url", "imageUrl"),
            accentHex = svcType.accentHex,
            lat = obj.optDoubleOrNull("lat", "latitude") ?: lat,
            lng = obj.optDoubleOrNull("lng", "longitude") ?: lng,
            serviceRadiusKm = obj.optDoubleOrNull("service_radius_km", "serviceRadiusKm"),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at", "updatedAt"))
        )
    }

    fun parseServicePackage(obj: JSONObject, categoryNameById: Map<String, String> = emptyMap()): ServicePackage {
        val catId = obj.optStringOrNull("category_id", "categoryId")
        val catName = obj.optStringOrNull("category_name", "categoryName", "category_tag", "categoryTag")
            ?: catId?.let { categoryNameById[it] }
        val svcType = mapServiceType(obj.optStringOrNull("service_type", "serviceType", "category_slug", "name") ?: catName)
        val pricePaise = obj.optLongCompat("base_price_paise", "basePricePaise", "price_paise", "pricePaise", default = -1L)
        val mrpPaise = obj.optLongCompat("mrp_paise", "mrpPaise", default = -1L)
        val visitPaise = obj.optLongCompat("visiting_fee_paise", "visitingFeePaise", default = -1L)
        val price = if (pricePaise >= 0L) paiseToRupees(pricePaise).toInt() else obj.optLongCompat("price", default = 0L).toInt()
        val mrp = if (mrpPaise >= 0L) paiseToRupees(mrpPaise).toInt() else obj.optLongCompat("mrp", default = price.toLong()).toInt()
        val visiting = if (visitPaise >= 0L) paiseToRupees(visitPaise).toInt() else obj.optLongCompat("visiting_fee", "visitingFee", default = 0L).toInt()
        val providerIds = (obj.optJSONArray("provider_ids") ?: obj.optJSONArray("providerIds"))?.toStringList().orEmpty()

        return ServicePackage(
            id = obj.optStringOrNull("id").orEmpty(),
            serviceType = svcType,
            categoryTag = catName ?: svcType.label,
            name = obj.optStringOrNull("name").orEmpty(),
            description = obj.optStringOrNull("description") ?: "",
            price = price,
            mrp = mrp.coerceAtLeast(price),
            durationMins = obj.optLongCompat("duration_minutes", "durationMinutes", "durationMins", default = 0L).toInt(),
            visitingFee = visiting,
            categoryId = catId,
            imageUrl = obj.optStringOrNull("image_url", "imageUrl"),
            providerIds = providerIds
        )
    }

    fun backfillProvidersFromPackages(
        providers: List<ServiceProvider>,
        packages: List<ServicePackage>
    ): List<ServiceProvider> {
        if (providers.isEmpty() || packages.isEmpty()) return providers
        return providers.map { p ->
            val matchedPkgs = packages.filter { pkg ->
                pkg.id in p.packageIds ||
                    p.id in pkg.providerIds ||
                    (p.packageIds.isEmpty() && pkg.serviceType.name == p.serviceType)
            }
            if (matchedPkgs.isEmpty()) return@map p
            val minPkgPrice = matchedPkgs.minOf { it.price.toLong() }
            val minVisit = matchedPkgs.minOf { it.visitingFee.toLong() }
            val mergedPackageIds = (p.packageIds + matchedPkgs.map { it.id }).distinct()
            p.copy(
                priceStart = if (p.priceStart == 149L || p.priceStart == 199L || p.priceStart <= 0L) minPkgPrice else minOf(p.priceStart, minPkgPrice),
                visitingFee = if (p.visitingFee == 99L || p.visitingFee <= 0L) minVisit else p.visitingFee,
                packageIds = mergedPackageIds
            )
        }
    }

    fun parseBanner(obj: JSONObject, index: Int): Banner {
        val vertical = mapVertical(obj.optStringOrNull("vertical"))
        val actionType = obj.optStringOrNull("action_type", "actionType")
        val actionValue = obj.optStringOrNull("action_value", "actionValue")
        val couponCode = obj.optStringOrNull("coupon_code", "couponCode")
            ?: if (actionType.equals("coupon", ignoreCase = true) && !actionValue.isNullOrBlank()) actionValue.uppercase() else null
        return Banner(
            id = obj.optStringOrNull("id") ?: "banner_$index",
            title = obj.optStringOrNull("title").orEmpty(),
            subtitle = obj.optStringOrNull("subtitle").orEmpty(),
            ctaLabel = obj.optStringOrNull("cta_label", "ctaLabel").orEmpty(),
            vertical = vertical.name,
            badge = obj.optStringOrNull("badge"),
            imageKey = obj.optStringOrNull("image_key", "imageKey").orEmpty(),
            imageUrl = obj.optStringOrNull("image_url", "imageUrl"),
            accentHex = obj.optStringOrNull("accent_hex", "accentHex"),
            couponCode = couponCode,
            actionType = actionType,
            actionValue = actionValue,
            sortOrder = obj.optLongCompat("sort_order", "sortOrder", default = index.toLong()),
            active = obj.optBooleanCompat("is_active", "isActive", "active", default = true)
        )
    }

    fun parseCoupon(obj: JSONObject): Coupon {
        val rawCode = obj.optStringOrNull("code").orEmpty().uppercase()
        val rawType = obj.optStringOrNull("discount_type", "discountType").orEmpty()
        val type = if (rawType.equals("percent", ignoreCase = true) || rawType.equals("percentage", ignoreCase = true)) {
            "PERCENT"
        } else {
            "FLAT"
        }
        val valPaise = obj.optLongCompat("discount_value_paise", "discountValuePaise", "discount_paise", "discountPaise", default = -1L)
        val rawVal = if (type == "PERCENT") {
            obj.optLongCompat("discount_pct", "discountPct", "discount_value", "discountValue", default = 0L)
        } else if (valPaise >= 0L) {
            paiseToRupees(valPaise)
        } else {
            val v = obj.optLongCompat("discount_value", "discountValue", default = 0L)
            if (v >= 100L) paiseToRupees(v) else v
        }
        val minPaise = obj.optLongCompat("min_order_paise", "minOrderPaise", default = -1L)
        val minOrder = if (minPaise >= 0L) paiseToRupees(minPaise) else obj.optLongCompat("min_order", "minOrder", default = 0L)
        val maxPaise = obj.optLongCompat("max_discount_paise", "maxDiscountPaise", default = -1L)
        val maxDiscount = if (maxPaise >= 0L) paiseToRupees(maxPaise) else obj.optLongCompat("max_discount", "maxDiscount", default = rawVal)

        return Coupon(
            id = obj.optStringOrNull("id", "coupon_id", "couponId") ?: rawCode,
            code = rawCode,
            title = obj.optStringOrNull("title") ?: if (type == "PERCENT") "$rawVal% OFF" else "Flat ₹$rawVal OFF",
            description = obj.optStringOrNull("description"),
            discountType = type,
            discountValue = rawVal,
            minOrder = minOrder,
            maxDiscount = maxDiscount.coerceAtLeast(if (type == "FLAT") rawVal else 0L),
            category = obj.optStringOrNull("vertical", "category")?.uppercase() ?: "ALL",
            stackableWithCoins = obj.optBooleanCompat("stackable_with_coins", "stackableWithCoins", default = true),
            firstOrderOnly = obj.optBooleanCompat("first_order_only", "firstOrderOnly", default = false),
            perUserLimit = obj.optLongCompat("per_user_limit", "perUserLimit", default = -1L).takeIf { it > 0L },
            active = obj.optBooleanCompat("is_active", "isActive", "active", "valid", default = true)
        )
    }

    fun parseSubstitution(obj: JSONObject): OrderSubstitutionDto {
        val suggestedPaise = obj.optLongCompat("suggested_price_paise", "suggestedPricePaise", "replacement_price_paise", default = -1L)
        val suggestedPrice = if (suggestedPaise >= 0L) paiseToRupees(suggestedPaise) else obj.optLongCompat("suggested_price", "replacement_price", default = 0L)
        return OrderSubstitutionDto(
            id = obj.optStringOrNull("id", "substitution_id").orEmpty(),
            orderItemId = obj.optStringOrNull("order_item_id", "orderItemId").orEmpty(),
            originalName = obj.optStringOrNull("original_name", "original_item_name", "item_name") ?: "Out of stock item",
            suggestedItemId = obj.optStringOrNull("suggested_item_id", "replacement_item_id").orEmpty(),
            suggestedName = obj.optStringOrNull("suggested_item_name", "replacement_name", "suggested_name") ?: "Suggested substitute",
            suggestedPrice = suggestedPrice,
            status = (obj.optStringOrNull("status") ?: "PENDING").uppercase(),
            reason = obj.optStringOrNull("reason", "note")
        )
    }

    fun parseOrder(obj: JSONObject): Order {
        val itemsArr = obj.optJSONArray("items") ?: obj.optJSONArray("order_items") ?: JSONArray()
        val parsedSubstitutions = mutableListOf<OrderSubstitutionDto>()
        val subsArr = obj.optJSONArray("substitutions") ?: obj.optJSONArray("substitution_requests")
        if (subsArr != null) {
            for (i in 0 until subsArr.length()) {
                subsArr.optJSONObject(i)?.let { parsedSubstitutions.add(parseSubstitution(it)) }
            }
        }
        val lineItems = buildList {
            for (i in 0 until itemsArr.length()) {
                val itObj = itemsArr.optJSONObject(i) ?: continue
                val unitPaise = itObj.optLongCompat("unit_price_paise", "unitPricePaise", "price_paise", default = -1L)
                val unitPrice = if (unitPaise >= 0L) paiseToRupees(unitPaise) else itObj.optLongCompat("unit_price", "price", default = 0L)
                val addOnPaise = itObj.optLongCompat("addon_total_paise", "addons_paise", "addonTotalPaise", "addonsTotalPaise", default = -1L)
                val addOnTotal = if (addOnPaise >= 0L) paiseToRupees(addOnPaise) else itObj.optLongCompat("addon_total", default = 0L)
                val addOnNamesArr = itObj.optJSONArray("addon_names") ?: itObj.optJSONArray("addonNames") ?: JSONArray()
                val addOnNames = addOnNamesArr.toStringList().ifEmpty {
                    val snapshot = itObj.optJSONArray("addonsSnapshot") ?: JSONArray()
                    buildList {
                        for (j in 0 until snapshot.length()) {
                            snapshot.optJSONObject(j)?.optStringOrNull("name")?.let { add(it) }
                        }
                    }
                }
                val lineOrderItemId = itObj.optStringOrNull("order_item_id", "orderItemId", "id").orEmpty()
                val subObj = itObj.optJSONObject("substitution") ?: itObj.optJSONObject("substitution_request")
                    ?: itObj.optJSONObject("substitutionPayload")?.let { proposal ->
                        JSONObject().apply {
                            put("id", lineOrderItemId)
                            put("order_item_id", lineOrderItemId)
                            put("original_name", itObj.optStringOrNull("itemNameSnapshot", "item_name"))
                            put("replacement_item_id", proposal.optStringOrNull("replacementItemId"))
                            put("replacement_name", proposal.optStringOrNull("replacementName"))
                            put("replacement_price_paise", proposal.optLongCompat("replacementPricePaise"))
                            put("reason", proposal.optStringOrNull("reason"))
                            put("status", if (itObj.optStringOrNull("substitutionStatus") == "proposed") "PENDING"
                                else itObj.optStringOrNull("substitutionStatus") ?: "PENDING")
                        }
                    }
                val lineSub = subObj?.let(::parseSubstitution)?.also { parsed ->
                    if (parsedSubstitutions.none { it.orderItemId == parsed.orderItemId && it.id == parsed.id }) {
                        parsedSubstitutions.add(parsed)
                    }
                }
                add(
                    OrderLineItem(
                        itemId = itObj.optStringOrNull("item_id", "itemId").orEmpty(),
                        name = itObj.optStringOrNull("item_name", "itemName", "itemNameSnapshot", "name") ?: "Item",
                        quantity = itObj.optLongCompat("quantity", "qty", default = 1L),
                        unitPrice = unitPrice,
                        addOnTotal = addOnTotal,
                        addOnNames = addOnNames,
                        veg = itObj.optBooleanCompat("is_veg", "isVeg", "veg", default = true),
                        unitLabel = itObj.optStringOrNull("unit_label", "unitLabel").orEmpty(),
                        orderItemId = lineOrderItemId,
                        substitution = lineSub
                    )
                )
            }
        }
        val addrSnap = obj.optJSONObject("address_snapshot") ?: obj.optJSONObject("addressSnapshot")
        val addrText = obj.optStringOrNull("address_text", "addressText")
            ?: addrSnap?.let {
                listOfNotNull(
                    it.optStringOrNull("line1", "full_address", "fullAddress"),
                    it.optStringOrNull("landmark"),
                    it.optStringOrNull("city")
                ).joinToString(", ")
            }
            ?: ""

        fun money(paiseKey: String, altPaiseKey: String, rupeesKey: String): Long {
            val p = obj.optLongCompat(paiseKey, altPaiseKey, default = -1L)
            return if (p >= 0L) paiseToRupees(p) else obj.optLongCompat(rupeesKey, default = 0L)
        }

        val storeObj = obj.optJSONObject("store")
        val (pickupLat, pickupLng) = extractGeoPair(
            obj.optJSONObject("pickup_location")
                ?: obj.optJSONObject("pickupLocation")
                ?: obj.optJSONObject("store_location")
                ?: obj.optJSONObject("storeLocation")
                ?: storeObj
                ?: storeObj?.optJSONObject("location")
        )
        val (dropLat, dropLng) = extractGeoPair(
            obj.optJSONObject("drop_location")
                ?: obj.optJSONObject("dropLocation")
                ?: obj.optJSONObject("delivery_location")
                ?: obj.optJSONObject("deliveryLocation")
                ?: obj.optJSONObject("delivery_address")
                ?: obj.optJSONObject("shipping_address")
                ?: addrSnap
                ?: addrSnap?.optJSONObject("location")
        )
        val (riderLat, riderLng) = extractGeoPair(
            obj.optJSONObject("rider_location")
                ?: obj.optJSONObject("riderLocation")
                ?: obj.optJSONObject("live_rider_location")
        )
        val riderObj = obj.optJSONObject("rider")
            ?: obj.optJSONObject("delivery_partner")
            ?: obj.optJSONObject("driver")
        val rawOtp = obj.optStringOrNull(
            "delivery_otp",
            "deliveryOtp",
            "delivery_otp_owner_only",
            "handover_otp",
            "handoverOtp",
            "otp",
            "delivery_code"
        )?.trim().orEmpty().takeIf { it.isNotBlank() && it != "0000" }.orEmpty()
        val parsedEta = obj.optLongCompat(
            "eta_minutes",
            "etaMinutes",
            "estimated_minutes",
            "estimated_delivery_minutes",
            default = 0L
        ).coerceAtLeast(0L)

        return Order(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            storeId = obj.optStringOrNull("store_id", "storeId").orEmpty(),
            storeName = obj.optStringOrNull("store_name", "storeName")
                ?: obj.optJSONObject("store")?.optStringOrNull("name", "store_name")
                ?: "Quiki Store",
            vertical = mapVertical(obj.optStringOrNull("vertical")).name,
            items = lineItems,
            subtotal = money("subtotal_paise", "subtotalPaise", "subtotal"),
            packingFee = money("packing_fee_paise", "packingFeePaise", "packing_fee"),
            taxAmount = money("tax_paise", "taxPaise", "tax_amount"),
            tipAmount = money("tip_paise", "tipPaise", "tip_amount"),
            deliveryFee = money("delivery_fee_paise", "deliveryFeePaise", "delivery_fee"),
            platformFee = money("platform_fee_paise", "platformFeePaise", "platform_fee"),
            discount = money("discount_paise", "discountPaise", "discount"),
            couponCode = obj.optStringOrNull("coupon_code", "couponCode"),
            coinsRedeemed = obj.optLongCompat("coins_redeemed", "coinsRedeemed", default = 0L),
            coinDiscount = money("coin_discount_paise", "coinDiscountPaise", "coin_discount"),
            coinsEarned = obj.optLongCompat("coins_earned", "coinsEarned", default = 0L),
            paymentStatus = (obj.optStringOrNull("payment_status", "paymentStatus") ?: "pending").uppercase(),
            paymentId = obj.optStringOrNull("payment_id", "paymentId"),
            total = money("total_paise", "totalPaise", "total"),
            addressText = addrText,
            paymentMethod = mapPaymentMethod(obj.optStringOrNull("payment_method", "paymentMethod")).name,
            status = mapOrderStatus(obj.optStringOrNull("status")).name,
            deliveryOtp = rawOtp,
            etaMinutes = parsedEta,
            distanceKm = obj.optDoubleOrNull("distance_km", "distanceKm"),
            speedKmh = obj.optDoubleOrNull("speed_kmh", "speedKmh"),
            statusChangedAtMs = System.currentTimeMillis(),
            reviewed = obj.optBooleanCompat("reviewed", default = false),
            userRating = obj.optLongCompat("user_rating", "userRating", default = -1L).takeIf { it > 0L },
            orderNo = obj.optStringOrNull("order_no", "orderNo"),
            riderName = riderObj?.optStringOrNull("full_name", "fullName", "name") ?: obj.optStringOrNull("rider_name", "riderName"),
            riderPhone = riderObj?.optStringOrNull("phone") ?: obj.optStringOrNull("rider_phone", "riderPhone"),
            riderLat = obj.optDoubleOrNull("rider_lat", "riderLat") ?: riderLat,
            riderLng = obj.optDoubleOrNull("rider_lng", "riderLng") ?: riderLng,
            pickupLat = obj.optDoubleOrNull("pickup_lat", "pickupLat") ?: pickupLat,
            pickupLng = obj.optDoubleOrNull("pickup_lng", "pickupLng") ?: pickupLng,
            dropLat = obj.optDoubleOrNull("drop_lat", "dropLat") ?: dropLat,
            dropLng = obj.optDoubleOrNull("drop_lng", "dropLng") ?: dropLng,
            trackingChannel = obj.optStringOrNull("tracking_channel", "trackingChannel"),
            riderChannel = obj.optStringOrNull("rider_channel", "riderChannel"),
            substitutions = parsedSubstitutions,
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt")),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at", "updatedAt"))
        )
    }

    fun parseBookingExtra(obj: JSONObject): BookingExtraDto {
        val amtPaise = obj.optLongCompat("amount_paise", "amountPaise", "price_paise", "totalCostPaise", "total_cost_paise", default = -1L)
        val amt = if (amtPaise >= 0L) paiseToRupees(amtPaise) else obj.optLongCompat("amount", "price", default = 0L)
        return BookingExtraDto(
            id = obj.optStringOrNull("id", "extra_id").orEmpty(),
            title = obj.optStringOrNull("title", "name", "reason") ?: "Extra Charge",
            description = obj.optStringOrNull("description", "notes"),
            amount = amt,
            status = when (val status = (obj.optStringOrNull("status") ?: "PENDING").uppercase()) {
                "REQUESTED" -> "PENDING"
                else -> status
            }
        )
    }

    fun parseBooking(obj: JSONObject): Booking {
        val svcType = mapServiceType(obj.optStringOrNull("service_type", "serviceType", "package_name", "service_type_label"))
        fun money(paiseKey: String, altPaiseKey: String, rupeesKey: String): Long {
            val p = obj.optLongCompat(paiseKey, altPaiseKey, default = -1L)
            return if (p >= 0L) paiseToRupees(p) else obj.optLongCompat(rupeesKey, default = 0L)
        }
        val addrSnap = obj.optJSONObject("address_snapshot") ?: obj.optJSONObject("addressSnapshot")
        val addrText = obj.optStringOrNull("address_text", "addressText")
            ?: addrSnap?.let {
                listOfNotNull(
                    it.optStringOrNull("line1", "full_address", "fullAddress"),
                    it.optStringOrNull("landmark"),
                    it.optStringOrNull("city")
                ).joinToString(", ")
            }
            ?: ""
        val providerObj = obj.optJSONObject("provider")
        val slotStart = obj.optStringOrNull("scheduled_start", "scheduledStart", "slot_start")
        val slotLabel = obj.optStringOrNull("slot_label", "slotLabel", "slot")
            ?: slotStart?.let { formatServiceSlot(it) }
            ?: "Scheduled"
        val extrasArr = obj.optJSONArray("extras") ?: obj.optJSONArray("booking_extras") ?: obj.optJSONArray("extra_charges")
        val extras = buildList {
            if (extrasArr != null) {
                for (i in 0 until extrasArr.length()) {
                    extrasArr.optJSONObject(i)?.let { add(parseBookingExtra(it)) }
                }
            }
        }

        return Booking(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            providerId = obj.optStringOrNull("provider_id", "providerId").orEmpty(),
            providerName = providerObj?.optStringOrNull("display_name", "displayName", "name")
                ?: obj.optStringOrNull("provider_name", "providerName", "package_name")
                ?: "Service Pro",
            serviceType = svcType.name,
            serviceTypeLabel = svcType.label,
            dateKey = obj.optStringOrNull("date_key", "dateKey") ?: slotStart?.take(10).orEmpty(),
            dateLabel = obj.optStringOrNull("date_label", "dateLabel") ?: slotStart?.take(10) ?: "Today",
            slot = slotLabel,
            slotKey = "${obj.optStringOrNull("provider_id", "providerId").orEmpty()}_${slotStart ?: slotLabel}",
            scheduledStart = slotStart,
            packageId = obj.optStringOrNull("package_id", "packageId").orEmpty(),
            addressText = addrText,
            notes = obj.optStringOrNull("notes"),
            visitingFee = money("visiting_fee_paise", "visitingFeePaise", "visiting_fee"),
            estimatedPrice = money("package_price_paise", "packagePricePaise", "estimated_price").takeIf { it > 0L }
                ?: money("price_paise", "pricePaise", "price"),
            platformFee = money("platform_fee_paise", "platformFeePaise", "platform_fee"),
            total = money("total_paise", "totalPaise", "total"),
            paymentMethod = mapPaymentMethod(obj.optStringOrNull("payment_method", "paymentMethod")).name,
            coinsRedeemed = obj.optLongCompat("coins_redeemed", "coinsRedeemed", default = 0L),
            coinDiscount = money("coin_discount_paise", "coinDiscountPaise", "coin_discount"),
            coinsEarned = obj.optLongCompat("coins_earned", "coinsEarned", default = 0L),
            paymentStatus = (obj.optStringOrNull("payment_status", "paymentStatus") ?: "pending").uppercase(),
            paymentId = obj.optStringOrNull("payment_id", "paymentId"),
            status = mapBookingStatus(obj.optStringOrNull("status")).name,
            otp = obj.optStringOrNull("start_otp", "startOtp", "start_otp_owner_only", "otp").orEmpty(),
            statusChangedAtMs = System.currentTimeMillis(),
            reviewed = obj.optBooleanCompat("reviewed", default = false),
            userRating = obj.optLongCompat("user_rating", "userRating", default = -1L).takeIf { it > 0L },
            bookingNo = obj.optStringOrNull("booking_no", "bookingNo"),
            providerPhone = providerObj?.optStringOrNull("phone") ?: obj.optStringOrNull("provider_phone", "providerPhone"),
            providerLat = obj.optDoubleOrNull("provider_lat", "providerLat"),
            providerLng = obj.optDoubleOrNull("provider_lng", "providerLng"),
            dropLat = obj.optDoubleOrNull("drop_lat", "dropLat"),
            dropLng = obj.optDoubleOrNull("drop_lng", "dropLng"),
            trackingChannel = obj.optStringOrNull("tracking_channel", "trackingChannel"),
            extras = extras,
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt")),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at", "updatedAt"))
        )
    }

    fun parseBookingInvoice(obj: JSONObject, bookingIdFallback: String = ""): BookingInvoiceDto {
        val inv = obj.optJSONObject("invoice") ?: obj
        val breakdown = inv.optJSONObject("breakdown")
        fun money(vararg keys: String): Long {
            val top = inv.optLongCompat(*keys, default = -1L)
            if (top >= 0L) return paiseToRupees(top)
            val nested = breakdown?.optLongCompat(*keys, default = -1L) ?: -1L
            return if (nested >= 0L) paiseToRupees(nested) else 0L
        }
        val extrasArr = inv.optJSONArray("extras") ?: JSONArray()
        val extras = buildList {
            for (i in 0 until extrasArr.length()) {
                val e = extrasArr.optJSONObject(i) ?: continue
                val unitPaise = e.optLongCompat("unit_cost_paise", "unitCostPaise", default = 0L)
                val amtPaise = e.optLongCompat("amount_paise", "total_cost_paise", "totalCostPaise", default = unitPaise)
                add(
                    BookingInvoiceExtraDto(
                        id = e.optStringOrNull("id").orEmpty(),
                        description = e.optStringOrNull("description", "title") ?: "Extra work",
                        qty = e.optLongCompat("qty", "quantity", default = 1L),
                        unitCost = paiseToRupees(unitPaise),
                        amount = paiseToRupees(amtPaise),
                        status = (e.optStringOrNull("status") ?: "REQUESTED").uppercase()
                    )
                )
            }
        }
        return BookingInvoiceDto(
            bookingId = inv.optStringOrNull("booking_id", "bookingId") ?: bookingIdFallback,
            bookingNo = inv.optStringOrNull("booking_no", "bookingNo") ?: "BKG-${bookingIdFallback.take(8).uppercase()}",
            status = (inv.optStringOrNull("status") ?: "").uppercase(),
            issuedAt = inv.optStringOrNull("issued_at", "issuedAt", "created_at", "createdAt"),
            providerName = inv.optStringOrNull("provider_name", "providerName") ?: "Quiki Pro",
            packageName = inv.optStringOrNull("package_name", "packageName") ?: "Home Service",
            serviceType = inv.optStringOrNull("service_type", "serviceType") ?: "Home Service",
            addressText = inv.optStringOrNull("address_text", "addressText").orEmpty(),
            paymentMethod = mapPaymentMethod(inv.optStringOrNull("payment_method", "paymentMethod")).label,
            paymentStatus = (inv.optStringOrNull("payment_status", "paymentStatus") ?: "PENDING").uppercase(),
            packagePrice = money("price_paise", "package_price_paise", "packagePricePaise"),
            visitingFee = money("visiting_fee_paise", "visitingFeePaise"),
            taxAmount = money("tax_paise", "taxPaise"),
            platformFee = money("platform_fee_paise", "platformFeePaise"),
            extrasTotal = money("extras_total_paise", "extrasTotalPaise"),
            discount = money("discount_paise", "coupon_discount_paise", "couponDiscountPaise"),
            total = money("total_paise", "totalPaise"),
            extras = extras
        )
    }

    fun parseOrderInvoice(obj: JSONObject, orderIdFallback: String = ""): OrderInvoiceDto {
        val inv = obj.optJSONObject("invoice") ?: obj
        val breakdown = inv.optJSONObject("breakdown")
        fun money(vararg keys: String): Long {
            val top = inv.optLongCompat(*keys, default = -1L)
            if (top >= 0L) return paiseToRupees(top)
            val nested = breakdown?.optLongCompat(*keys, default = -1L) ?: -1L
            return if (nested >= 0L) paiseToRupees(nested) else 0L
        }
        val itemsArr = inv.optJSONArray("items") ?: inv.optJSONArray("line_items") ?: JSONArray()
        val lineItems = buildList {
            for (i in 0 until itemsArr.length()) {
                val itObj = itemsArr.optJSONObject(i) ?: continue
                val unitPaise = itObj.optLongCompat("unit_price_paise", "unitPricePaise", "price_paise", default = -1L)
                val unitPrice = if (unitPaise >= 0L) paiseToRupees(unitPaise) else itObj.optLongCompat("unit_price", "price", default = 0L)
                val addOnPaise = itObj.optLongCompat("addons_total_paise", "addonsTotalPaise", "addon_total_paise", default = -1L)
                val addOnTotal = if (addOnPaise >= 0L) paiseToRupees(addOnPaise) else 0L
                add(
                    OrderLineItem(
                        itemId = itObj.optStringOrNull("item_id", "itemId").orEmpty(),
                        name = itObj.optStringOrNull("item_name", "itemNameSnapshot", "itemName", "name") ?: "Item",
                        quantity = itObj.optLongCompat("quantity", "qty", default = 1L),
                        unitPrice = unitPrice,
                        addOnTotal = addOnTotal
                    )
                )
            }
        }
        val addrObj = inv.optJSONObject("customer_address")
        val resolvedAddress = inv.optStringOrNull("address_text", "addressText")?.takeIf { it.isNotBlank() }
            ?: addrObj?.let {
                listOfNotNull(
                    it.optStringOrNull("line1", "full_address"),
                    it.optStringOrNull("landmark"),
                    it.optStringOrNull("city"),
                    it.optStringOrNull("pincode")
                ).filter { s -> s.isNotBlank() }.joinToString(", ")
            }.orEmpty()
        return OrderInvoiceDto(
            orderId = inv.optStringOrNull("order_id", "orderId") ?: orderIdFallback,
            invoiceNo = inv.optStringOrNull("invoice_no", "invoiceNo", "order_no", "receipt_no") ?: "INV-${orderIdFallback.take(8).uppercase()}",
            issuedAt = inv.optStringOrNull("issued_at", "issuedAt", "created_at", "createdAt"),
            storeName = inv.optStringOrNull("store_name", "storeName") ?: "Quiki Partner Store",
            customerName = inv.optStringOrNull("customer_name", "customerName") ?: "Customer",
            addressText = resolvedAddress,
            paymentMethod = mapPaymentMethod(inv.optStringOrNull("payment_method", "paymentMethod")).label,
            paymentStatus = (inv.optStringOrNull("payment_status", "paymentStatus") ?: "PENDING").uppercase(),
            subtotal = money("subtotal_paise", "subtotalPaise").let { if (it > 0L) it else inv.optLongCompat("subtotal", default = 0L) },
            packingFee = money("packing_fee_paise", "packingFeePaise"),
            deliveryFee = money("delivery_fee_paise", "deliveryFeePaise"),
            platformFee = money("platform_fee_paise", "platformFeePaise"),
            taxAmount = money("tax_paise", "taxPaise", "gst_paise"),
            tipAmount = money("tip_paise", "tipPaise"),
            discount = money("discount_paise", "discountPaise", "coupon_discount_paise", "couponDiscountPaise"),
            coinDiscount = money("coin_discount_paise", "coinDiscountPaise"),
            total = money("total_paise", "totalPaise").let { if (it > 0L) it else inv.optLongCompat("total", default = 0L) },
            lineItems = lineItems
        )
    }

    fun parseOrderContacts(obj: JSONObject, orderIdFallback: String = ""): OrderContactsDto {
        val riderObj = obj.optJSONObject("rider")
        val storeObj = obj.optJSONObject("store")
        return OrderContactsDto(
            orderId = obj.optStringOrNull("order_id", "orderId") ?: orderIdFallback,
            riderName = riderObj?.optStringOrNull("name", "full_name") ?: obj.optStringOrNull("rider_name", "riderName"),
            riderPhoneMasked = riderObj?.optStringOrNull("phone_masked", "masked_phone", "phone")
                ?: obj.optStringOrNull("rider_phone_masked", "rider_phone"),
            storeName = storeObj?.optStringOrNull("name") ?: obj.optStringOrNull("store_name", "storeName"),
            storePhoneMasked = storeObj?.optStringOrNull("phone_masked", "masked_phone", "phone")
                ?: obj.optStringOrNull("store_phone_masked", "store_phone"),
            supportPhone = obj.optStringOrNull("support_phone", "supportPhone", "helpline")
        )
    }

    fun parseWarrantyClaim(obj: JSONObject): WarrantyClaimDto {
        return WarrantyClaimDto(
            id = obj.optStringOrNull("id").orEmpty(),
            bookingId = obj.optStringOrNull("booking_id", "bookingId").orEmpty(),
            reason = obj.optStringOrNull("reason", "issue") ?: "Service follow-up",
            description = obj.optStringOrNull("description", "details"),
            status = (obj.optStringOrNull("status") ?: "OPEN").uppercase(),
            resolutionNote = obj.optStringOrNull("resolution_note", "resolutionNote"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }

    fun parseRefundRecord(obj: JSONObject): RefundRecord {
        val amtPaise = obj.optLongCompat("amount_paise", "amountPaise", default = -1L)
        val amt = if (amtPaise >= 0L) paiseToRupees(amtPaise) else obj.optLongCompat("amount", default = 0L)
        return RefundRecord(
            id = obj.optStringOrNull("id", "refund_id").orEmpty(),
            entityType = obj.optStringOrNull("entity_type", "entityType", "reference_type") ?: "order",
            entityId = obj.optStringOrNull("entity_id", "entityId", "order_id", "booking_id").orEmpty(),
            amount = amt,
            status = (obj.optStringOrNull("status") ?: "PENDING").uppercase(),
            reason = obj.optStringOrNull("reason", "note", "reasonCode"),
            method = obj.optStringOrNull("method", "refund_to"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }

    fun parseTicketMessage(obj: JSONObject): TicketMessage {
        return TicketMessage(
            id = obj.optStringOrNull("id").orEmpty(),
            senderRole = obj.optStringOrNull("sender_role", "senderRole", "role") ?: "customer",
            senderName = obj.optStringOrNull("sender_name", "senderName"),
            message = obj.optStringOrNull("message", "body", "content").orEmpty(),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }

    fun parseSupportTicket(obj: JSONObject): SupportTicket {
        val msgsArr = obj.optJSONArray("messages")
        val msgs = buildList {
            if (msgsArr != null) {
                for (i in 0 until msgsArr.length()) {
                    msgsArr.optJSONObject(i)?.let { add(parseTicketMessage(it)) }
                }
            }
        }
        return SupportTicket(
            id = obj.optStringOrNull("id").orEmpty(),
            ticketNo = obj.optStringOrNull("ticket_no", "ticketNo"),
            category = obj.optStringOrNull("category") ?: "order_issue",
            subject = obj.optStringOrNull("subject", "title") ?: "Support Request",
            description = obj.optStringOrNull("description", "message") ?: "",
            status = (obj.optStringOrNull("status") ?: "OPEN").uppercase(),
            priority = (obj.optStringOrNull("priority") ?: "NORMAL").uppercase(),
            orderId = obj.optStringOrNull("order_id", "orderId"),
            bookingId = obj.optStringOrNull("booking_id", "bookingId"),
            messages = msgs,
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt")),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at", "updatedAt"))
        )
    }

    fun parseConsentRecord(obj: JSONObject): ConsentRecord {
        return ConsentRecord(
            id = obj.optStringOrNull("id").orEmpty(),
            purpose = obj.optStringOrNull("purpose", "consent_type") ?: "essential_processing",
            granted = obj.optBooleanCompat("granted", "is_granted", "accepted", default = false),
            version = obj.optStringOrNull("notice_version", "noticeVersion", "version", "policy_version"),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at", "updatedAt", "created_at"))
        )
    }

    fun parsePrivacyRequest(obj: JSONObject): PrivacyRequestDto {
        return PrivacyRequestDto(
            id = obj.optStringOrNull("id").orEmpty(),
            requestType = (obj.optStringOrNull("request_type", "requestType", "type") ?: "ACCESS").uppercase(),
            status = (obj.optStringOrNull("status") ?: "SUBMITTED").uppercase(),
            details = obj.optStringOrNull("details", "reason", "notes"),
            resolutionNote = obj.optStringOrNull("resolution_note", "resolutionNote"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }

    fun parseReferralsSummary(obj: JSONObject): ReferralsSummaryDto {
        val arr = obj.optJSONArray("referrals") ?: obj.optJSONArray("history") ?: obj.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                add(
                    ReferralHistoryItem(
                        id = r.optStringOrNull("id").orEmpty().ifBlank { "ref_$i" },
                        friendName = r.optStringOrNull("referee_name", "friend_name", "full_name", "name") ?: "Friend",
                        status = (r.optStringOrNull("status") ?: "COMPLETED").uppercase(),
                        rewardCoins = r.optLongCompat("reward_coins", "coins", "bonus_coins", default = 50L),
                        createdAt = parseTimestamp(r.optStringOrNull("created_at", "createdAt"))
                    )
                )
            }
        }
        val count = obj.optLongCompat("referral_count", "referralCount", "total_referrals", default = items.size.toLong())
        return ReferralsSummaryDto(
            referralCode = obj.optStringOrNull("referral_code", "referralCode", "code").orEmpty(),
            referralCount = count,
            bonusEarnedCoins = obj.optLongCompat("bonus_earned_coins", "total_coins_earned", default = count * 50L),
            referrals = items
        )
    }

    fun parseNotification(obj: JSONObject): AppNotification {
        val dataObj = obj.optJSONObject("data")
        val refId = obj.optStringOrNull("reference_id", "referenceId")
            ?: dataObj?.optStringOrNull("order_id", "booking_id", "reference_id")
        return AppNotification(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            title = obj.optStringOrNull("title") ?: "Quiki Update",
            body = obj.optStringOrNull("body") ?: "",
            type = (obj.optStringOrNull("type") ?: "SYSTEM").uppercase(),
            referenceId = refId,
            read = obj.optStringOrNull("read_at", "readAt") != null || obj.optBooleanCompat("read", "is_read", default = false),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }

    fun parseWalletTransaction(obj: JSONObject): WalletTransaction {
        val rawAmt = obj.optLongCompat("amount_paise", "amountPaise", "amount", default = 0L)
        val typeRaw = (obj.optStringOrNull("type", "entry_type", "entryType") ?: "credit").uppercase()
        val rupees = paiseToRupees(kotlin.math.abs(rawAmt))
        val mappedType = when {
            typeRaw in setOf("DEBIT", "REDEEM", "ORDER_DEBIT", "BOOKING_DEBIT", "ADJUSTMENT_DEBIT") || rawAmt < 0L -> "DEBIT"
            typeRaw in setOf("REFUND", "REFUND_CREDIT") -> "REFUND"
            else -> "CREDIT"
        }
        val absRupees = rupees.coerceAtLeast(if (rawAmt != 0L) 1L else 0L)
        return WalletTransaction(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            title = obj.optStringOrNull("title", "description") ?: typeRaw.replace('_', ' '),
            amount = if (mappedType == "DEBIT") -absRupees else absRupees,
            type = mappedType,
            paymentMethod = obj.optStringOrNull("payment_method", "paymentMethod") ?: "RAZORPAY",
            paymentId = obj.optStringOrNull("payment_id", "paymentId"),
            referenceId = obj.optStringOrNull("reference_id", "referenceId"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }

    fun parseCoinTransaction(obj: JSONObject): CoinTransaction {
        val rawAmt = obj.optLongCompat("amount", default = 0L)
        val typeRaw = (obj.optStringOrNull("type", "entry_type", "entryType") ?: "EARN").uppercase()
        return CoinTransaction(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            title = obj.optStringOrNull("title", "description") ?: typeRaw.replace('_', ' '),
            amount = kotlin.math.abs(rawAmt),
            type = if (typeRaw in setOf("REDEEM", "DEBIT", "COIN_REDEEM", "COIN_EXPIRE", "COIN_REVERSAL") || rawAmt < 0L) "SPEND" else "EARN",
            referenceId = obj.optStringOrNull("reference_id", "referenceId"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }

    fun parseReview(obj: JSONObject): Review {
        return Review(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            userName = obj.optStringOrNull("user_name", "userName") ?: "Quiki Customer",
            targetId = obj.optStringOrNull("target_id", "targetId").orEmpty(),
            targetName = obj.optStringOrNull("target_name", "targetName").orEmpty(),
            targetType = (obj.optStringOrNull("target_type", "targetType") ?: "ORDER").uppercase(),
            sourceId = obj.optStringOrNull("order_id", "orderId", "booking_id", "bookingId").orEmpty(),
            rating = obj.optLongCompat("rating", default = 5L),
            comment = obj.optStringOrNull("comment"),
            published = obj.optBooleanCompat("published", "is_published", default = true),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at", "createdAt"))
        )
    }
}
