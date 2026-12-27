package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.GitHubReleaseUpdateChecker
import com.example.core.QuickiPrefsDataStore
import com.example.core.RemoteAppRelease
import com.example.core.safeEnum
import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CartItem
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.CategoryBrowseResult
import com.example.data.model.CoinTransaction
import com.example.data.model.ConsentRecord
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.ItemVariant
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.OrderContactsDto
import com.example.data.model.BookingInvoiceDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.remote.HomeHeaderDto
import com.example.data.remote.OrderShareLinkDto
import com.example.data.remote.SearchSuggestionsDto
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PrivacyRequestDto
import com.example.data.model.ReferralsSummaryDto
import com.example.data.model.RefundRecord
import com.example.data.model.Review
import com.example.data.model.ServiceProvider
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.SupportTicket
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.model.WalletTransaction
import com.example.data.model.WarrantyClaimDto
import com.example.data.remote.QuickiApiException
import com.example.data.remote.QuoteResult
import com.example.data.remote.ServiceabilityResultDto
import com.example.data.remote.ZoneDto
import com.example.data.repository.PendingOnlinePayment
import com.example.data.repository.QuickiRepository
import com.example.data.model.ServicePackage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PendingCartAdd(
    val store: Store,
    val item: StoreItem,
    val addOns: List<ItemAddOn>,
    val quantity: Int,
    val selectedVariant: ItemVariant? = null
)

data class ToastEvent(
    val message: String,
    val isError: Boolean = false
)

