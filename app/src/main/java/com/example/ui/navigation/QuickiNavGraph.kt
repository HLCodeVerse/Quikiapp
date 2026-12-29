package com.example.ui.navigation

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.theme.DangerRed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.BuildConfig
import com.example.R
import com.example.core.ApkVerificationResult
import com.example.core.InAppApkUpdater
import com.example.core.InAppUpdateState
import com.example.core.PersistedAuthSession
import com.example.core.QuickiNotificationHelper
import com.example.core.QuickiPrefsDataStore
import com.example.core.RazorpayCoordinator
import com.example.core.safeEnum
import com.example.data.model.Address
import com.example.data.model.OnlinePaymentCategory
import com.example.data.model.PaymentMethod
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.UiState
import com.example.data.model.Vertical
import com.example.data.model.resolveOrderMapCoordinates
import com.example.data.remote.QuickiApiClient
import com.example.data.remote.QuickiWebSocketClient
import com.example.data.repository.ApiQuickiStore
import com.example.data.repository.PendingOnlinePayment
import com.example.data.repository.QuickiRepository
import com.example.data.repository.performSafeSignOut
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.QuickiBottomNav
import com.example.ui.components.QuickiNavTabItem
import com.example.ui.components.StickyCartBar
import com.example.ui.components.TopBar
import com.example.ui.components.UpdatePromptDialog
import com.example.ui.components.openExternalUpdateUrl
import com.example.ui.screens.AddressesScreen
import com.example.ui.screens.BookingTrackingScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CatalogModeScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.DealsAndOffersScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.ItemDetailAndAddOnSheet
import com.example.ui.screens.GroceryStoreScreen
import com.example.ui.screens.HelpAndSupportScreen
import com.example.ui.screens.LiveSupportChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InfoPageScreen
import com.example.ui.screens.MobileOtpSignInScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PrivacyAndConsentScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrderSuccessScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersAndBookingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProviderDetailAndBookingScreen
import com.example.ui.screens.ProvidersListScreen
import com.example.ui.screens.RestaurantMenuScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.RewardsAndReferralScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ServicePackagesScreen
import com.example.ui.screens.ServicesTypesScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubcategoryExplorerScreen
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.QuickiTheme
import com.example.ui.viewmodel.QuickiViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val CATEGORIES = "categories"
    const val STORE = "store/{storeId}"
    const val SUBCATEGORY = "subcategory/{vertical}/{subcategory}"
    const val DEALS = "deals"
    const val CATALOG = "catalog/{vertical}/{mode}"
    const val SERVICE_PACKAGES = "service_packages/{serviceType}?categoryId={categoryId}&categoryTitle={categoryTitle}"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val ORDER_SUCCESS = "order_success/{orderId}"
    const val BOOKING_SUCCESS = "booking_success/{bookingId}"
    const val ORDER_TRACK = "order_track/{orderId}"
    const val BOOKING_TRACK = "booking_track/{bookingId}"
    const val REVIEW = "review/{targetType}/{sourceId}/{targetId}/{targetName}"
    const val SERVICES = "services"
    const val PROVIDERS = "providers/{serviceType}"
    const val PROVIDER_DETAIL = "provider/{providerId}?pkgId={pkgId}"
    const val FAVOURITES = "favourites"
    const val ADDRESSES = "addresses"
    const val NOTIFICATIONS = "notifications"
    const val REWARDS = "rewards"
    const val WALLET = "wallet"
    const val HELP = "help?liveChat={liveChat}"
    const val LIVE_CHAT = "support_chat/{ticketId}"
    const val PRIVACY = "privacy"
}

private sealed interface PendingRazorpayAction {
    val pendingPayment: PendingOnlinePayment

