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
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.style.TextDecoration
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
import com.example.ui.components.AddButton
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.OfferPill
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QtyStepper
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
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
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
    onAddItemWithVariant: ((Store, StoreItem, List<ItemAddOn>, Int, ItemVariant?) -> Unit)? = null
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

    // Zero-recomposition collapsible header state driven by NestedScrollConnection
    var collapsibleHeightPx by remember { mutableFloatStateOf(0f) }
    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(activeVertical) {
        collapseOffsetPx = 0f
    }

    val collapseConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val deltaY = available.y
                if (deltaY < 0f && collapsibleHeightPx > 0f && collapseOffsetPx < collapsibleHeightPx) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, collapsibleHeightPx)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                if (deltaY > 0f && collapseOffsetPx > 0f) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, collapsibleHeightPx)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                return Offset.Zero
            }
        }
    }

    val isHeaderCompact by remember {
        derivedStateOf { collapsibleHeightPx > 0f && collapseOffsetPx > collapsibleHeightPx * 0.65f }
    }
    val isHeaderFullyExpanded by remember {
        derivedStateOf { collapseOffsetPx <= 1f }
    }
    val pullState = rememberPullToRefreshState()

    val headerAmbient = rememberInfiniteTransition(label = "home_header_ambient")
    val headerGlowShift by headerAmbient.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "header_glow_shift"
    )
    val pinHaloScale by headerAmbient.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_halo_scale"
    )
    val pinHaloAlpha by headerAmbient.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_halo_alpha"
    )
    val badgePulse by headerAmbient.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_pulse"
    )
    val headerTopTint by animateColorAsState(
        targetValue = when (activeVertical) {
            Vertical.FOOD -> accent.foodTint.copy(alpha = 0.72f)
            Vertical.GROCERY -> accent.groceryTint.copy(alpha = 0.72f)
            Vertical.SERVICES -> accent.servicesTint.copy(alpha = 0.75f)
        },
        animationSpec = tween(360),
        label = "header_top_tint"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .nestedScroll(collapseConnection)
    ) {
        // Lively animated native header with soft vertical-tinted backdrop & micro-motion
        Surface(
            color = Color.Transparent,
            shadowElevation = if (isHeaderCompact) 4.dp else 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to headerTopTint,
                            0.65f to headerTopTint.copy(alpha = 0.25f),
                            1.0f to Color.White
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val orbX = size.width * (0.18f + 0.64f * headerGlowShift)
                    val orbY = size.height * 0.24f
                    val radius = size.width * 0.42f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.primary.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(orbX, orbY),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(orbX, orbY)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 6.dp)
                ) {
                    // Collapsible upper location bar + vertical mode pills
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clipToBounds()
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints)
                                val fullHeight = placeable.height
                                if (fullHeight > 0 && collapsibleHeightPx != fullHeight.toFloat()) {
                                    collapsibleHeightPx = fullHeight.toFloat()
                                }
                                val collapsed = collapseOffsetPx.coerceIn(0f, fullHeight.toFloat()).roundToInt()
                                val currentHeight = (fullHeight - collapsed).coerceAtLeast(0)
                                layout(placeable.width, currentHeight) {
                                    placeable.placeRelative(0, -collapsed)
                                }
                            }
                            .graphicsLayer {
                                val progress = if (collapsibleHeightPx > 0f) (collapseOffsetPx / collapsibleHeightPx).coerceIn(0f, 1f) else 0f
                                alpha = (1f - progress * 1.35f).coerceIn(0f, 1f)
                            }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Native 2-line delivery location switcher with pulsing halo
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            when {
                                                onOpenLocationPicker != null -> onOpenLocationPicker()
                                                onSavePickedLocation != null -> showLocationPicker = true
                                                else -> onOpenAddresses()
                                            }
                                        }
                                        .padding(vertical = 4.dp)
                                        .testTag("home_address_bar"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .graphicsLayer {
                                                    scaleX = pinHaloScale
                                                    scaleY = pinHaloScale
                                                    alpha = pinHaloAlpha
                                                }
                                                .clip(CircleShape)
                                                .background(accent.primary)
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.92f),
                                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.25f)),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = "Delivery location",
                                                    tint = accent.primary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = localityTitle,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp
                                                ),
                                                color = accent.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.KeyboardArrowDown,
                                                contentDescription = "Change address",
                                                tint = accent.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = addressSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(Modifier.width(4.dp))

                                // Compact Coins reward pill with lively star sparkle
                                Surface(
                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                    color = OfferGoldTint,
                                    border = BorderStroke(1.dp, DealAmber.copy(alpha = 0.34f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(QuickiRadius.pill))
                                        .clickable(onClick = onOpenRewards)
                                        .testTag("home_coins_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Stars,
                                            contentDescription = "Quiki Coins",
                                            tint = DealAmber,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .graphicsLayer {
                                                    scaleX = badgePulse
                                                    scaleY = badgePulse
                                                    rotationZ = (headerGlowShift - 0.5f) * 14f
                                                }
                                        )
                                        Text(
                                            text = (userProfile?.coinsBalance ?: 0L).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = OfferGoldText
                                        )
                                    }
                                }

                                // Saved / Favourites shortcut icon in soft rounded circle
                                Surface(
                                    onClick = onOpenFavorites,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.90f),
                                    border = BorderStroke(1.dp, accent.divider),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .testTag("home_favorites_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (favStores.isNotEmpty()) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Saved kitchens & items",
                                            tint = if (favStores.isNotEmpty()) accent.danger else accent.textPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.width(6.dp))

                                // Notifications Bell with animated unread badge dot
                                Box {
                                    Surface(
                                        onClick = onOpenNotifications,
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.90f),
                                        border = BorderStroke(1.dp, accent.divider),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(38.dp)
                                            .testTag("home_notifications_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsNone,
                                                contentDescription = "Notifications",
                                                tint = accent.textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (unreadNotifications > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 6.dp, end = 6.dp)
                                                .size(9.dp)
                                                .graphicsLayer {
                                                    scaleX = badgePulse
                                                    scaleY = badgePulse
                                                }
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .padding(1.5.dp)
                                                .clip(CircleShape)
                                                .background(accent.danger)
                                        )
                                    }
                                }
                            }

                        // Sleek native vertical mode pills (Food / Grocery / Services)
                        NativeVerticalModeTabs(
                            selected = activeVertical,
                            fastestGroceryEta = fastestGroceryEta,
                            onSelect = onSelectVertical,
                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 2.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }

                // Pinned Search Bar (always remains docked at top on scroll)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = QuickiSpacing.screenHorizontal, end = QuickiSpacing.screenHorizontal, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val searchHint = when (activeVertical) {
                        Vertical.FOOD -> "Search restaurants & menu..."
                        Vertical.GROCERY -> "Search groceries..."
                        Vertical.SERVICES -> "Search services..."
                    }
                    QuickiSearchBar(
                        query = "",
                        onQueryChange = {},
                        placeholder = searchHint,
                        onClickInsteadOfEdit = onOpenSearch,
                        showVegToggle = activeVertical == Vertical.FOOD,
                        vegOnly = pureVegOnly,
                        onToggleVeg = { pureVegOnly = !pureVegOnly },
                        testTag = "home_search_bar",
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, accent.divider, RoundedCornerShape(QuickiRadius.input))
                    )
                    if (activeVertical == Vertical.GROCERY && fastestGroceryEta != null) {
                        Surface(
                            shape = RoundedCornerShape(QuickiRadius.input),
                            color = GroceryTint,
                            border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = GroceryPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${fastestGroceryEta}m",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = GroceryDark
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = accent.divider, thickness = 1.dp)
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
                        onOpenBanner = onOpenBanner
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
                        onOpenBanner = onOpenBanner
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
                        onOpenBanner = onOpenBanner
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
private fun NativeVerticalModeTabs(
    selected: Vertical,
    fastestGroceryEta: Long?,
    onSelect: (Vertical) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val items = listOf(
        Triple(Vertical.FOOD, stringResource(R.string.tab_food), Icons.Filled.Restaurant to FoodPrimary),
        Triple(Vertical.GROCERY, stringResource(R.string.tab_grocery), Icons.Filled.LocalGroceryStore to GroceryPrimary),
        Triple(Vertical.SERVICES, stringResource(R.string.tab_services), Icons.Filled.HomeRepairService to ServicesPrimary)
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (vertical, label, iconAndColor) ->
            val (icon, brandColor) = iconAndColor
            val isSelected = selected == vertical
            val bg by animateColorAsState(
                targetValue = if (isSelected) brandColor else Color.White.copy(alpha = 0.88f),
                animationSpec = tween(200),
                label = "mode_bg_${vertical.name}"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) Color.White else accent.textPrimary,
                animationSpec = tween(200),
                label = "mode_fg_${vertical.name}"
            )
            val pillScale by animateFloatAsState(
                targetValue = if (isSelected) 1.02f else 0.98f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "mode_scale_${vertical.name}"
            )
            val displayLabel = if (vertical == Vertical.GROCERY && fastestGroceryEta != null) "$label · ${fastestGroceryEta}m" else label

            Surface(
                onClick = { onSelect(vertical) },
                shape = RoundedCornerShape(QuickiRadius.pill),
                color = bg,
                border = if (isSelected) null else BorderStroke(1.dp, accent.divider),
                shadowElevation = if (isSelected) 3.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .height(38.dp)
                    .testTag("vertical_tab_${vertical.name}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = fg,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun HomeItemPriceCard(
    item: StoreItem,
    store: Store?,
    qtyInCart: Int,
    onOpenDetail: () -> Unit,
    onAdd: () -> Unit,
    onDecrement: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val pctOff = if (item.mrp > item.price && item.mrp > 0L) {
        (((item.mrp - item.price) * 100) / item.mrp).toInt()
    } else 0

    Card(
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(QuickiRadius.card))
            .clickable(onClick = onOpenDetail)
            .testTag("home_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                StoreVisualTile(
                    imageKey = item.imageKey ?: store?.imageKey,
                    imageUrl = item.imageUrl ?: store?.imageUrl,
                    accentHex = store?.accentHex,
                    iconSize = 26.dp,
                    cornerRadius = QuickiRadius.image,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    VegIndicator(veg = item.veg, size = 13.dp)
                }
                if (pctOff >= 10) {
                    OfferPill(
                        text = "$pctOff% OFF",
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = store?.name ?: item.category,
                style = MaterialTheme.typography.bodySmall,
                color = accent.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = formatRupees(item.price),
                        style = PriceTextStyle,
                        color = accent.textPrimary
                    )
                    if (item.mrp > item.price) {
                        Text(
                            text = formatRupees(item.mrp),
                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = accent.textMuted
                        )
                    }
                }
                if (qtyInCart > 0) {
                    QtyStepper(
                        quantity = qtyInCart,
                        maxQuantity = item.stock.toInt(),
                        onDecrement = onDecrement,
                        onIncrement = onAdd,
                        testTagPrefix = "home_qty_${item.id}"
                    )
                } else {
                    AddButton(
                        onClick = onAdd,
                        enabled = item.stock > 0L,
                        contentDescription = "Add ${item.name}",
                        testTag = "home_qty_${item.id}_add"
                    )
                }
            }
        }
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
                                text = "${store.etaMinutes} mins · ${String.format("%.1f", store.distanceKm)} km",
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
                    if (provider.verified) {
                        Icon(Icons.Filled.Verified, contentDescription = "Verified pro", tint = ServicesPrimary, modifier = Modifier.size(16.dp))
                    }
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