class QuickiViewModel(
    private val repository: QuickiRepository,
    private val prefs: QuickiPrefsDataStore,
    val currentUserId: String,
    private val userEmail: String,
    private val userDisplayName: String,
    private val userPhotoUrl: String?,
    val isCloudAccount: Boolean = true,
    private val onSystemNotify: ((title: String, body: String, notificationId: Int, deepLinkRoute: String?) -> Unit)? = null
) : ViewModel() {

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L
    }

    private val _activeVertical = MutableStateFlow(Vertical.FOOD)
    val activeVertical: StateFlow<Vertical> = _activeVertical.asStateFlow()

    private val _foodCart = MutableStateFlow(CartState(vertical = Vertical.FOOD))
    private val _groceryCart = MutableStateFlow(CartState(vertical = Vertical.GROCERY))

    val cart: StateFlow<CartState> = combine(_activeVertical, _foodCart, _groceryCart) { v, f, g ->
        when (v) {
            Vertical.FOOD -> f
            Vertical.GROCERY -> g
            Vertical.SERVICES -> CartState(vertical = Vertical.SERVICES)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CartState())

    private fun cartFlowFor(vertical: Vertical): MutableStateFlow<CartState>? = when (vertical) {
        Vertical.FOOD -> _foodCart
        Vertical.GROCERY -> _groceryCart
        Vertical.SERVICES -> null
    }

    private fun activeCartFlow(): MutableStateFlow<CartState>? = cartFlowFor(_activeVertical.value)

    private val _pendingCartAdd = MutableStateFlow<PendingCartAdd?>(null)
    val pendingCartAdd: StateFlow<PendingCartAdd?> = _pendingCartAdd.asStateFlow()

    private val _isPlacingOrder = MutableStateFlow(false)
    val isPlacingOrder: StateFlow<Boolean> = _isPlacingOrder.asStateFlow()

    private val _isCreatingBooking = MutableStateFlow(false)
    val isCreatingBooking: StateFlow<Boolean> = _isCreatingBooking.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isSavingAddress = MutableStateFlow(false)
    val isSavingAddress: StateFlow<Boolean> = _isSavingAddress.asStateFlow()

    val locationConfirmed: StateFlow<Boolean> = prefs.locationConfirmed
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private var lastRefreshMs = 0L

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    val isApiMode: Boolean get() = repository.isApiMode

    private fun friendlyError(error: Throwable, fallback: String): String {
        val apiErr = generateSequence(error) { it.cause }
            .filterIsInstance<QuickiApiException>()
            .firstOrNull()
        if (apiErr != null) return apiErr.toUserFriendlyMessage()
        return error.message?.takeIf { it.isNotBlank() } ?: fallback
    }

    private val _retrySeed = MutableStateFlow(0)
    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()
    private val _toastEvents = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 24)
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()
    private val recentErrors = mutableMapOf<String, Long>()

    private var liveSearchJob: kotlinx.coroutines.Job? = null

    val serviceabilityState: StateFlow<ServiceabilityResultDto?> = repository.observeServiceability()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
    val serviceabilityWarning: StateFlow<String?> = repository.observeServiceabilityWarning()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
    val zonesState: StateFlow<List<ZoneDto>> = repository.observeZones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private fun <T> Flow<T>.asUiState(fallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(friendlyError(error, fallback)))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _githubRelease = MutableStateFlow<RemoteAppRelease?>(null)

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    val config: StateFlow<AppConfig> = combine(
        repository.observeConfig().catch { emit(AppConfig()) },
        _githubRelease
    ) { remoteConfig, ghRelease ->
        GitHubReleaseUpdateChecker.mergeWithConfig(remoteConfig, ghRelease)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppConfig())

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("Could not load profile.")

    val addresses: StateFlow<UiState<List<Address>>> =
        repository.observeAddresses(currentUserId).asUiState("Could not load addresses.")

    val storesState: StateFlow<UiState<List<Store>>> =
        _retrySeed.flatMapLatest { repository.observeStores() }.asUiState("Could not load stores.")

    val providersState: StateFlow<UiState<List<ServiceProvider>>> =
        _retrySeed.flatMapLatest { repository.observeProviders() }.asUiState("Could not load service providers.")

    val bannersState: StateFlow<UiState<List<Banner>>> =
        _retrySeed.flatMapLatest { repository.observeBanners() }.asUiState("Could not load banners.")

    val categoriesState: StateFlow<List<CategoryItem>> =
        _retrySeed.flatMapLatest { repository.observeCategories() }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _categoryBrowseState = MutableStateFlow<UiState<CategoryBrowseResult>>(UiState.Loading)
    val categoryBrowseState: StateFlow<UiState<CategoryBrowseResult>> = _categoryBrowseState.asStateFlow()

    fun loadCategoryBrowse(category: CategoryItem) {
        if (!repository.isApiMode || category.id.isBlank()) return
        viewModelScope.launch {
            _categoryBrowseState.value = UiState.Loading
            repository.loadApiCategoryBrowse(category.id)
                .onSuccess { _categoryBrowseState.value = UiState.Success(it) }
                .onFailure {
                    _categoryBrowseState.value = UiState.Error(friendlyError(it, "Could not load this category."))
                    emitError(friendlyError(it, "Could not load this category."))
                }
        }
    }

    val couponsState: StateFlow<UiState<List<Coupon>>> =
        _retrySeed.flatMapLatest { repository.observeCoupons() }.asUiState("Could not load coupons.")

    val referralsSummaryState: StateFlow<ReferralsSummaryDto?> =
        repository.observeReferralsSummary()
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val ticketsState: StateFlow<List<SupportTicket>> =
        repository.observeTickets()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val refundsState: StateFlow<List<RefundRecord>> =
        repository.observeRefunds()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val consentsState: StateFlow<List<ConsentRecord>> =
        repository.observeConsents()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val privacyRequestsState: StateFlow<List<PrivacyRequestDto>> =
        repository.observePrivacyRequests()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _activeQuoteState = MutableStateFlow<QuoteResult?>(null)
    val activeQuoteState: StateFlow<QuoteResult?> = _activeQuoteState.asStateFlow()

    private val _quoteLoading = MutableStateFlow(false)
    val quoteLoading: StateFlow<Boolean> = _quoteLoading.asStateFlow()

    private val _quoteError = MutableStateFlow<String?>(null)
    val quoteError: StateFlow<String?> = _quoteError.asStateFlow()

    val homeHeadersState: StateFlow<Map<Vertical, HomeHeaderDto>> =
        repository.observeHomeHeaders()
            .catch { emit(emptyMap()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    private val _selectedOrderInvoice = MutableStateFlow<OrderInvoiceDto?>(null)
    val selectedOrderInvoice: StateFlow<OrderInvoiceDto?> = _selectedOrderInvoice.asStateFlow()

    private val _selectedBookingInvoice = MutableStateFlow<BookingInvoiceDto?>(null)
    val selectedBookingInvoice: StateFlow<BookingInvoiceDto?> = _selectedBookingInvoice.asStateFlow()

    private val _storeSuggestions = MutableStateFlow<List<StoreItem>>(emptyList())
    val storeSuggestions: StateFlow<List<StoreItem>> = _storeSuggestions.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<SearchSuggestionsDto?>(null)
    val searchSuggestions: StateFlow<SearchSuggestionsDto?> = _searchSuggestions.asStateFlow()

    private val _selectedOrderContacts = MutableStateFlow<OrderContactsDto?>(null)
    val selectedOrderContacts: StateFlow<OrderContactsDto?> = _selectedOrderContacts.asStateFlow()

    private val _bookingWarrantyClaims = MutableStateFlow<Map<String, List<WarrantyClaimDto>>>(emptyMap())
    val bookingWarrantyClaims: StateFlow<Map<String, List<WarrantyClaimDto>>> = _bookingWarrantyClaims.asStateFlow()

    private val _selectedTicketDetail = MutableStateFlow<SupportTicket?>(null)
    val selectedTicketDetail: StateFlow<SupportTicket?> = _selectedTicketDetail.asStateFlow()

    val servicePackagesState: StateFlow<List<ServicePackage>> = (
        repository.observePackages() ?: flowOf(emptyList())
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /**
     * Gentle swipe-to-refresh: keeps existing content visible, avoids spamming
     * network requests with a 3-second cooldown, and settles smoothly (~550ms).
     */
    fun refreshCatalog(force: Boolean = false) {
        if (_isRefreshing.value) return
        val now = System.currentTimeMillis()
        if (!force && (now - lastRefreshMs) < 3_000L) {
            viewModelScope.launch {
                _isRefreshing.value = true
                delay(420L)
                _isRefreshing.value = false
            }
            return
        }
        lastRefreshMs = now
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.refreshApiDiscovery()
                    .onFailure { emitError(friendlyError(it, "Could not refresh catalog.")) }
                delay(450L)
            } catch (_: Exception) {
                // Keep current UI intact on transient refresh hiccups
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    val ordersState: StateFlow<UiState<List<Order>>> =
        repository.observeOrders(currentUserId).asUiState("Could not load orders.")

    val bookingsState: StateFlow<UiState<List<Booking>>> =
        repository.observeBookings(currentUserId).asUiState("Could not load bookings.")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).asUiState("Could not load notifications.")

    val coinTransactionsState: StateFlow<UiState<List<CoinTransaction>>> =
        repository.observeCoinTransactions(currentUserId).asUiState("Could not load coins ledger.")

    val walletTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeWalletTransactions(currentUserId).asUiState("Could not load wallet transactions.")

    val recentSearches: StateFlow<List<String>> = prefs.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val onboardingDone: StateFlow<Boolean> = prefs.onboardingDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

    val verifiedPhone: StateFlow<String> = prefs.verifiedPhone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), "")

    private val _selectedStoreItems = MutableStateFlow<UiState<List<StoreItem>>>(UiState.Loading)
    val selectedStoreItems: StateFlow<UiState<List<StoreItem>>> = _selectedStoreItems.asStateFlow()

    private var storeItemsJob: kotlinx.coroutines.Job? = null
    private var reviewsJob: kotlinx.coroutines.Job? = null

    private val _targetReviews = MutableStateFlow<UiState<List<Review>>>(UiState.Loading)
    val targetReviews: StateFlow<UiState<List<Review>>> = _targetReviews.asStateFlow()

    private val _lockedSlots = MutableStateFlow<Set<String>>(emptySet())
    val lockedSlots: StateFlow<Set<String>> = _lockedSlots.asStateFlow()
    private val _loadingSlots = MutableStateFlow(false)
    val loadingSlots: StateFlow<Boolean> = _loadingSlots.asStateFlow()
    private val _liveSlotLabels = MutableStateFlow<List<String>>(emptyList())
    val liveSlotLabels: StateFlow<List<String>> = _liveSlotLabels.asStateFlow()
    private var liveSlotsJob: kotlinx.coroutines.Job? = null

    // Cached items from all stores for Favorites & Search
    private val _storeItemsCache = MutableStateFlow<Map<String, List<StoreItem>>>(emptyMap())
    val storeItemsCache: StateFlow<Map<String, List<StoreItem>>> = _storeItemsCache.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val allItemsState: StateFlow<UiState<List<StoreItem>>> = (
        repository.observeLocalAllItems()
            ?.onEach { items -> _storeItemsCache.value = items.groupBy { it.storeId } }
            ?.asUiState("Could not load catalog items.")
            ?: storesState.flatMapLatest { state ->
                when (state) {
                    is UiState.Loading -> flowOf(UiState.Loading)
                    is UiState.Error -> flowOf(state)
                    is UiState.Success -> {
                        val stores = state.data
                        if (stores.isEmpty()) {
                            flowOf(UiState.Success(emptyList()))
                        } else {
                            combine(
                                stores.map { store ->
                                    repository.observeStoreItems(store.id)
                                        .catch { emit(emptyList()) }
                                }
                            ) { perStoreLists ->
                                val all = perStoreLists.toList().flatten()
                                _storeItemsCache.value = all.groupBy { it.storeId }
                                UiState.Success(all)
                            }
                        }
                    }
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)
        )

    init {
        viewModelScope.launch {
            val savedCart = runCatching { prefs.loadCartState(currentUserId) }.getOrNull()
            if (savedCart != null && !savedCart.empty) {
                val target = cartFlowFor(savedCart.vertical)
                if (target != null && target.value.empty) {
                    target.value = savedCart
                }
            }
        }
        viewModelScope.launch {
            repository.observeApiErrors().collect { msg ->
                emitError(msg)
            }
        }
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.bootstrapApi()
                    .onFailure { err -> emitError(friendlyError(err, "Unable to sync live Quiki data.")) }
            } finally {
                _isRefreshing.value = false
            }
        }
        viewModelScope.launch {
            prefs.lastVertical.collect { saved ->
                _activeVertical.value = if (saved == Vertical.FOOD) Vertical.FOOD else Vertical.FOOD
            }
        }
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(
        manual: Boolean = true,
        onResult: ((hasUpdate: Boolean) -> Unit)? = null
    ) {
        if (_isCheckingUpdate.value) return
        _isCheckingUpdate.value = true
        viewModelScope.launch {
            val latest = runCatching { GitHubReleaseUpdateChecker.fetchLatestRelease() }.getOrNull()
            if (latest != null) {
                _githubRelease.value = latest
            }
            val merged = GitHubReleaseUpdateChecker.mergeWithConfig(config.value, latest)
            val currentCode = com.example.BuildConfig.VERSION_CODE.toLong()
            val hasUpdate = merged.latestVersionCode > currentCode
            if (manual && !hasUpdate) {
                if (latest == null) {
                    emitMessage("Couldn't check for updates right now. Quiki v${com.example.BuildConfig.VERSION_NAME} is installed.")
                } else {
                    emitMessage("You're on the latest version of Quiki (v${com.example.BuildConfig.VERSION_NAME}).")
                }
            }
            onResult?.invoke(hasUpdate)
            _isCheckingUpdate.value = false
        }
    }

    private fun persistCartAsync() {
        val snapshot = cart.value
        viewModelScope.launch {
            runCatching { prefs.saveCartState(currentUserId, snapshot) }
        }
    }

    fun emitMessage(message: String) {
        if (message.isBlank()) return
        _snackbar.tryEmit(message)
        _toastEvents.tryEmit(ToastEvent(message = message, isError = false))
    }

    fun emitError(message: String) {
        val clean = message.trim()
        if (clean.isBlank()) return
        val now = System.currentTimeMillis()
        synchronized(recentErrors) {
            recentErrors.entries.removeAll { now - it.value > 8_000L }
            val last = recentErrors[clean]
            if (last != null && now - last < 3_500L) return
            recentErrors[clean] = now
        }
        _snackbar.tryEmit(clean)
        _toastEvents.tryEmit(ToastEvent(message = clean, isError = true))
    }

    fun setVertical(vertical: Vertical) {
        if (vertical == Vertical.GROCERY || vertical == Vertical.SERVICES) {
            val msg = "${vertical.label} is coming soon in your region!"
            _snackbar.tryEmit(msg)
            _toastEvents.tryEmit(ToastEvent(message = msg, isError = false))
            return
        }
        _activeVertical.value = vertical
        viewModelScope.launch { prefs.setLastVertical(vertical) }
    }

    fun loadStoreItems(storeId: String) {
        storeItemsJob?.cancel()
        _selectedStoreItems.value = UiState.Loading
        if (repository.isApiMode) {
            viewModelScope.launch {
                repository.loadApiStoreMenu(storeId)
                    .onFailure { emitError(friendlyError(it, "Could not load store menu.")) }
            }
        }
        storeItemsJob = viewModelScope.launch {
            repository.observeStoreItems(storeId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _selectedStoreItems.value = UiState.Error(
                        friendlyError(error, "Could not load menu.")
                    )
                }
                .collect { items ->
                    _selectedStoreItems.value = UiState.Success(items)
                    _storeItemsCache.update { it + (storeId to items) }
                }
        }
    }

    fun loadReviewsForTarget(targetId: String, targetType: String = "store") {
        reviewsJob?.cancel()
        _targetReviews.value = UiState.Loading
        viewModelScope.launch {
            repository.loadApiReviews(targetId, targetType)
        }
        reviewsJob = viewModelScope.launch {
            repository.observeReviewsForTarget(targetId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _targetReviews.value = UiState.Error(
                        friendlyError(error, "Could not load reviews.")
                    )
                }
                .collect { _targetReviews.value = UiState.Success(it) }
        }
    }

    fun loadLiveSlots(providerId: String, packageId: String?, dateKey: String) {
        liveSlotsJob?.cancel()
        _liveSlotLabels.value = emptyList()
        if (packageId.isNullOrBlank()) {
            _loadingSlots.value = false
            return
        }
        liveSlotsJob = viewModelScope.launch {
            _loadingSlots.value = true
            try {
                repository.fetchLiveSlots(providerId, packageId, dateKey)
                    .onSuccess { slots -> _liveSlotLabels.value = slots.filter { it.available }.map { it.label }.distinct() }
                    .onFailure { emitError(friendlyError(it, "Could not load available slots.")) }
            } finally {
                _loadingSlots.value = false
            }
        }
    }

        fun loadLockedSlots(providerId: String, dateKey: String, packageId: String? = null) {
        viewModelScope.launch {
            _loadingSlots.value = true
            repository.fetchLockedSlots(providerId, dateKey, packageId)
                .onSuccess { _lockedSlots.value = it }
                .onFailure { emitError(friendlyError(it, "Could not check slots.")) }
            _loadingSlots.value = false
        }
    }

    // --- Search ---

    fun searchCatalogLive(query: String) {
        if (!repository.isApiMode) return
        liveSearchJob?.cancel()
        val clean = query.trim()
        if (clean.length < 2) return
        liveSearchJob = viewModelScope.launch {
            delay(320L)
            repository.searchApi(clean)
        }
    }

    fun saveRecentSearch(query: String) {
        viewModelScope.launch { prefs.addRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            prefs.clearRecentSearches()
            if (repository.isApiMode) {
                repository.clearSearchHistory()
            }
            _searchSuggestions.value = _searchSuggestions.value?.copy(recentSearches = emptyList())
        }
    }

    fun loadSearchSuggestions() {
        if (!repository.isApiMode) return
        viewModelScope.launch {
            repository.getSearchSuggestions()
                .onSuccess { _searchSuggestions.value = it }
        }
    }

    fun loadStoreSuggestions(storeId: String?, excludeItemIds: List<String>) {
        if (!repository.isApiMode || storeId.isNullOrBlank()) {
            _storeSuggestions.value = emptyList()
            return
        }
        viewModelScope.launch {
            repository.getStoreSuggestions(storeId, excludeItemIds)
                .onSuccess { _storeSuggestions.value = it }
        }
    }

    // --- Cart (Single-store enforced) ---

    fun addToCart(
        store: Store,
        item: StoreItem,
        selectedAddOns: List<ItemAddOn> = emptyList(),
        quantity: Int = 1,
        selectedVariant: ItemVariant? = null
    ) {
        if (!store.open) {
            emitMessage("${store.name} is currently closed and unavailable.")
            return
        }
        val effectiveStock = selectedVariant?.stock ?: item.stock
        if (effectiveStock <= 0L) {
            emitMessage("${item.name} is currently out of stock.")
            return
        }
        val vert = safeEnum(store.vertical, Vertical.FOOD)
        val flow = cartFlowFor(vert)
        if (flow == null) {
            emitMessage("Home services are booked directly without a cart.")
            return
        }
        val current = flow.value
        val replacingStore = current.storeId != null && current.storeId != store.id && current.items.isNotEmpty()
        applyAddToCart(store, item, selectedAddOns, quantity, selectedVariant, clearFirst = replacingStore)
        if (replacingStore) {
            emitMessage("${vert.name.lowercase().replaceFirstChar { it.uppercaseChar() }} cart replaced with ${store.name}.")
        }
    }

    fun confirmReplaceCartStore() {
        val pending = _pendingCartAdd.value ?: return
        _pendingCartAdd.value = null
        applyAddToCart(pending.store, pending.item, pending.addOns, pending.quantity, pending.selectedVariant, clearFirst = true)
    }

    fun dismissReplaceCartStore() {
        _pendingCartAdd.value = null
    }

    private fun applyAddToCart(
        store: Store,
        item: StoreItem,
        selectedAddOns: List<ItemAddOn>,
        quantity: Int,
        selectedVariant: ItemVariant?,
        clearFirst: Boolean
    ) {
        val resolvedVariant = selectedVariant ?: item.variants.firstOrNull { it.id == item.defaultVariantId } ?: item.variants.firstOrNull()
        val variantId = resolvedVariant?.id ?: item.defaultVariantId
        val variantLabel = resolvedVariant?.name?.takeIf { it.isNotBlank() }
        val unitPrice = (resolvedVariant?.price ?: item.price).toInt()
        val maxStock = (resolvedVariant?.stock ?: item.stock).toInt().coerceAtLeast(1)
        val addOnNames = selectedAddOns.map { it.name }.sorted()
        val addOnTotal = selectedAddOns.sumOf { it.price.toInt() }
        val cartKey = listOf(item.id, variantId.orEmpty(), addOnNames.joinToString(",")).joinToString("|")
        val vertical = safeEnum(store.vertical, Vertical.FOOD)
        val targetFlow = cartFlowFor(vertical) ?: return

        targetFlow.update { state ->
            val baseItems = if (clearFirst || state.storeId != store.id) emptyList() else state.items
            val existingTotalForItem = baseItems.filter { it.itemId == item.id && it.variantId == variantId }.sumOf { it.quantity }
            val allowedToAdd = (maxStock - existingTotalForItem).coerceAtLeast(0)
            if (allowedToAdd <= 0) {
                emitMessage("Max stock ($maxStock) reached for ${item.name}.")
                return@update state
            }
            val qtyToAdd = quantity.coerceAtMost(allowedToAdd)
            val existing = baseItems.find { it.key == cartKey }
            val updatedItems = if (existing != null) {
                baseItems.map {
                    if (it.key == cartKey) it.copy(quantity = it.quantity + qtyToAdd, maxStock = maxStock) else it
                }
            } else {
                baseItems + CartItem(
                    key = cartKey,
                    itemId = item.id,
                    name = item.name,
                    unitPrice = unitPrice,
                    addOnTotal = addOnTotal,
                    selectedAddOns = addOnNames,
                    quantity = qtyToAdd,
                    maxStock = maxStock,
                    veg = item.veg,
                    unitLabel = variantLabel ?: item.unitLabel.orEmpty(),
                    variantId = variantId,
                    addonIds = selectedAddOns.map { it.id }.filter { it.isNotBlank() }
                )
            }
            val baseCoupon = if (clearFirst || state.storeId != store.id) null else state.appliedCoupon
            CartState(
                storeId = store.id,
                storeName = store.name,
                vertical = vertical,
                items = updatedItems,
                appliedCoupon = baseCoupon
            )
        }
        persistCartAsync()
    }

    fun decrementCartItem(cartKey: String) {
        val targetFlow = activeCartFlow() ?: return
        targetFlow.update { state ->
            val updated = state.items.mapNotNull {
                if (it.key == cartKey) {
                    if (it.quantity <= 1) null else it.copy(quantity = it.quantity - 1)
                } else it
            }
            if (updated.isEmpty()) CartState() else state.copy(items = updated)
        }
        persistCartAsync()
    }

    fun incrementCartItem(cartKey: String) {
        val targetFlow = activeCartFlow() ?: return
        targetFlow.update { state ->
            val target = state.items.find { it.key == cartKey } ?: return@update state
            val totalForItem = state.items.filter { it.itemId == target.itemId }.sumOf { it.quantity }
            if (totalForItem >= target.maxStock) {
                emitMessage("Only ${target.maxStock} in stock.")
                return@update state
            }
            state.copy(
                items = state.items.map {
                    if (it.key == cartKey) it.copy(quantity = it.quantity + 1) else it
                }
            )
        }
        persistCartAsync()
    }

    fun decrementItemById(itemId: String) {
        val firstMatch = cart.value.items.lastOrNull { it.itemId == itemId } ?: return
        decrementCartItem(firstMatch.key)
    }

    fun quantityInCartForItem(itemId: String): Int =
        cart.value.items.filter { it.itemId == itemId }.sumOf { it.quantity }

    fun applyCoupon(coupon: Coupon) {
        val targetFlow = activeCartFlow() ?: return
        val state = targetFlow.value
        val discount = coupon.computeDiscount(state.subtotal, state.vertical.name)
        if (discount <= 0) {
            emitMessage("Add items worth ₹${coupon.minOrder} to apply ${coupon.code}.")
            return
        }
        targetFlow.update { it.copy(appliedCoupon = coupon) }
        persistCartAsync()
    }

    fun validateAndApplyCouponCode(code: String, onSuccess: () -> Unit = {}) {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) {
            emitMessage("Enter a promo code.")
            return
        }
        val targetFlow = activeCartFlow()
        val state = targetFlow?.value ?: CartState()
        if (state.empty || targetFlow == null) {
            emitMessage("Add items to your cart first.")
            return
        }
        if (!repository.isApiMode) {
            val found = (couponsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.code.equals(clean, ignoreCase = true) }
            if (found != null) {
                applyCoupon(found)
                onSuccess()
            } else {
                emitMessage("Coupon $clean not found.")
            }
            return
        }
        viewModelScope.launch {
            repository.validateCouponCode(clean, state.subtotal, state.storeId, state.vertical)
                .onSuccess { coupon ->
                    targetFlow.update { it.copy(appliedCoupon = coupon) }
                    persistCartAsync()
                    emitMessage("${coupon.code} applied!")
                    onSuccess()
                }
                .onFailure { err ->
                    emitError(friendlyError(err, "Coupon $clean is not valid for this cart."))
                }
        }
    }

    fun removeCoupon() {
        activeCartFlow()?.update { it.copy(appliedCoupon = null) }
        persistCartAsync()
    }

    fun toggleRedeemCoins() {
        activeCartFlow()?.update { it.copy(redeemCoins = !it.redeemCoins) }
        persistCartAsync()
    }

    fun claimDailyCheckIn() {
        viewModelScope.launch {
            repository.claimDailyCheckIn()
                .onSuccess { reward -> emitMessage("Claimed +$reward Quiki Coins!") }
                .onFailure { err -> emitError(friendlyError(err, "Could not claim daily check-in.")) }
        }
    }

    fun applyReferralCode(code: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.applyReferralCode(code)
                .onSuccess { reward ->
                    emitMessage("Referral applied! +$reward Quiki Coins credited!")
                    onSuccess()
                }
                .onFailure { err -> emitError(friendlyError(err, "Could not apply referral code.")) }
        }
    }

    fun clearCart() {
        val flow = activeCartFlow() ?: return
        flow.value = CartState(vertical = _activeVertical.value)
        persistCartAsync()
    }

    fun reorderFromOrder(order: Order, onReady: () -> Unit) {
        viewModelScope.launch {
            repository.reorderOrder(order.id)
                .onSuccess {
                    val cartItems = order.items.mapIndexed { idx, line ->
                        CartItem(
                            key = "${line.itemId}|${line.variantId.orEmpty()}|${line.addOnNames.sorted().joinToString(",")}|$idx",
                            itemId = line.itemId,
                            name = line.name,
                            unitPrice = line.unitPrice.toInt(),
                            addOnTotal = line.addOnTotal.toInt(),
                            selectedAddOns = line.addOnNames,
                            quantity = line.quantity.toInt().coerceAtLeast(1),
                            maxStock = 50,
                            veg = line.veg,
                            unitLabel = line.unitLabel,
                            variantId = line.variantId
                        )
                    }
                    val ordVert = safeEnum(order.vertical, Vertical.FOOD)
                    val flow = cartFlowFor(ordVert) ?: _foodCart
                    _activeVertical.value = ordVert
                    flow.value = CartState(
                        storeId = order.storeId,
                        storeName = order.storeName,
                        vertical = ordVert,
                        items = cartItems
                    )
                    persistCartAsync()
                    emitMessage("Items added to your cart.")
                    onReady()
                }
                .onFailure { err ->
                    emitError(friendlyError(err, "Could not reorder these items right now."))
                }
        }
    }

    // --- Mutations ---

    fun fetchOrderQuote(addressText: String, tipRupees: Int = 0) {
        val currentCart = cart.value
        if (!repository.isApiMode || currentCart.empty || currentCart.storeId.isNullOrBlank()) {
            _activeQuoteState.value = null
            _quoteError.value = null
            _quoteLoading.value = false
            return
        }
        viewModelScope.launch {
            _quoteLoading.value = true
            _quoteError.value = null
            repository.createOrderQuote(currentCart, addressText, tipRupees)
                .onSuccess {
                    _activeQuoteState.value = it
                    _quoteError.value = null
                }
                .onFailure { err ->
                    _activeQuoteState.value = null
                    val msg = friendlyError(err, "Could not fetch live bill quote.")
                    _quoteError.value = msg
                    emitError(msg)
                }
            _quoteLoading.value = false
        }
    }

    fun placeOrder(
        addressText: String,
        paymentMethod: PaymentMethod,
        paymentStatus: String = "PENDING",
        paymentId: String? = null,
        tipRupees: Int = 0,
        onSuccess: (String) -> Unit
    ) {
        if (_isPlacingOrder.value) return
        val currentCart = cart.value
        if (currentCart.empty) {
            emitMessage("Your cart is empty.")
            return
        }
        _isPlacingOrder.value = true
        viewModelScope.launch {
            repository.placeOrderTransaction(
                cart = currentCart,
                addressText = addressText,
                paymentMethod = paymentMethod,
                config = config.value,
                paymentStatus = paymentStatus,
                paymentId = paymentId,
                tipRupees = tipRupees
            )
                .onSuccess { orderId ->
                    cartFlowFor(currentCart.vertical)?.value = CartState(vertical = currentCart.vertical)
                    _activeQuoteState.value = null
                    persistCartAsync()
                    _isPlacingOrder.value = false
                    onSystemNotify?.invoke(
                        "Order Placed • ${currentCart.storeName}",
                        "Your order is confirmed! Tap to track live rider location on map.",
                        orderId.hashCode(),
                        "order_track/$orderId"
                    )
                    onSuccess(orderId)
                }
                .onFailure { err ->
                    _isPlacingOrder.value = false
                    emitError(friendlyError(err, "Could not place order."))
                }
        }
    }

    fun prepareOrderRazorpay(
        addressText: String,
        tipRupees: Int = 0,
        onReady: (PendingOnlinePayment) -> Unit
    ) {
        if (_isPlacingOrder.value) return
        val currentCart = cart.value
        if (currentCart.empty) {
            emitMessage("Your cart is empty.")
            return
        }
        _isPlacingOrder.value = true
        viewModelScope.launch {
            repository.prepareOrderRazorpay(currentCart, addressText, tipRupees)
                .onSuccess { pending ->
                    // Keep cart intact until Razorpay payment succeeds & is verified!
                    _isPlacingOrder.value = false
                    onReady(pending)
                }
                .onFailure { err ->
                    _isPlacingOrder.value = false
                    emitError(friendlyError(err, "Could not initiate online payment."))
                }
        }
    }

    fun createOrderShareLink(orderId: String, onSuccess: (OrderShareLinkDto) -> Unit) {
        viewModelScope.launch {
            repository.createOrderShareLink(orderId)
                .onSuccess { link ->
                    if (link.shareUrl.isNotBlank()) onSuccess(link)
                    else emitError("Could not generate tracking link.")
                }
                .onFailure { err -> emitError(friendlyError(err, "Could not generate tracking link.")) }
        }
    }

    fun createBooking(
        provider: ServiceProvider,
        dateKey: String,
        dateLabel: String,
        slot: String,
        addressText: String,
        notes: String,
        paymentMethod: PaymentMethod,
        overrideServicePrice: Long? = null,
        paymentStatus: String = "PENDING",
        paymentId: String? = null,
        packageId: String? = null,
        onSuccess: (String) -> Unit
    ) {
        if (_isCreatingBooking.value) return
        _isCreatingBooking.value = true
        viewModelScope.launch {
            repository.createBookingTransaction(
                provider = provider,
                dateKey = dateKey,
                dateLabel = dateLabel,
                slot = slot,
                addressText = addressText,
                notes = notes,
                paymentMethod = paymentMethod,
                config = config.value,
                overrideServicePrice = overrideServicePrice,
                paymentStatus = paymentStatus,
                paymentId = paymentId,
                packageId = packageId
            )
                .onSuccess { bookingId ->
                    _isCreatingBooking.value = false
                    loadLockedSlots(provider.id, dateKey, packageId)
                    onSystemNotify?.invoke(
                        "Booking Requested • ${provider.name}",
                        "${provider.serviceTypeLabel} for $dateLabel at $slot. Track arrival live.",
                        bookingId.hashCode(),
                        "booking_track/$bookingId"
                    )
                    onSuccess(bookingId)
                }
                .onFailure { err ->
                    _isCreatingBooking.value = false
                    loadLockedSlots(provider.id, dateKey, packageId)
                    emitError(friendlyError(err, "Could not book slot."))
                }
        }
    }

    fun prepareBookingRazorpay(
        provider: ServiceProvider,
        dateKey: String,
        slot: String,
        addressText: String,
        notes: String,
        packageId: String? = null,
        onReady: (PendingOnlinePayment) -> Unit
    ) {
        if (_isCreatingBooking.value) return
        _isCreatingBooking.value = true
        viewModelScope.launch {
            repository.prepareBookingRazorpay(provider, dateKey, slot, addressText, notes, packageId)
                .onSuccess { pending ->
                    _isCreatingBooking.value = false
                    loadLockedSlots(provider.id, dateKey, packageId)
                    onReady(pending)
                }
                .onFailure { err ->
                    _isCreatingBooking.value = false
                    loadLockedSlots(provider.id, dateKey, packageId)
                    emitError(friendlyError(err, "Could not initiate booking payment."))
                }
        }
    }

    fun cancelBooking(booking: Booking) {
        viewModelScope.launch {
            repository.cancelBookingTransaction(booking)
                .onSuccess {
                    emitMessage("Booking cancelled & slot released.")
                    onSystemNotify?.invoke(
                        "Booking Cancelled",
                        "Slot ${booking.slot} with ${booking.providerName} has been released.",
                        booking.id.hashCode(),
                        "booking_track/${booking.id}"
                    )
                }
                .onFailure { err -> emitError(friendlyError(err, "Could not cancel booking.")) }
        }
    }

    fun submitReview(
        targetId: String,
        targetName: String,
        targetType: String,
        sourceId: String,
        rating: Int,
        comment: String,
        onSuccess: () -> Unit
    ) {
        val profile = (userProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.submitReview(
                userName = profile?.name ?: userDisplayName,
                targetId = targetId,
                targetName = targetName,
                targetType = targetType,
                sourceId = sourceId,
                rating = rating,
                comment = comment
            )
                .onSuccess {
                    emitMessage("Thanks for your review!")
                    onSuccess()
                }
                .onFailure { err ->
                    val apiCode = (err as? com.example.data.remote.QuickiApiException)?.code
                    val msg = if (apiCode.equals("CONFLICT", ignoreCase = true)) {
                        "You have already submitted a review for this order."
                    } else {
                        friendlyError(err, "Could not submit review.")
                    }
                    emitError(msg)
                }
        }
    }

    fun completeProfileSetup(
        name: String,
        phone: String,
        label: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.completeProfileSetup(name, phone, label, fullAddress, landmark, city, pincode)
                .onSuccess {
                    emitMessage("Profile saved!")
                    onSuccess()
                }
                .onFailure { emitError(friendlyError(it, "Could not save profile.")) }
        }
    }

    fun updateProfileBasic(name: String, phone: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateProfileBasic(name, phone)
                .onSuccess {
                    emitMessage("Profile updated.")
                    onSuccess()
                }
                .onFailure { emitError(friendlyError(it, "Could not update profile.")) }
        }
    }

    fun saveAddress(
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
        recipientPhone: String = "",
        onError: ((String) -> Unit)? = null,
        onSuccess: () -> Unit
    ) {
        if (_isSavingAddress.value) return
        _isSavingAddress.value = true
        viewModelScope.launch {
            repository.saveAddress(
                addressId = addressId,
                label = label,
                fullAddress = fullAddress,
                landmark = landmark,
                city = city,
                pincode = pincode,
                makeDefault = makeDefault,
                lat = lat,
                lng = lng,
                state = state,
                recipientName = recipientName,
                recipientPhone = recipientPhone
            )
                .onSuccess {
                    _isSavingAddress.value = false
                    emitMessage("Location saved.")
                    onSuccess()
                }
                .onFailure {
                    _isSavingAddress.value = false
                    val msg = friendlyError(it, "Could not save address.")
                    emitError(msg)
                    onError?.invoke(msg)
                }
        }
    }

    fun updateActiveLocation(lat: Double?, lng: Double?, label: String, addressId: String? = null) {
        viewModelScope.launch {
            repository.updateActiveLocation(lat, lng, label, addressId)
                .onFailure { emitError(friendlyError(it, "Could not check serviceability at this location.")) }
        }
    }

    fun setDefaultAddress(address: Address) {
        viewModelScope.launch {
            repository.setDefaultAddress(address)
                .onFailure { emitError(friendlyError(it, "Could not update default address.")) }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(addressId)
                .onFailure { emitError(friendlyError(it, "Could not remove address.")) }
        }
    }

    fun toggleFavoriteStore(storeId: String) {
        val current = (userProfile.value as? UiState.Success)?.data?.favoriteStoreIds.orEmpty()
        viewModelScope.launch {
            repository.toggleFavoriteStore(storeId, current)
                .onFailure { emitError(friendlyError(it, "Could not update favourites.")) }
        }
    }

    fun toggleFavoriteItem(itemKey: String) {
        val current = (userProfile.value as? UiState.Success)?.data?.favoriteItemKeys.orEmpty()
        viewModelScope.launch {
            repository.toggleFavoriteItem(itemKey, current)
                .onFailure { emitError(friendlyError(it, "Could not update favourites.")) }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch { repository.deleteNotification(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
                .onSuccess { emitMessage("All notifications marked as read.") }
                .onFailure { emitError(friendlyError(it, "Could not mark notifications read.")) }
        }
    }

    fun loadOrderInvoice(orderId: String) {
        viewModelScope.launch {
            repository.getOrderInvoice(orderId)
                .onSuccess { _selectedOrderInvoice.value = it }
                .onFailure { emitError(friendlyError(it, "Invoice is not ready yet for this order.")) }
        }
    }

    fun clearOrderInvoice() {
        _selectedOrderInvoice.value = null
    }

    fun loadBookingInvoice(bookingId: String) {
        viewModelScope.launch {
            repository.getBookingInvoice(bookingId)
                .onSuccess { _selectedBookingInvoice.value = it }
                .onFailure { emitError(friendlyError(it, "Receipt is not ready yet for this booking.")) }
        }
    }

    fun clearBookingInvoice() {
        _selectedBookingInvoice.value = null
    }

    fun loadOrderContacts(orderId: String) {
        viewModelScope.launch {
            repository.getOrderContacts(orderId)
                .onSuccess { _selectedOrderContacts.value = it }
                .onFailure { emitError(friendlyError(it, "Could not load masked contact numbers.")) }
        }
    }

    fun clearOrderContacts() {
        _selectedOrderContacts.value = null
    }

    fun respondOrderSubstitution(orderId: String, orderItemId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondOrderSubstitution(orderId, orderItemId, accept)
                .onSuccess {
                    emitMessage(if (accept) "Substitution accepted." else "Substitution declined. Item will be removed.")
                }
                .onFailure { emitError(friendlyError(it, "Could not update substitution preference.")) }
        }
    }

    fun submitRefundRequest(
        entityType: String,
        entityId: String,
        amountRupees: Long,
        reason: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createRefund(entityType, entityId, amountRupees, reason)
                .onSuccess {
                    emitMessage("Refund request submitted.")
                    onSuccess()
                }
                .onFailure { emitError(friendlyError(it, "Could not submit refund request.")) }
        }
    }

    fun rescheduleBooking(
        bookingId: String,
        dateKey: String,
        slotLabel: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.rescheduleBooking(bookingId, dateKey, slotLabel)
                .onSuccess {
                    emitMessage("Booking rescheduled to $dateKey • $slotLabel.")
                    onSuccess()
                }
                .onFailure { emitError(friendlyError(it, "Could not reschedule booking.")) }
        }
    }

    fun respondBookingExtra(bookingId: String, extraId: String, approve: Boolean) {
        viewModelScope.launch {
            repository.respondBookingExtra(bookingId, extraId, approve)
                .onSuccess {
                    emitMessage(if (approve) "Extra charge approved." else "Extra charge declined.")
                }
                .onFailure { emitError(friendlyError(it, "Could not respond to extra charge.")) }
        }
    }

    fun loadWarrantyClaims(bookingId: String) {
        viewModelScope.launch {
            repository.getWarrantyClaims(bookingId)
                .onSuccess { list ->
                    _bookingWarrantyClaims.update { it + (bookingId to list) }
                }
        }
    }

    fun submitWarrantyClaim(
        bookingId: String,
        reason: String,
        description: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createWarrantyClaim(bookingId, reason, description)
                .onSuccess {
                    emitMessage("Warranty claim submitted.")
                    loadWarrantyClaims(bookingId)
                    onSuccess()
                }
                .onFailure { emitError(friendlyError(it, "Could not submit warranty claim.")) }
        }
    }

    fun refreshSupportAndPrivacy() {
        viewModelScope.launch { repository.refreshSupportAndPrivacy() }
    }

    fun createSupportTicket(
        category: String,
        subject: String,
        description: String,
        orderId: String? = null,
        bookingId: String? = null,
        onCreated: (SupportTicket) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createTicket(category, subject, description, orderId, bookingId)
                .onSuccess { ticket ->
                    emitMessage("Support ticket created.")
                    _selectedTicketDetail.value = ticket
                    onCreated(ticket)
                }
                .onFailure { emitError(friendlyError(it, "Could not create support ticket.")) }
        }
    }

    fun loadTicketDetail(ticketId: String) {
        viewModelScope.launch {
            repository.getTicketDetail(ticketId)
                .onSuccess { _selectedTicketDetail.value = it }
                .onFailure { emitError(friendlyError(it, "Could not load ticket conversation.")) }
        }
    }

    fun clearSelectedTicket() {
        _selectedTicketDetail.value = null
    }

    private val _isAiTyping = MutableStateFlow(false)
    val isAiTyping: StateFlow<Boolean> = _isAiTyping.asStateFlow()

    fun sendTicketMessage(ticketId: String, message: String, language: String = "english", onSent: () -> Unit = {}) {
        viewModelScope.launch {
            val isEscalated = _selectedTicketDetail.value?.status?.equals("escalated", true) == true
            if (!isEscalated) _isAiTyping.value = true
            try {
                repository.postTicketMessage(ticketId, message, language)
                    .onSuccess {
                        repository.getTicketDetail(ticketId).onSuccess { _selectedTicketDetail.value = it }
                        onSent()
                    }
                    .onFailure { emitError(friendlyError(it, "Could not send message.")) }
            } finally {
                _isAiTyping.value = false
            }
        }
    }

    fun escalateTicket(ticketId: String, reason: String? = null) {
        viewModelScope.launch {
            _isAiTyping.value = true
            try {
                repository.escalateTicket(ticketId, reason)
                    .onSuccess {
                        _selectedTicketDetail.value = it
                        emitMessage("Connected to a live Support Executive.")
                    }
                    .onFailure { emitError(friendlyError(it, "Could not connect to an executive.")) }
            } finally {
                _isAiTyping.value = false
            }
        }
    }

    fun updateTicketStatus(ticketId: String, status: String) {
        viewModelScope.launch {
            repository.updateTicketStatus(ticketId, status)
                .onSuccess {
                    _selectedTicketDetail.value = it
                    emitMessage("Ticket status updated to ${it.status}.")
                }
                .onFailure { emitError(friendlyError(it, "Could not update ticket status.")) }
        }
    }

    fun updateNotificationPrefs(prefsToSave: NotificationPrefs) {
        viewModelScope.launch {
            repository.updateNotificationPrefs(prefsToSave)
                .onSuccess { emitMessage("Notification preferences saved.") }
                .onFailure { emitError(friendlyError(it, "Could not save notification preferences.")) }
        }
    }

    fun setConsent(purpose: String, granted: Boolean) {
        viewModelScope.launch {
            repository.recordConsent(purpose, granted)
                .onSuccess { emitMessage("Privacy preference updated.") }
                .onFailure { emitError(friendlyError(it, "Could not update consent.")) }
        }
    }

    fun submitPrivacyRequest(requestType: String, details: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.createPrivacyRequest(requestType, details)
                .onSuccess {
                    emitMessage("Privacy request submitted.")
                    onSuccess()
                }
                .onFailure { emitError(friendlyError(it, "Could not submit privacy request.")) }
        }
    }

    fun refreshOrderDetail(orderId: String) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            repository.refreshOrderDetail(orderId)
        }
    }

    fun connectOrderTracking(orderId: String) {
        repository.startOrderTracking(orderId)
    }

    fun disconnectOrderTracking() {
        repository.stopOrderTracking()
    }

    fun connectBookingTracking(bookingId: String) {
        repository.startBookingTracking(bookingId)
    }

    fun disconnectBookingTracking() {
        repository.stopBookingTracking()
    }

    fun seedDemoData() {
        refreshCatalog(force = true)
    }

    // --- Quicki Wallet Operations ---

    private val _isStartingWalletTopup = MutableStateFlow(false)
    val isStartingWalletTopup: StateFlow<Boolean> = _isStartingWalletTopup.asStateFlow()

    fun prepareWalletTopupRazorpay(
        amountRupees: Long,
        onReady: (PendingOnlinePayment) -> Unit
    ) {
        if (_isStartingWalletTopup.value) return
        _isStartingWalletTopup.value = true
        viewModelScope.launch {
            repository.prepareWalletTopupRazorpay(amountRupees)
                .onSuccess {
                    _isStartingWalletTopup.value = false
                    onReady(it)
                }
                .onFailure {
                    _isStartingWalletTopup.value = false
                    emitError(friendlyError(it, "Could not start wallet top-up."))
                }
        }
    }

    fun verifyRazorpayPayment(
        pending: PendingOnlinePayment,
        razorpayPaymentId: String,
        razorpayOrderId: String?,
        razorpaySignature: String?,
        onVerified: () -> Unit,
        onFailed: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.verifyRazorpayPayment(pending, razorpayPaymentId, razorpayOrderId, razorpaySignature)
                .onSuccess { onVerified() }
                .onFailure { err ->
                    val msg = friendlyError(err, "Payment verification is still pending. We will retry automatically.")
                    emitError(msg)
                    onFailed?.invoke(msg)
                }
        }
    }

    fun verifyOrRecoverSavedPendingPayment(
        razorpayPaymentId: String,
        razorpayOrderId: String?,
        razorpaySignature: String?,
        onRecovered: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            repository.verifyOrRecoverSavedPendingPayment(razorpayPaymentId, razorpayOrderId, razorpaySignature)
                .onSuccess { msg ->
                    if (!msg.isNullOrBlank()) {
                        emitMessage(msg)
                        onRecovered?.invoke(msg)
                    }
                }
                .onFailure { err ->
                    emitError(friendlyError(err, "Payment is still confirming. Pull to refresh your wallet shortly."))
                }
        }
    }

    fun reconcilePendingPayment(onRecovered: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.reconcilePendingPaymentAndReport()
                .onSuccess { msg ->
                    if (!msg.isNullOrBlank()) {
                        emitMessage(msg)
                        onRecovered?.invoke(msg)
                    }
                }
        }
    }

    fun refreshWalletAndAccount() {
        viewModelScope.launch {
            repository.refreshWalletAndAccount()
        }
    }

    fun clearPendingOnlinePayment() {
        viewModelScope.launch {
            repository.clearPendingOnlinePayment()
        }
    }

    fun uploadProfileAvatar(base64DataUri: String, fileName: String, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.uploadProfileAvatar(base64DataUri, fileName)
                .onSuccess { url ->
                    emitMessage("Profile photo updated!")
                    onSuccess(url)
                }
                .onFailure { emitError(friendlyError(it, "Could not upload profile photo.")) }
        }
    }

    fun refreshRefundDetail(refundId: String) {
        viewModelScope.launch {
            repository.getRefundDetail(refundId)
                .onFailure { emitError(friendlyError(it, "Could not refresh refund status.")) }
        }
    }

    fun topUpWallet(
        amount: Long,
        paymentMethod: String,
        paymentId: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.topUpWallet(
                amount = amount,
                paymentMethod = paymentMethod,
                paymentId = paymentId
            ).onSuccess {
                emitMessage("₹$amount added to Quiki Wallet!")
                onComplete(true)
            }.onFailure {
                emitError(friendlyError(it, "Could not add money to wallet."))
                onComplete(false)
            }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteUserAccountData()
                .onSuccess {
                    clearCart()
                    onComplete()
                }
                .onFailure { emitError(friendlyError(it, "Could not delete account data.")) }
        }
    }
}