    data class OrderAction(override val pendingPayment: PendingOnlinePayment) : PendingRazorpayAction
    data class BookingAction(override val pendingPayment: PendingOnlinePayment) : PendingRazorpayAction
    data class WalletTopUpAction(
        override val pendingPayment: PendingOnlinePayment,
        val amountRupees: Long
    ) : PendingRazorpayAction
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private data class ActiveLocationSheetConfig(
    val title: String,
    val targetAddress: Address?,
    val requireReceiverDetails: Boolean,
    val autoDetectGpsOnOpen: Boolean,
    val confirmLabel: String,
    val navigateToCheckoutOnSuccess: Boolean = false
)

private val bottomTabs = listOf(
    QuickiNavTabItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    QuickiNavTabItem(Routes.SEARCH, "Search", Icons.Filled.Search, Icons.Outlined.Search),
    QuickiNavTabItem(Routes.CATEGORIES, "Categories", Icons.Filled.Category, Icons.Filled.Category),
    QuickiNavTabItem(Routes.ORDERS, "Orders", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    QuickiNavTabItem(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

private val tabOrder = mapOf(
    Routes.HOME to 0,
    Routes.SEARCH to 1,
    Routes.CATEGORIES to 2,
    Routes.ORDERS to 3,
    Routes.PROFILE to 4
)

private enum class RootStage {
    SPLASH,
    ONBOARDING,
    AUTH,
    AUTHENTICATED
}

@Composable
fun QuickiAppRoot(
    pendingDeepLinkRoute: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { QuickiPrefsDataStore(context) }
    // Concrete defaults keep the root routable while DataStore emits its first value.
    // A nullable initial state previously left the app visually stuck on Splash on some devices.
    val onboardingDone by prefs.onboardingDone.collectAsStateWithLifecycle(initialValue = false)
    val authSession by prefs.authSession.collectAsStateWithLifecycle(initialValue = PersistedAuthSession())
    val apiClient = remember(prefs) {
        QuickiApiClient(
            prefs = prefs,
            onSessionExpired = { scope.launch { prefs.clearAuthSession() } }
        )
    }

    var prefsLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(prefs) {
        withTimeoutOrNull(1_500L) {
            prefs.getAuthSessionSnapshot()
        }
        prefsLoaded = true
    }

    LaunchedEffect(apiClient) {
        apiClient.warmUpServer()
        runCatching { apiClient.getConfig() }
    }

    var splashTimerDone by rememberSaveable { mutableStateOf(false) }

    val stage = when {
        !splashTimerDone || !prefsLoaded -> RootStage.SPLASH
        authSession.isAuthenticated -> RootStage.AUTHENTICATED
        !onboardingDone -> RootStage.ONBOARDING
        else -> RootStage.AUTH
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(180, easing = FastOutSlowInEasing))
        },
        label = "quicki_root_stage"
    ) { currentStage ->
        when (currentStage) {
            RootStage.SPLASH -> QuickiTheme(Vertical.FOOD, useLightStatusBarIcons = false) {
                SplashScreen(onFinished = { splashTimerDone = true })
            }
            RootStage.ONBOARDING -> QuickiTheme(Vertical.FOOD, useLightStatusBarIcons = false) {
                OnboardingScreen(
                    onFinishOnboarding = {
                        scope.launch { prefs.setOnboardingDone(true) }
                    }
                )
            }
            RootStage.AUTH -> QuickiTheme(Vertical.FOOD, useLightStatusBarIcons = true) {
                MobileOtpSignInScreen(
                    apiClient = apiClient,
                    onAuthSuccess = { res, phone ->
                        val resolvedPhone = res.user.phone.ifBlank { phone }.filter { it.isDigit() }.takeLast(10)
                        val resolvedUserId = res.user.uid.ifBlank { res.user.id }
                            .ifBlank { if (resolvedPhone.isNotBlank()) "phone_$resolvedPhone" else "" }
                        prefs.saveAuthSession(
                            accessToken = res.accessToken,
                            refreshToken = res.refreshToken,
                            userId = resolvedUserId,
                            phone = resolvedPhone,
                            name = res.user.name,
                            email = res.user.email
                        )
                    }
                )
            }
            RootStage.AUTHENTICATED -> {
                val activeSession = authSession
                val sessionKey = activeSession.userId.ifBlank { "user_${activeSession.userPhone}" }
                key(sessionKey) {
                    val vm: QuickiViewModel = viewModel(
                        key = sessionKey,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val appPrefs = QuickiPrefsDataStore(app)
                                val apiStore = ApiQuickiStore(
                                    api = apiClient,
                                    wsClient = QuickiWebSocketClient(apiClient.okHttpClient),
                                    prefs = appPrefs,
                                    initialUserId = activeSession.userId,
                                    initialPhone = activeSession.userPhone,
                                    initialName = activeSession.userName,
                                    initialEmail = activeSession.userEmail
                                )
                                QuickiViewModel(
                                    repository = QuickiRepository(apiStore = apiStore),
                                    prefs = appPrefs,
                                    currentUserId = sessionKey,
                                    userEmail = activeSession.userEmail.ifBlank { "+91 ${activeSession.userPhone}" },
                                    userDisplayName = activeSession.userName.ifBlank { "Quicki Customer" },
                                    userPhotoUrl = null,
                                    isCloudAccount = true,
                                    onSystemNotify = { title, body, notifId, route ->
                                        QuickiNotificationHelper.showOrderOrBookingNotification(app, title, body, notifId, route)
                                    }
                                )
                            }
                        }
                    )
                    AuthenticatedQuickiApp(
                        vm = vm,
                        pendingDeepLinkRoute = pendingDeepLinkRoute,
                        onDeepLinkConsumed = onDeepLinkConsumed,
                        onSignedOut = {
                            scope.launch {
                                try {
                                    runCatching { withTimeoutOrNull(3000L) { apiClient.logout() } }
                                } finally {
                                    prefs.clearAuthSession()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedQuickiApp(
    vm: QuickiViewModel,
    pendingDeepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeVertical by vm.activeVertical.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val pendingAdd by vm.pendingCartAdd.collectAsStateWithLifecycle()
    val config by vm.config.collectAsStateWithLifecycle()
    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val addressesState by vm.addresses.collectAsStateWithLifecycle()
    val storesState by vm.storesState.collectAsStateWithLifecycle()
    val allItemsState by vm.allItemsState.collectAsStateWithLifecycle()
    val providersState by vm.providersState.collectAsStateWithLifecycle()
    val servicePackages by vm.servicePackagesState.collectAsStateWithLifecycle()
    val bannersState by vm.bannersState.collectAsStateWithLifecycle()
    val categoriesState by vm.categoriesState.collectAsStateWithLifecycle()
    val categoryBrowseState by vm.categoryBrowseState.collectAsStateWithLifecycle()
    val couponsState by vm.couponsState.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val bookingsState by vm.bookingsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val coinTransactionsState by vm.coinTransactionsState.collectAsStateWithLifecycle()
    val walletTransactionsState by vm.walletTransactionsState.collectAsStateWithLifecycle()
    val referralsSummaryState by vm.referralsSummaryState.collectAsStateWithLifecycle()
    val activeQuoteState by vm.activeQuoteState.collectAsStateWithLifecycle()
    val quoteLoading by vm.quoteLoading.collectAsStateWithLifecycle()
    val quoteError by vm.quoteError.collectAsStateWithLifecycle()
    val homeHeadersState by vm.homeHeadersState.collectAsStateWithLifecycle()
    val selectedOrderInvoice by vm.selectedOrderInvoice.collectAsStateWithLifecycle()
    val selectedBookingInvoice by vm.selectedBookingInvoice.collectAsStateWithLifecycle()
    val storeSuggestions by vm.storeSuggestions.collectAsStateWithLifecycle()
    val searchSuggestions by vm.searchSuggestions.collectAsStateWithLifecycle()
    val selectedOrderContacts by vm.selectedOrderContacts.collectAsStateWithLifecycle()
    val bookingWarrantyClaims by vm.bookingWarrantyClaims.collectAsStateWithLifecycle()
    val ticketsState by vm.ticketsState.collectAsStateWithLifecycle()
    val selectedTicketDetail by vm.selectedTicketDetail.collectAsStateWithLifecycle()
    val refundsState by vm.refundsState.collectAsStateWithLifecycle()
    val consentsState by vm.consentsState.collectAsStateWithLifecycle()
    val privacyRequestsState by vm.privacyRequestsState.collectAsStateWithLifecycle()
    val recentSearches by vm.recentSearches.collectAsStateWithLifecycle()
    val selectedStoreItems by vm.selectedStoreItems.collectAsStateWithLifecycle()
    val targetReviews by vm.targetReviews.collectAsStateWithLifecycle()
    val lockedSlots by vm.lockedSlots.collectAsStateWithLifecycle()
    val loadingSlots by vm.loadingSlots.collectAsStateWithLifecycle()
    val isPlacingOrder by vm.isPlacingOrder.collectAsStateWithLifecycle()
    val isCreatingBooking by vm.isCreatingBooking.collectAsStateWithLifecycle()
    val isSavingAddress by vm.isSavingAddress.collectAsStateWithLifecycle()
    val locationConfirmed by vm.locationConfirmed.collectAsStateWithLifecycle()
    val isSeeding by vm.isSeeding.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val serviceabilityWarning by vm.serviceabilityWarning.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val addressesList = (addressesState as? UiState.Success)?.data.orEmpty()
    val defaultAddress = remember(addressesList) {
        addressesList.firstOrNull { it.defaultAddress } ?: addressesList.firstOrNull()
    }
    val verifiedPhone by vm.verifiedPhone.collectAsStateWithLifecycle()
    val unreadNotifs = remember(notificationsState) {
        (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRazorpay by remember { mutableStateOf<PendingRazorpayAction?>(null) }
    var locationSheetConfig by remember { mutableStateOf<ActiveLocationSheetConfig?>(null) }
    var locationSheetError by remember { mutableStateOf<String?>(null) }
    var startupLocationPromptShown by remember { mutableStateOf(false) }

    val currentVersionCode = BuildConfig.VERSION_CODE.toLong()
    val hasUpdate = config.latestVersionCode > currentVersionCode
    val isForcedUpdate = config.forceUpdate || currentVersionCode < config.minVersionCode
    var dismissedVersionCode by remember { mutableStateOf(0L) }
    var showUpdateManually by remember { mutableStateOf(false) }
    val showUpdateDialog = (hasUpdate && (isForcedUpdate || config.latestVersionCode > dismissedVersionCode)) ||
        (showUpdateManually && hasUpdate)

    val updateStateFlow = remember { MutableStateFlow<InAppUpdateState>(InAppUpdateState.Idle) }
    val updateState by updateStateFlow.collectAsStateWithLifecycle()
    var updateDownloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingInstallApk by remember { mutableStateOf<File?>(null) }

    val apkInstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val apk = pendingInstallApk
        if (result.resultCode != Activity.RESULT_OK && apk != null && apk.exists()) {
            if (result.resultCode != Activity.RESULT_CANCELED) {
                updateStateFlow.value = InAppUpdateState.Error(
                    "Android installer could not finish updating. Tap Retry or open in browser."
                )
            } else {
                updateStateFlow.value = InAppUpdateState.ReadyToInstall(apk, apk.length())
            }
        }
    }

    val verifyAndInstallApk: (File) -> Unit = { apkFile ->
        scope.launch {
            when (val verification = withContext(Dispatchers.IO) { InAppApkUpdater.verifyDownloadedApk(context, apkFile) }) {
                is ApkVerificationResult.Compatible -> {
                    pendingInstallApk = apkFile
                    if (InAppApkUpdater.canRequestPackageInstalls(context)) {
                        updateStateFlow.value = InAppUpdateState.ReadyToInstall(apkFile, apkFile.length())
                        val installIntent = InAppApkUpdater.buildInstallIntent(context, apkFile)
                        val launched = if (installIntent != null) {
                            runCatching {
                                apkInstallLauncher.launch(installIntent)
                                true
                            }.getOrElse {
                                InAppApkUpdater.installApk(context, apkFile)
                            }
                        } else {
                            false
                        }
                        if (!launched) {
                            vm.emitMessage("Download complete. Tap Install Now to open the installer.")
                        }
                    } else {
                        updateStateFlow.value = InAppUpdateState.NeedsInstallPermission(apkFile, apkFile.length())
                    }
                }

                is ApkVerificationResult.SignatureMismatch -> {
                    pendingInstallApk = null
                    updateStateFlow.value = InAppUpdateState.SignatureMismatch(
                        apkFile = apkFile,
                        sizeBytes = apkFile.length(),
                        detail = "Installed cert ${verification.installedCertSha256.take(11)} != APK cert ${verification.apkCertSha256.take(11)}"
                    )
                }

                is ApkVerificationResult.VersionDowngrade -> {
                    pendingInstallApk = null
                    updateStateFlow.value = InAppUpdateState.Error(
                        "Downloaded update (code ${verification.apkVersionCode}) is not newer than installed version (${verification.installedVersionCode})."
                    )
                }

                is ApkVerificationResult.PackageMismatch -> {
                    pendingInstallApk = null
                    updateStateFlow.value = InAppUpdateState.Error(
                        "Update package ID mismatch (${verification.actualPackage})."
                    )
                }

                is ApkVerificationResult.Unreadable -> {
                    pendingInstallApk = null
                    updateStateFlow.value = InAppUpdateState.Error(verification.reason)
                }
            }
        }
    }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = pendingInstallApk
        if (apk != null && apk.exists()) {
            if (InAppApkUpdater.canRequestPackageInstalls(context)) {
                verifyAndInstallApk(apk)
            } else {
                updateStateFlow.value = InAppUpdateState.NeedsInstallPermission(apk, apk.length())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            updateDownloadJob?.cancel()
            updateDownloadJob = null
        }
    }

    val startInAppUpdate: () -> Unit = {
        val targetUrl = config.updateUrl.trim()
        if (updateDownloadJob?.isActive != true) {
            if (!InAppApkUpdater.isDirectApkUrl(targetUrl)) {
                val opened = openExternalUpdateUrl(context, targetUrl)
                if (opened) {
                    vm.emitMessage("Opening release page in browser (no direct APK attached).")
                } else {
                    vm.emitMessage("Update link unavailable. Set a valid HTTPS APK URL in config/app.")
                }
            } else {
                val versionLabel = config.latestVersionName.ifBlank { config.latestVersionCode.toString() }
                updateStateFlow.value = InAppUpdateState.Downloading(0, 0L, -1L)
                updateDownloadJob = scope.launch {
                    try {
                        val result = InAppApkUpdater.downloadApk(
                            context = context,
                            rawUrl = targetUrl,
                            versionLabel = versionLabel,
                            onState = { next -> updateStateFlow.value = next }
                        )
                        result.onSuccess { apkFile ->
                            verifyAndInstallApk(apkFile)
                        }.onFailure { err ->
                            updateStateFlow.value = InAppUpdateState.Error(
                                err.message?.takeIf { it.isNotBlank() } ?: "Could not download the update. Please try again."
                            )
                        }
                    } catch (_: CancellationException) {
                        updateStateFlow.value = InAppUpdateState.Idle
                    } finally {
                        updateDownloadJob = null
                    }
                }
            }
        }
    }

    var currentToastIsError by remember { mutableStateOf(false) }
    LaunchedEffect(vm) {
        vm.toastEvents.collect { event ->
            currentToastIsError = event.isError
            if (event.isError) {
                Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = event.message,
                duration = if (event.isError) SnackbarDuration.Long else SnackbarDuration.Short
            )
        }
    }

    var askedNotificationForUserId by remember { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            QuickiNotificationHelper.subscribeToUpdatesTopic()
        }
    }
    LaunchedEffect(profile?.id) {
        val uid = profile?.id
        if (
            uid != null &&
            askedNotificationForUserId != uid &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !QuickiNotificationHelper.hasNotificationPermission(context)
        ) {
            askedNotificationForUserId = uid
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val navController = rememberNavController()
    LaunchedEffect(pendingDeepLinkRoute, profile != null) {
        if (!pendingDeepLinkRoute.isNullOrBlank() && profile != null) {
            runCatching { navController.navigate(pendingDeepLinkRoute) }
            onDeepLinkConsumed()
        }
    }
    LaunchedEffect(vm) {
        RazorpayCoordinator.results.collect { res ->
            val pending = pendingRazorpay
            pendingRazorpay = null
            if (res.success && !res.paymentId.isNullOrBlank()) {
                if (pending != null) {
                    vm.verifyRazorpayPayment(
                        pending = pending.pendingPayment,
                        razorpayPaymentId = res.paymentId,
                        razorpayOrderId = res.orderId,
                        razorpaySignature = res.signature,
                        onVerified = {
                            when (pending) {
                                is PendingRazorpayAction.OrderAction -> {
                                    vm.clearCart()
                                    navController.navigate("order_success/${pending.pendingPayment.referenceId}") {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                }
                                is PendingRazorpayAction.BookingAction -> {
                                    navController.navigate("booking_success/${pending.pendingPayment.referenceId}") {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                }
                                is PendingRazorpayAction.WalletTopUpAction -> {
                                    vm.refreshWalletAndAccount()
                                    vm.emitMessage("₹${pending.amountRupees} added to Quiki Wallet!")
                                }
                            }
                        },
                        onFailed = { /* Error toast already emitted; pending recovery state stays intact for auto-sync. */ }
                    )
                } else {
                    vm.verifyOrRecoverSavedPendingPayment(
                        razorpayPaymentId = res.paymentId,
                        razorpayOrderId = res.orderId,
                        razorpaySignature = res.signature,
                        onRecovered = {
                            vm.refreshWalletAndAccount()
                        }
                    )
                }
            } else {
                vm.emitMessage(res.errorMessage ?: "Checking payment status...")
                vm.reconcilePendingPayment()
            }
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    var suggestionDetailPair by remember { mutableStateOf<Pair<com.example.data.model.Store, com.example.data.model.StoreItem>?>(null) }

    LaunchedEffect(addressesState, locationConfirmed, currentRoute) {
        val settled = addressesState is UiState.Success || addressesState is UiState.Error
        if (settled && !locationConfirmed && !startupLocationPromptShown && currentRoute == Routes.HOME) {
            startupLocationPromptShown = true
            locationSheetError = null
            locationSheetConfig = ActiveLocationSheetConfig(
                title = "Set Delivery Location",
                targetAddress = defaultAddress,
                requireReceiverDetails = false,
                autoDetectGpsOnOpen = true,
                confirmLabel = "Save & Continue"
            )
        }
    }

    val themeVertical = when {
        currentRoute == Routes.HOME -> activeVertical
        currentRoute == Routes.STORE -> {
            val sid = navBackStackEntry?.arguments?.getString("storeId").orEmpty()
            val storeVert = storesList.find { it.id == sid }?.vertical
            safeEnum(storeVert, Vertical.FOOD)
        }
        currentRoute == Routes.SUBCATEGORY || currentRoute == Routes.CATALOG -> {
            safeEnum(navBackStackEntry?.arguments?.getString("vertical"), Vertical.FOOD)
        }
        currentRoute == Routes.CATEGORIES -> activeVertical
        currentRoute in listOf(
            Routes.SERVICES,
            Routes.PROVIDERS,
            Routes.PROVIDER_DETAIL,
            Routes.SERVICE_PACKAGES,
            Routes.BOOKING_SUCCESS,
            Routes.BOOKING_TRACK
        ) -> Vertical.SERVICES
        currentRoute == Routes.CART || currentRoute == Routes.CHECKOUT -> {
            if (!cart.empty) cart.vertical else Vertical.FOOD
        }
        else -> Vertical.FOOD
    }

    val isFullBleedTop = currentRoute == Routes.HOME || currentRoute == Routes.STORE
    val useLightStatusIcons = currentRoute == Routes.STORE

    QuickiTheme(
        vertical = themeVertical,
        useLightStatusBarIcons = useLightStatusIcons
    ) {
        val showBottomBar = remember(currentRoute) { currentRoute in bottomTabs.map { it.route } }
        val accent = LocalQuickiAccent.current

        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(
                            bottom = if (!cart.empty && currentRoute != Routes.CART && currentRoute != Routes.CHECKOUT) {
                                76.dp
                            } else {
                                14.dp
                            }
                        )
                ) { data ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (currentToastIsError) DangerRed else Color(0xFF1C1F24),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            if (currentToastIsError) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = data.visuals.message,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (currentToastIsError) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.White,
            bottomBar = {
                if (showBottomBar) {
                    val activeTabRoute = bottomTabs.firstOrNull { tab ->
                        navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                    }?.route
                    QuickiBottomNav(
                        items = bottomTabs,
                        selectedRoute = activeTabRoute,
                        onSelect = { tab ->
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .then(if (isFullBleedTop) Modifier else Modifier.statusBarsPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    enterTransition = {
                        val fromTab = tabOrder[initialState.destination.route]
                        val toTab = tabOrder[targetState.destination.route]
                        if (fromTab != null && toTab != null && fromTab != toTab) {
                            fadeIn(tween(130, easing = FastOutSlowInEasing))
                        } else {
                            slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 12 } +
                                fadeIn(tween(160))
                        }
                    },
                    exitTransition = {
                        val fromTab = tabOrder[initialState.destination.route]
                        val toTab = tabOrder[targetState.destination.route]
                        if (fromTab != null && toTab != null && fromTab != toTab) {
                            fadeOut(tween(90))
                        } else {
                            slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { -it / 14 } +
                                fadeOut(tween(120))
                        }
                    },
                    popEnterTransition = {
                        val fromTab = tabOrder[initialState.destination.route]
                        val toTab = tabOrder[targetState.destination.route]
                        if (fromTab != null && toTab != null && fromTab != toTab) {
                            fadeIn(tween(130, easing = FastOutSlowInEasing))
                        } else {
                            slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 12 } +
                                fadeIn(tween(160))
                        }
                    },
                    popExitTransition = {
                        val fromTab = tabOrder[initialState.destination.route]
                        val toTab = tabOrder[targetState.destination.route]
                        if (fromTab != null && toTab != null && fromTab != toTab) {
                            fadeOut(tween(90))
                        } else {
                            slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { it / 12 } +
                                fadeOut(tween(120))
                        }
                    }
                ) {
                    composable(Routes.HOME) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HomeScreen(
                                activeVertical = activeVertical,
                                userProfile = profile,
                                unreadNotifications = unreadNotifs,
                                bannersState = bannersState,
                                homeHeader = homeHeadersState[activeVertical],
                                couponsState = couponsState,
                                storesState = storesState,
                                allItemsState = allItemsState,
                                providersState = providersState,
                                servicePackages = servicePackages,
                                ordersState = ordersState,
                                cart = cart,
                                isSeeding = isSeeding,
                                isRefreshing = isRefreshing,
                                onRefresh = { vm.refreshCatalog() },
                                demoMode = config.demoMode,
                                onSelectVertical = { vm.setVertical(it) },
                                onOpenAddresses = { navController.navigate(Routes.ADDRESSES) },
                                onOpenLocationPicker = {
                                    locationSheetError = null
                                    locationSheetConfig = ActiveLocationSheetConfig(
                                        title = "Select Delivery Location",
                                        targetAddress = defaultAddress,
                                        requireReceiverDetails = false,
                                        autoDetectGpsOnOpen = defaultAddress?.hasValidCoordinates != true,
                                        confirmLabel = "Save Location"
                                    )
                                },
                                onSavePickedLocation = { label, streetLine, landmark, city, state, pincode, lat, lng ->
                                    vm.saveAddress(
                                        addressId = defaultAddress?.id,
                                        label = label,
                                        fullAddress = streetLine,
                                        landmark = landmark,
                                        city = city,
                                        pincode = pincode,
                                        makeDefault = true,
                                        lat = lat,
                                        lng = lng,
                                        state = state,
                                        recipientName = defaultAddress?.recipientName.orEmpty(),
                                        recipientPhone = defaultAddress?.recipientPhone.orEmpty(),
                                        onSuccess = {}
                                    )
                                },
                                onOpenRewards = { navController.navigate(Routes.REWARDS) },
                                onOpenSearch = {
                                    navController.navigate(Routes.SEARCH) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenFavorites = { navController.navigate(Routes.FAVOURITES) },
                                onOpenDeals = { navController.navigate(Routes.DEALS) },
                                onOpenOrder = { orderId -> navController.navigate("order_track/$orderId") },
                                onOpenSubcategory = { vert, sub ->
                                    if (vert == Vertical.GROCERY || vert == Vertical.SERVICES) {
                                        vm.setVertical(vert)
                                    } else {
                                        vm.setVertical(vert)
                                        val category = categoriesState.firstOrNull {
                                            it.name.equals(sub, ignoreCase = true) || it.slug.equals(sub, ignoreCase = true)
                                        }
                                        navController.navigate("subcategory/${vert.name}/${Uri.encode(category?.id ?: sub)}")
                                    }
                                },
                                onOpenCatalogMode = { vert, mode ->
                                    if (vert == Vertical.GROCERY || vert == Vertical.SERVICES) {
                                        vm.setVertical(vert)
                                    } else {
                                        vm.setVertical(vert)
                                        navController.navigate("catalog/${vert.name}/$mode")
                                    }
                                },
                                onOpenAllServices = {
                                    vm.setVertical(Vertical.SERVICES)
                                },
                                onOpenStore = { store ->
                                    val storeVert = safeEnum(store.vertical, Vertical.FOOD)
                                    if (storeVert == Vertical.GROCERY || storeVert == Vertical.SERVICES) {
                                        vm.setVertical(storeVert)
                                    } else {
                                        vm.setVertical(storeVert)
                                        navController.navigate("store/${store.id}")
                                    }
                                },
                                onOpenServiceType = { _ ->
                                    vm.setVertical(Vertical.SERVICES)
                                },
                                onOpenProvider = { _ ->
                                    vm.setVertical(Vertical.SERVICES)
                                },
                                onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                                onDecrementItem = { vm.decrementItemById(it) },
                                onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                                onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                                onSeedDemo = { vm.refreshCatalog(force = true) },
                                onRetry = { vm.refreshCatalog(force = true) },
                                categories = categoriesState,
                                onOpenBanner = { banner ->
                                    val action = banner.actionType?.uppercase().orEmpty()
                                    val value = banner.actionValue?.trim().orEmpty()
                                    when {
                                        action == "STORE" && value.isNotBlank() -> {
                                            navController.navigate("store/$value")
                                        }
                                        action == "CATEGORY" && value.isNotBlank() -> {
                                            val vert = safeEnum(banner.vertical, activeVertical)
                                            if (vert == Vertical.GROCERY || vert == Vertical.SERVICES) {
                                                vm.setVertical(vert)
                                            } else {
                                                vm.setVertical(vert)
                                                navController.navigate("subcategory/${vert.name}/${Uri.encode(value)}")
                                            }
                                        }
                                        action == "VERTICAL" && value.isNotBlank() -> {
                                            val vert = safeEnum(value, activeVertical)
                                            vm.setVertical(vert)
                                        }
                                        action == "COUPON" || action == "DEALS" || !banner.couponCode.isNullOrBlank() -> {
                                            navController.navigate(Routes.DEALS)
                                        }
                                        else -> navController.navigate(Routes.DEALS)
                                    }
                                },
                                onAddItemWithVariant = { store, item, addOns, qty, variant ->
                                    vm.addToCart(store, item, addOns, qty, selectedVariant = variant)
                                },
                                serviceabilityWarning = serviceabilityWarning,
                                pausedVerticals = config.pausedVerticals
                            )
                            StickyCartBar(
                                cart = cart,
                                config = config,
                                onOpenCart = { navController.navigate(Routes.CART) },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    composable(Routes.SEARCH) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LaunchedEffect(Unit) { vm.loadSearchSuggestions() }
                            SearchScreen(
                                searchSuggestions = searchSuggestions,
                                storesState = storesState,
                                allItemsState = allItemsState,
                                providersState = providersState,
                                cart = cart,
                                recentSearches = recentSearches,
                                userProfile = profile,
                                onSaveRecent = { vm.saveRecentSearch(it) },
                                onClearRecent = { vm.clearRecentSearches() },
                                onOpenStore = { store ->
                                    vm.setVertical(safeEnum(store.vertical, Vertical.FOOD))
                                    navController.navigate("store/${store.id}")
                                },
                                onOpenProvider = { provider ->
                                    vm.setVertical(Vertical.SERVICES)
                                    navController.navigate("provider/${provider.id}")
                                },
                                onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                                onAddItemWithVariant = { store, item, addOns, qty, variant -> vm.addToCart(store, item, addOns, qty, variant) },
                                onDecrementItem = { vm.decrementItemById(it) },
                                onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                                onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                                isRefreshing = isRefreshing,
                                onRefresh = { vm.refreshCatalog() },
                                onRetry = { vm.refreshCatalog(force = true) },
                                onQueryChanged = { vm.searchCatalogLive(it) },
                                onBack = null
                            )
                            StickyCartBar(
                                cart = cart,
                                config = config,
                                onOpenCart = { navController.navigate(Routes.CART) },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            activeVertical = activeVertical,
                            categories = categoriesState,
                            isRefreshing = isRefreshing,
                            onRetry = { vm.refreshCatalog(force = true) },
                            onSelectVertical = { vm.setVertical(it) },
                            onOpenSubcategory = { vertical, category ->
                                vm.setVertical(vertical)
                                if (vertical == Vertical.SERVICES) {
                                    val serviceType = com.example.data.remote.ApiJsonMapper.mapServiceType(category.slug.ifBlank { category.name })
                                    navController.navigate("service_packages/${serviceType.name}?categoryId=${Uri.encode(category.id)}&categoryTitle=${Uri.encode(category.name)}")
                                } else {
                                    navController.navigate("subcategory/${vertical.name}/${Uri.encode(category.id)}")
                                }
                            }
                        )
                    }

                    composable(Routes.ORDERS) {
                        OrdersAndBookingsScreen(
                            ordersState = ordersState,
                            bookingsState = bookingsState,
                            onOpenOrder = { navController.navigate("order_track/$it") },
                            onOpenBooking = { navController.navigate("booking_track/$it") },
                            onReorder = { order ->
                                vm.reorderFromOrder(order) { navController.navigate(Routes.CART) }
                            },
                            onRateOrder = { order ->
                                navController.navigate("review/ORDER/${order.id}/${order.storeId}/${Uri.encode(order.storeName)}")
                            },
                            onRateBooking = { booking ->
                                navController.navigate("review/BOOKING/${booking.id}/${booking.providerId}/${Uri.encode(booking.providerName)}")
                            },
                            onRetry = { vm.refreshCatalog(force = true) },
                            isRefreshing = isRefreshing
                        )
                    }

                    composable(Routes.PROFILE) {
                        val totalOrdersCount = ((ordersState as? UiState.Success)?.data?.size ?: 0) +
                            ((bookingsState as? UiState.Success)?.data?.size ?: 0)
                        ProfileScreen(
                            profile = profile,
                            config = config,
                            unreadNotifications = unreadNotifs,
                            isSeeding = isRefreshing,
                            isCloudAccount = vm.isCloudAccount,
                            onUpdateProfile = { name, phone ->
                                vm.updateProfileBasic(name, phone) {}
                            },
                            onOpenOrders = {
                                navController.navigate(Routes.ORDERS) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenWallet = { navController.navigate(Routes.WALLET) { launchSingleTop = true } },
                            onOpenAddresses = { navController.navigate(Routes.ADDRESSES) { launchSingleTop = true } },
                            onOpenFavorites = { navController.navigate(Routes.FAVOURITES) { launchSingleTop = true } },
                            onOpenRewards = { navController.navigate(Routes.REWARDS) { launchSingleTop = true } },
                            onOpenDeals = { navController.navigate(Routes.DEALS) { launchSingleTop = true } },
                            onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) { launchSingleTop = true } },
                            onOpenHelp = { navController.navigate("help?liveChat=false") { launchSingleTop = true } },
                            onOpenLiveChat = { navController.navigate("help?liveChat=true") { launchSingleTop = true } },
                            onOpenPrivacy = { navController.navigate(Routes.PRIVACY) { launchSingleTop = true } },
                            onOpenUpdate = {
                                if (hasUpdate) {
                                    dismissedVersionCode = 0L
                                    showUpdateManually = true
                                } else {
                                    vm.checkForUpdates(manual = true) { foundUpdate ->
                                        if (foundUpdate) {
                                            dismissedVersionCode = 0L
                                            showUpdateManually = true
                                        }
                                    }
                                }
                            },
                            onSeedDemo = { vm.refreshCatalog(force = true) },
                            onDeleteAccount = {
                                vm.deleteAccount {
                                    performSafeSignOut(scope, onSignedOut)
                                }
                            },
                            onLogout = {
                                performSafeSignOut(scope, onSignedOut)
                            },
                            ordersCount = totalOrdersCount,
                            onUploadAvatar = { base64DataUri, fileName ->
                                vm.uploadProfileAvatar(base64DataUri, fileName)
                            }
                        )
                    }

                    composable(
                        route = Routes.SUBCATEGORY,
                        arguments = listOf(
                            navArgument("vertical") { type = NavType.StringType },
                            navArgument("subcategory") { type = NavType.StringType }
                        )
                    ) { backStack ->
                        val vert = safeEnum(backStack.arguments?.getString("vertical"), Vertical.FOOD)
                        val sub = Uri.decode(backStack.arguments?.getString("subcategory").orEmpty())
                        val selectedCategory = categoriesState.firstOrNull { category ->
                            category.id.equals(sub, ignoreCase = true) ||
                                category.slug.equals(sub, ignoreCase = true) ||
                                category.name.equals(sub, ignoreCase = true)
                        }
                        LaunchedEffect(vert, selectedCategory?.id) {
                            if (vert != Vertical.SERVICES) selectedCategory?.let(vm::loadCategoryBrowse)
                        }
                        SubcategoryExplorerScreen(
                            vertical = vert,
                            initialSubcategory = sub,
                            storesState = storesState,
                            allItemsState = allItemsState,
                            cart = cart,
                            config = config,
                            userProfile = profile,
                            isRefreshing = isRefreshing,
                            onRefresh = { vm.refreshCatalog() },
                            onBack = { navController.popBackStack() },
                            onOpenStore = { store ->
                                vm.setVertical(safeEnum(store.vertical, vert))
                                navController.navigate("store/${store.id}")
                            },
                            onOpenCart = { navController.navigate(Routes.CART) },
                            onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                            onAddItemWithVariant = { store, item, addOns, qty, variant -> vm.addToCart(store, item, addOns, qty, variant) },
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                            onRetry = { vm.refreshCatalog(force = true) },
                            categories = categoriesState
                        )
                    }

                    composable(Routes.DEALS) {
                        DealsAndOffersScreen(
                            couponsState = couponsState,
                            storesState = storesState,
                            allItemsState = allItemsState,
                            cart = cart,
                            config = config,
                            userProfile = profile,
                            onBack = { navController.popBackStack() },
                            onApplyCoupon = { coupon ->
                                if (cart.empty) {
                                    vm.emitMessage("Add items to cart first, then use code ${coupon.code}!")
                                } else {
                                    vm.validateAndApplyCouponCode(coupon.code) {
                                        navController.navigate(Routes.CART)
                                    }
                                }
                            },
                            onOpenStore = { store ->
                                vm.setVertical(safeEnum(store.vertical, Vertical.FOOD))
                                navController.navigate("store/${store.id}")
                            },
                            onOpenCart = { navController.navigate(Routes.CART) },
                            onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                            onAddItemWithVariant = { store, item, addOns, qty, variant -> vm.addToCart(store, item, addOns, qty, variant) },
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                            onRetry = { vm.refreshCatalog(force = true) }
                        )
                    }

                    composable(
                        route = Routes.CATALOG,
                        arguments = listOf(
                            navArgument("vertical") { type = NavType.StringType },
                            navArgument("mode") { type = NavType.StringType }
                        )
                    ) { backStack ->
                        val vert = safeEnum(backStack.arguments?.getString("vertical"), Vertical.FOOD)
                        val mode = backStack.arguments?.getString("mode").orEmpty()
                        CatalogModeScreen(
                            vertical = vert,
                            mode = mode,
                            storesState = storesState,
                            allItemsState = allItemsState,
                            cart = cart,
                            config = config,
                            userProfile = profile,
                            onBack = { navController.popBackStack() },
                            onOpenStore = { store ->
                                vm.setVertical(safeEnum(store.vertical, vert))
                                navController.navigate("store/${store.id}")
                            },
                            onOpenCart = { navController.navigate(Routes.CART) },
                            onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                            onAddItemWithVariant = { store, item, addOns, qty, variant -> vm.addToCart(store, item, addOns, qty, variant) },
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                            onRetry = { vm.refreshCatalog(force = true) }
                        )
                    }

                    composable(
                        route = Routes.SERVICE_PACKAGES,
                        arguments = listOf(
                            navArgument("serviceType") { type = NavType.StringType },
                            navArgument("categoryId") { type = NavType.StringType; nullable = true; defaultValue = null },
                            navArgument("categoryTitle") { type = NavType.StringType; nullable = true; defaultValue = null }
                        )
                    ) { backStack ->
                        val serviceType = safeEnum(backStack.arguments?.getString("serviceType"), ServiceType.ELECTRICIAN)
                        val serviceCategoryId = backStack.arguments?.getString("categoryId")
                        val serviceCategoryTitle = backStack.arguments?.getString("categoryTitle")?.let(Uri::decode)
                        ServicePackagesScreen(
                            serviceType = serviceType,
                            providersState = providersState,
                            servicePackages = servicePackages,
                            onBack = { navController.popBackStack() },
                            onSelectProvider = { provider, pkg ->
                                val pkgSuffix = if (pkg != null) "?pkgId=${Uri.encode(pkg.id)}" else ""
                                navController.navigate("provider/${provider.id}$pkgSuffix")
                            },
                            onViewAllPros = { navController.navigate("providers/${serviceType.name}") }
                        )
                    }

                    composable(
                        route = Routes.STORE,
                        arguments = listOf(navArgument("storeId") { type = NavType.StringType })
                    ) { backStack ->
                        val storeId = backStack.arguments?.getString("storeId").orEmpty()
                        val store = (storesState as? UiState.Success)?.data?.find { it.id == storeId }
                        LaunchedEffect(storeId) {
                            if (storeId.isNotBlank()) {
                                vm.loadStoreItems(storeId)
                                vm.loadReviewsForTarget(storeId)
                            }
                        }
                        if (store != null) {
                            if (safeEnum(store.vertical, Vertical.FOOD) == Vertical.GROCERY) {
                                GroceryStoreScreen(
                                    store = store,
                                    itemsState = selectedStoreItems,
                                    cart = cart,
                                    config = config,
                                    userProfile = profile,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                                    onAddItem = { item, qty -> vm.addToCart(store, item, emptyList(), qty) },
                                    onAddItemWithVariant = { item, addOns, qty, variant -> vm.addToCart(store, item, addOns, qty, variant) },
                                    onDecrementItem = { vm.decrementItemById(it) },
                                    onOpenCart = { navController.navigate(Routes.CART) },
                                    onRetry = { vm.loadStoreItems(storeId) }
                                )
                            } else {
                                RestaurantMenuScreen(
                                    store = store,
                                    itemsState = selectedStoreItems,
                                    cart = cart,
                                    config = config,
                                    userProfile = profile,
                                    onBack = { navController.popBackStack() },
                                    onToggleFavoriteStore = { vm.toggleFavoriteStore(store.id) },
                                    onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                                    onAddItem = { item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                                    onAddItemWithVariant = { item, addOns, qty, variant -> vm.addToCart(store, item, addOns, qty, variant) },
                                    onDecrementItem = { vm.decrementItemById(it) },
                                    onOpenCart = { navController.navigate(Routes.CART) },
                                    onRetry = {
                                        vm.loadStoreItems(storeId)
                                        vm.loadReviewsForTarget(storeId)
                                    },
                                    reviewsState = targetReviews
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White)
                                    .statusBarsPadding()
                            ) {
                                TopBar(
                                    title = "Store",
                                    onBack = { navController.popBackStack() },
                                    showBottomDivider = true
                                )
                                when (storesState) {
                                    is UiState.Loading -> ListLoadingSkeleton(3)
                                    is UiState.Error -> ErrorStateView(
                                        message = (storesState as UiState.Error).message,
                                        onRetry = { vm.refreshCatalog(force = true) }
                                    )
                                    is UiState.Success -> EmptyStateView(
                                        icon = Icons.Filled.Storefront,
                                        title = "Store not found",
                                        subtitle = "This store may have moved or is temporarily unavailable.",
                                        actionLabel = "Go Back",
                                        onAction = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    composable(Routes.CART) {
                        val cartStoreId = cart.storeId
                        val cartExcludeIds = remember(cart.items) { cart.items.map { it.itemId } }
                        val cartStore = (storesState as? UiState.Success)?.data?.firstOrNull { it.id == cartStoreId }
                        LaunchedEffect(cartStoreId, cartExcludeIds) {
                            vm.loadStoreSuggestions(cartStoreId, cartExcludeIds)
                        }
                        CartScreen(
                            suggestions = storeSuggestions,
                            onAddSuggestion = if (cartStore != null) {
                                { sug ->
                                    if (sug.variants.size > 1 || sug.addOns.isNotEmpty()) suggestionDetailPair = cartStore to sug
                                    else vm.addToCart(cartStore, sug, emptyList(), 1)
                                }
                            } else null,
                            cart = cart,
                            config = config,
                            couponsState = couponsState,
                            availableCoins = profile?.coinsBalance ?: 0L,
                            onBack = { navController.popBackStack() },
                            onIncrement = { vm.incrementCartItem(it) },
                            onDecrement = { vm.decrementCartItem(it) },
                            onApplyCoupon = { vm.applyCoupon(it) },
                            onValidatePromoCode = { code, done -> vm.validateAndApplyCouponCode(code, done) },
                            onRemoveCoupon = { vm.removeCoupon() },
                            onToggleRedeemCoins = { vm.toggleRedeemCoins() },
                            onClearCart = { vm.clearCart() },
                            onProceedCheckout = {
                                if (defaultAddress == null || !defaultAddress.isCheckoutComplete) {
                                    locationSheetError = null
                                    locationSheetConfig = ActiveLocationSheetConfig(
                                        title = "Delivery Details & Map Pin",
                                        targetAddress = defaultAddress,
                                        requireReceiverDetails = true,
                                        autoDetectGpsOnOpen = defaultAddress?.hasValidCoordinates != true,
                                        confirmLabel = "Save & Go to Checkout",
                                        navigateToCheckoutOnSuccess = true
                                    )
                                } else {
                                    navController.navigate(Routes.CHECKOUT) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onBrowseHome = {
                                navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = false } }
                            }
                        )
                    }

                    composable(Routes.CHECKOUT) {
                        val chkStoreId = cart.storeId
                        val chkExcludeIds = cart.items.map { it.itemId }.distinct()
                        val chkStore = storesList.firstOrNull { it.id == chkStoreId }
                        LaunchedEffect(Unit) {
                            vm.refreshWalletAndAccount()
                            vm.reconcilePendingPayment()
                        }
                        LaunchedEffect(chkStoreId, chkExcludeIds) {
                            vm.loadStoreSuggestions(chkStoreId, chkExcludeIds)
                        }
                        val openCheckoutLocationSheet: (Address?) -> Unit = { target ->
                            locationSheetError = null
                            locationSheetConfig = ActiveLocationSheetConfig(
                                title = "Delivery Details & Map Pin",
                                targetAddress = target ?: defaultAddress,
                                requireReceiverDetails = true,
                                autoDetectGpsOnOpen = (target ?: defaultAddress)?.hasValidCoordinates != true,
                                confirmLabel = "Save & Continue"
                            )
                        }
                        val handlePlaceOrderWithCategory: (String, PaymentMethod, Int, OnlinePaymentCategory?) -> Unit = { addr, payment, tipRupees, onlineCat ->
                            val matched = addressesList.firstOrNull { it.formattedLine == addr } ?: defaultAddress
                            if (matched == null || !matched.isCheckoutComplete) {
                                val missing = matched?.missingCheckoutFields?.joinToString(", ")
                                    ?: "receiver name, delivery address & map pin"
                                vm.emitError("Please complete $missing before placing order.")
                                openCheckoutLocationSheet(matched)
                            } else if (payment == PaymentMethod.RAZORPAY) {
                                val activity = context.findActivity()
                                if (activity == null) {
                                    vm.emitMessage("Unable to open online payment from this screen.")
                                } else {
                                    vm.prepareOrderRazorpay(addr, tipRupees = tipRupees) { pending ->
                                        pendingRazorpay = PendingRazorpayAction.OrderAction(pending)
                                        val amountRupees = (pending.paymentCreate.amountPaise / 100L).toInt().coerceAtLeast(1)
                                        RazorpayCoordinator.startCheckout(
                                            activity = activity,
                                            amountRupees = amountRupees,
                                            customerName = matched.recipientName.ifBlank { profile?.name.orEmpty() },
                                            customerEmail = profile?.email.orEmpty(),
                                            customerPhone = matched.recipientPhone.ifBlank { profile?.phone.orEmpty().ifBlank { verifiedPhone } },
                                            description = "Quiki Order • ${cart.storeName}",
                                            keyIdOverride = pending.paymentCreate.razorpayKeyId,
                                            razorpayOrderId = pending.paymentCreate.razorpayOrderId,
                                            amountPaiseOverride = pending.paymentCreate.amountPaise,
                                            preferredMethod = onlineCat?.rzpMethod
                                        )
                                    }
                                }
                            } else {
                                vm.placeOrder(addr, payment, tipRupees = tipRupees) { orderId ->
                                    navController.navigate("order_success/$orderId") {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                }
                            }
                        }
                        CheckoutScreen(
                            cart = cart,
                            config = config,
                            addressesState = addressesState,
                            defaultAddressText = profile?.defaultAddressText,
                            availableCoins = profile?.coinsBalance ?: 0L,
                            walletBalance = profile?.walletBalance ?: 0L,
                            isPlacingOrder = isPlacingOrder,
                            onBack = { navController.popBackStack() },
                            onAddAddress = { navController.navigate(Routes.ADDRESSES) },
                            onToggleRedeemCoins = { vm.toggleRedeemCoins() },
                            onPlaceOrder = { addr, payment -> handlePlaceOrderWithCategory(addr, payment, 0, null) },
                            serverQuote = activeQuoteState,
                            quoteLoading = quoteLoading,
                            quoteError = quoteError,
                            onRefreshQuote = { addr, tip -> vm.fetchOrderQuote(addr, tip) },
                            onPlaceOrderWithTip = { addr, payment, tip -> handlePlaceOrderWithCategory(addr, payment, tip, null) },
                            onEditAddressWithMap = openCheckoutLocationSheet,
                            onIncrementItem = { vm.incrementCartItem(it) },
                            onDecrementItem = { vm.decrementCartItem(it) },
                            onPlaceOrderWithOnlineCategory = handlePlaceOrderWithCategory,
                            suggestions = storeSuggestions,
                            onAddSuggestion = if (chkStore != null) {
                                { sug ->
                                    if (sug.variants.size > 1 || sug.addOns.isNotEmpty()) suggestionDetailPair = chkStore to sug
                                    else vm.addToCart(chkStore, sug, emptyList(), 1)
                                }
                            } else null
                        )
                    }

                    composable(
                        route = Routes.ORDER_SUCCESS,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { backStack ->
                        val orderId = backStack.arguments?.getString("orderId").orEmpty()
                        val createdOrder = (ordersState as? UiState.Success)?.data?.firstOrNull { it.id == orderId }
                        var fetchedOnce by remember(orderId) { mutableStateOf(false) }
                        LaunchedEffect(orderId) {
                            if (orderId.isNotBlank()) {
                                vm.refreshOrderDetail(orderId)
                                fetchedOnce = true
                            }
                        }
                        val isGrocery = createdOrder?.vertical.equals(Vertical.GROCERY.name, ignoreCase = true)
                        OrderSuccessScreen(
                            title = "Order Confirmed!",
                            subtitle = if (isGrocery) {
                                "Your grocery order is confirmed and being packed."
                            } else {
                                "Your order has been sent to the store."
                            },
                            primaryLabel = "Track Order Live",
                            secondaryLabel = "Back to Home",
                            order = createdOrder,
                            isLoadingOrder = !fetchedOnce || createdOrder == null || createdOrder.deliveryOtp.isBlank(),
                            onPrimary = {
                                navController.navigate("order_track/$orderId") {
                                    popUpTo(Routes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            onSecondary = {
                                navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = false } }
                            }
                        )
                    }

                    composable(
                        route = Routes.BOOKING_SUCCESS,
                        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
                    ) { backStack ->
                        val bookingId = backStack.arguments?.getString("bookingId").orEmpty()
                        val createdBooking = (bookingsState as? UiState.Success)?.data?.firstOrNull { it.id == bookingId }
                        val meta = buildList {
                            add("Booking ID" to (createdBooking?.id?.take(10)?.uppercase() ?: bookingId.take(10).uppercase()))
                            if (!createdBooking?.providerName.isNullOrBlank()) {
                                add("Professional" to createdBooking.providerName)
                            }
                            if (!createdBooking?.dateLabel.isNullOrBlank() || !createdBooking?.slot.isNullOrBlank()) {
                                add("Slot" to listOfNotNull(createdBooking.dateLabel.ifBlank { null }, createdBooking.slot.ifBlank { null }).joinToString(" • "))
                            }
                            if (createdBooking != null && createdBooking.paymentMethod.isNotBlank()) {
                                val method = com.example.core.safeEnum(createdBooking.paymentMethod, PaymentMethod.CASH_ON_DELIVERY)
                                add("Payment" to "${method.label} (${createdBooking.paymentStatus.ifBlank { "Pending" }})")
                            }
                        }
                        OrderSuccessScreen(
                            title = "Service Booked!",
                            subtitle = "Your time slot is locked and confirmed with the service professional.",
                            primaryLabel = "Track Booking",
                            metaLines = meta,
                            onPrimary = {
                                navController.navigate("booking_track/$bookingId") {
                                    popUpTo(Routes.HOME) { inclusive = false }
                                }
                            },
                            onSecondary = {
                                navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = false } }
                            }
                        )
                    }

                    composable(
                        route = Routes.ORDER_TRACK,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { backStack ->
                        val orderId = backStack.arguments?.getString("orderId").orEmpty()
                        val rawOrder = (ordersState as? UiState.Success)?.data?.find { it.id == orderId }
                        val order = remember(rawOrder, storesList, addressesList) {
                            rawOrder?.let { base ->
                                val coords = resolveOrderMapCoordinates(base, storesList, addressesList)
                                base.copy(
                                    pickupLat = coords.pickupLat,
                                    pickupLng = coords.pickupLng,
                                    dropLat = coords.dropLat,
                                    dropLng = coords.dropLng,
                                    riderLat = coords.riderLat,
                                    riderLng = coords.riderLng
                                )
                            }
                        }
                        val nowMs by vm.nowMs.collectAsStateWithLifecycle()
                        DisposableEffect(orderId) {
                            if (orderId.isNotBlank()) vm.connectOrderTracking(orderId)
                            onDispose {
                                vm.disconnectOrderTracking()
                                vm.clearOrderInvoice()
                                vm.clearOrderContacts()
                            }
                        }
                        OrderTrackingScreen(
                            order = order,
                            demoMode = config.demoMode,
                            nowMs = nowMs,
                            onBack = { navController.popBackStack() },
                            onShareOrder = { ord ->
                                vm.createOrderShareLink(ord.id) { link ->
                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(android.content.Intent.EXTRA_SUBJECT, "Track my Quiki order")
                                        putExtra(android.content.Intent.EXTRA_TEXT, "Track my Quiki order live: ${link.shareUrl}")
                                    }
                                    runCatching {
                                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Share live tracking"))
                                    }
                                }
                            },
                            onOpenSupport = { navController.navigate(Routes.HELP) { launchSingleTop = true } },
                            onRateOrder = {
                                navController.navigate("review/ORDER/${it.id}/${it.storeId}/${Uri.encode(it.storeName)}")
                            },
                            onRateProduct = { ord, line ->
                                navController.navigate("review/ITEM/${ord.id}/${line.itemId}/${Uri.encode(line.name)}")
                            },
                            onReorder = {
                                vm.reorderFromOrder(it) { navController.navigate(Routes.CART) }
                            },
                            invoice = selectedOrderInvoice,
                            contacts = selectedOrderContacts,
                            onLoadInvoice = { vm.loadOrderInvoice(it) },
                            onClearInvoice = { vm.clearOrderInvoice() },
                            onLoadContacts = { vm.loadOrderContacts(it) },
                            onClearContacts = { vm.clearOrderContacts() },
                            onRespondSubstitution = { oid, itemId, accept ->
                                vm.respondOrderSubstitution(oid, itemId, accept)
                            },
                            onRequestRefund = { oid, amt, reason ->
                                vm.submitRefundRequest("order", oid, amt, reason)
                            }
                        )
                    }

                    composable(
                        route = Routes.BOOKING_TRACK,
                        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
                    ) { backStack ->
                        val bookingId = backStack.arguments?.getString("bookingId").orEmpty()
                        val booking = (bookingsState as? UiState.Success)?.data?.find { it.id == bookingId }
                        val nowMs by vm.nowMs.collectAsStateWithLifecycle()
                        DisposableEffect(bookingId) {
                            if (bookingId.isNotBlank()) vm.connectBookingTracking(bookingId)
                            onDispose { vm.disconnectBookingTracking() }
                        }
                        BookingTrackingScreen(
                            booking = booking,
                            demoMode = config.demoMode,
                            nowMs = nowMs,
                            onBack = { navController.popBackStack() },
                            onCancelBooking = { vm.cancelBooking(it) },
                            onRateBooking = {
                                navController.navigate("review/BOOKING/${it.id}/${it.providerId}/${Uri.encode(it.providerName)}")
                            },
                            warrantyClaims = bookingWarrantyClaims[bookingId].orEmpty(),
                            liveSlots = if (vm.isApiMode) vm.liveSlotLabels.collectAsStateWithLifecycle().value else null,
                            loadingSlots = loadingSlots,
                            onRescheduleDateChanged = if (vm.isApiMode && booking != null) {
                                { date -> vm.loadLiveSlots(booking.providerId, booking.packageId, date) }
                            } else null,
                            onReschedule = { bid, dateKey, slotLabel, onSuccess ->
                                vm.rescheduleBooking(bid, dateKey, slotLabel, onSuccess)
                            },
                            onRespondExtra = { bid, extraId, approve ->
                                vm.respondBookingExtra(bid, extraId, approve)
                            },
                            onLoadWarrantyClaims = { bid -> vm.loadWarrantyClaims(bid) },
                            onSubmitWarrantyClaim = { bid, reason, desc, onSuccess ->
                                vm.submitWarrantyClaim(bid, reason, desc, onSuccess)
                            },
                            invoice = selectedBookingInvoice,
                            onLoadInvoice = { bid -> vm.loadBookingInvoice(bid) },
                            onClearInvoice = { vm.clearBookingInvoice() }
                        )
                    }

                    composable(
                        route = Routes.REVIEW,
                        arguments = listOf(
                            navArgument("targetType") { type = NavType.StringType },
                            navArgument("sourceId") { type = NavType.StringType },
                            navArgument("targetId") { type = NavType.StringType },
                            navArgument("targetName") { type = NavType.StringType }
                        )
                    ) { backStack ->
                        val targetType = backStack.arguments?.getString("targetType").orEmpty()
                        val sourceId = backStack.arguments?.getString("sourceId").orEmpty()
                        val targetId = backStack.arguments?.getString("targetId").orEmpty()
                        val targetName = Uri.decode(backStack.arguments?.getString("targetName").orEmpty())
                        ReviewScreen(
                            targetName = targetName,
                            targetTypeLabel = when (targetType.uppercase()) {
                                "BOOKING" -> "Service Review"
                                "ITEM", "PRODUCT" -> "Product Review"
                                else -> "Order Review"
                            },
                            onBack = { navController.popBackStack() },
                            onSubmit = { rating, comment ->
                                vm.submitReview(targetId, targetName, targetType, sourceId, rating, comment) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable(Routes.SERVICES) {
                        ServicesTypesScreen(
                            servicePackages = servicePackages,
                            onBack = { navController.popBackStack() },
                            onSelectType = { navController.navigate("service_packages/${it.name}") }
                        )
                    }

                    composable(
                        route = Routes.PROVIDERS,
                        arguments = listOf(
                            navArgument("serviceType") { type = NavType.StringType },
                            navArgument("categoryId") { type = NavType.StringType; nullable = true; defaultValue = null },
                            navArgument("categoryTitle") { type = NavType.StringType; nullable = true; defaultValue = null }
                        )
                    ) { backStack ->
                        val typeRaw = backStack.arguments?.getString("serviceType")
                        val serviceType = safeEnum(typeRaw, ServiceType.ELECTRICIAN)
                        ProvidersListScreen(
                            serviceType = serviceType,
                            providersState = providersState,
                            servicePackages = servicePackages,
                            onBack = { navController.popBackStack() },
                            onOpenPackages = { navController.navigate("service_packages/${serviceType.name}") },
                            onSelectProvider = { navController.navigate("provider/${it.id}") },
                            onRetry = { vm.refreshCatalog(force = true) }
                        )
                    }

                    composable(
                        route = Routes.PROVIDER_DETAIL,
                        arguments = listOf(
                            navArgument("providerId") { type = NavType.StringType },
                            navArgument("pkgId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStack ->
                        val providerId = backStack.arguments?.getString("providerId").orEmpty()
                        val pkgId = backStack.arguments?.getString("pkgId")
                        val provider = (providersState as? UiState.Success)?.data?.find { it.id == providerId }
                        LaunchedEffect(providerId) {
                            if (providerId.isNotBlank()) vm.loadReviewsForTarget(providerId, "provider")
                        }
                        if (provider != null) {
                            ProviderDetailAndBookingScreen(
                                provider = provider,
                                config = config,
                                addressText = profile?.defaultAddressText.orEmpty(),
                                lockedSlots = lockedSlots,
                                loadingSlots = loadingSlots,
                                liveSlots = if (vm.isApiMode) vm.liveSlotLabels.collectAsStateWithLifecycle().value else null,
                                reviewsState = targetReviews,
                                isCreatingBooking = isCreatingBooking,
                                initialPackageId = pkgId,
                                servicePackages = servicePackages,
                                onBack = { navController.popBackStack() },
                                onAddAddress = { navController.navigate(Routes.ADDRESSES) },
                                onDateChanged = { dateKey, packageId ->
                                    if (vm.isApiMode) vm.loadLiveSlots(provider.id, packageId, dateKey)
                                    else vm.loadLockedSlots(provider.id, dateKey, packageId)
                                },
                                onBookSlot = { dateKey, dateLabel, slot, notes, payment, overridePrice, packageId ->
                                    val serviceAddr = profile?.defaultAddressText.orEmpty()
                                    if (payment == PaymentMethod.RAZORPAY) {
                                        val activity = context.findActivity()
                                        if (activity == null) {
                                            vm.emitMessage("Unable to open online payment from this screen.")
                                        } else {
                                            vm.prepareBookingRazorpay(provider, dateKey, slot, serviceAddr, notes, packageId) { pending ->
                                                pendingRazorpay = PendingRazorpayAction.BookingAction(pending)
                                                val amountRupees = (pending.paymentCreate.amountPaise / 100L).toInt().coerceAtLeast(1)
                                                RazorpayCoordinator.startCheckout(
                                                    activity = activity,
                                                    amountRupees = amountRupees,
                                                    customerName = profile?.name.orEmpty(),
                                                    customerEmail = profile?.email.orEmpty(),
                                                    customerPhone = profile?.phone.orEmpty().ifBlank { verifiedPhone },
                                                    description = "${provider.serviceTypeLabel} • ${provider.name}",
                                                    keyIdOverride = pending.paymentCreate.razorpayKeyId,
                                                    razorpayOrderId = pending.paymentCreate.razorpayOrderId,
                                                    amountPaiseOverride = pending.paymentCreate.amountPaise
                                                )
                                            }
                                        }
                                    } else {
                                        vm.createBooking(provider, dateKey, dateLabel, slot, serviceAddr, notes, payment, overridePrice, packageId = packageId) { bookingId ->
                                            navController.navigate("booking_success/$bookingId") {
                                                popUpTo(Routes.HOME) { inclusive = false }
                                            }
                                        }
                                    }
                                }
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White)
                            ) {
                                TopBar(
                                    title = "Service Provider",
                                    onBack = { navController.popBackStack() },
                                    showBottomDivider = true
                                )
                                when (providersState) {
                                    is UiState.Loading -> ListLoadingSkeleton(3)
                                    is UiState.Error -> ErrorStateView(
                                        message = (providersState as UiState.Error).message,
                                        onRetry = { vm.refreshCatalog(force = true) }
                                    )
                                    is UiState.Success -> EmptyStateView(
                                        icon = Icons.Filled.Handyman,
                                        title = "Provider not found",
                                        subtitle = "This service professional may be temporarily unavailable.",
                                        actionLabel = "Go Back",
                                        onAction = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    composable(Routes.FAVOURITES) {
                        FavouritesScreen(
                            storesState = storesState,
                            allItemsState = allItemsState,
                            cart = cart,
                            config = config,
                            userProfile = profile,
                            onBack = { navController.popBackStack() },
                            onOpenStore = { store ->
                                vm.setVertical(safeEnum(store.vertical, Vertical.FOOD))
                                navController.navigate("store/${store.id}")
                            },
                            onOpenCart = { navController.navigate(Routes.CART) },
                            onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                            onAddItemWithVariant = { store, item, addOns, qty, variant -> vm.addToCart(store, item, addOns, qty, variant) },
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) }
                        )
                    }

                    composable(Routes.ADDRESSES) {
                        AddressesScreen(
                            addressesState = addressesState,
                            onBack = { navController.popBackStack() },
                            onSaveAddress = { id, label, full, landmark, city, state, pin, def, lat, lng, recipientName, recipientPhone, onError, onSuccess ->
                                vm.saveAddress(
                                    addressId = id,
                                    label = label,
                                    fullAddress = full,
                                    landmark = landmark,
                                    city = city,
                                    pincode = pin,
                                    makeDefault = def,
                                    lat = lat,
                                    lng = lng,
                                    state = state,
                                    recipientName = recipientName,
                                    recipientPhone = recipientPhone,
                                    onError = onError,
                                    onSuccess = onSuccess
                                )
                            },
                            onSetDefault = { vm.setDefaultAddress(it) },
                            onDeleteAddress = { vm.deleteAddress(it) },
                            onRetry = { vm.refreshCatalog(force = true) },
                            isSaving = isSavingAddress
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            notificationsState = notificationsState,
                            onBack = { navController.popBackStack() },
                            onMarkRead = { vm.markNotificationRead(it) },
                            onRetry = { vm.refreshCatalog(force = true) },
                            onMarkAllRead = { vm.markAllNotificationsRead() },
                            onDeleteNotification = { vm.deleteNotification(it) }
                        )
                    }

                    composable(Routes.REWARDS) {
                        LaunchedEffect(Unit) {
                            vm.refreshWalletAndAccount()
                        }
                        RewardsAndReferralScreen(
                            profile = profile,
                            transactionsState = coinTransactionsState,
                            onBack = { navController.popBackStack() },
                            onClaimDailyCheckIn = { vm.claimDailyCheckIn() },
                            onApplyReferralCode = { code, onDone -> vm.applyReferralCode(code, onDone) },
                            onShowMessage = { vm.emitMessage(it) },
                            onRetry = { vm.refreshCatalog(force = true) },
                            config = config,
                            referralsSummary = referralsSummaryState
                        )
                    }

                    composable(Routes.WALLET) {
                        LaunchedEffect(Unit) {
                            vm.refreshWalletAndAccount()
                            vm.reconcilePendingPayment()
                        }
                        WalletScreen(
                            profile = profile,
                            transactionsState = walletTransactionsState,
                            isApiMode = vm.isApiMode,
                            onBack = { navController.popBackStack() },
                            onTopUpWallet = { amount, method, useRzp, onDone ->
                                if (useRzp) {
                                    val activity = context.findActivity()
                                    if (activity == null) {
                                        vm.emitMessage("Unable to launch payment screen.")
                                    } else {
                                        vm.prepareWalletTopupRazorpay(amount) { pending ->
                                            pendingRazorpay = PendingRazorpayAction.WalletTopUpAction(pending, amount)
                                            val amountRupees = (pending.paymentCreate.amountPaise / 100L).toInt().coerceAtLeast(1)
                                            onDone()
                                            RazorpayCoordinator.startCheckout(
                                                activity = activity,
                                                amountRupees = amountRupees,
                                                description = "Quiki Wallet Top-Up (₹$amount)",
                                                customerName = profile?.name ?: "Quiki Customer",
                                                customerEmail = profile?.email.orEmpty(),
                                                customerPhone = profile?.phone.orEmpty(),
                                                keyIdOverride = pending.paymentCreate.razorpayKeyId,
                                                razorpayOrderId = pending.paymentCreate.razorpayOrderId,
                                                amountPaiseOverride = pending.paymentCreate.amountPaise
                                            )
                                        }
                                    }
                                } else {
                                    vm.topUpWallet(
                                        amount = amount,
                                        paymentMethod = method
                                    ) { onDone() }
                                }
                            },
                            onRetry = { vm.refreshCatalog(force = true) }
                        )
                    }

                    composable(
                        route = Routes.HELP,
                        arguments = listOf(navArgument("liveChat") { type = NavType.BoolType; defaultValue = false })
                    ) { backStack ->
                        val autoLiveChat = backStack.arguments?.getBoolean("liveChat") == true
                        HelpAndSupportScreen(
                            config = config,
                            tickets = ticketsState,
                            refunds = refundsState,
                            selectedTicket = selectedTicketDetail,
                            onBack = {
                                vm.clearSelectedTicket()
                                navController.popBackStack()
                            },
                            onRefresh = { vm.refreshSupportAndPrivacy() },
                            onCreateTicket = { cat, subject, desc, oid, bid, onCreated ->
                                vm.createSupportTicket(cat, subject, desc, oid, bid) { ticket -> 
                                    onCreated(ticket.id) 
                                }
                            },
                            onOpenTicket = { tid ->
                                vm.loadTicketDetail(tid)
                                navController.navigate("support_chat/$tid") { launchSingleTop = true }
                            },
                            onCloseTicketSheet = { vm.clearSelectedTicket() },
                            onSendTicketMessage = { tid, msg, onSent -> vm.sendTicketMessage(tid, msg, onSent = onSent) },
                            onUpdateTicketStatus = { tid, st -> vm.updateTicketStatus(tid, st) },
                            onRefreshRefund = { refundId -> vm.refreshRefundDetail(refundId) },
                            orders = (ordersState as? UiState.Success)?.data.orEmpty(),
                            bookings = (bookingsState as? UiState.Success)?.data.orEmpty(),
                            autoOpenLiveChat = autoLiveChat
                        )
                    }

                    composable(
                        route = Routes.LIVE_CHAT,
                        arguments = listOf(navArgument("ticketId") { type = NavType.StringType })
                    ) { backStack ->
                        val tid = backStack.arguments?.getString("ticketId").orEmpty()
                        LaunchedEffect(tid) {
                            if (tid.isNotBlank()) vm.loadTicketDetail(tid)
                        }
                        val isAiTyping by vm.isAiTyping.collectAsStateWithLifecycle()
                        LiveSupportChatScreen(
                            ticket = selectedTicketDetail,
                            recentOrders = (ordersState as? UiState.Success)?.data?.take(2).orEmpty(),
                            isAiTyping = isAiTyping,
                            onBack = {
                                vm.clearSelectedTicket()
                                navController.popBackStack()
                            },
                            onRefreshTicket = { vm.loadTicketDetail(it) },
                            onSendMessage = { id, msg, lang, onSent -> vm.sendTicketMessage(id, msg, lang, onSent) },
                            onEscalateToExecutive = { id, reason -> vm.escalateTicket(id, reason) },
                            onToggleStatus = { id, st -> vm.updateTicketStatus(id, st) }
                        )
                    }

                    composable(Routes.PRIVACY) {
                        PrivacyAndConsentScreen(
                            profile = profile,
                            consents = consentsState,
                            privacyRequests = privacyRequestsState,
                            onBack = { navController.popBackStack() },
                            onRefresh = { vm.refreshSupportAndPrivacy() },
                            onUpdateNotificationPrefs = { vm.updateNotificationPrefs(it) },
                            onSetConsent = { purpose, granted -> vm.setConsent(purpose, granted) },
                            onSubmitPrivacyRequest = { type, details, onSuccess ->
                                vm.submitPrivacyRequest(type, details, onSuccess)
                            }
                        )
                    }
                }
                AnimatedVisibility(
                    visible = isRefreshing,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .then(if (isFullBleedTop) Modifier.statusBarsPadding() else Modifier)
                        .padding(top = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF1C1F24).copy(alpha = 0.92f),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Syncing...",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Single-store cart replacement confirmation dialog
        pendingAdd?.let { pending ->
            AlertDialog(
                onDismissRequest = { vm.dismissReplaceCartStore() },
                title = { Text("Replace cart items?") },
                text = {
                    Text("Your cart already has items from ${cart.storeName}. Do you want to discard them and add items from ${pending.store.name}?")
                },
                confirmButton = {
                    TextButton(onClick = { vm.confirmReplaceCartStore() }) {
                        Text("Replace Cart", color = accent.primary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.dismissReplaceCartStore() }) {
                        Text("Keep Current")
                    }
                }
            )
        }

        // Backend maintenance mode gate
        if (config.maintenanceMode) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Scheduled Maintenance") },
                text = {
                    Text(config.maintenanceMessage?.takeIf { it.isNotBlank() } ?: "Quiki is currently undergoing scheduled maintenance. Please check back in a few minutes.")
                },
                confirmButton = {
                    TextButton(onClick = { vm.refreshCatalog(force = true) }) {
                        Text("Retry", color = accent.primary, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Live backend-backed in-app update dialog
        if (showUpdateDialog) {
            UpdatePromptDialog(
                config = config,
                isForced = isForcedUpdate,
                updateState = updateState,
                onDismiss = {
                    updateDownloadJob?.cancel()
                    updateDownloadJob = null
                    updateStateFlow.value = InAppUpdateState.Idle
                    dismissedVersionCode = config.latestVersionCode
                    showUpdateManually = false
                },
                onUpdateNow = startInAppUpdate,
                onCancelDownload = {
                    updateDownloadJob?.cancel()
                    updateDownloadJob = null
                    updateStateFlow.value = InAppUpdateState.Idle
                },
                onInstallNow = { apkFile ->
                    verifyAndInstallApk(apkFile)
                },
                onRequestInstallPermission = {
                    runCatching {
                        installPermissionLauncher.launch(InAppApkUpdater.buildInstallPermissionIntent(context))
                    }.onFailure {
                        vm.emitMessage("Unable to open Android install permission settings.")
                    }
                },
                onOpenBrowserFallback = {
                    val opened = openExternalUpdateUrl(context, config.updateUrl)
                    if (!opened) {
                        vm.emitMessage("Update link unavailable. Set a valid HTTPS APK URL in config/app.")
                    }
                },
                onUninstallOldApp = {
                    runCatching {
                        context.startActivity(InAppApkUpdater.buildUninstallIntent(context))
                    }.onFailure {
                        vm.emitMessage("Could not open uninstall prompt.")
                    }
                }
            )
        }
        suggestionDetailPair?.let { (store, item) ->
            ItemDetailAndAddOnSheet(
                item = item,
                isFav = item.favoriteKey in (profile?.favoriteItemKeys.orEmpty()),
                onToggleFav = { vm.toggleFavoriteItem(item.favoriteKey) },
                onDismiss = { suggestionDetailPair = null },
                onAddToCart = { addOns, qty ->
                    vm.addToCart(store, item, addOns, qty)
                    suggestionDetailPair = null
                },
                onAddVariantToCart = { variant, addOns, qty ->
                    vm.addToCart(store, item, addOns, qty, variant)
                    suggestionDetailPair = null
                },
                storeOpen = store.open
            )
        }

        locationSheetConfig?.let { cfg ->
            val target = cfg.targetAddress
            LocationPickerSheet(
                initialAddressText = target?.formattedLine ?: profile?.defaultAddressText,
                title = cfg.title,
                initialAddress = target,
                initialRecipientName = target?.recipientName?.ifBlank { profile?.name.orEmpty() }
                    ?: profile?.name.orEmpty(),
                initialRecipientPhone = target?.recipientPhone?.ifBlank { profile?.phone.orEmpty().ifBlank { verifiedPhone } }
                    ?: profile?.phone.orEmpty().ifBlank { verifiedPhone },
                requireReceiverDetails = cfg.requireReceiverDetails,
                autoDetectGpsOnOpen = cfg.autoDetectGpsOnOpen,
                isSaving = isSavingAddress,
                externalError = locationSheetError,
                confirmButtonLabel = cfg.confirmLabel,
                onDismiss = {
                    if (!isSavingAddress) {
                        locationSheetConfig = null
                        locationSheetError = null
                    }
                },
                onOpenSavedAddresses = {
                    if (!isSavingAddress) {
                        locationSheetConfig = null
                        locationSheetError = null
                        navController.navigate(Routes.ADDRESSES)
                    }
                },
                onConfirmLocation = { picked ->
                    locationSheetError = null
                    vm.saveAddress(
                        addressId = target?.id,
                        label = picked.label,
                        fullAddress = picked.streetLine,
                        landmark = picked.landmark,
                        city = picked.city,
                        pincode = picked.pincode,
                        makeDefault = true,
                        lat = picked.latitude,
                        lng = picked.longitude,
                        state = picked.state,
                        recipientName = picked.recipientName,
                        recipientPhone = picked.recipientPhone,
                        onError = { err -> locationSheetError = err },
                        onSuccess = {
                            val goCheckout = cfg.navigateToCheckoutOnSuccess
                            locationSheetConfig = null
                            locationSheetError = null
                            if (goCheckout) {
                                navController.navigate(Routes.CHECKOUT)
                            }
                        }
                    )
                }
            )
        }
    }
}
