package com.example.data.repository

import com.example.core.OperationType
import com.example.core.generateOtp4
import com.example.core.handleFirestoreError
import com.example.core.safeEnum
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.DEFAULT_SERVICE_SLOTS
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.SlotLock
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UserProfile
import com.example.data.seed.QuickiSeedData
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QuickiRepository(
    private val firestoreDb: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull(),
    private val localStore: LocalQuickiStore? = null
) {
    private val db: FirebaseFirestore
        get() = requireNotNull(firestoreDb) { "Cloud Firestore unavailable in mobile demo mode." }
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
        localStore?.observeConfig() ?: db.collection("config").document("app")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfig::class.java, estimate) ?: AppConfig()
            }
            .logFirestoreErrors(OperationType.GET, "config/app")

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        localStore?.observeUserProfile() ?: db.collection("users").document(uid)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeAddresses(uid: String): Flow<List<Address>> =
        localStore?.observeAddresses() ?: db.collection("users").document(uid).collection("addresses")
            .snapshots()
            .map { snap -> snap.toObjects(Address::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/addresses", uid)

    fun observeStores(): Flow<List<Store>> =
        localStore?.observeStores() ?: db.collection("stores")
            .whereEqualTo("open", true)
            .snapshots()
            .map { snap -> snap.toObjects(Store::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "stores")

    fun observeStoreItems(storeId: String): Flow<List<StoreItem>> =
        localStore?.observeStoreItems(storeId) ?: db.collection("stores").document(storeId).collection("items")
            .whereEqualTo("storeId", storeId)
            .snapshots()
            .map { snap -> snap.toObjects(StoreItem::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "stores/$storeId/items")

    fun observeLocalAllItems(): Flow<List<StoreItem>>? = localStore?.observeAllStoreItems()

    fun observeProviders(): Flow<List<ServiceProvider>> =
        localStore?.observeProviders() ?: db.collection("providers")
            .whereEqualTo("verified", true)
            .snapshots()
            .map { snap -> snap.toObjects(ServiceProvider::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "providers")

    fun observeBanners(): Flow<List<Banner>> =
        localStore?.observeBanners() ?: db.collection("banners")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, estimate).sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "banners")

    fun observeCoupons(): Flow<List<Coupon>> =
        localStore?.observeCoupons() ?: db.collection("coupons")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap -> snap.toObjects(Coupon::class.java, estimate) }
            .logFirestoreErrors(OperationType.LIST, "coupons")

    fun observeOrders(uid: String): Flow<List<Order>> =
        localStore?.observeOrders() ?: db.collection("orders")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: it.statusChangedAtMs }
            }
            .logFirestoreErrors(OperationType.LIST, "orders", uid)

    fun observeOrder(orderId: String): Flow<Order?> =
        localStore?.observeOrder(orderId) ?: db.collection("orders").document(orderId)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(Order::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "orders/$orderId")

    fun observeBookings(uid: String): Flow<List<Booking>> =
        localStore?.observeBookings() ?: db.collection("bookings")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: it.statusChangedAtMs }
            }
            .logFirestoreErrors(OperationType.LIST, "bookings", uid)

    fun observeBooking(bookingId: String): Flow<Booking?> =
        localStore?.observeBooking(bookingId) ?: db.collection("bookings").document(bookingId)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(Booking::class.java, estimate) else null }
            .logFirestoreErrors(OperationType.GET, "bookings/$bookingId")

    fun observeReviewsForTarget(targetId: String): Flow<List<Review>> =
        localStore?.observeReviewsForTarget(targetId) ?: db.collection("reviews")
            .whereEqualTo("published", true)
            .whereEqualTo("targetId", targetId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Review::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reviews")

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        localStore?.observeNotifications() ?: db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, estimate)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications", uid)

    // --- User Profile, Addresses & Favorites ---

    suspend fun ensureUserProfileExists(
        name: String,
        email: String,
        photoUrl: String?,
        phone: String = ""
    ): Result<Unit> = localStore?.ensureUserProfileExists(name, phone) ?: runFirestoreWrite(OperationType.CREATE, "users/${auth?.currentUser?.uid}") {
        val uid = requireUid()
        val cleanPhone = phone.filter { it.isDigit() }.take(10)
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val payload = hashMapOf<String, Any>(
                "uid" to uid,
                "name" to name.take(80),
                "email" to email.take(160),
                "phone" to cleanPhone,
                "profileComplete" to false,
                "favoriteStoreIds" to emptyList<String>(),
                "favoriteItemKeys" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) payload["photoUrl"] = photoUrl.take(600)
            docRef.set(payload).await()
        } else if (cleanPhone.length == 10 && snap.getString("phone").isNullOrBlank()) {
            docRef.update(
                mapOf(
                    "phone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun completeProfileSetup(
        name: String,
        phone: String,
        addressLabel: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String
    ): Result<Unit> = localStore?.completeProfileSetup(name, phone, addressLabel, fullAddress, landmark, city, pincode)
        ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
        val uid = requireUid()
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(20)
        val cleanAddr = fullAddress.trim().take(300)
        val cleanCity = city.trim().take(80)
        val cleanPin = pincode.trim().take(12)
        require(cleanName.length >= 2) { "Enter your full name." }
        require(cleanPhone.filter { it.isDigit() }.length >= 10) { "Enter a valid 10-digit phone number." }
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
                "title" to "Welcome to Quicki, $cleanName!",
                "body" to "Food in 25m, groceries in 12m, and verified home pros. Use FIRST100 on your first order.",
                "type" to "OFFER",
                "referenceId" to "FIRST100",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updateProfileBasic(name: String, phone: String): Result<Unit> =
        localStore?.updateProfileBasic(name, phone) ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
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
        makeDefault: Boolean
    ): Result<Unit> = localStore?.saveAddress(addressId, label, fullAddress, landmark, city, pincode, makeDefault)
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
                    "name" to (auth?.currentUser?.displayName ?: "Quicki User").ifBlank { "Quicki User" }.take(80),
                    "email" to (auth?.currentUser?.email ?: "").take(160),
                    "phone" to "",
                    "profileComplete" to false,
                    "defaultAddressId" to addrRef.id,
                    "defaultAddressText" to formatted,
                    "favoriteStoreIds" to emptyList<String>(),
                    "favoriteItemKeys" to emptyList<String>(),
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
            batch.update(addrRef, updates)
        }
        batch.commit().await()
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> =
        localStore?.deleteAddress(addressId) ?: runFirestoreWrite(OperationType.DELETE, "users/${auth?.currentUser?.uid}/addresses/$addressId") {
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
                            "defaultAddressText" to (nextAddr?.formattedLine ?: ""),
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
            makeDefault = true
        )

    suspend fun toggleFavoriteStore(storeId: String, currentList: List<String>): Result<Unit> =
        localStore?.toggleFavoriteStore(storeId) ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val updated = if (storeId in currentList) currentList - storeId else (currentList + storeId).takeLast(50)
            if (!userSnap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "name" to (auth?.currentUser?.displayName ?: "Quicki User").ifBlank { "Quicki User" }.take(80),
                    "email" to (auth?.currentUser?.email ?: "").take(160),
                    "phone" to "",
                    "profileComplete" to false,
                    "favoriteStoreIds" to updated,
                    "favoriteItemKeys" to emptyList<String>(),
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
        localStore?.toggleFavoriteItem(itemKey) ?: runFirestoreWrite(OperationType.UPDATE, "users/${auth?.currentUser?.uid}") {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val updated = if (itemKey in currentList) currentList - itemKey else (currentList + itemKey).takeLast(100)
            if (!userSnap.exists()) {
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "name" to (auth?.currentUser?.displayName ?: "Quicki User").ifBlank { "Quicki User" }.take(80),
                    "email" to (auth?.currentUser?.email ?: "").take(160),
                    "phone" to "",
                    "profileComplete" to false,
                    "favoriteStoreIds" to emptyList<String>(),
                    "favoriteItemKeys" to updated,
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
        localStore?.markNotificationRead(notificationId) ?: runFirestoreWrite(OperationType.UPDATE, "notifications/$notificationId") {
            requireUid()
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Transactional Order Placement, Cancel & Stock Restore ---

    suspend fun placeOrderTransaction(
        cart: CartState,
        addressText: String,
        paymentMethod: PaymentMethod,
        config: AppConfig
    ): Result<String> = localStore?.placeOrder(cart, addressText, paymentMethod, config)
        ?: runFirestoreWrite(OperationType.WRITE, "orders") {
        val uid = requireUid()
        val storeId = cart.storeId ?: throw IllegalArgumentException("Your cart is empty.")
        require(cart.items.isNotEmpty()) { "Add at least one item to place an order." }
        require(addressText.trim().length >= 4) { "Select a valid delivery address." }

        val newOrderRef = db.collection("orders").document()
        val notifRef = db.collection("notifications").document()
        val otp = generateOtp4()
        val nowMs = System.currentTimeMillis()
        val couponDocRef = cart.appliedCoupon?.id?.takeIf { it.isNotBlank() }?.let {
            db.collection("coupons").document(it)
        }

        // Group required quantities per unique itemId (handles same dish with different add-ons)
        val requiredQtyByItem = cart.items.groupBy { it.itemId }.mapValues { (_, list) ->
            list.sumOf { it.quantity }
        }

        db.runTransaction { txn ->
            val storeSnap = txn.get(db.collection("stores").document(storeId))
            val storeEta = (storeSnap.getLong("etaMinutes") ?: 25L).coerceIn(10L, 120L)
            val storeName = storeSnap.getString("name") ?: cart.storeName

            val itemSnapshots = requiredQtyByItem.keys.associateWith { itemId ->
                val ref = db.collection("stores").document(storeId).collection("items").document(itemId)
                ref to txn.get(ref)
            }

            // Re-read authoritative price & stock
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

            // Re-read coupon if applied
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
            val grandTotal = (computedSubtotal + deliveryFee + platformFee - discount).coerceAtLeast(0L)

            // Decrement stock atomically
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
            txn.set(newOrderRef, orderPayload)

            txn.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Order placed at $storeName",
                    "body" to "Total ₹$grandTotal • Delivery OTP $otp. Track live from Orders.",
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
        localStore?.cancelOrder(order) ?: runFirestoreWrite(OperationType.UPDATE, "orders/${order.id}") {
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
        localStore?.fetchLockedSlots(providerId, dateKey) ?: runFirestoreWrite(OperationType.GET, "slotLocks") {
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
        overrideServicePrice: Long? = null
    ): Result<String> = localStore?.createBooking(
        provider, dateKey, dateLabel, slot, addressText, notes, paymentMethod, config, overrideServicePrice
    )
        ?: runFirestoreWrite(OperationType.WRITE, "bookings") {
        val uid = requireUid()
        require(addressText.trim().length >= 4) { "Select a service address." }
        val slotKey = com.example.core.safeSlotKey(slot)
        val lockId = "${provider.id}_${dateKey}_${slotKey}"
        val lockRef = db.collection("slotLocks").document(lockId)
        val bookingRef = db.collection("bookings").document()
        val notifRef = db.collection("notifications").document()
        val otp = generateOtp4()
        val nowMs = System.currentTimeMillis()
        val estimatedPrice = (overrideServicePrice ?: provider.priceStart).coerceIn(0L, 50000L)
        val visitingFee = provider.visitingFee
        val platformFee = config.platformFee
        val total = visitingFee + estimatedPrice + platformFee

        db.runTransaction { txn ->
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
                "status" to BookingStatus.REQUESTED.name,
                "otp" to otp,
                "statusChangedAtMs" to nowMs,
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.trim().isNotBlank()) bookingPayload["notes"] = notes.trim().take(300)
            txn.set(bookingRef, bookingPayload)

            txn.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "${provider.serviceTypeLabel} requested",
                    "body" to "${provider.name} • $dateLabel at $slot • OTP $otp",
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
        localStore?.cancelBooking(booking) ?: runFirestoreWrite(OperationType.UPDATE, "bookings/${booking.id}") {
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
    ): Result<Unit> = localStore?.submitReview(userName, targetId, targetName, targetType, sourceId, rating, comment)
        ?: runFirestoreWrite(OperationType.WRITE, "reviews") {
        val uid = requireUid()
        val safeRating = rating.coerceIn(1, 5)
        val reviewRef = db.collection("reviews").document()
        val batch = db.batch()
        val reviewData = hashMapOf<String, Any>(
            "userId" to uid,
            "userName" to userName.ifBlank { "Quicki Customer" }.take(80),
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

    // --- Demo Seed Catalog ---

    suspend fun seedDemoData(): Result<Unit> = localStore?.reseedCatalog() ?: runFirestoreWrite(OperationType.WRITE, "seed") {
        requireUid()
        // Batch 1: config, banners, coupons, providers, stores
        val b1 = db.batch()
        b1.set(
            db.collection("config").document("app"),
            mapOf(
                "deliveryFee" to 25L,
                "freeDeliveryAbove" to 299L,
                "platformFee" to 5L,
                "demoMode" to true,
                "latestVersionCode" to 1L,
                "minVersionCode" to 1L,
                "latestVersionName" to "1.0",
                "updateTitle" to "Update Available",
                "updateMessage" to "You're on the latest version of Quicki.",
                "updateUrl" to "",
                "forceUpdate" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        for (banner in QuickiSeedData.banners) {
            b1.set(
                db.collection("banners").document(banner.id),
                mapOf(
                    "title" to banner.title,
                    "subtitle" to banner.subtitle,
                    "ctaLabel" to banner.ctaLabel,
                    "vertical" to banner.vertical.name,
                    "badge" to banner.badge,
                    "imageKey" to banner.imageKey,
                    "accentHex" to banner.accentHex,
                    "couponCode" to banner.couponCode,
                    "sortOrder" to banner.sortOrder.toLong(),
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        for (coupon in QuickiSeedData.coupons) {
            b1.set(
                db.collection("coupons").document(coupon.id),
                mapOf(
                    "code" to coupon.code,
                    "title" to coupon.title,
                    "description" to coupon.description,
                    "discountType" to coupon.discountType,
                    "discountValue" to coupon.discountValue.toLong(),
                    "minOrder" to coupon.minOrder.toLong(),
                    "maxDiscount" to coupon.maxDiscount.toLong(),
                    "category" to coupon.category,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        for (provider in QuickiSeedData.providers) {
            b1.set(
                db.collection("providers").document(provider.id),
                mapOf(
                    "name" to provider.name,
                    "serviceType" to provider.serviceType.name,
                    "serviceTypeLabel" to provider.serviceType.label,
                    "rating" to provider.rating,
                    "reviewCount" to provider.reviewCount.toLong(),
                    "experienceYears" to provider.experienceYears.toLong(),
                    "priceStart" to provider.priceStart.toLong(),
                    "visitingFee" to provider.visitingFee.toLong(),
                    "etaMinutes" to provider.etaMinutes.toLong(),
                    "bio" to provider.bio,
                    "skills" to provider.skills,
                    "verified" to true,
                    "imageKey" to provider.serviceType.name.lowercase(),
                    "accentHex" to provider.accentHex,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        for (store in QuickiSeedData.stores) {
            b1.set(
                db.collection("stores").document(store.id),
                mapOf(
                    "name" to store.name,
                    "vertical" to store.vertical.name,
                    "tagline" to store.tagline,
                    "cuisineOrCategory" to store.cuisineOrCategory,
                    "rating" to store.rating,
                    "reviewCount" to store.reviewCount.toLong(),
                    "etaMinutes" to store.etaMinutes.toLong(),
                    "distanceKm" to store.distanceKm,
                    "costForTwo" to store.costForTwo.toLong(),
                    "vegOnly" to store.vegOnly,
                    "offerBadge" to store.offerBadge,
                    "imageKey" to store.imageKey,
                    "accentHex" to store.accentHex,
                    "address" to store.address,
                    "open" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        b1.commit().await()

        // Batch 2: all 64 store items (8 per store across 8 stores)
        val b2 = db.batch()
        for (store in QuickiSeedData.stores) {
            for (item in store.items) {
                val addOnMaps = item.addOns.map { mapOf("name" to it.name, "price" to it.price.toLong()) }
                b2.set(
                    db.collection("stores").document(store.id).collection("items").document(item.id),
                    mapOf(
                        "storeId" to store.id,
                        "vertical" to store.vertical.name,
                        "name" to item.name,
                        "description" to item.description,
                        "category" to item.category,
                        "unitLabel" to item.unitLabel,
                        "price" to item.price.toLong(),
                        "mrp" to item.mrp.toLong(),
                        "veg" to item.veg,
                        "recommended" to item.recommended,
                        "stock" to item.stock.toLong(),
                        "rating" to item.rating,
                        "imageKey" to item.imageKey,
                        "addOns" to addOnMaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        b2.commit().await()
    }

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
            batch.delete(db.collection("users").document(uid))
            batch.commit().await()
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
