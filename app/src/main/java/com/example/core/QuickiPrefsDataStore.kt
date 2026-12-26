package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CartItem
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.Vertical
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.quickiDataStore: DataStore<Preferences> by preferencesDataStore(name = "quicki_prefs")

data class PersistedAuthSession(
    val accessToken: String = "",
    val refreshToken: String = "",
    val userId: String = "",
    val userPhone: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val mobileSessionActive: Boolean = false
) {
    val isAuthenticated: Boolean
        get() = accessToken.isNotBlank() &&
            (userId.isNotBlank() || userPhone.isNotBlank() || mobileSessionActive)
}

data class ActiveLocationPref(
    val lat: Double? = null,
    val lng: Double? = null,
    val addressId: String? = null,
    val label: String = ""
)

data class PendingPaymentPref(
    val purpose: String, // "order", "booking", "wallet_topup"
    val referenceId: String,
    val paymentId: String,
    val razorpayOrderId: String,
    val amountPaise: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)

class QuickiPrefsDataStore(context: Context) {
    private val dataStore = context.applicationContext.quickiDataStore

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val LAST_VERTICAL = stringPreferencesKey("last_vertical")
        val VERIFIED_PHONE = stringPreferencesKey("verified_phone")
        val PENDING_SIGNUP_NAME = stringPreferencesKey("pending_signup_name")
        val MOBILE_SESSION_ACTIVE = booleanPreferencesKey("mobile_session_active")

        val ACCESS_TOKEN = stringPreferencesKey("api_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("api_refresh_token")
        val USER_ID = stringPreferencesKey("api_user_id")
        val USER_EMAIL = stringPreferencesKey("api_user_email")

        val ACTIVE_LAT = doublePreferencesKey("active_lat")
        val ACTIVE_LNG = doublePreferencesKey("active_lng")
        val ACTIVE_ADDRESS_ID = stringPreferencesKey("active_address_id")
        val ACTIVE_LOCATION_LABEL = stringPreferencesKey("active_location_label")
        val LOCATION_CONFIRMED = booleanPreferencesKey("location_confirmed")

        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val REGISTERED_DEVICE_ID = stringPreferencesKey("registered_device_id")
        val PENDING_PAYMENT_JSON = stringPreferencesKey("pending_payment_json")

        fun cartKey(uid: String) = stringPreferencesKey("cart_json_${uid.replace(Regex("[^a-zA-Z0-9_-]"), "_")}")
    }

    val onboardingDone: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val recentSearches: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[Keys.RECENT_SEARCHES]
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    val lastVertical: Flow<Vertical> = dataStore.data.map { prefs ->
        safeEnum(prefs[Keys.LAST_VERTICAL], Vertical.FOOD)
    }

