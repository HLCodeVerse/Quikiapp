package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.formatRupees
import com.example.data.model.Banner
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.Order
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.ui.components.AddButton
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.OfferPill
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QtyStepper
import com.example.ui.components.QuickiSearchBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.VegIndicator
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryDark
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary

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
    ordersState: UiState<List<Order>> = UiState.Success(emptyList()),
    cart: CartState,
    isSeeding: Boolean,
    demoMode: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSelectVertical: (Vertical) -> Unit,
    onOpenAddresses: () -> Unit,
    onSavePickedLocation: ((label: String, streetLine: String, landmark: String, city: String, pincode: String) -> Unit)? = null,
    onOpenRewards: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDeals: () -> Unit,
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
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    // Extract locality cleanly from saved address (never hardcoded Bengaluru)
    val addressLine = userProfile?.defaultAddressText?.takeIf { it.isNotBlank() } ?: "Set delivery address"
    val localityTitle = remember(addressLine) {
        if (addressLine == "Set delivery address") {
            addressLine
        } else {
            val parts = addressLine.split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size >= 2) parts.last().substringBefore("-").trim() else parts.first().take(24)
        }
    }

    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }
    var pureVegOnly by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val fastestGroceryEta = remember(storesState) {
        (storesState as? UiState.Success)?.data
            ?.filter { it.vertical.equals(Vertical.GROCERY.name, ignoreCase = true) }
            ?.minOfOrNull { it.etaMinutes } ?: 12L
    }

    val headerBrush = remember(accent.gradientStart, accent.gradientEnd) {
        Brush.verticalGradient(listOf(accent.gradientStart, accent.gradientEnd))
    }

    // Zero-recomposition collapsible header state driven by NestedScrollConnection
    var collapsibleHeightPx by remember { mutableFloatStateOf(0f) }
    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }

    // Smoothly re-expand header when switching verticals
    LaunchedEffect(activeVertical) {
        collapseOffsetPx = 0f
    }

    val collapseConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val deltaY = available.y
                // Scrolling down (finger drags up): shrink header first while search bar stays pinned
                if (deltaY < 0f && collapsibleHeightPx > 0f && collapseOffsetPx < collapsibleHeightPx) {
                    val prev = collapseOffsetPx
                    val next = (prev - deltaY).coerceIn(0f, collapsibleHeightPx)
                    collapseOffsetPx = next
                    return Offset(0f, -(next - prev))
                }
                // Scrolling up (finger drags down): smoothly bring header right back into view FIRST
                // before any list pull-to-refresh gesture can intercept it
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .nestedScroll(collapseConnection)
    ) {
        // Full-bleed colored top floor extending behind the status bar:
        // Upper location + tabs smoothly shrink/collapse while the search bar pins at top.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = if (isHeaderCompact) 16.dp else 22.dp, bottomEnd = if (isHeaderCompact) 16.dp else 22.dp))
                .background(headerBrush)
                .statusBarsPadding()
                .padding(top = 4.dp, bottom = 10.dp)
        ) {
            // Collapsible upper section: read collapseOffsetPx only in layout/graphicsLayer phase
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
                            .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp, top = 2.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (onSavePickedLocation != null) showLocationPicker = true else onOpenAddresses()
                                }
                                .padding(vertical = 6.dp)
                                .testTag("home_address_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Location",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = localityTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Change address",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Frosted coins pill on colored header
                        Surface(
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(QuickiRadius.pill))
                                .clickable(onClick = onOpenRewards)
                                .testTag("home_coins_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Stars,
                                    contentDescription = "Quiki Coins",
                                    tint = Color(0xFFFFE066),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = (userProfile?.coinsBalance ?: 50L).toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("home_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = "Notifications",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            if (unreadNotifications > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 11.dp, end = 12.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(accent.danger)
                                )
                            }
                        }
                    }

                    // Frosted Food / Grocery / Services segmented control on colored header
                    VerticalSegmentedControl(
                        selected = activeVertical,
                        onSelect = onSelectVertical,
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 2.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }

            // Pinned Search Bar locked neatly at the top as the header shrinks away
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuickiSpacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val searchHint = when (activeVertical) {
                    Vertical.FOOD -> "Search biryani, kitchens, dishes..."
                    Vertical.GROCERY -> "Search milk, fruits, breads, dal..."
                    Vertical.SERVICES -> "Search AC repair, electrician, cleaning..."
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
                    modifier = Modifier.weight(1f)
                )
                if (activeVertical == Vertical.GROCERY) {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.input),
                        color = Color.White.copy(alpha = 0.22f),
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
                                tint = Color(0xFFFFE066),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${fastestGroceryEta}m",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Mini-Application Body with gated Swipe-to-Refresh:
        // Only active when the header is fully expanded and user pulls decisively (115.dp)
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
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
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
                        onOpenSubcategory = onOpenSubcategory,
                        onOpenCatalogMode = onOpenCatalogMode,
                        onOpenStore = onOpenStore,
                        onOpenItemDetail = { s, i -> detailPair = s to i },
                        onAddItem = onAddItem,
                        onDecrementItem = onDecrementItem,
                        onToggleFavoriteStore = onToggleFavoriteStore,
                        onSwitchVertical = onSelectVertical,
                        onSeedDemo = onSeedDemo,
                        onRetry = onRetry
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
                        onRetry = onRetry
                    )

                    Vertical.SERVICES -> ServicesAppHome(
                        providersState = providersState,
                        demoMode = demoMode,
                        isSeeding = isSeeding,
                        onOpenSearch = onOpenSearch,
                        onOpenAllServices = onOpenAllServices,
                        onOpenServiceType = onOpenServiceType,
                        onOpenProvider = onOpenProvider,
                        onSeedDemo = onSeedDemo,
                        onRetry = onRetry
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
            }
        )
    }

    if (showLocationPicker && onSavePickedLocation != null) {
        LocationPickerSheet(
            initialAddressText = userProfile?.defaultAddressText,
            onDismiss = { showLocationPicker = false },
            onOpenSavedAddresses = onOpenAddresses,
            onConfirmLocation = { picked ->
                onSavePickedLocation(
                    picked.label,
                    picked.streetLine,
                    picked.landmark,
                    picked.city,
                    picked.pincode
                )
                showLocationPicker = false
            }
        )
    }
}

