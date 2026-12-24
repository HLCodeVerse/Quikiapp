package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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

class QuickiPrefsDataStore(context: Context) {
    private val dataStore = context.applicationContext.quickiDataStore

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val LAST_VERTICAL = stringPreferencesKey("last_vertical")
        val VERIFIED_PHONE = stringPreferencesKey("verified_phone")
        val PENDING_SIGNUP_NAME = stringPreferencesKey("pending_signup_name")
        val MOBILE_SESSION_ACTIVE = booleanPreferencesKey("mobile_session_active")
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
        val raw = safeEnum(prefs[Keys.LAST_VERTICAL], Vertical.FOOD)
        if (raw == Vertical.SERVICES) Vertical.FOOD else raw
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

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setLastVertical(vertical: Vertical) {
        dataStore.edit { it[Keys.LAST_VERTICAL] = vertical.name }
    }

    suspend fun startMobileSession(phone: String, name: String) {
        val cleanPhone = phone.filter { it.isDigit() }.take(10)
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
        dataStore.edit { prefs ->
            prefs.remove(Keys.VERIFIED_PHONE)
            prefs.remove(Keys.PENDING_SIGNUP_NAME)
            prefs[Keys.MOBILE_SESSION_ACTIVE] = false
        }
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
                        unitLabel = o.optString("unitLabel", "")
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
