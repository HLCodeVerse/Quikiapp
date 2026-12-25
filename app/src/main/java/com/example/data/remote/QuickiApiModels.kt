package com.example.data.remote

import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CoinTransaction
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.model.WalletTransaction
import com.example.data.seed.ServicePackage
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
    val totalPaise: Long
)

data class ServiceSlotOption(
    val label: String,
    val startIso: String?,
    val endIso: String?,
    val available: Boolean = true
)

data class HomeResponseDto(
    val banners: List<Banner>,
    val stores: List<Store>,
    val items: List<StoreItem>,
    val providers: List<ServiceProvider>,
    val packages: List<ServicePackage>,
    val serviceable: Boolean,
    val serviceabilityReason: String?
)

data class SearchResponseDto(
    val stores: List<Store>,
    val items: List<StoreItem>,
    val providers: List<ServiceProvider>,
    val packages: List<ServicePackage>
)

data class TrackingSnapshotDto(
    val entityId: String,
    val status: String,
    val etaMinutes: Long?,
    val riderName: String?,
    val riderPhone: String?,
    val riderLat: Double?,
    val riderLng: Double?,
    val pickupLat: Double?,
    val pickupLng: Double?,
    val dropLat: Double?,
    val dropLng: Double?,
    val trackingChannel: String?,
    val riderChannel: String?
)

data class WsEvent(
    val channel: String,
    val type: String,
    val payload: JSONObject
)

object ApiJsonMapper {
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
        val deliveryPaise = fees?.optLongCompat("delivery_fee_paise", default = -1L)
            ?: obj.optLongCompat("delivery_fee_paise", default = -1L)
        val freeAbovePaise = fees?.optLongCompat("free_delivery_above_paise", default = -1L)
            ?: obj.optLongCompat("free_delivery_above_paise", default = -1L)
        val platformPaise = fees?.optLongCompat("platform_fee_paise", default = -1L)
            ?: obj.optLongCompat("platform_fee_paise", default = -1L)

