package com.example

import com.example.core.PendingPaymentPref
import com.example.core.QuickiPrefsDataStore
import com.example.core.RazorpayCoordinator
import com.example.data.model.Address
import com.example.data.model.CartItem
import com.example.data.model.CartState
import com.example.data.model.OnlinePaymentCategory
import com.example.data.model.Order
import com.example.data.model.PaymentMethod
import com.example.data.model.Store
import com.example.data.model.Vertical
import com.example.data.model.resolveOrderMapCoordinates
import com.example.data.remote.ApiJsonMapper
import com.example.data.remote.QuickiApiException
import com.example.data.remote.QuoteResult
import com.example.data.remote.ServiceabilityResultDto
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickiPhaseWiringTest {

    @Test
    fun `QuickiApiException translates all documented backend error codes`() {
        val cases = listOf(
            "STORE_CLOSED" to "closed",
            "ITEM_NOT_SERVED_NOW" to "serving window",
            "ADDON_SELECTION_INVALID" to "add-ons",
            "NOT_SERVICEABLE" to "radius",
            "INSUFFICIENT_STOCK" to "out of stock",
            "INSUFFICIENT_BALANCE" to "Wallet balance",
            "SLOT_TAKEN" to "slot",
            "OTP_LOCKED" to "OTP",
            "RATE_LIMITED" to "moment",
            "UNAUTHENTICATED" to "expired",
            "GATEWAY_NOT_CONFIGURED" to "gateway",
            "TICKET_CLOSED" to "closed",
            "REFUND_EXCEEDS_CAPTURED" to "refundable",
            "INVALID_SIGNATURE" to "signature",
            "CONFLICT" to "conflicts",
            "NETWORK_RETRY" to "refreshing session"
        )
        cases.forEach { (code, expectedSubstring) ->
            val msg = QuickiApiException(422, code, "").toUserFriendlyMessage()
            assertTrue(
                "Expected '$code' message ('$msg') to mention '$expectedSubstring'",
                msg.contains(expectedSubstring, ignoreCase = true)
            )
        }
    }

    @Test
    fun `DataStore persists pending Razorpay payment and clears it on auth clear`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val prefs = QuickiPrefsDataStore(context)
        prefs.clearAuthSession()

        assertNull(prefs.getPendingPaymentSnapshot())

        val pending = PendingPaymentPref(
            purpose = "order",
            referenceId = "ord_123",
            paymentId = "pay_456",
            razorpayOrderId = "order_rzp_789",
            amountPaise = 24900L,
            createdAtMs = 1_700_000_000_000L
        )
        prefs.savePendingPayment(pending)
        val restored = prefs.getPendingPaymentSnapshot()
        assertNotNull(restored)
        assertEquals("order", restored?.purpose)
        assertEquals("ord_123", restored?.referenceId)
        assertEquals("pay_456", restored?.paymentId)
        assertEquals("order_rzp_789", restored?.razorpayOrderId)
        assertEquals(24900L, restored?.amountPaise)

        prefs.saveRegisteredDeviceId("dev_abc_123")
        assertEquals("dev_abc_123", prefs.getRegisteredDeviceIdSnapshot())

        prefs.clearAuthSession()
        assertNull(prefs.getPendingPaymentSnapshot())
        assertEquals("", prefs.getRegisteredDeviceIdSnapshot())
    }

    @Test
    fun `DataStore persists and reloads cart items with variant and addonIds`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val prefs = QuickiPrefsDataStore(context)
        val cart = CartState(
            storeId = "st_1",
            storeName = "Spice Hub",
            vertical = Vertical.FOOD,
            items = listOf(
                CartItem(
                    key = "st_1:item_1:var_2:add_9",
                    itemId = "item_1",
                    name = "Hyderabadi Biryani",
                    unitPrice = 249,
                    addOnTotal = 40,
                    selectedAddOns = listOf("Extra Raita"),
                    quantity = 2,
                    maxStock = 10,
                    veg = false,
                    unitLabel = "1 plate",
                    variantId = "var_2",
                    addonIds = listOf("add_9")
                )
            )
        )
        prefs.saveCartState("usr_phase_test", cart)
        val reloaded = prefs.loadCartState("usr_phase_test")
        assertEquals("st_1", reloaded.storeId)
        assertEquals(1, reloaded.items.size)
        assertEquals("var_2", reloaded.items.first().variantId)
        assertEquals(listOf("add_9"), reloaded.items.first().addonIds)
        assertEquals(2, reloaded.items.first().quantity)
    }

    @Test
    fun `DataStore persists auth session across restart and updates tokens on refresh`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val prefs = QuickiPrefsDataStore(context)
        prefs.clearAuthSession()

        prefs.saveAuthSession(
            accessToken = "access_v1",
            refreshToken = "refresh_v1",
            userId = "usr_99",
            phone = "+91 98765 43210",
            name = "Aarav Sharma",
            email = "aarav@example.com"
        )
        val initial = prefs.getAuthSessionSnapshot()
        assertTrue(initial.isAuthenticated)
        assertEquals("access_v1", initial.accessToken)
        assertEquals("refresh_v1", initial.refreshToken)
        assertEquals("usr_99", initial.userId)
        assertEquals("9876543210", initial.userPhone)

        prefs.updateTokens(accessToken = "access_v2", refreshToken = "refresh_v2")
        val refreshed = prefs.getAuthSessionSnapshot()
        assertTrue(refreshed.isAuthenticated)
        assertEquals("access_v2", refreshed.accessToken)
        assertEquals("refresh_v2", refreshed.refreshToken)
        assertEquals("usr_99", refreshed.userId)

        prefs.clearAuthSession()
        val afterLogout = prefs.getAuthSessionSnapshot()
        assertTrue(!afterLogout.isAuthenticated)
        assertEquals("", afterLogout.accessToken)
        assertEquals("", afterLogout.refreshToken)
    }

    @Test
    fun `Phase 2 parses closed store, item stock variants, and coupon discount rules`() {
        val closedStoreJson = JSONObject()
            .put("id", "st_closed_1")
            .put("name", "Night Owl Kitchen")
            .put("vertical", "FOOD")
            .put("is_open", false)
            .put("eta_minutes", 30)
            .put("cost_for_two_paise", 40000)
        val store = ApiJsonMapper.parseStore(closedStoreJson)
        assertEquals("st_closed_1", store.id)
        assertFalse(store.open)
        assertEquals(400L, store.costForTwo)

        val itemJson = JSONObject()
            .put("id", "item_out_1")
            .put("store_id", "st_closed_1")
            .put("name", "Paneer Tikka Roll")
            .put("price_paise", 18000)
            .put("track_inventory", true)
            .put("stock_qty", 0)
            .put("is_veg", true)
            .put(
                "variants",
                JSONArray().put(
                    JSONObject()
                        .put("id", "v_half")
                        .put("name", "Regular")
                        .put("price_paise", 18000)
                        .put("mrp_paise", 22000)
                        .put("stock_qty", 0)
                )
            )
        val item = ApiJsonMapper.parseStoreItem(itemJson, "st_closed_1")
        assertEquals(0L, item.stock)
        assertEquals(1, item.variants.size)
        assertEquals(0L, item.variants.first().stock)

        val unavailableItem = ApiJsonMapper.parseStoreItem(
            JSONObject()
                .put("id", "item_unavail_1")
                .put("store_id", "st_closed_1")
                .put("name", "Sold Out Dish")
                .put("price_paise", 12000)
                .put("is_available", false),
            "st_closed_1"
        )
        assertEquals(0L, unavailableItem.stock)

        val couponJson = JSONObject()
            .put("id", "cpn_1")
            .put("code", "SAVE50")
            .put("title", "Flat ₹50 Off")
            .put("discount_type", "FLAT")
            .put("discount_value_paise", 5000)
            .put("min_order_paise", 20000)
            .put("vertical", "FOOD")
            .put("is_active", true)
        val coupon = ApiJsonMapper.parseCoupon(couponJson)
        assertEquals("SAVE50", coupon.code)
        assertEquals(0, coupon.computeDiscount(150, "FOOD"))
        assertEquals(50, coupon.computeDiscount(250, "FOOD"))
        assertEquals(0, coupon.computeDiscount(250, "GROCERY"))

        val unserviceable = ServiceabilityResultDto(
            serviceable = false,
            foodServiceable = false,
            groceryServiceable = false,
            servicesServiceable = false,
            zoneName = null,
            reason = "Outside 2 km delivery radius"
        )
        assertFalse(unserviceable.serviceable)
        assertEquals("Outside 2 km delivery radius", unserviceable.reason)
    }

    @Test
    fun `Phase 3 parses server order confirmation and validates quote paise totals`() {
        val quote = QuoteResult(
            quoteId = "qt_abc_123",
            subtotalRupees = 300L,
            deliveryFeeRupees = 25L,
            platformFeeRupees = 5L,
            discountRupees = 50L,
            coinDiscountRupees = 10L,
            totalRupees = 315L,
            totalPaise = 31500L,
            packingFeeRupees = 10L,
            taxRupees = 15L,
            tipRupees = 20L,
            coinEarnEstimate = 15L,
            couponCode = "SAVE50"
        )
        assertEquals("qt_abc_123", quote.quoteId)
        assertEquals(31500L, quote.totalPaise)
        assertEquals(20L, quote.tipRupees)
        assertEquals(
            quote.subtotalRupees + quote.deliveryFeeRupees + quote.platformFeeRupees +
                quote.packingFeeRupees + quote.taxRupees + quote.tipRupees -
                quote.discountRupees - quote.coinDiscountRupees,
            quote.totalRupees
        )

        val orderJson = JSONObject()
            .put("id", "ord_live_900")
            .put("store_id", "st_groc_1")
            .put("store_name", "Fresh Mart")
            .put("vertical", "GROCERY")
            .put("status", "PLACED")
            .put("payment_method", "RAZORPAY")
            .put("payment_status", "PAID")
            .put("total_paise", 31500)
            .put("subtotal_paise", 30000)
            .put("tip_paise", 2000)
            .put("delivery_otp", "4829")
            .put("eta_minutes", 18)
            .put(
                "items",
                JSONArray().put(
                    JSONObject()
                        .put("order_item_id", "oi_1")
                        .put("item_id", "itm_milk")
                        .put("name", "Toned Milk 1L")
                        .put("quantity", 2)
                        .put("unit_price_paise", 6000)
                )
            )
        val order = ApiJsonMapper.parseOrder(orderJson)
        assertEquals("ord_live_900", order.id)
        assertEquals("GROCERY", order.vertical)
        assertEquals("RAZORPAY", order.paymentMethod)
        assertEquals("PAID", order.paymentStatus)
        assertEquals("4829", order.deliveryOtp)
        assertEquals(18L, order.etaMinutes)
        assertEquals(315L, order.total)
        assertEquals(20L, order.tipAmount)
        assertEquals(1, order.items.size)
        assertEquals("oi_1", order.items.first().orderItemId)
    }

    @Test
    fun `Phase 4 parses grocery substitution request inside order detail`() {
        val orderJson = JSONObject()
            .put("id", "ord_sub_1")
            .put("store_id", "st_groc_2")
            .put("store_name", "Daily Needs")
            .put("vertical", "GROCERY")
            .put("status", "PREPARING")
            .put("total_paise", 15000)
            .put(
                "items",
                JSONArray().put(
                    JSONObject()
                        .put("order_item_id", "oi_99")
                        .put("item_id", "itm_apple")
                        .put("name", "Shimla Apples 1kg")
                        .put("quantity", 1)
                        .put("unit_price_paise", 15000)
                        .put(
                            "substitution",
                            JSONObject()
                                .put("id", "sub_1")
                                .put("order_item_id", "oi_99")
                                .put("suggested_item_name", "Fuji Apples 1kg")
                                .put("suggested_price_paise", 16500)
                                .put("status", "PENDING")
                        )
                )
            )
        val parsed = ApiJsonMapper.parseOrder(orderJson)
        assertEquals(1, parsed.substitutions.size)
        val sub = parsed.substitutions.first()
        assertEquals("oi_99", sub.orderItemId)
        assertEquals("Fuji Apples 1kg", sub.suggestedName)
        assertEquals(165L, sub.suggestedPrice)
        assertEquals("PENDING", sub.status)
    }

    @Test
    fun `Phase 5 parses home service booking with extra parts request`() {
        val bookingJson = JSONObject()
            .put("id", "bkg_101")
            .put("provider_id", "prv_elec_1")
            .put("provider_name", "Ravi Electrician")
            .put("service_type", "ELECTRICIAN")
            .put("status", "IN_PROGRESS")
            .put("date_key", "2026-12-27")
            .put("slot_label", "10:00 AM - 12:00 PM")
            .put("price_paise", 49900)
            .put("payment_method", "WALLET")
            .put("payment_status", "PAID")
            .put(
                "extras",
                JSONArray().put(
                    JSONObject()
                        .put("id", "ext_1")
                        .put("title", "MCB Switch Replacement")
                        .put("amount_paise", 25000)
                        .put("status", "PENDING")
                )
            )
        val booking = ApiJsonMapper.parseBooking(bookingJson)
        assertEquals("bkg_101", booking.id)
        assertEquals("Ravi Electrician", booking.providerName)
        assertEquals(499L, booking.estimatedPrice)
        assertEquals("WALLET", booking.paymentMethod)
        assertEquals(1, booking.extras.size)
        assertEquals("MCB Switch Replacement", booking.extras.first().title)
        assertEquals(250L, booking.extras.first().amount)
        assertEquals("PENDING", booking.extras.first().status)
    }

    @Test
    fun `Phase 6 parses refund, ticket message, consent, and privacy erasure request`() {
        val refund = ApiJsonMapper.parseRefundRecord(
            JSONObject()
                .put("id", "ref_1")
                .put("entity_type", "order")
                .put("entity_id", "ord_1")
                .put("amount_paise", 12500)
                .put("status", "processed")
                .put("reason", "Item missing")
        )
        assertEquals("ref_1", refund.id)
        assertEquals(125L, refund.amount)
        assertEquals("PROCESSED", refund.status)

        val msg = ApiJsonMapper.parseTicketMessage(
            JSONObject()
                .put("id", "msg_1")
                .put("ticket_id", "tkt_1")
                .put("sender_role", "support")
                .put("message", "Refund has been initiated.")
        )
        assertEquals("msg_1", msg.id)
        assertEquals("Refund has been initiated.", msg.message)

        val consent = ApiJsonMapper.parseConsentRecord(
            JSONObject()
                .put("purpose", "marketing_whatsapp")
                .put("granted", false)
                .put("version", "v2")
        )
        assertEquals("marketing_whatsapp", consent.purpose)
        assertFalse(consent.granted)

        val privacyReq = ApiJsonMapper.parsePrivacyRequest(
            JSONObject()
                .put("id", "pr_1")
                .put("request_type", "erasure")
                .put("status", "pending")
        )
        assertEquals("pr_1", privacyReq.id)
        assertEquals("ERASURE", privacyReq.requestType.uppercase())
        assertEquals("PENDING", privacyReq.status.uppercase())
    }

    @Test
    fun `parseOrder never fabricates fake 0000 OTP or 25 min ETA when fields are absent`() {
        val bareOrder = ApiJsonMapper.parseOrder(
            JSONObject()
                .put("id", "ord_bare_1")
                .put("status", "placed")
                .put("total_paise", 25000)
        )
        assertEquals("", bareOrder.deliveryOtp)
        assertEquals(0L, bareOrder.etaMinutes)
        assertNull(bareOrder.riderName)
        assertNull(bareOrder.riderLat)
        assertNull(bareOrder.pickupLat)
        assertNull(bareOrder.dropLat)

        val sentinelOtpOrder = ApiJsonMapper.parseOrder(
            JSONObject()
                .put("id", "ord_sentinel_1")
                .put("delivery_otp", "0000")
                .put("eta_minutes", 0)
        )
        assertEquals("", sentinelOtpOrder.deliveryOtp)
        assertEquals(0L, sentinelOtpOrder.etaMinutes)
    }

    @Test
    fun `parseOrder extracts real owner OTP, orderNo, ETA, partner, and location objects`() {
        val rich = ApiJsonMapper.parseOrder(
            JSONObject()
                .put("id", "ord_real_42")
                .put("order_no", "QK-2026-42")
                .put("store", JSONObject().put("store_name", "Fresh Basket"))
                .put("vertical", "grocery")
                .put("delivery_otp_owner_only", "4829")
                .put("estimated_delivery_minutes", 18)
                .put("delivery_partner", JSONObject().put("full_name", "Suresh K").put("phone", "+919876543210"))
                .put("store_location", JSONObject().put("lat", 12.9716).put("lng", 77.5946))
                .put("delivery_location", JSONObject().put("lat", 12.9810).put("lng", 77.6050))
                .put("live_rider_location", JSONObject().put("lat", 12.9755).put("lng", 77.5990))
        )
        assertEquals("QK-2026-42", rich.orderNo)
        assertEquals("Fresh Basket", rich.storeName)
        assertEquals("4829", rich.deliveryOtp)
        assertEquals(18L, rich.etaMinutes)
        assertEquals("Suresh K", rich.riderName)
        assertEquals("+919876543210", rich.riderPhone)
        assertEquals(12.9716, rich.pickupLat!!, 0.0001)
        assertEquals(12.9810, rich.dropLat!!, 0.0001)
        assertEquals(12.9755, rich.riderLat!!, 0.0001)
    }

    @Test
    fun `Pay Online labels hide Razorpay branding and configure UPI vs Cards checkout options`() {
        assertEquals("Pay Online", PaymentMethod.RAZORPAY.label)
        assertFalse(PaymentMethod.RAZORPAY.label.contains("Razorpay", ignoreCase = true))
        assertFalse(PaymentMethod.RAZORPAY.subtitle.contains("Razorpay", ignoreCase = true))

        assertEquals("upi", OnlinePaymentCategory.UPI.rzpMethod)
        assertEquals("card", OnlinePaymentCategory.CARD.rzpMethod)

        val upiOptions = RazorpayCoordinator.buildCheckoutOptionsJson(
            amountRupees = 349,
            customerName = "Aarav",
            customerEmail = "aarav@example.com",
            customerPhone = "9876543210",
            description = "Quiki Order",
            preferredMethod = OnlinePaymentCategory.UPI.rzpMethod
        )
        assertEquals("Quiki", upiOptions.getString("name"))
        assertEquals("upi", upiOptions.getJSONObject("prefill").getString("method"))
        val upiDisplay = upiOptions.getJSONObject("config").getJSONObject("display")
        assertEquals(
            "upi",
            upiDisplay.getJSONObject("blocks").getJSONObject("preferred")
                .getJSONArray("instruments").getJSONObject(0).getString("method")
        )

        val cardOptions = RazorpayCoordinator.buildCheckoutOptionsJson(
            amountRupees = 499,
            customerName = "Aarav",
            customerEmail = "aarav@example.com",
            customerPhone = "9876543210",
            description = "Quiki Order",
            preferredMethod = OnlinePaymentCategory.CARD.rzpMethod
        )
        assertEquals("card", cardOptions.getJSONObject("prefill").getString("method"))
        val cardDisplay = cardOptions.getJSONObject("config").getJSONObject("display")
        assertEquals(
            "card",
            cardDisplay.getJSONObject("blocks").getJSONObject("preferred")
                .getJSONArray("instruments").getJSONObject(0).getString("method")
        )
    }

    @Test
    fun `resolveOrderMapCoordinates fills missing order pickup and drop coords from Store and Address records`() {
        val bareOrder = Order(
            id = "ord_track_99",
            storeId = "store_7",
            storeName = "Spice Route",
            addressText = "42 MG Road, Near Metro, Bengaluru - 560001"
        )
        val stores = listOf(
            Store(id = "store_7", name = "Spice Route", lat = 12.9716, lng = 77.5946)
        )
        val addresses = listOf(
            Address(
                id = "addr_1",
                label = "Home",
                fullAddress = "42 MG Road",
                city = "Bengaluru",
                pincode = "560001",
                lat = 12.9789,
                lng = 77.6042
            )
        )

        val resolved = resolveOrderMapCoordinates(bareOrder, stores, addresses)
        assertEquals(12.9716, resolved.pickupLat!!, 0.0001)
        assertEquals(77.5946, resolved.pickupLng!!, 0.0001)
        assertEquals(12.9789, resolved.dropLat!!, 0.0001)
        assertEquals(77.6042, resolved.dropLng!!, 0.0001)
        assertNull(resolved.riderLat)
    }
}

