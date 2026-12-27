package com.example.data.repository

import android.annotation.SuppressLint
import com.example.core.OsmRoutingService
import com.example.core.PendingPaymentPref
import com.example.core.QuickiPrefsDataStore
import com.example.core.inferStateFromCityOrPin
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
import com.example.data.model.BookingInvoiceDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.remote.HomeHeaderDto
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
import com.example.data.remote.ApiJsonMapper
import com.example.data.remote.ApiJsonMapper.optDoubleOrNull
import com.example.data.remote.ApiJsonMapper.optLongCompat
import com.example.data.remote.ApiJsonMapper.optStringOrNull
import com.example.data.remote.ImageUploadResultDto
import com.example.data.remote.PaymentCreateResult
import com.example.data.remote.PaymentStatusDto
import com.example.data.remote.OrderShareLinkDto
import com.example.data.remote.QuickiApiClient
import com.example.data.remote.SearchSuggestionsDto
import com.example.data.remote.QuickiApiException
import com.example.data.remote.QuickiWebSocketClient
import com.example.data.remote.QuoteResult
import com.example.data.remote.ServiceSlotOption
import com.example.data.remote.ServiceabilityResultDto
import com.example.data.remote.StorageUploadIntentDto
import com.example.data.remote.TrackingSnapshotDto
import com.example.data.remote.ZoneDto
import com.example.data.model.ServicePackage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PendingOnlinePayment(
    val purpose: String, // "order", "booking", "wallet_topup"
    val referenceId: String,
    val paymentCreate: PaymentCreateResult
)