        return AppConfig(
            deliveryFee = if (deliveryPaise >= 0L) paiseToRupees(deliveryPaise) else obj.optLongCompat("delivery_fee", "deliveryFee", default = 25L),
            freeDeliveryAbove = if (freeAbovePaise >= 0L) paiseToRupees(freeAbovePaise) else obj.optLongCompat("free_delivery_above", "freeDeliveryAbove", default = 299L),
            platformFee = if (platformPaise >= 0L) paiseToRupees(platformPaise) else obj.optLongCompat("platform_fee", "platformFee", default = 5L),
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
            forceUpdate = version?.optBoolean("force_update", false)
                ?: obj.optBoolean("force_update", false),
            maintenanceMode = obj.optBoolean("maintenance_mode", obj.optBoolean("maintenanceMode", false)),
            maintenanceMessage = obj.optStringOrNull("maintenance_message", "message"),
            pausedVerticals = pausedVerticals
        )
    }

    fun parseUserProfile(obj: JSONObject, fallbackPhone: String = "", fallbackName: String = ""): UserProfile {
        val rawUser = obj.optJSONObject("user") ?: obj.optJSONObject("profile") ?: obj
        val walletObj = obj.optJSONObject("wallet") ?: rawUser.optJSONObject("wallet")
        val id = rawUser.optStringOrNull("id", "uid", "user_id").orEmpty()
        val rawPhone = rawUser.optStringOrNull("phone", "mobile").orEmpty()
        val cleanPhone = rawPhone.filter { it.isDigit() }.takeLast(10).ifBlank { fallbackPhone }
        val fullName = rawUser.optStringOrNull("full_name", "name", "display_name") ?: fallbackName
        val email = rawUser.optStringOrNull("email").orEmpty()
        val avatarUrl = rawUser.optStringOrNull("avatar_url", "photo_url", "photoUrl")
        val walletBalancePaise = walletObj?.optLongCompat("balance_paise", "cash_balance_paise", default = -1L)
            ?: rawUser.optLongCompat("wallet_balance_paise", default = -1L)
        val walletRupees = if (walletBalancePaise >= 0L) paiseToRupees(walletBalancePaise)
        else rawUser.optLongCompat("wallet_balance", "walletBalance", default = 0L)
        val coins = walletObj?.optLongCompat("coins_balance", "coins", default = -1L)
            ?.takeIf { it >= 0L }
            ?: rawUser.optLongCompat("coins_balance", "coins", "coinsBalance", default = 0L)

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
            referralCode = rawUser.optStringOrNull("referral_code", "referralCode").orEmpty(),
            referredBy = rawUser.optStringOrNull("referred_by", "referredBy"),
            referralCount = rawUser.optLongCompat("referral_count", "referralCount", default = 0L),
            lastCheckInDate = rawUser.optStringOrNull("last_check_in_date", "lastCheckInDate"),
            createdAt = parseTimestamp(rawUser.optStringOrNull("created_at")),
            updatedAt = parseTimestamp(rawUser.optStringOrNull("updated_at"))
        )
    }

    fun parseAddress(obj: JSONObject): Address {
        val (nestedLat, nestedLng) = extractGeoPair(obj.optJSONObject("location"))
        val lat = obj.optDoubleOrNull("lat", "latitude") ?: nestedLat
        val lng = obj.optDoubleOrNull("lng", "lon", "longitude") ?: nestedLng
        val line1 = obj.optStringOrNull("line1", "full_address", "fullAddress", "address").orEmpty()
        val line2 = obj.optStringOrNull("line2")
        val combinedLine = listOfNotNull(
            line1.takeIf { it.isNotBlank() },
            line2?.takeIf { it.isNotBlank() }
        ).joinToString(", ")
        val isDef = when {
            obj.has("isDefault") -> obj.optBoolean("isDefault", false)
            obj.has("is_default") -> obj.optBoolean("is_default", false)
            else -> obj.optBoolean("defaultAddress", false)
        }
        return Address(
            id = obj.optStringOrNull("id").orEmpty(),
            label = obj.optStringOrNull("label") ?: "Home",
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

    fun parseStore(obj: JSONObject): Store {
        val vertical = mapVertical(obj.optStringOrNull("vertical"))
        val (nestedLat, nestedLng) = extractGeoPair(obj.optJSONObject("location"))
        val lat = obj.optDoubleOrNull("lat", "latitude") ?: nestedLat
        val lng = obj.optDoubleOrNull("lng", "lon", "longitude") ?: nestedLng
        val distanceKm = obj.optDoubleOrNull("distance_km", "distanceKm") ?: 1.2
        val imageUrl = obj.optStringOrNull("cover_url", "logo_url", "image_url", "imageUrl")
        val fallbackKey = if (vertical == Vertical.GROCERY) "grocery_fresh" else "food_biryani"
        val costTwoPaise = obj.optLongCompat("cost_for_two_paise", default = -1L)
        val costTwo = if (costTwoPaise > 0L) paiseToRupees(costTwoPaise)
        else obj.optLongCompat("cost_for_two", "costForTwo", default = 300L)
        val openFlag = if (obj.has("is_open")) obj.optBoolean("is_open", true)
        else obj.optBoolean("open", true)

        return Store(
            id = obj.optStringOrNull("id").orEmpty(),
            name = obj.optStringOrNull("name") ?: "Quiki Store",
            vertical = vertical.name,
            tagline = obj.optStringOrNull("tagline"),
            cuisineOrCategory = obj.optStringOrNull("cuisine_or_category", "cuisines", "category", "tagline")
                ?: if (vertical == Vertical.GROCERY) "Daily Essentials & Fresh Produce" else "Fresh Kitchen",
            rating = obj.optDoubleOrNull("rating") ?: 4.3,
            reviewCount = obj.optLongCompat("rating_count", "review_count", "reviewCount", default = 0L),
            etaMinutes = obj.optLongCompat("avg_prep_minutes", "eta_minutes", "etaMinutes", default = 25L),
            distanceKm = distanceKm,
            costForTwo = costTwo,
            vegOnly = obj.optBoolean("veg_only", obj.optBoolean("vegOnly", false)),
            offerBadge = obj.optStringOrNull("offer_badge", "offerBadge"),
            imageKey = obj.optStringOrNull("image_key", "imageKey") ?: fallbackKey,
            imageUrl = imageUrl,
            accentHex = obj.optStringOrNull("accent_hex", "accentHex"),
            address = obj.optStringOrNull("address"),
            open = openFlag,
            lat = lat,
            lng = lng,
            minOrderPaise = obj.optLongCompat("min_order_paise", default = 0L),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at"))
        )
    }

    fun parseStoreItem(obj: JSONObject, fallbackStoreId: String = "", fallbackVertical: Vertical = Vertical.FOOD): StoreItem {
        val storeId = obj.optStringOrNull("store_id", "storeId") ?: fallbackStoreId
        val vertical = mapVertical(obj.optStringOrNull("vertical") ?: fallbackVertical.name)
        val pricePaise = obj.optLongCompat("price_paise", default = -1L)
        val mrpPaise = obj.optLongCompat("mrp_paise", default = -1L)
        val price = if (pricePaise >= 0L) paiseToRupees(pricePaise) else obj.optLongCompat("price", default = 0L)
        val mrp = if (mrpPaise >= 0L) paiseToRupees(mrpPaise) else obj.optLongCompat("mrp", default = price)

        val variantsArr = obj.optJSONArray("variants")
        val defaultVariantId = obj.optStringOrNull("default_variant_id", "variant_id") ?: run {
            var found: String? = null
            if (variantsArr != null && variantsArr.length() > 0) {
                found = variantsArr.optJSONObject(0)?.optStringOrNull("id")
            }
            found
        }

        val addOns = mutableListOf<ItemAddOn>()
        val directAddOns = obj.optJSONArray("addons") ?: obj.optJSONArray("add_ons")
        if (directAddOns != null) {
            for (i in 0 until directAddOns.length()) {
                val a = directAddOns.optJSONObject(i) ?: continue
                val aPricePaise = a.optLongCompat("price_paise", default = -1L)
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
        val groupsArr = obj.optJSONArray("addon_groups")
        if (groupsArr != null) {
            for (gIdx in 0 until groupsArr.length()) {
                val grp = groupsArr.optJSONObject(gIdx) ?: continue
                val grpItems = grp.optJSONArray("addons") ?: grp.optJSONArray("items") ?: continue
                for (i in 0 until grpItems.length()) {
                    val a = grpItems.optJSONObject(i) ?: continue
                    val aPricePaise = a.optLongCompat("price_paise", default = -1L)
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

        val available = if (obj.has("available")) obj.optBoolean("available", true) else true
        val trackStock = obj.optBoolean("track_stock", false)
        val rawStock = obj.optLongCompat("stock", default = if (available) 25L else 0L)
        val effectiveStock = if (!available) 0L else if (!trackStock && rawStock <= 0L) 25L else rawStock

        return StoreItem(
            id = obj.optStringOrNull("id").orEmpty(),
            storeId = storeId,
            vertical = vertical.name,
            name = obj.optStringOrNull("name") ?: "Item",
            description = obj.optStringOrNull("description"),
            category = obj.optStringOrNull("category_name", "category", "menu_section") ?: "Menu",
            unitLabel = obj.optStringOrNull("unit_label", "unitLabel"),
            price = price,
            mrp = mrp.coerceAtLeast(price),
            veg = obj.optBoolean("is_veg", obj.optBoolean("veg", true)),
            recommended = obj.optBoolean("is_recommended", obj.optBoolean("recommended", false)),
            stock = effectiveStock,
            rating = obj.optDoubleOrNull("rating") ?: 4.4,
            imageKey = obj.optStringOrNull("image_key", "imageKey"),
            imageUrl = obj.optStringOrNull("image_url", "imageUrl"),
            defaultVariantId = defaultVariantId,
            addOns = addOns,
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at"))
        )
    }

    fun parseProvider(obj: JSONObject): ServiceProvider {
        val rawSkills = obj.optJSONArray("skills")
        val skills = buildList {
            if (rawSkills != null) {
                for (i in 0 until rawSkills.length()) {
                    rawSkills.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
        val svcTypeRaw = obj.optStringOrNull("service_type", "category_slug", "category_name")
            ?: skills.firstOrNull()
            ?: "ELECTRICIAN"
        val svcType = mapServiceType(svcTypeRaw)
        val visitPaise = obj.optLongCompat("visiting_fee_paise", default = -1L)
        val visitRupees = if (visitPaise >= 0L) paiseToRupees(visitPaise) else obj.optLongCompat("visiting_fee", "visitingFee", default = 99L)
        val startPaise = obj.optLongCompat("price_start_paise", default = -1L)
        val startRupees = if (startPaise >= 0L) paiseToRupees(startPaise) else obj.optLongCompat("price_start", "priceStart", default = visitRupees.coerceAtLeast(149L))
        val (lat, lng) = extractGeoPair(obj.optJSONObject("location"))

        return ServiceProvider(
            id = obj.optStringOrNull("id").orEmpty(),
            name = obj.optStringOrNull("display_name", "name", "full_name") ?: "Verified Pro",
            serviceType = svcType.name,
            serviceTypeLabel = obj.optStringOrNull("service_type_label") ?: svcType.label,
            rating = obj.optDoubleOrNull("rating") ?: 4.6,
            reviewCount = obj.optLongCompat("rating_count", "review_count", default = 0L),
            experienceYears = obj.optLongCompat("experience_years", "experienceYears", default = 4L),
            priceStart = startRupees,
            visitingFee = visitRupees,
            etaMinutes = obj.optLongCompat("eta_minutes", "etaMinutes", default = 45L),
            bio = obj.optStringOrNull("bio"),
            skills = skills,
            verified = true,
            imageKey = obj.optStringOrNull("image_key"),
            imageUrl = obj.optStringOrNull("photo_url", "avatar_url", "image_url"),
            accentHex = svcType.accentHex,
            lat = obj.optDoubleOrNull("lat", "latitude") ?: lat,
            lng = obj.optDoubleOrNull("lng", "longitude") ?: lng,
            serviceRadiusKm = obj.optDoubleOrNull("service_radius_km", "serviceRadiusKm"),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at"))
        )
    }

    fun parseServicePackage(obj: JSONObject): ServicePackage {
        val svcType = mapServiceType(obj.optStringOrNull("service_type", "category_slug", "category_name", "name"))
        val pricePaise = obj.optLongCompat("price_paise", default = -1L)
        val mrpPaise = obj.optLongCompat("mrp_paise", default = -1L)
        val price = if (pricePaise >= 0L) paiseToRupees(pricePaise).toInt() else obj.optLongCompat("price", default = 199L).toInt()
        val mrp = if (mrpPaise >= 0L) paiseToRupees(mrpPaise).toInt() else obj.optLongCompat("mrp", default = price.toLong()).toInt()
        return ServicePackage(
            id = obj.optStringOrNull("id").orEmpty(),
            serviceType = svcType,
            categoryTag = obj.optStringOrNull("category_name", "category_tag", "categoryTag") ?: svcType.label,
            name = obj.optStringOrNull("name") ?: "Service Package",
            description = obj.optStringOrNull("description") ?: "",
            price = price,
            mrp = mrp.coerceAtLeast(price),
            durationMins = obj.optLongCompat("duration_minutes", "durationMins", default = 45L).toInt()
        )
    }

    fun parseBanner(obj: JSONObject, index: Int): Banner {
        val vertical = mapVertical(obj.optStringOrNull("vertical"))
        val fallbackKey = when (vertical) {
            Vertical.FOOD -> "banner_food"
            Vertical.GROCERY -> "banner_grocery"
            Vertical.SERVICES -> "banner_services"
        }
        return Banner(
            id = obj.optStringOrNull("id") ?: "banner_$index",
            title = obj.optStringOrNull("title") ?: "Quiki Special",
            subtitle = obj.optStringOrNull("subtitle") ?: "",
            ctaLabel = obj.optStringOrNull("cta_label", "ctaLabel") ?: "Explore",
            vertical = vertical.name,
            badge = obj.optStringOrNull("badge"),
            imageKey = obj.optStringOrNull("image_key", "imageKey") ?: fallbackKey,
            imageUrl = obj.optStringOrNull("image_url", "imageUrl"),
            accentHex = obj.optStringOrNull("accent_hex", "accentHex"),
            couponCode = obj.optStringOrNull("coupon_code", "couponCode"),
            sortOrder = obj.optLongCompat("sort_order", "sortOrder", default = index.toLong()),
            active = obj.optBoolean("active", true)
        )
    }

    fun parseCoupon(obj: JSONObject): Coupon {
        val rawCode = obj.optStringOrNull("code").orEmpty().uppercase()
        val type = if (obj.optStringOrNull("discount_type", "discountType").equals("percent", ignoreCase = true)) "PERCENT" else "FLAT"
        val valPaise = obj.optLongCompat("discount_value_paise", "discount_paise", default = -1L)
        val rawVal = if (type == "PERCENT") {
            obj.optLongCompat("discount_pct", "discount_value", "discountValue", default = 0L)
        } else if (valPaise >= 0L) {
            paiseToRupees(valPaise)
        } else {
            obj.optLongCompat("discount_value", "discountValue", default = 0L)
        }
        val minPaise = obj.optLongCompat("min_order_paise", default = -1L)
        val minOrder = if (minPaise >= 0L) paiseToRupees(minPaise) else obj.optLongCompat("min_order", "minOrder", default = 0L)
        val maxPaise = obj.optLongCompat("max_discount_paise", default = -1L)
        val maxDiscount = if (maxPaise >= 0L) paiseToRupees(maxPaise) else obj.optLongCompat("max_discount", "maxDiscount", default = rawVal)

        return Coupon(
            id = obj.optStringOrNull("id", "coupon_id") ?: rawCode,
            code = rawCode,
            title = obj.optStringOrNull("title") ?: rawCode,
            description = obj.optStringOrNull("description"),
            discountType = type,
            discountValue = rawVal,
            minOrder = minOrder,
            maxDiscount = maxDiscount,
            category = obj.optStringOrNull("vertical", "category")?.uppercase() ?: "ALL",
            active = obj.optBoolean("active", obj.optBoolean("valid", true))
        )
    }

    fun parseOrder(obj: JSONObject): Order {
        val itemsArr = obj.optJSONArray("items") ?: obj.optJSONArray("order_items") ?: JSONArray()
        val lineItems = buildList {
            for (i in 0 until itemsArr.length()) {
                val itObj = itemsArr.optJSONObject(i) ?: continue
                val unitPaise = itObj.optLongCompat("unit_price_paise", "price_paise", default = -1L)
                val unitPrice = if (unitPaise >= 0L) paiseToRupees(unitPaise) else itObj.optLongCompat("unit_price", "price", default = 0L)
                val addOnPaise = itObj.optLongCompat("addon_total_paise", "addons_paise", default = -1L)
                val addOnTotal = if (addOnPaise >= 0L) paiseToRupees(addOnPaise) else itObj.optLongCompat("addon_total", default = 0L)
                val addOnNamesArr = itObj.optJSONArray("addon_names") ?: JSONArray()
                val addOnNames = List(addOnNamesArr.length()) { idx -> addOnNamesArr.optString(idx) }.filter { it.isNotBlank() }
                add(
                    OrderLineItem(
                        itemId = itObj.optStringOrNull("item_id", "itemId").orEmpty(),
                        name = itObj.optStringOrNull("item_name", "name") ?: "Item",
                        quantity = itObj.optLongCompat("quantity", default = 1L),
                        unitPrice = unitPrice,
                        addOnTotal = addOnTotal,
                        addOnNames = addOnNames,
                        veg = itObj.optBoolean("is_veg", itObj.optBoolean("veg", true)),
                        unitLabel = itObj.optStringOrNull("unit_label", "unitLabel").orEmpty()
                    )
                )
            }
        }
        val addrSnap = obj.optJSONObject("address_snapshot")
        val addrText = obj.optStringOrNull("address_text")
            ?: addrSnap?.let {
                listOfNotNull(
                    it.optStringOrNull("line1", "full_address", "fullAddress"),
                    it.optStringOrNull("landmark"),
                    it.optStringOrNull("city")
                ).joinToString(", ")
            }
            ?: ""

        fun money(paiseKey: String, rupeesKey: String): Long {
            val p = obj.optLongCompat(paiseKey, default = -1L)
            return if (p >= 0L) paiseToRupees(p) else obj.optLongCompat(rupeesKey, default = 0L)
        }

        val (pickupLat, pickupLng) = extractGeoPair(obj.optJSONObject("pickup_location"))
        val (dropLat, dropLng) = extractGeoPair(obj.optJSONObject("drop_location"))
        val (riderLat, riderLng) = extractGeoPair(obj.optJSONObject("rider_location"))
        val riderObj = obj.optJSONObject("rider")

        return Order(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            storeId = obj.optStringOrNull("store_id", "storeId").orEmpty(),
            storeName = obj.optStringOrNull("store_name", "storeName")
                ?: obj.optJSONObject("store")?.optStringOrNull("name")
                ?: "Quiki Store",
            vertical = mapVertical(obj.optStringOrNull("vertical")).name,
            items = lineItems,
            subtotal = money("subtotal_paise", "subtotal"),
            deliveryFee = money("delivery_fee_paise", "delivery_fee"),
            platformFee = money("platform_fee_paise", "platform_fee"),
            discount = money("discount_paise", "discount"),
            couponCode = obj.optStringOrNull("coupon_code", "couponCode"),
            coinsRedeemed = obj.optLongCompat("coins_redeemed", "coinsRedeemed", default = 0L),
            coinDiscount = money("coin_discount_paise", "coin_discount"),
            coinsEarned = obj.optLongCompat("coins_earned", "coinsEarned", default = 0L),
            paymentStatus = (obj.optStringOrNull("payment_status", "paymentStatus") ?: "pending").uppercase(),
            paymentId = obj.optStringOrNull("payment_id", "paymentId"),
            total = money("total_paise", "total"),
            addressText = addrText,
            paymentMethod = mapPaymentMethod(obj.optStringOrNull("payment_method", "paymentMethod")).name,
            status = mapOrderStatus(obj.optStringOrNull("status")).name,
            deliveryOtp = obj.optStringOrNull("delivery_otp", "otp", "handover_otp") ?: "0000",
            etaMinutes = obj.optLongCompat("eta_minutes", "etaMinutes", default = 25L),
            statusChangedAtMs = System.currentTimeMillis(),
            reviewed = obj.optBoolean("reviewed", false),
            userRating = obj.optLongCompat("user_rating", default = -1L).takeIf { it > 0L },
            orderNo = obj.optStringOrNull("order_no", "orderNo"),
            riderName = riderObj?.optStringOrNull("full_name", "name") ?: obj.optStringOrNull("rider_name"),
            riderPhone = riderObj?.optStringOrNull("phone") ?: obj.optStringOrNull("rider_phone"),
            riderLat = obj.optDoubleOrNull("rider_lat") ?: riderLat,
            riderLng = obj.optDoubleOrNull("rider_lng") ?: riderLng,
            pickupLat = obj.optDoubleOrNull("pickup_lat") ?: pickupLat,
            pickupLng = obj.optDoubleOrNull("pickup_lng") ?: pickupLng,
            dropLat = obj.optDoubleOrNull("drop_lat") ?: dropLat,
            dropLng = obj.optDoubleOrNull("drop_lng") ?: dropLng,
            trackingChannel = obj.optStringOrNull("tracking_channel"),
            riderChannel = obj.optStringOrNull("rider_channel"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at")),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at"))
        )
    }

    fun parseBooking(obj: JSONObject): Booking {
        val svcType = mapServiceType(obj.optStringOrNull("service_type", "package_name", "service_type_label"))
        fun money(paiseKey: String, rupeesKey: String): Long {
            val p = obj.optLongCompat(paiseKey, default = -1L)
            return if (p >= 0L) paiseToRupees(p) else obj.optLongCompat(rupeesKey, default = 0L)
        }
        val addrSnap = obj.optJSONObject("address_snapshot")
        val addrText = obj.optStringOrNull("address_text")
            ?: addrSnap?.let {
                listOfNotNull(
                    it.optStringOrNull("line1", "full_address", "fullAddress"),
                    it.optStringOrNull("landmark"),
                    it.optStringOrNull("city")
                ).joinToString(", ")
            }
            ?: ""
        val providerObj = obj.optJSONObject("provider")
        val slotStart = obj.optStringOrNull("scheduled_start", "slot_start")
        val slotLabel = obj.optStringOrNull("slot_label", "slot")
            ?: slotStart?.substringAfter("T")?.take(5)
            ?: "Scheduled"

        return Booking(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id", "userId").orEmpty(),
            providerId = obj.optStringOrNull("provider_id", "providerId").orEmpty(),
            providerName = providerObj?.optStringOrNull("display_name", "name")
                ?: obj.optStringOrNull("provider_name", "package_name")
                ?: "Service Pro",
            serviceType = svcType.name,
            serviceTypeLabel = svcType.label,
            dateKey = obj.optStringOrNull("date_key") ?: slotStart?.take(10).orEmpty(),
            dateLabel = obj.optStringOrNull("date_label") ?: slotStart?.take(10) ?: "Today",
            slot = slotLabel,
            slotKey = "${obj.optStringOrNull("provider_id").orEmpty()}_${slotStart ?: slotLabel}",
            addressText = addrText,
            notes = obj.optStringOrNull("notes"),
            visitingFee = money("visiting_fee_paise", "visiting_fee"),
            estimatedPrice = money("price_paise", "estimated_price"),
            platformFee = money("platform_fee_paise", "platform_fee"),
            total = money("total_paise", "total"),
            paymentMethod = mapPaymentMethod(obj.optStringOrNull("payment_method")).name,
            coinsRedeemed = obj.optLongCompat("coins_redeemed", default = 0L),
            coinDiscount = money("coin_discount_paise", "coin_discount"),
            coinsEarned = obj.optLongCompat("coins_earned", default = 0L),
            paymentStatus = (obj.optStringOrNull("payment_status") ?: "pending").uppercase(),
            paymentId = obj.optStringOrNull("payment_id"),
            status = mapBookingStatus(obj.optStringOrNull("status")).name,
            otp = obj.optStringOrNull("start_otp", "otp") ?: "0000",
            statusChangedAtMs = System.currentTimeMillis(),
            reviewed = obj.optBoolean("reviewed", false),
            userRating = obj.optLongCompat("user_rating", default = -1L).takeIf { it > 0L },
            bookingNo = obj.optStringOrNull("booking_no"),
            providerPhone = providerObj?.optStringOrNull("phone") ?: obj.optStringOrNull("provider_phone"),
            providerLat = obj.optDoubleOrNull("provider_lat"),
            providerLng = obj.optDoubleOrNull("provider_lng"),
            dropLat = obj.optDoubleOrNull("drop_lat"),
            dropLng = obj.optDoubleOrNull("drop_lng"),
            trackingChannel = obj.optStringOrNull("tracking_channel"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at")),
            updatedAt = parseTimestamp(obj.optStringOrNull("updated_at"))
        )
    }

    fun parseNotification(obj: JSONObject): AppNotification {
        val dataObj = obj.optJSONObject("data")
        val refId = obj.optStringOrNull("reference_id")
            ?: dataObj?.optStringOrNull("order_id", "booking_id", "reference_id")
        return AppNotification(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id").orEmpty(),
            title = obj.optStringOrNull("title") ?: "Quiki Update",
            body = obj.optStringOrNull("body") ?: "",
            type = (obj.optStringOrNull("type") ?: "SYSTEM").uppercase(),
            referenceId = refId,
            read = obj.optStringOrNull("read_at") != null || obj.optBoolean("read", false),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at"))
        )
    }

    fun parseWalletTransaction(obj: JSONObject): WalletTransaction {
        val rawAmt = obj.optLongCompat("amount", default = 0L)
        val typeRaw = (obj.optStringOrNull("type") ?: "credit").uppercase()
        val rupees = paiseToRupees(kotlin.math.abs(rawAmt))
        val mappedType = when {
            typeRaw in setOf("DEBIT", "REDEEM") || rawAmt < 0L -> "DEBIT"
            typeRaw == "REFUND" -> "REFUND"
            else -> "CREDIT"
        }
        val absRupees = rupees.coerceAtLeast(if (rawAmt != 0L) 1L else 0L)
        return WalletTransaction(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id").orEmpty(),
            title = obj.optStringOrNull("title", "description") ?: typeRaw.replace('_', ' '),
            amount = if (mappedType == "DEBIT") -absRupees else absRupees,
            type = mappedType,
            paymentMethod = obj.optStringOrNull("payment_method") ?: "RAZORPAY",
            paymentId = obj.optStringOrNull("payment_id"),
            referenceId = obj.optStringOrNull("reference_id"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at"))
        )
    }

    fun parseCoinTransaction(obj: JSONObject): CoinTransaction {
        val rawAmt = obj.optLongCompat("amount", default = 0L)
        val typeRaw = (obj.optStringOrNull("type") ?: "EARN").uppercase()
        return CoinTransaction(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id").orEmpty(),
            title = obj.optStringOrNull("title", "description") ?: typeRaw.replace('_', ' '),
            amount = kotlin.math.abs(rawAmt),
            type = if (typeRaw == "REDEEM" || typeRaw == "DEBIT" || rawAmt < 0L) "SPEND" else "EARN",
            referenceId = obj.optStringOrNull("reference_id"),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at"))
        )
    }

    fun parseReview(obj: JSONObject): Review {
        return Review(
            id = obj.optStringOrNull("id").orEmpty(),
            userId = obj.optStringOrNull("user_id").orEmpty(),
            userName = obj.optStringOrNull("user_name") ?: "Quiki Customer",
            targetId = obj.optStringOrNull("target_id").orEmpty(),
            targetName = obj.optStringOrNull("target_name").orEmpty(),
            targetType = (obj.optStringOrNull("target_type") ?: "ORDER").uppercase(),
            sourceId = obj.optStringOrNull("order_id", "booking_id").orEmpty(),
            rating = obj.optLongCompat("rating", default = 5L),
            comment = obj.optStringOrNull("comment"),
            published = obj.optBoolean("published", true),
            createdAt = parseTimestamp(obj.optStringOrNull("created_at"))
        )
    }
}
