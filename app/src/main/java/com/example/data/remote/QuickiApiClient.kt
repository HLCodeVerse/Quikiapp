package com.example.data.remote

import com.example.BuildConfig
import com.example.core.QuickiPrefsDataStore
import com.example.core.inferStateFromCityOrPin
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.CartItem
import com.example.data.model.CoinTransaction
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.PaymentMethod
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.model.WalletTransaction
import com.example.data.remote.ApiJsonMapper.optDoubleOrNull
import com.example.data.remote.ApiJsonMapper.optLongCompat
import com.example.data.remote.ApiJsonMapper.optStringOrNull
import com.example.data.seed.ServicePackage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

class QuickiApiClient(
    private val prefs: QuickiPrefsDataStore,
    private val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/'),
    private val onSessionExpired: suspend () -> Unit = {}
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshMutex = Mutex()

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                )
            }
        }
        .build()

    // ---------- Auth & Profile ----------

    suspend fun sendOtp(phone10OrE164: String, purpose: String): OtpSendResult {
        val e164 = normalizePhoneE164(phone10OrE164)
        val body = JSONObject().apply {
            put("phone", e164)
            put("purpose", purpose)
        }
        val data = requestObject("POST", "/v1/auth/otp/send", body = body, requireAuth = false)
        return OtpSendResult(
            otpId = data.optStringOrNull("otp_id", "otpId").orEmpty(),
            phoneMasked = data.optStringOrNull("phone_masked", "phoneMasked") ?: e164,
            purpose = data.optStringOrNull("purpose") ?: purpose,
            expiresIn = data.optLongCompat("expires_in", default = 600L),
            autofillEnabled = data.optBoolean("autofill_enabled", false),
            otpAutofill = data.optStringOrNull("otp_autofill", "otpAutofill")
        )
    }

    suspend fun verifyOtp(
        otpId: String,
        otp: String,
        fullName: String? = null,
        email: String? = null,
        referralCode: String? = null,
        fallbackPhone: String = ""
    ): OtpVerifyResult {
        val body = JSONObject().apply {
            put("otp_id", otpId)
            put("otp", otp)
            if (!fullName.isNullOrBlank()) put("full_name", fullName.trim())
            if (!email.isNullOrBlank()) put("email", email.trim())
            if (!referralCode.isNullOrBlank()) put("referral_code", referralCode.trim())
        }
        val data = requestObject("POST", "/v1/auth/otp/verify", body = body, requireAuth = false)
        val accessToken = data.optStringOrNull("access_token", "accessToken").orEmpty()
        val refreshToken = data.optStringOrNull("refresh_token", "refreshToken").orEmpty()
        val user = ApiJsonMapper.parseUserProfile(
            data,
            fallbackPhone = fallbackPhone.filter { it.isDigit() }.takeLast(10),
            fallbackName = fullName.orEmpty()
        )
        return OtpVerifyResult(
            verified = data.optBoolean("verified", accessToken.isNotBlank()),
            isNewUser = data.optBoolean("is_new_user", false),
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = data.optLongCompat("expires_in", default = 3600L),
            user = user
        )
    }

    suspend fun logout() {
        val session = prefs.getAuthSessionSnapshot()
        val body = JSONObject().apply {
            if (session.refreshToken.isNotBlank()) put("refresh_token", session.refreshToken)
        }
        runCatching {
            requestAny("POST", "/v1/auth/logout", body = body, requireAuth = true, retryOn401 = false)
        }
        prefs.clearAuthSession()
    }

    suspend fun registerDeviceToken(fcmToken: String, deviceId: String) {
        if (fcmToken.isBlank()) return
        val body = JSONObject().apply {
            put("fcm_token", fcmToken)
            put("token", fcmToken)
            put("platform", "android")
            put("device_id", deviceId)
            put("app_version", BuildConfig.VERSION_NAME)
        }
        requestAny("POST", "/v1/devices", body = body, requireAuth = true)
    }

    suspend fun getMe(): UserProfile {
        val data = requestObject("GET", "/v1/me", requireAuth = true)
        return ApiJsonMapper.parseUserProfile(data)
    }

    suspend fun updateMe(fullName: String? = null, avatarUrl: String? = null): UserProfile {
        val body = JSONObject().apply {
            if (!fullName.isNullOrBlank()) put("full_name", fullName.trim())
            if (!avatarUrl.isNullOrBlank()) put("avatar_url", avatarUrl.trim())
        }
        val data = requestObject("PATCH", "/v1/me", body = body, requireAuth = true)
        return ApiJsonMapper.parseUserProfile(data, fallbackName = fullName.orEmpty())
    }

    suspend fun dailyCheckIn(): Pair<Long, String?> {
        val data = requestObject("POST", "/v1/me/check-in", body = JSONObject(), requireAuth = true)
        val earned = data.optLongCompat("coins_earned", "coins", "amount", default = 10L)
        val msg = data.optStringOrNull("message")
        return earned to msg
    }

    suspend fun getReferralSummary(): Pair<String, Long> {
        val data = requestObject("GET", "/v1/referrals", requireAuth = true)
        val code = data.optStringOrNull("referral_code", "code").orEmpty()
        val count = data.optLongCompat("referral_count", "total_referrals", default = 0L)
        return code to count
    }

    suspend fun applyReferralCode(code: String) {
        val body = JSONObject().apply {
            put("referral_code", code.trim().uppercase())
            put("code", code.trim().uppercase())
        }
        requestAny("POST", "/v1/referrals/apply", body = body, requireAuth = true)
    }

    // ---------- Addresses ----------

    suspend fun getAddresses(): List<Address> {
        val data = requestAny("GET", "/v1/addresses", requireAuth = true)
        return extractArray(data, "addresses", "items").mapObjects(ApiJsonMapper::parseAddress)
    }

    private fun buildAddressPayload(address: Address): JSONObject {
        val cleanLabel = address.label.trim().takeIf { it in listOf("Home", "Work", "Other") } ?: "Home"
        val rawLine1 = address.fullAddress.trim()
        val cleanCity = address.city.trim().ifBlank { "Bengaluru" }
        val cleanPin = address.pincode.filter(Char::isDigit).take(6)
        val cleanState = address.state.trim().ifBlank { inferStateFromCityOrPin(cleanCity, cleanPin) }
        val cleanLine1 = when {
            rawLine1.length >= 3 -> rawLine1
            rawLine1.isNotBlank() -> "$rawLine1, $cleanCity".take(200)
            else -> cleanCity.let { if (it.length >= 3) it else "$it Area" }
        }
        return JSONObject().apply {
            put("label", cleanLabel)
            put("line1", cleanLine1)
            if (!address.landmark.isNullOrBlank()) put("landmark", address.landmark.trim())
            put("city", cleanCity)
            put("state", cleanState)
            put("pincode", cleanPin)
            put("is_default", address.defaultAddress)
            put("lat", address.lat ?: 12.9716)
            put("lng", address.lng ?: 77.5946)
        }
    }

    suspend fun createAddress(address: Address): Address {
        val body = buildAddressPayload(address)
        val data = requestObject("POST", "/v1/addresses", body = body, requireAuth = true)
        val obj = data.optJSONObject("address") ?: data
        return ApiJsonMapper.parseAddress(obj)
    }

    suspend fun updateAddress(address: Address): Address {
        val body = buildAddressPayload(address)
        val data = requestObject("PATCH", "/v1/addresses/${address.id}", body = body, requireAuth = true)
        val obj = data.optJSONObject("address") ?: data
        return ApiJsonMapper.parseAddress(obj)
    }

    suspend fun deleteAddress(addressId: String) {
        requestAny("DELETE", "/v1/addresses/$addressId", requireAuth = true)
    }

    // ---------- Config, Discovery, Search & Stores ----------

    suspend fun getConfig(): AppConfig {
        val data = requestObject("GET", "/v1/config", requireAuth = false)
        return ApiJsonMapper.parseAppConfig(data)
    }

    suspend fun getHome(lat: Double?, lng: Double?, addressId: String?): HomeResponseDto {
        val query = buildLocationQuery(lat, lng, addressId)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestObject("GET", "/v1/home", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        val banners = extractArray(data, "banners").mapObjectsWithIndex(ApiJsonMapper::parseBanner)

        val foodObj = data.optJSONObject("food")
        val groceryObj = data.optJSONObject("grocery")
        val servicesObj = data.optJSONObject("services")

        val foodStores = extractArray(foodObj, "stores").mapObjects(ApiJsonMapper::parseStore)
        val groceryStores = extractArray(groceryObj, "stores").mapObjects(ApiJsonMapper::parseStore)
        val directStores = extractArray(data, "stores").mapObjects(ApiJsonMapper::parseStore)
        val allStores = (foodStores + groceryStores + directStores).distinctBy { it.id }

        val foodItems = extractArray(foodObj, "items").mapObjects { ApiJsonMapper.parseStoreItem(it, fallbackVertical = Vertical.FOOD) }
        val groceryItems = extractArray(groceryObj, "products", "items").mapObjects { ApiJsonMapper.parseStoreItem(it, fallbackVertical = Vertical.GROCERY) }
        val allItems = (foodItems + groceryItems).distinctBy { "${it.storeId}:${it.id}" }

        val providers = extractArray(servicesObj, "providers").ifEmpty { extractArray(data, "providers") }
            .mapObjects(ApiJsonMapper::parseProvider)
        val packages = extractArray(servicesObj, "packages").ifEmpty { extractArray(data, "packages") }
            .mapObjects(ApiJsonMapper::parseServicePackage)

        val svcObj = data.optJSONObject("serviceability")
        val serviceable = svcObj?.optBoolean("serviceable", true) ?: true
        val reason = svcObj?.optStringOrNull("reason", "message")
        return HomeResponseDto(
            banners = banners,
            stores = allStores,
            items = allItems,
            providers = providers,
            packages = packages,
            serviceable = serviceable,
            serviceabilityReason = reason
        )
    }

    suspend fun getStores(lat: Double?, lng: Double?, addressId: String?, vertical: Vertical? = null): List<Store> {
        val query = buildLocationQuery(lat, lng, addressId).toMutableMap()
        if (vertical != null) query["vertical"] = ApiJsonMapper.toBackendVertical(vertical)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestAny("GET", "/v1/stores", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        return extractArray(data, "stores", "items").mapObjects(ApiJsonMapper::parseStore)
    }

    suspend fun getStoreMenu(storeId: String, fallbackVertical: Vertical = Vertical.FOOD): List<StoreItem> {
        val data = requestAny("GET", "/v1/stores/$storeId/menu", requireAuth = false)
        val items = extractArray(data, "items", "menu", "products")
            .mapObjects { ApiJsonMapper.parseStoreItem(it, fallbackStoreId = storeId, fallbackVertical = fallbackVertical) }
        if (items.isNotEmpty()) return items
        val storeData = requestObject("GET", "/v1/stores/$storeId", requireAuth = false)
        return extractArray(storeData, "items", "menu", "products")
            .mapObjects { ApiJsonMapper.parseStoreItem(it, fallbackStoreId = storeId, fallbackVertical = fallbackVertical) }
    }

    suspend fun getProviders(lat: Double?, lng: Double?, addressId: String?): List<ServiceProvider> {
        val query = buildLocationQuery(lat, lng, addressId)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestAny("GET", "/v1/providers", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        return extractArray(data, "providers", "items").mapObjects(ApiJsonMapper::parseProvider)
    }

    suspend fun getPackages(lat: Double?, lng: Double?, addressId: String?): List<ServicePackage> {
        val query = buildLocationQuery(lat, lng, addressId)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestAny("GET", "/v1/packages", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        return extractArray(data, "packages", "items").mapObjects(ApiJsonMapper::parseServicePackage)
    }

    suspend fun getProviderSlots(providerId: String, packageId: String?, dateKey: String): List<ServiceSlotOption> {
        val query = mutableMapOf("date" to dateKey)
        if (!packageId.isNullOrBlank()) query["package_id"] = packageId
        val data = requestAny("GET", "/v1/providers/$providerId/slots", query = query, requireAuth = false)
        val arr = extractArray(data, "slots", "items")
        return arr.mapObjects { obj ->
            val startIso = obj.optStringOrNull("start", "slot_start", "starts_at")
            val endIso = obj.optStringOrNull("end", "slot_end", "ends_at")
            val label = obj.optStringOrNull("label", "slot")
                ?: startIso?.substringAfter("T")?.take(5)
                ?: "Slot"
            ServiceSlotOption(
                label = label,
                startIso = startIso,
                endIso = endIso,
                available = obj.optBoolean("available", !obj.optBoolean("booked", false))
            )
        }
    }

    suspend fun getBanners(lat: Double?, lng: Double?, addressId: String?): List<Banner> {
        val query = buildLocationQuery(lat, lng, addressId)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestAny("GET", "/v1/banners", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        return extractArray(data, "banners", "items").mapObjectsWithIndex(ApiJsonMapper::parseBanner)
    }

    suspend fun search(queryText: String, lat: Double?, lng: Double?, addressId: String?): SearchResponseDto {
        val query = buildLocationQuery(lat, lng, addressId).toMutableMap()
        query["q"] = queryText.trim()
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestObject("GET", "/v1/search", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        val stores = extractArray(data, "stores").mapObjects(ApiJsonMapper::parseStore)
        val items = extractArray(data, "items", "products").mapObjects { ApiJsonMapper.parseStoreItem(it) }
        val providers = extractArray(data, "providers").mapObjects(ApiJsonMapper::parseProvider)
        val packages = extractArray(data, "packages").mapObjects(ApiJsonMapper::parseServicePackage)
        return SearchResponseDto(stores, items, providers, packages)
    }

    suspend fun getReviews(targetType: String, targetId: String): List<Review> {
        val query = mapOf("target_type" to targetType.lowercase(), "target_id" to targetId)
        val data = requestAny("GET", "/v1/reviews", query = query, requireAuth = false)
        return extractArray(data, "reviews", "items").mapObjects(ApiJsonMapper::parseReview)
    }

    suspend fun postReview(
        targetType: String,
        targetId: String,
        orderId: String?,
        bookingId: String?,
        rating: Int,
        comment: String?
    ) {
        val body = JSONObject().apply {
            put("target_type", targetType.lowercase())
            put("target_id", targetId)
            if (!orderId.isNullOrBlank()) put("order_id", orderId)
            if (!bookingId.isNullOrBlank()) put("booking_id", bookingId)
            put("rating", rating)
            if (!comment.isNullOrBlank()) put("comment", comment.trim())
        }
        requestAny("POST", "/v1/reviews", body = body, requireAuth = true)
    }

    // ---------- Favorites ----------

    suspend fun getFavorites(): Pair<List<String>, List<String>> {
        val data = requestAny("GET", "/v1/favorites", requireAuth = true)
        val arr = extractArray(data, "favorites", "items")
        val storeIds = mutableListOf<String>()
        val itemKeys = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val t = obj.optStringOrNull("target_type")?.lowercase()
            val id = obj.optStringOrNull("target_id").orEmpty()
            val storeId = obj.optStringOrNull("store_id")
            if (t == "store" && id.isNotBlank()) storeIds.add(id)
            else if (t == "item" && id.isNotBlank()) {
                if (!storeId.isNullOrBlank()) itemKeys.add("$storeId:$id") else itemKeys.add(id)
            }
        }
        return storeIds.distinct() to itemKeys.distinct()
    }

    suspend fun addFavorite(targetType: String, targetId: String) {
        val body = JSONObject().apply {
            put("target_type", targetType.lowercase())
            put("target_id", targetId)
        }
        requestAny("POST", "/v1/favorites", body = body, requireAuth = true)
    }

    suspend fun removeFavorite(targetType: String, targetId: String) {
        requestAny("DELETE", "/v1/favorites/${targetType.lowercase()}/$targetId", requireAuth = true)
    }

    // ---------- Cart, Quotes & Coupons ----------

    suspend fun syncServerCart(storeId: String, items: List<CartItem>): String? {
        if (storeId.isBlank() || items.isEmpty()) return null
        val cartResp = requestObject(
            "POST",
            "/v1/carts",
            body = JSONObject().put("store_id", storeId),
            requireAuth = true
        )
        val cartId = cartResp.optStringOrNull("id", "cart_id")
            ?: cartResp.optJSONObject("cart")?.optStringOrNull("id")
            ?: return null
        items.forEach { item ->
            val itemBody = JSONObject().apply {
                put("item_id", item.itemId)
                put("quantity", item.quantity)
                if (!item.variantId.isNullOrBlank()) put("variant_id", item.variantId)
                if (item.addonIds.isNotEmpty()) put("addon_ids", JSONArray(item.addonIds))
            }
            requestAny("POST", "/v1/carts/$cartId/items", body = itemBody, requireAuth = true)
        }
        return cartId
    }

    suspend fun validateCoupon(
        code: String,
        subtotalPaise: Long,
        storeId: String?,
        vertical: Vertical
    ): Coupon {
        val body = JSONObject().apply {
            put("code", code.trim().uppercase())
            put("subtotal_paise", subtotalPaise)
            if (!storeId.isNullOrBlank()) put("store_id", storeId)
            put("vertical", ApiJsonMapper.toBackendVertical(vertical))
        }
        val data = requestObject("POST", "/v1/coupons/validate", body = body, requireAuth = true)
        val couponObj = data.optJSONObject("coupon") ?: data
        val parsed = ApiJsonMapper.parseCoupon(couponObj)
        val valid = data.optBoolean("valid", true)
        if (!valid) {
            throw QuickiApiException(422, "VALIDATION_ERROR", data.optStringOrNull("reason", "message") ?: "Coupon is not valid for this cart.")
        }
        val serverDiscountPaise = data.optLongCompat("discount_paise", default = -1L)
        return if (parsed.code.isBlank() && serverDiscountPaise > 0L) {
            parsed.copy(
                code = code.trim().uppercase(),
                title = "${code.trim().uppercase()} Applied",
                discountType = "FLAT",
                discountValue = ApiJsonMapper.paiseToRupees(serverDiscountPaise)
            )
        } else if (parsed.code.isBlank()) {
            parsed.copy(code = code.trim().uppercase())
        } else {
            parsed
        }
    }

    suspend fun createQuote(
        storeId: String,
        cartId: String?,
        items: List<CartItem>,
        address: Address?,
        lat: Double?,
        lng: Double?,
        couponCode: String?,
        redeemCoins: Boolean
    ): QuoteResult {
        val body = JSONObject().apply {
            put("store_id", storeId)
            if (!cartId.isNullOrBlank()) put("cart_id", cartId)
            if (address != null && address.id.isNotBlank()) put("address_id", address.id)
            if (lat != null && lng != null) {
                put("lat", lat)
                put("lng", lng)
            }
            if (!couponCode.isNullOrBlank()) put("coupon_code", couponCode.trim().uppercase())
            put("redeem_coins", redeemCoins)
            put(
                "items",
                JSONArray().apply {
                    items.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("item_id", item.itemId)
                                put("quantity", item.quantity)
                                if (!item.variantId.isNullOrBlank()) put("variant_id", item.variantId)
                                if (item.addonIds.isNotEmpty()) put("addon_ids", JSONArray(item.addonIds))
                            }
                        )
                    }
                }
            )
        }
        val data = requestObject("POST", "/v1/quotes", body = body, requireAuth = true)
        val totalPaise = data.optLongCompat("total_paise", default = 0L)
        return QuoteResult(
            quoteId = data.optStringOrNull("id", "quote_id").orEmpty(),
            subtotalRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("subtotal_paise", default = 0L)),
            deliveryFeeRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("delivery_fee_paise", default = 0L)),
            platformFeeRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("platform_fee_paise", default = 0L)),
            discountRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("discount_paise", default = 0L)),
            coinDiscountRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("coin_discount_paise", default = 0L)),
            totalRupees = ApiJsonMapper.paiseToRupees(totalPaise),
            totalPaise = totalPaise
        )
    }

    // ---------- Orders ----------

    suspend fun getOrders(): List<Order> {
        val data = requestAny("GET", "/v1/orders", requireAuth = true)
        return extractArray(data, "orders", "items").mapObjects(ApiJsonMapper::parseOrder)
    }

    suspend fun getOrderDetail(orderId: String): Order {
        val data = requestObject("GET", "/v1/orders/$orderId", requireAuth = true)
        val obj = data.optJSONObject("order") ?: data
        return ApiJsonMapper.parseOrder(obj)
    }

    suspend fun placeOrder(
        storeId: String,
        cartId: String?,
        items: List<CartItem>,
        address: Address?,
        lat: Double?,
        lng: Double?,
        paymentMethod: PaymentMethod,
        couponCode: String?,
        redeemCoins: Boolean,
        quoteId: String? = null
    ): Pair<Order, Long> {
        val body = JSONObject().apply {
            put("store_id", storeId)
            if (!cartId.isNullOrBlank()) put("cart_id", cartId)
            if (!quoteId.isNullOrBlank()) put("quote_id", quoteId)
            if (address != null && address.id.isNotBlank()) put("address_id", address.id)
            if (lat != null && lng != null) {
                put("lat", lat)
                put("lng", lng)
            }
            if (address != null) {
                put(
                    "address_snapshot",
                    JSONObject().apply {
                        put("label", address.label)
                        put("line1", address.fullAddress)
                        put("full_address", address.fullAddress)
                        if (!address.landmark.isNullOrBlank()) put("landmark", address.landmark)
                        put("city", address.city)
                        if (address.state.isNotBlank()) put("state", address.state)
                        put("pincode", address.pincode)
                        if (address.lat != null && address.lng != null) {
                            put("lat", address.lat)
                            put("lng", address.lng)
                        }
                    }
                )
            }
            put("payment_method", ApiJsonMapper.toBackendPaymentMethod(paymentMethod))
            if (!couponCode.isNullOrBlank()) put("coupon_code", couponCode.trim().uppercase())
            put("redeem_coins", redeemCoins)
            put(
                "items",
                JSONArray().apply {
                    items.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("item_id", item.itemId)
                                put("quantity", item.quantity)
                                if (!item.variantId.isNullOrBlank()) put("variant_id", item.variantId)
                                if (item.addonIds.isNotEmpty()) put("addon_ids", JSONArray(item.addonIds))
                            }
                        )
                    }
                }
            )
        }
        val data = requestObject(
            "POST",
            "/v1/orders",
            body = body,
            requireAuth = true,
            idempotencyKey = UUID.randomUUID().toString()
        )
        val obj = data.optJSONObject("order") ?: data
        val totalPaise = obj.optLongCompat("total_paise", default = ApiJsonMapper.rupeesToPaise(ApiJsonMapper.parseOrder(obj).total))
        return ApiJsonMapper.parseOrder(obj) to totalPaise
    }

    suspend fun cancelOrder(orderId: String, reason: String = "Cancelled by customer") {
        requestAny(
            "POST",
            "/v1/orders/$orderId/cancel",
            body = JSONObject().put("reason", reason),
            requireAuth = true
        )
    }

    suspend fun getOrderTracking(orderId: String): TrackingSnapshotDto {
        val data = requestObject("GET", "/v1/orders/$orderId/tracking", requireAuth = true)
        return parseTrackingSnapshot(orderId, data)
    }

    // ---------- Bookings ----------

    suspend fun getBookings(): List<Booking> {
        val data = requestAny("GET", "/v1/bookings", requireAuth = true)
        return extractArray(data, "bookings", "items").mapObjects(ApiJsonMapper::parseBooking)
    }

    suspend fun getBookingDetail(bookingId: String): Booking {
        val data = requestObject("GET", "/v1/bookings/$bookingId", requireAuth = true)
        val obj = data.optJSONObject("booking") ?: data
        return ApiJsonMapper.parseBooking(obj)
    }

    suspend fun createBooking(
        providerId: String,
        packageId: String,
        slotStartIso: String?,
        dateKey: String,
        slotLabel: String,
        address: Address?,
        lat: Double?,
        lng: Double?,
        notes: String?,
        paymentMethod: PaymentMethod,
        redeemCoins: Boolean
    ): Pair<Booking, Long> {
        val body = JSONObject().apply {
            put("provider_id", providerId)
            put("package_id", packageId)
            if (!slotStartIso.isNullOrBlank()) put("slot_start", slotStartIso)
            put("date_key", dateKey)
            put("slot", slotLabel)
            if (address != null && address.id.isNotBlank()) put("address_id", address.id)
            if (lat != null && lng != null) {
                put("lat", lat)
                put("lng", lng)
            }
            if (address != null) {
                put(
                    "address_snapshot",
                    JSONObject().apply {
                        put("label", address.label)
                        put("line1", address.fullAddress)
                        put("full_address", address.fullAddress)
                        if (!address.landmark.isNullOrBlank()) put("landmark", address.landmark)
                        put("city", address.city)
                        if (address.state.isNotBlank()) put("state", address.state)
                        put("pincode", address.pincode)
                    }
                )
            }
            if (!notes.isNullOrBlank()) put("notes", notes.trim())
            put("payment_method", ApiJsonMapper.toBackendPaymentMethod(paymentMethod))
            put("redeem_coins", redeemCoins)
        }
        val data = requestObject(
            "POST",
            "/v1/bookings",
            body = body,
            requireAuth = true,
            idempotencyKey = UUID.randomUUID().toString()
        )
        val obj = data.optJSONObject("booking") ?: data
        val parsed = ApiJsonMapper.parseBooking(obj)
        val totalPaise = obj.optLongCompat("total_paise", default = ApiJsonMapper.rupeesToPaise(parsed.total))
        return parsed to totalPaise
    }

    suspend fun cancelBooking(bookingId: String, reason: String = "Cancelled by customer") {
        requestAny(
            "POST",
            "/v1/bookings/$bookingId/cancel",
            body = JSONObject().put("reason", reason),
            requireAuth = true
        )
    }

    suspend fun getCoupons(): List<Coupon> {
        val data = requestAny("GET", "/v1/coupons", requireAuth = false)
        return extractArray(data, "coupons", "items").mapObjects(ApiJsonMapper::parseCoupon)
    }

    suspend fun getCategories(vertical: Vertical? = null): JSONArray {
        val query = buildMap<String, String> {
            if (vertical != null) put("vertical", ApiJsonMapper.toBackendVertical(vertical))
        }
        val data = requestAny("GET", "/v1/categories", query = query, requireAuth = false)
        return extractArray(data, "categories", "items")
    }

    suspend fun getBookingTracking(bookingId: String): TrackingSnapshotDto {
        val data = requestObject("GET", "/v1/bookings/$bookingId/tracking", requireAuth = true)
        return parseTrackingSnapshot(bookingId, data)
    }

    suspend fun createWarrantyClaim(
        bookingId: String,
        reason: String,
        details: String? = null
    ): JSONObject {
        val body = JSONObject().apply {
            put("reason", reason.trim())
            if (!details.isNullOrBlank()) put("details", details.trim())
        }
        return requestObject(
            "POST",
            "/v1/bookings/$bookingId/warranty-claims",
            body = body,
            requireAuth = true
        )
    }

    suspend fun getWarrantyClaims(bookingId: String): JSONArray {
        val data = requestAny(
            "GET",
            "/v1/bookings/$bookingId/warranty-claims",
            requireAuth = true
        )
        return extractArray(data, "claims", "items")
    }

    // ---------- Payments & Wallet ----------

    suspend fun createPaymentIntent(
        referenceType: String,
        referenceId: String,
        amountPaise: Long
    ): PaymentCreateResult {
        val body = JSONObject().apply {
            put("purpose", referenceType)
            put("reference_type", referenceType)
            put("reference_id", referenceId)
            put("amount_paise", amountPaise)
            put("provider", "razorpay")
        }
        val data = requestObject(
            "POST",
            "/v1/payments/create",
            body = body,
            requireAuth = true,
            idempotencyKey = UUID.randomUUID().toString()
        )
        return PaymentCreateResult(
            paymentId = data.optStringOrNull("payment_id", "id").orEmpty(),
            razorpayKeyId = data.optStringOrNull("razorpay_key_id", "key_id").orEmpty(),
            razorpayOrderId = data.optStringOrNull("razorpay_order_id", "order_id").orEmpty(),
            amountPaise = data.optLongCompat("amount_paise", default = amountPaise),
            currency = data.optStringOrNull("currency") ?: "INR"
        )
    }

    suspend fun verifyPayment(
        razorpayOrderId: String,
        razorpayPaymentId: String,
        razorpaySignature: String,
        paymentId: String? = null
    ): PaymentVerifyResult {
        val body = JSONObject().apply {
            put("razorpay_order_id", razorpayOrderId)
            put("razorpay_payment_id", razorpayPaymentId)
            put("razorpay_signature", razorpaySignature)
            if (!paymentId.isNullOrBlank()) put("payment_id", paymentId)
        }
        val data = requestObject("POST", "/v1/payments/verify", body = body, requireAuth = true)
        return PaymentVerifyResult(
            verified = data.optBoolean("verified", true),
            paymentId = data.optStringOrNull("payment_id", "id") ?: paymentId.orEmpty(),
            status = data.optStringOrNull("status") ?: "paid"
        )
    }

    suspend fun syncPayment(paymentId: String): PaymentVerifyResult {
        val data = requestObject("POST", "/v1/payments/$paymentId/sync", body = JSONObject(), requireAuth = true)
        return PaymentVerifyResult(
            verified = data.optStringOrNull("status").equals("paid", ignoreCase = true) || data.optBoolean("verified", false),
            paymentId = data.optStringOrNull("payment_id", "id") ?: paymentId,
            status = data.optStringOrNull("status") ?: "pending"
        )
    }

    suspend fun getWalletBalances(): Pair<Long, Long> {
        val data = requestObject("GET", "/v1/wallet", requireAuth = true)
        val moneyPaise = data.optLongCompat("balance_paise", "cash_balance_paise", "money_paise", default = 0L)
        val coins = data.optLongCompat("coins_balance", "coins", "coin_balance", default = 0L)
        return ApiJsonMapper.paiseToRupees(moneyPaise) to coins
    }

    suspend fun getWalletLedger(): Pair<List<WalletTransaction>, List<CoinTransaction>> {
        val data = requestAny("GET", "/v1/wallet/ledger", requireAuth = true)
        val arr = extractArray(data, "entries", "ledger", "transactions", "items")
        val moneyTxns = mutableListOf<WalletTransaction>()
        val coinTxns = mutableListOf<CoinTransaction>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val asset = obj.optStringOrNull("asset")?.lowercase() ?: "money"
            if (asset == "coin" || asset == "coins") {
                coinTxns.add(ApiJsonMapper.parseCoinTransaction(obj))
            } else {
                moneyTxns.add(ApiJsonMapper.parseWalletTransaction(obj))
            }
        }
        return moneyTxns to coinTxns
    }

    suspend fun createWalletTopup(amountPaise: Long): Pair<String, Long> {
        val body = JSONObject().put("amount_paise", amountPaise)
        val data = requestObject(
            "POST",
            "/v1/wallet/topups",
            body = body,
            requireAuth = true,
            idempotencyKey = UUID.randomUUID().toString()
        )
        val id = data.optStringOrNull("topup_intent_id", "id", "reference_id").orEmpty()
        val finalPaise = data.optLongCompat("amount_paise", default = amountPaise)
        return id to finalPaise
    }

    // ---------- Notifications ----------

    suspend fun getNotifications(): List<AppNotification> {
        val data = requestAny("GET", "/v1/notifications", requireAuth = true)
        return extractArray(data, "notifications", "items").mapObjects(ApiJsonMapper::parseNotification)
    }

    suspend fun markNotificationRead(notificationId: String) {
        requestAny("POST", "/v1/notifications/$notificationId/read", body = JSONObject(), requireAuth = true)
    }

    suspend fun markAllNotificationsRead() {
        requestAny("POST", "/v1/notifications/read-all", body = JSONObject(), requireAuth = true)
    }

    // ---------- Internal HTTP Core ----------

    private fun normalizePhoneE164(input: String): String {
        val digits = input.filter { it.isDigit() }
        return if (digits.length == 10) "+91$digits"
        else if (input.trim().startsWith("+")) input.trim()
        else "+91${digits.takeLast(10)}"
    }

    private fun buildLocationQuery(lat: Double?, lng: Double?, addressId: String?): Map<String, String> =
        buildMap {
            if (!addressId.isNullOrBlank()) {
                put("address_id", addressId)
            } else if (lat != null && lng != null) {
                put("lat", lat.toString())
                put("lng", lng.toString())
            }
        }

    private fun parseTrackingSnapshot(entityId: String, data: JSONObject): TrackingSnapshotDto {
        val rider = data.optJSONObject("rider")
        val riderLoc = data.optJSONObject("rider_location")
        val pickup = data.optJSONObject("pickup_location")
        val drop = data.optJSONObject("drop_location")
        val ws = data.optJSONObject("websocket") ?: data.optJSONObject("channels")
        return TrackingSnapshotDto(
            entityId = entityId,
            status = data.optStringOrNull("status").orEmpty(),
            etaMinutes = data.optLongCompat("eta_minutes", default = -1L).takeIf { it > 0L },
            riderName = rider?.optStringOrNull("full_name", "name") ?: data.optStringOrNull("rider_name"),
            riderPhone = rider?.optStringOrNull("phone") ?: data.optStringOrNull("rider_phone"),
            riderLat = riderLoc?.optDoubleOrNull("lat", "latitude") ?: data.optDoubleOrNull("rider_lat"),
            riderLng = riderLoc?.optDoubleOrNull("lng", "longitude") ?: data.optDoubleOrNull("rider_lng"),
            pickupLat = pickup?.optDoubleOrNull("lat", "latitude") ?: data.optDoubleOrNull("pickup_lat"),
            pickupLng = pickup?.optDoubleOrNull("lng", "longitude") ?: data.optDoubleOrNull("pickup_lng"),
            dropLat = drop?.optDoubleOrNull("lat", "latitude") ?: data.optDoubleOrNull("drop_lat"),
            dropLng = drop?.optDoubleOrNull("lng", "longitude") ?: data.optDoubleOrNull("drop_lng"),
            trackingChannel = ws?.optStringOrNull("order_channel", "booking_channel") ?: data.optStringOrNull("tracking_channel"),
            riderChannel = ws?.optStringOrNull("rider_channel") ?: data.optStringOrNull("rider_channel")
        )
    }

    private suspend fun requestObject(
        method: String,
        path: String,
        query: Map<String, String> = emptyMap(),
        body: JSONObject? = null,
        requireAuth: Boolean = true,
        idempotencyKey: String? = null
    ): JSONObject {
        val res = requestAny(method, path, query, body, requireAuth, idempotencyKey)
        return res as? JSONObject ?: JSONObject()
    }

    private suspend fun requestAny(
        method: String,
        path: String,
        query: Map<String, String> = emptyMap(),
        body: JSONObject? = null,
        requireAuth: Boolean = true,
        idempotencyKey: String? = null,
        retryOn401: Boolean = true
    ): Any? = withContext(Dispatchers.IO) {
        val session = prefs.getAuthSessionSnapshot()
        val urlBuilder = "$baseUrl$path".toHttpUrl().newBuilder()
        query.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }

        val reqBuilder = Request.Builder()
            .url(urlBuilder.build())
            .header("Accept", "application/json")
            .header("User-Agent", "QuikiAndroid/${BuildConfig.VERSION_NAME}")

        if (session.accessToken.isNotBlank() && (requireAuth || query.containsKey("address_id"))) {
            reqBuilder.header("Authorization", "Bearer ${session.accessToken}")
        }
        if (!idempotencyKey.isNullOrBlank()) {
            reqBuilder.header("Idempotency-Key", idempotencyKey)
        }

        val reqBody = body?.toString()?.toRequestBody(jsonMediaType)
        when (method.uppercase()) {
            "GET" -> reqBuilder.get()
            "POST" -> reqBuilder.post(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "PATCH" -> reqBuilder.patch(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "PUT" -> reqBuilder.put(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "DELETE" -> if (reqBody != null) reqBuilder.delete(reqBody) else reqBuilder.delete()
        }

        val response = try {
            okHttpClient.newCall(reqBuilder.build()).execute()
        } catch (ioe: IOException) {
            throw QuickiApiException(
                httpStatus = 0,
                code = "NETWORK_ERROR",
                message = "Unable to reach Quiki server. Check internet connection and retry."
            )
        }

        val rawBody = response.use { it.body?.string().orEmpty() }
        val status = response.code

        if (status == 401 && retryOn401 && requireAuth) {
            val refreshed = tryRefreshToken(failedAccessToken = session.accessToken)
            if (refreshed) {
                return@withContext requestAny(
                    method = method,
                    path = path,
                    query = query,
                    body = body,
                    requireAuth = requireAuth,
                    idempotencyKey = idempotencyKey,
                    retryOn401 = false
                )
            } else {
                prefs.clearAuthSession()
                onSessionExpired()
                throw QuickiApiException(401, "UNAUTHENTICATED", "Your session expired. Please sign in again.")
            }
        }

        val envelope = runCatching { JSONObject(rawBody) }.getOrNull()
        val errorObj = envelope?.optJSONObject("error")
        val requestId = envelope?.optStringOrNull("request_id")

        if (status !in 200..299 || errorObj != null) {
            val code = errorObj?.optStringOrNull("code") ?: "HTTP_$status"
            val baseMsg = errorObj?.optStringOrNull("message") ?: "Request failed ($status)"
            val detailsMsg = formatErrorDetails(errorObj?.optJSONObject("details"))
            val fullMsg = if (!detailsMsg.isNullOrBlank()) "$baseMsg ($detailsMsg)" else baseMsg
            throw QuickiApiException(status, code, fullMsg, requestId)
        }

        return@withContext if (envelope != null && envelope.has("data")) {
            envelope.opt("data")
        } else {
            envelope ?: rawBody
        }
    }

    private suspend fun tryRefreshToken(failedAccessToken: String): Boolean = refreshMutex.withLock {
        val current = prefs.getAuthSessionSnapshot()
        if (current.accessToken.isNotBlank() && current.accessToken != failedAccessToken) {
            return@withLock true
        }
        if (current.refreshToken.isBlank()) return@withLock false

        val payload = JSONObject().put("refresh_token", current.refreshToken)
        val req = Request.Builder()
            .url("$baseUrl/v1/auth/refresh")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .build()

        val resp = runCatching { okHttpClient.newCall(req).execute() }.getOrNull() ?: return@withLock false
        val bodyStr = resp.use { if (it.isSuccessful) it.body?.string() else null } ?: return@withLock false
        val data = runCatching { JSONObject(bodyStr).optJSONObject("data") }.getOrNull() ?: return@withLock false
        val newAccess = data.optStringOrNull("access_token", "accessToken").orEmpty()
        val newRefresh = data.optStringOrNull("refresh_token", "refreshToken").orEmpty()
        if (newAccess.isBlank()) return@withLock false
        prefs.updateTokens(newAccess, newRefresh)
        true
    }

    private fun extractArray(source: Any?, vararg keys: String): JSONArray {
        if (source is JSONArray) return source
        if (source is JSONObject) {
            for (k in keys) {
                val arr = source.optJSONArray(k)
                if (arr != null) return arr
            }
        }
        return JSONArray()
    }

    private fun JSONArray.ifEmpty(fallback: () -> JSONArray): JSONArray =
        if (length() == 0) fallback() else this

    private inline fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
        buildList {
            for (i in 0 until length()) {
                optJSONObject(i)?.let { add(transform(it)) }
            }
        }

    private fun formatErrorDetails(details: JSONObject?): String? {
        if (details == null) return null
        val parts = mutableListOf<String>()
        val formErrors = details.optJSONArray("formErrors")
        if (formErrors != null) {
            for (i in 0 until formErrors.length()) {
                formErrors.optString(i).takeIf { it.isNotBlank() }?.let { parts.add(it) }
            }
        }
        val fieldErrors = details.optJSONObject("fieldErrors")
        if (fieldErrors != null) {
            val keys = fieldErrors.keys()
            while (keys.hasNext()) {
                val field = keys.next()
                val arr = fieldErrors.optJSONArray(field)
                val firstErr = arr?.optString(0)?.takeIf { it.isNotBlank() }
                if (firstErr != null) {
                    parts.add("$field: $firstErr")
                }
            }
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    private inline fun <T> JSONArray.mapObjectsWithIndex(transform: (JSONObject, Int) -> T): List<T> =
        buildList {
            for (i in 0 until length()) {
                optJSONObject(i)?.let { add(transform(it, i)) }
            }
        }
}
