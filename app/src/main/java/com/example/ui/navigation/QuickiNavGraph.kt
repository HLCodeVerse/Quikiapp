package com.example.ui.navigation

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.credentials.CredentialManager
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
import com.example.core.QuickiNotificationHelper
import com.example.core.QuickiPrefsDataStore
import com.example.core.RazorpayCoordinator
import com.example.core.safeEnum
import com.example.data.model.PaymentMethod
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.UiState
import com.example.data.model.Vertical
import com.example.data.repository.LocalQuickiStore
import com.example.data.repository.QuickiRepository
import com.example.data.repository.launchInteractiveGoogleSignIn
import com.example.data.repository.performSafeSignOut
import com.example.ui.components.StickyCartBar
import com.example.ui.components.UpdatePromptDialog
import com.example.ui.components.openExternalUpdateUrl
import com.example.ui.screens.AddressesScreen
import com.example.ui.screens.BookingTrackingScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogModeScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.DealsAndOffersScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.GoogleSignInScreen
import com.example.ui.screens.GroceryStoreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InfoPageScreen
import com.example.ui.screens.NotificationsScreen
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
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val ORDERS = "orders"
    const val PROFILE = "profile"
    const val STORE = "store/{storeId}"
    const val SUBCATEGORY = "subcategory/{vertical}/{subcategory}"
    const val DEALS = "deals"
    const val CATALOG = "catalog/{vertical}/{mode}"
    const val SERVICE_PACKAGES = "service_packages/{serviceType}"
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
    const val HELP = "help"
    const val PRIVACY = "privacy"
}

private sealed interface PendingRazorpayAction {
    data class OrderAction(val addressText: String) : PendingRazorpayAction
    data class BookingAction(
        val provider: ServiceProvider,
        val dateKey: String,
        val dateLabel: String,
        val slot: String,
        val addressText: String,
        val notes: String,
        val overrideServicePrice: Long?
    ) : PendingRazorpayAction
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTab(Routes.SEARCH, "Search", Icons.Filled.Search, Icons.Outlined.Search),
    BottomTab(Routes.ORDERS, "Orders", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    BottomTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun QuickiAppRoot(
    pendingDeepLinkRoute: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { QuickiPrefsDataStore(context) }
    val onboardingDone by prefs.onboardingDone.collectAsStateWithLifecycle(initialValue = false)
    val mobileSessionActive by prefs.mobileSessionActive.collectAsStateWithLifecycle(initialValue = false)
    val savedMobilePhone by prefs.verifiedPhone.collectAsStateWithLifecycle(initialValue = "")
    val savedMobileName by prefs.pendingSignUpName.collectAsStateWithLifecycle(initialValue = "")

    val firebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember {
        mutableStateOf(if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null)
    }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val authInstance = runCatching { Firebase.auth }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            authInstance?.addAuthStateListener(listener)
            onDispose { authInstance?.removeAuthStateListener(listener) }
        }
    }

    val isMobileMode = currentUser == null && mobileSessionActive && savedMobilePhone.length == 10

