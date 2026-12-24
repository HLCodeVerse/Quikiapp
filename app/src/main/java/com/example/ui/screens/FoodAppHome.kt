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
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.Vertical
import com.example.data.seed.QuickiSeedData
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuickiBannerImageCard
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.ShimmerBox
import com.example.ui.components.VegIndicator
import com.example.ui.theme.FoodDark
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent

@Composable
fun FoodAppHome(
    bannersState: UiState<List<Banner>>,
    couponsState: UiState<List<Coupon>>,
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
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
    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    val foodStores = remember(storesList, pureVegOnly) {
        storesList
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
            .filter { !pureVegOnly || it.vegOnly }
    }
    val storeMap = remember(storesList) { storesList.associateBy { it.id } }
    val allItems = (allItemsState as? UiState.Success)?.data.orEmpty()
    val foodItems = remember(allItems, pureVegOnly) {
        allItems
            .filter { it.vertical.equals(Vertical.FOOD.name, ignoreCase = true) }
            .filter { !pureVegOnly || it.veg }
    }
    val minPriceByStore = remember(foodItems) {
        foodItems.groupBy { it.storeId }.mapValues { (_, list) -> list.minOfOrNull { it.price } }
    }
    val avgEta = remember(foodStores) {
        if (foodStores.isEmpty()) 25 else (foodStores.sumOf { it.etaMinutes } / foodStores.size).toInt()
    }
    val trending = remember(foodItems) { foodItems.filter { it.recommended }.take(10) }
    val under199 = remember(foodItems) { foodItems.filter { it.price <= 199L }.sortedBy { it.price }.take(10) }
    val couponCount = (couponsState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Food App Dedicated Search + Veg Toggle + Live KPI Banner
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(colors = listOf(FoodTint, accent.background))
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSearch)
                            .testTag("home_search_bar"),
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, FoodPrimary.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search food", tint = FoodPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Search biryani, dosa, paneer...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (pureVegOnly) GroceryTint else Color.White,
                        border = BorderStroke(1.dp, if (pureVegOnly) GroceryPrimary else accent.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onToggleVeg)
                            .testTag("home_veg_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            VegIndicator(veg = true, size = 12.dp)
                            Text(
                                text = "VEG",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (pureVegOnly) GroceryPrimary else accent.textMuted
                            )
                        }
                    }
                }

                // Live Food Numbers Pill Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FoodKpiBadge(
                        icon = Icons.Filled.Restaurant,
                        label = "${foodStores.size.coerceAtLeast(5)} Kitchens",
                        color = FoodPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    FoodKpiBadge(
                        icon = Icons.Filled.Timer,
                        label = "${avgEta}m Avg ETA",
                        color = Color(0xFF1C1C28),
                        modifier = Modifier.weight(1f)
                    )
                    FoodKpiBadge(
                        icon = Icons.Filled.LocalOffer,
                        label = if (couponCount > 0) "FIRST100" else "₹100 OFF",
                        color = accent.offerText,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenDeals)
                    )
                }
            }
        }

        // Chef's Feast Editorial Split Visual Showcase (Food App Exclusive)
        item {
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF1F1113),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenDeals)
                    .testTag("food_showcase_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(148.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1.15f).padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        OfferPill("CHEF'S FEAST • ₹100 OFF")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Hot Biryanis, Dosas & Thalis",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${foodItems.size.coerceAtLeast(40)} fresh dishes • Use code FIRST100",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(modifier = Modifier.weight(0.95f).fillMaxSize()) {
                        QuickiShowcaseImage(
                            drawableRes = R.drawable.img_food_showcase,
                            contentDescription = "Quicki Food chef platter showcase",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color(0xFF1F1113),
                                        0.35f to Color.Transparent
                                    )
                                )
                        )
                        Surface(
                            color = FoodPrimary,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("4.7", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
            }
        }

        // Food Promotional Banners Carousel
        item {
            Spacer(Modifier.height(12.dp))
            when (bannersState) {
                is UiState.Loading -> Box(Modifier.padding(horizontal = 16.dp)) {
                    ShimmerBox(Modifier.fillMaxWidth().height(156.dp), cornerRadius = 18.dp)
                }
                is UiState.Error -> Unit
                is UiState.Success -> {
                    val orderedBanners = remember(bannersState.data) {
                        bannersState.data.sortedByDescending { it.vertical == Vertical.FOOD.name }
                    }
                    if (orderedBanners.isNotEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { orderedBanners.size })
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp
                        ) { idx ->
                            val b = orderedBanners[idx]
                            QuickiBannerImageCard(
                                imageKey = b.imageKey,
                                badge = b.badge,
                                title = b.title,
                                subtitle = b.subtitle,
                                ctaLabel = b.ctaLabel,
                                onClick = { onSwitchVertical(safeEnum(b.vertical, Vertical.FOOD)) }
                            )
                        }
                    }
                }
            }
        }

        // "What's on your mind?" Cuisine Subcategories with Starting Prices
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("What's on your mind?", style = MaterialTheme.typography.titleMedium)
                val firstSub = QuickiSeedData.foodSubcategories.firstOrNull()?.label ?: "Biryani"
                TextButton(onClick = { onOpenSubcategory(Vertical.FOOD, firstSub) }) {
                    Text("Browse all", color = FoodPrimary, fontWeight = FontWeight.Bold)
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(QuickiSeedData.foodSubcategories, key = { it.id }) { sub ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, accent.border),
                        modifier = Modifier
                            .width(114.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenSubcategory(Vertical.FOOD, sub.label) }
                            .testTag("home_subcat_${sub.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CategoryThumbnailImage(
                                imageKey = sub.imageKey,
                                contentDescription = sub.label,
                                cornerRadius = 14.dp,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = sub.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "From ${formatRupees(sub.startingPrice)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = FoodPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Trending Dishes With Prices
        if (trending.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Trending Dishes • With Prices", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onOpenCatalogMode(Vertical.FOOD, "BESTSELLERS") }) {
                        Text("See all", color = FoodPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trending, key = { "food_trend_${it.storeId}_${it.id}" }) { item ->
                        val store = storeMap[item.storeId]
                        val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                        HomeItemPriceCard(
                            item = item,
                            store = store,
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

        // Pocket Saver Under 199
        if (under199.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pocket Saver Meals • Under ₹199", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onOpenCatalogMode(Vertical.FOOD, "BUDGET") }) {
                        Text("See all", color = FoodPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(under199, key = { "food_budget_${it.storeId}_${it.id}" }) { item ->
                        val store = storeMap[item.storeId]
                        val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                        HomeItemPriceCard(
                            item = item,
                            store = store,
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

        // Nearby Restaurants Header
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Nearby Restaurants (${foodStores.size})", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (demoMode) {
                        Surface(color = FoodTint, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FoodPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    TextButton(onClick = { onOpenCatalogMode(Vertical.FOOD, "STORES") }) {
                        Text("See all", color = FoodPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (storesState) {
            is UiState.Loading -> item { ListLoadingSkeleton(3) }
            is UiState.Error -> item { ErrorStateView(storesState.message, onRetry) }
            is UiState.Success -> {
                if (foodStores.isEmpty()) {
                    item { SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo) }
                } else {
                    items(foodStores, key = { it.id }) { store ->
                        StoreSummaryCard(
                            store = store,
                            isFavorite = store.id in favStores,
                            onToggleFavorite = { onToggleFavoriteStore(store.id) },
                            onClick = { onOpenStore(store) },
                            minItemPrice = minPriceByStore[store.id],
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodKpiBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
