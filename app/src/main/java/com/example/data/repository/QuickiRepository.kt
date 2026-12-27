package com.example.data.repository

import com.example.data.model.Address
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.Banner
import com.example.data.model.Booking
import com.example.data.model.CartState
import com.example.data.model.CategoryBrowseResult
import com.example.data.model.CategoryItem
import com.example.data.model.CoinTransaction
import com.example.data.model.ConsentRecord
import com.example.data.model.Coupon
import com.example.data.model.NotificationPrefs
import com.example.data.model.Order
import com.example.data.model.OrderContactsDto
import com.example.data.model.BookingInvoiceDto
import com.example.data.model.OrderInvoiceDto
import com.example.data.remote.HomeHeaderDto
import com.example.data.remote.OrderShareLinkDto
import com.example.data.remote.SearchSuggestionsDto
import com.example.data.model.PaymentMethod
import com.example.data.model.PrivacyRequestDto
import com.example.data.model.ReferralsSummaryDto
import com.example.data.model.RefundRecord
import com.example.data.model.Review
import com.example.data.model.ServicePackage
import com.example.data.model.ServiceProvider
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.SupportTicket
import com.example.data.model.TicketMessage
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.model.WalletTransaction
import com.example.data.model.WarrantyClaimDto
import com.example.data.remote.PaymentStatusDto
import com.example.data.remote.QuickiApiException
import com.example.data.remote.QuoteResult
import com.example.data.remote.ServiceabilityResultDto
import com.example.data.remote.StorageUploadIntentDto
import com.example.data.remote.ZoneDto
import kotlinx.coroutines.flow.Flow

/**
 * Single-source-of-truth customer repository backed exclusively by the Quiki Render REST & WebSocket API.
 * All legacy local mocks and Firestore customer fallbacks have been removed.
 */
