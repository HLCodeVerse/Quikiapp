package com.example

import com.example.core.QuickiPrefsDataStore
import com.example.data.model.BookingStatus
import com.example.data.model.CartItem
import com.example.data.model.CartState
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Vertical
import com.example.data.remote.ApiJsonMapper
import com.example.data.remote.QuickiApiException
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickiBackendApiTest {

    @Test
    fun `parseAppConfig converts paise fees, version metadata, pauses, and maintenance`() {
        val json = JSONObject(
            """
            {
              "fees": {
                "delivery_fee_paise": 3500,
                "free_delivery_above_paise": 49900,
                "platform_fee_paise": 700
              },
              "version": {
                "latest_version_code": 12,
                "min_version_code": 8,
                "latest_version_name": "2.4.0",
                "update_title": "Quiki 2.4",
                "update_message": "Faster tracking & live search",
                "update_url": "https://cdn.example.com/quiki.apk",
                "force_update": true
              },
              "pauses": [
                { "scope": "GROCERY" }
              ],
              "maintenance_mode": true,
              "maintenance_message": "Nightly DB upgrade"
            }
            """.trimIndent()
        )
        val config = ApiJsonMapper.parseAppConfig(json)
        assertEquals(35L, config.deliveryFee)
        assertEquals(499L, config.freeDeliveryAbove)
        assertEquals(7L, config.platformFee)
        assertEquals(12L, config.latestVersionCode)
        assertEquals(8L, config.minVersionCode)
        assertEquals("2.4.0", config.latestVersionName)
        assertTrue(config.forceUpdate)
        assertTrue(config.maintenanceMode)
        assertEquals("Nightly DB upgrade", config.maintenanceMessage)
        assertEquals(listOf("GROCERY"), config.pausedVerticals)
    }

    @Test
    fun `parseStore and parseStoreItem extract geo coords, imageUrl, variants, and addons`() {
        val storeJson = JSONObject(
            """
            {
              "id": "st_101",
              "name": "Biryani House",
              "vertical": "food",
              "cuisines": "Biryani, Mughlai",
              "rating": 4.7,
              "rating_count": 1420,
              "avg_prep_minutes": 22,
              "distance_km": 1.4,
              "cost_for_two_paise": 45000,
              "veg_only": false,
              "offer_badge": "20% OFF",
              "cover_url": "https://ik.imagekit.io/quiki/biryani.jpg",
              "lat": 12.9716,
              "lng": 77.5946,
              "is_open": true
            }
            """.trimIndent()
        )
        val store = ApiJsonMapper.parseStore(storeJson)
        assertEquals("FOOD", store.vertical)
        assertEquals("https://ik.imagekit.io/quiki/biryani.jpg", store.imageUrl)
        assertEquals(450L, store.costForTwo)
        assertEquals(12.9716, store.lat!!, 0.0001)
        assertEquals(77.5946, store.lng!!, 0.0001)

        val itemJson = JSONObject(
            """
            {
              "id": "it_55",
              "store_id": "st_101",
              "vertical": "food",
              "name": "Hyderabadi Dum Biryani",
              "price_paise": 28900,
              "mrp_paise": 34000,
              "is_veg": false,
              "image_url": "https://ik.imagekit.io/quiki/dum.jpg",
              "variants": [{ "id": "var_reg", "name": "Regular" }],
              "addon_groups": [
                {
                  "id": "grp_1",
                  "addons": [
                    { "id": "add_raita", "name": "Double Raita", "price_paise": 3500 }
                  ]
                }
              ]
            }
            """.trimIndent()
        )
        val item = ApiJsonMapper.parseStoreItem(itemJson)
        assertEquals(289L, item.price)
        assertEquals(340L, item.mrp)
        assertEquals("var_reg", item.defaultVariantId)
        assertEquals(1, item.addOns.size)
        assertEquals("add_raita", item.addOns.first().id)
        assertEquals(35L, item.addOns.first().price)
        assertFalse(item.veg)
    }

    @Test
    fun `parseOrder maps rider tracking GPS, paise totals, and status enums`() {
        val orderJson = JSONObject(
            """
            {
              "id": "ord_99",
              "order_no": "QK-10099",
              "user_id": "usr_1",
              "store_id": "st_101",
              "store_name": "Biryani House",
              "vertical": "food",
              "status": "picked_up",
              "payment_method": "razorpay",
              "payment_status": "paid",
              "handover_otp": "4821",
              "subtotal_paise": 28900,
              "delivery_fee_paise": 2500,
              "platform_fee_paise": 500,
              "discount_paise": 5000,
              "total_paise": 26900,
              "pickup_location": { "coordinates": [77.5946, 12.9716] },
              "drop_location": { "coordinates": [77.6012, 12.9801] },
              "rider": { "full_name": "Ramesh K", "phone": "+919876543210" },
              "rider_lat": 12.9755,
              "rider_lng": 77.5980,
              "items": [
                {
                  "item_id": "it_55",
                  "item_name": "Dum Biryani",
                  "quantity": 1,
                  "unit_price_paise": 28900
                }
              ]
            }
            """.trimIndent()
        )
        val order = ApiJsonMapper.parseOrder(orderJson)
        assertEquals(OrderStatus.PICKED_UP.name, order.status)
        assertEquals(PaymentMethod.RAZORPAY.name, order.paymentMethod)
        assertEquals("4821", order.deliveryOtp)
        assertEquals(269L, order.total)
        assertEquals("Ramesh K", order.riderName)
        assertEquals("+919876543210", order.riderPhone)
        assertEquals(12.9716, order.pickupLat!!, 0.0001)
        assertEquals(77.5946, order.pickupLng!!, 0.0001)
        assertEquals(12.9801, order.dropLat!!, 0.0001)
        assertEquals(77.6012, order.dropLng!!, 0.0001)
        assertEquals(12.9755, order.riderLat!!, 0.0001)
        assertEquals(77.5980, order.riderLng!!, 0.0001)
    }

    @Test
    fun `status mapping and friendly error messages match API contract`() {
        assertEquals(OrderStatus.PREPARING, ApiJsonMapper.mapOrderStatus("ready_for_pickup"))
        assertEquals(BookingStatus.CONFIRMED, ApiJsonMapper.mapBookingStatus("on_the_way"))

        val radiusErr = QuickiApiException(400, "NOT_SERVICEABLE", "Too far")
        assertTrue(radiusErr.toUserFriendlyMessage().contains("2 km"))

        val slotErr = QuickiApiException(409, "SLOT_TAKEN", "Locked")
        assertTrue(slotErr.toUserFriendlyMessage().contains("slot", ignoreCase = true))

        assertNotNull(ApiJsonMapper.parseTimestamp("2026-12-25T08:15:30.123Z"))
    }

    @Test
    fun `prefs cart serialization preserves variantId and addonIds`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val prefs = QuickiPrefsDataStore(context)
        val cart = CartState(
            storeId = "st_101",
            storeName = "Biryani House",
            vertical = Vertical.FOOD,
            items = listOf(
                CartItem(
                    key = "it_55|add_raita",
                    itemId = "it_55",
                    name = "Dum Biryani",
                    unitPrice = 289,
                    addOnTotal = 35,
                    selectedAddOns = listOf("Double Raita"),
                    quantity = 2,
                    maxStock = 10,
                    veg = false,
                    unitLabel = "1 bowl",
                    variantId = "var_reg",
                    addonIds = listOf("add_raita")
                )
            )
        )
        prefs.saveCartState("test_api_uid", cart)
        val loaded = prefs.loadCartState("test_api_uid")
        assertEquals("st_101", loaded.storeId)
        assertEquals(1, loaded.items.size)
        assertEquals("var_reg", loaded.items.first().variantId)
        assertEquals(listOf("add_raita"), loaded.items.first().addonIds)
        prefs.saveCartState("test_api_uid", CartState())
    }

    @Test
    fun `parseAddress reads line1, state, isDefault, location object, and timestamps`() {
        val json = JSONObject(
            """
            {
              "id": "addr_1",
              "label": "Work",
              "line1": "45 Residency Road",
              "line2": "Floor 2",
              "landmark": "Near Metro",
              "city": "Bengaluru",
              "state": "Karnataka",
              "pincode": "560025",
              "location": { "lat": 12.9710, "lng": 77.6000 },
              "isDefault": true,
              "createdAt": "2026-12-25T10:11:00.624Z",
              "updatedAt": "2026-12-25T10:12:00.624Z"
            }
            """.trimIndent()
        )
        val addr = ApiJsonMapper.parseAddress(json)
        assertEquals("addr_1", addr.id)
        assertEquals("Work", addr.label)
        assertEquals("45 Residency Road, Floor 2", addr.fullAddress)
        assertEquals("Near Metro", addr.landmark)
        assertEquals("Bengaluru", addr.city)
        assertEquals("Karnataka", addr.state)
        assertEquals("560025", addr.pincode)
        assertTrue(addr.defaultAddress)
        assertEquals(12.9710, addr.lat!!, 0.0001)
        assertEquals(77.6000, addr.lng!!, 0.0001)
        assertNotNull(addr.createdAt)
        assertNotNull(addr.updatedAt)

        assertEquals("Odisha", com.example.core.inferStateFromCityOrPin("Berhampur", "761001"))
        assertEquals("Karnataka", com.example.core.inferStateFromCityOrPin("Bengaluru", "560038"))
    }
}
