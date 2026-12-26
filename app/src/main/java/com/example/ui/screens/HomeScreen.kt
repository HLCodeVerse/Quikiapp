package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.formatRupees
import com.example.data.model.Banner
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.ItemVariant
import com.example.data.model.Order
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.model.ServicePackage
import com.example.data.remote.HomeHeaderDto
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.OfferPill
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuickiSearchBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.VegIndicator
import com.example.ui.theme.DealAmber
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryDark
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    activeVertical: Vertical,
    userProfile: UserProfile?,
    unreadNotifications: Int,
    bannersState: UiState<List<Banner>>,
    couponsState: UiState<List<Coupon>>,
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    providersState: UiState<List<ServiceProvider>>,
    servicePackages: List<ServicePackage> = emptyList(),
    ordersState: UiState<List<Order>> = UiState.Success(emptyList()),
    cart: CartState,
    isSeeding: Boolean,
    demoMode: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSelectVertical: (Vertical) -> Unit,
    onOpenAddresses: () -> Unit,
    onSavePickedLocation: ((label: String, streetLine: String, landmark: String, city: String, state: String, pincode: String, lat: Double, lng: Double) -> Unit)? = null,
    onOpenLocationPicker: (() -> Unit)? = null,
    onOpenRewards: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDeals: () -> Unit,
    onOpenOrder: (String) -> Unit = {},
    onOpenSubcategory: (Vertical, String) -> Unit,
    onOpenCatalogMode: (Vertical, String) -> Unit,
    onOpenAllServices: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenServiceType: (ServiceType) -> Unit,
    onOpenProvider: (ServiceProvider) -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onSeedDemo: () -> Unit,
    onRetry: () -> Unit,
    categories: List<CategoryItem> = emptyList(),
    onOpenBanner: ((Banner) -> Unit)? = null,
    onAddItemWithVariant: ((Store, StoreItem, List<ItemAddOn>, Int, ItemVariant?) -> Unit)? = null,
    serviceabilityWarning: String? = null,
    pausedVerticals: List<String> = emptyList(),
    homeHeader: HomeHeaderDto? = null
) {
    val accent = LocalQuickiAccent.current
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    val rawAddress = userProfile?.defaultAddressText?.takeIf { it.isNotBlank() }
    val localityTitle = remember(rawAddress) {
        if (rawAddress == null) {
            "Select Location"
        } else {
            val parts = rawAddress.split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size >= 2) parts.last().substringBefore("-").trim() else parts.first().take(24)
        }
    }
    val addressSubtitle = remember(rawAddress) {
        rawAddress ?: "Tap to pin your delivery address on map"
    }

    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }
    var pureVegOnly by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val fastestGroceryEta = remember(storesState) {
        (storesState as? UiState.Success)?.data
            ?.filter { it.open && it.vertical.equals(Vertical.GROCERY.name, ignoreCase = true) && it.etaMinutes > 0L }
            ?.minOfOrNull { it.etaMinutes }
    }

    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }
    var topCollapsibleHeightPx by remember { mutableFloatStateOf(0f) }
    var bannerCollapsibleHeightPx by remember { mutableFloatStateOf(0f) }
    val totalCollapsibleHeightPx = topCollapsibleHeightPx + bannerCollapsibleHeightPx

    LaunchedEffect(activeVertical) {
        collapseOffsetPx = 0f
    }

    val collapseConnection = remember(topCollapsibleHeightPx, bannerCollapsibleHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val deltaY = available.y
                val maxCollapse = (topCollapsibleHeightPx + bannerCollapsibleHeightPx)
                if (deltaY < 0f && maxCollapse > 0f && collapseOffsetPx < maxCollapse) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, maxCollapse)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                if (deltaY > 0f && collapseOffsetPx > 0f) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, maxCollapse)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                return Offset.Zero
            }
        }
    }

    val isHeaderFullyExpanded by remember {
        derivedStateOf { collapseOffsetPx <= 1f }
    }
    val pullState = rememberPullToRefreshState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .nestedScroll(collapseConnection)
    ) {
        AnimatedHomeHeroHeader(
            activeVertical = activeVertical,
            localityTitle = localityTitle,
            addressSubtitle = addressSubtitle,
            coinsBalance = userProfile?.coinsBalance ?: 0L,
            hasFavorites = favStores.isNotEmpty(),
            unreadNotifications = unreadNotifications,
            pureVegOnly = pureVegOnly,
            fastestGroceryEta = fastestGroceryEta,
            bannersState = bannersState,
            homeHeader = homeHeader,
            collapseOffsetPx = { collapseOffsetPx },
            topCollapsibleHeightPx = topCollapsibleHeightPx,
            bannerCollapsibleHeightPx = bannerCollapsibleHeightPx,
            onTopCollapsibleMeasured = { topCollapsibleHeightPx = it },
            onBannerCollapsibleMeasured = { bannerCollapsibleHeightPx = it },
            onOpenLocation = {
                when {
                    onOpenLocationPicker != null -> onOpenLocationPicker()
                    onSavePickedLocation != null -> showLocationPicker = true
                    else -> onOpenAddresses()
                }
            },
            onOpenRewards = onOpenRewards,
            onOpenFavorites = onOpenFavorites,
            onOpenNotifications = onOpenNotifications,
            onOpenSearch = onOpenSearch,
            onToggleVeg = { pureVegOnly = !pureVegOnly },
            onSelectVertical = onSelectVertical,
            onBannerClick = { b ->
                if (onOpenBanner != null) {
                    onOpenBanner(b)
                } else {
                    val target = com.example.core.safeEnum(b.vertical, activeVertical)
                    when (b.actionType?.uppercase()) {
                        "COUPON", "DEALS" -> onOpenDeals()
                        "CATEGORY" -> onOpenSubcategory(target, b.actionValue ?: "ALL")
                        "VERTICAL" -> onSelectVertical(com.example.core.safeEnum(b.actionValue ?: b.vertical, target))
                        else -> if (target == activeVertical) onOpenDeals() else onSelectVertical(target)
                    }
                }
            }
        )

        val isVerticalPaused = remember(pausedVerticals, activeVertical) {
            pausedVerticals.any { it.equals(activeVertical.name, ignoreCase = true) }
        }
        val statusBannerText = when {
            isVerticalPaused -> "${activeVertical.label} orders are temporarily paused right now. Please check back soon."
            !serviceabilityWarning.isNullOrBlank() -> serviceabilityWarning
            else -> null
        }
        if (statusBannerText != null) {
            Surface(
                color = if (isVerticalPaused) Color(0xFFFFF3E0) else Color(0xFFFFEBEE),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_service_status_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = "Service status",
                        tint = if (isVerticalPaused) Color(0xFFB45309) else accent.danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = statusBannerText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isVerticalPaused) Color(0xFF92400E) else Color(0xFF991B1B),
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isVerticalPaused) {
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    when {
                                        onOpenLocationPicker != null -> onOpenLocationPicker()
                                        onSavePickedLocation != null -> showLocationPicker = true
                                        else -> onOpenAddresses()
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Body with gated Swipe-to-Refresh
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pullToRefresh(
                    isRefreshing = isRefreshing,
                    state = pullState,
                    enabled = isHeaderFullyExpanded,
                    threshold = 115.dp,
                    onRefresh = {
                        if (isHeaderFullyExpanded) onRefresh()
                    }
                )
        ) {
            AnimatedContent(
                targetState = activeVertical,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enterSlide = slideInHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        initialOffsetX = { width -> if (forward) width / 5 else -width / 5 }
                    ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    val exitSlide = slideOutHorizontally(
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        targetOffsetX = { width -> if (forward) -width / 6 else width / 6 }
                    ) + fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
                    enterSlide togetherWith exitSlide
                },
                label = "mini_app_host"
            ) { vertical ->
                when (vertical) {
                    Vertical.FOOD -> FoodAppHome(
                        bannersState = bannersState,
                        couponsState = couponsState,
                        storesState = storesState,
                        allItemsState = allItemsState,
                        ordersState = ordersState,
                        cart = cart,
                        favStores = favStores,
                        pureVegOnly = pureVegOnly,
                        demoMode = demoMode,
                        isSeeding = isSeeding,
                        onToggleVeg = { pureVegOnly = !pureVegOnly },
                        onOpenSearch = onOpenSearch,
                        onOpenDeals = onOpenDeals,
                        onOpenFavorites = onOpenFavorites,
                        onOpenOrder = onOpenOrder,
                        onOpenSubcategory = onOpenSubcategory,
                        onOpenCatalogMode = onOpenCatalogMode,
                        onOpenStore = onOpenStore,
                        onOpenItemDetail = { s, i -> detailPair = s to i },
                        onAddItem = onAddItem,
                        onDecrementItem = onDecrementItem,
                        onToggleFavoriteStore = onToggleFavoriteStore,
                        onSwitchVertical = onSelectVertical,
                        onSeedDemo = onSeedDemo,
                        onRetry = onRetry,
                        categories = categories,
                        onOpenBanner = onOpenBanner,
                        showBanners = false
                    )

                    Vertical.GROCERY -> GroceryAppHome(
                        storesState = storesState,
                        allItemsState = allItemsState,
                        cart = cart,
                        favStores = favStores,
                        isSeeding = isSeeding,
                        onOpenSearch = onOpenSearch,
                        onOpenDeals = onOpenDeals,
                        onOpenSubcategory = onOpenSubcategory,
                        onOpenCatalogMode = onOpenCatalogMode,
                        onOpenStore = onOpenStore,
                        onOpenItemDetail = { s, i -> detailPair = s to i },
                        onAddItem = onAddItem,
                        onDecrementItem = onDecrementItem,
                        onToggleFavoriteStore = onToggleFavoriteStore,
                        onSeedDemo = onSeedDemo,
                        onRetry = onRetry,
                        categories = categories,
                        bannersState = bannersState,
                        onOpenBanner = onOpenBanner,
                        showBanners = false
                    )

                    Vertical.SERVICES -> ServicesAppHome(
                        providersState = providersState,
                        servicePackages = servicePackages,
                        demoMode = demoMode,
                        isSeeding = isSeeding,
                        onOpenSearch = onOpenSearch,
                        onOpenAllServices = onOpenAllServices,
                        onOpenServiceType = onOpenServiceType,
                        onOpenProvider = onOpenProvider,
                        onSeedDemo = onSeedDemo,
                        onRetry = onRetry,
                        bannersState = bannersState,
                        onOpenBanner = onOpenBanner,
                        showBanners = false
                    )
                }
            }
            if (isRefreshing || pullState.distanceFraction > 0.08f) {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = isRefreshing,
                    color = accent.primary,
                    containerColor = Color.White,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }

    detailPair?.let { (store, item) ->
        ItemDetailAndAddOnSheet(
            item = item,
            isFav = item.favoriteKey in favItems,
            onToggleFav = { onToggleFavoriteItem(item.favoriteKey) },
            onDismiss = { detailPair = null },
            onAddToCart = { addOns, qty ->
                onAddItem(store, item, addOns, qty)
                detailPair = null
            },
            onAddVariantToCart = onAddItemWithVariant?.let { cb ->
                { variant, addOns, qty ->
                    cb(store, item, addOns, qty, variant)
                    detailPair = null
                }
            }
        )
    }

    if (showLocationPicker && onSavePickedLocation != null) {
        LocationPickerSheet(
            initialAddressText = userProfile?.defaultAddressText,
            autoDetectGpsOnOpen = userProfile?.defaultAddressText.isNullOrBlank(),
            onDismiss = { showLocationPicker = false },
            onOpenSavedAddresses = onOpenAddresses,
            onConfirmLocation = { picked ->
                onSavePickedLocation(
                    picked.label,
                    picked.streetLine,
                    picked.landmark,
                    picked.city,
                    picked.state,
                    picked.pincode,
                    picked.latitude,
                    picked.longitude
                )
                showLocationPicker = false
            }
        )
    }
}


@Composable
fun StoreSummaryCard(
    store: Store,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minItemPrice: Long? = null
) {
    val accent = LocalQuickiAccent.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(QuickiRadius.card))
            .clickable(onClick = onClick)
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(138.dp)) {
                StoreVisualTile(
                    imageKey = store.imageKey,
                    imageUrl = store.imageUrl,
                    accentHex = store.accentHex,
                    iconSize = 40.dp,
                    cornerRadius = 0.dp,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.14f),
                                0.6f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.52f)
                            )
                        )
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                ) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(34.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Favourite ${store.name}",
                                tint = if (isFavorite) accent.danger else accent.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = Color.White.copy(alpha = 0.95f), shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(13.dp), tint = accent.primary)
                            Text(
                                text = "${store.etaMinutes} mins · ${String.format(java.util.Locale.US, "%.1f", store.distanceKm)} km",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary
                            )
                        }
                    }
                    if (!store.offerBadge.isNullOrBlank()) {
                        OfferPill(text = store.offerBadge)
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (store.vegOnly) {
                        VegIndicator(veg = true, size = 14.dp)
                    }
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    RatingBadge(rating = store.rating, compact = true)
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = store.cuisineOrCategory,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (minItemPrice != null) "From ${formatRupees(minItemPrice)}" else "${formatRupees(store.costForTwo)} for two",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.primary
                    )
                }
            }
        }
    }
}