    when {
        showSplash -> QuickiTheme(Vertical.FOOD) {
            SplashScreen(onFinished = { showSplash = false })
        }
        currentUser == null && !isMobileMode && !onboardingDone -> QuickiTheme(Vertical.FOOD) {
            OnboardingScreen(
                onFinishOnboarding = {
                    scope.launch { prefs.setOnboardingDone(true) }
                }
            )
        }
        currentUser == null && !isMobileMode -> QuickiTheme(Vertical.FOOD) {
            GoogleSignInScreen(
                onAuthSuccess = {
                    currentUser = if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
                },
                onMobileVerified = { phone, name ->
                    prefs.startMobileSession(phone, name)
                }
            )
        }
        isMobileMode -> {
            val mobileUid = "mobile_$savedMobilePhone"
            key(mobileUid) {
                val vm: QuickiViewModel = viewModel(
                    key = mobileUid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val localStore = LocalQuickiStore(
                                uid = mobileUid,
                                initialPhone = savedMobilePhone,
                                initialName = savedMobileName,
                                storageDir = app.filesDir
                            )
                            QuickiViewModel(
                                repository = QuickiRepository(localStore = localStore),
                                prefs = QuickiPrefsDataStore(app),
                                currentUserId = mobileUid,
                                userEmail = "Mobile Demo (+91 $savedMobilePhone)",
                                userDisplayName = savedMobileName.ifBlank { "Quicki Customer" },
                                userPhotoUrl = null,
                                isCloudAccount = false,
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
                        scope.launch { prefs.clearVerifiedMobile() }
                        currentUser = null
                    },
                    onLinkedGoogleAccount = {
                        currentUser = if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
                    }
                )
            }
        }
        else -> {
            val user = currentUser!!
            key(user.uid) {
                val vm: QuickiViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            val appPrefs = QuickiPrefsDataStore(app)
                            val pendingLocal = if (savedMobilePhone.length == 10) {
                                LocalQuickiStore(
                                    uid = "mobile_$savedMobilePhone",
                                    initialPhone = savedMobilePhone,
                                    initialName = savedMobileName,
                                    storageDir = app.filesDir
                                )
                            } else null
                            QuickiViewModel(
                                repository = QuickiRepository(firestoreDb = db),
                                prefs = appPrefs,
                                currentUserId = user.uid,
                                userEmail = user.email.orEmpty(),
                                userDisplayName = user.displayName.orEmpty(),
                                userPhotoUrl = user.photoUrl?.toString(),
                                isCloudAccount = true,
                                pendingLocalStore = pendingLocal,
                                onLocalMigrated = { appPrefs.clearVerifiedMobile() },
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
                    onSignedOut = { currentUser = null },
                    onLinkedGoogleAccount = {}
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedQuickiApp(
    vm: QuickiViewModel,
    pendingDeepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit,
    onSignedOut: () -> Unit,
    onLinkedGoogleAccount: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val activeVertical by vm.activeVertical.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val pendingAdd by vm.pendingCartAdd.collectAsStateWithLifecycle()
    val config by vm.config.collectAsStateWithLifecycle()
    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val addressesState by vm.addresses.collectAsStateWithLifecycle()
    val storesState by vm.storesState.collectAsStateWithLifecycle()
    val allItemsState by vm.allItemsState.collectAsStateWithLifecycle()
    val providersState by vm.providersState.collectAsStateWithLifecycle()
    val bannersState by vm.bannersState.collectAsStateWithLifecycle()
    val couponsState by vm.couponsState.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val bookingsState by vm.bookingsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val coinTransactionsState by vm.coinTransactionsState.collectAsStateWithLifecycle()
    val recentSearches by vm.recentSearches.collectAsStateWithLifecycle()
    val selectedStoreItems by vm.selectedStoreItems.collectAsStateWithLifecycle()
    val targetReviews by vm.targetReviews.collectAsStateWithLifecycle()
    val lockedSlots by vm.lockedSlots.collectAsStateWithLifecycle()
    val loadingSlots by vm.loadingSlots.collectAsStateWithLifecycle()
    val isPlacingOrder by vm.isPlacingOrder.collectAsStateWithLifecycle()
    val isCreatingBooking by vm.isCreatingBooking.collectAsStateWithLifecycle()
    val isSeeding by vm.isSeeding.collectAsStateWithLifecycle()
    val nowMs by vm.nowMs.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val verifiedPhone by vm.verifiedPhone.collectAsStateWithLifecycle()
    val unreadNotifs = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRazorpay by remember { mutableStateOf<PendingRazorpayAction?>(null) }

    val currentVersionCode = BuildConfig.VERSION_CODE.toLong()
    val hasUpdate = config.latestVersionCode > currentVersionCode
    val isForcedUpdate = config.forceUpdate || currentVersionCode < config.minVersionCode
    var dismissedVersionCode by remember { mutableStateOf(0L) }
    var showUpdateManually by remember { mutableStateOf(false) }
    val showUpdateDialog = (hasUpdate && (isForcedUpdate || config.latestVersionCode > dismissedVersionCode)) ||
        (showUpdateManually && hasUpdate)

    LaunchedEffect(vm) {
        vm.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var askedNotificationOnce by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            QuickiNotificationHelper.subscribeToUpdatesTopic()
        }
    }
    LaunchedEffect(profile != null) {
        if (
            !askedNotificationOnce &&
            profile != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !QuickiNotificationHelper.hasNotificationPermission(context)
        ) {
            askedNotificationOnce = true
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
            val pending = pendingRazorpay ?: return@collect
            pendingRazorpay = null
            if (res.success) {
                when (pending) {
                    is PendingRazorpayAction.OrderAction -> {
                        vm.placeOrder(
                            addressText = pending.addressText,
                            paymentMethod = PaymentMethod.RAZORPAY,
                            paymentStatus = "PAID",
                            paymentId = res.paymentId
                        ) { orderId ->
                            navController.navigate("order_success/$orderId") {
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        }
                    }
                    is PendingRazorpayAction.BookingAction -> {
                        vm.createBooking(
                            provider = pending.provider,
                            dateKey = pending.dateKey,
                            dateLabel = pending.dateLabel,
                            slot = pending.slot,
                            addressText = pending.addressText,
                            notes = pending.notes,
                            paymentMethod = PaymentMethod.RAZORPAY,
                            overrideServicePrice = pending.overrideServicePrice,
                            paymentStatus = "PAID",
                            paymentId = res.paymentId
                        ) { bookingId ->
                            navController.navigate("booking_success/$bookingId") {
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        }
                    }
                }
            } else {
                vm.emitMessage(res.errorMessage ?: "Payment cancelled.")
            }
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val storesList = (storesState as? UiState.Success)?.data.orEmpty()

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

    QuickiTheme(vertical = themeVertical) {
        val showBottomBar = currentRoute in bottomTabs.map { it.route }
        val accent = LocalQuickiAccent.current

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = Color.White,
                        contentColor = accent.primary
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accent.primary,
                                    selectedTextColor = accent.primary,
                                    indicatorColor = accent.tint,
                                    unselectedIconColor = accent.textMuted,
                                    unselectedTextColor = accent.textMuted
                                )
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME
                ) {
                    composable(Routes.HOME) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HomeScreen(
                                activeVertical = activeVertical,
                                userProfile = profile,
                                unreadNotifications = unreadNotifs,
                                bannersState = bannersState,
                                couponsState = couponsState,
                                storesState = storesState,
                                allItemsState = allItemsState,
                                providersState = providersState,
                                cart = cart,
                                isSeeding = isSeeding,
                                demoMode = config.demoMode,
                                onSelectVertical = { vm.setVertical(it) },
                                onOpenAddresses = { navController.navigate(Routes.ADDRESSES) },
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
                                onOpenSubcategory = { vert, sub ->
                                    vm.setVertical(vert)
                                    navController.navigate("subcategory/${vert.name}/${Uri.encode(sub)}")
                                },
                                onOpenCatalogMode = { vert, mode ->
                                    vm.setVertical(vert)
                                    navController.navigate("catalog/${vert.name}/$mode")
                                },
                                onOpenAllServices = {
                                    vm.setVertical(Vertical.SERVICES)
                                    navController.navigate(Routes.SERVICES)
                                },
                                onOpenStore = { store ->
                                    vm.setVertical(safeEnum(store.vertical, Vertical.FOOD))
                                    navController.navigate("store/${store.id}")
                                },
                                onOpenServiceType = { type ->
                                    vm.setVertical(Vertical.SERVICES)
                                    navController.navigate("service_packages/${type.name}")
                                },
                                onOpenProvider = { provider ->
                                    vm.setVertical(Vertical.SERVICES)
                                    navController.navigate("provider/${provider.id}")
                                },
                                onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                                onDecrementItem = { vm.decrementItemById(it) },
                                onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                                onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                                onSeedDemo = { vm.seedDemoData() },
                                onRetry = { vm.emitMessage("Refreshing live catalog...") }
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
                            SearchScreen(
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
                                onDecrementItem = { vm.decrementItemById(it) },
                                onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                                onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                                onRetry = { vm.emitMessage("Retrying search...") }
                            )
                            StickyCartBar(
                                cart = cart,
                                config = config,
                                onOpenCart = { navController.navigate(Routes.CART) },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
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
                            onRetry = { vm.emitMessage("Refreshing orders...") }
                        )
                    }

                    composable(Routes.PROFILE) {
                        var isLinkingGoogle by remember { mutableStateOf(false) }
                        ProfileScreen(
                            profile = profile,
                            config = config,
                            unreadNotifications = unreadNotifs,
                            isSeeding = isSeeding,
                            isCloudAccount = vm.isCloudAccount,
                            isLinkingGoogle = isLinkingGoogle,
                            onConnectGoogleSync = {
                                if (!isLinkingGoogle) {
                                    isLinkingGoogle = true
                                    launchInteractiveGoogleSignIn(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isLinkingGoogle = false
                                            onLinkedGoogleAccount()
                                        },
                                        onAuthError = { msg ->
                                            isLinkingGoogle = false
                                            vm.emitMessage(msg)
                                        },
                                        onAuthCancelled = {
                                            isLinkingGoogle = false
                                        }
                                    )
                                }
                            },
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
                            onOpenAddresses = { navController.navigate(Routes.ADDRESSES) },
                            onOpenFavorites = { navController.navigate(Routes.FAVOURITES) },
                            onOpenRewards = { navController.navigate(Routes.REWARDS) },
                            onOpenDeals = { navController.navigate(Routes.DEALS) },
                            onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                            onOpenHelp = { navController.navigate(Routes.HELP) },
                            onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                            onOpenUpdate = {
                                if (hasUpdate) {
                                    dismissedVersionCode = 0L
                                    showUpdateManually = true
                                } else {
                                    vm.emitMessage("Quicki v${BuildConfig.VERSION_NAME} is up to date.")
                                }
                            },
                            onSeedDemo = { vm.seedDemoData() },
                            onDeleteAccount = {
                                vm.deleteAccount {
                                    scope.launch { QuickiPrefsDataStore(context).clearVerifiedMobile() }
                                    performSafeSignOut(credentialManager, scope, onSignedOut)
                                }
                            },
                            onLogout = {
                                scope.launch { QuickiPrefsDataStore(context).clearVerifiedMobile() }
                                performSafeSignOut(credentialManager, scope, onSignedOut)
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
                        SubcategoryExplorerScreen(
                            vertical = vert,
                            initialSubcategory = sub,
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
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                            onRetry = { vm.emitMessage("Refreshing items...") }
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
                                    vm.applyCoupon(coupon)
                                    navController.navigate(Routes.CART)
                                }
                            },
                            onOpenStore = { store ->
                                vm.setVertical(safeEnum(store.vertical, Vertical.FOOD))
                                navController.navigate("store/${store.id}")
                            },
                            onOpenCart = { navController.navigate(Routes.CART) },
                            onAddItem = { store, item, addOns, qty -> vm.addToCart(store, item, addOns, qty) },
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                            onRetry = { vm.emitMessage("Refreshing deals...") }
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
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) },
                            onRetry = { vm.emitMessage("Refreshing catalog...") }
                        )
                    }

                    composable(
                        route = Routes.SERVICE_PACKAGES,
                        arguments = listOf(navArgument("serviceType") { type = NavType.StringType })
                    ) { backStack ->
                        val serviceType = safeEnum(backStack.arguments?.getString("serviceType"), ServiceType.ELECTRICIAN)
                        ServicePackagesScreen(
                            serviceType = serviceType,
                            providersState = providersState,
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
                            if (storeId.isNotBlank()) vm.loadStoreItems(storeId)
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
                                    onDecrementItem = { vm.decrementItemById(it) },
                                    onOpenCart = { navController.navigate(Routes.CART) },
                                    onRetry = { vm.loadStoreItems(storeId) }
                                )
                            }
                        }
                    }

                    composable(Routes.CART) {
                        CartScreen(
                            cart = cart,
                            config = config,
                            couponsState = couponsState,
                            availableCoins = profile?.coinsBalance ?: 50L,
                            onBack = { navController.popBackStack() },
                            onIncrement = { vm.incrementCartItem(it) },
                            onDecrement = { vm.decrementCartItem(it) },
                            onApplyCoupon = { vm.applyCoupon(it) },
                            onRemoveCoupon = { vm.removeCoupon() },
                            onToggleRedeemCoins = { vm.toggleRedeemCoins() },
                            onClearCart = { vm.clearCart() },
                            onProceedCheckout = { navController.navigate(Routes.CHECKOUT) },
                            onBrowseHome = {
                                navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = false } }
                            }
                        )
                    }

                    composable(Routes.CHECKOUT) {
                        CheckoutScreen(
                            cart = cart,
                            config = config,
                            addressesState = addressesState,
                            defaultAddressText = profile?.defaultAddressText,
                            availableCoins = profile?.coinsBalance ?: 50L,
                            isPlacingOrder = isPlacingOrder,
                            onBack = { navController.popBackStack() },
                            onAddAddress = { navController.navigate(Routes.ADDRESSES) },
                            onToggleRedeemCoins = { vm.toggleRedeemCoins() },
                            onPlaceOrder = { addr, payment ->
                                if (payment == PaymentMethod.RAZORPAY) {
                                    val activity = context.findActivity()
                                    if (activity == null) {
                                        vm.emitMessage("Unable to open Razorpay checkout from this screen.")
                                    } else {
                                        val payable = cart.payableTotal(config, profile?.coinsBalance ?: 50L)
                                        pendingRazorpay = PendingRazorpayAction.OrderAction(addr)
                                        RazorpayCoordinator.startCheckout(
                                            activity = activity,
                                            amountRupees = payable,
                                            customerName = profile?.name.orEmpty(),
                                            customerEmail = profile?.email.orEmpty(),
                                            customerPhone = profile?.phone.orEmpty().ifBlank { verifiedPhone },
                                            description = "Quicki Order • ${cart.storeName}"
                                        )
                                    }
                                } else {
                                    vm.placeOrder(addr, payment) { orderId ->
                                        navController.navigate("order_success/$orderId") {
                                            popUpTo(Routes.HOME) { inclusive = false }
                                        }
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.ORDER_SUCCESS,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { backStack ->
                        val orderId = backStack.arguments?.getString("orderId").orEmpty()
                        OrderSuccessScreen(
                            title = "Order Placed!",
                            subtitle = "Stock verified and reserved. Track your live timeline and delivery OTP right now.",
                            primaryLabel = "Track Live Order",
                            onPrimary = {
                                navController.navigate("order_track/$orderId") {
                                    popUpTo(Routes.HOME) { inclusive = false }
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
                        OrderSuccessScreen(
                            title = "Service Booked!",
                            subtitle = "Your time slot is atomically locked so nobody else can double-book it.",
                            primaryLabel = "Track Booking",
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
                        val order = (ordersState as? UiState.Success)?.data?.find { it.id == orderId }
                        OrderTrackingScreen(
                            order = order,
                            demoMode = config.demoMode,
                            nowMs = nowMs,
                            onBack = { navController.popBackStack() },
                            onCancelOrder = { vm.cancelOrder(it) },
                            onRateOrder = {
                                navController.navigate("review/ORDER/${it.id}/${it.storeId}/${Uri.encode(it.storeName)}")
                            },
                            onReorder = {
                                vm.reorderFromOrder(it) { navController.navigate(Routes.CART) }
                            }
                        )
                    }

                    composable(
                        route = Routes.BOOKING_TRACK,
                        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
                    ) { backStack ->
                        val bookingId = backStack.arguments?.getString("bookingId").orEmpty()
                        val booking = (bookingsState as? UiState.Success)?.data?.find { it.id == bookingId }
                        BookingTrackingScreen(
                            booking = booking,
                            demoMode = config.demoMode,
                            nowMs = nowMs,
                            onBack = { navController.popBackStack() },
                            onCancelBooking = { vm.cancelBooking(it) },
                            onRateBooking = {
                                navController.navigate("review/BOOKING/${it.id}/${it.providerId}/${Uri.encode(it.providerName)}")
                            }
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
                            targetTypeLabel = if (targetType == "BOOKING") "Service Review" else "Order Review",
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
                            onBack = { navController.popBackStack() },
                            onSelectType = { navController.navigate("service_packages/${it.name}") }
                        )
                    }

                    composable(
                        route = Routes.PROVIDERS,
                        arguments = listOf(navArgument("serviceType") { type = NavType.StringType })
                    ) { backStack ->
                        val typeRaw = backStack.arguments?.getString("serviceType")
                        val serviceType = safeEnum(typeRaw, ServiceType.ELECTRICIAN)
                        ProvidersListScreen(
                            serviceType = serviceType,
                            providersState = providersState,
                            onBack = { navController.popBackStack() },
                            onOpenPackages = { navController.navigate("service_packages/${serviceType.name}") },
                            onSelectProvider = { navController.navigate("provider/${it.id}") },
                            onRetry = { vm.emitMessage("Refreshing professionals...") }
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
                            if (providerId.isNotBlank()) vm.loadReviewsForTarget(providerId)
                        }
                        if (provider != null) {
                            ProviderDetailAndBookingScreen(
                                provider = provider,
                                config = config,
                                addressText = profile?.defaultAddressText.orEmpty(),
                                lockedSlots = lockedSlots,
                                loadingSlots = loadingSlots,
                                reviewsState = targetReviews,
                                isCreatingBooking = isCreatingBooking,
                                initialPackageId = pkgId,
                                onBack = { navController.popBackStack() },
                                onAddAddress = { navController.navigate(Routes.ADDRESSES) },
                                onDateChanged = { dateKey -> vm.loadLockedSlots(provider.id, dateKey) },
                                onBookSlot = { dateKey, dateLabel, slot, notes, payment, overridePrice ->
                                    val serviceAddr = profile?.defaultAddressText.orEmpty()
                                    if (payment == PaymentMethod.RAZORPAY) {
                                        val activity = context.findActivity()
                                        if (activity == null) {
                                            vm.emitMessage("Unable to open Razorpay checkout from this screen.")
                                        } else {
                                            val serviceCharge = (overridePrice ?: provider.priceStart).toInt()
                                            val total = serviceCharge + provider.visitingFee.toInt() + config.platformFee.toInt()
                                            pendingRazorpay = PendingRazorpayAction.BookingAction(
                                                provider = provider,
                                                dateKey = dateKey,
                                                dateLabel = dateLabel,
                                                slot = slot,
                                                addressText = serviceAddr,
                                                notes = notes,
                                                overrideServicePrice = overridePrice
                                            )
                                            RazorpayCoordinator.startCheckout(
                                                activity = activity,
                                                amountRupees = total,
                                                customerName = profile?.name.orEmpty(),
                                                customerEmail = profile?.email.orEmpty(),
                                                customerPhone = profile?.phone.orEmpty().ifBlank { verifiedPhone },
                                                description = "${provider.serviceTypeLabel} • ${provider.name}"
                                            )
                                        }
                                    } else {
                                        vm.createBooking(provider, dateKey, dateLabel, slot, serviceAddr, notes, payment, overridePrice) { bookingId ->
                                            navController.navigate("booking_success/$bookingId") {
                                                popUpTo(Routes.HOME) { inclusive = false }
                                            }
                                        }
                                    }
                                }
                            )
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
                            onDecrementItem = { vm.decrementItemById(it) },
                            onToggleFavoriteStore = { vm.toggleFavoriteStore(it) },
                            onToggleFavoriteItem = { vm.toggleFavoriteItem(it) }
                        )
                    }

                    composable(Routes.ADDRESSES) {
                        AddressesScreen(
                            addressesState = addressesState,
                            onBack = { navController.popBackStack() },
                            onSaveAddress = { id, label, full, landmark, city, pin, def ->
                                vm.saveAddress(id, label, full, landmark, city, pin, def) {}
                            },
                            onSetDefault = { vm.setDefaultAddress(it) },
                            onDeleteAddress = { vm.deleteAddress(it) },
                            onRetry = { vm.emitMessage("Reloading addresses...") }
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            notificationsState = notificationsState,
                            onBack = { navController.popBackStack() },
                            onMarkRead = { vm.markNotificationRead(it) },
                            onRetry = { vm.emitMessage("Reloading notifications...") }
                        )
                    }

                    composable(Routes.REWARDS) {
                        RewardsAndReferralScreen(
                            profile = profile,
                            transactionsState = coinTransactionsState,
                            onBack = { navController.popBackStack() },
                            onClaimDailyCheckIn = { vm.claimDailyCheckIn() },
                            onApplyReferralCode = { code, onDone -> vm.applyReferralCode(code, onDone) },
                            onShowMessage = { vm.emitMessage(it) },
                            onRetry = { vm.emitMessage("Refreshing coins wallet...") }
                        )
                    }

                    composable(Routes.HELP) {
                        InfoPageScreen(
                            title = "Help & Support",
                            sections = listOf(
                                "How do I cancel an order?" to "Food and grocery orders can be cancelled only while status is Placed. Cancelling restores item stock immediately.",
                                "What is the delivery OTP?" to "Every order and service booking generates a unique 4-digit OTP. Share it with your rider or service pro at arrival.",
                                "How do Quicki Coins & Referrals work?" to "Earn 5% Coins on orders, +25 Coins on bookings, +20 daily check-in, and +50 per friend who applies your referral code. Redeem up to ₹50 per order!",
                                "Payment methods" to "Quicki supports Cash on Delivery, UPI on Delivery, and online UPI/Card payments powered by Razorpay."
                            ),
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.PRIVACY) {
                        InfoPageScreen(
                            title = "Privacy Policy",
                            sections = listOf(
                                "Data We Store" to "Quicki stores only your customer profile, saved addresses, favourites, orders, bookings, reviews, and notifications securely under your Google account ID.",
                                "Zero Cross-User Access" to "Security rules isolate every order, booking, address, and notification to your signed-in account. Other customers cannot read your data.",
                                "Slot Locking Privacy" to "Service slot locks verify availability without exposing other customers' personal information.",
                                "Deleting Your Data" to "Use Delete Account in Profile at any time to permanently erase your profile, addresses, orders, bookings, reviews, and notifications."
                            ),
                            onBack = { navController.popBackStack() }
                        )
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

        // Real-time Firestore-backed in-app update dialog
        if (showUpdateDialog) {
            UpdatePromptDialog(
                config = config,
                isForced = isForcedUpdate,
                onDismiss = {
                    dismissedVersionCode = config.latestVersionCode
                    showUpdateManually = false
                },
                onUpdateNow = {
                    val opened = openExternalUpdateUrl(context, config.updateUrl)
                    if (!opened) {
                        vm.emitMessage("Update link unavailable. Set a valid HTTPS updateUrl in Firestore config/app.")
                    }
                }
            )
        }
    }
}