class ApiQuickiStore(
    val api: QuickiApiClient,
    private val wsClient: QuickiWebSocketClient,
    private val prefs: QuickiPrefsDataStore,
    private val initialUserId: String,
    private val initialPhone: String,
    private val initialName: String,
    private val initialEmail: String
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _config = MutableStateFlow(AppConfig(demoMode = false))
    private val _profile = MutableStateFlow<UserProfile?>(
        UserProfile(
            id = initialUserId,
            uid = initialUserId,
            name = initialName.ifBlank { "Quiki Customer" },
            email = initialEmail,
            phone = initialPhone,
            profileComplete = true
        )
    )
    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    private val _stores = MutableStateFlow<List<Store>>(emptyList())
    private val _storeItemsByStore = MutableStateFlow<Map<String, List<StoreItem>>>(emptyMap())
    private val _providers = MutableStateFlow<List<ServiceProvider>>(emptyList())
    private val _packages = MutableStateFlow<List<ServicePackage>>(emptyList())
    private val _banners = MutableStateFlow<List<Banner>>(emptyList())
    private val _homeHeaders = MutableStateFlow<Map<Vertical, HomeHeaderDto>>(emptyMap())
    private val _categories = MutableStateFlow<List<CategoryItem>>(emptyList())
    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    private val _coinTxs = MutableStateFlow<List<CoinTransaction>>(emptyList())
    private val _walletTxs = MutableStateFlow<List<WalletTransaction>>(emptyList())
    private val _reviewsByTarget = MutableStateFlow<Map<String, List<Review>>>(emptyMap())
    private val _slotOptionsByKey = MutableStateFlow<Map<String, List<ServiceSlotOption>>>(emptyMap())
    private val _referralsSummary = MutableStateFlow<ReferralsSummaryDto?>(null)
    private val _tickets = MutableStateFlow<List<SupportTicket>>(emptyList())
    private val _refunds = MutableStateFlow<List<RefundRecord>>(emptyList())
    private val _consents = MutableStateFlow<List<ConsentRecord>>(emptyList())
    private val _privacyRequests = MutableStateFlow<List<PrivacyRequestDto>>(emptyList())
    private val _serviceabilityWarning = MutableStateFlow<String?>(null)
    private val _serviceability = MutableStateFlow<ServiceabilityResultDto?>(null)
    private val _zones = MutableStateFlow<List<ZoneDto>>(emptyList())
    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 24)
    private val recentErrors = mutableMapOf<String, Long>()

    val packages: StateFlow<List<ServicePackage>> = _packages.asStateFlow()
    val serviceabilityWarning: StateFlow<String?> = _serviceabilityWarning.asStateFlow()
    val serviceability: StateFlow<ServiceabilityResultDto?> = _serviceability.asStateFlow()
    val zones: StateFlow<List<ZoneDto>> = _zones.asStateFlow()
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    private fun reportError(label: String, error: Throwable) {
        if (error is CancellationException) return
        val detail = (error as? QuickiApiException)?.toUserFriendlyMessage()
            ?: error.message?.takeIf { it.isNotBlank() }
            ?: "Something went wrong."
        val formatted = if (detail.startsWith(label, ignoreCase = true) ||
            detail.contains("timed out", ignoreCase = true) ||
            detail.contains("internet", ignoreCase = true) ||
            detail.contains("session expired", ignoreCase = true) ||
            detail.contains("starting up", ignoreCase = true)
        ) detail else "$label: $detail"
        val now = System.currentTimeMillis()
        synchronized(recentErrors) {
            recentErrors.entries.removeAll { now - it.value > 8_000L }
            val last = recentErrors[formatted]
            if (last != null && now - last < 4_000L) return
            recentErrors[formatted] = now
        }
        _errors.tryEmit(formatted)
    }

    private inline fun <T> fetchOrCapture(
        label: String,
        errorsList: MutableList<Pair<String, Throwable>>,
        block: () -> T
    ): T? = try {
        block()
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        synchronized(errorsList) { errorsList.add(label to t) }
        null
    }

    private fun reportFirstError(errorsList: List<Pair<String, Throwable>>) {
        val first = synchronized(errorsList) { errorsList.firstOrNull() } ?: return
        reportError(first.first, first.second)
    }

    private var activeCartId: String? = null
    private var orderTrackingJob: Job? = null
    private var bookingTrackingJob: Job? = null
    private var notifWsJob: Job? = null

    fun observeConfig(): Flow<AppConfig> = _config.asStateFlow()
    fun observeUserProfile(): Flow<UserProfile?> = _profile.asStateFlow()
    fun observeAddresses(): Flow<List<Address>> = _addresses.asStateFlow()
    fun observeStores(): Flow<List<Store>> = _stores.asStateFlow()
    fun observeStoreItems(storeId: String): Flow<List<StoreItem>> =
        _storeItemsByStore.map { it[storeId].orEmpty() }
    fun observeAllStoreItems(): Flow<List<StoreItem>> =
        _storeItemsByStore.map { map -> map.values.flatten() }
    fun observeProviders(): Flow<List<ServiceProvider>> = _providers.asStateFlow()
    fun observeBanners(): Flow<List<Banner>> = _banners.asStateFlow()
    fun observeHomeHeaders(): Flow<Map<Vertical, HomeHeaderDto>> = _homeHeaders.asStateFlow()
    fun observeCategories(): Flow<List<CategoryItem>> = _categories.asStateFlow()
    fun observeCoupons(): Flow<List<Coupon>> = _coupons.asStateFlow()
    fun observeOrders(): Flow<List<Order>> = _orders.asStateFlow()
    fun observeOrder(orderId: String): Flow<Order?> = _orders.map { list -> list.find { it.id == orderId } }
    fun observeBookings(): Flow<List<Booking>> = _bookings.asStateFlow()
    fun observeBooking(bookingId: String): Flow<Booking?> = _bookings.map { list -> list.find { it.id == bookingId } }
    fun observeReviewsForTarget(targetId: String): Flow<List<Review>> =
        _reviewsByTarget.map { it[targetId].orEmpty() }
    fun observeNotifications(): Flow<List<AppNotification>> = _notifications.asStateFlow()
    fun observeCoinTransactions(): Flow<List<CoinTransaction>> = _coinTxs.asStateFlow()
    fun observeWalletTransactions(): Flow<List<WalletTransaction>> = _walletTxs.asStateFlow()
    fun observeReferralsSummary(): Flow<ReferralsSummaryDto?> = _referralsSummary.asStateFlow()
    fun observeTickets(): Flow<List<SupportTicket>> = _tickets.asStateFlow()
    fun observeRefunds(): Flow<List<RefundRecord>> = _refunds.asStateFlow()
    fun observeConsents(): Flow<List<ConsentRecord>> = _consents.asStateFlow()
    fun observePrivacyRequests(): Flow<List<PrivacyRequestDto>> = _privacyRequests.asStateFlow()

    suspend fun bootstrap(): Result<Unit> = runApiCall {
        val failures = mutableListOf<Pair<String, Throwable>>()
        val cfgJob = scope.async { fetchOrCapture("Could not load app config", failures) { api.getConfig() } }
        val meJob = scope.async { fetchOrCapture("Could not load profile", failures) { api.getMe() } }
        val addrJob = scope.async { fetchOrCapture("Could not load addresses", failures) { api.getAddresses() } }
        val favJob = scope.async { fetchOrCapture("Could not load favorites", failures) { api.getFavorites() } }
        val walletJob = scope.async { fetchOrCapture("Could not load wallet", failures) { api.getWalletBalances() } }
        val ledgerJob = scope.async { fetchOrCapture("Could not load wallet history", failures) { api.getWalletLedger() } }
        val refJob = scope.async { fetchOrCapture("Could not load referrals", failures) { api.getReferralsSummary() } }
        val ordersJob = scope.async { fetchOrCapture("Could not load orders", failures) { api.getOrders() } }
        val bookingsJob = scope.async { fetchOrCapture("Could not load bookings", failures) { api.getBookings() } }
        val notifsJob = scope.async { fetchOrCapture("Could not load notifications", failures) { api.getNotifications() } }
        val refundsJob = scope.async { fetchOrCapture("Could not load refunds", failures) { api.getRefunds() } }
        val ticketsJob = scope.async { fetchOrCapture("Could not load support tickets", failures) { api.getTickets() } }
        val consentsJob = scope.async { fetchOrCapture("Could not load consents", failures) { api.getConsents() } }
        val privacyJob = scope.async { fetchOrCapture("Could not load privacy requests", failures) { api.getPrivacyRequests() } }

        cfgJob.await()?.let { _config.value = it }

        val addrs = addrJob.await()
        if (addrs != null) {
            _addresses.value = addrs
            val loc = prefs.getActiveLocationSnapshot()
            if ((loc.lat == null || loc.lng == null) && loc.addressId.isNullOrBlank()) {
                val def = addrs.firstOrNull { it.defaultAddress } ?: addrs.firstOrNull()
                if (def != null) {
                    prefs.saveActiveLocation(def.lat, def.lng, def.id, def.label.ifBlank { def.city })
                }
            }
        }

        val favs = favJob.await()
        val wallet = walletJob.await()
        val ref = refJob.await()
        if (ref != null) _referralsSummary.value = ref
        val me = meJob.await()
        val defaultAddr = _addresses.value.firstOrNull { it.defaultAddress } ?: _addresses.value.firstOrNull()

        if (me != null || wallet != null || favs != null || ref != null) {
            _profile.update { current ->
                val base = me ?: current ?: UserProfile(id = initialUserId, uid = initialUserId)
                val preservedPhone = base.phone.filter { it.isDigit() }.takeLast(10)
                    .ifBlank { current?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty() }
                    .ifBlank { initialPhone.filter { it.isDigit() }.takeLast(10) }
                base.copy(
                    phone = preservedPhone,
                    favoriteStoreIds = favs?.first ?: base.favoriteStoreIds,
                    favoriteItemKeys = favs?.second ?: base.favoriteItemKeys,
                    walletBalance = wallet?.first ?: base.walletBalance,
                    coinsBalance = wallet?.second ?: base.coinsBalance,
                    referralCode = ref?.referralCode?.takeIf { it.isNotBlank() } ?: base.referralCode,
                    referralCount = ref?.referralCount ?: base.referralCount,
                    defaultAddressId = base.defaultAddressId ?: defaultAddr?.id,
                    defaultAddressText = base.defaultAddressText ?: defaultAddr?.formattedLine
                )
            }
        }

        ledgerJob.await()?.let { (wTxs, cTxs) ->
            _walletTxs.value = wTxs
            _coinTxs.value = cTxs
        }
        ordersJob.await()?.let { _orders.value = it }
        bookingsJob.await()?.let { _bookings.value = it }
        notifsJob.await()?.let { _notifications.value = it }
        refundsJob.await()?.let { _refunds.value = it }
        ticketsJob.await()?.let { _tickets.value = it }
        consentsJob.await()?.let { _consents.value = it }
        privacyJob.await()?.let { _privacyRequests.value = it }

        refreshDiscovery().getOrThrow()
        reportFirstError(failures)
        syncDeviceTokenIfAvailable()
        startNotificationsRealtime()
        scope.launch { reconcilePendingPaymentIfAny() }
    }

    suspend fun refreshDiscovery(): Result<Unit> = runApiCall {
        val loc = prefs.getActiveLocationSnapshot()
        val defAddr = _addresses.value.firstOrNull { it.defaultAddress } ?: _addresses.value.firstOrNull()
        val lat = loc.lat ?: defAddr?.lat
        val lng = loc.lng ?: defAddr?.lng
        val addressId = loc.addressId ?: defAddr?.id?.takeIf { it.isNotBlank() }
        val failures = mutableListOf<Pair<String, Throwable>>()

        coroutineScope {
            val homeJob = async { fetchOrCapture("Could not load home feed", failures) { api.getHome(lat, lng, addressId, Vertical.FOOD) } }
            val groceryHdrJob = async { runCatching { api.getHome(lat, lng, addressId, Vertical.GROCERY).header }.getOrNull() }
            val servicesHdrJob = async { runCatching { api.getHome(lat, lng, addressId, Vertical.SERVICES).header }.getOrNull() }
            val storesJob = async { fetchOrCapture("Could not load stores", failures) { api.getStores(lat, lng, addressId) } }
            val provJob = async { fetchOrCapture("Could not load service providers", failures) { api.getProviders(lat, lng, addressId) } }
            val pkgJob = async { fetchOrCapture("Could not load service packages", failures) { api.getPackages(lat, lng, addressId) } }
            val bannerJob = async { fetchOrCapture("Could not load banners", failures) { api.getBanners(lat, lng, addressId) } }
            val catJob = async { fetchOrCapture("Could not load categories", failures) { api.getCategories(lat, lng, addressId) } }
            val couponJob = async { fetchOrCapture("Could not load coupons", failures) { api.getCoupons(lat, lng, addressId) } }
            val svcJob = if ((lat != null && lng != null) || !addressId.isNullOrBlank()) {
                async { runCatching { api.checkServiceability(lat, lng, addressId) }.getOrNull() }
            } else null

            val home = homeJob.await()
            val svc = svcJob?.await()
            val stores = (storesJob.await().orEmpty().ifEmpty { home?.stores.orEmpty() }).filter { it.open }.distinctBy { it.id }
            val packages = (pkgJob.await().orEmpty().ifEmpty { home?.packages.orEmpty() }).distinctBy { it.id }
            val rawProviders = (provJob.await().orEmpty().ifEmpty { home?.providers.orEmpty() }).distinctBy { it.id }
            val providers = ApiJsonMapper.backfillProvidersFromPackages(rawProviders, packages)
            val banners = (bannerJob.await().orEmpty().ifEmpty { home?.banners.orEmpty() })
                .filter { it.title.isNotBlank() || !it.imageUrl.isNullOrBlank() }
                .sortedBy { it.sortOrder }
            val categories = (catJob.await().orEmpty().ifEmpty { home?.categories.orEmpty() })
                .distinctBy { it.id }
                .sortedBy { it.sortOrder }
            val coupons = couponJob.await()

            if (stores.isNotEmpty() || home != null) {
                _stores.value = stores
                val openStoreIds = stores.map { it.id }.toSet()
                val homeItemsByStore = home?.items.orEmpty()
                    .filter { it.storeId in openStoreIds }
                    .groupBy { it.storeId }
                // Prune any cached items belonging to stores that are now closed or out of range
                _storeItemsByStore.update { existing ->
                    existing.filterKeys { it in openStoreIds } + homeItemsByStore
                }
            }
            if (providers.isNotEmpty() || home != null) {
                _providers.value = providers
            }
            if (packages.isNotEmpty() || home != null) {
                _packages.value = packages
            }
            if (banners.isNotEmpty() || home != null) {
                _banners.value = banners
            }
            val resolvedHeaders = buildMap<Vertical, HomeHeaderDto> {
                home?.header?.let { put(Vertical.FOOD, it) }
                groceryHdrJob.await()?.let { put(Vertical.GROCERY, it) }
                servicesHdrJob.await()?.let { put(Vertical.SERVICES, it) }
            }
            if (resolvedHeaders.isNotEmpty() || home != null) {
                _homeHeaders.value = resolvedHeaders
            }
            if (categories.isNotEmpty() || home != null) {
                _categories.value = categories
            }
            if (coupons != null) {
                _coupons.value = coupons.distinctBy { it.code.uppercase() }
            }
            if (svc != null) {
                _serviceability.value = svc
            }
            _serviceabilityWarning.value = when {
                svc?.serviceable == false -> svc.reason ?: "Selected location is outside our delivery area."
                home?.serviceable == false -> home.serviceabilityReason ?: "Limited serviceability at this location."
                else -> null
            }
            reportFirstError(failures)
        }
    }

    suspend fun checkServiceability(lat: Double?, lng: Double?, addressId: String? = null): Result<ServiceabilityResultDto> = runApiCall {
        val result = api.checkServiceability(lat, lng, addressId)
        _serviceability.value = result
        result
    }

    suspend fun loadZones(): Result<List<ZoneDto>> = runApiCall {
        val result = api.getZones()
        _zones.value = result
        result
    }

    suspend fun refreshAccountOrdersAndWallet() {
        val failures = mutableListOf<Pair<String, Throwable>>()
        coroutineScope {
            val ordersJob = async { fetchOrCapture("Could not refresh orders", failures) { api.getOrders() } }
            val bookingsJob = async { fetchOrCapture("Could not refresh bookings", failures) { api.getBookings() } }
            val walletJob = async { fetchOrCapture("Could not refresh wallet", failures) { api.getWalletBalances() } }
            val ledgerJob = async { fetchOrCapture("Could not refresh wallet history", failures) { api.getWalletLedger() } }
            val notifsJob = async { fetchOrCapture("Could not refresh notifications", failures) { api.getNotifications() } }
            val meJob = async { fetchOrCapture("Could not refresh profile", failures) { api.getMe() } }
            val refJob = async { fetchOrCapture("Could not refresh referrals", failures) { api.getReferralsSummary() } }

            ordersJob.await()?.let { _orders.value = it }
            bookingsJob.await()?.let { _bookings.value = it }
            notifsJob.await()?.let { _notifications.value = it }
            refJob.await()?.let { _referralsSummary.value = it }
            ledgerJob.await()?.let { (wTxs, cTxs) ->
                _walletTxs.value = wTxs
                _coinTxs.value = cTxs
            }
            val wallet = walletJob.await()
            val me = meJob.await()
            val ref = _referralsSummary.value
            if (me != null || wallet != null || ref != null) {
                _profile.update { curr ->
                    val base = me ?: curr ?: UserProfile(id = initialUserId, uid = initialUserId)
                    val preservedPhone = base.phone.filter { it.isDigit() }.takeLast(10)
                        .ifBlank { curr?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty() }
                        .ifBlank { initialPhone.filter { it.isDigit() }.takeLast(10) }
                    base.copy(
                        phone = preservedPhone,
                        walletBalance = wallet?.first ?: base.walletBalance,
                        coinsBalance = wallet?.second ?: base.coinsBalance,
                        favoriteStoreIds = curr?.favoriteStoreIds ?: base.favoriteStoreIds,
                        favoriteItemKeys = curr?.favoriteItemKeys ?: base.favoriteItemKeys,
                        referralCode = ref?.referralCode?.takeIf { it.isNotBlank() } ?: base.referralCode.ifBlank { curr?.referralCode.orEmpty() },
                        referralCount = ref?.referralCount ?: base.referralCount,
                        defaultAddressId = base.defaultAddressId ?: curr?.defaultAddressId,
                        defaultAddressText = base.defaultAddressText ?: curr?.defaultAddressText
                    )
                }
            }
            reportFirstError(failures)
        }
    }

    suspend fun loadStoreMenu(storeId: String): Result<List<StoreItem>> = runApiCall {
        val store = _stores.value.find { it.id == storeId }
        val vertical = ApiJsonMapper.mapVertical(store?.vertical)
        val items = api.getStoreMenu(storeId, vertical)
        _storeItemsByStore.update { it + (storeId to items) }
        items
    }

    suspend fun loadCategoryBrowse(categoryIdOrSlug: String): Result<CategoryBrowseResult> = runApiCall {
        val location = prefs.getActiveLocationSnapshot()
        val defaultAddress = _addresses.value.firstOrNull { it.defaultAddress } ?: _addresses.value.firstOrNull()
        val response = api.getCategoryItems(
            categoryIdOrSlug = categoryIdOrSlug,
            lat = location.lat ?: defaultAddress?.lat,
            lng = location.lng ?: defaultAddress?.lng,
            addressId = location.addressId ?: defaultAddress?.id?.takeIf { it.isNotBlank() }
        )
        _stores.update { existing ->
            (existing.filterNot { old -> response.stores.any { it.id == old.id } } + response.stores).distinctBy { it.id }
        }
        val itemsByStore = response.items.groupBy { it.storeId }
        _storeItemsByStore.update { existing ->
            response.stores.associate { store -> store.id to itemsByStore[store.id].orEmpty() } + existing.filterKeys { it !in response.stores.map(Store::id).toSet() }
        }
        response.toBrowseResult()
    }

    suspend fun loadReviewsForTarget(targetId: String, targetType: String = "store"): Result<List<Review>> = runApiCall {
        val reviews = api.getReviews(targetType, targetId)
        _reviewsByTarget.update { it + (targetId to reviews) }
        reviews
    }

    suspend fun searchLive(query: String): Result<Unit> = runApiCall {
        val clean = query.trim()
        if (clean.length < 2) return@runApiCall
        val loc = prefs.getActiveLocationSnapshot()
        val defAddr = _addresses.value.firstOrNull { it.defaultAddress } ?: _addresses.value.firstOrNull()
        val res = api.search(
            queryText = clean,
            lat = loc.lat ?: defAddr?.lat,
            lng = loc.lng ?: defAddr?.lng,
            addressId = loc.addressId ?: defAddr?.id
        )
        val openSearchStores = res.stores.filter { it.open }
        if (openSearchStores.isNotEmpty()) {
            _stores.update { existing -> (existing.filter { it.open } + openSearchStores).distinctBy { it.id } }
        }
        val openStoreIds = (_stores.value.filter { it.open }.map { it.id } + openSearchStores.map { it.id }).toSet()
        val openSearchItems = res.items.filter { it.storeId in openStoreIds }
        if (openSearchItems.isNotEmpty()) {
            _storeItemsByStore.update { existing ->
                val merged = existing.filterKeys { it in openStoreIds }.toMutableMap()
                openSearchItems.groupBy { it.storeId }.forEach { (sid, list) ->
                    val prev = merged[sid].orEmpty()
                    merged[sid] = (prev + list).distinctBy { it.id }
                }
                merged
            }
        }
        if (res.providers.isNotEmpty()) {
            _providers.update { existing -> (existing + res.providers).distinctBy { it.id } }
        }
        if (res.packages.isNotEmpty()) {
            _packages.update { existing -> (existing + res.packages).distinctBy { it.id } }
        }
        if (res.coupons.isNotEmpty()) {
            _coupons.update { existing -> (existing + res.coupons).distinctBy { it.code.uppercase() } }
        }
    }

    suspend fun fetchLiveSlots(providerId: String, packageId: String, dateKey: String): Result<List<ServiceSlotOption>> =
        runApiCall { api.getProviderSlots(providerId, packageId, dateKey) }

    suspend fun fetchLockedSlots(
        providerId: String,
        dateKey: String,
        packageId: String? = null
    ): Result<Set<String>> = runApiCall {
        val slots = api.getProviderSlots(providerId, packageId = packageId, dateKey = dateKey)
        if (slots.isNotEmpty()) {
            _slotOptionsByKey.update { it + ("${providerId}_$dateKey" to slots) }
            val availableLabels = slots.filter { it.available }.map { it.label }.toSet()
            return@runApiCall (DEFAULT_SERVICE_SLOTS.toSet() - availableLabels)
        }
        emptySet()
    }

    suspend fun validateCouponCode(
        code: String,
        subtotalRupees: Int,
        storeId: String?,
        vertical: Vertical
    ): Result<Coupon> = runApiCall {
        val coupon = api.validateCoupon(
            code = code,
            subtotalPaise = ApiJsonMapper.rupeesToPaise(subtotalRupees.toLong()),
            storeId = storeId,
            vertical = vertical
        )
        _coupons.update { list -> (list.filterNot { it.code.equals(coupon.code, ignoreCase = true) } + coupon) }
        coupon
    }

    suspend fun claimDailyCheckIn(): Result<Long> = runApiCall {
        val (earned, _) = api.dailyCheckIn()
        refreshAccountOrdersAndWallet()
        earned
    }

    suspend fun applyReferralCode(rawCode: String): Result<Long> = runApiCall {
        val beforeCoins = _profile.value?.coinsBalance ?: 0L
        val directBonus = api.applyReferralCode(rawCode)
        refreshAccountOrdersAndWallet()
        if (directBonus > 0L) directBonus
        else ((_profile.value?.coinsBalance ?: beforeCoins) - beforeCoins).coerceAtLeast(0L)
    }

    suspend fun updateProfileBasic(name: String, phone: String): Result<Unit> = runApiCall {
        val updated = api.updateMe(fullName = name)
        _profile.update { curr ->
            val fallbackPhone = phone.filter { it.isDigit() }.takeLast(10)
                .ifBlank { curr?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty() }
                .ifBlank { initialPhone.filter { it.isDigit() }.takeLast(10) }
            (curr ?: updated).copy(
                name = updated.name.ifBlank { name.trim() },
                phone = updated.phone.filter { it.isDigit() }.takeLast(10).ifBlank { fallbackPhone },
                profileComplete = true
            )
        }
    }

    suspend fun updateNotificationPrefs(prefsToSave: NotificationPrefs): Result<Unit> = runApiCall {
        api.updateMe(notificationPrefs = prefsToSave)
        _profile.update { curr -> curr?.copy(notificationPrefs = prefsToSave) }
    }

    suspend fun completeProfileSetup(
        name: String,
        phone: String,
        addressLabel: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String
    ): Result<Unit> = runApiCall {
        updateProfileBasic(name, phone).getOrThrow()
        saveAddress(null, addressLabel, fullAddress, landmark, city, pincode, makeDefault = true).getOrThrow()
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
    ): Result<Unit> = runApiCall {
        val cleanAddr = fullAddress.trim()
        val cleanCity = city.trim()
        val cleanPin = pincode.filter(Char::isDigit).take(6)
        val cleanRecipientName = recipientName.trim().take(80)
        val cleanRecipientPhone = recipientPhone.filter(Char::isDigit).takeLast(10)
        require(cleanAddr.length >= 3) { "Enter at least 3 characters for street / flat address." }
        require(cleanCity.length >= 2) { "Enter a valid city or town." }
        require(Regex("^[1-9][0-9]{5}$").matches(cleanPin)) { "Enter a valid 6-digit Indian PIN code." }

        val cleanState = state.trim().ifBlank { inferStateFromCityOrPin(cleanCity, cleanPin) }
        val loc = prefs.getActiveLocationSnapshot()
        var resolvedLat = lat
        var resolvedLng = lng
        if (resolvedLat == null || resolvedLng == null) {
            val geocoded = runCatching {
                OsmRoutingService.searchPlacesNominatim("$cleanAddr, $cleanCity, $cleanPin", limit = 1)
                    .firstOrNull()
                    ?: OsmRoutingService.searchPlacesNominatim("$cleanCity $cleanPin", limit = 1)
                        .firstOrNull()
            }.getOrNull()
            if (geocoded != null) {
                resolvedLat = geocoded.latitude
                resolvedLng = geocoded.longitude
            }
        }
        val finalLat = resolvedLat ?: loc.lat
            ?: throw IllegalArgumentException("Could not find exact map coordinates for this address. Please pin your location on the map.")
        val finalLng = resolvedLng ?: loc.lng
            ?: throw IllegalArgumentException("Could not find exact map coordinates for this address. Please pin your location on the map.")
        val fallbackPhone = cleanRecipientPhone.ifBlank {
            _profile.value?.phone?.filter(Char::isDigit)?.takeLast(10).orEmpty()
        }

        val draft = Address(
            id = addressId.orEmpty(),
            label = label.ifBlank { "Home" },
            recipientName = cleanRecipientName,
            recipientPhone = fallbackPhone,
            fullAddress = cleanAddr,
            landmark = landmark.trim().takeIf { it.isNotBlank() },
            city = cleanCity,
            state = cleanState,
            pincode = cleanPin,
            defaultAddress = makeDefault,
            lat = finalLat,
            lng = finalLng
        )
        val savedRaw = if (addressId.isNullOrBlank()) {
            api.createAddress(draft)
        } else {
            api.updateAddress(draft)
        }
        // Preserve recipientName/coords locally in case an older backend projection omits them
        val saved = savedRaw.copy(
            recipientName = savedRaw.recipientName.ifBlank { cleanRecipientName },
            recipientPhone = savedRaw.recipientPhone.ifBlank { fallbackPhone },
            lat = savedRaw.lat ?: finalLat,
            lng = savedRaw.lng ?: finalLng
        )
        val refreshed = runCatching { api.getAddresses() }.map { list ->
            list.map { item ->
                if (item.id == saved.id) {
                    item.copy(
                        recipientName = item.recipientName.ifBlank { saved.recipientName },
                        recipientPhone = item.recipientPhone.ifBlank { saved.recipientPhone },
                        lat = item.lat ?: saved.lat,
                        lng = item.lng ?: saved.lng
                    )
                } else item
            }
        }.getOrElse {
            (_addresses.value.filterNot { it.id == saved.id } + saved)
        }
        _addresses.value = refreshed
        if (makeDefault || saved.defaultAddress || refreshed.size == 1) {
            prefs.saveActiveLocation(saved.lat ?: finalLat, saved.lng ?: finalLng, saved.id, saved.label)
            prefs.setLocationConfirmed(true)
            _profile.update {
                it?.copy(
                    defaultAddressId = saved.id,
                    defaultAddressText = saved.formattedLine
                )
            }
            // Refresh discovery without failing the address save itself
            scope.launch {
                refreshDiscovery().onFailure { reportError("Saved address, but could not refresh nearby stores", it) }
            }
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> = runApiCall {
        api.deleteAddress(addressId)
        val refreshed = api.getAddresses()
        _addresses.value = refreshed
        val def = refreshed.firstOrNull { it.defaultAddress } ?: refreshed.firstOrNull()
        _profile.update {
            it?.copy(
                defaultAddressId = def?.id,
                defaultAddressText = def?.formattedLine
            )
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

    suspend fun updateActiveLocation(lat: Double?, lng: Double?, label: String, addressId: String? = null): Result<Unit> {
        prefs.saveActiveLocation(lat, lng, addressId, label)
        return refreshDiscovery()
    }

    suspend fun toggleFavoriteStore(storeId: String, currentList: List<String>): Result<Unit> = runApiCall {
        if (storeId in currentList) {
            api.removeFavorite("store", storeId)
        } else {
            api.addFavorite("store", storeId)
        }
        _profile.update { curr ->
            val updated = if (storeId in currentList) currentList - storeId else (currentList + storeId)
            curr?.copy(favoriteStoreIds = updated)
        }
    }

    suspend fun toggleFavoriteItem(itemKey: String, currentList: List<String>): Result<Unit> = runApiCall {
        val itemId = itemKey.substringAfterLast(':')
        if (itemKey in currentList) {
            api.removeFavorite("item", itemId)
        } else {
            api.addFavorite("item", itemId)
        }
        _profile.update { curr ->
            val updated = if (itemKey in currentList) currentList - itemKey else (currentList + itemKey)
            curr?.copy(favoriteItemKeys = updated)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = runApiCall {
        api.markNotificationRead(notificationId)
        _notifications.update { list ->
            list.map { if (it.id == notificationId) it.copy(read = true) else it }
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> = runApiCall {
        api.deleteNotification(notificationId)
        _notifications.update { list -> list.filterNot { it.id == notificationId } }
    }

    suspend fun markAllNotificationsRead(): Result<Unit> = runApiCall {
        api.markAllNotificationsRead()
        _notifications.update { list -> list.map { it.copy(read = true) } }
    }

    suspend fun createOrderQuote(
        cart: CartState,
        addressText: String,
        tipRupees: Int = 0
    ): Result<QuoteResult> = runApiCall {
        val storeId = cart.storeId ?: throw IllegalArgumentException("Your cart is empty.")
        require(cart.items.isNotEmpty()) { "Add at least one item to get a quote." }
        val activeAddress = resolveActiveAddress(addressText)
        val loc = prefs.getActiveLocationSnapshot()
        val lat = activeAddress?.lat ?: loc.lat
        val lng = activeAddress?.lng ?: loc.lng
        val serverCartId = api.syncServerCart(storeId, cart.items) ?: activeCartId
        activeCartId = serverCartId
        api.createQuote(
            storeId = storeId,
            cartId = serverCartId,
            items = cart.items,
            address = activeAddress,
            lat = lat,
            lng = lng,
            couponCode = cart.appliedCoupon?.code,
            redeemCoins = cart.redeemCoins,
            tipPaise = ApiJsonMapper.rupeesToPaise(tipRupees.coerceAtLeast(0).toLong())
        )
    }

    suspend fun placeOrder(
        cart: CartState,
        addressText: String,
        paymentMethod: PaymentMethod,
        tipRupees: Int = 0
    ): Result<String> = runApiCall {
        val storeId = cart.storeId ?: throw IllegalArgumentException("Your cart is empty.")
        require(cart.items.isNotEmpty()) { "Add at least one item to place an order." }
        val activeAddress = resolveActiveAddress(addressText)
            ?: throw IllegalArgumentException("Please add your delivery address before placing the order.")
        require(activeAddress.id.isNotBlank()) { "Please save your delivery address before placing the order." }
        val missing = activeAddress.missingCheckoutFields
        require(missing.isEmpty()) { "Complete delivery details first: ${missing.joinToString(", ")}." }
        val loc = prefs.getActiveLocationSnapshot()
        val lat = activeAddress.lat ?: loc.lat
            ?: throw IllegalArgumentException("Please pin your exact location on the map.")
        val lng = activeAddress.lng ?: loc.lng
            ?: throw IllegalArgumentException("Please pin your exact location on the map.")
        val tipPaise = ApiJsonMapper.rupeesToPaise(tipRupees.coerceAtLeast(0).toLong())
        val serverCartId = api.syncServerCart(storeId, cart.items)
            ?: throw QuickiApiException(500, "CART_SYNC_FAILED", "Could not sync your cart with the server. Please try again.")
        activeCartId = serverCartId
        val quoteId = api.createQuote(
            storeId = storeId,
            cartId = serverCartId,
            items = cart.items,
            address = activeAddress,
            lat = lat,
            lng = lng,
            couponCode = cart.appliedCoupon?.code,
            redeemCoins = cart.redeemCoins,
            tipPaise = tipPaise
        ).quoteId

        val (order, _) = api.placeOrder(
            storeId = storeId,
            cartId = serverCartId,
            items = cart.items,
            address = activeAddress,
            lat = lat,
            lng = lng,
            paymentMethod = paymentMethod,
            couponCode = cart.appliedCoupon?.code,
            redeemCoins = cart.redeemCoins,
            quoteId = quoteId.takeIf { it.isNotBlank() },
            tipPaise = tipPaise
        )
        activeCartId = null
        _orders.update { list -> listOf(order) + list.filterNot { it.id == order.id } }
        scope.launch { refreshAccountOrdersAndWallet() }
        order.id
    }

    suspend fun prepareOrderRazorpay(
        cart: CartState,
        addressText: String,
        tipRupees: Int = 0
    ): Result<PendingOnlinePayment> = runApiCall {
        val storeId = cart.storeId ?: throw IllegalArgumentException("Your cart is empty.")
        require(cart.items.isNotEmpty()) { "Add at least one item to place an order." }
        val activeAddress = resolveActiveAddress(addressText)
            ?: throw IllegalArgumentException("Please add your delivery address before paying.")
        require(activeAddress.id.isNotBlank()) { "Please save your delivery address before paying." }
        val missing = activeAddress.missingCheckoutFields
        require(missing.isEmpty()) { "Complete delivery details first: ${missing.joinToString(", ")}." }
        val loc = prefs.getActiveLocationSnapshot()
        val lat = activeAddress.lat ?: loc.lat
            ?: throw IllegalArgumentException("Please pin your exact location on the map.")
        val lng = activeAddress.lng ?: loc.lng
            ?: throw IllegalArgumentException("Please pin your exact location on the map.")
        val tipPaise = ApiJsonMapper.rupeesToPaise(tipRupees.coerceAtLeast(0).toLong())
        val serverCartId = api.syncServerCart(storeId, cart.items)
            ?: throw QuickiApiException(500, "CART_SYNC_FAILED", "Could not sync your cart with the server. Please try again.")
        activeCartId = serverCartId
        val quoteId = api.createQuote(
            storeId = storeId,
            cartId = serverCartId,
            items = cart.items,
            address = activeAddress,
            lat = lat,
            lng = lng,
            couponCode = cart.appliedCoupon?.code,
            redeemCoins = cart.redeemCoins,
            tipPaise = tipPaise
        ).quoteId
        val (order, totalPaise) = api.placeOrder(
            storeId = storeId,
            cartId = serverCartId,
            items = cart.items,
            address = activeAddress,
            lat = lat,
            lng = lng,
            paymentMethod = PaymentMethod.RAZORPAY,
            couponCode = cart.appliedCoupon?.code,
            redeemCoins = cart.redeemCoins,
            quoteId = quoteId.takeIf { it.isNotBlank() },
            tipPaise = tipPaise
        )
        _orders.update { list -> listOf(order) + list.filterNot { it.id == order.id } }
        val create = api.createPaymentIntent("order", order.id, totalPaise.coerceAtLeast(100L))
        prefs.savePendingPayment(
            PendingPaymentPref(
                purpose = "order",
                referenceId = order.id,
                paymentId = create.paymentId,
                razorpayOrderId = create.razorpayOrderId,
                amountPaise = create.amountPaise
            )
        )
        PendingOnlinePayment("order", order.id, create)
    }

    suspend fun createOrderShareLink(orderId: String): Result<OrderShareLinkDto> = runApiCall {
        api.createOrderShareLink(orderId)
    }

    suspend fun getStoreSuggestions(storeId: String, excludeItemIds: List<String>): Result<List<StoreItem>> = runApiCall {
        api.getStoreSuggestions(storeId, excludeItemIds)
    }

    suspend fun getSearchSuggestions(): Result<SearchSuggestionsDto> = runApiCall {
        val loc = prefs.getActiveLocationSnapshot()
        val defAddr = _addresses.value.firstOrNull { it.defaultAddress } ?: _addresses.value.firstOrNull()
        api.getSearchSuggestions(
            lat = loc.lat ?: defAddr?.lat,
            lng = loc.lng ?: defAddr?.lng,
            addressId = loc.addressId ?: defAddr?.id
        )
    }

    suspend fun clearSearchHistory(): Result<Unit> = runApiCall {
        api.clearSearchHistory()
    }

    suspend fun getBookingInvoice(bookingId: String): Result<BookingInvoiceDto> = runApiCall {
        api.getBookingInvoice(bookingId)
    }

    suspend fun getOrderInvoice(orderId: String): Result<OrderInvoiceDto> = runApiCall {
        api.getOrderInvoice(orderId)
    }

    suspend fun getOrderContacts(orderId: String): Result<OrderContactsDto> = runApiCall {
        api.getOrderContacts(orderId)
    }

    suspend fun refreshOrderDetail(orderId: String): Result<Order?> = runApiCall {
        val detail = coroutineScope {
            val detailDeferred = async {
                runCatching { api.getOrderDetail(orderId) }.getOrNull()
            }
            val snapDeferred = async {
                runCatching { api.getOrderTracking(orderId) }.getOrNull()
            }
            val d = detailDeferred.await()
            val s = snapDeferred.await()
            if (d != null) {
                _orders.update { list ->
                    val existing = list.find { it.id == orderId }
                    val merged = if (existing != null) mergeOrderWithTracking(d, existing) else d
                    listOf(merged) + list.filterNot { it.id == orderId }
                }
            }
            if (s != null) {
                applyOrderTrackingSnapshot(orderId, s)
            }
            _orders.value.find { it.id == orderId } ?: d
        }
        detail
    }

    suspend fun reorderOrder(orderId: String): Result<String?> = runApiCall {
        val cartId = api.reorderOrder(orderId)
        if (!cartId.isNullOrBlank()) activeCartId = cartId
        cartId
    }

    suspend fun respondOrderSubstitution(orderId: String, orderItemId: String, accept: Boolean): Result<Unit> = runApiCall {
        api.respondOrderSubstitution(orderId, orderItemId, accept)
        val detail = runCatching { api.getOrderDetail(orderId) }.getOrNull()
        if (detail != null) {
            _orders.update { list -> listOf(detail) + list.filterNot { it.id == orderId } }
        }
    }

    suspend fun createBooking(
        provider: ServiceProvider,
        dateKey: String,
        slot: String,
        addressText: String,
        notes: String,
        paymentMethod: PaymentMethod,
        packageId: String? = null
    ): Result<String> = runApiCall {
        val resolvedPkgId = resolvePackageId(provider, packageId)
        val slotStart = resolveSlotStartIso(provider.id, resolvedPkgId, dateKey, slot)
        val activeAddress = resolveActiveAddress(addressText)
        val loc = prefs.getActiveLocationSnapshot()
        val (booking, _) = api.createBooking(
            providerId = provider.id,
            packageId = resolvedPkgId,
            slotStartIso = slotStart,
            dateKey = dateKey,
            slotLabel = slot,
            address = activeAddress,
            lat = activeAddress?.lat ?: loc.lat,
            lng = activeAddress?.lng ?: loc.lng,
            notes = notes,
            paymentMethod = paymentMethod,
            redeemCoins = false
        )
        _bookings.update { list -> listOf(booking) + list.filterNot { it.id == booking.id } }
        scope.launch { refreshAccountOrdersAndWallet() }
        booking.id
    }

    suspend fun prepareBookingRazorpay(
        provider: ServiceProvider,
        dateKey: String,
        slot: String,
        addressText: String,
        notes: String,
        packageId: String? = null
    ): Result<PendingOnlinePayment> = runApiCall {
        val resolvedPkgId = resolvePackageId(provider, packageId)
        val slotStart = resolveSlotStartIso(provider.id, resolvedPkgId, dateKey, slot)
        val activeAddress = resolveActiveAddress(addressText)
        val loc = prefs.getActiveLocationSnapshot()
        val (booking, totalPaise) = api.createBooking(
            providerId = provider.id,
            packageId = resolvedPkgId,
            slotStartIso = slotStart,
            dateKey = dateKey,
            slotLabel = slot,
            address = activeAddress,
            lat = activeAddress?.lat ?: loc.lat,
            lng = activeAddress?.lng ?: loc.lng,
            notes = notes,
            paymentMethod = PaymentMethod.RAZORPAY,
            redeemCoins = false
        )
        _bookings.update { list -> listOf(booking) + list.filterNot { it.id == booking.id } }
        val create = api.createPaymentIntent("booking", booking.id, totalPaise.coerceAtLeast(100L))
        prefs.savePendingPayment(
            PendingPaymentPref(
                purpose = "booking",
                referenceId = booking.id,
                paymentId = create.paymentId,
                razorpayOrderId = create.razorpayOrderId,
                amountPaise = create.amountPaise
            )
        )
        PendingOnlinePayment("booking", booking.id, create)
    }

    suspend fun cancelBooking(booking: Booking): Result<Unit> = runApiCall {
        api.cancelBooking(booking.id)
        refreshAccountOrdersAndWallet()
    }

    suspend fun rescheduleBooking(
        bookingId: String,
        dateKey: String,
        slotLabel: String,
        slotStartIso: String? = null
    ): Result<Booking> = runApiCall {
        val booking = _bookings.value.firstOrNull { it.id == bookingId }
            ?: api.getBookingDetail(bookingId)
        require(booking.packageId.isNotBlank()) { "Service package information is unavailable. Refresh the booking." }
        val start = slotStartIso ?: resolveSlotStartIso(booking.providerId, booking.packageId, dateKey, slotLabel)
        val updated = api.rescheduleBooking(bookingId, dateKey, slotLabel, start)
        _bookings.update { list -> listOf(updated) + list.filterNot { it.id == bookingId } }
        updated
    }

    suspend fun respondBookingExtra(bookingId: String, extraId: String, approve: Boolean): Result<Unit> = runApiCall {
        api.respondBookingExtra(bookingId, extraId, approve)
        val detail = runCatching { api.getBookingDetail(bookingId) }.getOrNull()
        if (detail != null) {
            _bookings.update { list -> listOf(detail) + list.filterNot { it.id == bookingId } }
        }
    }

    suspend fun getWarrantyClaims(bookingId: String): Result<List<WarrantyClaimDto>> = runApiCall {
        api.getWarrantyClaims(bookingId)
    }

    suspend fun createWarrantyClaim(
        bookingId: String,
        reason: String,
        description: String?
    ): Result<WarrantyClaimDto> = runApiCall {
        api.createWarrantyClaim(bookingId, reason, description)
    }

    suspend fun refreshSupportAndPrivacy() {
        val failures = mutableListOf<Pair<String, Throwable>>()
        coroutineScope {
            val refundsJob = async { fetchOrCapture("Could not load refunds", failures) { api.getRefunds() } }
            val ticketsJob = async { fetchOrCapture("Could not load support tickets", failures) { api.getTickets() } }
            val consentsJob = async { fetchOrCapture("Could not load consents", failures) { api.getConsents() } }
            val privacyJob = async { fetchOrCapture("Could not load privacy requests", failures) { api.getPrivacyRequests() } }
            refundsJob.await()?.let { _refunds.value = it }
            ticketsJob.await()?.let { _tickets.value = it }
            consentsJob.await()?.let { _consents.value = it }
            privacyJob.await()?.let { _privacyRequests.value = it }
            reportFirstError(failures)
        }
    }

    suspend fun createRefund(
        entityType: String,
        entityId: String,
        amountRupees: Long,
        reason: String
    ): Result<RefundRecord> = runApiCall {
        val created = api.createRefund(
            entityType = entityType,
            entityId = entityId,
            amountPaise = ApiJsonMapper.rupeesToPaise(amountRupees),
            reason = reason
        )
        _refunds.update { listOf(created) + it.filterNot { r -> r.id == created.id } }
        created
    }

    suspend fun getTicketDetail(ticketId: String): Result<SupportTicket> = runApiCall {
        val detail = api.getTicketDetail(ticketId)
        _tickets.update { list -> list.map { if (it.id == ticketId) detail else it } }
        detail
    }

    suspend fun createTicket(
        category: String,
        subject: String,
        description: String,
        orderId: String? = null,
        bookingId: String? = null
    ): Result<SupportTicket> = runApiCall {
        val created = api.createTicket(category, subject, description, orderId, bookingId)
        _tickets.update { listOf(created) + it.filterNot { t -> t.id == created.id } }
        created
    }

    suspend fun postTicketMessage(ticketId: String, message: String, language: String = "english"): Result<TicketMessage> = runApiCall {
        val sent = api.postTicketMessage(ticketId, message, language)
        runCatching { api.getTicketDetail(ticketId) }.getOrNull()?.let { detail ->
            _tickets.update { list -> list.map { if (it.id == ticketId) detail else it } }
        }
        sent
    }

    suspend fun updateTicketStatus(ticketId: String, status: String): Result<SupportTicket> = runApiCall {
        val updated = api.updateTicketStatus(ticketId, status)
        _tickets.update { list -> list.map { if (it.id == ticketId) updated else it } }
        updated
    }

    suspend fun escalateTicket(ticketId: String, reason: String? = null): Result<SupportTicket> = runApiCall {
        api.escalateTicket(ticketId, reason)
        val detail = api.getTicketDetail(ticketId)
        _tickets.update { list -> list.map { if (it.id == ticketId) detail else it } }
        detail
    }

    suspend fun requestAccountErasure(): Result<Unit> = runApiCall {
        api.createPrivacyRequest("erasure", "Customer requested account deletion in the Android app.")
        Unit
    }

    suspend fun recordConsent(purpose: String, granted: Boolean): Result<ConsentRecord> = runApiCall {
        val saved = api.recordConsent(purpose, granted)
        _consents.update { list -> listOf(saved) + list.filterNot { it.purpose == saved.purpose } }
        saved
    }

    suspend fun createPrivacyRequest(requestType: String, details: String): Result<PrivacyRequestDto> = runApiCall {
        val saved = api.createPrivacyRequest(requestType, details)
        _privacyRequests.update { listOf(saved) + it.filterNot { r -> r.id == saved.id } }
        saved
    }

    suspend fun prepareWalletTopupRazorpay(amountRupees: Long): Result<PendingOnlinePayment> = runApiCall {
        require(amountRupees in 10L..10_000L) { "Enter a valid amount between ₹10 and ₹10,000." }
        val paise = ApiJsonMapper.rupeesToPaise(amountRupees)
        val (topupId, finalPaise) = api.createWalletTopup(paise)
        val create = api.createPaymentIntent("wallet_topup", topupId, finalPaise)
        prefs.savePendingPayment(
            PendingPaymentPref(
                purpose = "wallet_topup",
                referenceId = topupId,
                paymentId = create.paymentId,
                razorpayOrderId = create.razorpayOrderId,
                amountPaise = create.amountPaise
            )
        )
        PendingOnlinePayment("wallet_topup", topupId, create)
    }

    suspend fun verifyRazorpayPayment(
        pending: PendingOnlinePayment,
        razorpayPaymentId: String,
        razorpayOrderId: String?,
        razorpaySignature: String?
    ): Result<Unit> = runApiCall {
        val rzpOrder = razorpayOrderId?.takeIf { it.isNotBlank() } ?: pending.paymentCreate.razorpayOrderId
        val verifyRes = if (!razorpaySignature.isNullOrBlank()) {
            runCatching {
                api.verifyPayment(
                    razorpayOrderId = rzpOrder,
                    razorpayPaymentId = razorpayPaymentId,
                    razorpaySignature = razorpaySignature,
                    paymentId = pending.paymentCreate.paymentId
                )
            }.getOrNull()
        } else null
        val result = when {
            verifyRes?.verified == true -> verifyRes
            pending.paymentCreate.paymentId.isNotBlank() -> api.syncPayment(pending.paymentCreate.paymentId)
            verifyRes != null -> verifyRes
            else -> throw QuickiApiException(400, "INVALID_SIGNATURE", "Payment verification details were incomplete.")
        }
        if (!result.verified) {
            throw QuickiApiException(
                402,
                "PAYMENT_PENDING",
                "Payment is still confirming (${result.status}). If money was deducted, it will update shortly."
            )
        }
        prefs.clearPendingPayment()
        refreshAccountOrdersAndWallet()
    }

    suspend fun verifyOrRecoverSavedPendingPayment(
        razorpayPaymentId: String,
        razorpayOrderId: String?,
        razorpaySignature: String?
    ): Result<String?> = runApiCall {
        val saved = prefs.getPendingPaymentSnapshot() ?: return@runApiCall null
        val rzpOrder = razorpayOrderId?.takeIf { it.isNotBlank() } ?: saved.razorpayOrderId
        val verifyRes = if (!razorpaySignature.isNullOrBlank()) {
            runCatching {
                api.verifyPayment(
                    razorpayOrderId = rzpOrder,
                    razorpayPaymentId = razorpayPaymentId,
                    razorpaySignature = razorpaySignature,
                    paymentId = saved.paymentId
                )
            }.getOrNull()
        } else null
        val result = if (verifyRes?.verified == true) verifyRes else api.syncPayment(saved.paymentId)
        if (!result.verified) {
            throw QuickiApiException(
                402,
                "PAYMENT_PENDING",
                "Payment is still confirming (${result.status}). If money was deducted, it will appear in your wallet shortly."
            )
        }
        prefs.clearPendingPayment()
        refreshAccountOrdersAndWallet()
        when (saved.purpose) {
            "wallet_topup" -> "₹${ApiJsonMapper.paiseToRupees(saved.amountPaise)} added to your Quiki Wallet!"
            "booking" -> "Booking payment verified!"
            else -> "Order payment verified!"
        }
    }

    suspend fun reconcilePendingPaymentAndReport(): Result<String?> = runApiCall {
        val pending = prefs.getPendingPaymentSnapshot() ?: return@runApiCall null
        val ageMs = System.currentTimeMillis() - pending.createdAtMs
        if (ageMs > 24L * 60L * 60L * 1000L) {
            prefs.clearPendingPayment()
            return@runApiCall null
        }
        val res = api.syncPayment(pending.paymentId)
        if (res.verified) {
            prefs.clearPendingPayment()
            refreshAccountOrdersAndWallet()
            when (pending.purpose) {
                "wallet_topup" -> "Payment confirmed! ₹${ApiJsonMapper.paiseToRupees(pending.amountPaise)} added to Quiki Wallet."
                "booking" -> "Booking payment confirmed!"
                else -> "Order payment confirmed!"
            }
        } else if (res.status.equals("failed", ignoreCase = true) || res.status.equals("cancelled", ignoreCase = true) || res.status.equals("expired", ignoreCase = true)) {
            prefs.clearPendingPayment()
            null
        } else {
            null
        }
    }

    suspend fun refreshWalletAndAccount(): Result<Unit> = runApiCall {
        refreshAccountOrdersAndWallet()
    }

    suspend fun clearPendingOnlinePayment() {
        prefs.clearPendingPayment()
    }

    suspend fun getPaymentStatus(paymentId: String): Result<PaymentStatusDto> = runApiCall {
        api.getPaymentStatus(paymentId)
    }

    suspend fun getRefundDetail(refundId: String): Result<RefundRecord> = runApiCall {
        val detail = api.getRefundDetail(refundId)
        _refunds.update { list -> listOf(detail) + list.filterNot { it.id == detail.id } }
        detail
    }

    suspend fun uploadProfileAvatar(base64DataUri: String, fileName: String): Result<String> = runApiCall {
        val uploaded = api.uploadImageKitMedia(base64DataUri, fileName, folder = "avatars")
        require(uploaded.url.isNotBlank()) { "Avatar upload returned an empty URL." }
        val updated = api.updateMe(avatarUrl = uploaded.url)
        _profile.update { curr -> (curr ?: updated).copy(photoUrl = updated.photoUrl ?: uploaded.url) }
        uploaded.url
    }

    suspend fun createSupportUploadIntent(
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): Result<StorageUploadIntentDto> = runApiCall {
        api.createStorageUploadIntent("support", fileName, mimeType, sizeBytes)
    }

    suspend fun confirmAndBindTicketAttachment(
        ticketId: String,
        objectKey: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): Result<Unit> = runApiCall {
        val confirmed = api.confirmStorageUpload(objectKey, bucket = "support")
        require(confirmed) { "Attachment verification failed." }
        api.bindTicketAttachment(ticketId, objectKey, fileName, mimeType, sizeBytes)
    }

    suspend fun requestAccountErasureAndLogout(): Result<Unit> = runApiCall {
        api.createPrivacyRequest("erasure", "User requested account and personal data deletion from Quiki Android app.")
        api.logout()
    }

    private suspend fun reconcilePendingPaymentIfAny() {
        val pending = prefs.getPendingPaymentSnapshot() ?: return
        val ageMs = System.currentTimeMillis() - pending.createdAtMs
        if (ageMs > 24L * 60L * 60L * 1000L) {
            prefs.clearPendingPayment()
            return
        }
        runCatching { api.syncPayment(pending.paymentId) }
            .onSuccess { res ->
                if (res.verified || res.status.equals("failed", ignoreCase = true) || res.status.equals("cancelled", ignoreCase = true)) {
                    prefs.clearPendingPayment()
                    if (res.verified) {
                        refreshAccountOrdersAndWallet()
                    }
                }
            }
    }

    suspend fun submitReview(
        targetId: String,
        targetType: String,
        sourceId: String,
        rating: Int,
        comment: String
    ): Result<Unit> = runApiCall {
        val normalizedType = when (targetType.trim().uppercase()) {
            "BOOKING", "PROVIDER" -> "provider"
            "ITEM", "PRODUCT" -> "item"
            "RIDER" -> "rider"
            else -> "store"
        }
        val isBooking = normalizedType == "provider"
        api.postReview(
            targetType = normalizedType,
            targetId = targetId,
            orderId = if (!isBooking && sourceId.isNotBlank()) sourceId else null,
            bookingId = if (isBooking && sourceId.isNotBlank()) sourceId else null,
            rating = rating,
            comment = comment
        )
        refreshAccountOrdersAndWallet()
    }

    fun startOrderTracking(orderId: String) {
        if (orderId.isBlank()) return
        orderTrackingJob?.cancel()
        orderTrackingJob = scope.launch {
            val token = prefs.getAuthSessionSnapshot().accessToken
            val snapshotDeferred = async {
                runCatching { api.getOrderTracking(orderId) }
                    .onFailure { reportError("Could not load live tracking", it) }
                    .getOrNull()
            }
            val detailDeferred = async {
                runCatching { api.getOrderDetail(orderId) }
                    .onFailure { reportError("Could not load order details", it) }
                    .getOrNull()
            }
            val detail = detailDeferred.await()
            if (detail != null) {
                _orders.update { list ->
                    val existing = list.find { it.id == orderId }
                    val merged = if (existing != null) mergeOrderWithTracking(detail, existing) else detail
                    listOf(merged) + list.filterNot { it.id == orderId }
                }
            }
            val snapshot = snapshotDeferred.await()
            if (snapshot != null) {
                applyOrderTrackingSnapshot(orderId, snapshot)
            }

            if (token.isNotBlank()) {
                val orderChannel = snapshot?.trackingChannel ?: "order:$orderId"
                launch {
                    wsClient.observeChannel(token, orderChannel)
                        .catch { }
                        .collect { ev ->
                            val statusRaw = ev.payload.optStringOrNull("status")
                            val eta = ev.payload.optLongCompat("eta_minutes", "etaMinutes", default = -1L).takeIf { it > 0L }
                            val riderName = ev.payload.optStringOrNull("rider_name", "riderName")
                            val riderPhone = ev.payload.optStringOrNull("rider_phone", "riderPhone")
                            val otp = ev.payload.optStringOrNull("delivery_otp", "delivery_otp_owner_only", "handover_otp", "otp")
                                ?.trim()
                                ?.takeIf { it.isNotBlank() && it != "0000" }
                            _orders.update { list ->
                                list.map { o ->
                                    if (o.id != orderId) o
                                    else o.copy(
                                        status = statusRaw?.let { ApiJsonMapper.mapOrderStatus(it).name } ?: o.status,
                                        etaMinutes = eta ?: o.etaMinutes,
                                        riderName = riderName ?: o.riderName,
                                        riderPhone = riderPhone ?: o.riderPhone,
                                        deliveryOtp = otp ?: o.deliveryOtp
                                    )
                                }
                            }
                        }
                }
                val riderChannel = snapshot?.riderChannel ?: "rider_location:$orderId"
                launch {
                    wsClient.observeChannel(token, riderChannel)
                        .catch { }
                        .collect { ev ->
                            val lat = ev.payload.optDoubleOrNull("lat", "latitude")
                            val lng = ev.payload.optDoubleOrNull("lng", "longitude")
                            val distKm = ev.payload.optDoubleOrNull("distance_km", "distanceKm")
                            val speedKmh = ev.payload.optDoubleOrNull("speed_kmh", "speedKmh")
                            val eta = ev.payload.optLongCompat("eta_minutes", "etaMinutes", default = -1L).takeIf { it > 0L }
                            if (lat != null && lng != null) {
                                _orders.update { list ->
                                    list.map { o ->
                                        if (o.id == orderId) o.copy(
                                            riderLat = lat,
                                            riderLng = lng,
                                            distanceKm = distKm ?: o.distanceKm,
                                            speedKmh = speedKmh ?: o.speedKmh,
                                            etaMinutes = eta ?: o.etaMinutes
                                        ) else o
                                    }
                                }
                            }
                        }
                }
            }

            // Gentle fallback poll while tracking screen stays open for active orders
            while (isActive) {
                delay(10_000L)
                val current = _orders.value.find { it.id == orderId } ?: break
                val st = ApiJsonMapper.mapOrderStatus(current.status)
                if (!st.active) break
                runCatching { api.getOrderTracking(orderId) }.getOrNull()?.let {
                    applyOrderTrackingSnapshot(orderId, it)
                }
            }
        }
    }

    fun stopOrderTracking() {
        orderTrackingJob?.cancel()
        orderTrackingJob = null
    }

    fun startBookingTracking(bookingId: String) {
        if (bookingId.isBlank()) return
        bookingTrackingJob?.cancel()
        bookingTrackingJob = scope.launch {
            val token = prefs.getAuthSessionSnapshot().accessToken
            val snapshot = runCatching { api.getBookingTracking(bookingId) }
                .onFailure { reportError("Could not load booking tracking", it) }
                .getOrNull()
            if (snapshot != null) {
                applyBookingTrackingSnapshot(bookingId, snapshot)
            }
            val detail = runCatching { api.getBookingDetail(bookingId) }
                .onFailure { reportError("Could not load booking details", it) }
                .getOrNull()
            if (detail != null) {
                _bookings.update { list -> listOf(detail) + list.filterNot { it.id == bookingId } }
            }
            if (token.isNotBlank()) {
                val channel = snapshot?.trackingChannel ?: "booking:$bookingId"
                launch {
                    wsClient.observeChannel(token, channel)
                        .catch { }
                        .collect { ev ->
                            val statusRaw = ev.payload.optStringOrNull("status")
                            val lat = ev.payload.optDoubleOrNull("lat", "latitude", "provider_lat")
                            val lng = ev.payload.optDoubleOrNull("lng", "longitude", "provider_lng")
                            _bookings.update { list ->
                                list.map { b ->
                                    if (b.id != bookingId) b
                                    else b.copy(
                                        status = statusRaw?.let { ApiJsonMapper.mapBookingStatus(it).name } ?: b.status,
                                        providerLat = lat ?: b.providerLat,
                                        providerLng = lng ?: b.providerLng
                                    )
                                }
                            }
                        }
                }
            }
            while (isActive) {
                delay(12_000L)
                val current = _bookings.value.find { it.id == bookingId } ?: break
                val st = ApiJsonMapper.mapBookingStatus(current.status)
                if (!st.active) break
                runCatching { api.getBookingTracking(bookingId) }.getOrNull()?.let {
                    applyBookingTrackingSnapshot(bookingId, it)
                }
            }
        }
    }

    fun stopBookingTracking() {
        bookingTrackingJob?.cancel()
        bookingTrackingJob = null
    }

    @SuppressLint("HardwareIds")
    suspend fun syncDeviceTokenIfAvailable() {
        val fcm = prefs.getFcmTokenSnapshot()
        if (fcm.isBlank()) return
        val session = prefs.getAuthSessionSnapshot()
        if (!session.isAuthenticated) return
        val deviceId = "android_${session.userId.take(16)}"
        runCatching { api.registerDeviceToken(fcm, deviceId) }
    }

    private fun startNotificationsRealtime() {
        notifWsJob?.cancel()
        notifWsJob = scope.launch {
            val session = prefs.getAuthSessionSnapshot()
            if (!session.isAuthenticated || session.userId.isBlank()) return@launch
            wsClient.observeChannel(session.accessToken, "notifications:${session.userId}")
                .catch { }
                .collect { ev ->
                    val notif = ApiJsonMapper.parseNotification(ev.payload)
                    if (notif.id.isNotBlank() || notif.title.isNotBlank()) {
                        _notifications.update { list ->
                            listOf(notif) + list.filterNot { it.id.isNotBlank() && it.id == notif.id }
                        }
                    }
                }
        }
    }

    private fun applyOrderTrackingSnapshot(orderId: String, snap: TrackingSnapshotDto) {
        _orders.update { list ->
            list.map { o ->
                if (o.id != orderId) o
                else o.copy(
                    status = snap.status.takeIf { it.isNotBlank() }?.let { ApiJsonMapper.mapOrderStatus(it).name } ?: o.status,
                    etaMinutes = snap.etaMinutes?.takeIf { it > 0L } ?: o.etaMinutes,
                    distanceKm = snap.distanceKm ?: o.distanceKm,
                    speedKmh = snap.speedKmh ?: o.speedKmh,
                    riderName = snap.riderName?.takeIf { it.isNotBlank() } ?: o.riderName,
                    riderPhone = snap.riderPhone?.takeIf { it.isNotBlank() } ?: o.riderPhone,
                    riderLat = snap.riderLat ?: o.riderLat,
                    riderLng = snap.riderLng ?: o.riderLng,
                    pickupLat = snap.pickupLat ?: o.pickupLat,
                    pickupLng = snap.pickupLng ?: o.pickupLng,
                    dropLat = snap.dropLat ?: o.dropLat,
                    dropLng = snap.dropLng ?: o.dropLng,
                    trackingChannel = snap.trackingChannel ?: o.trackingChannel,
                    riderChannel = snap.riderChannel ?: o.riderChannel,
                    deliveryOtp = snap.deliveryOtp?.takeIf { it.isNotBlank() && it != "0000" } ?: o.deliveryOtp
                )
            }
        }
    }

    private fun applyBookingTrackingSnapshot(bookingId: String, snap: TrackingSnapshotDto) {
        _bookings.update { list ->
            list.map { b ->
                if (b.id != bookingId) b
                else b.copy(
                    status = snap.status.takeIf { it.isNotBlank() }?.let { ApiJsonMapper.mapBookingStatus(it).name } ?: b.status,
                    providerLat = snap.riderLat ?: b.providerLat,
                    providerLng = snap.riderLng ?: b.providerLng,
                    dropLat = snap.dropLat ?: b.dropLat,
                    dropLng = snap.dropLng ?: b.dropLng,
                    trackingChannel = snap.trackingChannel ?: b.trackingChannel
                )
            }
        }
    }

    private fun mergeOrderWithTracking(fresh: Order, old: Order): Order = fresh.copy(
        deliveryOtp = fresh.deliveryOtp.takeIf { it.isNotBlank() && it != "0000" }
            ?: old.deliveryOtp.takeIf { it.isNotBlank() && it != "0000" }.orEmpty(),
        etaMinutes = if (fresh.etaMinutes > 0L) fresh.etaMinutes else old.etaMinutes,
        distanceKm = fresh.distanceKm ?: old.distanceKm,
        speedKmh = fresh.speedKmh ?: old.speedKmh,
        riderName = fresh.riderName?.takeIf { it.isNotBlank() } ?: old.riderName,
        riderPhone = fresh.riderPhone?.takeIf { it.isNotBlank() } ?: old.riderPhone,
        riderLat = fresh.riderLat ?: old.riderLat,
        riderLng = fresh.riderLng ?: old.riderLng,
        pickupLat = fresh.pickupLat ?: old.pickupLat,
        pickupLng = fresh.pickupLng ?: old.pickupLng,
        dropLat = fresh.dropLat ?: old.dropLat,
        dropLng = fresh.dropLng ?: old.dropLng,
        items = fresh.items.ifEmpty { old.items },
        addressText = fresh.addressText.ifBlank { old.addressText },
        storeName = fresh.storeName.takeIf { it.isNotBlank() && it != "Quiki Store" } ?: old.storeName.ifBlank { fresh.storeName }
    )

    private fun resolveActiveAddress(addressText: String): Address? {
        val clean = addressText.trim()
        return _addresses.value.firstOrNull {
            it.formattedLine.equals(clean, ignoreCase = true) ||
                it.fullAddress.equals(clean, ignoreCase = true)
        } ?: _addresses.value.firstOrNull { it.defaultAddress }
            ?: _addresses.value.firstOrNull()
    }

    private fun resolvePackageId(provider: ServiceProvider, explicitPackageId: String?): String {
        if (!explicitPackageId.isNullOrBlank()) return explicitPackageId
        val matching = _packages.value.firstOrNull { it.id in provider.packageIds }
            ?: _packages.value.firstOrNull {
                provider.packageIds.isEmpty() && it.serviceType.name.equals(provider.serviceType, ignoreCase = true)
            }
        return matching?.id ?: throw QuickiApiException(
            422,
            "VALIDATION_ERROR",
            "Please select a service package for ${provider.name} to complete this booking."
        )
    }

    private suspend fun resolveSlotStartIso(providerId: String, packageId: String, dateKey: String, slotLabel: String): String {
        val options = api.getProviderSlots(providerId, packageId, dateKey)
        return options.firstOrNull { it.available && it.label.equals(slotLabel, ignoreCase = true) }?.startIso
            ?: throw QuickiApiException(409, "SLOT_TAKEN", "This time slot is no longer available. Please select another.")
    }

    private suspend fun <T> runApiCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }
}