@Composable
fun ProviderSummaryCard(
    provider: ServiceProvider,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(QuickiRadius.card))
            .clickable(onClick = onClick)
            .testTag("provider_card_${provider.id}"),
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoreVisualTile(
                imageKey = provider.imageKey ?: provider.serviceType.lowercase(),
                imageUrl = provider.imageUrl,
                accentHex = provider.accentHex,
                iconSize = 28.dp,
                cornerRadius = QuickiRadius.image,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = "${provider.serviceTypeLabel} · ${provider.experienceYears} yrs exp",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.textMuted
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingBadge(rating = provider.rating, compact = true)
                    Text(
                        text = "Starts ${formatRupees(provider.priceStart)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = ServicesPrimary
                    )
                    Text(
                        text = "· ${provider.etaMinutes}m ETA",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted
                    )
                }
            }
        }
    }
}

@Composable
fun SeedPromptCard(isSeeding: Boolean, onSeedDemo: () -> Unit) {
    val accent = LocalQuickiAccent.current
    Card(
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = accent.tint, modifier = Modifier.size(58.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("No stores available right now", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "We couldn't find active outlets in your area. Try refreshing or switching your delivery address.",
                style = MaterialTheme.typography.bodySmall,
                color = accent.textMuted
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = if (isSeeding) "Refreshing..." else "Refresh Catalog",
                onClick = onSeedDemo,
                enabled = !isSeeding,
                loading = isSeeding,
                testTag = "home_refresh_catalog_button"
            )
        }
    }
}
