package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.formatRupees
import com.example.core.safeEnum
import com.example.data.model.Banner
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.Order
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.Vertical
import com.example.data.seed.QuickiSeedData
import com.example.ui.components.AddButton
import com.example.ui.components.CategoryCircle
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.QtyStepper
import com.example.ui.components.QuickiSearchBar
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.RestaurantCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.VegIndicator
import com.example.ui.components.photoDrawableForKey
import com.example.ui.theme.FoodGradientEnd
import com.example.ui.theme.FoodGradientStart
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing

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
    onOpenSubcategory: (Vertical, String) -> Unit,
    onOpenCatalogMode: (Vertical, String) -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenItemDetail: (Store, StoreItem) -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onSwitchVertical: (Vertical) -> Unit,
    onSeedDemo: () -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var kitchenFilter by remember { mutableStateOf("ALL") }

    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    val foodStores = remember(storesList, pureVegOnly) {
        storesList
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
            .filter { !pureVegOnly || it.vegOnly }
    }
    val fastestStores = remember(foodStores) {
        foodStores.sortedBy { it.etaMinutes }.take(6)
    }
    val filteredKitchens = remember(foodStores, kitchenFilter) {
        when (kitchenFilter) {
            "FAST" -> foodStores.filter { it.etaMinutes <= 30 }.sortedBy { it.etaMinutes }
            "RATED" -> foodStores.filter { it.rating >= 4.3 }.sortedByDescending { it.rating }
            "VEG" -> foodStores.filter { it.vegOnly }
            "OFFERS" -> foodStores.filter { !it.offerBadge.isNullOrBlank() }
            else -> foodStores
        }
    }
    val storeMap = remember(storesList) { storesList.associateBy { it.id } }
    val allItems = (allItemsState as? UiState.Success)?.data.orEmpty()
    val foodItems = remember(allItems, pureVegOnly) {
        allItems
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
            .filter { !pureVegOnly || it.veg }
    }
    val popularDishes = remember(foodItems) {
        val recommended = foodItems.filter { it.recommended }
        (if (recommended.isNotEmpty()) recommended else foodItems).take(10)
    }
    val budgetDishes = remember(foodItems) {
        foodItems.filter { it.price <= 199L }.sortedBy { it.price }.take(10)
    }
    val vegFavorites = remember(allItems, pureVegOnly) {
        if (pureVegOnly) emptyList()
        else allItems
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) && it.veg }
            .sortedByDescending { it.recommended }
            .take(10)
    }
    val couponsList = remember(couponsState) {
        (couponsState as? UiState.Success)?.data.orEmpty()
    }
    val primaryCoupon = couponsList.firstOrNull()
    val recentOrderedStores = remember(ordersState, storeMap) {
        (ordersState as? UiState.Success)?.data.orEmpty()
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
            .mapNotNull { order -> storeMap[order.storeId]?.let { order to it } }
            .distinctBy { it.second.id }
            .take(6)
    }
    val foodGradient = remember { Brush.horizontalGradient(listOf(FoodGradientStart, FoodGradientEnd)) }
    val groceryGradient = remember { Brush.horizontalGradient(listOf(Color(0xFF19A957), Color(0xFF0C6E36))) }
    val servicesGradient = remember { Brush.horizontalGradient(listOf(Color(0xFF6366F1), Color(0xFF3730A3))) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // 1. Grey borderless search bar with inline Veg toggle
        item {
            QuickiSearchBar(
                query = "",
                onQueryChange = {},
                placeholder = "Search for restaurants, cuisines...",
                onClickInsteadOfEdit = onOpenSearch,
                showVegToggle = true,
                vegOnly = pureVegOnly,
                onToggleVeg = onToggleVeg,
                testTag = "home_search_bar",
                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 8.dp)
            )
        }

        // 2. Crisp orange gradient Offer Carousel with food cutout bleeding off right edge
        item {
            Spacer(Modifier.height(6.dp))
            when (bannersState) {
                is UiState.Loading -> Box(Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)) {
                    ShimmerBox(Modifier.fillMaxWidth().height(152.dp), cornerRadius = QuickiRadius.card)
                }
                else -> {
                    val rawBanners = (bannersState as? UiState.Success)?.data.orEmpty()
                    val orderedBanners = remember(rawBanners) {
                        rawBanners.sortedByDescending { it.vertical == Vertical.FOOD.name }
                    }
                    if (orderedBanners.isEmpty()) {
                        FoodGradientOfferCard(
                            headline = if (primaryCoupon != null) primaryCoupon.title else "Flat ₹100 OFF",
                            subtitle = if (primaryCoupon != null) "Use code ${primaryCoupon.code} on your order" else "Use code FIRST100 on your first order",
                            ctaLabel = "Order Now",
                            imageRes = R.drawable.img_onboard_biryani_bowl,
                            onClick = onOpenDeals,
                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal)
                        )
                    } else {
                        val pagerState = rememberPagerState(pageCount = { orderedBanners.size })
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                            pageSpacing = 12.dp
                        ) { idx ->
                            val b = orderedBanners[idx]
                            val artRes = when (b.vertical.uppercase()) {
                                "GROCERY" -> R.drawable.img_onboard_grocery_bowl
                                "SERVICES" -> R.drawable.img_onboard_services_kit
                                else -> R.drawable.img_onboard_biryani_bowl
                            }
                            val bgBrush = when (b.vertical.uppercase()) {
                                "GROCERY" -> groceryGradient
                                "SERVICES" -> servicesGradient
                                else -> foodGradient
                            }
                            FoodGradientOfferCard(
                                headline = b.title,
                                subtitle = if (!b.couponCode.isNullOrBlank()) "${b.subtitle} · ${b.couponCode}" else b.subtitle,
                                ctaLabel = b.ctaLabel.ifBlank { "Order Now" },
                                imageRes = artRes,
                                brush = bgBrush,
                                onClick = {
                                    val target = safeEnum(b.vertical, Vertical.FOOD)
                                    if (target == Vertical.FOOD) onOpenDeals() else onSwitchVertical(target)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Circular categories row: Biryani, North Indian, South Indian, Chai, More
        item {
            Spacer(Modifier.height(18.dp))
            val topSubs = remember { QuickiSeedData.foodSubcategories.take(4) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(topSubs, key = { it.id }) { sub ->
                    val shortLabel = when {
                        sub.label.contains("Chai", ignoreCase = true) -> "Chai"
                        else -> sub.label
                    }
                    CategoryCircle(
                        label = shortLabel,
                        imageKey = sub.imageKey,
                        onClick = { onOpenSubcategory(Vertical.FOOD, sub.label) },
                        modifier = Modifier.testTag("home_subcat_${sub.id}")
                    )
                }
                item {
                    CategoryCircle(
                        label = "More",
                        imageKey = null,
                        iconOverride = Icons.Filled.GridView,
                        onClick = {
                            onOpenSubcategory(Vertical.FOOD, "ALL")
                        },
                        modifier = Modifier.testTag("home_subcat_more")
                    )
                }
            }
        }

        // 4. "Top Restaurants" + See All → horizontal dark photo RestaurantCards
        item(key = "header_top_restaurants", contentType = "section_header") {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Top Restaurants",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.textPrimary
                )
                TextButton(
                    onClick = { onOpenCatalogMode(Vertical.FOOD, "STORES") },
                    modifier = Modifier.testTag("home_top_restaurants_see_all")
                ) {
                    Text("See All", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FoodPrimary)
                    Spacer(Modifier.width(2.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }

        when (storesState) {
            is UiState.Loading -> item { ListLoadingSkeleton(2) }
            is UiState.Error -> item { ErrorStateView(storesState.message, onRetry) }
            is UiState.Success -> {
                if (foodStores.isEmpty()) {
                    item { SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo) }
                } else {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(foodStores, key = { "top_${it.id}" }) { store ->
                                val ratingCountStr = if (store.reviewCount >= 1000L) {
                                    "${store.reviewCount / 1000}k+"
                                } else if (store.reviewCount > 0L) {
                                    "${store.reviewCount}"
                                } else ""
                                RestaurantCard(
                                    name = store.name,
                                    imageKey = store.imageKey,
                                    rating = store.rating,
                                    ratingCountLabel = ratingCountStr,
                                    etaLabel = "${store.etaMinutes} min",
                                    isFavorite = store.id in favStores,
                                    offerBadge = store.offerBadge,
                                    subtitle = store.cuisineOrCategory,
                                    onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                    onClick = { onOpenStore(store) },
                                    testTag = "store_card_${store.id}",
                                    modifier = Modifier
                                        .width(276.dp)
                                        .height(168.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. "Popular Dishes" horizontal photo cards with price and AddButton
        if (popularDishes.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Popular Dishes",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent.textPrimary
                    )
                    TextButton(onClick = { onOpenCatalogMode(Vertical.FOOD, "BESTSELLERS") }) {
                        Text("See All", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FoodPrimary)
                        Spacer(Modifier.width(2.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(14.dp))
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(popularDishes, key = { "pop_${it.storeId}_${it.id}" }) { item ->
                        val store = storeMap[item.storeId]
                        val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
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

        // 5b. "Order Again" dynamic section when user has past orders
        if (recentOrderedStores.isNotEmpty()) {
            item(key = "section_order_again", contentType = "order_again") {
                Spacer(Modifier.height(20.dp))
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

        // 5c. "Fast Delivery" quickest kitchens carousel
        if (fastestStores.isNotEmpty()) {
            item(key = "section_fast_delivery", contentType = "fast_delivery") {
                Spacer(Modifier.height(20.dp))
                SectionHeaderRow(
                    title = "Fast Delivery",
                    subtitle = "Hot meals at your door in ~25 mins",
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

        // 5d. "Under ₹199 · Value Picks" horizontal dish cards
        if (budgetDishes.isNotEmpty()) {
            item(key = "section_budget_picks", contentType = "dish_carousel") {
                Spacer(Modifier.height(20.dp))
                SectionHeaderRow(
                    title = "Value Picks Under ₹199",
                    actionLabel = "See All",
                    onAction = { onOpenCatalogMode(Vertical.FOOD, "BESTSELLERS") }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(budgetDishes, key = { "budget_${it.storeId}_${it.id}" }, contentType = { "dish_card" }) { item ->
                        val store = storeMap[item.storeId]
                        val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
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

        // 5e. "Exclusive Deals & Coupons" live strip
        if (couponsList.isNotEmpty()) {
            item(key = "section_coupons_strip", contentType = "coupons_strip") {
                Spacer(Modifier.height(20.dp))
                SectionHeaderRow(
                    title = "Deals For You",
                    actionLabel = "All Offers",
                    icon = Icons.Filled.LocalOffer,
                    onAction = onOpenDeals
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(couponsList, key = { "cpn_${it.code}" }, contentType = { "coupon_chip" }) { cpn ->
                        HomeCouponMiniCard(coupon = cpn, onClick = onOpenDeals)
                    }
                }
            }
        }

        // 5f. "Pure Veg Favorites" horizontal dish cards
        if (vegFavorites.isNotEmpty()) {
            item(key = "section_veg_favorites", contentType = "dish_carousel") {
                Spacer(Modifier.height(20.dp))
                SectionHeaderRow(
                    title = "Pure Veg Favorites",
                    icon = Icons.Filled.Eco,
                    iconTint = accent.success
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(vegFavorites, key = { "veg_${it.storeId}_${it.id}" }, contentType = { "dish_card" }) { item ->
                        val store = storeMap[item.storeId]
                        val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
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

        // 6. "Nearby Kitchens" with interactive filter pills & clean divider rows
        if (foodStores.isNotEmpty()) {
            item(key = "header_nearby_kitchens", contentType = "section_header") {
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All Kitchens Nearby",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent.textPrimary
                    )
                    Text(
                        text = "${filteredKitchens.size} open",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.textMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                val filters = listOf(
                    "ALL" to "All",
                    "FAST" to "Under 30m",
                    "RATED" to "Top Rated",
                    "VEG" to "Pure Veg",
                    "OFFERS" to "Great Offers"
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
                            color = if (active) FoodPrimary else accent.surfaceSoft,
                            border = if (active) null else BorderStroke(1.dp, accent.divider),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) Color.White else accent.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            if (filteredKitchens.isEmpty()) {
                item(key = "nearby_empty", contentType = "empty_filter") {
                    Text(
                        text = "No kitchens match this filter right now. Try switching back to All.",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted,
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 18.dp)
                    )
                }
            } else {
                items(filteredKitchens, key = { "nearby_${it.id}" }, contentType = { "kitchen_row" }) { store ->
                    NearbyKitchenListRow(
                        store = store,
                        isFavorite = store.id in favStores,
                        onToggleFavorite = { onToggleFavoriteStore(store.id) },
                        onClick = { onOpenStore(store) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    iconTint: Color = FoodPrimary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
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
                    style = MaterialTheme.typography.titleMedium,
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
            TextButton(onClick = onAction) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = FoodPrimary
                )
                Spacer(Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(14.dp))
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
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(216.dp)
            .clip(RoundedCornerShape(QuickiRadius.card))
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
                    .background(accent.tint)
            ) {
                if (photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes,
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
                Text(
                    text = "$lastOrderItemsCount items · ${store.etaMinutes} min",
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
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(QuickiRadius.card))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .background(accent.tint)
            ) {
                if (photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes,
                        contentDescription = store.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    shape = RoundedCornerShape(QuickiRadius.pill),
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = FoodPrimary, modifier = Modifier.size(12.dp))
                        Text(
                            text = "${store.etaMinutes} min",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent.textPrimary
                        )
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
                Text(
                    text = "${String.format("%.1f", store.rating)}★ · ${store.cuisineOrCategory}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeCouponMiniCard(
    coupon: Coupon,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = FoodTint,
        border = BorderStroke(1.dp, FoodPrimary.copy(alpha = 0.30f)),
        modifier = Modifier.width(196.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = FoodPrimary,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = coupon.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Code ${coupon.code}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = FoodPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NearbyKitchenListRow(
    store: Store,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(store.imageKey)
    val reviewLabel = when {
        store.reviewCount >= 1000L -> "${store.reviewCount / 1000}k+"
        store.reviewCount > 0L -> "${store.reviewCount}"
        else -> ""
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("nearby_store_row_${store.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(QuickiRadius.image))
                    .background(accent.tint)
            ) {
                if (photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes,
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
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                )
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = store.offerBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (store.vegOnly) {
                        VegIndicator(veg = true, size = 12.dp)
                    }
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = store.cuisineOrCategory,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = accent.success,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (reviewLabel.isNotBlank()) "${String.format("%.1f", store.rating)} ($reviewLabel)"
                        else String.format("%.1f", store.rating),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary
                    )
                    Text("·", color = accent.textMuted)
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = accent.textMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${store.etaMinutes} min · ${String.format("%.1f", store.distanceKm)} km",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${formatRupees(store.costForTwo)} for two",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove ${store.name} from favourites" else "Save ${store.name}",
                    tint = if (isFavorite) accent.danger else accent.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(
            color = accent.divider,
            modifier = Modifier.padding(start = QuickiSpacing.screenHorizontal + 96.dp, end = QuickiSpacing.screenHorizontal)
        )
    }
}

@Composable
private fun FoodGradientOfferCard(
    headline: String,
    subtitle: String,
    ctaLabel: String,
    imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    brush: Brush = Brush.horizontalGradient(listOf(FoodGradientStart, FoodGradientEnd))
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(QuickiRadius.card))
            .background(brush)
            .clickable(onClick = onClick)
            .testTag("food_showcase_card")
    ) {
        // Food photo bleeding off the right edge like IMAGE 2
        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(164.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 34.dp, y = 4.dp)
        ) {
            QuickiShowcaseImage(
                drawableRes = imageRes,
                contentDescription = headline,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(QuickiRadius.pill),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FoodPrimary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = FoodPrimary,
                        modifier = Modifier.size(13.dp)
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
                    .height(106.dp)
                    .clip(RoundedCornerShape(QuickiRadius.image))
                    .background(accent.tint)
            ) {
                if (photoRes != null) {
                    QuickiShowcaseImage(
                        drawableRes = photoRes,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    VegIndicator(veg = item.veg, size = 13.dp)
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
            if (storeName.isNotBlank()) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.bodySmall,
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
                Text(
                    text = formatRupees(item.price),
                    style = PriceTextStyle,
                    color = accent.textPrimary
                )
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
