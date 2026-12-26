package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatRupees
import com.example.core.safeEnum
import com.example.data.model.Banner
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.Vertical
import com.example.ui.components.AddButton
import com.example.ui.components.ErrorStateView
import com.example.ui.components.HomeLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QtyStepper
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.ShimmerBox
import com.example.ui.components.VegIndicator
import com.example.ui.components.catalogIconForKey
import com.example.ui.components.photoDrawableForKey
import com.example.ui.theme.DealAmber
import com.example.ui.theme.FoodGradientEnd
import com.example.ui.theme.FoodGradientStart
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.SuccessGreen

@Composable
fun FoodAppHome(
    bannersState: UiState<List<Banner>>,
    couponsState: UiState<List<Coupon>>,
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    ordersState: UiState<List<Order>> = UiState.Success(emptyList()),
    cart: CartState,
    favStores: List<String>,
    pureVegOnly: Boolean,
    demoMode: Boolean,
    isSeeding: Boolean,
    onToggleVeg: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDeals: () -> Unit,
    onOpenFavorites: () -> Unit = {},
    onOpenOrder: (String) -> Unit = {},
    onOpenSubcategory: (Vertical, String) -> Unit,
    onOpenCatalogMode: (Vertical, String) -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenItemDetail: (Store, StoreItem) -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onSwitchVertical: (Vertical) -> Unit,
    onSeedDemo: () -> Unit,
    onRetry: () -> Unit,
    categories: List<CategoryItem> = emptyList(),
    onOpenBanner: ((Banner) -> Unit)? = null,
    showBanners: Boolean = true
) {
    val accent = LocalQuickiAccent.current
    var kitchenFilter by remember { mutableStateOf("ALL") }

    // STRICT RULE: Never display closed stores or any of their dishes/products on Home.
    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    val openFoodStores = remember(storesList) {
        storesList.filter { it.open && it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
    }
    val openFoodStoreIds = remember(openFoodStores) {
        openFoodStores.map { it.id }.toSet()
    }
    val storeMap = remember(openFoodStores) {
        openFoodStores.associateBy { it.id }
    }

    val foodStores = remember(openFoodStores, pureVegOnly) {
        openFoodStores.filter { !pureVegOnly || it.vegOnly }
    }
    val popularStores = remember(foodStores) {
        foodStores.sortedWith(
            compareByDescending<Store> { it.rating }
                .thenBy { if (it.etaMinutes > 0L) it.etaMinutes else Long.MAX_VALUE }
        )
    }
    val fastestStores = remember(foodStores) {
        foodStores.filter { it.etaMinutes > 0L }.sortedBy { it.etaMinutes }.take(8)
    }
    val favoriteFoodStores = remember(foodStores, favStores) {
        foodStores.filter { it.id in favStores }
    }
    val filteredKitchens = remember(foodStores, kitchenFilter) {
        when (kitchenFilter) {
            "FAST" -> foodStores.filter { it.etaMinutes > 0L }.sortedBy { it.etaMinutes }
            "RATED" -> foodStores.filter { it.rating > 0.0 }.sortedByDescending { it.rating }
            "VEG" -> foodStores.filter { it.vegOnly }
            else -> foodStores
        }
    }
    val recommendedColumns = remember(filteredKitchens, kitchenFilter) {
        val sorted = if (kitchenFilter == "ALL") {
            filteredKitchens.sortedWith(
                compareByDescending<Store> { it.rating }
                    .thenBy { if (it.etaMinutes > 0L) it.etaMinutes else Long.MAX_VALUE }
            )
        } else {
            filteredKitchens
        }
        sorted.take(12).chunked(2)
    }

    val allItems = (allItemsState as? UiState.Success)?.data.orEmpty()
    val foodItems = remember(allItems, openFoodStoreIds, pureVegOnly) {
        allItems
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
            .filter { it.storeId in openFoodStoreIds }
            .filter { !pureVegOnly || it.veg }
    }
    val popularDishes = remember(foodItems) {
        val recommended = foodItems.filter { it.recommended }
        (if (recommended.isNotEmpty()) recommended else foodItems).take(12)
    }
    val vegFavorites = remember(allItems, openFoodStoreIds, pureVegOnly) {
        if (pureVegOnly) emptyList()
        else allItems
            .filter {
                it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) &&
                    it.storeId in openFoodStoreIds &&
                    it.veg
            }
            .sortedByDescending { it.recommended }
            .take(10)
    }

    val activeFoodOrder = remember(ordersState) {
        (ordersState as? UiState.Success)?.data.orEmpty()
            .firstOrNull { safeEnum(it.status, OrderStatus.PLACED).active }
    }
    val recentOrderedStores = remember(ordersState, storeMap) {
        (ordersState as? UiState.Success)?.data.orEmpty()
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
            .mapNotNull { order -> storeMap[order.storeId]?.let { order to it } }
            .distinctBy { it.second.id }
            .take(6)
    }
    val cartQtyByItemId = remember(cart.items) {
        cart.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // 0. Live Active Order Banner (shown whenever an order is in progress)
        if (activeFoodOrder != null) {
            item(key = "active_order_banner", contentType = "active_order") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(top = 10.dp, bottom = 6.dp)
                ) {
                    ActiveOrderMiniBanner(
                        order = activeFoodOrder,
                        onClick = { onOpenOrder(activeFoodOrder.id) },
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)
                    )
                }
            }
        }

        // 1. Editorial Dark-to-Warm Promo Banner Carousel (hidden when shown inside animated hero header)
        if (showBanners) {
        item(key = "food_banners", contentType = "banners") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(top = 10.dp, bottom = 14.dp)
            ) {
                when (bannersState) {
                    is UiState.Loading -> Box(Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)) {
                        ShimmerBox(
                            Modifier
                                .fillMaxWidth()
                                .height(148.dp),
                            cornerRadius = QuickiRadius.card
                        )
                    }
                    else -> {
                        val rawBanners = (bannersState as? UiState.Success)?.data.orEmpty()
                        val orderedBanners = remember(rawBanners) {
                            rawBanners
                                .filter { it.title.isNotBlank() || !it.imageUrl.isNullOrBlank() }
                                .sortedByDescending { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
                        }
                        if (orderedBanners.isNotEmpty()) {
                            val pagerState = rememberPagerState(pageCount = { orderedBanners.size })
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                HorizontalPager(
                                    state = pagerState,
                                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                                    pageSpacing = 12.dp
                                ) { idx ->
                                    val b = orderedBanners[idx]
                                    val accentColor = when (b.vertical.uppercase()) {
                                        "GROCERY" -> GroceryPrimary
                                        "SERVICES" -> ServicesPrimary
                                        else -> FoodPrimary
                                    }
                                    EditorialPromoBannerCard(
                                        headline = b.title,
                                        subtitle = listOfNotNull(
                                            b.subtitle.takeIf { it.isNotBlank() },
                                            b.couponCode?.takeIf { it.isNotBlank() }?.let { "Use code $it" }
                                        ).joinToString(" · "),
                                        ctaLabel = b.ctaLabel.ifBlank { "Order Now" },
                                        imageUrl = b.imageUrl,
                                        accentColor = accentColor,
                                        onClick = {
                                            if (onOpenBanner != null) {
                                                onOpenBanner(b)
                                            } else {
                                                val target = safeEnum(b.vertical, Vertical.FOOD)
                                                when (b.actionType?.uppercase()) {
                                                    "COUPON", "DEALS" -> onOpenDeals()
                                                    "CATEGORY" -> onOpenSubcategory(target, b.actionValue ?: "ALL")
                                                    "VERTICAL" -> onSwitchVertical(safeEnum(b.actionValue ?: b.vertical, target))
                                                    else -> if (target == Vertical.FOOD) onOpenDeals() else onSwitchVertical(target)
                                                }
                                            }
                                        }
                                    )
                                }
                                if (orderedBanners.size > 1) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(orderedBanners.size) { dotIdx ->
                                            val selected = pagerState.currentPage == dotIdx
                                            Box(
                                                modifier = Modifier
                                                    .height(5.dp)
                                                    .width(if (selected) 20.dp else 6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) FoodPrimary else accent.divider)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // 2. Single-row Horizontal Photo Category Strip with active bottom indicator (reference layout)
        item(key = "food_cats_row", contentType = "cats_row") {
            val liveFoodCats = remember(categories, foodItems) {
                val fromTable = categories.filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
                if (fromTable.isNotEmpty()) {
                    fromTable
                } else {
                    foodItems
                        .filter { it.category.isNotBlank() }
                        .groupBy { it.category.trim().lowercase() }
                        .entries
                        .mapIndexed { idx, (slug, items) ->
                            val first = items.first()
                            CategoryItem(
                                id = "item_cat_$slug",
                                name = first.category.trim(),
                                slug = slug,
                                vertical = Vertical.FOOD.name,
                                imageUrl = first.imageUrl,
                                imageKey = first.imageKey,
                                sortOrder = idx.toLong()
                            )
                        }
                }
            }
            if (liveFoodCats.isNotEmpty()) {
                val allPreview = remember(liveFoodCats) { liveFoodCats.firstOrNull() }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(top = 10.dp, bottom = 6.dp)
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "cat_all") {
                            ScreenshotCategoryStripTile(
                                label = "All",
                                imageKey = allPreview?.imageKey,
                                imageUrl = allPreview?.imageUrl,
                                isSelected = kitchenFilter == "ALL" && !pureVegOnly,
                                onClick = {
                                    kitchenFilter = "ALL"
                                    if (pureVegOnly) onToggleVeg()
                                },
                                modifier = Modifier.testTag("home_subcat_all")
                            )
                        }
                        items(liveFoodCats, key = { "cat_${it.id}" }) { cat ->
                            ScreenshotCategoryStripTile(
                                label = cat.name,
                                imageKey = cat.imageKey,
                                imageUrl = cat.imageUrl,
                                isSelected = false,
                                onClick = { onOpenSubcategory(Vertical.FOOD, cat.name) },
                                modifier = Modifier.testTag("home_subcat_${cat.id}")
                            )
                        }
                        item(key = "cat_more") {
                            ScreenshotCategoryStripTile(
                                label = "More",
                                imageKey = null,
                                iconOverride = Icons.Filled.GridView,
                                isSelected = false,
                                onClick = { onOpenSubcategory(Vertical.FOOD, "ALL") },
                                modifier = Modifier.testTag("home_subcat_more")
                            )
                        }
                    }
                }
            }
        }

        // 2b. Crisp Horizontal Filter Pill Strip (only real backend-supported store filters)
        if (openFoodStores.isNotEmpty()) {
            item(key = "food_quick_filters", contentType = "filter_strip") {
                val hasEta = remember(openFoodStores) { openFoodStores.any { it.etaMinutes > 0L } }
                val hasRating = remember(openFoodStores) { openFoodStores.any { it.rating > 0.0 } }
                val hasVeg = remember(openFoodStores) { openFoodStores.any { it.vegOnly } }
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(top = 6.dp, bottom = 10.dp),
                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "qf_all") {
                        ScreenshotFilterPill(
                            label = "All",
                            icon = Icons.Filled.Tune,
                            iconTint = accent.textPrimary,
                            selected = kitchenFilter == "ALL" && !pureVegOnly,
                            onClick = {
                                kitchenFilter = "ALL"
                                if (pureVegOnly) onToggleVeg()
                            },
                            modifier = Modifier.testTag("home_filter_all")
                        )
                    }
                    if (hasEta) {
                        item(key = "qf_fast") {
                            ScreenshotFilterPill(
                                label = "Near & Fast",
                                icon = Icons.Filled.Bolt,
                                iconTint = Color(0xFF16A34A),
                                selected = kitchenFilter == "FAST",
                                onClick = { kitchenFilter = if (kitchenFilter == "FAST") "ALL" else "FAST" },
                                modifier = Modifier.testTag("home_filter_fast")
                            )
                        }
                    }
                    if (hasRating) {
                        item(key = "qf_rated") {
                            ScreenshotFilterPill(
                                label = "Top Rated",
                                icon = Icons.Filled.Star,
                                iconTint = DealAmber,
                                selected = kitchenFilter == "RATED",
                                onClick = { kitchenFilter = if (kitchenFilter == "RATED") "ALL" else "RATED" },
                                modifier = Modifier.testTag("home_filter_rated")
                            )
                        }
                    }
                    if (hasVeg) {
                        item(key = "qf_veg") {
                            ScreenshotFilterPill(
                                label = "Pure Veg",
                                icon = Icons.Filled.Eco,
                                iconTint = Color(0xFF16A34A),
                                selected = pureVegOnly,
                                onClick = onToggleVeg,
                                modifier = Modifier.testTag("home_filter_veg")
                            )
                        }
                    }
                }
            }
        }

        // 3. "RECOMMENDED FOR YOU" — Horizontal 2-Row Compact Store Grid (matching reference screenshot)
        when (storesState) {
            is UiState.Loading -> item(key = "food_loading", contentType = "skeleton") {
                Column(modifier = Modifier.fillMaxWidth().background(Color.White).padding(vertical = 14.dp)) {
                    HomeLoadingSkeleton()
                }
            }
            is UiState.Error -> item(key = "food_error", contentType = "error") {
                Column(modifier = Modifier.fillMaxWidth().background(Color.White).padding(vertical = 14.dp)) {
                    ErrorStateView(storesState.message, onRetry)
                }
            }
            is UiState.Success -> {
                if (foodStores.isEmpty()) {
                    item(key = "food_seed", contentType = "seed") {
                        Column(modifier = Modifier.fillMaxWidth().background(Color.White).padding(vertical = 14.dp)) {
                            SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo)
                        }
                    }
                } else {
                    item(key = "header_top_restaurants", contentType = "section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp, top = 8.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECOMMENDED FOR YOU",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    letterSpacing = 1.4.sp
                                ),
                                color = Color(0xFF6B7280)
                            )
                            TextButton(
                                onClick = { onOpenCatalogMode(Vertical.FOOD, "STORES") },
                                modifier = Modifier.testTag("home_top_restaurants_see_all")
                            ) {
                                Text(
                                    text = "See All",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FoodPrimary
                                )
                            }
                        }
                    }
                    item(key = "food_top_carousel", contentType = "store_carousel") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(bottom = 18.dp)
                        ) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(recommendedColumns.size, key = { "rec_col_$it" }) { colIdx ->
                                    val pair = recommendedColumns[colIdx]
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        pair.forEach { store ->
                                            RecommendedGridStoreCard(
                                                store = store,
                                                isFavorite = store.id in favStores,
                                                onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                                onClick = { onOpenStore(store) },
                                                modifier = Modifier.testTag("store_card_${store.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. "Picks For You" on soft slate tint
        if (popularDishes.isNotEmpty()) {
            item(key = "food_popular_dishes", contentType = "dish_carousel") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF6F7FB))
                        .padding(vertical = 16.dp)
                ) {
                    SectionHeaderRow(
                        title = "Picks For You",
                        actionLabel = "See All",
                        onAction = { onOpenCatalogMode(Vertical.FOOD, "BESTSELLERS") }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(popularDishes, key = { "pop_${it.storeId}_${it.id}" }, contentType = { "dish_card" }) { item ->
                            val store = storeMap[item.storeId]
                            val qty = cartQtyByItemId[item.id] ?: 0
                            PopularDishPhotoCard(
                                item = item,
                                storeName = store?.name.orEmpty(),
                                qtyInCart = qty,
                                onOpenDetail = { if (store != null) onOpenItemDetail(store, item) },
                                onAdd = {
                                    if (store != null) {
                                        if (item.addOns.isNotEmpty()) onOpenItemDetail(store, item)
                                        else onAddItem(store, item, emptyList(), 1)
                                    }
                                },
                                onDecrement = { onDecrementItem(item.id) }
                            )
                        }
                    }
                }
            }
        }

        // 5. "Your Favourites" on warm rose blush tint
        if (favoriteFoodStores.isNotEmpty()) {
            item(key = "section_saved_kitchens", contentType = "saved_kitchens") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF3F1))
                        .padding(vertical = 16.dp)
                ) {
                    SectionHeaderRow(
                        title = "Your Favourites",
                        icon = Icons.Filled.Favorite,
                        iconTint = accent.danger,
                        actionLabel = "See All",
                        onAction = onOpenFavorites
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(favoriteFoodStores, key = { "fav_${it.id}" }, contentType = { "fast_card" }) { store ->
                            FastDeliveryStoreCard(
                                store = store,
                                onClick = { onOpenStore(store) }
                            )
                        }
                    }
                }
            }
        }

        // 6. "Order Again" on subtle lavender mist
        if (recentOrderedStores.isNotEmpty()) {
            item(key = "section_order_again", contentType = "order_again") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF6F4FE))
                        .padding(vertical = 16.dp)
                ) {
                    SectionHeaderRow(title = "Order Again", icon = Icons.Filled.History)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentOrderedStores, key = { "reorder_${it.second.id}" }, contentType = { "reorder_card" }) { (order, store) ->
                            OrderAgainCard(
                                store = store,
                                lastOrderItemsCount = order.items.sumOf { it.quantity }.toInt(),
                                onClick = { onOpenStore(store) }
                            )
                        }
                    }
                }
            }
        }

        // 7. "Fast Delivery" on warm golden-cream tint
        if (fastestStores.isNotEmpty()) {
            item(key = "section_fast_delivery", contentType = "fast_delivery") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFF9EC))
                        .padding(vertical = 16.dp)
                ) {
                    SectionHeaderRow(
                        title = "Fast Delivery",
                        icon = Icons.Filled.Bolt
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(fastestStores, key = { "fast_${it.id}" }, contentType = { "fast_card" }) { store ->
                            FastDeliveryStoreCard(
                                store = store,
                                onClick = { onOpenStore(store) }
                            )
                        }
                    }
                }
            }
        }

        // 8. "Vegetarian" dishes on fresh mint tint
        if (vegFavorites.isNotEmpty()) {
            item(key = "section_veg_favorites", contentType = "dish_carousel") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF1FBF5))
                        .padding(vertical = 16.dp)
                ) {
                    SectionHeaderRow(
                        title = "Vegetarian",
                        icon = Icons.Filled.Eco,
                        iconTint = accent.success
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(vegFavorites, key = { "veg_${it.storeId}_${it.id}" }, contentType = { "dish_card" }) { item ->
                            val store = storeMap[item.storeId]
                            val qty = cartQtyByItemId[item.id] ?: 0
                            PopularDishPhotoCard(
                                item = item,
                                storeName = store?.name.orEmpty(),
                                qtyInCart = qty,
                                onOpenDetail = { if (store != null) onOpenItemDetail(store, item) },
                                onAdd = {
                                    if (store != null) {
                                        if (item.addOns.isNotEmpty()) onOpenItemDetail(store, item)
                                        else onAddItem(store, item, emptyList(), 1)
                                    }
                                },
                                onDecrement = { onDecrementItem(item.id) }
                            )
                        }
                    }
                }
            }
        }

        // 9. "All Restaurants" — crisp Reference 2 card list on soft neutral band
        if (foodStores.isNotEmpty()) {
            item(key = "header_nearby_kitchens", contentType = "section_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF7F8FA))
                        .padding(top = 18.dp, bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Restaurants Nearby",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent.textPrimary
                        )
                        Surface(
                            color = FoodTint,
                            shape = RoundedCornerShape(QuickiRadius.pill)
                        ) {
                            Text(
                                text = "${filteredKitchens.size} open",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FoodPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val filters = listOf(
                        "ALL" to "All",
                        "FAST" to "Fastest",
                        "RATED" to "Top Rated",
                        "VEG" to "Pure Veg"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filters, key = { it.first }, contentType = { "filter_pill" }) { (id, label) ->
                            val active = kitchenFilter == id
                            Surface(
                                onClick = { kitchenFilter = id },
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                color = if (active) FoodPrimary else Color.White,
                                border = if (active) null else BorderStroke(1.dp, accent.divider),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) Color.White else accent.textPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (filteredKitchens.isEmpty()) {
                item(key = "nearby_empty", contentType = "empty_filter") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF7F8FA))
                            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (foodStores.isEmpty()) "We're coming to your area soon!" else "No open kitchens match this filter right now.",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (foodStores.isEmpty()) "We're expanding fast and will be delivering to your city shortly." else "Try removing a filter to see more nearby kitchens.",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent.textMuted
                        )
                        if (foodStores.isNotEmpty()) {
                            TextButton(onClick = { kitchenFilter = "ALL" }) {
                                Text("Show All Kitchens", color = FoodPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(filteredKitchens, key = { "nearby_${it.id}" }, contentType = { "kitchen_row" }) { store ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF7F8FA))
                    ) {
                        NearbyKitchenCard(
                            store = store,
                            isFavorite = store.id in favStores,
                            onToggleFavorite = { onToggleFavoriteStore(store.id) },
                            onClick = { onOpenStore(store) },
                            modifier = Modifier.padding(
                                horizontal = QuickiSpacing.screenHorizontal,
                                vertical = 6.dp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialPromoBannerCard(
    headline: String,
    subtitle: String,
    ctaLabel: String,
    imageUrl: String?,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasImage = !imageUrl.isNullOrBlank()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1D130D), Color(0xFF3A1E0C))
                )
            )
            .clickable(onClick = onClick)
            .testTag("food_showcase_card")
    ) {
        if (hasImage) {
            QuickiShowcaseImage(
                drawableRes = 0,
                imageUrl = imageUrl,
                contentDescription = headline,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFF1D130D),
                            0.44f to Color(0xFF1D130D).copy(alpha = 0.94f),
                            0.72f to Color(0xFF1D130D).copy(alpha = 0.36f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(listOf(FoodGradientStart, FoodGradientEnd))
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth(if (hasImage) 0.66f else 1f)
                .fillMaxHeight()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        lineHeight = 24.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (ctaLabel.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = if (hasImage) accentColor else Color.White
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (hasImage) Color.White else FoodPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenshotCategoryStripTile(
    label: String,
    imageKey: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconOverride: ImageVector? = null,
    imageUrl: String? = null
) {
    val accent = LocalQuickiAccent.current
    val hasRemote = iconOverride == null && !imageUrl.isNullOrBlank()
    val photoRes = remember(imageKey, iconOverride) {
        if (iconOverride == null) photoDrawableForKey(imageKey) else null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(top = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (iconOverride != null) FoodTint else Color(0xFFF9FAFB)),
            contentAlignment = Alignment.Center
        ) {
            if (hasRemote || photoRes != null) {
                QuickiShowcaseImage(
                    drawableRes = photoRes ?: 0,
                    imageUrl = imageUrl,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = iconOverride ?: catalogIconForKey(imageKey),
                    contentDescription = label,
                    tint = FoodPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
            ),
            color = if (isSelected) accent.textPrimary else Color(0xFF4B5563),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (isSelected) FoodPrimary else Color.Transparent)
        )
    }
}

@Composable
private fun ScreenshotFilterPill(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) FoodPrimary else Color.White,
        animationSpec = tween(200),
        label = "sf_bg_$label"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else Color(0xFF1F2937),
        animationSpec = tween(200),
        label = "sf_fg_$label"
    )
    val border by animateColorAsState(
        targetValue = if (selected) FoodPrimary else Color(0xFFE5E7EB),
        animationSpec = tween(200),
        label = "sf_border_$label"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = if (selected) 2.dp else 0.5.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else iconTint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.5.sp
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecommendedGridStoreCard(
    store: Store,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val photoRes = remember(store.imageKey) { photoDrawableForKey(store.imageKey) }
    Column(
        modifier = modifier
            .width(128.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(FoodTint)
        ) {
            if (!store.imageUrl.isNullOrBlank() || photoRes != null) {
                QuickiShowcaseImage(
                    drawableRes = photoRes ?: 0,
                    imageUrl = store.imageUrl,
                    contentDescription = store.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            // Subtle top & bottom gradient scrims for legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.4f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.22f)
                        )
                    )
            )
            // Top-left dark offer badge (ONLY when backend provides offerBadge)
            if (!store.offerBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xDF111827),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = store.offerBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 11.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            // Top-right favorite toggle (accessible 48dp touch area via minimumInteractiveComponentSize on inner target)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleFavorite)
                    .padding(6.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.36f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove ${store.name} from favourites" else "Save ${store.name}",
                        tint = if (isFavorite) Color(0xFFFF6B6B) else Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            // Bottom-left green rating pill overlapping photo edge
            if (store.rating > 0.0) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1B7F37),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", store.rating),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = store.name,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = accent.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (store.etaMinutes > 0L) {
            Spacer(Modifier.height(1.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (store.etaMinutes <= 18L) "Near & Fast" else "${store.etaMinutes} mins",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color(0xFF15803D),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FoodCategoryCircleTile(
    label: String,
    imageKey: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconOverride: ImageVector? = null,
    imageUrl: String? = null
) {
    val accent = LocalQuickiAccent.current
    val hasRemote = iconOverride == null && !imageUrl.isNullOrBlank()
    val photoRes = remember(imageKey, iconOverride) {
        if (iconOverride == null) photoDrawableForKey(imageKey) else null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (iconOverride != null) FoodTint else Color.White,
            shadowElevation = if (iconOverride != null) 0.dp else 2.dp,
            border = BorderStroke(1.dp, if (iconOverride != null) FoodPrimary.copy(alpha = 0.25f) else accent.divider),
            modifier = Modifier.size(66.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(FoodTint),
                contentAlignment = Alignment.Center
            ) {
                if (hasRemote || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = imageUrl,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = iconOverride ?: catalogIconForKey(imageKey),
                        contentDescription = label,
                        tint = FoodPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (iconOverride != null) FontWeight.Bold else FontWeight.SemiBold,
                lineHeight = 14.sp
            ),
            color = if (iconOverride != null) FoodPrimary else accent.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompactPopularRestaurantCard(
    store: Store,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val photoRes = remember(store.imageKey) { photoDrawableForKey(store.imageKey) }
    val reviewLabel = when {
        store.reviewCount >= 1000L -> "${store.reviewCount / 1000}k+"
        store.reviewCount > 0L -> "${store.reviewCount}"
        else -> ""
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = modifier
            .width(168.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(FoodTint)
            ) {
                if (!store.imageUrl.isNullOrBlank() || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = store.imageUrl,
                        contentDescription = store.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (!store.offerBadge.isNullOrBlank()) {
                    OfferPill(
                        text = store.offerBadge,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    )
                }
                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove ${store.name} from favourites" else "Save ${store.name}",
                            tint = if (isFavorite) accent.danger else Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (store.vegOnly) {
                        VegIndicator(veg = true, size = 11.dp)
                    }
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (store.cuisineOrCategory.isNotBlank()) {
                    Text(
                        text = store.cuisineOrCategory,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (store.rating > 0.0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = DealAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (reviewLabel.isNotBlank()) {
                                    "${String.format("%.1f", store.rating)} ($reviewLabel)"
                                } else {
                                    String.format("%.1f", store.rating)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent.textPrimary,
                                maxLines = 1
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    if (store.etaMinutes > 0L) {
                        Text(
                            text = "${store.etaMinutes} min",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = FoodPrimary,
                            maxLines = 1
                        )
                    }
                }
                if (store.costForTwo > 0L) {
                    Text(
                        text = "${formatRupees(store.costForTwo)} for two",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveOrderMiniBanner(
    order: Order,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val status = safeEnum(order.status, OrderStatus.PLACED)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF161616),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_active_order_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = FoodPrimary,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.DeliveryDining,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen)
                    )
                    Text(
                        text = "${status.label} · ${order.etaMinutes}m ETA",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${order.storeName} · OTP ${order.deliveryOtp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(QuickiRadius.pill),
                color = accent.primary
            ) {
                Text(
                    text = "Track",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = FoodPrimary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String? = null
) {
    val accent = LocalQuickiAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = FoodPrimary
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = FoodPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun OrderAgainCard(
    store: Store,
    lastOrderItemsCount: Int,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(store.imageKey)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(216.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FoodTint)
            ) {
                if (!store.imageUrl.isNullOrBlank() || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = store.imageUrl,
                        contentDescription = store.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = store.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    "$lastOrderItemsCount items",
                    store.etaMinutes.takeIf { it > 0L }?.let { "$it min" }
                ).joinToString(" · ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Reorder →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = FoodPrimary
                )
            }
        }
    }
}

@Composable
private fun FastDeliveryStoreCard(
    store: Store,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(store.imageKey)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .background(FoodTint)
            ) {
                if (!store.imageUrl.isNullOrBlank() || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = store.imageUrl,
                        contentDescription = store.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (store.etaMinutes > 0L) {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(12.dp))
                            Text(
                                text = "${store.etaMinutes} min",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent.textPrimary
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = store.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOfNotNull(
                    store.rating.takeIf { it > 0.0 }?.let { "${String.format("%.1f", it)}★" },
                    store.cuisineOrCategory.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Reference 2-inspired clean white restaurant card with square photo on left,
 * details in center, green rating pill on top-right, and favorite heart on bottom-right.
 */
@Composable
private fun NearbyKitchenCard(
    store: Store,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(store.imageKey)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accent.divider),
        shadowElevation = 0.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("nearby_store_row_${store.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FoodTint)
            ) {
                if (!store.imageUrl.isNullOrBlank() || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = store.imageUrl,
                        contentDescription = store.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (!store.offerBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))
                                )
                            )
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = store.offerBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (store.vegOnly) {
                        VegIndicator(veg = true, size = 12.dp)
                    }
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (store.cuisineOrCategory.isNotBlank()) {
                    Text(
                        text = store.cuisineOrCategory,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val etaParts = listOfNotNull(
                    store.etaMinutes.takeIf { it > 0L }?.let { "$it min" },
                    store.distanceKm.takeIf { it > 0.0 }?.let { "${String.format("%.1f", it)} km" }
                ).joinToString(" · ")
                if (etaParts.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = null,
                            tint = accent.textMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = etaParts,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = accent.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (store.costForTwo > 0L) {
                    Text(
                        text = "${formatRupees(store.costForTwo)} for two",
                        style = MaterialTheme.typography.labelSmall,
                        color = FoodPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.height(80.dp)
            ) {
                if (store.rating > 0.0) {
                    Surface(
                        color = SuccessGreen,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = String.format("%.1f", store.rating),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(1.dp))
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove ${store.name} from favourites" else "Save ${store.name}",
                        tint = if (isFavorite) accent.danger else accent.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PopularDishPhotoCard(
    item: StoreItem,
    storeName: String,
    qtyInCart: Int,
    onOpenDetail: () -> Unit,
    onAdd: () -> Unit,
    onDecrement: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(item.imageKey)
    val pctOff = if (item.mrp > item.price && item.mrp > 0L) {
        (((item.mrp - item.price) * 100) / item.mrp).toInt()
    } else 0
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.5.dp),
        modifier = Modifier
            .width(158.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("home_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(102.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FoodTint)
            ) {
                if (!item.imageUrl.isNullOrBlank() || photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes ?: 0,
                        imageUrl = item.imageUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Filled.Restaurant,
                            contentDescription = null,
                            tint = FoodPrimary.copy(alpha = 0.5f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    VegIndicator(veg = item.veg, size = 13.dp)
                }

                if (item.rating > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(QuickiRadius.pill),
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(10.dp))
                            Text(
                                text = String.format("%.1f", item.rating),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = accent.textPrimary
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = accent.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (storeName.isNotBlank()) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = formatRupees(item.price),
                        style = PriceTextStyle.copy(
                            fontSize = 14.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accent.textPrimary
                    )
                    if (item.mrp > item.price) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = formatRupees(item.mrp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = accent.textMuted
                            )
                            if (pctOff >= 10) {
                                Text(
                                    text = "$pctOff% off",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = SuccessGreen
                                )
                            }
                        }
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