    val verifiedPhone: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.VERIFIED_PHONE].orEmpty()
    }

    val pendingSignUpName: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.PENDING_SIGNUP_NAME].orEmpty()
    }

    val mobileSessionActive: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.MOBILE_SESSION_ACTIVE] ?: false
    }

    val authSession: Flow<PersistedAuthSession> = dataStore.data.map { prefs ->
        PersistedAuthSession(
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            userId = prefs[Keys.USER_ID].orEmpty(),
            userPhone = prefs[Keys.VERIFIED_PHONE].orEmpty(),
            userName = prefs[Keys.PENDING_SIGNUP_NAME].orEmpty(),
            userEmail = prefs[Keys.USER_EMAIL].orEmpty(),
            mobileSessionActive = prefs[Keys.MOBILE_SESSION_ACTIVE] ?: false
        )
    }

    val activeLocation: Flow<ActiveLocationPref> = dataStore.data.map { prefs ->
        ActiveLocationPref(
            lat = prefs[Keys.ACTIVE_LAT],
            lng = prefs[Keys.ACTIVE_LNG],
            addressId = prefs[Keys.ACTIVE_ADDRESS_ID]?.takeIf { it.isNotBlank() },
            label = prefs[Keys.ACTIVE_LOCATION_LABEL].orEmpty()
        )
    }

    val locationConfirmed: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.LOCATION_CONFIRMED] ?: false
    }

    val fcmToken: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.FCM_TOKEN].orEmpty()
    }

    suspend fun getAuthSessionSnapshot(): PersistedAuthSession = authSession.first()

    suspend fun getActiveLocationSnapshot(): ActiveLocationPref = activeLocation.first()

    suspend fun getFcmTokenSnapshot(): String = fcmToken.first()

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setLastVertical(vertical: Vertical) {
        dataStore.edit { it[Keys.LAST_VERTICAL] = vertical.name }
    }

    suspend fun saveAuthSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        phone: String,
        name: String,
        email: String = ""
    ) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val cleanName = name.trim().take(80)
        val resolvedUserId = userId.trim().ifBlank {
            if (cleanPhone.isNotBlank()) "phone_$cleanPhone" else ""
        }
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            if (refreshToken.isNotBlank()) {
                prefs[Keys.REFRESH_TOKEN] = refreshToken
            }
            if (resolvedUserId.isNotBlank()) {
                prefs[Keys.USER_ID] = resolvedUserId
            }
            if (cleanPhone.isNotBlank()) prefs[Keys.VERIFIED_PHONE] = cleanPhone
            if (cleanName.isNotBlank()) prefs[Keys.PENDING_SIGNUP_NAME] = cleanName
            if (email.isNotBlank()) prefs[Keys.USER_EMAIL] = email.trim()
            prefs[Keys.MOBILE_SESSION_ACTIVE] = true
            prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            if (refreshToken.isNotBlank()) {
                prefs[Keys.REFRESH_TOKEN] = refreshToken
            }
        }
    }

    suspend fun clearAuthSession() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.VERIFIED_PHONE)
            prefs.remove(Keys.PENDING_SIGNUP_NAME)
            prefs.remove(Keys.ACTIVE_ADDRESS_ID)
            prefs.remove(Keys.ACTIVE_LOCATION_LABEL)
            prefs.remove(Keys.LOCATION_CONFIRMED)
            prefs.remove(Keys.REGISTERED_DEVICE_ID)
            prefs.remove(Keys.PENDING_PAYMENT_JSON)
            prefs[Keys.MOBILE_SESSION_ACTIVE] = false
        }
    }

    suspend fun startMobileSession(phone: String, name: String) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val cleanName = name.trim().take(80)
        dataStore.edit { prefs ->
            prefs[Keys.VERIFIED_PHONE] = cleanPhone
            if (cleanName.isNotBlank()) {
                prefs[Keys.PENDING_SIGNUP_NAME] = cleanName
            }
            prefs[Keys.MOBILE_SESSION_ACTIVE] = true
        }
    }

    suspend fun clearVerifiedMobile() {
        clearAuthSession()
    }

    suspend fun saveActiveLocation(
        lat: Double?,
        lng: Double?,
        addressId: String? = null,
        label: String = ""
    ) {
        dataStore.edit { prefs ->
            if (lat != null && lng != null) {
                prefs[Keys.ACTIVE_LAT] = lat
                prefs[Keys.ACTIVE_LNG] = lng
            }
            if (!addressId.isNullOrBlank()) {
                prefs[Keys.ACTIVE_ADDRESS_ID] = addressId
            } else {
                prefs.remove(Keys.ACTIVE_ADDRESS_ID)
            }
            if (label.isNotBlank()) {
                prefs[Keys.ACTIVE_LOCATION_LABEL] = label
            }
            if (lat != null && lng != null) {
                prefs[Keys.LOCATION_CONFIRMED] = true
            }
        }
    }

    suspend fun setLocationConfirmed(confirmed: Boolean) {
        dataStore.edit { it[Keys.LOCATION_CONFIRMED] = confirmed }
    }

    suspend fun setFcmToken(token: String) {
        val clean = token.trim()
        if (clean.isBlank()) return
        dataStore.edit { it[Keys.FCM_TOKEN] = clean }
    }

    suspend fun saveRegisteredDeviceId(deviceId: String) {
        val clean = deviceId.trim()
        dataStore.edit { prefs ->
            if (clean.isBlank()) prefs.remove(Keys.REGISTERED_DEVICE_ID)
            else prefs[Keys.REGISTERED_DEVICE_ID] = clean
        }
    }

    suspend fun getRegisteredDeviceIdSnapshot(): String =
        dataStore.data.first()[Keys.REGISTERED_DEVICE_ID].orEmpty()

    suspend fun savePendingPayment(pref: PendingPaymentPref) {
        val json = JSONObject().apply {
            put("purpose", pref.purpose)
            put("referenceId", pref.referenceId)
            put("paymentId", pref.paymentId)
            put("razorpayOrderId", pref.razorpayOrderId)
            put("amountPaise", pref.amountPaise)
            put("createdAtMs", pref.createdAtMs)
        }.toString()
        dataStore.edit { it[Keys.PENDING_PAYMENT_JSON] = json }
    }

    suspend fun getPendingPaymentSnapshot(): PendingPaymentPref? {
        val raw = runCatching { dataStore.data.first()[Keys.PENDING_PAYMENT_JSON] }.getOrNull()
            ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val paymentId = o.optString("paymentId")
            val refId = o.optString("referenceId")
            if (paymentId.isBlank() || refId.isBlank()) return@runCatching null
            PendingPaymentPref(
                purpose = o.optString("purpose", "order"),
                referenceId = refId,
                paymentId = paymentId,
                razorpayOrderId = o.optString("razorpayOrderId"),
                amountPaise = o.optLong("amountPaise", 0L),
                createdAtMs = o.optLong("createdAtMs", 0L)
            )
        }.getOrNull()
    }

    suspend fun clearPendingPayment() {
        dataStore.edit { it.remove(Keys.PENDING_PAYMENT_JSON) }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
                ?: emptyList()
            val updated = (listOf(clean) + current).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun loadCartState(uid: String): CartState {
        val raw = runCatching { dataStore.data.first()[Keys.cartKey(uid)] }.getOrNull() ?: return CartState()
        return decodeCart(raw)
    }

    suspend fun saveCartState(uid: String, cart: CartState) {
        dataStore.edit { prefs ->
            val key = Keys.cartKey(uid)
            if (cart.empty) {
                prefs.remove(key)
            } else {
                prefs[key] = encodeCart(cart)
            }
        }
    }

    private fun encodeCart(cart: CartState): String {
        val root = JSONObject().apply {
            put("storeId", cart.storeId ?: "")
            put("storeName", cart.storeName)
            put("vertical", cart.vertical.name)
            val arr = JSONArray()
            cart.items.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("key", item.key)
                        put("itemId", item.itemId)
                        put("name", item.name)
                        put("unitPrice", item.unitPrice)
                        put("addOnTotal", item.addOnTotal)
                        put("selectedAddOns", JSONArray(item.selectedAddOns))
                        put("quantity", item.quantity)
                        put("maxStock", item.maxStock)
                        put("veg", item.veg)
                        put("unitLabel", item.unitLabel)
                        put("variantId", item.variantId ?: "")
                        put("addonIds", JSONArray(item.addonIds))
                    }
                )
            }
            put("items", arr)
            cart.appliedCoupon?.let { c ->
                put(
                    "coupon",
                    JSONObject().apply {
                        put("id", c.id)
                        put("code", c.code)
                        put("title", c.title)
                        put("description", c.description ?: "")
                        put("discountType", c.discountType)
                        put("discountValue", c.discountValue)
                        put("minOrder", c.minOrder)
                        put("maxDiscount", c.maxDiscount)
                        put("category", c.category)
                        put("active", c.active)
                    }
                )
            }
        }
        return root.toString()
    }

    private fun decodeCart(raw: String): CartState = runCatching {
        val root = JSONObject(raw)
        val storeId = root.optString("storeId").takeIf { it.isNotBlank() }
        val storeName = root.optString("storeName")
        val vertical = safeEnum(root.optString("vertical"), Vertical.FOOD)
        val itemsArr = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val o = itemsArr.getJSONObject(i)
                val addOnArr = o.optJSONArray("selectedAddOns") ?: JSONArray()
                val addOns = List(addOnArr.length()) { idx -> addOnArr.optString(idx) }
                val addonIdArr = o.optJSONArray("addonIds") ?: JSONArray()
                val addonIds = List(addonIdArr.length()) { idx -> addonIdArr.optString(idx) }.filter { it.isNotBlank() }
                add(
                    CartItem(
                        key = o.getString("key"),
                        itemId = o.getString("itemId"),
                        name = o.getString("name"),
                        unitPrice = o.getInt("unitPrice"),
                        addOnTotal = o.optInt("addOnTotal", 0),
                        selectedAddOns = addOns,
                        quantity = o.optInt("quantity", 1),
                        maxStock = o.optInt("maxStock", 50),
                        veg = o.optBoolean("veg", true),
                        unitLabel = o.optString("unitLabel", ""),
                        variantId = o.optString("variantId").takeIf { it.isNotBlank() },
                        addonIds = addonIds
                    )
                )
            }
        }
        val couponObj = root.optJSONObject("coupon")
        val coupon = couponObj?.let { c ->
            Coupon(
                id = c.optString("id"),
                code = c.optString("code"),
                title = c.optString("title"),
                description = c.optString("description").takeIf { it.isNotBlank() },
                discountType = c.optString("discountType", "FLAT"),
                discountValue = c.optLong("discountValue", 0L),
                minOrder = c.optLong("minOrder", 0L),
                maxDiscount = c.optLong("maxDiscount", 0L),
                category = c.optString("category", "ALL"),
                active = c.optBoolean("active", true)
            )
        }
        if (storeId == null || items.isEmpty()) CartState()
        else CartState(storeId = storeId, storeName = storeName, vertical = vertical, items = items, appliedCoupon = coupon)
    }.getOrDefault(CartState())
}
