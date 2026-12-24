package com.example.data.repository

import com.example.core.generateOtp4
import com.example.core.safeSlotKey
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.DEFAULT_SERVICE_SLOTS
import com.example.data.model.ItemAddOn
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
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * In-memory local demo store used when a customer signs in via Mobile Number + Dummy OTP
 * without connecting a Google account. Keeps every screen, transaction, stock update,
 * slot lock, review, and 20s demo auto-progression working with zero Firestore errors.
 */
class LocalQuickiStore(
    val uid: String,
    initialPhone: String,
    initialName: String
) {
    private val cleanPhone = initialPhone.filter { it.isDigit() }.take(10)
    private val nowTs: () -> Timestamp = { Timestamp.now() }

    private val _config = MutableStateFlow(
        AppConfig(
            deliveryFee = 25L,
            freeDeliveryAbove = 299L,
            platformFee = 5L,
            demoMode = true,
            latestVersionCode = 1L,
            minVersionCode = 1L,
            latestVersionName = "1.0",
            updateTitle = "Update Available",
            updateMessage = "You're on the latest version of Quicki.",
            updateUrl = "",
            forceUpdate = false,
            updatedAt = nowTs()
        )
    )

    private val _profile = MutableStateFlow<UserProfile?>(
        UserProfile(
            id = uid,
            uid = uid,
            name = initialName.trim().ifBlank { "Quicki Customer" },
            email = "Mobile Demo (+91 $cleanPhone)",
            phone = cleanPhone,
            profileComplete = false,
            createdAt = nowTs(),
            updatedAt = nowTs()
        )
    )

    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    private val _stores = MutableStateFlow(seedStores())
    private val _itemsByStore = MutableStateFlow(seedStoreItems())
    private val _providers = MutableStateFlow(seedProviders())
    private val _banners = MutableStateFlow(seedBanners())
    private val _coupons = MutableStateFlow(seedCoupons())
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    private val _slotLocks = MutableStateFlow<Map<String, SlotLock>>(emptyMap())
    private val _reviews = MutableStateFlow<List<Review>>(emptyList())
    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())

    fun observeConfig(): Flow<AppConfig> = _config.asStateFlow()
    fun observeUserProfile(): Flow<UserProfile?> = _profile.asStateFlow()
    fun observeAddresses(): Flow<List<Address>> = _addresses.asStateFlow()
    fun observeStores(): Flow<List<Store>> = _stores.asStateFlow()
    fun observeStoreItems(storeId: String): Flow<List<StoreItem>> =
        _itemsByStore.map { it[storeId].orEmpty() }
    fun observeProviders(): Flow<List<ServiceProvider>> = _providers.asStateFlow()
    fun observeBanners(): Flow<List<Banner>> = _banners.asStateFlow()
    fun observeCoupons(): Flow<List<Coupon>> = _coupons.asStateFlow()
    fun observeOrders(): Flow<List<Order>> =
        _orders.map { list -> list.sortedByDescending { it.statusChangedAtMs } }
    fun observeOrder(orderId: String): Flow<Order?> =
        _orders.map { list -> list.find { it.id == orderId } }
    fun observeBookings(): Flow<List<Booking>> =
        _bookings.map { list -> list.sortedByDescending { it.statusChangedAtMs } }
    fun observeBooking(bookingId: String): Flow<Booking?> =
        _bookings.map { list -> list.find { it.id == bookingId } }
    fun observeReviewsForTarget(targetId: String): Flow<List<Review>> =
        _reviews.map { list ->
            list.filter { it.published && it.targetId == targetId }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
    fun observeNotifications(): Flow<List<AppNotification>> =
        _notifications.map { list ->
            list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun ensureUserProfileExists(name: String, phone: String): Result<Unit> {
        _profile.update { current ->
            current ?: UserProfile(
                id = uid,
                uid = uid,
                name = name.ifBlank { "Quicki Customer" }.take(80),
                email = "Mobile Demo (+91 ${phone.ifBlank { cleanPhone }})",
                phone = phone.ifBlank { cleanPhone }.filter { it.isDigit() }.take(10),
                profileComplete = false,
                createdAt = nowTs(),
                updatedAt = nowTs()
            )
        }
        return Result.success(Unit)
    }

    fun completeProfileSetup(
        name: String,
        phone: String,
        addressLabel: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String
    ): Result<Unit> = runCatching {
        val cleanName = name.trim().take(80)
        val cleanPh = phone.filter { it.isDigit() }.take(10)
        val cleanAddr = fullAddress.trim().take(300)
        val cleanCity = city.trim().take(80)
        val cleanPin = pincode.trim().take(12)
        require(cleanName.length >= 2) { "Enter your full name." }
        require(cleanPh.length >= 10) { "Enter a valid 10-digit phone number." }
        require(cleanAddr.length >= 4) { "Enter your street or flat address." }
        require(cleanCity.length >= 2) { "Enter your city." }
        require(cleanPin.length >= 4) { "Enter a valid pincode." }

        val addrId = "addr_${UUID.randomUUID().toString().take(8)}"
        val validLabel = if (addressLabel in listOf("Home", "Work", "Other")) addressLabel else "Home"
        val newAddr = Address(
            id = addrId,
            label = validLabel,
            fullAddress = cleanAddr,
            landmark = landmark.trim().ifBlank { null },
            city = cleanCity,
            pincode = cleanPin,
            defaultAddress = true,
            createdAt = nowTs(),
            updatedAt = nowTs()
        )
        _addresses.value = listOf(newAddr)
        _profile.update { current ->
            (current ?: UserProfile(id = uid, uid = uid)).copy(
                name = cleanName,
                phone = cleanPh,
                profileComplete = true,
                defaultAddressId = addrId,
                defaultAddressText = newAddr.formattedLine,
                updatedAt = nowTs()
            )
        }
        addNotification(
            title = "Welcome to Quicki!",
            body = "Signed in with +91 $cleanPh (Demo OTP). Enjoy food, groceries & home services.",
            type = "SYSTEM"
        )
    }

    fun updateProfileBasic(name: String, phone: String): Result<Unit> = runCatching {
        require(name.trim().length >= 2) { "Name must be at least 2 characters." }
        require(phone.filter { it.isDigit() }.length >= 10) { "Enter a valid phone number." }
        _profile.update { current ->
            current?.copy(
                name = name.trim().take(80),
                phone = phone.filter { it.isDigit() }.take(10),
                updatedAt = nowTs()
            )
        }
    }

    fun saveAddress(
        addressId: String?,
        label: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String,
        makeDefault: Boolean
    ): Result<Unit> = runCatching {
        val cleanAddr = fullAddress.trim().take(300)
        val cleanCity = city.trim().take(80)
        val cleanPin = pincode.trim().take(12)
        val validLabel = if (label in listOf("Home", "Work", "Other")) label else "Home"
        require(cleanAddr.length >= 4) { "Enter a complete address." }
        require(cleanCity.length >= 2) { "Enter your city." }
        require(cleanPin.length >= 4) { "Enter a valid pincode." }

        val id = addressId?.takeIf { it.isNotBlank() } ?: "addr_${UUID.randomUUID().toString().take(8)}"
        val existing = _addresses.value.find { it.id == id }
        val updatedAddr = Address(
            id = id,
            label = validLabel,
            fullAddress = cleanAddr,
            landmark = landmark.trim().ifBlank { null },
            city = cleanCity,
            pincode = cleanPin,
            defaultAddress = makeDefault || _addresses.value.isEmpty(),
            createdAt = existing?.createdAt ?: nowTs(),
            updatedAt = nowTs()
        )
        _addresses.update { list ->
            val without = list.filterNot { it.id == id }.map {
                if (updatedAddr.defaultAddress) it.copy(defaultAddress = false) else it
            }
            listOf(updatedAddr) + without
        }
        if (updatedAddr.defaultAddress) {
            _profile.update {
                it?.copy(
                    defaultAddressId = id,
                    defaultAddressText = updatedAddr.formattedLine,
                    updatedAt = nowTs()
                )
            }
        }
    }

    fun deleteAddress(addressId: String): Result<Unit> {
        _addresses.update { it.filterNot { addr -> addr.id == addressId } }
        return Result.success(Unit)
    }

    fun toggleFavoriteStore(storeId: String): Result<Unit> {
        _profile.update { current ->
            val list = current?.favoriteStoreIds.orEmpty()
            val updated = if (storeId in list) list - storeId else (list + storeId).takeLast(50)
            current?.copy(favoriteStoreIds = updated, updatedAt = nowTs())
        }
        return Result.success(Unit)
    }

    fun toggleFavoriteItem(itemKey: String): Result<Unit> {
        _profile.update { current ->
            val list = current?.favoriteItemKeys.orEmpty()
            val updated = if (itemKey in list) list - itemKey else (list + itemKey).takeLast(100)
            current?.copy(favoriteItemKeys = updated, updatedAt = nowTs())
        }
        return Result.success(Unit)
    }

    fun markNotificationRead(notificationId: String): Result<Unit> {
        _notifications.update { list ->
            list.map { if (it.id == notificationId) it.copy(read = true, updatedAt = nowTs()) else it }
        }
        return Result.success(Unit)
    }

    fun placeOrder(
        cart: CartState,
        addressText: String,
        paymentMethod: PaymentMethod,
        config: AppConfig
    ): Result<String> = runCatching {
        val storeId = cart.storeId ?: throw IllegalArgumentException("Your cart is empty.")
        require(cart.items.isNotEmpty()) { "Add at least one item to place an order." }
        require(addressText.trim().length >= 4) { "Select a valid delivery address." }

        val store = _stores.value.find { it.id == storeId }
        val storeItems = _itemsByStore.value[storeId].orEmpty().toMutableList()

        val requiredByItem = cart.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        requiredByItem.forEach { (itemId, qty) ->
            val item = storeItems.find { it.id == itemId }
                ?: throw IllegalStateException("One item is no longer available.")
            if (item.stock < qty) {
                throw IllegalStateException("Only ${item.stock} left for ${item.name}.")
            }
        }

        // Decrement stock
        val updatedItems = storeItems.map { item ->
            val used = requiredByItem[item.id] ?: 0
            if (used > 0) item.copy(stock = (item.stock - used).coerceAtLeast(0L), updatedAt = nowTs()) else item
        }
        _itemsByStore.update { it + (storeId to updatedItems) }

        val lines = cart.items.map { ci ->
            OrderLineItem(
                itemId = ci.itemId,
                name = ci.name,
                quantity = ci.quantity.toLong(),
                unitPrice = ci.unitPrice.toLong(),
                addOnTotal = ci.addOnTotal.toLong(),
                addOnNames = ci.selectedAddOns,
                veg = ci.veg,
                unitLabel = ci.unitLabel
            )
        }
        val subtotal = lines.sumOf { (it.unitPrice + it.addOnTotal) * it.quantity }
        val deliveryFee = if (subtotal >= config.freeDeliveryAbove) 0L else config.deliveryFee
        val platformFee = config.platformFee
        val discount = cart.appliedCoupon?.computeDiscount(subtotal.toInt(), cart.vertical.name)?.toLong() ?: 0L
        val total = (subtotal + deliveryFee + platformFee - discount).coerceAtLeast(0L)
        val otp = generateOtp4()
        val nowMs = System.currentTimeMillis()
        val orderId = "ord_${UUID.randomUUID().toString().take(8)}"

        val order = Order(
            id = orderId,
            userId = uid,
            storeId = storeId,
            storeName = store?.name ?: cart.storeName,
            vertical = cart.vertical.name,
            items = lines,
            subtotal = subtotal,
            deliveryFee = deliveryFee,
            platformFee = platformFee,
            discount = discount,
            couponCode = cart.appliedCoupon?.code?.takeIf { discount > 0 },
            total = total,
            addressText = addressText.trim().take(350),
            paymentMethod = paymentMethod.name,
            status = OrderStatus.PLACED.name,
            deliveryOtp = otp,
            etaMinutes = store?.etaMinutes ?: 25L,
            statusChangedAtMs = nowMs,
            reviewed = false,
            createdAt = nowTs(),
            updatedAt = nowTs()
        )
        _orders.update { listOf(order) + it }
        addNotification(
            title = "Order placed at ${order.storeName}",
            body = "Total ₹$total • Delivery OTP $otp",
            type = "ORDER",
            referenceId = orderId
        )
        orderId
    }

    fun cancelOrder(order: Order): Result<Unit> = runCatching {
        val current = _orders.value.find { it.id == order.id } ?: error("Order not found.")
        if (current.status != OrderStatus.PLACED.name) {
            throw IllegalStateException("Orders can only be cancelled while status is Placed.")
        }
        // Restore stock
        val restoreByItem = current.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        _itemsByStore.update { map ->
            val storeItems = map[current.storeId].orEmpty().map { item ->
                val addBack = restoreByItem[item.id] ?: 0L
                if (addBack > 0) item.copy(stock = item.stock + addBack, updatedAt = nowTs()) else item
            }
            map + (current.storeId to storeItems)
        }
        _orders.update { list ->
            list.map {
                if (it.id == order.id) {
                    it.copy(
                        status = OrderStatus.CANCELLED.name,
                        statusChangedAtMs = System.currentTimeMillis(),
                        updatedAt = nowTs()
                    )
                } else it
            }
        }
        addNotification(
            title = "Order cancelled",
            body = "Your order from ${order.storeName} was cancelled and stock restored.",
            type = "ORDER",
            referenceId = order.id
        )
    }

    fun advanceOrderDemoStatus(order: Order, nextStatus: OrderStatus): Result<Unit> {
        val etaAfter = when (nextStatus) {
            OrderStatus.ACCEPTED -> (order.etaMinutes - 4L).coerceAtLeast(12L)
            OrderStatus.PREPARING -> (order.etaMinutes - 8L).coerceAtLeast(8L)
            OrderStatus.PICKED_UP -> 6L
            OrderStatus.DELIVERED -> 0L
            else -> order.etaMinutes
        }
        _orders.update { list ->
            list.map {
                if (it.id == order.id) {
                    it.copy(
                        status = nextStatus.name,
                        etaMinutes = etaAfter,
                        statusChangedAtMs = System.currentTimeMillis(),
                        updatedAt = nowTs()
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    fun fetchLockedSlots(providerId: String, dateKey: String): Result<Set<String>> {
        val locked = DEFAULT_SERVICE_SLOTS.filter { slot ->
            val lockId = "${providerId}_${dateKey}_${safeSlotKey(slot)}"
            _slotLocks.value[lockId]?.locked == true
        }.toSet()
        return Result.success(locked)
    }

    fun createBooking(
        provider: ServiceProvider,
        dateKey: String,
        dateLabel: String,
        slot: String,
        addressText: String,
        notes: String,
        paymentMethod: PaymentMethod,
        config: AppConfig
    ): Result<String> = runCatching {
        require(addressText.trim().length >= 4) { "Select a service address." }
        val slotKey = safeSlotKey(slot)
        val lockId = "${provider.id}_${dateKey}_${slotKey}"
        if (_slotLocks.value[lockId]?.locked == true) {
            throw IllegalStateException("This slot was just booked. Please pick another time.")
        }
        val bookingId = "book_${UUID.randomUUID().toString().take(8)}"
        val otp = generateOtp4()
        val nowMs = System.currentTimeMillis()
        val total = provider.visitingFee + provider.priceStart + config.platformFee

        _slotLocks.update {
            it + (lockId to SlotLock(
                id = lockId,
                userId = uid,
                providerId = provider.id,
                dateKey = dateKey,
                slot = slot,
                bookingId = bookingId,
                locked = true,
                updatedAt = nowTs()
            ))
        }
        val booking = Booking(
            id = bookingId,
            userId = uid,
            providerId = provider.id,
            providerName = provider.name,
            serviceType = provider.serviceType,
            serviceTypeLabel = provider.serviceTypeLabel,
            dateKey = dateKey,
            dateLabel = dateLabel,
            slot = slot,
            slotKey = slotKey,
            slotLockId = lockId,
            addressText = addressText.trim().take(350),
            notes = notes.trim().ifBlank { null },
            visitingFee = provider.visitingFee,
            estimatedPrice = provider.priceStart,
            platformFee = config.platformFee,
            total = total,
            paymentMethod = paymentMethod.name,
            status = BookingStatus.REQUESTED.name,
            otp = otp,
            statusChangedAtMs = nowMs,
            reviewed = false,
            createdAt = nowTs(),
            updatedAt = nowTs()
        )
        _bookings.update { listOf(booking) + it }
        addNotification(
            title = "${provider.serviceTypeLabel} requested",
            body = "${provider.name} • $dateLabel at $slot • OTP $otp",
            type = "BOOKING",
            referenceId = bookingId
        )
        bookingId
    }

    fun cancelBooking(booking: Booking): Result<Unit> = runCatching {
        val current = _bookings.value.find { it.id == booking.id } ?: error("Booking not found.")
        if (current.status != BookingStatus.REQUESTED.name && current.status != BookingStatus.CONFIRMED.name) {
            throw IllegalStateException("This booking can no longer be cancelled.")
        }
        _slotLocks.update { map ->
            val lock = map[current.slotLockId]
            if (lock != null) map + (current.slotLockId to lock.copy(locked = false, bookingId = "", updatedAt = nowTs())) else map
        }
        _bookings.update { list ->
            list.map {
                if (it.id == booking.id) {
                    it.copy(
                        status = BookingStatus.CANCELLED.name,
                        statusChangedAtMs = System.currentTimeMillis(),
                        updatedAt = nowTs()
                    )
                } else it
            }
        }
        addNotification(
            title = "Booking cancelled",
            body = "Slot ${booking.slot} with ${booking.providerName} has been released.",
            type = "BOOKING",
            referenceId = booking.id
        )
    }

    fun advanceBookingDemoStatus(booking: Booking, nextStatus: BookingStatus): Result<Unit> {
        _bookings.update { list ->
            list.map {
                if (it.id == booking.id) {
                    it.copy(
                        status = nextStatus.name,
                        statusChangedAtMs = System.currentTimeMillis(),
                        updatedAt = nowTs()
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    fun submitReview(
        userName: String,
        targetId: String,
        targetName: String,
        targetType: String,
        sourceId: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val safeRating = rating.coerceIn(1, 5).toLong()
        val review = Review(
            id = "rev_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            userName = userName.ifBlank { "Quicki Customer" }.take(80),
            targetId = targetId,
            targetName = targetName.take(120),
            targetType = targetType,
            sourceId = sourceId,
            rating = safeRating,
            comment = comment.trim().ifBlank { null },
            published = true,
            createdAt = nowTs()
        )
        _reviews.update { listOf(review) + it }
        if (targetType == "BOOKING") {
            _bookings.update { list ->
                list.map { if (it.id == sourceId) it.copy(reviewed = true, userRating = safeRating, updatedAt = nowTs()) else it }
            }
        } else {
            _orders.update { list ->
                list.map { if (it.id == sourceId) it.copy(reviewed = true, userRating = safeRating, updatedAt = nowTs()) else it }
            }
        }
        return Result.success(Unit)
    }

    fun reseedCatalog(): Result<Unit> {
        _stores.value = seedStores()
        _itemsByStore.value = seedStoreItems()
        _providers.value = seedProviders()
        _banners.value = seedBanners()
        _coupons.value = seedCoupons()
        return Result.success(Unit)
    }

    fun clearAllUserData(): Result<Unit> {
        _addresses.value = emptyList()
        _orders.value = emptyList()
        _bookings.value = emptyList()
        _slotLocks.value = emptyMap()
        _reviews.value = emptyList()
        _notifications.value = emptyList()
        _profile.value = null
        return Result.success(Unit)
    }

    private fun addNotification(title: String, body: String, type: String, referenceId: String? = null) {
        val notif = AppNotification(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            title = title,
            body = body,
            type = type,
            referenceId = referenceId,
            read = false,
            createdAt = nowTs(),
            updatedAt = nowTs()
        )
        _notifications.update { listOf(notif) + it }
    }

    private fun seedStores(): List<Store> = QuickiSeedData.stores.map { s ->
        Store(
            id = s.id,
            name = s.name,
            vertical = s.vertical.name,
            tagline = s.tagline,
            cuisineOrCategory = s.cuisineOrCategory,
            rating = s.rating,
            reviewCount = s.reviewCount.toLong(),
            etaMinutes = s.etaMinutes.toLong(),
            distanceKm = s.distanceKm,
            costForTwo = s.costForTwo.toLong(),
            vegOnly = s.vegOnly,
            offerBadge = s.offerBadge,
            imageKey = s.imageKey,
            accentHex = s.accentHex,
            address = s.address,
            open = true,
            updatedAt = nowTs()
        )
    }

    private fun seedStoreItems(): Map<String, List<StoreItem>> = QuickiSeedData.stores.associate { s ->
        s.id to s.items.map { item ->
            StoreItem(
                id = item.id,
                storeId = s.id,
                vertical = s.vertical.name,
                name = item.name,
                description = item.description,
                category = item.category,
                unitLabel = item.unitLabel,
                price = item.price.toLong(),
                mrp = item.mrp.toLong(),
                veg = item.veg,
                recommended = item.recommended,
                stock = item.stock.toLong(),
                rating = item.rating,
                imageKey = item.imageKey,
                addOns = item.addOns.map { ItemAddOn(it.name, it.price.toLong()) },
                updatedAt = nowTs()
            )
        }
    }

    private fun seedProviders(): List<ServiceProvider> = QuickiSeedData.providers.map { p ->
        ServiceProvider(
            id = p.id,
            name = p.name,
            serviceType = p.serviceType.name,
            serviceTypeLabel = p.serviceType.label,
            rating = p.rating,
            reviewCount = p.reviewCount.toLong(),
            experienceYears = p.experienceYears.toLong(),
            priceStart = p.priceStart.toLong(),
            visitingFee = p.visitingFee.toLong(),
            etaMinutes = p.etaMinutes.toLong(),
            bio = p.bio,
            skills = p.skills,
            verified = true,
            imageKey = p.serviceType.name.lowercase(),
            accentHex = p.accentHex,
            updatedAt = nowTs()
        )
    }

    private fun seedBanners(): List<Banner> = QuickiSeedData.banners.map { b ->
        Banner(
            id = b.id,
            title = b.title,
            subtitle = b.subtitle,
            ctaLabel = b.ctaLabel,
            vertical = b.vertical.name,
            badge = b.badge,
            imageKey = b.imageKey,
            accentHex = b.accentHex,
            couponCode = b.couponCode,
            sortOrder = b.sortOrder.toLong(),
            active = true,
            updatedAt = nowTs()
        )
    }

    private fun seedCoupons(): List<Coupon> = QuickiSeedData.coupons.map { c ->
        Coupon(
            id = c.id,
            code = c.code,
            title = c.title,
            description = c.description,
            discountType = c.discountType,
            discountValue = c.discountValue.toLong(),
            minOrder = c.minOrder.toLong(),
            maxDiscount = c.maxDiscount.toLong(),
            category = c.category,
            active = true,
            updatedAt = nowTs()
        )
    }
}
