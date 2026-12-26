package com.example.data.repository

import com.example.core.OperationType
import com.example.core.buildReferralCode
import com.example.core.generateOtp4
import com.example.core.handleFirestoreError
import com.example.core.safeEnum
import com.example.core.todayDateKey
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.CategoryBrowseResult
import com.example.data.model.CoinTransaction
import com.example.data.model.ConsentRecord
import com.example.data.model.Coupon
import com.example.data.model.DEFAULT_SERVICE_SLOTS
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.OrderContactsDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PrivacyRequestDto
import com.example.data.model.ReferralsSummaryDto
import com.example.data.model.RefundRecord
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.SlotLock
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.SupportTicket
import com.example.data.model.TicketMessage
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WarrantyClaimDto
import com.example.data.remote.QuickiApiException
import com.example.data.remote.QuoteResult
import com.example.data.model.ServicePackage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QuickiRepository(
    private val firestoreDb: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull(),
    private val localStore: LocalQuickiStore? = null,
    private val apiStore: ApiQuickiStore? = null
) {
    val isApiMode: Boolean get() = apiStore != null

    private val db: FirebaseFirestore
        get() = requireNotNull(firestoreDb) { "Cloud Firestore unavailable in this session." }
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        localStore?.uid ?: auth?.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to continue.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String? = null): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && (uid == null || auth?.currentUser?.uid == uid)) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-time Streams ---

    fun observeConfig(): Flow<AppConfig> =
        apiStore?.observeConfig() ?: localStore?.observeConfig() ?: db.collection("config").document("app")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfig::class.java, estimate) ?: AppConfig()
            }
            .logFirestoreErrors(OperationType.GET, "config/app")

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        apiStore?.observeUserProfile() ?: localStore?.observeUserProfile() ?: db.collection("users").document(uid)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeAddresses(uid: String): Flow<List<Address>> =
        apiStore?.observeAddresses() ?: localStore?.observeAddresses() ?: db.collection("users").document(uid).collection("addresses")
            .snapshots()
            .map { snap -> snap.toObjects(Address::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/addresses", uid)

    fun observeStores(): Flow<List<Store>> =
        apiStore?.observeStores() ?: localStore?.observeStores() ?: db.collection("stores")
            .whereEqualTo("open", true)
            .snapshots()
            .map { snap -> snap.toObjects(Store::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "stores")

    fun observeStoreItems(storeId: String): Flow<List<StoreItem>> =
        apiStore?.observeStoreItems(storeId) ?: localStore?.observeStoreItems(storeId) ?: db.collection("stores").document(storeId).collection("items")
            .whereEqualTo("storeId", storeId)
            .snapshots()
            .map { snap -> snap.toObjects(StoreItem::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "stores/$storeId/items")

    fun observeLocalAllItems(): Flow<List<StoreItem>>? =
        apiStore?.observeAllStoreItems() ?: localStore?.observeAllStoreItems()

    fun observePackages(): Flow<List<ServicePackage>>? = apiStore?.packages

    fun observeProviders(): Flow<List<ServiceProvider>> =
        apiStore?.observeProviders() ?: localStore?.observeProviders() ?: db.collection("providers")
            .whereEqualTo("verified", true)
            .snapshots()
            .map { snap -> snap.toObjects(ServiceProvider::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "providers")

    fun observeBanners(): Flow<List<Banner>> =
        apiStore?.observeBanners() ?: localStore?.observeBanners() ?: db.collection("banners")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, estimate).sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "banners")

    fun observeCategories(): Flow<List<CategoryItem>> =
        apiStore?.observeCategories() ?: flowOf(emptyList())

    fun observeCoupons(): Flow<List<Coupon>> =
        apiStore?.observeCoupons() ?: localStore?.observeCoupons() ?: db.collection("coupons")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap -> snap.toObjects(Coupon::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "coupons")

    fun observeReferralsSummary(): Flow<ReferralsSummaryDto?> =
        apiStore?.observeReferralsSummary() ?: flowOf(null)

    fun observeTickets(): Flow<List<SupportTicket>> =
        apiStore?.observeTickets() ?: flowOf(emptyList())

    fun observeRefunds(): Flow<List<RefundRecord>> =
        apiStore?.observeRefunds() ?: flowOf(emptyList())

    fun observeConsents(): Flow<List<ConsentRecord>> =
        apiStore?.observeConsents() ?: flowOf(emptyList())

    fun observePrivacyRequests(): Flow<List<PrivacyRequestDto>> =
        apiStore?.observePrivacyRequests() ?: flowOf(emptyList())

    fun observeOrders(uid: String): Flow<List<Order>> =
        apiStore?.observeOrders() ?: localStore?.observeOrders() ?: db.collection("orders")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: it.statusChangedAtMs }
            }
            .logFirestoreErrors(OperationType.LIST, "orders", uid)

    fun observeOrder(orderId: String): Flow<Order?> =
        apiStore?.observeOrder(orderId) ?: localStore?.observeOrder(orderId) ?: db.collection("orders").document(orderId)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(Order::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "orders/$orderId")

    fun observeBookings(uid: String): Flow<List<Booking>> =
        apiStore?.observeBookings() ?: localStore?.observeBookings() ?: db.collection("bookings")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: it.statusChangedAtMs }
            }
            .logFirestoreErrors(OperationType.LIST, "bookings", uid)

    fun observeBooking(bookingId: String): Flow<Booking?> =
        apiStore?.observeBooking(bookingId) ?: localStore?.observeBooking(bookingId) ?: db.collection("bookings").document(bookingId)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(Booking::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "bookings/$bookingId")

    fun observeReviewsForTarget(targetId: String): Flow<List<Review>> =
        apiStore?.observeReviewsForTarget(targetId) ?: localStore?.observeReviewsForTarget(targetId) ?: db.collection("reviews")
            .whereEqualTo("published", true)
            .whereEqualTo("targetId", targetId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Review::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reviews")

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        apiStore?.observeNotifications() ?: localStore?.observeNotifications() ?: db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications", uid)

    fun observeCoinTransactions(uid: String): Flow<List<CoinTransaction>> =
        apiStore?.observeCoinTransactions() ?: localStore?.observeCoinTransactions() ?: db.collection("coinTransactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CoinTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "coinTransactions", uid)

    fun observeApiErrors(): Flow<String> = apiStore?.errors ?: emptyFlow()

    suspend fun bootstrapApi(): Result<Unit> = apiStore?.bootstrap() ?: Result.success(Unit)

    suspend fun refreshApiDiscovery(): Result<Unit> = apiStore?.refreshDiscovery() ?: Result.success(Unit)

    suspend fun loadApiCategoryBrowse(categoryIdOrSlug: String): Result<CategoryBrowseResult> =
        apiStore?.loadCategoryBrowse(categoryIdOrSlug)
            ?: Result.failure(IllegalStateException("Category browsing requires API mode."))

    suspend fun loadApiStoreMenu(storeId: String): Result<List<StoreItem>> =
        apiStore?.loadStoreMenu(storeId) ?: Result.success(emptyList())

    suspend fun loadApiReviews(targetId: String, targetType: String = "store"): Result<List<Review>> =
        apiStore?.loadReviewsForTarget(targetId, targetType) ?: Result.success(emptyList())

    suspend fun searchApi(query: String): Result<Unit> = apiStore?.searchLive(query) ?: Result.success(Unit)

    suspend fun validateCouponCode(
        code: String,
        subtotalRupees: Int,
        storeId: String?,
        vertical: com.example.data.model.Vertical
    ): Result<Coupon> = apiStore?.validateCouponCode(code, subtotalRupees, storeId, vertical)
        ?: Result.failure(IllegalStateException("Promo code validation requires live server connection."))

    suspend fun updateActiveLocation(lat: Double?, lng: Double?, label: String, addressId: String? = null): Result<Unit> =
        apiStore?.updateActiveLocation(lat, lng, label, addressId) ?: Result.success(Unit)

    suspend fun createOrderQuote(
        cart: CartState,
        addressText: String,
        tipRupees: Int = 0
    ): Result<QuoteResult> =
        apiStore?.createOrderQuote(cart, addressText, tipRupees)
            ?: Result.failure(IllegalStateException("Live quote requires server connection."))

    suspend fun prepareOrderRazorpay(
        cart: CartState,
        addressText: String,
        tipRupees: Int = 0
    ): Result<PendingOnlinePayment> =
        apiStore?.prepareOrderRazorpay(cart, addressText, tipRupees)
            ?: Result.failure(IllegalStateException("Online order intent unavailable offline."))

    suspend fun prepareBookingRazorpay(
        provider: ServiceProvider,
        dateKey: String,
        slot: String,
        addressText: String,
        notes: String,
        packageId: String? = null
    ): Result<PendingOnlinePayment> =
        apiStore?.prepareBookingRazorpay(provider, dateKey, slot, addressText, notes, packageId)
            ?: Result.failure(IllegalStateException("Online booking intent unavailable offline."))

    suspend fun prepareWalletTopupRazorpay(amountRupees: Long): Result<PendingOnlinePayment> =
        apiStore?.prepareWalletTopupRazorpay(amountRupees)
            ?: Result.failure(IllegalStateException("Online top-up unavailable offline."))

    suspend fun verifyRazorpayPayment(
        pending: PendingOnlinePayment,
        razorpayPaymentId: String,
        razorpayOrderId: String?,
        razorpaySignature: String?
    ): Result<Unit> =
        apiStore?.verifyRazorpayPayment(pending, razorpayPaymentId, razorpayOrderId, razorpaySignature)
            ?: Result.success(Unit)

    fun startOrderTracking(orderId: String) {
        apiStore?.startOrderTracking(orderId)
    }

    fun stopOrderTracking() {
        apiStore?.stopOrderTracking()
    }

    fun startBookingTracking(bookingId: String) {
        apiStore?.startBookingTracking(bookingId)
    }

    fun stopBookingTracking() {
        apiStore?.stopBookingTracking()
    }

    suspend fun seedIfCatalogEmpty(): Result<Unit> {
        return apiStore?.refreshDiscovery() ?: Result.success(Unit)
    }

    // --- User Profile, Addresses, Coins & Referrals ---

    suspend fun ensureUserProfileExists(
        name: String,
        email: String,
        photoUrl: String?,
        phone: String = ""
    ): Result<Unit> {
        if (apiStore != null) return Result.success(Unit)
        return localStore?.ensureUserProfileExists(name, phone) ?: runFirestoreWrite(OperationType.CREATE, "users/${auth?.currentUser?.uid}") {
        val uid = requireUid()
        val cleanPhone = phone.filter { it.isDigit() }.take(10)
        val cleanName = name.ifBlank { "Quiki User" }.take(80)
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        val myCode = snap.getString("referralCode")?.takeIf { it.isNotBlank() } ?: buildReferralCode(uid)

        if (!snap.exists()) {
            val batch = db.batch()
            val payload = hashMapOf<String, Any>(
                "uid" to uid,
                "name" to cleanName,
                "email" to email.take(160),
                "phone" to cleanPhone,
                "profileComplete" to false,
                "favoriteStoreIds" to emptyList<String>(),
                "favoriteItemKeys" to emptyList<String>(),
                "coinsBalance" to 0L,
                "walletBalance" to 0L,
                "referralCode" to myCode,
                "referralCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) payload["photoUrl"] = photoUrl.take(600)
            batch.set(docRef, payload)

            val refDoc = db.collection("referrals").document(myCode)
            if (!refDoc.get().await().exists()) {
                batch.set(
                    refDoc,
                    mapOf(
                        "code" to myCode,
                        "ownerUid" to uid,
                        "ownerName" to cleanName,
                        "uses" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
        } else {
            val updates = hashMapOf<String, Any>()
            if (cleanPhone.length == 10 && snap.getString("phone").isNullOrBlank()) {
                updates["phone"] = cleanPhone
            }
            if (snap.getString("referralCode").isNullOrBlank()) {
                updates["referralCode"] = myCode
            }
            if (snap.getLong("coinsBalance") == null) {
                updates["coinsBalance"] = 0L
            }
            if (snap.getLong("walletBalance") == null) {
                updates["walletBalance"] = 0L
            }
            if (snap.getLong("referralCount") == null) {
                updates["referralCount"] = 0L
            }
            if (updates.isNotEmpty()) {
                updates["updatedAt"] = FieldValue.serverTimestamp()
                docRef.update(updates).await()
            }
            val refDoc = db.collection("referrals").document(myCode)
            if (!refDoc.get().await().exists()) {
                refDoc.set(
                    mapOf(
                        "code" to myCode,
                        "ownerUid" to uid,
                        "ownerName" to (snap.getString("name") ?: cleanName).take(80),
                        "uses" to (snap.getLong("referralCount") ?: 0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }
    }

    suspend fun syncReferralRewards(): Result<Long> {
        if (apiStore != null || localStore != null) return Result.success(0L)
        return runFirestoreWrite(OperationType.UPDATE, "referrals/sync") {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) return@runFirestoreWrite 0L
            val code = userSnap.getString("referralCode")?.takeIf { it.isNotBlank() } ?: buildReferralCode(uid)
            val refSnap = db.collection("referrals").document(code).get().await()
            if (!refSnap.exists()) return@runFirestoreWrite 0L
            val totalUses = refSnap.getLong("uses") ?: 0L
            val creditedUses = userSnap.getLong("referralCount") ?: 0L
            val delta = (totalUses - creditedUses).coerceAtLeast(0L)
            if (delta <= 0L) return@runFirestoreWrite 0L

            val bonus = delta * 50L
            val currentCoins = userSnap.getLong("coinsBalance") ?: 0L
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to (currentCoins + bonus),
                    "referralCount" to totalUses,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("coinTransactions").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "Referral Bonus ($delta friend${if (delta > 1) "s" else ""})",
                    "amount" to bonus,
                    "type" to "REFERRAL",
                    "referenceId" to code,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to uid,
                    "title" to "+$bonus Referral Coins Earned!",
                    "body" to "$delta friend${if (delta > 1) "s" else ""} joined Quiki with your code $code.",
                    "type" to "OFFER",
                    "referenceId" to code,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            bonus
        }
    }

    suspend fun claimDailyCheckIn(): Result<Long> =
        apiStore?.claimDailyCheckIn() ?: localStore?.claimDailyCheckIn() ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
            val uid = requireUid()
            val today = todayDateKey()
            val reward = 20L
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("coinTransactions").document()

            db.runTransaction { txn ->
                val snap = txn.get(userRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Please wait for your profile to finish loading.")
                }
                if (snap.getString("lastCheckInDate") == today) {
                    throw IllegalStateException("You already claimed today's check-in reward!")
                }
                val currentCoins = snap.getLong("coinsBalance") ?: 0L
                txn.update(
                    userRef,
                    mapOf(
                        "coinsBalance" to (currentCoins + reward),
                        "lastCheckInDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Daily Check-In Streak",
                        "amount" to reward,
                        "type" to "CHECK_IN",
                        "referenceId" to today,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                reward
            }.await()
        }

    suspend fun applyReferralCode(rawCode: String): Result<Long> =
        apiStore?.applyReferralCode(rawCode) ?: localStore?.applyReferralCode(rawCode) ?: runFirestoreWrite(OperationType.WRITE, "referrals") {
            val uid = requireUid()
            val code = rawCode.trim().uppercase()
            require(code.matches(Regex("^[A-Z0-9_-]{4,20}$"))) { "Enter a valid referral code." }
            val userRef = db.collection("users").document(uid)
            val refDoc = db.collection("referrals").document(code)
            val txRef = db.collection("coinTransactions").document()
            val notifRef = db.collection("notifications").document()
            val reward = 100L

            db.runTransaction { txn ->
                val userSnap = txn.get(userRef)
                val refSnap = txn.get(refDoc)
                if (!userSnap.exists()) {
                    throw IllegalStateException("Profile not ready yet.")
                }
                if (!userSnap.getString("referredBy").isNullOrBlank()) {
                    throw IllegalStateException("Referral bonus already redeemed on your account.")
                }
                if (userSnap.getString("referralCode")?.equals(code, ignoreCase = true) == true) {
                    throw IllegalStateException("You cannot use your own referral code.")
                }
                if (!refSnap.exists()) {
                    throw IllegalArgumentException("Referral code $code not found.")
                }
                if (refSnap.getString("ownerUid") == uid) {
                    throw IllegalStateException("You cannot use your own referral code.")
                }

                val currentCoins = userSnap.getLong("coinsBalance") ?: 0L
                val currentUses = refSnap.getLong("uses") ?: 0L

                txn.update(
                    userRef,
                    mapOf(
                        "coinsBalance" to (currentCoins + reward),
                        "referredBy" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.update(
                    refDoc,
                    mapOf(
                        "uses" to (currentUses + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Referral Welcome Bonus ($code)",
                        "amount" to reward,
                        "type" to "REFERRAL",
                        "referenceId" to code,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "+100 Quiki Coins Credited!",
                        "body" to "Referral code $code applied. Use coins at checkout for instant savings.",
                        "type" to "OFFER",
                        "referenceId" to code,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                reward
            }.await()
        }

    suspend fun completeProfileSetup(
        name: String,
        phone: String,
        addressLabel: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String
    ): Result<Unit> = apiStore?.completeProfileSetup(name, phone, addressLabel, fullAddress, landmark, city, pincode)
        ?: localStore?.completeProfileSetup(name, phone, addressLabel, fullAddress, landmark, city, pincode)
        ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
        val uid = requireUid()
        val cleanName = name.trim().take(80)
        val rawDigits = phone.filter { it.isDigit() }.take(10)
        val cleanPhone = rawDigits
        val cleanAddr = fullAddress.trim().take(300)
        val cleanCity = city.trim().take(80)
        val cleanPin = pincode.trim().take(12)
        require(cleanName.length >= 2) { "Enter your full name." }
        require(cleanPhone.length == 10) { "Enter a valid 10-digit phone number." }
        require(cleanAddr.length >= 4) { "Enter your street or flat address." }
        require(cleanCity.length >= 2) { "Enter your city." }
        require(cleanPin.length >= 4) { "Enter a valid pincode." }

        val userRef = db.collection("users").document(uid)
        val addrRef = userRef.collection("addresses").document()
        val formatted = listOfNotNull(
            cleanAddr,
            landmark.trim().takeIf { it.isNotBlank() },
            "$cleanCity - $cleanPin"
        ).joinToString(", ").take(300)

        val userSnap = userRef.get().await()
        val batch = db.batch()
        val addrData = hashMapOf<String, Any>(
            "label" to (if (addressLabel in listOf("Home", "Work", "Other")) addressLabel else "Home"),
            "fullAddress" to cleanAddr,
            "city" to cleanCity,
            "pincode" to cleanPin,
            "defaultAddress" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (landmark.trim().isNotBlank()) addrData["landmark"] = landmark.trim().take(120)
        batch.set(addrRef, addrData)

        if (!userSnap.exists()) {
            val profileData = hashMapOf<String, Any>(
                "uid" to uid,
                "name" to cleanName,
                "email" to (auth?.currentUser?.email ?: "").take(160),
                "phone" to cleanPhone,
                "profileComplete" to true,
                "defaultAddressId" to addrRef.id,
                "defaultAddressText" to formatted,
                "favoriteStoreIds" to emptyList<String>(),
                "favoriteItemKeys" to emptyList<String>(),
                "coinsBalance" to 0L,
                "referralCode" to buildReferralCode(uid),
                "referralCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            auth?.currentUser?.photoUrl?.toString()?.let { profileData["photoUrl"] = it.take(600) }
            batch.set(userRef, profileData)
        } else {
            batch.update(
                userRef,
                mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "profileComplete" to true,
                    "defaultAddressId" to addrRef.id,
                    "defaultAddressText" to formatted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        val welcomeRef = db.collection("notifications").document()
        batch.set(
            welcomeRef,
            mapOf(
                "userId" to uid,
                "title" to "Welcome to Quiki, $cleanName!".take(100),
                "body" to "Your account is ready. Browse available stores and services in your area.".take(300),
                "type" to "GENERAL",
                "referenceId" to "",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updateProfileBasic(name: String, phone: String): Result<Unit> =
        apiStore?.updateProfileBasic(name, phone) ?: localStore?.updateProfileBasic(name, phone) ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
            val uid = requireUid()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.filter { it.isDigit() }.take(10)
            require(cleanName.length >= 2) { "Name must be at least 2 characters." }
            require(cleanPhone.length == 10) { "Enter a valid 10-digit mobile number." }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "name" to cleanName,
                    "email" to (auth?.currentUser?.email ?: "").take(160),
                    "phone" to cleanPhone,
                    "profileComplete" to true,
                    "favoriteStoreIds" to emptyList<String>(),
                    "favoriteItemKeys" to emptyList<String>(),
                    "coinsBalance" to 0L,
                    "referralCode" to buildReferralCode(uid),
                    "referralCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth?.currentUser?.photoUrl?.toString()?.let { payload["photoUrl"] = it.take(600) }
                userRef.set(payload).await()
            } else {
                userRef.update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun saveAddress(
        addressId: String?,
        label: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String,
        makeDefault: Boolean,
        lat: Double? = null,
        lng: Double? = null,
        state: String = "",
        recipientName: String = "",
        recipientPhone: String = ""
    ): Result<Unit> = apiStore?.saveAddress(
        addressId, label, fullAddress, landmark, city, pincode, makeDefault, lat, lng, state, recipientName, recipientPhone
    )
        ?: localStore?.saveAddress(
            addressId, label, fullAddress, landmark, city, pincode, makeDefault, lat, lng, state, recipientName, recipientPhone
        )
        ?: runFirestoreWrite(OperationType.WRITE, "users/${auth?.currentUser?.uid}/addresses") {
        val uid = requireUid()
        val cleanAddr = fullAddress.trim().take(300)
        val cleanCity = city.trim().take(80)
        val cleanPin = pincode.trim().take(12)
        val validLabel = if (label in listOf("Home", "Work", "Other")) label else "Home"
        require(cleanAddr.length >= 4) { "Enter a complete address." }
        require(cleanCity.length >= 2) { "Enter your city." }
        require(cleanPin.length >= 4) { "Enter a valid pincode." }

        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val addrRef = if (addressId.isNullOrBlank()) {
            userRef.collection("addresses").document()
        } else {
            userRef.collection("addresses").document(addressId)
        }
        val formatted = listOfNotNull(
            cleanAddr,
            landmark.trim().takeIf { it.isNotBlank() },
            "$cleanCity - $cleanPin"
        ).joinToString(", ").take(300)

        val existingAddrs = userRef.collection("addresses").get().await()
        val shouldBeDefault = makeDefault || existingAddrs.isEmpty

        val batch = db.batch()
        if (shouldBeDefault) {
            existingAddrs.documents.forEach { doc ->
                if (doc.id != addrRef.id && doc.getBoolean("defaultAddress") == true) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "defaultAddress" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            if (!userSnap.exists()) {
                val profileData = hashMapOf<String, Any>(
                    "uid" to uid,
                    "name" to (auth?.currentUser?.displayName ?: "Quiki User").ifBlank { "Quiki User" }.take(80),
                    "email" to (auth?.currentUser?.email ?: "").take(160),
                    "phone" to "",
                    "profileComplete" to false,
                    "defaultAddressId" to addrRef.id,
                    "defaultAddressText" to formatted,
                    "favoriteStoreIds" to emptyList<String>(),
                    "favoriteItemKeys" to emptyList<String>(),
                    "coinsBalance" to 0L,
                    "walletBalance" to 0L,
                    "referralCode" to buildReferralCode(uid),
                    "referralCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth?.currentUser?.photoUrl?.toString()?.let { profileData["photoUrl"] = it.take(600) }
                batch.set(userRef, profileData)
            } else {
                batch.update(
                    userRef,
                    mapOf(
                        "defaultAddressId" to addrRef.id,
                        "defaultAddressText" to formatted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        if (addressId.isNullOrBlank()) {
            val payload = hashMapOf<String, Any>(
                "label" to validLabel,
                "fullAddress" to cleanAddr,
                "city" to cleanCity,
                "pincode" to cleanPin,
                "defaultAddress" to shouldBeDefault,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (landmark.trim().isNotBlank()) payload["landmark"] = landmark.trim().take(120)
            if (recipientName.trim().isNotBlank()) payload["recipientName"] = recipientName.trim().take(80)
            if (recipientPhone.filter(Char::isDigit).isNotBlank()) payload["recipientPhone"] = recipientPhone.filter(Char::isDigit).takeLast(10)
            if (lat != null && lng != null) {
                payload["lat"] = lat
                payload["lng"] = lng
            }
            if (state.trim().isNotBlank()) payload["state"] = state.trim().take(80)
            batch.set(addrRef, payload)
        } else {
            val updates = hashMapOf<String, Any>(
                "label" to validLabel,
                "fullAddress" to cleanAddr,
                "city" to cleanCity,
                "pincode" to cleanPin,
                "defaultAddress" to shouldBeDefault,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (landmark.trim().isNotBlank()) {
                updates["landmark"] = landmark.trim().take(120)
            } else {
                updates["landmark"] = FieldValue.delete()
            }
            if (recipientName.trim().isNotBlank()) updates["recipientName"] = recipientName.trim().take(80)
            if (recipientPhone.filter(Char::isDigit).isNotBlank()) updates["recipientPhone"] = recipientPhone.filter(Char::isDigit).takeLast(10)
            if (lat != null && lng != null) {
                updates["lat"] = lat
                updates["lng"] = lng
            }
            if (state.trim().isNotBlank()) updates["state"] = state.trim().take(80)
            batch.update(addrRef, updates)
        }
        batch.commit().await()
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> =
        apiStore?.deleteAddress(addressId) ?: localStore?.deleteAddress(addressId) ?: runFirestoreWrite(OperationType.DELETE, "users/${auth?.currentUser?.uid}/addresses/$addressId") {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val addrRef = userRef.collection("addresses").document(addressId)
            val userSnap = userRef.get().await()
            val wasDefault = userSnap.getString("defaultAddressId") == addressId
            addrRef.delete().await()
            if (wasDefault && userSnap.exists()) {
                val remaining = userRef.collection("addresses").get().await().documents
                val nextDoc = remaining.firstOrNull()
                val batch = db.batch()
                if (nextDoc != null) {
                    val nextAddr = nextDoc.toObject(Address::class.java, estimate)
                    batch.update(
                        nextDoc.reference,
                        mapOf(
                            "defaultAddress" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(
                        userRef,
                        mapOf(
                            "defaultAddressId" to nextDoc.id,
                            "defaultAddressText" to (nextAddr?.formattedLine ?: "").take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        userRef,
                        mapOf(
                            "defaultAddressId" to FieldValue.delete(),
                            "defaultAddressText" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        }

    suspend fun setDefaultAddress(address: Address): Result<Unit> =
        saveAddress(
            addressId = address.id,
            label = address.label,
            fullAddress = address.fullAddress,
            landmark = address.landmark.orEmpty(),
            city = address.city,
            pincode = address.pincode,
            makeDefault = true,
            lat = address.lat,
            lng = address.lng,
            state = address.state,
            recipientName = address.recipientName,
            recipientPhone = address.recipientPhone
        )

    suspend fun toggleFavoriteStore(storeId: String, currentList: List<String>): Result<Unit> =
        apiStore?.toggleFavoriteStore(storeId, currentList) ?: localStore?.toggleFavoriteStore(storeId) ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val updated = if (storeId in currentList) currentList - storeId else (currentList + storeId).takeLast(50)
            if (!userSnap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "name" to (auth?.currentUser?.displayName ?: "Quiki User").ifBlank { "Quiki User" }.take(80),
                    "email" to (auth?.currentUser?.email ?: "").take(160),
                    "phone" to "",
                    "profileComplete" to false,
                    "favoriteStoreIds" to updated,
                    "favoriteItemKeys" to emptyList<String>(),
                    "coinsBalance" to 0L,
                    "referralCode" to buildReferralCode(uid),
                    "referralCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth?.currentUser?.photoUrl?.toString()?.let { payload["photoUrl"] = it.take(600) }
                userRef.set(payload).await()
            } else {
                userRef.update(
                    mapOf(
                        "favoriteStoreIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun toggleFavoriteItem(itemKey: String, currentList: List<String>): Result<Unit> =
        apiStore?.toggleFavoriteItem(itemKey, currentList) ?: localStore?.toggleFavoriteItem(itemKey) ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val updated = if (itemKey in currentList) currentList - itemKey else (currentList + itemKey).takeLast(100)
            if (!userSnap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "name" to (auth?.currentUser?.displayName ?: "Quiki User").ifBlank { "Quiki User" }.take(80),
                    "email" to (auth?.currentUser?.email ?: "").take(160),
                    "phone" to "",
                    "profileComplete" to false,
                    "favoriteStoreIds" to emptyList<String>(),
                    "favoriteItemKeys" to updated,
                    "coinsBalance" to 0L,
                    "referralCode" to buildReferralCode(uid),
                    "referralCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                auth?.currentUser?.photoUrl?.toString()?.let { payload["photoUrl"] = it.take(600) }
                userRef.set(payload).await()
            } else {
                userRef.update(
                    mapOf(
                        "favoriteItemKeys" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        apiStore?.markNotificationRead(notificationId) ?: localStore?.markNotificationRead(notificationId) ?: runFirestoreWrite(OperationType.UPDATE, "notifications/$notificationId") {
            requireUid()
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun markAllNotificationsRead(): Result<Unit> =
        apiStore?.markAllNotificationsRead() ?: if (localStore != null) {
            Result.success(Unit)
        } else {
            runFirestoreWrite(OperationType.UPDATE, "notifications/read-all") {
                val uid = requireUid()
                val snap = db.collection("notifications")
                    .whereEqualTo("userId", uid)
                    .whereEqualTo("read", false)
                    .get()
                    .await()
                if (!snap.isEmpty) {
                    val batch = db.batch()
                    snap.documents.forEach { doc ->
                        batch.update(
                            doc.reference,
                            mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                    batch.commit().await()
                }
            }
        }

    suspend fun updateNotificationPrefs(prefs: NotificationPrefs): Result<Unit> =
        apiStore?.updateNotificationPrefs(prefs) ?: Result.success(Unit)

    suspend fun getOrderInvoice(orderId: String): Result<OrderInvoiceDto> =
        apiStore?.getOrderInvoice(orderId)
            ?: Result.failure(IllegalStateException("Invoices are available for live server orders."))

    suspend fun getOrderContacts(orderId: String): Result<OrderContactsDto> =
        apiStore?.getOrderContacts(orderId)
            ?: Result.failure(IllegalStateException("Masked contacts require a live connection."))

    suspend fun reorderOrder(orderId: String): Result<String?> =
        apiStore?.reorderOrder(orderId) ?: Result.success(null)

    suspend fun respondOrderSubstitution(orderId: String, orderItemId: String, accept: Boolean): Result<Unit> =
        apiStore?.respondOrderSubstitution(orderId, orderItemId, accept)
            ?: Result.failure(IllegalStateException("Substitution actions require a live connection."))

    suspend fun rescheduleBooking(
        bookingId: String,
        dateKey: String,
        slotLabel: String,
        slotStartIso: String? = null
    ): Result<Booking> =
        apiStore?.rescheduleBooking(bookingId, dateKey, slotLabel, slotStartIso)
            ?: Result.failure(IllegalStateException("Rescheduling requires a live connection."))

    suspend fun respondBookingExtra(bookingId: String, extraId: String, approve: Boolean): Result<Unit> =
        apiStore?.respondBookingExtra(bookingId, extraId, approve)
            ?: Result.failure(IllegalStateException("Extra charge approval requires a live connection."))

    suspend fun getWarrantyClaims(bookingId: String): Result<List<WarrantyClaimDto>> =
        apiStore?.getWarrantyClaims(bookingId) ?: Result.success(emptyList())

    suspend fun createWarrantyClaim(
        bookingId: String,
        reason: String,
        description: String?
    ): Result<WarrantyClaimDto> =
        apiStore?.createWarrantyClaim(bookingId, reason, description)
            ?: Result.failure(IllegalStateException("Warranty claims require a live connection."))

    suspend fun refreshSupportAndPrivacy() {
        apiStore?.refreshSupportAndPrivacy()
    }

    suspend fun createRefund(
        entityType: String,
        entityId: String,
        amountRupees: Long,
        reason: String
    ): Result<RefundRecord> =
        apiStore?.createRefund(entityType, entityId, amountRupees, reason)
            ?: Result.failure(IllegalStateException("Refund requests require a live connection."))

    suspend fun getTicketDetail(ticketId: String): Result<SupportTicket> =
        apiStore?.getTicketDetail(ticketId)
            ?: Result.failure(IllegalStateException("Support tickets require a live connection."))

    suspend fun createTicket(
        category: String,
        subject: String,
        description: String,
        orderId: String? = null,
        bookingId: String? = null
    ): Result<SupportTicket> =
        apiStore?.createTicket(category, subject, description, orderId, bookingId)
            ?: Result.failure(IllegalStateException("Support tickets require a live connection."))

    suspend fun postTicketMessage(ticketId: String, message: String): Result<TicketMessage> =
        apiStore?.postTicketMessage(ticketId, message)
            ?: Result.failure(IllegalStateException("Support tickets require a live connection."))

    suspend fun updateTicketStatus(ticketId: String, status: String): Result<SupportTicket> =
        apiStore?.updateTicketStatus(ticketId, status)
            ?: Result.failure(IllegalStateException("Support tickets require a live connection."))

    suspend fun recordConsent(purpose: String, granted: Boolean): Result<ConsentRecord> =
        apiStore?.recordConsent(purpose, granted)
            ?: Result.failure(IllegalStateException("Consent preferences require a live connection."))

    suspend fun createPrivacyRequest(requestType: String, details: String): Result<PrivacyRequestDto> =
        apiStore?.createPrivacyRequest(requestType, details)
            ?: Result.failure(IllegalStateException("Privacy requests require a live connection."))

    // --- Transactional Order Placement, Cancel & Stock Restore ---

    suspend fun placeOrderTransaction(
        cart: CartState,
        addressText: String,
        paymentMethod: PaymentMethod,
        config: AppConfig,
        paymentStatus: String = "PENDING",
        paymentId: String? = null,
        tipRupees: Int = 0
    ): Result<String> = apiStore?.placeOrder(cart, addressText, paymentMethod, tipRupees)
        ?: localStore?.placeOrder(cart, addressText, paymentMethod, config, paymentStatus, paymentId)
        ?: runFirestoreWrite(OperationType.WRITE, "orders") {
        val uid = requireUid()
        val storeId = cart.storeId ?: throw IllegalArgumentException("Your cart is empty.")
        require(cart.items.isNotEmpty()) { "Add at least one item to place an order." }
        require(addressText.trim().length >= 4) { "Select a valid delivery address." }

        val userRef = db.collection("users").document(uid)
        val newOrderRef = db.collection("orders").document()
        val notifRef = db.collection("notifications").document()
        val redeemTxRef = db.collection("coinTransactions").document()
        val earnTxRef = db.collection("coinTransactions").document()
        val otp = generateOtp4()
        val nowMs = System.currentTimeMillis()
        val couponDocRef = cart.appliedCoupon?.id?.takeIf { it.isNotBlank() }?.let {
            db.collection("coupons").document(it)
        }

        val requiredQtyByItem = cart.items.groupBy { it.itemId }.mapValues { (_, list) ->
            list.sumOf { it.quantity }
        }

        db.runTransaction { txn ->
            val userSnap = txn.get(userRef)
            val storeSnap = txn.get(db.collection("stores").document(storeId))
            val storeEta = (storeSnap.getLong("etaMinutes") ?: 25L).coerceIn(10L, 120L)
            val storeName = storeSnap.getString("name") ?: cart.storeName

            val itemSnapshots = requiredQtyByItem.keys.associateWith { itemId ->
                val ref = db.collection("stores").document(storeId).collection("items").document(itemId)
                ref to txn.get(ref)
            }

            var computedSubtotal = 0L
            val verifiedLines = mutableListOf<Map<String, Any>>()
            for (cartItem in cart.items) {
                val snap = itemSnapshots[cartItem.itemId]?.second
                    ?: throw IllegalStateException("${cartItem.name} is unavailable.")
                if (!snap.exists()) {
                    throw IllegalStateException("${cartItem.name} is no longer available.")
                }
                val livePrice = (snap.getLong("price") ?: 0L)
                val liveStock = (snap.getLong("stock") ?: 0L)
                val totalNeeded = requiredQtyByItem[cartItem.itemId]?.toLong() ?: cartItem.quantity.toLong()
                if (liveStock < totalNeeded) {
                    throw IllegalStateException("Only $liveStock left for ${cartItem.name}.")
                }
                val verifiedAddOnTotal = cartItem.addOnTotal.toLong().coerceAtLeast(0L)
                computedSubtotal += (livePrice + verifiedAddOnTotal) * cartItem.quantity
                verifiedLines.add(
                    mapOf(
                        "itemId" to cartItem.itemId,
                        "name" to (snap.getString("name") ?: cartItem.name),
                        "quantity" to cartItem.quantity.toLong(),
                        "unitPrice" to livePrice,
                        "addOnTotal" to verifiedAddOnTotal,
                        "addOnNames" to cartItem.selectedAddOns,
                        "veg" to (snap.getBoolean("veg") ?: cartItem.veg),
                        "unitLabel" to (snap.getString("unitLabel") ?: cartItem.unitLabel)
                    )
                )
            }

            var discount = 0L
            var appliedCode: String? = null
            if (couponDocRef != null) {
                val couponSnap = txn.get(couponDocRef)
                val liveCoupon = couponSnap.toObject(Coupon::class.java, estimate)
                if (liveCoupon != null && liveCoupon.active) {
                    discount = liveCoupon.computeDiscount(computedSubtotal.toInt(), cart.vertical.name).toLong()
                    if (discount > 0L) appliedCode = liveCoupon.code
                }
            }

            val deliveryFee = if (computedSubtotal >= config.freeDeliveryAbove) 0L else config.deliveryFee
            val platformFee = config.platformFee
            val preCoinTotal = (computedSubtotal + deliveryFee + platformFee - discount).coerceAtLeast(0L)

            val availableCoins = if (userSnap.exists()) (userSnap.getLong("coinsBalance") ?: 0L) else 0L
            val afterCouponSubtotal = (computedSubtotal - discount).coerceAtLeast(0L)
            val coinCap = minOf(50L, (afterCouponSubtotal * 20L) / 100L, preCoinTotal, availableCoins).coerceAtLeast(0L)
            val coinDiscount = if (cart.redeemCoins) coinCap else 0L
            val grandTotal = (preCoinTotal - coinDiscount).coerceAtLeast(0L)
            val coinsEarned = ((grandTotal * 5L) / 100L).coerceAtLeast(10L)

            for ((itemId, needed) in requiredQtyByItem) {
                val (ref, snap) = itemSnapshots.getValue(itemId)
                val currentStock = snap.getLong("stock") ?: 0L
                txn.update(
                    ref,
                    mapOf(
                        "stock" to (currentStock - needed).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val currentWallet = userSnap.getLong("walletBalance") ?: 0L
            if (paymentMethod == PaymentMethod.WALLET && currentWallet < grandTotal) {
                throw IllegalStateException("Insufficient Quiki Wallet balance (₹$currentWallet available, need ₹$grandTotal).")
            }
            val nextWallet = if (paymentMethod == PaymentMethod.WALLET) currentWallet - grandTotal else currentWallet
            val finalPaymentStatus = when {
                paymentMethod == PaymentMethod.WALLET -> "PAID"
                paymentMethod == PaymentMethod.RAZORPAY && paymentStatus == "PAID" -> "PAID"
                else -> paymentStatus
            }
            val orderPayload = hashMapOf<String, Any>(
                "userId" to uid,
                "storeId" to storeId,
                "storeName" to storeName,
                "vertical" to cart.vertical.name,
                "items" to verifiedLines,
                "subtotal" to computedSubtotal,
                "deliveryFee" to deliveryFee,
                "platformFee" to platformFee,
                "discount" to discount,
                "coinsRedeemed" to coinDiscount,
                "coinDiscount" to coinDiscount,
                "coinsEarned" to coinsEarned,
                "paymentStatus" to finalPaymentStatus,
                "total" to grandTotal,
                "addressText" to addressText.trim().take(350),
                "paymentMethod" to paymentMethod.name,
                "status" to OrderStatus.PLACED.name,
                "deliveryOtp" to otp,
                "etaMinutes" to storeEta,
                "statusChangedAtMs" to nowMs,
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!appliedCode.isNullOrBlank()) orderPayload["couponCode"] = appliedCode
            val resolvedPayId = if (paymentMethod == PaymentMethod.WALLET) "wallet_${newOrderRef.id}" else paymentId
            if (!resolvedPayId.isNullOrBlank()) orderPayload["paymentId"] = resolvedPayId.take(128)
            txn.set(newOrderRef, orderPayload)

            val nextBalance = (availableCoins - coinDiscount + coinsEarned).coerceAtLeast(0L)
            if (userSnap.exists()) {
                txn.update(
                    userRef,
                    mapOf(
                        "coinsBalance" to nextBalance,
                        "walletBalance" to nextWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (paymentMethod == PaymentMethod.WALLET) {
                val wRef = db.collection("walletTransactions").document()
                txn.set(
                    wRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Paid for $storeName".take(120),
                        "amount" to -grandTotal,
                        "type" to "DEBIT",
                        "paymentMethod" to "WALLET",
                        "paymentId" to "wallet_${newOrderRef.id}",
                        "referenceId" to newOrderRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (coinDiscount > 0L) {
                txn.set(
                    redeemTxRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Redeemed on $storeName".take(120),
                        "amount" to -coinDiscount,
                        "type" to "REDEEM",
                        "referenceId" to newOrderRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            txn.set(
                earnTxRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Order Cashback • $storeName".take(120),
                    "amount" to coinsEarned,
                    "type" to "EARN",
                    "referenceId" to newOrderRef.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            txn.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Order placed at $storeName".take(100),
                    "body" to "Total ₹$grandTotal • Earned +$coinsEarned Coins • OTP $otp".take(300),
                    "type" to "ORDER",
                    "referenceId" to newOrderRef.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            newOrderRef.id
        }.await()
    }

    suspend fun cancelOrderTransaction(order: Order): Result<Unit> =
        apiStore?.cancelOrder(order) ?: localStore?.cancelOrder(order) ?: runFirestoreWrite(OperationType.UPDATE, "orders/${order.id}") {
            val uid = requireUid()
            require(order.userId == uid) { "You can only cancel your own orders." }
            val orderRef = db.collection("orders").document(order.id)
            val notifRef = db.collection("notifications").document()

            db.runTransaction { txn ->
                val snap = txn.get(orderRef)
                val statusRaw = snap.getString("status")
                if (statusRaw != OrderStatus.PLACED.name) {
                    throw IllegalStateException("Orders can only be cancelled while still Placed.")
                }
                val liveOrder = snap.toObject(Order::class.java, estimate)
                    ?: throw IllegalStateException("Order not found.")

                // Restore stock per unique itemId
                val restoreMap = liveOrder.items.groupBy { it.itemId }.mapValues { (_, list) ->
                    list.sumOf { it.quantity }
                }
                val itemRefsAndSnaps = restoreMap.keys.map { itemId ->
                    val ref = db.collection("stores").document(liveOrder.storeId).collection("items").document(itemId)
                    Triple(itemId, ref, txn.get(ref))
                }
                for ((itemId, ref, itemSnap) in itemRefsAndSnaps) {
                    if (itemSnap.exists()) {
                        val currentStock = itemSnap.getLong("stock") ?: 0L
                        val addBack = restoreMap[itemId] ?: 0L
                        txn.update(
                            ref,
                            mapOf(
                                "stock" to (currentStock + addBack).coerceAtMost(10000L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                txn.update(
                    orderRef,
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "statusChangedAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Order cancelled",
                        "body" to "Your order from ${liveOrder.storeName} has been cancelled and stock restored.",
                        "type" to "ORDER",
                        "referenceId" to order.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }

    suspend fun advanceOrderDemoStatus(order: Order, nextStatus: OrderStatus): Result<Unit> =
        localStore?.advanceOrderDemoStatus(order, nextStatus) ?: runFirestoreWrite(OperationType.UPDATE, "orders/${order.id}") {
            requireUid()
            val etaAfter = when (nextStatus) {
                OrderStatus.ACCEPTED -> (order.etaMinutes - 4L).coerceAtLeast(12L)
                OrderStatus.PREPARING -> (order.etaMinutes - 8L).coerceAtLeast(8L)
                OrderStatus.PICKED_UP -> 6L
                OrderStatus.DELIVERED -> 0L
                else -> order.etaMinutes
            }
            db.collection("orders").document(order.id).update(
                mapOf(
                    "status" to nextStatus.name,
                    "etaMinutes" to etaAfter,
                    "statusChangedAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Transactional Service Booking & Atomic Slot Locking ---

    suspend fun fetchLockedSlots(providerId: String, dateKey: String): Result<Set<String>> =
        apiStore?.fetchLockedSlots(providerId, dateKey) ?: localStore?.fetchLockedSlots(providerId, dateKey) ?: runFirestoreWrite(OperationType.GET, "slotLocks") {
            requireUid()
            val locked = mutableSetOf<String>()
            for (slot in DEFAULT_SERVICE_SLOTS) {
                val slotKey = com.example.core.safeSlotKey(slot)
                val lockId = "${providerId}_${dateKey}_${slotKey}"
                val snap = db.collection("slotLocks").document(lockId).get().await()
                if (snap.exists() && snap.getBoolean("locked") == true) {
                    locked.add(slot)
                }
            }
            locked
        }

    suspend fun createBookingTransaction(
        provider: ServiceProvider,
        dateKey: String,
        dateLabel: String,
        slot: String,
        addressText: String,
        notes: String,
        paymentMethod: PaymentMethod,
        config: AppConfig,
        overrideServicePrice: Long? = null,
        paymentStatus: String = "PENDING",
        paymentId: String? = null,
        packageId: String? = null
    ): Result<String> = apiStore?.createBooking(provider, dateKey, slot, addressText, notes, paymentMethod, packageId)
        ?: localStore?.createBooking(
        provider, dateKey, dateLabel, slot, addressText, notes, paymentMethod, config, overrideServicePrice, paymentStatus, paymentId
    )
        ?: runFirestoreWrite(OperationType.WRITE, "bookings") {
        val uid = requireUid()
        require(addressText.trim().length >= 4) { "Select a service address." }
        val slotKey = com.example.core.safeSlotKey(slot)
        val lockId = "${provider.id}_${dateKey}_${slotKey}"
        val userRef = db.collection("users").document(uid)
        val lockRef = db.collection("slotLocks").document(lockId)
        val bookingRef = db.collection("bookings").document()
        val notifRef = db.collection("notifications").document()
        val txRef = db.collection("coinTransactions").document()
        val otp = generateOtp4()
        val nowMs = System.currentTimeMillis()
        val estimatedPrice = (overrideServicePrice ?: provider.priceStart).coerceIn(0L, 50000L)
        val visitingFee = provider.visitingFee
        val platformFee = config.servicePlatformFee
        val total = visitingFee + estimatedPrice + platformFee
        val coinsEarned = 25L

        db.runTransaction { txn ->
            val userSnap = txn.get(userRef)
            val lockSnap = txn.get(lockRef)
            if (lockSnap.exists() && lockSnap.getBoolean("locked") == true) {
                throw IllegalStateException("This slot was just booked. Please pick another time.")
            }

            if (lockSnap.exists()) {
                txn.update(
                    lockRef,
                    mapOf(
                        "userId" to uid,
                        "bookingId" to bookingRef.id,
                        "locked" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                txn.set(
                    lockRef,
                    mapOf(
                        "userId" to uid,
                        "providerId" to provider.id,
                        "dateKey" to dateKey,
                        "slot" to slot,
                        "bookingId" to bookingRef.id,
                        "locked" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val currentWallet = userSnap.getLong("walletBalance") ?: 0L
            if (paymentMethod == PaymentMethod.WALLET && currentWallet < total) {
                throw IllegalStateException("Insufficient Quiki Wallet balance (₹$currentWallet available, need ₹$total).")
            }
            val nextWallet = if (paymentMethod == PaymentMethod.WALLET) currentWallet - total else currentWallet
            val finalPaymentStatus = when {
                paymentMethod == PaymentMethod.WALLET -> "PAID"
                paymentMethod == PaymentMethod.RAZORPAY && paymentStatus == "PAID" -> "PAID"
                else -> paymentStatus
            }
            val bookingPayload = hashMapOf<String, Any>(
                "userId" to uid,
                "providerId" to provider.id,
                "providerName" to provider.name,
                "serviceType" to provider.serviceType,
                "serviceTypeLabel" to provider.serviceTypeLabel,
                "dateKey" to dateKey,
                "dateLabel" to dateLabel,
                "slot" to slot,
                "slotKey" to slotKey,
                "slotLockId" to lockId,
                "addressText" to addressText.trim().take(350),
                "visitingFee" to visitingFee,
                "estimatedPrice" to estimatedPrice,
                "platformFee" to platformFee,
                "total" to total,
                "paymentMethod" to paymentMethod.name,
                "coinsEarned" to coinsEarned,
                "paymentStatus" to finalPaymentStatus,
                "status" to BookingStatus.REQUESTED.name,
                "otp" to otp,
                "statusChangedAtMs" to nowMs,
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.trim().isNotBlank()) bookingPayload["notes"] = notes.trim().take(300)
            val resolvedPayId = if (paymentMethod == PaymentMethod.WALLET) "wallet_${bookingRef.id}" else paymentId
            if (!resolvedPayId.isNullOrBlank()) bookingPayload["paymentId"] = resolvedPayId.take(128)
            txn.set(bookingRef, bookingPayload)

            if (userSnap.exists()) {
                val currentCoins = userSnap.getLong("coinsBalance") ?: 0L
                txn.update(
                    userRef,
                    mapOf(
                        "coinsBalance" to (currentCoins + coinsEarned),
                        "walletBalance" to nextWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (paymentMethod == PaymentMethod.WALLET) {
                val wRef = db.collection("walletTransactions").document()
                txn.set(
                    wRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Paid for ${provider.serviceTypeLabel} (${provider.name})".take(120),
                        "amount" to -total,
                        "type" to "DEBIT",
                        "paymentMethod" to "WALLET",
                        "paymentId" to "wallet_${bookingRef.id}",
                        "referenceId" to bookingRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            txn.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Service Booking Reward • ${provider.name}".take(120),
                    "amount" to coinsEarned,
                    "type" to "EARN",
                    "referenceId" to bookingRef.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            txn.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "${provider.serviceTypeLabel} requested".take(100),
                    "body" to "${provider.name} • Earned +$coinsEarned Coins • $dateLabel at $slot".take(300),
                    "type" to "BOOKING",
                    "referenceId" to bookingRef.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            bookingRef.id
        }.await()
    }

    suspend fun cancelBookingTransaction(booking: Booking): Result<Unit> =
        apiStore?.cancelBooking(booking) ?: localStore?.cancelBooking(booking) ?: runFirestoreWrite(OperationType.UPDATE, "bookings/${booking.id}") {
            val uid = requireUid()
            val bookingRef = db.collection("bookings").document(booking.id)
            val lockRef = db.collection("slotLocks").document(booking.slotLockId)
            val notifRef = db.collection("notifications").document()

            db.runTransaction { txn ->
                val snap = txn.get(bookingRef)
                val status = safeEnum(snap.getString("status"), BookingStatus.CANCELLED)
                if (status != BookingStatus.REQUESTED && status != BookingStatus.CONFIRMED) {
                    throw IllegalStateException("This booking can no longer be cancelled.")
                }
                val lockSnap = txn.get(lockRef)
                if (lockSnap.exists() && lockSnap.getString("userId") == uid) {
                    txn.update(
                        lockRef,
                        mapOf(
                            "locked" to false,
                            "bookingId" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                txn.update(
                    bookingRef,
                    mapOf(
                        "status" to BookingStatus.CANCELLED.name,
                        "statusChangedAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Booking cancelled",
                        "body" to "Slot ${booking.slot} with ${booking.providerName} has been released.",
                        "type" to "BOOKING",
                        "referenceId" to booking.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        }

    suspend fun advanceBookingDemoStatus(booking: Booking, nextStatus: BookingStatus): Result<Unit> =
        localStore?.advanceBookingDemoStatus(booking, nextStatus) ?: runFirestoreWrite(OperationType.UPDATE, "bookings/${booking.id}") {
            requireUid()
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "status" to nextStatus.name,
                    "statusChangedAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Reviews ---

    suspend fun submitReview(
        userName: String,
        targetId: String,
        targetName: String,
        targetType: String, // ORDER or BOOKING
        sourceId: String,
        rating: Int,
        comment: String
    ): Result<Unit> = apiStore?.submitReview(targetId, targetType, sourceId, rating, comment)
        ?: localStore?.submitReview(userName, targetId, targetName, targetType, sourceId, rating, comment)
        ?: runFirestoreWrite(OperationType.WRITE, "reviews") {
        val uid = requireUid()
        val safeRating = rating.coerceIn(1, 5)
        val reviewRef = db.collection("reviews").document()
        val batch = db.batch()
        val reviewData = hashMapOf<String, Any>(
            "userId" to uid,
            "userName" to userName.ifBlank { "Quiki Customer" }.take(80),
            "targetId" to targetId,
            "targetName" to targetName.take(120),
            "targetType" to targetType,
            "sourceId" to sourceId,
            "rating" to safeRating.toLong(),
            "published" to true,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (comment.trim().isNotBlank()) reviewData["comment"] = comment.trim().take(500)
        batch.set(reviewRef, reviewData)

        val sourceCol = if (targetType == "BOOKING") "bookings" else "orders"
        batch.update(
            db.collection(sourceCol).document(sourceId),
            mapOf(
                "reviewed" to true,
                "userRating" to safeRating.toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    // --- Live Catalog Refresh (demo seeding removed for production) ---

    suspend fun seedDemoData(): Result<Unit> =
        apiStore?.refreshDiscovery() ?: Result.success(Unit)

    // --- Delete Account Data ---

    suspend fun deleteUserAccountData(): Result<Unit> =
        localStore?.clearAllUserData() ?: runFirestoreWrite(OperationType.DELETE, "users/${auth?.currentUser?.uid}") {
            val uid = requireUid()
            val batch = db.batch()
            val addresses = db.collection("users").document(uid).collection("addresses").get().await()
            addresses.documents.forEach { batch.delete(it.reference) }
            val notifs = db.collection("notifications").whereEqualTo("userId", uid).get().await()
            notifs.documents.forEach { batch.delete(it.reference) }
            val orders = db.collection("orders").whereEqualTo("userId", uid).get().await()
            orders.documents.forEach { batch.delete(it.reference) }
            val bookings = db.collection("bookings").whereEqualTo("userId", uid).get().await()
            bookings.documents.forEach { batch.delete(it.reference) }
            val reviews = db.collection("reviews").whereEqualTo("userId", uid).get().await()
            reviews.documents.forEach { batch.delete(it.reference) }
            val coinTxs = db.collection("coinTransactions").whereEqualTo("userId", uid).get().await()
            coinTxs.documents.forEach { batch.delete(it.reference) }
            val walletTxs = db.collection("walletTransactions").whereEqualTo("userId", uid).get().await()
            walletTxs.documents.forEach { batch.delete(it.reference) }
            val userSnap = db.collection("users").document(uid).get().await()
            val code = userSnap.getString("referralCode")?.takeIf { it.isNotBlank() } ?: buildReferralCode(uid)
            val refSnap = db.collection("referrals").document(code).get().await()
            if (refSnap.exists() && refSnap.getString("ownerUid") == uid) {
                batch.delete(refSnap.reference)
            }
            batch.delete(db.collection("users").document(uid))
            batch.commit().await()
        }

    /**
     * Migrates any profile details, addresses, favorites, orders, bookings, and notifications
     * saved locally during a Mobile-OTP session into Cloud Firestore under the authenticated Google uid.
     */
    suspend fun migrateLocalToFirestore(
        sourceStore: LocalQuickiStore,
        googleName: String,
        googleEmail: String,
        googlePhotoUrl: String?
    ): Result<Int> = runFirestoreWrite(OperationType.WRITE, "users/${auth?.currentUser?.uid}/migrate") {
        val uid = requireUid()
        val snapData = sourceStore.exportSnapshot()
        if (!snapData.hasUserData) return@runFirestoreWrite 0

        var migratedCount = 0
        val userRef = db.collection("users").document(uid)
        val cloudUserSnap = userRef.get().await()
        val existingCloudAddrs = userRef.collection("addresses").get().await().documents
        val existingAddrLines = existingCloudAddrs.mapNotNull { it.getString("fullAddress")?.trim()?.lowercase() }.toSet()

        var migratedDefaultAddrId: String? = null
        var migratedDefaultAddrText: String? = null
        val addrBatch = db.batch()
        var addrWrites = 0
        val hasCloudDefault = existingCloudAddrs.any { it.getBoolean("defaultAddress") == true }

        snapData.addresses.forEach { addr ->
            val cleanFull = addr.fullAddress.trim().take(300)
            if (cleanFull.length >= 4 && cleanFull.lowercase() !in existingAddrLines) {
                val safeId = addr.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank {
                    userRef.collection("addresses").document().id
                }
                val newRef = userRef.collection("addresses").document(safeId)
                val makeDefault = addr.defaultAddress && !hasCloudDefault && migratedDefaultAddrId == null
                val cleanPin = addr.pincode.trim().take(12)
                val inferredCity = com.example.core.inferRegionFromPin(cleanPin)?.suggestedCity.orEmpty()
                val payload = hashMapOf<String, Any>(
                    "label" to (if (addr.label in listOf("Home", "Work", "Other")) addr.label else "Home"),
                    "fullAddress" to cleanFull,
                    "city" to addr.city.trim().ifBlank { inferredCity }.ifBlank { "India" }.take(80),
                    "pincode" to cleanPin,
                    "defaultAddress" to makeDefault,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                addr.landmark?.trim()?.takeIf { it.isNotBlank() }?.let { payload["landmark"] = it.take(120) }
                addrBatch.set(newRef, payload)
                addrWrites++
                migratedCount++
                if (makeDefault) {
                    migratedDefaultAddrId = newRef.id
                    migratedDefaultAddrText = addr.formattedLine.take(300)
                }
            }
        }
        if (addrWrites > 0) addrBatch.commit().await()

        val localProf = snapData.profile
        val localPhone = localProf?.phone?.filter { it.isDigit() }?.take(10).orEmpty()
        val localName = localProf?.name?.trim()?.takeIf { it.length >= 2 && it != "Quicki Customer" && it != "Quiki Customer" }
            ?: googleName.ifBlank { "Quiki User" }
        val localFavStores = localProf?.favoriteStoreIds.orEmpty()
        val localFavItems = localProf?.favoriteItemKeys.orEmpty()

        val myCode = buildReferralCode(uid)
        if (!cloudUserSnap.exists()) {
            val payload = hashMapOf<String, Any>(
                "uid" to uid,
                "name" to localName.take(80),
                "email" to googleEmail.take(160),
                "phone" to localPhone,
                "profileComplete" to (localProf?.profileComplete == true && localPhone.length == 10),
                "favoriteStoreIds" to localFavStores.distinct().take(50),
                "favoriteItemKeys" to localFavItems.distinct().take(100),
                "coinsBalance" to (localProf?.coinsBalance ?: 0L),
                "referralCode" to myCode,
                "referralCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!googlePhotoUrl.isNullOrBlank()) payload["photoUrl"] = googlePhotoUrl.take(600)
            migratedDefaultAddrId?.let { payload["defaultAddressId"] = it }
            (migratedDefaultAddrText ?: localProf?.defaultAddressText)?.takeIf { it.isNotBlank() }?.let {
                payload["defaultAddressText"] = it.take(300)
            }
            userRef.set(payload).await()
            val refDoc = db.collection("referrals").document(myCode)
            if (!refDoc.get().await().exists()) {
                refDoc.set(
                    mapOf(
                        "code" to myCode,
                        "ownerUid" to uid,
                        "ownerName" to localName.take(80),
                        "uses" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            migratedCount++
        } else {
            val cloudFavStores = (cloudUserSnap.get("favoriteStoreIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            val cloudFavItems = (cloudUserSnap.get("favoriteItemKeys") as? List<*>)?.filterIsInstance<String>().orEmpty()
            val mergedFavStores = (cloudFavStores + localFavStores).distinct().take(50)
            val mergedFavItems = (cloudFavItems + localFavItems).distinct().take(100)
            val updates = hashMapOf<String, Any>(
                "favoriteStoreIds" to mergedFavStores,
                "favoriteItemKeys" to mergedFavItems,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cloudUserSnap.getString("phone").isNullOrBlank() && localPhone.length == 10) {
                updates["phone"] = localPhone
            }
            if (cloudUserSnap.getBoolean("profileComplete") != true && localProf?.profileComplete == true) {
                updates["profileComplete"] = true
            }
            val defaultId = migratedDefaultAddrId
            if (cloudUserSnap.getString("defaultAddressId").isNullOrBlank() && defaultId != null) {
                updates["defaultAddressId"] = defaultId
                migratedDefaultAddrText?.let { updates["defaultAddressText"] = it }
            }
            if (cloudUserSnap.getString("referralCode").isNullOrBlank()) {
                updates["referralCode"] = myCode
            }
            userRef.update(updates).await()
            migratedCount++
        }

        // Migrate local orders (creating as PLACED per firestore.rules, then advancing to local status if needed)
        val existingOrderIds = db.collection("orders").whereEqualTo("userId", uid).get().await().documents.map { it.id }.toSet()
        for (order in snapData.orders) {
            val safeOrderId = order.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank { continue }
            if (safeOrderId in existingOrderIds || order.items.isEmpty()) continue
            val orderRef = db.collection("orders").document(safeOrderId)
            val lines = order.items.map { li ->
                mapOf(
                    "itemId" to li.itemId,
                    "name" to li.name.take(120),
                    "quantity" to li.quantity.coerceAtLeast(1L),
                    "unitPrice" to li.unitPrice.coerceAtLeast(0L),
                    "addOnTotal" to li.addOnTotal.coerceAtLeast(0L),
                    "addOnNames" to li.addOnNames,
                    "veg" to li.veg,
                    "unitLabel" to li.unitLabel.take(40)
                )
            }
            val otpFixed = order.deliveryOtp.filter { it.isDigit() }.padEnd(4, '0').take(4)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "storeId" to order.storeId,
                "storeName" to order.storeName.take(120),
                "vertical" to (if (order.vertical == "GROCERY") "GROCERY" else "FOOD"),
                "items" to lines,
                "subtotal" to order.subtotal.coerceAtLeast(0L),
                "deliveryFee" to order.deliveryFee.coerceIn(0L, 500L),
                "platformFee" to order.platformFee.coerceIn(0L, 200L),
                "discount" to order.discount.coerceAtLeast(0L),
                "total" to order.total.coerceAtLeast(0L),
                "addressText" to order.addressText.ifBlank { "Saved Address" }.take(350),
                "paymentMethod" to (if (order.paymentMethod in listOf("CASH_ON_DELIVERY", "UPI_ON_DELIVERY", "RAZORPAY")) order.paymentMethod else "CASH_ON_DELIVERY"),
                "status" to OrderStatus.PLACED.name,
                "deliveryOtp" to otpFixed,
                "etaMinutes" to order.etaMinutes.coerceIn(0L, 240L),
                "statusChangedAtMs" to order.statusChangedAtMs.coerceAtLeast(1L),
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            order.couponCode?.takeIf { it.isNotBlank() }?.let { payload["couponCode"] = it.take(30) }
            orderRef.set(payload).await()
            migratedCount++

            val targetStatus = safeEnum(order.status, OrderStatus.PLACED)
            if (targetStatus == OrderStatus.CANCELLED) {
                orderRef.update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "statusChangedAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (targetStatus != OrderStatus.PLACED) {
                val steps = listOf(OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.PICKED_UP, OrderStatus.DELIVERED)
                for (st in steps) {
                    orderRef.update(
                        mapOf(
                            "status" to st.name,
                            "etaMinutes" to (if (st == OrderStatus.DELIVERED) 0L else order.etaMinutes.coerceIn(0L, 240L)),
                            "statusChangedAtMs" to System.currentTimeMillis(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (st == targetStatus) break
                }
            }
        }

        // Migrate local bookings (creating as REQUESTED per firestore.rules, then advancing to local status if needed)
        val existingBookingIds = db.collection("bookings").whereEqualTo("userId", uid).get().await().documents.map { it.id }.toSet()
        for (booking in snapData.bookings) {
            val safeBookingId = booking.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank { continue }
            if (safeBookingId in existingBookingIds) continue
            val bookingRef = db.collection("bookings").document(safeBookingId)
            val otpFixed = booking.otp.filter { it.isDigit() }.padEnd(4, '0').take(4)
            val dateKeyFixed = if (booking.dateKey.length == 10) booking.dateKey else "2026-12-24"
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "providerId" to booking.providerId,
                "providerName" to booking.providerName.take(120),
                "serviceType" to booking.serviceType.take(40),
                "serviceTypeLabel" to booking.serviceTypeLabel.take(40),
                "dateKey" to dateKeyFixed,
                "dateLabel" to booking.dateLabel.take(40),
                "slot" to booking.slot.take(40),
                "slotKey" to booking.slotKey.take(20),
                "slotLockId" to booking.slotLockId.take(128),
                "addressText" to booking.addressText.ifBlank { "Saved Address" }.take(350),
                "visitingFee" to booking.visitingFee.coerceIn(0L, 5000L),
                "estimatedPrice" to booking.estimatedPrice.coerceIn(0L, 50000L),
                "platformFee" to booking.platformFee.coerceIn(0L, 200L),
                "total" to booking.total.coerceIn(0L, 60000L),
                "paymentMethod" to (if (booking.paymentMethod in listOf("CASH_ON_DELIVERY", "UPI_ON_DELIVERY", "RAZORPAY")) booking.paymentMethod else "CASH_ON_DELIVERY"),
                "status" to BookingStatus.REQUESTED.name,
                "otp" to otpFixed,
                "statusChangedAtMs" to booking.statusChangedAtMs.coerceAtLeast(1L),
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            booking.notes?.takeIf { it.isNotBlank() }?.let { payload["notes"] = it.take(300) }
            bookingRef.set(payload).await()
            migratedCount++

            val targetStatus = safeEnum(booking.status, BookingStatus.REQUESTED)
            if (targetStatus == BookingStatus.CANCELLED) {
                bookingRef.update(
                    mapOf(
                        "status" to BookingStatus.CANCELLED.name,
                        "statusChangedAtMs" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (targetStatus != BookingStatus.REQUESTED) {
                val steps = listOf(BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED)
                for (st in steps) {
                    bookingRef.update(
                        mapOf(
                            "status" to st.name,
                            "statusChangedAtMs" to System.currentTimeMillis(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (st == targetStatus) break
                }
            }
        }

        // Migrate local notifications (up to latest 15)
        if (snapData.notifications.isNotEmpty()) {
            val nBatch = db.batch()
            snapData.notifications.take(15).forEach { n ->
                val ref = db.collection("notifications").document()
                val validType = if (n.type in listOf("ORDER", "BOOKING", "OFFER", "SYSTEM")) n.type else "SYSTEM"
                val nPayload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "title" to n.title.ifBlank { "Quiki Update" }.take(100),
                    "body" to n.body.ifBlank { "Synced from local session." }.take(300),
                    "type" to validType,
                    "read" to n.read,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                n.referenceId?.takeIf { it.isNotBlank() }?.let { nPayload["referenceId"] = it.take(128) }
                nBatch.set(ref, nPayload)
                migratedCount++
            }
            nBatch.commit().await()
        }

        migratedCount
    }

    // --- Quicki Wallet Operations ---

    fun observeWalletTransactions(uid: String): Flow<List<WalletTransaction>> =
        apiStore?.observeWalletTransactions() ?: localStore?.observeWalletTransactions() ?: db.collection("walletTransactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "walletTransactions", uid)

    suspend fun topUpWallet(
        amount: Long,
        paymentMethod: String,
        paymentId: String? = null
    ): Result<String> = if (apiStore != null) {
        Result.failure(QuickiApiException(503, "GATEWAY_NOT_CONFIGURED", "Wallet top-ups require verified Razorpay capture."))
    } else localStore?.topUpWallet(amount, paymentMethod, paymentId)
        ?: runFirestoreWrite(OperationType.WRITE, "walletTransactions") {
            val uid = requireUid()
            require(amount in 10L..10_000L) { "Enter a valid amount between ₹10 and ₹10,000." }
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("walletTransactions").document()
            val notifRef = db.collection("notifications").document()
            val resolvedPayId = paymentId?.takeIf { it.isNotBlank() } ?: "topup_${txRef.id}"
            db.runTransaction { txn ->
                val snap = txn.get(userRef)
                val current = snap.getLong("walletBalance") ?: 0L
                val updated = current + amount
                if (snap.exists()) {
                    txn.update(
                        userRef,
                        mapOf(
                            "walletBalance" to updated,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                txn.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to if (paymentMethod == "RAZORPAY") "Added via Razorpay" else "Added via Test Pay",
                        "amount" to amount,
                        "type" to "CREDIT",
                        "paymentMethod" to paymentMethod,
                        "paymentId" to resolvedPayId,
                        "referenceId" to txRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                txn.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "₹$amount added to Quiki Wallet",
                        "body" to "New balance: ₹$updated",
                        "type" to "SYSTEM",
                        "referenceId" to txRef.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                txRef.id
            }.await()
        }

    private suspend fun <T> runFirestoreWrite(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
