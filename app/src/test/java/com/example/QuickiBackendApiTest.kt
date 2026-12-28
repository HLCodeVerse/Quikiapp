package com.example

import com.example.core.PersistedAuthSession
import com.example.core.QuickiPrefsDataStore
import com.example.data.model.BookingStatus
import com.example.data.model.CartItem
import com.example.data.model.CartState
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Vertical
import com.example.data.remote.ApiJsonMapper
import com.example.data.remote.QuickiApiException
import com.example.ui.components.isValidGeoCoord
import kotlinx.coroutines.flow.first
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
    fun `maps backend contact details and service booking times in India`() {
        val address = ApiJsonMapper.parseAddress(JSONObject(
            """{"id":"addr","contactName":"Asha","contactPhone":"9876543210","location":{"lat":12.97,"lng":77.59}}"""
        ))
        assertEquals("Asha", address.recipientName)
        assertEquals("9876543210", address.recipientPhone)
        assertEquals(12.97, address.lat!!, 0.0001)
        assertEquals("10:00 AM", ApiJsonMapper.formatServiceSlot("2026-12-27T04:30:00.000Z"))
        val booking = ApiJsonMapper.parseBooking(JSONObject(
            """{"id":"booking","packageId":"pkg","scheduledStart":"2026-12-27T04:30:00.000Z","packagePricePaise":25000}"""
        ))
        assertEquals("pkg", booking.packageId)
        assertEquals("10:00 AM", booking.slot)
        assertEquals(250L, booking.estimatedPrice)
    }

    @Test
    fun `maps backend order lines and proposed substitutions`() {
        val order = ApiJsonMapper.parseOrder(JSONObject(
            """{"id":"order","items":[{"id":"line","itemId":"item","itemNameSnapshot":"Milk","qty":3,
            "unitPricePaise":5000,"addonsTotalPaise":2000,"substitutionStatus":"proposed",
            "substitutionPayload":{"replacementItemId":"replacement","replacementName":"Oat milk",
            "replacementPricePaise":6000,"reason":"Out of stock"}}]}"""
        ))
        assertEquals("Milk", order.items.first().name)
        assertEquals(3L, order.items.first().quantity)
        assertEquals(20L, order.items.first().addOnTotal)
        assertEquals("line", order.substitutions.first().orderItemId)
        assertEquals("Oat milk", order.substitutions.first().suggestedName)
    }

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

        assertTrue(QuickiApiException(408, "HTTP_408", "Timeout").toUserFriendlyMessage().contains("too long", ignoreCase = true))
        assertTrue(QuickiApiException(429, "HTTP_429", "Limited").toUserFriendlyMessage().contains("wait", ignoreCase = true))
        assertTrue(QuickiApiException(503, "HTTP_503", "Unavailable").toUserFriendlyMessage().contains("temporarily unavailable", ignoreCase = true))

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
              "recipient_name": "Ananya Das",
              "recipient_phone": "+919876543210",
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
        assertEquals("Ananya Das", addr.recipientName)
        assertEquals("+919876543210", addr.recipientPhone)
        assertEquals("45 Residency Road, Floor 2", addr.fullAddress)
        assertEquals("Near Metro", addr.landmark)
        assertEquals("Bengaluru", addr.city)
        assertEquals("Karnataka", addr.state)
        assertEquals("560025", addr.pincode)
        assertTrue(addr.defaultAddress)
        assertEquals(12.9710, addr.lat!!, 0.0001)
        assertEquals(77.6000, addr.lng!!, 0.0001)
        assertTrue(addr.hasValidCoordinates)
        assertTrue(addr.isCheckoutComplete)
        assertTrue(addr.missingCheckoutFields.isEmpty())
        assertNotNull(addr.createdAt)
        assertNotNull(addr.updatedAt)

        val incomplete = addr.copy(recipientName = "", lat = null, lng = null)
        assertFalse(incomplete.isCheckoutComplete)
        assertTrue(incomplete.missingCheckoutFields.contains("Receiver name"))
        assertTrue(incomplete.missingCheckoutFields.contains("Exact map pin"))

        assertEquals("Odisha", com.example.core.inferStateFromCityOrPin("Berhampur", "761001"))
        assertEquals("Karnataka", com.example.core.inferStateFromCityOrPin("Bengaluru", "560038"))
    }

    @Test
    fun `sanitizeSyntheticEmail strips phone local addresses and preserves real emails`() {
        assertEquals("", ApiJsonMapper.sanitizeSyntheticEmail("919876543210@phone.quiki.local"))
        assertEquals("", ApiJsonMapper.sanitizeSyntheticEmail("user@PHONE.QUIKI.LOCAL"))
        assertEquals("", ApiJsonMapper.sanitizeSyntheticEmail("   "))
        assertEquals("ananya@example.com", ApiJsonMapper.sanitizeSyntheticEmail("ananya@example.com"))
    }

    @Test
    fun `parseUserProfile reads camelCase wallet, coins, notificationPrefs, and strips synthetic email`() {
        val json = JSONObject(
            """
            {
              "id": "u_42",
              "fullName": "Rahul Verma",
              "email": "919876543210@phone.quiki.local",
              "phone": "+919876543210",
              "walletBalancePaise": 25000,
              "coinsBalance": 180,
              "referralCode": "RAHUL50",
              "notificationPrefs": {
                "orderUpdates": true,
                "promotional": false,
                "sms": true,
                "push": false
              }
            }
            """.trimIndent()
        )
        val profile = ApiJsonMapper.parseUserProfile(json)
        assertEquals("Rahul Verma", profile.name)
        assertEquals("", profile.email)
        assertEquals(250L, profile.walletBalance)
        assertEquals(180L, profile.coinsBalance)
        assertEquals("RAHUL50", profile.referralCode)
        assertTrue(profile.notificationPrefs.orderUpdates)
        assertFalse(profile.notificationPrefs.promotional)
        assertFalse(profile.notificationPrefs.push)
    }

    @Test
    fun `parseStoreItem handles camelCase fields and variant prices`() {
        val json = JSONObject(
            """
            {
              "id": "it_camel",
              "storeId": "st_1",
              "vertical": "grocery",
              "name": "Fresh Milk",
              "pricePaise": 3400,
              "mrpPaise": 3800,
              "isVeg": true,
              "stock": 12,
              "unitLabel": "500 ml",
              "variants": [
                { "id": "v1", "name": "500 ml", "pricePaise": 3400, "mrpPaise": 3800, "stock": 12, "isDefault": true },
                { "id": "v2", "name": "1 L", "pricePaise": 6500, "mrpPaise": 7200, "stock": 8 }
              ]
            }
            """.trimIndent()
        )
        val item = ApiJsonMapper.parseStoreItem(json)
        assertEquals(34L, item.price)
        assertEquals(38L, item.mrp)
        assertEquals("500 ml", item.unitLabel)
        assertEquals(2, item.variants.size)
        assertEquals("v1", item.defaultVariantId)
        assertEquals("1 L", item.variants[1].name)
        assertEquals(65L, item.variants[1].price)
        assertEquals(72L, item.variants[1].mrp)
    }

    @Test
    fun `parseCoupon converts flat discount paise to rupees`() {
        val json = JSONObject(
            """
            {
              "id": "cp_1",
              "code": "SAVE50",
              "title": "Flat ₹50 off",
              "discountType": "FLAT",
              "discountValue": 5000,
              "minOrderPaise": 19900,
              "maxDiscountPaise": 5000,
              "stackableWithCoins": false,
              "active": true
            }
            """.trimIndent()
        )
        val coupon = ApiJsonMapper.parseCoupon(json)
        assertEquals("SAVE50", coupon.code)
        assertEquals(50L, coupon.discountValue)
        assertEquals(199L, coupon.minOrder)
        assertFalse(coupon.stackableWithCoins)
        assertEquals(50, coupon.computeDiscount(300, "FOOD"))
    }

    @Test
    fun `parseServicePackage and backfillProvidersFromPackages map providerIds`() {
        val pkgJson = JSONObject(
            """
            {
              "id": "pkg_ac_1",
              "title": "AC Foam Jet Service",
              "serviceType": "AC_REPAIR",
              "pricePaise": 49900,
              "visitingFeePaise": 9900,
              "durationMinutes": 60,
              "providerIds": ["pro_1", "pro_2"]
            }
            """.trimIndent()
        )
        val pkg = ApiJsonMapper.parseServicePackage(pkgJson)
        assertEquals(499, pkg.price)
        assertEquals(99, pkg.visitingFee)
        assertEquals(listOf("pro_1", "pro_2"), pkg.providerIds)

        val provider = ApiJsonMapper.parseProvider(
            JSONObject("""{ "id": "pro_1", "fullName": "Amit Tech", "serviceType": "AC_REPAIR" }""")
        )
        val merged = ApiJsonMapper.backfillProvidersFromPackages(listOf(provider), listOf(pkg))
        assertEquals(1, merged.size)
        assertTrue(merged.first().packageIds.contains("pkg_ac_1"))
        assertEquals(499L, merged.first().priceStart)
    }

    @Test
    fun `parseOrderInvoice, parseSupportTicket, parseConsentRecord, and parseRefundRecord succeed`() {
        val invoice = ApiJsonMapper.parseOrderInvoice(
            JSONObject(
                """
                {
                  "invoiceNo": "INV-2026-01",
                  "storeName": "Biryani House",
                  "subtotalPaise": 28900,
                  "packingFeePaise": 1000,
                  "deliveryFeePaise": 2500,
                  "platformFeePaise": 500,
                  "taxPaise": 1450,
                  "tipPaise": 2000,
                  "totalPaise": 36350,
                  "paymentStatus": "paid"
                }
                """.trimIndent()
            ),
            orderIdFallback = "ord_99"
        )
        assertEquals("INV-2026-01", invoice.invoiceNo)
        assertEquals(10L, invoice.packingFee)
        assertEquals(14L, invoice.taxAmount)
        assertEquals(20L, invoice.tipAmount)
        assertEquals(363L, invoice.total)

        val ticket = ApiJsonMapper.parseSupportTicket(
            JSONObject(
                """
                {
                  "id": "tk_1",
                  "ticketNo": "SUP-101",
                  "category": "order_issue",
                  "subject": "Missing item",
                  "description": "Raita was missing from delivery",
                  "status": "open",
                  "messages": [
                    { "id": "m1", "senderRole": "customer", "message": "Please help" }
                  ]
                }
                """.trimIndent()
            )
        )
        assertEquals("SUP-101", ticket.ticketNo)
        assertEquals(1, ticket.messages.size)
        assertEquals("Please help", ticket.messages.first().message)

        val consent = ApiJsonMapper.parseConsentRecord(
            JSONObject("""{ "id": "c1", "purpose": "marketing_offers", "granted": true }""")
        )
        assertEquals("marketing_offers", consent.purpose)
        assertTrue(consent.granted)

        val refund = ApiJsonMapper.parseRefundRecord(
            JSONObject("""{ "id": "rf_1", "entityType": "order", "entityId": "ord_99", "amountPaise": 15000, "status": "processed" }""")
        )
        assertEquals(150L, refund.amount)
        assertEquals("PROCESSED", refund.status)

        val ticketClosedErr = QuickiApiException(409, "TICKET_CLOSED", "Closed")
        assertTrue(ticketClosedErr.toUserFriendlyMessage().isNotBlank())
    }

    @Test
    fun `authSession persistence keeps user signed in across restarts with fallback userId`() = runTest {
        assertFalse(PersistedAuthSession().isAuthenticated)
        assertFalse(PersistedAuthSession(accessToken = "", userId = "u1").isAuthenticated)
        assertTrue(PersistedAuthSession(accessToken = "tok_123", userId = "u1").isAuthenticated)
        assertTrue(PersistedAuthSession(accessToken = "tok_123", userPhone = "9876543210").isAuthenticated)
        assertTrue(PersistedAuthSession(accessToken = "tok_123", mobileSessionActive = true).isAuthenticated)

        val context = RuntimeEnvironment.getApplication()
        val prefs = QuickiPrefsDataStore(context)
        prefs.saveAuthSession(
            accessToken = "jwt_abc",
            refreshToken = "",
            userId = "",
            phone = "+91 98765 43210",
            name = "Aarav"
        )
        val restored = prefs.getAuthSessionSnapshot()
        assertTrue(restored.isAuthenticated)
        assertEquals("jwt_abc", restored.accessToken)
        assertEquals("phone_9876543210", restored.userId)
        assertEquals("9876543210", restored.userPhone)
        assertTrue(restored.mobileSessionActive)
        assertTrue(prefs.onboardingDone.first())

        prefs.clearAuthSession()
        assertFalse(prefs.getAuthSessionSnapshot().isAuthenticated)
    }

    @Test
    fun `isValidGeoCoord accepts valid coordinates and rejects zero or non-finite values`() {
        assertTrue(isValidGeoCoord(12.9716, 77.5946))
        assertTrue(isValidGeoCoord(-33.8688, 151.2093))
        assertFalse(isValidGeoCoord(null, 77.5946))
        assertFalse(isValidGeoCoord(12.9716, null))
        assertFalse(isValidGeoCoord(0.0, 0.0))
        assertFalse(isValidGeoCoord(Double.NaN, 77.5946))
        assertFalse(isValidGeoCoord(12.9716, Double.POSITIVE_INFINITY))
        assertFalse(isValidGeoCoord(89.5, 77.5946))
        assertFalse(isValidGeoCoord(12.9716, -181.0))
    }

    @Test
    fun `parseCategory and category items preserve live API identity, counts, paise, and stores`() {
        val category = ApiJsonMapper.parseCategory(JSONObject(
            """
            {
              "id":"1053b22b-9b2d-4f97-b142-b1ff25bf82b8",
              "vertical":"food",
              "name":"South Indian",
              "slug":"south-indian",
              "image_url":"https://example.com/south-indian.jpg",
              "sort_order":1,
              "is_active":true,
              "item_count":3,
              "store_count":1
            }
            """.trimIndent()
        ))
        assertEquals("1053b22b-9b2d-4f97-b142-b1ff25bf82b8", category.id)
        assertEquals("South Indian", category.name)
        assertEquals(3, category.itemCount)
        assertEquals(1, category.storeCount)

        val browse = ApiJsonMapper.parseCategoryItemsResponse(JSONObject(
            """
            {
              "category":{"id":"1053b22b-9b2d-4f97-b142-b1ff25bf82b8","name":"South Indian","slug":"south-indian","vertical":"food"},
              "stores":[{"id":"st_1","name":"Tiffin Corner","vertical":"food","is_effectively_open":true}],
              "items":[{"id":"it_1","store_id":"st_1","category_id":"1053b22b-9b2d-4f97-b142-b1ff25bf82b8","category_name":"South Indian","name":"Masala Dosa","vertical":"food","price_paise":7500,"mrp_paise":9900,"is_available":true,"stock_qty":99,"addons":[{"id":"add_1","name":"Extra Chutney","price_paise":1500}]}]
            }
            """.trimIndent()
        ), "south-indian")
        assertEquals("1053b22b-9b2d-4f97-b142-b1ff25bf82b8", browse.category.id)
        assertEquals(1, browse.stores.size)
        assertEquals(1, browse.items.size)
        assertEquals(75L, browse.items.first().price)
        assertEquals(99L, browse.items.first().stock)
        assertEquals("add_1", browse.items.first().addOns.first().id)
        assertEquals(15L, browse.items.first().addOns.first().price)
    }
}
