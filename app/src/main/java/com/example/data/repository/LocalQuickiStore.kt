package com.example.data.repository

import com.example.core.buildReferralCode
import com.example.core.generateOtp4
import com.example.core.safeSlotKey
import com.example.core.todayDateKey
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CartState
import com.example.data.model.CoinTransaction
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
import com.example.data.model.WalletTransaction
import com.example.data.seed.QuickiSeedData
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class LocalMigrationSnapshot(
    val profile: UserProfile?,
    val addresses: List<Address>,
    val orders: List<Order>,
    val bookings: List<Booking>,
    val notifications: List<AppNotification>
) {
    val hasUserData: Boolean
        get() = (profile?.profileComplete == true) ||
            addresses.isNotEmpty() ||
            orders.isNotEmpty() ||
            bookings.isNotEmpty() ||
            (profile?.favoriteStoreIds?.isNotEmpty() == true) ||
            (profile?.favoriteItemKeys?.isNotEmpty() == true)
}

/**
 * Durable local database store used when signed in with Mobile Number + Dummy OTP.
 * Persists every profile, address, favourite, order, booking, slot lock, review,
 * notification, and item stock adjustment atomically to a JSON file in app storage.
 */
class LocalQuickiStore(
    val uid: String,
    initialPhone: String,
    initialName: String,
    private val storageDir: File? = null
) {
    private val cleanPhone = initialPhone.filter { it.isDigit() }.take(10)
    private val nowTs: () -> Timestamp = { Timestamp.now() }
    private val ioLock = Any()
    private val saveScheduled = AtomicBoolean(false)
    private val dbFile: File? = storageDir?.let { dir ->
        val safeName = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        File(dir, "quicki_local_db_$safeName.json")
    }

    private companion object {
        val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "quicki-local-io").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
            }
        }
    }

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
            email = "Mobile (+91 $cleanPhone)",
            phone = cleanPhone,
            profileComplete = false,
            coinsBalance = 50L,
            referralCode = buildReferralCode(uid),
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
    private val _coinTransactions = MutableStateFlow(
        listOf(
            CoinTransaction(
                id = "tx_welcome_${uid.takeLast(6)}",
                userId = uid,
                title = "Welcome Bonus • Quicki Coins",
                amount = 50L,
                type = "WELCOME",
                createdAt = nowTs()
            )
        )
    )
    private val _walletTransactions = MutableStateFlow<List<WalletTransaction>>(emptyList())

    init {
        loadFromDisk()
    }

    fun exportSnapshot(): LocalMigrationSnapshot = LocalMigrationSnapshot(
        profile = _profile.value,
        addresses = _addresses.value,
        orders = _orders.value,
        bookings = _bookings.value,
        notifications = _notifications.value
    )

    fun observeConfig(): Flow<AppConfig> = _config.asStateFlow()
    fun observeUserProfile(): Flow<UserProfile?> = _profile.asStateFlow()
    fun observeAddresses(): Flow<List<Address>> = _addresses.asStateFlow()
    fun observeStores(): Flow<List<Store>> = _stores.asStateFlow()
    fun observeStoreItems(storeId: String): Flow<List<StoreItem>> =
        _itemsByStore.map { it[storeId].orEmpty() }
    fun observeAllStoreItems(): Flow<List<StoreItem>> =
        _itemsByStore.map { it.values.flatten() }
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
    fun observeCoinTransactions(): Flow<List<CoinTransaction>> =
        _coinTransactions.map { list ->
            list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
    fun observeWalletTransactions(): Flow<List<WalletTransaction>> =
        _walletTransactions.map { list ->
            list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun ensureUserProfileExists(name: String, phone: String): Result<Unit> {
        _profile.update { current ->
            (current ?: UserProfile(
                id = uid,
                uid = uid,
                name = name.ifBlank { "Quicki Customer" }.take(80),
                email = "Mobile (+91 ${phone.ifBlank { cleanPhone }})",
                phone = phone.ifBlank { cleanPhone }.filter { it.isDigit() }.take(10),
                profileComplete = false,
                coinsBalance = 50L,
                referralCode = buildReferralCode(uid),
                createdAt = nowTs(),
                updatedAt = nowTs()
            )).let { prof ->
                if (prof.referralCode.isBlank()) prof.copy(referralCode = buildReferralCode(uid)) else prof
            }
        }
        saveToDisk()
        return Result.success(Unit)
    }

    fun claimDailyCheckIn(): Result<Long> = runCatching {
        val today = todayDateKey()
        val current = _profile.value ?: error("Profile unavailable.")
        if (current.lastCheckInDate == today) {
            throw IllegalStateException("You already claimed today's +20 coins check-in bonus!")
        }
        val reward = 20L
        _profile.update {
            it?.copy(
                coinsBalance = it.coinsBalance + reward,
                lastCheckInDate = today,
                updatedAt = nowTs()
            )
        }
        addCoinTransaction(
            title = "Daily Check-In Bonus ($today)",
            amount = reward,
            type = "CHECK_IN",
            referenceId = today
        )
        saveToDisk()
        reward
    }

    fun applyReferralCode(rawCode: String): Result<Long> = runCatching {
        val clean = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        require(clean.length >= 6) { "Enter a valid referral code (at least 6 characters)." }
        val current = _profile.value ?: error("Profile unavailable.")
        val myCode = current.referralCode.ifBlank { buildReferralCode(uid) }
        require(!clean.equals(myCode, ignoreCase = true)) { "You cannot apply your own referral code." }
        require(current.referredBy.isNullOrBlank()) { "Referral bonus already claimed (${current.referredBy})." }
        val reward = 100L
        _profile.update {
            it?.copy(
                coinsBalance = it.coinsBalance + reward,
                referredBy = clean,
                updatedAt = nowTs()
            )
        }
        addCoinTransaction(
            title = "Referral Welcome Bonus ($clean)",
            amount = reward,
            type = "REFERRAL",
            referenceId = clean
        )
        addNotification(
            title = "+100 Quicki Coins Credited!",
            body = "Referral code $clean applied. Use coins at checkout for instant savings.",
            type = "OFFER"
        )
        saveToDisk()
        reward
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
            body = "Signed in with +91 $cleanPh. Enjoy food in 25m & groceries in 12m.",
            type = "SYSTEM"
        )
        saveToDisk()
    }

    fun updateProfileBasic(name: String, phone: String): Result<Unit> = runCatching {
        val cleanName = name.trim().take(80)
        val cleanPh = phone.filter { it.isDigit() }.take(10)
        require(cleanName.length >= 2) { "Name must be at least 2 characters." }
        require(cleanPh.length >= 10) { "Enter a valid 10-digit phone number." }
        _profile.update { current ->
            (current ?: UserProfile(id = uid, uid = uid, profileComplete = true)).copy(
                name = cleanName,
                phone = cleanPh,
                email = "Mobile (+91 $cleanPh)",
                updatedAt = nowTs()
            )
        }
        saveToDisk()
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
        val shouldDefault = makeDefault || _addresses.value.isEmpty()
        val updatedAddr = Address(
            id = id,
            label = validLabel,
            fullAddress = cleanAddr,
            landmark = landmark.trim().ifBlank { null },
            city = cleanCity,
            pincode = cleanPin,
            defaultAddress = shouldDefault,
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
        saveToDisk()
    }

    fun deleteAddress(addressId: String): Result<Unit> {
        val wasDefault = _addresses.value.find { it.id == addressId }?.defaultAddress == true ||
            _profile.value?.defaultAddressId == addressId
        val remaining = _addresses.value.filterNot { it.id == addressId }
        val nextDefault = if (wasDefault) remaining.firstOrNull() else remaining.find { it.defaultAddress }
        val updatedRemaining = remaining.map { addr ->
            if (nextDefault != null && addr.id == nextDefault.id) addr.copy(defaultAddress = true)
            else addr
        }
        _addresses.value = updatedRemaining
        if (wasDefault) {
            _profile.update {
                it?.copy(
                    defaultAddressId = nextDefault?.id,
                    defaultAddressText = nextDefault?.formattedLine,
                    updatedAt = nowTs()
                )
            }
        }
        saveToDisk()
        return Result.success(Unit)
    }

    fun toggleFavoriteStore(storeId: String): Result<Unit> {
        _profile.update { current ->
            val base = current ?: UserProfile(id = uid, uid = uid, profileComplete = true)
            val list = base.favoriteStoreIds
            val updated = if (storeId in list) list - storeId else (list + storeId).takeLast(50)
            base.copy(favoriteStoreIds = updated, updatedAt = nowTs())
        }
        saveToDisk()
        return Result.success(Unit)
    }

    fun toggleFavoriteItem(itemKey: String): Result<Unit> {
        _profile.update { current ->
            val base = current ?: UserProfile(id = uid, uid = uid, profileComplete = true)
            val list = base.favoriteItemKeys
            val updated = if (itemKey in list) list - itemKey else (list + itemKey).takeLast(100)
            base.copy(favoriteItemKeys = updated, updatedAt = nowTs())
        }
        saveToDisk()
        return Result.success(Unit)
    }

    fun markNotificationRead(notificationId: String): Result<Unit> {
        _notifications.update { list ->
            list.map { if (it.id == notificationId) it.copy(read = true, updatedAt = nowTs()) else it }
        }
        saveToDisk()
        return Result.success(Unit)
    }

    fun placeOrder(
        cart: CartState,
        addressText: String,
        paymentMethod: PaymentMethod,
        config: AppConfig,
        paymentStatus: String = "PENDING",
        paymentId: String? = null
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
        val availableCoins = _profile.value?.coinsBalance ?: 0L
        val coinDiscount = cart.coinDiscount(config, availableCoins).toLong()
        val total = (subtotal + deliveryFee + platformFee - discount - coinDiscount).coerceAtLeast(0L)
        val coinsEarned = ((total * 5L) / 100L).coerceAtLeast(10L)
        val otp = generateOtp4()
        val nowMs = System.currentTimeMillis()
        val orderId = "ord_${UUID.randomUUID().toString().take(8)}"

        val currentWallet = _profile.value?.walletBalance ?: 0L
        if (paymentMethod == PaymentMethod.WALLET && currentWallet < total) {
            error("Insufficient Quicki Wallet balance (₹$currentWallet available, need ₹$total).")
        }
        val nextWallet = if (paymentMethod == PaymentMethod.WALLET) currentWallet - total else currentWallet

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
            coinsRedeemed = coinDiscount,
            coinDiscount = coinDiscount,
            coinsEarned = coinsEarned,
            paymentStatus = when {
                paymentMethod == PaymentMethod.WALLET -> "PAID"
                paymentMethod == PaymentMethod.RAZORPAY && paymentStatus == "PAID" -> "PAID"
                else -> paymentStatus
            },
            paymentId = if (paymentMethod == PaymentMethod.WALLET) "wallet_$orderId" else paymentId,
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
        _profile.update { p ->
            p?.copy(
                coinsBalance = (availableCoins - coinDiscount + coinsEarned).coerceAtLeast(0L),
                walletBalance = nextWallet,
                updatedAt = nowTs()
            )
        }
        if (paymentMethod == PaymentMethod.WALLET) {
            addWalletTransaction(
                title = "Paid for ${order.storeName}",
                amount = -total,
                type = "DEBIT",
                paymentMethod = "WALLET",
                paymentId = "wallet_$orderId",
                referenceId = orderId
            )
        }
        if (coinDiscount > 0L) {
            addCoinTransaction(
                title = "Redeemed on ${order.storeName}",
                amount = -coinDiscount,
                type = "REDEEM",
                referenceId = orderId
            )
        }
        addCoinTransaction(
            title = "Order Cashback • ${order.storeName}",
            amount = coinsEarned,
            type = "EARN",
            referenceId = orderId
        )
        addNotification(
            title = "Order placed at ${order.storeName}",
            body = "Total ₹$total • Earned +$coinsEarned Coins • OTP $otp",
            type = "ORDER",
            referenceId = orderId
        )
        saveToDisk()
        orderId
    }

    fun cancelOrder(order: Order): Result<Unit> = runCatching {
        val current = _orders.value.find { it.id == order.id } ?: error("Order not found.")
        if (current.status != OrderStatus.PLACED.name) {
            throw IllegalStateException("Orders can only be cancelled while status is Placed.")
        }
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
        saveToDisk()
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
        saveToDisk()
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
        config: AppConfig,
        overrideServicePrice: Long? = null,
        paymentStatus: String = "PENDING",
        paymentId: String? = null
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
        val estimatedPrice = (overrideServicePrice ?: provider.priceStart).coerceIn(0L, 50000L)
        val total = provider.visitingFee + estimatedPrice + config.platformFee
        val coinsEarned = 25L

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
            estimatedPrice = estimatedPrice,
            platformFee = config.platformFee,
            total = total,
            paymentMethod = paymentMethod.name,
            coinsEarned = coinsEarned,
            paymentStatus = when {
                paymentMethod == PaymentMethod.WALLET -> "PAID"
                paymentMethod == PaymentMethod.RAZORPAY && paymentStatus == "PAID" -> "PAID"
                else -> paymentStatus
            },
            paymentId = if (paymentMethod == PaymentMethod.WALLET) "wallet_$bookingId" else paymentId,
            status = BookingStatus.REQUESTED.name,
            otp = otp,
            statusChangedAtMs = nowMs,
            reviewed = false,
            createdAt = nowTs(),
            updatedAt = nowTs()
        )
        val currentWallet = _profile.value?.walletBalance ?: 0L
        if (paymentMethod == PaymentMethod.WALLET && currentWallet < total) {
            error("Insufficient Quicki Wallet balance (₹$currentWallet available, need ₹$total).")
        }
        val nextWallet = if (paymentMethod == PaymentMethod.WALLET) currentWallet - total else currentWallet
        _bookings.update { listOf(booking) + it }
        _profile.update { p ->
            p?.copy(
                coinsBalance = p.coinsBalance + coinsEarned,
                walletBalance = nextWallet,
                updatedAt = nowTs()
            )
        }
        if (paymentMethod == PaymentMethod.WALLET) {
            addWalletTransaction(
                title = "Paid for ${provider.serviceTypeLabel} (${provider.name})",
                amount = -total,
                type = "DEBIT",
                paymentMethod = "WALLET",
                paymentId = "wallet_$bookingId",
                referenceId = bookingId
            )
        }
        addCoinTransaction(
            title = "Service Booking Reward • ${provider.name}",
            amount = coinsEarned,
            type = "EARN",
            referenceId = bookingId
        )
        addNotification(
            title = "${provider.serviceTypeLabel} requested",
            body = "${provider.name} • Earned +$coinsEarned Coins • $dateLabel at $slot",
            type = "BOOKING",
            referenceId = bookingId
        )
        saveToDisk()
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
        saveToDisk()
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
        saveToDisk()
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
        saveToDisk()
        return Result.success(Unit)
    }

    fun reseedCatalog(): Result<Unit> {
        _stores.value = seedStores()
        _itemsByStore.value = seedStoreItems()
        _providers.value = seedProviders()
        _banners.value = seedBanners()
        _coupons.value = seedCoupons()
        saveToDisk()
        return Result.success(Unit)
    }

    fun clearAllUserData(): Result<Unit> {
        _addresses.value = emptyList()
        _orders.value = emptyList()
        _bookings.value = emptyList()
        _slotLocks.value = emptyMap()
        _reviews.value = emptyList()
        _notifications.value = emptyList()
        _coinTransactions.value = emptyList()
        _walletTransactions.value = emptyList()
        _profile.value = null
        synchronized(ioLock) {
            runCatching { dbFile?.delete() }
        }
        return Result.success(Unit)
    }

    // --- Quicki Wallet Operations ---

    fun topUpWallet(
        amount: Long,
        paymentMethod: String,
        paymentId: String? = null
    ): Result<String> {
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Enter a valid amount greater than ₹0."))
        if (amount > 50_000L) return Result.failure(IllegalArgumentException("Maximum single top-up is ₹50,000."))
        val txId = "wtx_${UUID.randomUUID().toString().take(8)}"
        val resolvedPayId = paymentId?.takeIf { it.isNotBlank() } ?: "topup_$txId"
        _profile.update { p ->
            p?.copy(
                walletBalance = (p.walletBalance + amount).coerceAtLeast(0L),
                updatedAt = nowTs()
            )
        }
        addWalletTransaction(
            title = if (paymentMethod == "RAZORPAY") "Added via Razorpay" else "Added via Test Pay",
            amount = amount,
            type = "CREDIT",
            paymentMethod = paymentMethod,
            paymentId = resolvedPayId,
            referenceId = txId
        )
        addNotification(
            title = "₹$amount added to Quicki Wallet",
            body = "New balance: ₹${_profile.value?.walletBalance ?: amount}",
            type = "SYSTEM",
            referenceId = txId
        )
        saveToDisk()
        return Result.success(txId)
    }

    private fun addWalletTransaction(
        title: String,
        amount: Long,
        type: String,
        paymentMethod: String,
        paymentId: String? = null,
        referenceId: String? = null
    ) {
        val tx = WalletTransaction(
            id = "wtx_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            title = title,
            amount = amount,
            type = type,
            paymentMethod = paymentMethod,
            paymentId = paymentId,
            referenceId = referenceId,
            createdAt = nowTs()
        )
        _walletTransactions.update { listOf(tx) + it }
    }

    private fun addCoinTransaction(title: String, amount: Long, type: String, referenceId: String? = null) {
        val tx = CoinTransaction(
            id = "tx_${UUID.randomUUID().toString().take(8)}",
            userId = uid,
            title = title,
            amount = amount,
            type = type,
            referenceId = referenceId,
            createdAt = nowTs()
        )
        _coinTransactions.update { listOf(tx) + it }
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

    // --- Atomic JSON Disk Persistence ---

    private fun tsToMs(ts: Timestamp?): Long = ts?.toDate()?.time ?: System.currentTimeMillis()
    private fun msToTs(ms: Long): Timestamp = Timestamp(Date(ms))

    private fun saveToDisk() {
        val target = dbFile ?: return
        if (saveScheduled.compareAndSet(false, true)) {
            ioExecutor.execute {
                saveScheduled.set(false)
                saveToDiskNow(target)
            }
        }
    }

    private fun saveToDiskNow(target: File) {
        synchronized(ioLock) {
            runCatching {
                val root = JSONObject()
                _profile.value?.let { p ->
                    root.put("profile", JSONObject().apply {
                        put("id", p.id)
                        put("uid", p.uid)
                        put("name", p.name)
                        put("email", p.email)
                        put("phone", p.phone)
                        put("profileComplete", p.profileComplete)
                        put("defaultAddressId", p.defaultAddressId ?: "")
                        put("defaultAddressText", p.defaultAddressText ?: "")
                        put("favoriteStoreIds", JSONArray(p.favoriteStoreIds))
                        put("favoriteItemKeys", JSONArray(p.favoriteItemKeys))
                        put("coinsBalance", p.coinsBalance)
                        put("walletBalance", p.walletBalance)
                        put("referralCode", p.referralCode)
                        put("referredBy", p.referredBy ?: "")
                        put("referralCount", p.referralCount)
                        put("lastCheckInDate", p.lastCheckInDate ?: "")
                        put("createdAtMs", tsToMs(p.createdAt))
                        put("updatedAtMs", tsToMs(p.updatedAt))
                    })
                }
                root.put("addresses", JSONArray().apply {
                    _addresses.value.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("label", a.label)
                            put("fullAddress", a.fullAddress)
                            put("landmark", a.landmark ?: "")
                            put("city", a.city)
                            put("pincode", a.pincode)
                            put("defaultAddress", a.defaultAddress)
                            put("createdAtMs", tsToMs(a.createdAt))
                            put("updatedAtMs", tsToMs(a.updatedAt))
                        })
                    }
                })
                root.put("orders", JSONArray().apply {
                    _orders.value.forEach { o ->
                        put(JSONObject().apply {
                            put("id", o.id)
                            put("userId", o.userId)
                            put("storeId", o.storeId)
                            put("storeName", o.storeName)
                            put("vertical", o.vertical)
                            put("items", JSONArray().apply {
                                o.items.forEach { li ->
                                    put(JSONObject().apply {
                                        put("itemId", li.itemId)
                                        put("name", li.name)
                                        put("quantity", li.quantity)
                                        put("unitPrice", li.unitPrice)
                                        put("addOnTotal", li.addOnTotal)
                                        put("addOnNames", JSONArray(li.addOnNames))
                                        put("veg", li.veg)
                                        put("unitLabel", li.unitLabel)
                                    })
                                }
                            })
                            put("subtotal", o.subtotal)
                            put("deliveryFee", o.deliveryFee)
                            put("platformFee", o.platformFee)
                            put("discount", o.discount)
                            put("couponCode", o.couponCode ?: "")
                            put("coinsRedeemed", o.coinsRedeemed)
                            put("coinDiscount", o.coinDiscount)
                            put("coinsEarned", o.coinsEarned)
                            put("paymentStatus", o.paymentStatus)
                            put("paymentId", o.paymentId ?: "")
                            put("total", o.total)
                            put("addressText", o.addressText)
                            put("paymentMethod", o.paymentMethod)
                            put("status", o.status)
                            put("deliveryOtp", o.deliveryOtp)
                            put("etaMinutes", o.etaMinutes)
                            put("statusChangedAtMs", o.statusChangedAtMs)
                            put("reviewed", o.reviewed)
                            o.userRating?.let { put("userRating", it) }
                            put("createdAtMs", tsToMs(o.createdAt))
                            put("updatedAtMs", tsToMs(o.updatedAt))
                        })
                    }
                })
                root.put("bookings", JSONArray().apply {
                    _bookings.value.forEach { b ->
                        put(JSONObject().apply {
                            put("id", b.id)
                            put("userId", b.userId)
                            put("providerId", b.providerId)
                            put("providerName", b.providerName)
                            put("serviceType", b.serviceType)
                            put("serviceTypeLabel", b.serviceTypeLabel)
                            put("dateKey", b.dateKey)
                            put("dateLabel", b.dateLabel)
                            put("slot", b.slot)
                            put("slotKey", b.slotKey)
                            put("slotLockId", b.slotLockId)
                            put("addressText", b.addressText)
                            put("notes", b.notes ?: "")
                            put("visitingFee", b.visitingFee)
                            put("estimatedPrice", b.estimatedPrice)
                            put("platformFee", b.platformFee)
                            put("total", b.total)
                            put("paymentMethod", b.paymentMethod)
                            put("coinsRedeemed", b.coinsRedeemed)
                            put("coinDiscount", b.coinDiscount)
                            put("coinsEarned", b.coinsEarned)
                            put("paymentStatus", b.paymentStatus)
                            put("paymentId", b.paymentId ?: "")
                            put("status", b.status)
                            put("otp", b.otp)
                            put("statusChangedAtMs", b.statusChangedAtMs)
                            put("reviewed", b.reviewed)
                            b.userRating?.let { put("userRating", it) }
                            put("createdAtMs", tsToMs(b.createdAt))
                            put("updatedAtMs", tsToMs(b.updatedAt))
                        })
                    }
                })
                root.put("slotLocks", JSONArray().apply {
                    _slotLocks.value.values.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("userId", s.userId)
                            put("providerId", s.providerId)
                            put("dateKey", s.dateKey)
                            put("slot", s.slot)
                            put("bookingId", s.bookingId)
                            put("locked", s.locked)
                            put("updatedAtMs", tsToMs(s.updatedAt))
                        })
                    }
                })
                root.put("reviews", JSONArray().apply {
                    _reviews.value.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("userId", r.userId)
                            put("userName", r.userName)
                            put("targetId", r.targetId)
                            put("targetName", r.targetName)
                            put("targetType", r.targetType)
                            put("sourceId", r.sourceId)
                            put("rating", r.rating)
                            put("comment", r.comment ?: "")
                            put("published", r.published)
                            put("createdAtMs", tsToMs(r.createdAt))
                        })
                    }
                })
                root.put("notifications", JSONArray().apply {
                    _notifications.value.forEach { n ->
                        put(JSONObject().apply {
                            put("id", n.id)
                            put("userId", n.userId)
                            put("title", n.title)
                            put("body", n.body)
                            put("type", n.type)
                            put("referenceId", n.referenceId ?: "")
                            put("read", n.read)
                            put("createdAtMs", tsToMs(n.createdAt))
                            put("updatedAtMs", tsToMs(n.updatedAt))
                        })
                    }
                })
                root.put("coinTransactions", JSONArray().apply {
                    _coinTransactions.value.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("userId", t.userId)
                            put("title", t.title)
                            put("amount", t.amount)
                            put("type", t.type)
                            put("referenceId", t.referenceId ?: "")
                            put("createdAtMs", tsToMs(t.createdAt))
                        })
                    }
                })
                root.put("walletTransactions", JSONArray().apply {
                    _walletTransactions.value.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("userId", t.userId)
                            put("title", t.title)
                            put("amount", t.amount)
                            put("type", t.type)
                            put("paymentMethod", t.paymentMethod)
                            put("paymentId", t.paymentId ?: "")
                            put("referenceId", t.referenceId ?: "")
                            put("createdAtMs", tsToMs(t.createdAt))
                        })
                    }
                })
                val stockObj = JSONObject()
                _itemsByStore.value.forEach { (storeId, items) ->
                    items.forEach { item ->
                        stockObj.put("${storeId}|${item.id}", item.stock)
                    }
                }
                root.put("itemStocks", stockObj)

                val tmp = File(target.parentFile, "${target.name}.tmp")
                tmp.writeText(root.toString())
                if (target.exists()) target.delete()
                tmp.renameTo(target)
            }
        }
    }

    private fun loadFromDisk() {
        val target = dbFile ?: return
        if (!target.exists()) return
        synchronized(ioLock) {
            runCatching {
                val root = JSONObject(target.readText())
                root.optJSONObject("profile")?.let { p ->
                    val favStoresArr = p.optJSONArray("favoriteStoreIds") ?: JSONArray()
                    val favItemsArr = p.optJSONArray("favoriteItemKeys") ?: JSONArray()
                    val resolvedUid = p.optString("uid", uid)
                    _profile.value = UserProfile(
                        id = p.optString("id", uid),
                        uid = resolvedUid,
                        name = p.optString("name", "Quicki Customer"),
                        email = p.optString("email", "Mobile (+91 $cleanPhone)"),
                        phone = p.optString("phone", cleanPhone),
                        profileComplete = p.optBoolean("profileComplete", false),
                        defaultAddressId = p.optString("defaultAddressId").takeIf { it.isNotBlank() },
                        defaultAddressText = p.optString("defaultAddressText").takeIf { it.isNotBlank() },
                        favoriteStoreIds = List(favStoresArr.length()) { favStoresArr.optString(it) },
                        favoriteItemKeys = List(favItemsArr.length()) { favItemsArr.optString(it) },
                        coinsBalance = p.optLong("coinsBalance", 50L),
                        walletBalance = p.optLong("walletBalance", 0L),
                        referralCode = p.optString("referralCode").ifBlank { buildReferralCode(resolvedUid) },
                        referredBy = p.optString("referredBy").takeIf { it.isNotBlank() },
                        referralCount = p.optLong("referralCount", 0L),
                        lastCheckInDate = p.optString("lastCheckInDate").takeIf { it.isNotBlank() },
                        createdAt = msToTs(p.optLong("createdAtMs", System.currentTimeMillis())),
                        updatedAt = msToTs(p.optLong("updatedAtMs", System.currentTimeMillis()))
                    )
                }
                root.optJSONArray("addresses")?.let { arr ->
                    _addresses.value = List(arr.length()) { i ->
                        val a = arr.getJSONObject(i)
                        Address(
                            id = a.getString("id"),
                            label = a.optString("label", "Home"),
                            fullAddress = a.optString("fullAddress", ""),
                            landmark = a.optString("landmark").takeIf { it.isNotBlank() },
                            city = a.optString("city", ""),
                            pincode = a.optString("pincode", ""),
                            defaultAddress = a.optBoolean("defaultAddress", false),
                            createdAt = msToTs(a.optLong("createdAtMs", System.currentTimeMillis())),
                            updatedAt = msToTs(a.optLong("updatedAtMs", System.currentTimeMillis()))
                        )
                    }
                }
                root.optJSONArray("orders")?.let { arr ->
                    _orders.value = List(arr.length()) { i ->
                        val o = arr.getJSONObject(i)
                        val liArr = o.optJSONArray("items") ?: JSONArray()
                        val lines = List(liArr.length()) { idx ->
                            val li = liArr.getJSONObject(idx)
                            val aNames = li.optJSONArray("addOnNames") ?: JSONArray()
                            OrderLineItem(
                                itemId = li.optString("itemId"),
                                name = li.optString("name"),
                                quantity = li.optLong("quantity", 1L),
                                unitPrice = li.optLong("unitPrice", 0L),
                                addOnTotal = li.optLong("addOnTotal", 0L),
                                addOnNames = List(aNames.length()) { aIdx -> aNames.optString(aIdx) },
                                veg = li.optBoolean("veg", true),
                                unitLabel = li.optString("unitLabel", "")
                            )
                        }
                        Order(
                            id = o.getString("id"),
                            userId = o.optString("userId", uid),
                            storeId = o.optString("storeId"),
                            storeName = o.optString("storeName"),
                            vertical = o.optString("vertical", "FOOD"),
                            items = lines,
                            subtotal = o.optLong("subtotal", 0L),
                            deliveryFee = o.optLong("deliveryFee", 0L),
                            platformFee = o.optLong("platformFee", 0L),
                            discount = o.optLong("discount", 0L),
                            couponCode = o.optString("couponCode").takeIf { it.isNotBlank() },
                            coinsRedeemed = o.optLong("coinsRedeemed", 0L),
                            coinDiscount = o.optLong("coinDiscount", 0L),
                            coinsEarned = o.optLong("coinsEarned", 0L),
                            paymentStatus = o.optString("paymentStatus", "PENDING"),
                            paymentId = o.optString("paymentId").takeIf { it.isNotBlank() },
                            total = o.optLong("total", 0L),
                            addressText = o.optString("addressText"),
                            paymentMethod = o.optString("paymentMethod", PaymentMethod.CASH_ON_DELIVERY.name),
                            status = o.optString("status", OrderStatus.PLACED.name),
                            deliveryOtp = o.optString("deliveryOtp", "0000"),
                            etaMinutes = o.optLong("etaMinutes", 25L),
                            statusChangedAtMs = o.optLong("statusChangedAtMs", 0L),
                            reviewed = o.optBoolean("reviewed", false),
                            userRating = if (o.has("userRating")) o.optLong("userRating") else null,
                            createdAt = msToTs(o.optLong("createdAtMs", System.currentTimeMillis())),
                            updatedAt = msToTs(o.optLong("updatedAtMs", System.currentTimeMillis()))
                        )
                    }
                }
                root.optJSONArray("bookings")?.let { arr ->
                    _bookings.value = List(arr.length()) { i ->
                        val b = arr.getJSONObject(i)
                        Booking(
                            id = b.getString("id"),
                            userId = b.optString("userId", uid),
                            providerId = b.optString("providerId"),
                            providerName = b.optString("providerName"),
                            serviceType = b.optString("serviceType"),
                            serviceTypeLabel = b.optString("serviceTypeLabel"),
                            dateKey = b.optString("dateKey"),
                            dateLabel = b.optString("dateLabel"),
                            slot = b.optString("slot"),
                            slotKey = b.optString("slotKey"),
                            slotLockId = b.optString("slotLockId"),
                            addressText = b.optString("addressText"),
                            notes = b.optString("notes").takeIf { it.isNotBlank() },
                            visitingFee = b.optLong("visitingFee", 0L),
                            estimatedPrice = b.optLong("estimatedPrice", 0L),
                            platformFee = b.optLong("platformFee", 0L),
                            total = b.optLong("total", 0L),
                            paymentMethod = b.optString("paymentMethod", PaymentMethod.CASH_ON_DELIVERY.name),
                            coinsRedeemed = b.optLong("coinsRedeemed", 0L),
                            coinDiscount = b.optLong("coinDiscount", 0L),
                            coinsEarned = b.optLong("coinsEarned", 0L),
                            paymentStatus = b.optString("paymentStatus", "PENDING"),
                            paymentId = b.optString("paymentId").takeIf { it.isNotBlank() },
                            status = b.optString("status", BookingStatus.REQUESTED.name),
                            otp = b.optString("otp", "0000"),
                            statusChangedAtMs = b.optLong("statusChangedAtMs", 0L),
                            reviewed = b.optBoolean("reviewed", false),
                            userRating = if (b.has("userRating")) b.optLong("userRating") else null,
                            createdAt = msToTs(b.optLong("createdAtMs", System.currentTimeMillis())),
                            updatedAt = msToTs(b.optLong("updatedAtMs", System.currentTimeMillis()))
                        )
                    }
                }
                root.optJSONArray("slotLocks")?.let { arr ->
                    val map = mutableMapOf<String, SlotLock>()
                    for (i in 0 until arr.length()) {
                        val s = arr.getJSONObject(i)
                        val id = s.getString("id")
                        map[id] = SlotLock(
                            id = id,
                            userId = s.optString("userId", uid),
                            providerId = s.optString("providerId"),
                            dateKey = s.optString("dateKey"),
                            slot = s.optString("slot"),
                            bookingId = s.optString("bookingId"),
                            locked = s.optBoolean("locked", false),
                            updatedAt = msToTs(s.optLong("updatedAtMs", System.currentTimeMillis()))
                        )
                    }
                    _slotLocks.value = map
                }
                root.optJSONArray("reviews")?.let { arr ->
                    _reviews.value = List(arr.length()) { i ->
                        val r = arr.getJSONObject(i)
                        Review(
                            id = r.getString("id"),
                            userId = r.optString("userId", uid),
                            userName = r.optString("userName"),
                            targetId = r.optString("targetId"),
                            targetName = r.optString("targetName"),
                            targetType = r.optString("targetType"),
                            sourceId = r.optString("sourceId"),
                            rating = r.optLong("rating", 5L),
                            comment = r.optString("comment").takeIf { it.isNotBlank() },
                            published = r.optBoolean("published", true),
                            createdAt = msToTs(r.optLong("createdAtMs", System.currentTimeMillis()))
                        )
                    }
                }
                root.optJSONArray("notifications")?.let { arr ->
                    _notifications.value = List(arr.length()) { i ->
                        val n = arr.getJSONObject(i)
                        AppNotification(
                            id = n.getString("id"),
                            userId = n.optString("userId", uid),
                            title = n.optString("title"),
                            body = n.optString("body"),
                            type = n.optString("type", "SYSTEM"),
                            referenceId = n.optString("referenceId").takeIf { it.isNotBlank() },
                            read = n.optBoolean("read", false),
                            createdAt = msToTs(n.optLong("createdAtMs", System.currentTimeMillis())),
                            updatedAt = msToTs(n.optLong("updatedAtMs", System.currentTimeMillis()))
                        )
                    }
                }
                root.optJSONArray("coinTransactions")?.let { arr ->
                    _coinTransactions.value = List(arr.length()) { i ->
                        val t = arr.getJSONObject(i)
                        CoinTransaction(
                            id = t.getString("id"),
                            userId = t.optString("userId", uid),
                            title = t.optString("title", "Quicki Coins"),
                            amount = t.optLong("amount", 0L),
                            type = t.optString("type", "EARN"),
                            referenceId = t.optString("referenceId").takeIf { it.isNotBlank() },
                            createdAt = msToTs(t.optLong("createdAtMs", System.currentTimeMillis()))
                        )
                    }
                }
                root.optJSONArray("walletTransactions")?.let { arr ->
                    _walletTransactions.value = List(arr.length()) { i ->
                        val t = arr.getJSONObject(i)
                        WalletTransaction(
                            id = t.getString("id"),
                            userId = t.optString("userId", uid),
                            title = t.optString("title", "Quicki Wallet"),
                            amount = t.optLong("amount", 0L),
                            type = t.optString("type", "CREDIT"),
                            paymentMethod = t.optString("paymentMethod", "TEST_PAY"),
                            paymentId = t.optString("paymentId").takeIf { it.isNotBlank() },
                            referenceId = t.optString("referenceId").takeIf { it.isNotBlank() },
                            createdAt = msToTs(t.optLong("createdAtMs", System.currentTimeMillis()))
                        )
                    }
                }
                root.optJSONObject("itemStocks")?.let { stocks ->
                    _itemsByStore.update { currentMap ->
                        currentMap.mapValues { (storeId, items) ->
                            items.map { item ->
                                val key = "${storeId}|${item.id}"
                                if (stocks.has(key)) item.copy(stock = stocks.optLong(key, item.stock)) else item
                            }
                        }
                    }
                }
            }
        }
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
