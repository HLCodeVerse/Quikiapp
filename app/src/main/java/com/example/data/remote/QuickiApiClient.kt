package com.example.data.remote

import android.util.Base64
import com.example.BuildConfig
import com.example.core.QuickiPrefsDataStore
import com.example.core.inferStateFromCityOrPin
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingInvoiceDto
import com.example.data.model.CartItem
import com.example.data.model.CategoryItem
import com.example.data.model.CoinTransaction
import com.example.data.model.ConsentRecord
import com.example.data.model.Coupon
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.OrderContactsDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.model.PaymentMethod
import com.example.data.model.PrivacyRequestDto
import com.example.data.model.ReferralsSummaryDto
import com.example.data.model.RefundRecord
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.SupportTicket
import com.example.data.model.TicketMessage
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.model.WalletTransaction
import com.example.data.model.WarrantyClaimDto
import com.example.data.remote.ApiJsonMapper.optDoubleOrNull
import com.example.data.remote.ApiJsonMapper.optLongCompat
import com.example.data.remote.ApiJsonMapper.optStringOrNull
import com.example.data.model.ServicePackage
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.TimeUnit

class QuickiApiClient(
    private val prefs: QuickiPrefsDataStore,
    private val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/'),
    private val onSessionExpired: suspend () -> Unit = {}
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshMutex = Mutex()
    private val cartSyncMutex = Mutex()
    private val _serverWaking = MutableStateFlow(false)
    val serverWaking: StateFlow<Boolean> = _serverWaking.asStateFlow()
    @Volatile
    private var lastWarmupMs: Long = 0L

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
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

    /**
     * Lightweight ping to wake up cold-started backend containers before user submits OTP.
     */
    suspend fun warmUpServer() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (now - lastWarmupMs < 45_000L) return@withContext
        lastWarmupMs = now
        val healthReq = Request.Builder()
            .url("$baseUrl/health")
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", "QuikiAndroid/${BuildConfig.VERSION_NAME}")
            .build()
        runCatching {
            okHttpClient.newCall(healthReq).execute().use { /* discard body */ }
        }.onFailure {
            val cfgReq = Request.Builder()
                .url("$baseUrl/v1/config")
                .get()
                .header("Accept", "application/json")
                .build()
            runCatching { okHttpClient.newCall(cfgReq).execute().use { } }
        }
    }

    // ---------- Auth & Profile ----------

    suspend fun sendOtp(phone10OrE164: String, purpose: String): OtpSendResult {
        val e164 = normalizePhoneE164(phone10OrE164)
        val body = JSONObject().apply {
            put("phone", e164)
            put("purpose", purpose)
        }
        val data = requestObject("POST", "/v1/auth/otp/send", body = body, requireAuth = false)
        val devCode = data.optStringOrNull("otp_autofill", "otpAutofill", "dev_otp", "devOtp")
        return OtpSendResult(
            otpId = data.optStringOrNull("otp_id", "otpId").orEmpty(),
            phoneMasked = data.optStringOrNull("phone_masked", "phoneMasked") ?: e164,
            purpose = data.optStringOrNull("purpose") ?: purpose,
            expiresIn = data.optLongCompat("expires_in", default = 600L),
            autofillEnabled = data.optBoolean("autofill_enabled", false) || !devCode.isNullOrBlank(),
            otpAutofill = devCode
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
        return parsePhoneSession(data, fullName, fallbackPhone)
    }

    private fun parsePhoneSession(data: JSONObject, fullName: String?, fallbackPhone: String): OtpVerifyResult {
        val tokenSource = data.optJSONObject("session")
            ?: data.optJSONObject("tokens")
            ?: data
        val accessToken = tokenSource.optStringOrNull("access_token", "accessToken", "token", "jwt")
            ?: data.optStringOrNull("access_token", "accessToken", "token", "jwt").orEmpty()
        val refreshToken = tokenSource.optStringOrNull("refresh_token", "refreshToken")
            ?: data.optStringOrNull("refresh_token", "refreshToken").orEmpty()
        val cleanFallbackPhone = fallbackPhone.filter { it.isDigit() }.takeLast(10)
        val parsedUser = ApiJsonMapper.parseUserProfile(
            data,
            fallbackPhone = cleanFallbackPhone,
            fallbackName = fullName.orEmpty()
        )
        val jwtSub = decodeJwtSubject(accessToken)
        val resolvedUserId = parsedUser.uid.ifBlank { parsedUser.id }
            .ifBlank { jwtSub }
            .ifBlank { if (cleanFallbackPhone.isNotBlank()) "phone_$cleanFallbackPhone" else "" }
        val user = if (parsedUser.id.isBlank() || parsedUser.uid.isBlank()) {
            parsedUser.copy(id = resolvedUserId, uid = resolvedUserId)
        } else {
            parsedUser
        }
        return OtpVerifyResult(
            verified = data.optBoolean("verified", accessToken.isNotBlank()),
            isNewUser = data.optBoolean("is_new_user", false),
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = tokenSource.optLongCompat(
                "expires_in",
                default = data.optLongCompat("expires_in", default = 3600L)
            ),
            user = user
        )
    }

    suspend fun logout() {
        val session = prefs.getAuthSessionSnapshot()
        val deviceId = prefs.getRegisteredDeviceIdSnapshot()
        if (deviceId.isNotBlank() && session.accessToken.isNotBlank()) {
            runCatching { deleteDeviceToken(deviceId) }
        }
        val body = JSONObject().apply {
            if (session.refreshToken.isNotBlank()) put("refresh_token", session.refreshToken)
        }
        runCatching {
            requestAny("POST", "/v1/auth/logout", body = body, requireAuth = true, retryOn401 = false)
        }
        prefs.clearAuthSession()
    }

    suspend fun registerDeviceToken(fcmToken: String, deviceId: String): String {
        if (fcmToken.isBlank()) return ""
        val body = JSONObject().apply {
            put("fcm_token", fcmToken)
            put("token", fcmToken)
            put("platform", "android")
            put("device_id", deviceId)
            put("app_version", BuildConfig.VERSION_NAME)
        }
        val data = requestAny("POST", "/v1/devices", body = body, requireAuth = true)
        val serverDeviceId = (data as? JSONObject)
            ?.optStringOrNull("id", "device_id", "deviceId")
            ?.takeIf { it.isNotBlank() }
            ?: deviceId
        prefs.saveRegisteredDeviceId(serverDeviceId)
        return serverDeviceId
    }

    suspend fun deleteDeviceToken(deviceId: String) {
        if (deviceId.isBlank()) return
        requestAny("DELETE", "/v1/devices/$deviceId", requireAuth = true, retryOn401 = false)
    }

    suspend fun getMe(): UserProfile {
        val data = requestObject("GET", "/v1/me", requireAuth = true)
        return ApiJsonMapper.parseUserProfile(data)
    }

    suspend fun updateMe(
        fullName: String? = null,
        avatarUrl: String? = null,
        notificationPrefs: NotificationPrefs? = null
    ): UserProfile {
        val body = JSONObject().apply {
            if (!fullName.isNullOrBlank()) put("full_name", fullName.trim())
            if (!avatarUrl.isNullOrBlank()) put("avatar_url", avatarUrl.trim())
            if (notificationPrefs != null) {
                put(
                    "notification_prefs",
                    JSONObject().apply {
                        put("order_updates", notificationPrefs.orderUpdates)
                        put("marketing", notificationPrefs.promotional)
                        put("sms", notificationPrefs.sms)
                        put("push", notificationPrefs.push)
                    }
                )
            }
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

    suspend fun getReferralsSummary(): ReferralsSummaryDto {
        val data = requestObject("GET", "/v1/referrals", requireAuth = true)
        return ApiJsonMapper.parseReferralsSummary(data)
    }

    suspend fun getReferralSummary(): Pair<String, Long> {
        val summary = getReferralsSummary()
        return summary.referralCode to summary.referralCount
    }

    suspend fun applyReferralCode(code: String): Long {
        val body = JSONObject().apply {
            put("referral_code", code.trim().uppercase())
            put("code", code.trim().uppercase())
        }
        val data = requestAny("POST", "/v1/referrals/apply", body = body, requireAuth = true)
        val obj = data as? JSONObject ?: return 0L
        val directCoins = obj.optLongCompat(
            "bonus_coins",
            "coins_earned",
            "coins_awarded",
            "reward_coins",
            "coins",
            default = -1L
        )
        if (directCoins >= 0L) return directCoins
        val paiseReward = obj.optLongCompat("reward_paise", "bonus_paise", default = 0L)
        return if (paiseReward > 0L) ApiJsonMapper.paiseToRupees(paiseReward) else 0L
    }

    // ---------- DPDP Consent & Privacy Requests ----------

    suspend fun getConsents(): List<ConsentRecord> {
        val data = requestAny("GET", "/v1/consents", requireAuth = true)
        return extractArray(data, "consents", "items").mapObjects(ApiJsonMapper::parseConsentRecord)
    }

    suspend fun recordConsent(purpose: String, granted: Boolean): ConsentRecord {
        val body = JSONObject().apply {
            put("purpose", purpose.trim())
            put("notice_version", "1")
            put("source", "android")
            put("granted", granted)
        }
        val data = requestObject("POST", "/v1/consents", body = body, requireAuth = true)
        val obj = data.optJSONObject("consent") ?: data
        return ApiJsonMapper.parseConsentRecord(obj)
    }

    suspend fun getPrivacyRequests(): List<PrivacyRequestDto> {
        val data = requestAny("GET", "/v1/privacy-requests", requireAuth = true)
        return extractArray(data, "requests", "privacy_requests", "items").mapObjects(ApiJsonMapper::parsePrivacyRequest)
    }

    suspend fun createPrivacyRequest(requestType: String, details: String): PrivacyRequestDto {
        val body = JSONObject().apply {
            put("request_type", requestType.trim().lowercase())
            put("type", requestType.trim().lowercase())
            if (details.isNotBlank()) {
                put("details", details.trim())
                put("reason", details.trim())
            }
        }
        val data = requestObject("POST", "/v1/privacy-requests", body = body, requireAuth = true)
        val obj = data.optJSONObject("request") ?: data.optJSONObject("privacy_request") ?: data
        return ApiJsonMapper.parsePrivacyRequest(obj)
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
            if (address.recipientName.isNotBlank()) put("contact_name", address.recipientName.trim().take(80))
            if (address.recipientPhone.isNotBlank()) put("contact_phone", address.recipientPhone.filter(Char::isDigit).takeLast(10))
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

    suspend fun checkServiceability(lat: Double?, lng: Double?, addressId: String? = null): ServiceabilityResultDto {
        val body = JSONObject().apply {
            if (!addressId.isNullOrBlank()) {
                put("address_id", addressId)
            } else if (lat != null && lng != null) {
                put("lat", lat)
                put("lng", lng)
            }
        }
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestObject(
            "POST",
            "/v1/serviceability/check",
            body = body,
            requireAuth = hasToken && !addressId.isNullOrBlank()
        )
        val food = data.optJSONObject("food")
        val grocery = data.optJSONObject("grocery")
        val services = data.optJSONObject("services")
        val zone = data.optJSONObject("zone")
        return ServiceabilityResultDto(
            serviceable = data.optBoolean("serviceable", true),
            foodServiceable = food?.optBoolean("serviceable", true) ?: data.optBoolean("serviceable", true),
            groceryServiceable = grocery?.optBoolean("serviceable", true) ?: data.optBoolean("serviceable", true),
            servicesServiceable = services?.optBoolean("serviceable", true) ?: data.optBoolean("serviceable", true),
            zoneName = zone?.optStringOrNull("name") ?: data.optStringOrNull("zone_name"),
            reason = data.optStringOrNull("reason", "message")
        )
    }

    suspend fun getZones(): List<ZoneDto> {
        val data = requestAny("GET", "/v1/zones", requireAuth = false)
        return extractArray(data, "zones", "items").mapObjects { z ->
            ZoneDto(
                id = z.optStringOrNull("id").orEmpty(),
                name = z.optStringOrNull("name").orEmpty(),
                city = z.optStringOrNull("city").orEmpty(),
                radiusKm = z.optDoubleOrNull("radius_km", "radiusKm"),
                active = z.optBoolean("is_active", z.optBoolean("active", true))
            )
        }
    }

    suspend fun getHome(lat: Double?, lng: Double?, addressId: String?, vertical: Vertical = Vertical.FOOD): HomeResponseDto {
        val query = buildLocationQuery(lat, lng, addressId).toMutableMap()
        query["schema"] = "1"
        query["vertical"] = ApiJsonMapper.toBackendVertical(vertical)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestObject("GET", "/v1/home", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        val banners = extractArray(data, "banners").mapObjectsWithIndex(ApiJsonMapper::parseBanner)
        val categories = extractArray(data, "categories").mapObjectsWithIndex(ApiJsonMapper::parseCategory)

        val foodObj = data.optJSONObject("food")
        val groceryObj = data.optJSONObject("grocery")
        val servicesObj = data.optJSONObject("services")

        val foodStores = extractArray(foodObj, "stores").mapObjects(ApiJsonMapper::parseStore)
        val groceryStores = extractArray(groceryObj, "stores").mapObjects(ApiJsonMapper::parseStore)
        val directStores = extractArray(data, "stores").mapObjects(ApiJsonMapper::parseStore)
        val allStores = (foodStores + groceryStores + directStores)
            .filter { it.open }
            .distinctBy { it.id }
        val openStoreIds = allStores.map { it.id }.toSet()

        val foodItems = extractArray(foodObj, "items").mapObjects { ApiJsonMapper.parseStoreItem(it, fallbackVertical = Vertical.FOOD) }
        val groceryItems = extractArray(groceryObj, "products", "items").mapObjects { ApiJsonMapper.parseStoreItem(it, fallbackVertical = Vertical.GROCERY) }
        val allItems = (foodItems + groceryItems)
            .filter { it.storeId in openStoreIds }
            .distinctBy { "${it.storeId}:${it.id}" }

        val providers = extractArray(servicesObj, "providers").ifEmpty { extractArray(data, "providers") }
            .mapObjects(ApiJsonMapper::parseProvider)
        val packages = extractArray(servicesObj, "packages").ifEmpty { extractArray(data, "packages") }
            .mapObjects(ApiJsonMapper::parseServicePackage)

        val svcObj = data.optJSONObject("serviceability")
        val serviceable = if (svcObj != null && svcObj.has("food")) {
            listOf("food", "grocery", "services").any { svcObj.optBoolean(it, false) }
        } else svcObj?.optBoolean("serviceable", true) ?: true
        val reason = svcObj?.optStringOrNull("reason", "message")
        val headerDto = data.optJSONObject("header")?.let { h ->
            val cfg = h.optJSONObject("config") ?: h
            val bg = cfg.optJSONObject("background")
            val cta = cfg.optJSONObject("cta")
            val colorsArr = bg?.optJSONArray("colors")
            val hintsArr = cfg.optJSONArray("searchHints")
            HomeHeaderDto(
                id = h.optStringOrNull("id").orEmpty(),
                vertical = h.optStringOrNull("vertical") ?: "FOOD",
                title = cfg.optStringOrNull("title").orEmpty(),
                subtitle = cfg.optStringOrNull("subtitle"),
                textColor = cfg.optStringOrNull("textColor"),
                statusBarIcons = cfg.optStringOrNull("statusBarIcons") ?: "light",
                bgType = bg?.optStringOrNull("type") ?: "gradient",
                bgColors = buildList {
                    if (colorsArr != null) {
                        for (i in 0 until colorsArr.length()) {
                            colorsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                },
                bgImageUrl = bg?.optStringOrNull("imageUrl"),
                ctaLabel = cta?.optStringOrNull("label"),
                ctaDeepLink = cta?.optStringOrNull("deepLink"),
                searchHints = buildList {
                    if (hintsArr != null) {
                        for (i in 0 until hintsArr.length()) {
                            hintsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
            )
        }
        return HomeResponseDto(
            banners = banners,
            categories = categories,
            stores = allStores,
            items = allItems,
            providers = providers,
            packages = packages,
            serviceable = serviceable,
            serviceabilityReason = reason,
            header = headerDto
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
                ?: startIso?.let(ApiJsonMapper::formatServiceSlot) ?: "Slot"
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
        val coupons = extractArray(data, "coupons").mapObjects(ApiJsonMapper::parseCoupon)
        return SearchResponseDto(stores, items, providers, packages, coupons)
    }

    suspend fun getSearchSuggestions(lat: Double?, lng: Double?, addressId: String?): SearchSuggestionsDto {
        val query = buildLocationQuery(lat, lng, addressId)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestObject("GET", "/v1/search/suggestions", query = query, requireAuth = hasToken)
        fun strList(key: String): List<String> {
            val arr = data.optJSONArray(key) ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
        return SearchSuggestionsDto(
            mealPeriod = data.optStringOrNull("meal_period").orEmpty(),
            mealPeriodLabel = data.optStringOrNull("meal_period_label").orEmpty(),
            recentSearches = strList("recent_searches"),
            popularSearches = strList("popular_searches"),
            timeBasedSuggestions = extractArray(data, "time_based_suggestions").mapObjects { ApiJsonMapper.parseStoreItem(it) },
            bestSellers = extractArray(data, "best_sellers").mapObjects { ApiJsonMapper.parseStoreItem(it) }
        )
    }

    suspend fun clearSearchHistory() {
        requestAny("DELETE", "/v1/search/history", requireAuth = true)
    }

    suspend fun getStoreSuggestions(storeId: String, excludeItemIds: List<String> = emptyList(), limit: Int = 8): List<StoreItem> {
        val query = mutableMapOf("limit" to limit.coerceIn(1, 20).toString())
        val exclude = excludeItemIds.filter { it.isNotBlank() }.joinToString(",")
        if (exclude.isNotBlank()) query["exclude_item_ids"] = exclude
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestObject("GET", "/v1/stores/$storeId/suggestions", query = query, requireAuth = hasToken)
        return extractArray(data, "items").mapObjects {
            ApiJsonMapper.parseStoreItem(it, fallbackStoreId = storeId)
        }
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
            val t = obj.optStringOrNull("target_type", "targetType")?.lowercase()
            val id = obj.optStringOrNull("target_id", "targetId").orEmpty()
            val storeId = obj.optStringOrNull("store_id", "storeId")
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

    suspend fun getServerCarts(): JSONArray {
        val allCarts = requestAny("GET", "/v1/carts", requireAuth = true)
        return extractArray(allCarts, "carts", "items")
    }

    suspend fun updateCartItemQty(cartId: String, cartItemId: String, qty: Int, notes: String? = null) {
        val body = JSONObject().apply {
            put("qty", qty)
            if (notes != null) put("notes", notes)
        }
        requestAny("PATCH", "/v1/carts/$cartId/items/$cartItemId", body = body, requireAuth = true)
    }

    suspend fun deleteCartItem(cartId: String, cartItemId: String) {
        requestAny("DELETE", "/v1/carts/$cartId/items/$cartItemId", requireAuth = true)
    }

    suspend fun syncServerCart(storeId: String, items: List<CartItem>): String? =
        cartSyncMutex.withLock { syncServerCartUnlocked(storeId, items) }

    private suspend fun syncServerCartUnlocked(storeId: String, items: List<CartItem>): String? {
        if (storeId.isBlank() || items.isEmpty()) return null
        val cartResp = requestObject(
            "POST",
            "/v1/carts",
            body = JSONObject().put("store_id", storeId),
            requireAuth = true
        )
        val cartObj = cartResp.optJSONObject("cart") ?: cartResp
        val cartId = cartResp.optStringOrNull("id", "cart_id")
            ?: cartObj.optStringOrNull("id", "cart_id")
            ?: return null

        // Delta reconciliation using PATCH/DELETE/POST so existing matching rows are updated cleanly.
        val existingItems = cartObj.optJSONArray("items") ?: runCatching {
            val cartsArr = getServerCarts()
            var matched: JSONArray? = null
            for (i in 0 until cartsArr.length()) {
                val c = cartsArr.optJSONObject(i) ?: continue
                if (c.optStringOrNull("id", "cart_id") == cartId) {
                    matched = c.optJSONArray("items") ?: c.optJSONArray("cart_items")
                    break
                }
            }
            matched
        }.getOrNull()

        data class ExistingRow(val rowId: String, val signature: String, val qty: Int)
        fun itemSignature(itemId: String, variantId: String?, addonIds: List<String>): String =
            "$itemId|${variantId.orEmpty()}|${addonIds.filter { it.isNotBlank() }.sorted().joinToString(",")}"

        val existingRows = mutableListOf<ExistingRow>()
        if (existingItems != null) {
            for (i in 0 until existingItems.length()) {
                val row = existingItems.optJSONObject(i) ?: continue
                val rowId = row.optStringOrNull("id", "cart_item_id", "cartItemId") ?: continue
                val rItemId = row.optStringOrNull("item_id", "itemId").orEmpty()
                val rVariant = row.optStringOrNull("variant_id", "variantId")
                val rAddonsArr = row.optJSONArray("addon_ids") ?: row.optJSONArray("addonIds")
                val rAddons = buildList {
                    if (rAddonsArr != null) {
                        for (j in 0 until rAddonsArr.length()) {
                            rAddonsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                existingRows.add(
                    ExistingRow(
                        rowId = rowId,
                        signature = itemSignature(rItemId, rVariant, rAddons),
                        qty = row.optInt("qty", row.optInt("quantity", 1))
                    )
                )
            }
        }

        val desiredBySig = items.associateBy { itemSignature(it.itemId, it.variantId, it.addonIds) }
        val keptSigs = mutableSetOf<String>()

        for (row in existingRows) {
            val desired = desiredBySig[row.signature]
            if (desired == null) {
                runCatching { deleteCartItem(cartId, row.rowId) }
            } else {
                keptSigs.add(row.signature)
                if (row.qty != desired.quantity) {
                    updateCartItemQty(cartId, row.rowId, desired.quantity)
                }
            }
        }

        items.forEach { item ->
            val sig = itemSignature(item.itemId, item.variantId, item.addonIds)
            if (sig !in keptSigs) {
                val itemBody = JSONObject().apply {
                    put("item_id", item.itemId)
                    put("qty", item.quantity)
                    if (!item.variantId.isNullOrBlank()) put("variant_id", item.variantId)
                    if (item.addonIds.isNotEmpty()) put("addon_ids", JSONArray(item.addonIds))
                }
                requestAny("POST", "/v1/carts/$cartId/items", body = itemBody, requireAuth = true)
            }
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
        redeemCoins: Boolean,
        tipPaise: Long = 0L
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
            if (tipPaise > 0L) put("tip_paise", tipPaise)
            put(
                "items",
                JSONArray().apply {
                    items.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("item_id", item.itemId)
                                put("qty", item.quantity)
                                if (!item.variantId.isNullOrBlank()) put("variant_id", item.variantId)
                                if (item.addonIds.isNotEmpty()) put("addon_ids", JSONArray(item.addonIds))
                            }
                        )
                    }
                }
            )
        }
        val data = requestObject("POST", "/v1/quotes", body = body, requireAuth = true)
        val totalPaise = data.optLongCompat("total_paise", "totalPaise", default = 0L)
        return QuoteResult(
            quoteId = data.optStringOrNull("id", "quote_id").orEmpty(),
            subtotalRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("subtotal_paise", "subtotalPaise", default = 0L)),
            deliveryFeeRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("delivery_fee_paise", "deliveryFeePaise", default = 0L)),
            platformFeeRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("platform_fee_paise", "platformFeePaise", default = 0L)),
            discountRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("discount_paise", "coupon_discount_paise", "couponDiscountPaise", default = 0L)),
            coinDiscountRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("coin_discount_paise", "coinDiscountPaise", default = 0L)),
            totalRupees = ApiJsonMapper.paiseToRupees(totalPaise),
            totalPaise = totalPaise,
            packingFeeRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("packing_fee_paise", "packingFeePaise", default = 0L)),
            taxRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("tax_paise", "taxPaise", default = 0L)),
            tipRupees = ApiJsonMapper.paiseToRupees(data.optLongCompat("tip_paise", "tipPaise", default = tipPaise)),
            coinEarnEstimate = data.optLongCompat("coin_earn_estimate", "coins_to_earn", default = 0L),
            couponCode = data.optStringOrNull("coupon_code", "couponCode"),
            expiresAt = data.optStringOrNull("expires_at", "expiresAt")
        )
    }

    // ---------- Orders ----------

    suspend fun getOrders(): List<Order> {
        return getPages("/v1/orders", "orders", "items").mapObjects(ApiJsonMapper::parseOrder)
    }

    suspend fun getOrderDetail(orderId: String): Order {
        val data = requestObject("GET", "/v1/orders/$orderId", requireAuth = true)
        val rawOrder = data.optJSONObject("order") ?: data
        val merged = JSONObject(rawOrder.toString())
        val outerOtp = data.optStringOrNull(
            "delivery_otp",
            "delivery_otp_owner_only",
            "deliveryOtp",
            "handover_otp",
            "handoverOtp",
            "otp",
            "delivery_code"
        )
        if (!outerOtp.isNullOrBlank() && merged.optStringOrNull("delivery_otp", "deliveryOtp", "handover_otp", "otp").isNullOrBlank()) {
            merged.put("delivery_otp", outerOtp)
        }
        val outerItems = data.optJSONArray("items") ?: data.optJSONArray("order_items")
        if (outerItems != null && (merged.optJSONArray("items") == null || merged.optJSONArray("items")?.length() == 0)) {
            merged.put("items", outerItems)
        }
        listOf("store", "rider", "delivery_partner", "pickup_location", "drop_location", "rider_location", "store_location", "delivery_location")
            .forEach { key ->
                val outerObj = data.optJSONObject(key)
                if (outerObj != null && merged.optJSONObject(key) == null) {
                    merged.put(key, outerObj)
                }
            }
        val outerEta = data.optLongCompat("eta_minutes", "etaMinutes", "estimated_minutes", default = -1L)
        if (outerEta > 0L && merged.optLongCompat("eta_minutes", "etaMinutes", default = -1L) <= 0L) {
            merged.put("eta_minutes", outerEta)
        }
        return ApiJsonMapper.parseOrder(merged)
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
        quoteId: String? = null,
        tipPaise: Long = 0L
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
                        if (address.recipientName.isNotBlank()) put("recipient_name", address.recipientName.trim())
                        if (address.recipientPhone.isNotBlank()) put("recipient_phone", address.recipientPhone.filter(Char::isDigit).takeLast(10))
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
            if (tipPaise > 0L) put("tip_paise", tipPaise)
            put(
                "items",
                JSONArray().apply {
                    items.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("item_id", item.itemId)
                                put("qty", item.quantity)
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
        val rawOrder = data.optJSONObject("order") ?: data
        val merged = JSONObject(rawOrder.toString())
        val outerOtp = data.optStringOrNull(
            "delivery_otp_owner_only",
            "delivery_otp",
            "deliveryOtp",
            "handover_otp",
            "handoverOtp",
            "otp",
            "delivery_code"
        )
        if (!outerOtp.isNullOrBlank() && merged.optStringOrNull("delivery_otp", "deliveryOtp", "handover_otp", "otp").isNullOrBlank()) {
            merged.put("delivery_otp", outerOtp)
        }
        val outerItems = data.optJSONArray("items") ?: data.optJSONArray("order_items")
        if (outerItems != null && (merged.optJSONArray("items") == null || merged.optJSONArray("items")?.length() == 0)) {
            merged.put("items", outerItems)
        }
        val parsed = ApiJsonMapper.parseOrder(merged)
        val totalPaise = merged.optLongCompat("total_paise", "totalPaise", default = ApiJsonMapper.rupeesToPaise(parsed.total))
        return parsed to totalPaise
    }

    suspend fun createOrderShareLink(orderId: String): OrderShareLinkDto {
        val data = requestObject("POST", "/v1/orders/$orderId/share-link", body = JSONObject(), requireAuth = true)
        return OrderShareLinkDto(
            orderId = data.optStringOrNull("order_id") ?: orderId,
            shareUrl = data.optStringOrNull("share_url", "url").orEmpty(),
            appDeepLink = data.optStringOrNull("app_deep_link"),
            expiresAt = data.optStringOrNull("expires_at")
        )
    }

    suspend fun getOrderTracking(orderId: String): TrackingSnapshotDto {
        val data = requestObject("GET", "/v1/orders/$orderId/tracking", requireAuth = true)
        return parseTrackingSnapshot(orderId, data)
    }

    suspend fun getBookingInvoice(bookingId: String): BookingInvoiceDto {
        val data = requestObject("GET", "/v1/bookings/$bookingId/invoice", requireAuth = true)
        return ApiJsonMapper.parseBookingInvoice(data, bookingIdFallback = bookingId)
    }

    suspend fun getOrderInvoice(orderId: String): OrderInvoiceDto {
        val data = requestObject("GET", "/v1/orders/$orderId/invoice", requireAuth = true)
        return ApiJsonMapper.parseOrderInvoice(data, orderIdFallback = orderId)
    }

    suspend fun getOrderContacts(orderId: String): OrderContactsDto {
        val data = requestObject("GET", "/v1/orders/$orderId/contacts", requireAuth = true)
        return ApiJsonMapper.parseOrderContacts(data, orderIdFallback = orderId)
    }

    suspend fun reorderOrder(orderId: String): String? {
        val data = requestObject("POST", "/v1/orders/$orderId/reorder", body = JSONObject(), requireAuth = true)
        return data.optStringOrNull("cart_id", "cartId", "id")
            ?: data.optJSONObject("cart")?.optStringOrNull("id")
    }

    suspend fun respondOrderSubstitution(orderId: String, orderItemId: String, accept: Boolean) {
        val body = JSONObject().apply {
            put("decision", if (accept) "accept" else "reject")
            put("action", if (accept) "accept" else "reject")
            put("accept", accept)
        }
        requestAny(
            "POST",
            "/v1/orders/$orderId/items/$orderItemId/substitution",
            body = body,
            requireAuth = true
        )
    }

    // ---------- Bookings ----------

    suspend fun getBookings(): List<Booking> {
        return getPages("/v1/bookings", "bookings", "items").mapObjects(ApiJsonMapper::parseBooking)
    }

    suspend fun getBookingDetail(bookingId: String): Booking {
        val data = requestObject("GET", "/v1/bookings/$bookingId", requireAuth = true)
        val obj = JSONObject((data.optJSONObject("booking") ?: data).toString())
        data.optJSONArray("extras")?.let { obj.put("extras", it) }
        data.optStringOrNull("start_otp")?.let { obj.put("start_otp", it) }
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
            require(!slotStartIso.isNullOrBlank()) { "Please select an available time slot." }
            put("scheduled_start", slotStartIso)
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
                        if (address.recipientName.isNotBlank()) put("recipient_name", address.recipientName.trim())
                        if (address.recipientPhone.isNotBlank()) put("recipient_phone", address.recipientPhone.filter(Char::isDigit).takeLast(10))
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
        val obj = JSONObject((data.optJSONObject("booking") ?: data).toString())
        data.optStringOrNull("start_otp_owner_only")?.let { obj.put("start_otp", it) }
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

    suspend fun rescheduleBooking(
        bookingId: String,
        dateKey: String,
        slotLabel: String,
        slotStartIso: String? = null
    ): Booking {
        val body = JSONObject().apply {
            require(!slotStartIso.isNullOrBlank()) { "Please select an available time slot." }
            put("scheduled_start", slotStartIso)
        }
        val data = requestObject(
            "POST",
            "/v1/bookings/$bookingId/reschedule",
            body = body,
            requireAuth = true
        )
        val obj = data.optJSONObject("booking") ?: data
        return ApiJsonMapper.parseBooking(obj)
    }

    suspend fun respondBookingExtra(bookingId: String, extraId: String, approve: Boolean) {
        val body = JSONObject().apply {
            put("decision", if (approve) "approve" else "reject")
            put("action", if (approve) "approve" else "reject")
            put("approve", approve)
        }
        requestAny(
            "POST",
            "/v1/bookings/$bookingId/extras/$extraId/respond",
            body = body,
            requireAuth = true
        )
    }

    suspend fun getCoupons(
        lat: Double? = null,
        lng: Double? = null,
        addressId: String? = null
    ): List<Coupon> {
        val query = buildLocationQuery(lat, lng, addressId)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestAny("GET", "/v1/coupons", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        return extractArray(data, "coupons", "items").mapObjects(ApiJsonMapper::parseCoupon)
    }

    suspend fun getCategories(
        lat: Double? = null,
        lng: Double? = null,
        addressId: String? = null,
        vertical: Vertical? = null
    ): List<CategoryItem> {
        val query = buildLocationQuery(lat, lng, addressId).toMutableMap()
        if (vertical != null) query["vertical"] = ApiJsonMapper.toBackendVertical(vertical)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestAny("GET", "/v1/categories", query = query, requireAuth = hasToken && !addressId.isNullOrBlank())
        return extractArray(data, "categories", "items").mapObjectsWithIndex(ApiJsonMapper::parseCategory)
    }

    suspend fun getCategoryItems(
        categoryIdOrSlug: String,
        lat: Double? = null,
        lng: Double? = null,
        addressId: String? = null
    ): CategoryItemsResponseDto {
        val categoryKey = categoryIdOrSlug.trim()
        require(categoryKey.isNotEmpty()) { "Category id is required." }
        val query = buildLocationQuery(lat, lng, addressId)
        val hasToken = prefs.getAuthSessionSnapshot().isAuthenticated
        val data = requestObject(
            "GET",
            "/v1/categories/${java.net.URLEncoder.encode(categoryKey, Charsets.UTF_8.name())}/items",
            query = query,
            requireAuth = hasToken && !addressId.isNullOrBlank()
        )
        return ApiJsonMapper.parseCategoryItemsResponse(data, categoryKey)
    }

    suspend fun getBookingTracking(bookingId: String): TrackingSnapshotDto {
        val data = requestObject("GET", "/v1/bookings/$bookingId/tracking", requireAuth = true)
        return parseTrackingSnapshot(bookingId, data)
    }

    suspend fun createWarrantyClaim(
        bookingId: String,
        reason: String,
        details: String? = null
    ): WarrantyClaimDto {
        val body = JSONObject().apply {
            put("reason", reason.trim())
            if (!details.isNullOrBlank()) {
                put("details", details.trim())
                put("description", details.trim())
            }
        }
        val data = requestObject(
            "POST",
            "/v1/bookings/$bookingId/warranty-claims",
            body = body,
            requireAuth = true
        )
        val obj = data.optJSONObject("claim") ?: data.optJSONObject("warranty_claim") ?: data
        return ApiJsonMapper.parseWarrantyClaim(obj)
    }

    suspend fun getWarrantyClaims(bookingId: String): List<WarrantyClaimDto> {
        val data = requestAny(
            "GET",
            "/v1/bookings/$bookingId/warranty-claims",
            requireAuth = true
        )
        return extractArray(data, "claims", "warranty_claims", "items").mapObjects(ApiJsonMapper::parseWarrantyClaim)
    }

    // ---------- Payments & Wallet ----------

    suspend fun createPaymentIntent(
        referenceType: String,
        referenceId: String,
        amountPaise: Long
    ): PaymentCreateResult {
        val body = JSONObject().apply {
            put("purpose", referenceType)
            when (referenceType) {
                "order" -> put("order_id", referenceId)
                "booking" -> put("booking_id", referenceId)
                "wallet_topup" -> put("topup_intent_id", referenceId)
            }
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
        val status = data.optStringOrNull("status") ?: "pending"
        val isCaptured = status.equals("paid", ignoreCase = true) || status.equals("captured", ignoreCase = true)
        val confirmed = data.optBoolean("confirmed", isCaptured)
        return PaymentVerifyResult(
            verified = confirmed || isCaptured,
            paymentId = data.optStringOrNull("payment_id", "id") ?: paymentId.orEmpty(),
            status = status
        )
    }

    suspend fun getPaymentStatus(paymentId: String): PaymentStatusDto {
        val data = requestObject("GET", "/v1/payments/$paymentId", requireAuth = true)
        val obj = data.optJSONObject("payment") ?: data
        return PaymentStatusDto(
            paymentId = obj.optStringOrNull("payment_id", "id") ?: paymentId,
            status = obj.optStringOrNull("status") ?: "pending",
            amountPaise = obj.optLongCompat("amount_paise", default = 0L),
            purpose = obj.optStringOrNull("purpose").orEmpty(),
            razorpayOrderId = obj.optStringOrNull("razorpay_order_id"),
            razorpayPaymentId = obj.optStringOrNull("razorpay_payment_id")
        )
    }

    suspend fun syncPayment(paymentId: String): PaymentVerifyResult {
        val data = requestObject("POST", "/v1/payments/$paymentId/sync", body = JSONObject(), requireAuth = true)
        val status = data.optStringOrNull("status") ?: "pending"
        val isCaptured = status.equals("paid", ignoreCase = true) || status.equals("captured", ignoreCase = true)
        val confirmed = data.optBoolean("confirmed", false)
        return PaymentVerifyResult(
            verified = isCaptured || confirmed,
            paymentId = data.optStringOrNull("payment_id", "id") ?: paymentId,
            status = status
        )
    }

    suspend fun getWalletBalances(): Pair<Long, Long> {
        val data = requestObject("GET", "/v1/wallet", requireAuth = true)
        val moneyPaise = data.optLongCompat("balance_paise", "balancePaise", "cash_balance_paise", "money_paise", default = 0L)
        val coins = data.optLongCompat("coins_balance", "coinsBalance", "coins", "coin_balance", default = 0L)
        return ApiJsonMapper.paiseToRupees(moneyPaise) to coins
    }

    suspend fun getWalletLedger(): Pair<List<WalletTransaction>, List<CoinTransaction>> {
        val arr = getPages("/v1/wallet/ledger", "entries", "ledger", "transactions", "items")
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

    // ---------- Refunds & Support Tickets ----------

    suspend fun getRefunds(): List<RefundRecord> {
        return getPages("/v1/refunds", "refunds", "items").mapObjects(ApiJsonMapper::parseRefundRecord)
    }

    suspend fun getRefundDetail(refundId: String): RefundRecord {
        val data = requestObject("GET", "/v1/refunds/$refundId", requireAuth = true)
        val obj = data.optJSONObject("refund") ?: data
        return ApiJsonMapper.parseRefundRecord(obj)
    }

    suspend fun createRefund(
        entityType: String,
        entityId: String,
        amountPaise: Long,
        reason: String
    ): RefundRecord {
        val body = JSONObject().apply {
            put("reference_type", entityType.trim().lowercase())
            put("reference_id", entityId.trim())
            put("amount_paise", amountPaise)
            put("reason_code", "customer_request")
            put("note", reason.trim().take(300))
        }
        val data = requestObject(
            "POST",
            "/v1/refunds",
            body = body,
            requireAuth = true,
            idempotencyKey = UUID.randomUUID().toString()
        )
        val obj = data.optJSONObject("refund") ?: data
        return ApiJsonMapper.parseRefundRecord(obj)
    }

    suspend fun getTickets(): List<SupportTicket> {
        return getPages("/v1/tickets", "tickets", "items").mapObjects(ApiJsonMapper::parseSupportTicket)
    }

    suspend fun getTicketDetail(ticketId: String): SupportTicket {
        val data = requestObject("GET", "/v1/tickets/$ticketId", requireAuth = true)
        val ticketObj = data.optJSONObject("ticket") ?: data
        val parsed = ApiJsonMapper.parseSupportTicket(ticketObj)
        if (parsed.messages.isEmpty() && data.has("messages")) {
            val msgs = extractArray(data, "messages").mapObjects(ApiJsonMapper::parseTicketMessage)
            return parsed.copy(messages = msgs)
        }
        return parsed
    }

    suspend fun createTicket(
        category: String,
        subject: String,
        description: String,
        orderId: String? = null,
        bookingId: String? = null
    ): SupportTicket {
        val normalizedCategory = when (category.trim().lowercase()) {
            "order_issue" -> "order"
            "booking_issue" -> "booking"
            "general" -> "other"
            else -> category.trim().lowercase()
        }
        val body = JSONObject().apply {
            put("category", normalizedCategory)
            put("subject", subject.trim())
            put("description", description.trim())
            put("message", description.trim())
            if (!orderId.isNullOrBlank()) put("order_id", orderId.trim())
            if (!bookingId.isNullOrBlank()) put("booking_id", bookingId.trim())
        }
        val data = requestObject("POST", "/v1/tickets", body = body, requireAuth = true)
        val obj = data.optJSONObject("ticket") ?: data
        return ApiJsonMapper.parseSupportTicket(obj)
    }

    suspend fun postTicketMessage(ticketId: String, message: String, language: String = "english"): TicketMessage {
        val body = JSONObject().apply {
            put("message", message.trim())
            put("body", message.trim())
            put("language", language)
        }
        val data = requestObject("POST", "/v1/tickets/$ticketId/messages", body = body, requireAuth = true)
        val obj = data.optJSONObject("message") ?: data
        return ApiJsonMapper.parseTicketMessage(obj)
    }

    suspend fun updateTicketStatus(ticketId: String, status: String): SupportTicket {
        val body = JSONObject().put("status", status.trim().lowercase())
        val data = requestObject("POST", "/v1/tickets/$ticketId/status", body = body, requireAuth = true)
        val obj = data.optJSONObject("ticket") ?: data
        return ApiJsonMapper.parseSupportTicket(obj)
    }

    suspend fun escalateTicket(ticketId: String, reason: String? = null): SupportTicket {
        val body = JSONObject().apply {
            if (!reason.isNullOrBlank()) put("reason", reason.trim())
        }
        val data = requestObject("POST", "/v1/tickets/$ticketId/escalate", body = body, requireAuth = true)
        val obj = data.optJSONObject("ticket") ?: data
        return ApiJsonMapper.parseSupportTicket(obj)
    }

    suspend fun bindTicketAttachment(
        ticketId: String,
        objectKey: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ) {
        val body = JSONObject().apply {
            put("object_path", objectKey)
            put("object_key", objectKey)
            put("file_name", fileName)
            put("mime_type", mimeType)
            put("size_bytes", sizeBytes)
        }
        requestAny("POST", "/v1/tickets/$ticketId/attachments", body = body, requireAuth = true)
    }

    // ---------- Media (ImageKit Public) & Private Storage ----------

    suspend fun uploadImageKitMedia(
        base64DataUri: String,
        fileName: String,
        folder: String = "avatars"
    ): ImageUploadResultDto {
        val cleanFolder = folder.trim().trimStart('/').lowercase().ifBlank { "avatars" }
        val body = JSONObject().apply {
            put("file", base64DataUri)
            put("file_name", fileName)
            put("folder", cleanFolder)
        }
        val data = requestObject("POST", "/v1/media/imagekit/upload", body = body, requireAuth = true)
        return ImageUploadResultDto(
            fileId = data.optStringOrNull("file_id", "fileId").orEmpty(),
            url = data.optStringOrNull("url").orEmpty(),
            thumbnailUrl = data.optStringOrNull("thumbnail_url", "thumbnailUrl")
        )
    }

    suspend fun createStorageUploadIntent(
        bucket: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): StorageUploadIntentDto {
        val body = JSONObject().apply {
            put("bucket", bucket)
            put("file_name", fileName)
            put("mime_type", mimeType)
            put("size_bytes", sizeBytes)
        }
        val data = requestObject("POST", "/v1/storage/upload-intent", body = body, requireAuth = true)
        return StorageUploadIntentDto(
            uploadUrl = data.optStringOrNull("upload_url", "uploadUrl").orEmpty(),
            objectKey = data.optStringOrNull("object_key", "objectKey").orEmpty(),
            mimeType = data.optStringOrNull("mime_type", "mimeType") ?: mimeType,
            maxBytes = data.optLongCompat("max_bytes", default = sizeBytes)
        )
    }

    suspend fun confirmStorageUpload(objectKey: String, bucket: String = "support"): Boolean {
        val body = JSONObject().apply {
            put("object_key", objectKey)
            put("bucket", bucket)
        }
        val data = requestObject("POST", "/v1/storage/confirm", body = body, requireAuth = true)
        return data.optBoolean("confirmed", true)
    }

    // ---------- Notifications ----------

    suspend fun getNotifications(): List<AppNotification> {
        return getPages(
            "/v1/notifications",
            "notifications",
            "items",
            extraQuery = mapOf("audience" to "customer"),
        ).mapObjects(ApiJsonMapper::parseNotification)
    }

    suspend fun markNotificationRead(notificationId: String) {
        requestAny(
            "POST",
            "/v1/notifications/$notificationId/read",
            query = mapOf("audience" to "customer"),
            body = JSONObject(),
            requireAuth = true,
        )
    }

    suspend fun deleteNotification(notificationId: String) {
        requestAny(
            "DELETE",
            "/v1/notifications/$notificationId",
            query = mapOf("audience" to "customer"),
            requireAuth = true,
        )
    }

    suspend fun markAllNotificationsRead() {
        requestAny(
            "POST",
            "/v1/notifications/read-all",
            query = mapOf("audience" to "customer"),
            body = JSONObject(),
            requireAuth = true,
        )
    }

    private suspend fun getPages(
        path: String,
        vararg keys: String,
        extraQuery: Map<String, String> = emptyMap(),
    ): JSONArray {
        val result = JSONArray()
        val seen = mutableSetOf<String>()
        var cursor: String? = null
        do {
            val query = buildMap {
                putAll(extraQuery)
                put("limit", "50")
                cursor?.let { put("cursor", it) }
            }
            val data = requestAny("GET", path, query = query, requireAuth = true)
            val items = extractArray(data, *keys)
            for (i in 0 until items.length()) items.optJSONObject(i)?.let { result.put(it) }
            cursor = (data as? JSONObject)?.optStringOrNull("next_cursor", "nextCursor")
            if (cursor != null && !seen.add(cursor)) {
                throw QuickiApiException(500, "INVALID_CURSOR", "The server returned a repeated page.")
            }
        } while (cursor != null && seen.size < 100)
        if (cursor != null) throw QuickiApiException(500, "PAGE_LIMIT", "Too many pages to load.")
        return result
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
            ?: data.optJSONObject("delivery_partner")
            ?: data.optJSONObject("driver")
        val riderLoc = data.optJSONObject("rider_location")
            ?: data.optJSONObject("live_rider_location")
            ?: data.optJSONObject("riderLocation")
        val pickup = data.optJSONObject("pickup_location")
            ?: data.optJSONObject("pickupLocation")
            ?: data.optJSONObject("store_location")
            ?: data.optJSONObject("store")
            ?: data.optJSONObject("pickup")
        val drop = data.optJSONObject("drop_location")
            ?: data.optJSONObject("dropLocation")
            ?: data.optJSONObject("delivery_location")
            ?: data.optJSONObject("delivery_address")
            ?: data.optJSONObject("address_snapshot")
            ?: data.optJSONObject("drop")
            ?: data.optJSONObject("destination")
        val ws = data.optJSONObject("websocket") ?: data.optJSONObject("channels")
        val otp = data.optStringOrNull(
            "delivery_otp",
            "delivery_otp_owner_only",
            "deliveryOtp",
            "handover_otp",
            "handoverOtp",
            "otp",
            "delivery_code"
        )?.trim()?.takeIf { it.isNotBlank() && it != "0000" }
        return TrackingSnapshotDto(
            entityId = entityId,
            status = data.optStringOrNull("status").orEmpty(),
            etaMinutes = (data.optLongCompat("eta_minutes", "etaMinutes", "estimated_minutes", default = -1L).takeIf { it > 0L })
                ?: (riderLoc?.optLongCompat("eta_minutes", "etaMinutes", default = -1L)?.takeIf { it > 0L }),
            distanceKm = data.optDoubleOrNull("distance_km", "distanceKm") ?: riderLoc?.optDoubleOrNull("distance_km", "distanceKm"),
            speedKmh = data.optDoubleOrNull("speed_kmh", "speedKmh") ?: riderLoc?.optDoubleOrNull("speed_kmh", "speedKmh"),
            riderName = rider?.optStringOrNull("full_name", "fullName", "name") ?: data.optStringOrNull("rider_name", "riderName"),
            riderPhone = rider?.optStringOrNull("phone") ?: data.optStringOrNull("rider_phone", "riderPhone"),
            riderLat = riderLoc?.optDoubleOrNull("lat", "latitude") ?: data.optDoubleOrNull("rider_lat", "riderLat"),
            riderLng = riderLoc?.optDoubleOrNull("lng", "longitude") ?: data.optDoubleOrNull("rider_lng", "riderLng"),
            pickupLat = pickup?.optDoubleOrNull("lat", "latitude") ?: data.optDoubleOrNull("pickup_lat", "pickupLat"),
            pickupLng = pickup?.optDoubleOrNull("lng", "longitude") ?: data.optDoubleOrNull("pickup_lng", "pickupLng"),
            dropLat = drop?.optDoubleOrNull("lat", "latitude") ?: data.optDoubleOrNull("drop_lat", "dropLat"),
            dropLng = drop?.optDoubleOrNull("lng", "longitude") ?: data.optDoubleOrNull("drop_lng", "dropLng"),
            trackingChannel = ws?.optStringOrNull("order_channel", "booking_channel") ?: data.optStringOrNull("tracking_channel", "trackingChannel"),
            riderChannel = ws?.optStringOrNull("rider_channel") ?: data.optStringOrNull("rider_channel", "riderChannel"),
            deliveryOtp = otp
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
        retryOn401: Boolean = true,
        retryOnTransient: Boolean = true,
        transientAttempt: Int = 0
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

        val upperMethod = method.uppercase()
        val reqBody = body?.toString()?.toRequestBody(jsonMediaType)
        when (upperMethod) {
            "GET" -> reqBuilder.get()
            "POST" -> reqBuilder.post(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "PATCH" -> reqBuilder.patch(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "PUT" -> reqBuilder.put(reqBody ?: "{}".toRequestBody(jsonMediaType))
            "DELETE" -> if (reqBody != null) reqBuilder.delete(reqBody) else reqBuilder.delete()
        }

        val canRetryTransientRequest = retryOnTransient && transientAttempt < 2 && (
            upperMethod == "GET" ||
                path == "/v1/auth/otp/send" ||
                path == "/v1/auth/otp/verify" ||
                !idempotencyKey.isNullOrBlank()
            )

        val response = try {
            okHttpClient.newCall(reqBuilder.build()).execute()
        } catch (ioe: IOException) {
            if (canRetryTransientRequest && (ioe is SocketTimeoutException || ioe is ConnectException || ioe is UnknownHostException)) {
                _serverWaking.value = true
                try {
                    delay(700L * (transientAttempt + 1))
                    return@withContext requestAny(
                        method = method,
                        path = path,
                        query = query,
                        body = body,
                        requireAuth = requireAuth,
                        idempotencyKey = idempotencyKey,
                        retryOn401 = retryOn401,
                        retryOnTransient = retryOnTransient,
                        transientAttempt = transientAttempt + 1
                    )
                } finally {
                    _serverWaking.value = false
                }
            }
            when (ioe) {
                is SocketTimeoutException -> throw QuickiApiException(
                    httpStatus = 0,
                    code = "TIMEOUT",
                    message = "Quiki took too long to respond. Please retry in a moment."
                )
                is UnknownHostException -> throw QuickiApiException(
                    httpStatus = 0,
                    code = "NETWORK_ERROR",
                    message = "Couldn't reach Quiki. Check your connection or try again shortly."
                )
                else -> throw QuickiApiException(
                    httpStatus = 0,
                    code = "NETWORK_ERROR",
                    message = "Connection to Quiki was interrupted. Please try again."
                )
            }
        }

        val rawBody = response.use { it.body?.string().orEmpty() }
        val status = response.code

        if (canRetryTransientRequest && status in setOf(408, 425, 429, 500, 502, 503, 504, 522, 524, 529)) {
            _serverWaking.value = true
            try {
                val retryAfterMs = response.header("Retry-After")
                    ?.toLongOrNull()
                    ?.times(1_000L)
                    ?.coerceIn(500L, 3_000L)
                response.close()
                delay(retryAfterMs ?: (700L * (transientAttempt + 1)))
                return@withContext requestAny(
                    method = method,
                    path = path,
                    query = query,
                    body = body,
                    requireAuth = requireAuth,
                    idempotencyKey = idempotencyKey,
                    retryOn401 = retryOn401,
                    retryOnTransient = retryOnTransient,
                    transientAttempt = transientAttempt + 1
                )
            } finally {
                _serverWaking.value = false
            }
        }

        if (status == 401 && retryOn401 && requireAuth) {
            when (tryRefreshToken(failedAccessToken = session.accessToken, sourcePath = path)) {
                RefreshResult.SUCCESS -> {
                    return@withContext requestAny(
                        method = method,
                        path = path,
                        query = query,
                        body = body,
                        requireAuth = requireAuth,
                        idempotencyKey = idempotencyKey,
                        retryOn401 = false,
                        retryOnTransient = retryOnTransient,
                        transientAttempt = transientAttempt
                    )
                }
                RefreshResult.TRANSIENT_FAILURE -> {
                    throw QuickiApiException(
                        503,
                        "NETWORK_RETRY",
                        "Server is waking up or connection was interrupted. Please try again."
                    )
                }
                RefreshResult.ENDPOINT_UNAUTHORIZED -> {
                    throw QuickiApiException(401, "UNAUTHORIZED", "This action is not authorized.")
                }
                RefreshResult.REJECTED -> {
                    prefs.clearAuthSession()
                    onSessionExpired()
                    throw QuickiApiException(401, "UNAUTHENTICATED", "Your session expired. Please sign in again.")
                }
            }
        }

        val envelope = runCatching { JSONObject(rawBody) }.getOrNull()
        val rawError = envelope?.opt("error")
        val errorObj = rawError as? JSONObject
        val requestId = envelope?.optStringOrNull("request_id")

        if (status !in 200..299 || rawError != null && rawError != JSONObject.NULL) {
            val code = errorObj?.optStringOrNull("code", "error_code", "errorCode")
                ?: envelope?.optStringOrNull("code", "error_code")
                ?: "HTTP_$status"
            val baseMsg = errorObj?.optStringOrNull("message", "error", "title")
                ?: (rawError as? String)?.takeIf { it.isNotBlank() }
                ?: envelope?.optStringOrNull("message", "error_description", "errorDescription")
                ?: when (status) {
                    408 -> "The server took too long to respond. Please retry."
                    429 -> "Too many requests. Please wait a moment and retry."
                    in 500..599 -> "Quiki is temporarily unavailable. Please try again shortly."
                    else -> "The request could not be completed (HTTP $status). Please review and retry."
                }
            val detailsMsg = formatErrorDetails(errorObj?.opt("details") ?: envelope?.opt("details"))
            val fullMsg = if (!detailsMsg.isNullOrBlank()) "$baseMsg ($detailsMsg)" else baseMsg
            throw QuickiApiException(status, code, fullMsg, requestId)
        }

        return@withContext if (envelope != null && envelope.has("data")) {
            envelope.opt("data")
        } else {
            envelope ?: rawBody
        }
    }

    private enum class RefreshResult { SUCCESS, REJECTED, TRANSIENT_FAILURE, ENDPOINT_UNAUTHORIZED }

    private suspend fun tryRefreshToken(
        failedAccessToken: String,
        sourcePath: String = ""
    ): RefreshResult = refreshMutex.withLock {
        val current = prefs.getAuthSessionSnapshot()
        if (current.accessToken.isNotBlank() && current.accessToken != failedAccessToken) {
            return@withLock RefreshResult.SUCCESS
        }
        if (current.refreshToken.isBlank()) {
            // If a backend does not issue refresh tokens or a secondary route rejects with 401,
            // verify /v1/me before evicting the persisted session on app relaunch.
            if (sourcePath == "/v1/me" || current.accessToken.isBlank()) {
                return@withLock RefreshResult.REJECTED
            }
            val meReq = Request.Builder()
                .url("$baseUrl/v1/me")
                .get()
                .header("Accept", "application/json")
                .header("Authorization", "Bearer ${current.accessToken}")
                .build()
            val meResp = runCatching { okHttpClient.newCall(meReq).execute() }.getOrNull()
                ?: return@withLock RefreshResult.TRANSIENT_FAILURE
            val meCode = meResp.use { it.code }
            return@withLock when {
                meCode in 200..299 -> RefreshResult.ENDPOINT_UNAUTHORIZED
                meCode == 401 || meCode == 403 -> RefreshResult.REJECTED
                else -> RefreshResult.TRANSIENT_FAILURE
            }
        }

        val payload = JSONObject().put("refresh_token", current.refreshToken)
        val req = Request.Builder()
            .url("$baseUrl/v1/auth/refresh")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .build()

        val resp = runCatching { okHttpClient.newCall(req).execute() }.getOrNull()
            ?: return@withLock RefreshResult.TRANSIENT_FAILURE
        val (code, bodyStr) = resp.use { it.code to it.body?.string() }
        if (code == 401 || code == 403) return@withLock RefreshResult.REJECTED
        if (code !in 200..299 || bodyStr.isNullOrBlank()) return@withLock RefreshResult.TRANSIENT_FAILURE
        val root = runCatching { JSONObject(bodyStr) }.getOrNull()
            ?: return@withLock RefreshResult.TRANSIENT_FAILURE
        val dataObj = root.optJSONObject("data") ?: root
        val tokenSource = dataObj.optJSONObject("session")
            ?: dataObj.optJSONObject("tokens")
            ?: dataObj
        val newAccess = tokenSource.optStringOrNull("access_token", "accessToken", "token", "jwt")
            ?: dataObj.optStringOrNull("access_token", "accessToken", "token", "jwt").orEmpty()
        val newRefresh = tokenSource.optStringOrNull("refresh_token", "refreshToken")
            ?: dataObj.optStringOrNull("refresh_token", "refreshToken").orEmpty()
        if (newAccess.isBlank()) return@withLock RefreshResult.TRANSIENT_FAILURE
        prefs.updateTokens(newAccess, newRefresh)
        RefreshResult.SUCCESS
    }

    private fun decodeJwtSubject(jwt: String): String = runCatching {
        val parts = jwt.split(".")
        if (parts.size < 2) return@runCatching ""
        val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val json = JSONObject(String(payloadBytes, Charsets.UTF_8))
        json.optStringOrNull("sub", "user_id", "userId", "uid", "id").orEmpty()
    }.getOrDefault("")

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

    private fun formatErrorDetails(details: Any?): String? {
        if (details == null || details == JSONObject.NULL) return null
        val parts = mutableListOf<String>()
        val obj = details as? JSONObject
        val arr = details as? JSONArray
        val formErrors = obj?.optJSONArray("formErrors")
        if (formErrors != null) {
            for (i in 0 until formErrors.length()) {
                formErrors.optString(i).takeIf { it.isNotBlank() }?.let { parts.add(it) }
            }
        }
        val fieldErrors = obj?.optJSONObject("fieldErrors")
        if (fieldErrors != null) {
            val keys = fieldErrors.keys()
            while (keys.hasNext()) {
                val field = keys.next()
                val arr = fieldErrors.optJSONArray(field)
                val firstErr = arr?.optString(0)?.takeIf { it.isNotBlank() }
                if (firstErr != null) {
                    parts.add("$field: $firstErr")
                } else {
                    fieldErrors.optString(field).takeIf { it.isNotBlank() }?.let { parts.add("$field: $it") }
                }
            }
        }
        if (arr != null) {
            for (index in 0 until arr.length()) {
                val issue = arr.optJSONObject(index)
                val issueText = issue?.optStringOrNull("message", "msg", "error")
                    ?: arr.optString(index).takeIf { it.isNotBlank() }
                issueText?.let(parts::add)
            }
        } else if (obj == null) {
            details.toString().takeIf { it.isNotBlank() }?.let(parts::add)
        }
        return parts.takeIf { it.isNotEmpty() }?.distinct()?.joinToString(", ")?.take(400)
    }

    private inline fun <T> JSONArray.mapObjectsWithIndex(transform: (JSONObject, Int) -> T): List<T> =
        buildList {
            for (i in 0 until length()) {
                optJSONObject(i)?.let { add(transform(it, i)) }
            }
        }
}