@Composable
private fun VerticalSegmentedControl(
    selected: Vertical,
    onSelect: (Vertical) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val items = listOf(
        Triple(Vertical.FOOD, stringResource(R.string.tab_food), Icons.Filled.Restaurant to FoodPrimary),
        Triple(Vertical.GROCERY, stringResource(R.string.tab_grocery), Icons.Filled.LocalGroceryStore to GroceryPrimary),
        Triple(Vertical.SERVICES, stringResource(R.string.tab_services), Icons.Filled.HomeRepairService to ServicesPrimary)
    )
    Surface(
        color = Color.White.copy(alpha = 0.20f),
        shape = RoundedCornerShape(QuickiRadius.pill),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { (vertical, label, iconAndColor) ->
                val (icon, brandColor) = iconAndColor
                val isSelected = selected == vertical
                val bg by animateColorAsState(
                    targetValue = if (isSelected) Color.White else Color.Transparent,
                    animationSpec = tween(180),
                    label = "seg_bg_${vertical.name}"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) brandColor else Color.White.copy(alpha = 0.92f),
                    animationSpec = tween(180),
                    label = "seg_fg_${vertical.name}"
                )
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = bg,
                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(QuickiRadius.pill))
                        .clickable { onSelect(vertical) }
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
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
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
                    imageKey = item.imageKey ?: store?.imageKey ?: "food_curry",
                    accentHex = store?.accentHex ?: "#FF7A0F",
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = accent.tint, modifier = Modifier.size(58.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = accent.primary, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Catalog is empty", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Load Quiki kitchens, grocery stores, service pros, banners & coupons.",
                style = MaterialTheme.typography.bodySmall,
                color = accent.textMuted
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = if (isSeeding) "Seeding catalog..." else "Load Demo Catalog",
                onClick = onSeedDemo,
                enabled = !isSeeding,
                loading = isSeeding,
                testTag = "home_seed_button"
            )
        }
    }
}