class QuickiRepository(
    private val apiStore: ApiQuickiStore
) {
    val isApiMode: Boolean = true

    // --- Real-time & State Streams ---

    fun observeConfig(): Flow<AppConfig> = apiStore.observeConfig()
    fun observeUserProfile(uid: String): Flow<UserProfile?> = apiStore.observeUserProfile()
    fun observeAddresses(uid: String): Flow<List<Address>> = apiStore.observeAddresses()
    fun observeStores(): Flow<List<Store>> = apiStore.observeStores()
    fun observeStoreItems(storeId: String): Flow<List<StoreItem>> = apiStore.observeStoreItems(storeId)
    fun observeLocalAllItems(): Flow<List<StoreItem>> = apiStore.observeAllStoreItems()
    fun observePackages(): Flow<List<ServicePackage>> = apiStore.packages
    fun observeProviders(): Flow<List<ServiceProvider>> = apiStore.observeProviders()
    fun observeBanners(): Flow<List<Banner>> = apiStore.observeBanners()
    fun observeHomeHeaders(): Flow<Map<Vertical, HomeHeaderDto>> = apiStore.observeHomeHeaders()
    fun observeCategories(): Flow<List<CategoryItem>> = apiStore.observeCategories()
    fun observeCoupons(): Flow<List<Coupon>> = apiStore.observeCoupons()
    fun observeReferralsSummary(): Flow<ReferralsSummaryDto?> = apiStore.observeReferralsSummary()
    fun observeTickets(): Flow<List<SupportTicket>> = apiStore.observeTickets()
    fun observeRefunds(): Flow<List<RefundRecord>> = apiStore.observeRefunds()
    fun observeConsents(): Flow<List<ConsentRecord>> = apiStore.observeConsents()
    fun observePrivacyRequests(): Flow<List<PrivacyRequestDto>> = apiStore.observePrivacyRequests()
    fun observeOrders(uid: String): Flow<List<Order>> = apiStore.observeOrders()
    fun observeOrder(orderId: String): Flow<Order?> = apiStore.observeOrder(orderId)
    fun observeBookings(uid: String): Flow<List<Booking>> = apiStore.observeBookings()
    fun observeBooking(bookingId: String): Flow<Booking?> = apiStore.observeBooking(bookingId)
    fun observeReviewsForTarget(targetId: String): Flow<List<Review>> = apiStore.observeReviewsForTarget(targetId)
    fun observeNotifications(uid: String): Flow<List<AppNotification>> = apiStore.observeNotifications()
    fun observeCoinTransactions(uid: String): Flow<List<CoinTransaction>> = apiStore.observeCoinTransactions()
    fun observeWalletTransactions(uid: String): Flow<List<WalletTransaction>> = apiStore.observeWalletTransactions()
    fun observeServiceability(): Flow<ServiceabilityResultDto?> = apiStore.serviceability
    fun observeServiceabilityWarning(): Flow<String?> = apiStore.serviceabilityWarning
    fun observeZones(): Flow<List<ZoneDto>> = apiStore.zones
    fun observeApiErrors(): Flow<String> = apiStore.errors

    // --- Bootstrap, Discovery & Location ---

    suspend fun bootstrapApi(): Result<Unit> = apiStore.bootstrap()
    suspend fun refreshApiDiscovery(): Result<Unit> = apiStore.refreshDiscovery()

    suspend fun checkServiceability(lat: Double?, lng: Double?, addressId: String? = null): Result<ServiceabilityResultDto> =
        apiStore.checkServiceability(lat, lng, addressId)

    suspend fun loadZones(): Result<List<ZoneDto>> = apiStore.loadZones()

    suspend fun loadApiCategoryBrowse(categoryIdOrSlug: String): Result<CategoryBrowseResult> =
        apiStore.loadCategoryBrowse(categoryIdOrSlug)

    suspend fun loadApiStoreMenu(storeId: String): Result<List<StoreItem>> =
        apiStore.loadStoreMenu(storeId)

    suspend fun loadApiReviews(targetId: String, targetType: String = "store"): Result<List<Review>> =
        apiStore.loadReviewsForTarget(targetId, targetType)

    suspend fun searchApi(query: String): Result<Unit> = apiStore.searchLive(query)

    suspend fun updateActiveLocation(lat: Double?, lng: Double?, label: String, addressId: String? = null): Result<Unit> =
        apiStore.updateActiveLocation(lat, lng, label, addressId)

    // --- Cart, Coupons, Quotes & Payments ---

    suspend fun validateCouponCode(
        code: String,
        subtotalRupees: Int,
        storeId: String?,
        vertical: Vertical
    ): Result<Coupon> = apiStore.validateCouponCode(code, subtotalRupees, storeId, vertical)

    suspend fun createOrderQuote(
        cart: CartState,
        addressText: String,
        tipRupees: Int = 0
    ): Result<QuoteResult> = apiStore.createOrderQuote(cart, addressText, tipRupees)

    suspend fun prepareOrderRazorpay(
        cart: CartState,
        addressText: String,
        tipRupees: Int = 0
    ): Result<PendingOnlinePayment> = apiStore.prepareOrderRazorpay(cart, addressText, tipRupees)

    suspend fun prepareBookingRazorpay(
        provider: ServiceProvider,
        dateKey: String,
        slot: String,
        addressText: String,
        notes: String,
        packageId: String? = null
    ): Result<PendingOnlinePayment> =
        apiStore.prepareBookingRazorpay(provider, dateKey, slot, addressText, notes, packageId)

    suspend fun prepareWalletTopupRazorpay(amountRupees: Long): Result<PendingOnlinePayment> =
        apiStore.prepareWalletTopupRazorpay(amountRupees)

    suspend fun verifyRazorpayPayment(
        pending: PendingOnlinePayment,
        razorpayPaymentId: String,
        razorpayOrderId: String?,
        razorpaySignature: String?
    ): Result<Unit> = apiStore.verifyRazorpayPayment(pending, razorpayPaymentId, razorpayOrderId, razorpaySignature)

    suspend fun verifyOrRecoverSavedPendingPayment(
        razorpayPaymentId: String,
        razorpayOrderId: String?,
        razorpaySignature: String?
    ): Result<String?> = apiStore.verifyOrRecoverSavedPendingPayment(razorpayPaymentId, razorpayOrderId, razorpaySignature)

    suspend fun reconcilePendingPaymentAndReport(): Result<String?> = apiStore.reconcilePendingPaymentAndReport()

    suspend fun refreshWalletAndAccount(): Result<Unit> = apiStore.refreshWalletAndAccount()

    suspend fun clearPendingOnlinePayment() {
        apiStore.clearPendingOnlinePayment()
    }

    suspend fun getPaymentStatus(paymentId: String): Result<PaymentStatusDto> =
        apiStore.getPaymentStatus(paymentId)

    suspend fun topUpWallet(
        amount: Long,
        paymentMethod: String,
        paymentId: String? = null
    ): Result<String> = Result.failure(
        QuickiApiException(503, "GATEWAY_NOT_CONFIGURED", "Wallet top-ups require verified Razorpay capture.")
    )

    // --- Live Tracking ---

    fun startOrderTracking(orderId: String) = apiStore.startOrderTracking(orderId)
    fun stopOrderTracking() = apiStore.stopOrderTracking()
    fun startBookingTracking(bookingId: String) = apiStore.startBookingTracking(bookingId)
    fun stopBookingTracking() = apiStore.stopBookingTracking()

    // --- Profile, Rewards, Addresses & Favourites ---

    suspend fun claimDailyCheckIn(): Result<Long> = apiStore.claimDailyCheckIn()
    suspend fun applyReferralCode(rawCode: String): Result<Long> = apiStore.applyReferralCode(rawCode)

    suspend fun completeProfileSetup(
        name: String,
        phone: String,
        addressLabel: String,
        fullAddress: String,
        landmark: String,
        city: String,
        pincode: String
    ): Result<Unit> = apiStore.completeProfileSetup(name, phone, addressLabel, fullAddress, landmark, city, pincode)

    suspend fun updateProfileBasic(name: String, phone: String): Result<Unit> =
        apiStore.updateProfileBasic(name, phone)

    suspend fun uploadProfileAvatar(base64DataUri: String, fileName: String): Result<String> =
        apiStore.uploadProfileAvatar(base64DataUri, fileName)

    suspend fun updateNotificationPrefs(prefsToSave: NotificationPrefs): Result<Unit> =
        apiStore.updateNotificationPrefs(prefsToSave)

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
    ): Result<Unit> = apiStore.saveAddress(
        addressId, label, fullAddress, landmark, city, pincode, makeDefault, lat, lng, state, recipientName, recipientPhone
    )

    suspend fun deleteAddress(addressId: String): Result<Unit> = apiStore.deleteAddress(addressId)
    suspend fun setDefaultAddress(address: Address): Result<Unit> = apiStore.setDefaultAddress(address)

    suspend fun toggleFavoriteStore(storeId: String, currentList: List<String>): Result<Unit> =
        apiStore.toggleFavoriteStore(storeId, currentList)

    suspend fun toggleFavoriteItem(itemKey: String, currentList: List<String>): Result<Unit> =
        apiStore.toggleFavoriteItem(itemKey, currentList)

    // --- Notifications ---

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        apiStore.markNotificationRead(notificationId)

    suspend fun deleteNotification(notificationId: String): Result<Unit> =
        apiStore.deleteNotification(notificationId)

    suspend fun markAllNotificationsRead(): Result<Unit> = apiStore.markAllNotificationsRead()

    // --- Orders & Bookings ---

    suspend fun placeOrderTransaction(
        cart: CartState,
        addressText: String,
        paymentMethod: PaymentMethod,
        config: AppConfig,
        paymentStatus: String = "PENDING",
        paymentId: String? = null,
        tipRupees: Int = 0
    ): Result<String> = apiStore.placeOrder(cart, addressText, paymentMethod, tipRupees)

    suspend fun createOrderShareLink(orderId: String): Result<OrderShareLinkDto> = apiStore.createOrderShareLink(orderId)
    suspend fun getStoreSuggestions(storeId: String, excludeItemIds: List<String>): Result<List<StoreItem>> =
        apiStore.getStoreSuggestions(storeId, excludeItemIds)
    suspend fun getSearchSuggestions(): Result<SearchSuggestionsDto> = apiStore.getSearchSuggestions()
    suspend fun clearSearchHistory(): Result<Unit> = apiStore.clearSearchHistory()
    suspend fun getBookingInvoice(bookingId: String): Result<BookingInvoiceDto> = apiStore.getBookingInvoice(bookingId)
    suspend fun getOrderInvoice(orderId: String): Result<OrderInvoiceDto> = apiStore.getOrderInvoice(orderId)
    suspend fun getOrderContacts(orderId: String): Result<OrderContactsDto> = apiStore.getOrderContacts(orderId)
    suspend fun refreshOrderDetail(orderId: String): Result<Order?> = apiStore.refreshOrderDetail(orderId)
    suspend fun reorderOrder(orderId: String): Result<String?> = apiStore.reorderOrder(orderId)

    suspend fun respondOrderSubstitution(orderId: String, orderItemId: String, accept: Boolean): Result<Unit> =
        apiStore.respondOrderSubstitution(orderId, orderItemId, accept)

    suspend fun fetchLiveSlots(providerId: String, packageId: String, dateKey: String) =
        apiStore.fetchLiveSlots(providerId, packageId, dateKey)

    suspend fun fetchLockedSlots(
        providerId: String,
        dateKey: String,
        packageId: String? = null
    ): Result<Set<String>> =
        apiStore.fetchLockedSlots(providerId, dateKey, packageId)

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
    ): Result<String> = apiStore.createBooking(provider, dateKey, slot, addressText, notes, paymentMethod, packageId)

    suspend fun cancelBookingTransaction(booking: Booking): Result<Unit> = apiStore.cancelBooking(booking)

    suspend fun rescheduleBooking(
        bookingId: String,
        dateKey: String,
        slotLabel: String,
        slotStartIso: String? = null
    ): Result<Booking> = apiStore.rescheduleBooking(bookingId, dateKey, slotLabel, slotStartIso)

    suspend fun respondBookingExtra(bookingId: String, extraId: String, approve: Boolean): Result<Unit> =
        apiStore.respondBookingExtra(bookingId, extraId, approve)

    suspend fun getWarrantyClaims(bookingId: String): Result<List<WarrantyClaimDto>> =
        apiStore.getWarrantyClaims(bookingId)

    suspend fun createWarrantyClaim(
        bookingId: String,
        reason: String,
        description: String?
    ): Result<WarrantyClaimDto> = apiStore.createWarrantyClaim(bookingId, reason, description)

    suspend fun submitReview(
        userName: String,
        targetId: String,
        targetName: String,
        targetType: String,
        sourceId: String,
        rating: Int,
        comment: String
    ): Result<Unit> = apiStore.submitReview(targetId, targetType, sourceId, rating, comment)

    // --- Support, Refunds & Privacy ---

    suspend fun refreshSupportAndPrivacy() = apiStore.refreshSupportAndPrivacy()

    suspend fun createRefund(
        entityType: String,
        entityId: String,
        amountRupees: Long,
        reason: String
    ): Result<RefundRecord> = apiStore.createRefund(entityType, entityId, amountRupees, reason)

    suspend fun getRefundDetail(refundId: String): Result<RefundRecord> = apiStore.getRefundDetail(refundId)

    suspend fun getTicketDetail(ticketId: String): Result<SupportTicket> = apiStore.getTicketDetail(ticketId)

    suspend fun createTicket(
        category: String,
        subject: String,
        description: String,
        orderId: String? = null,
        bookingId: String? = null
    ): Result<SupportTicket> = apiStore.createTicket(category, subject, description, orderId, bookingId)

    suspend fun postTicketMessage(ticketId: String, message: String, language: String = "english"): Result<TicketMessage> =
        apiStore.postTicketMessage(ticketId, message, language)

    suspend fun updateTicketStatus(ticketId: String, status: String): Result<SupportTicket> =
        apiStore.updateTicketStatus(ticketId, status)

    suspend fun escalateTicket(ticketId: String, reason: String? = null): Result<SupportTicket> =
        apiStore.escalateTicket(ticketId, reason)

    suspend fun createSupportUploadIntent(
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): Result<StorageUploadIntentDto> = apiStore.createSupportUploadIntent(fileName, mimeType, sizeBytes)

    suspend fun confirmAndBindTicketAttachment(
        ticketId: String,
        objectKey: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): Result<Unit> = apiStore.confirmAndBindTicketAttachment(ticketId, objectKey, fileName, mimeType, sizeBytes)

    suspend fun recordConsent(purpose: String, granted: Boolean): Result<ConsentRecord> =
        apiStore.recordConsent(purpose, granted)

    suspend fun createPrivacyRequest(requestType: String, details: String): Result<PrivacyRequestDto> =
        apiStore.createPrivacyRequest(requestType, details)

    // --- Account Erasure ---

    suspend fun deleteUserAccountData(): Result<Unit> = apiStore.requestAccountErasureAndLogout()
}
