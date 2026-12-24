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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatRupees
import com.example.core.safeEnum
import com.example.data.model.Banner
import com.example.data.model.CartState
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.data.seed.QuickiSeedData
import com.example.data.seed.ServicePackage
import com.example.data.seed.SubcategoryInfo
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuantityStepper
import com.example.ui.components.QuickiBannerImageCard
import com.example.ui.components.RatingBadge
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.VegIndicator
import com.example.ui.components.catalogIconForKey
import com.example.ui.components.serviceTypeIcon
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.FoodDark
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryDark
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent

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
    cart: CartState,
    isSeeding: Boolean,
    demoMode: Boolean,
    onSelectVertical: (Vertical) -> Unit,
    onOpenAddresses: () -> Unit,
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
    val addressLine = userProfile?.defaultAddressText?.takeIf { it.isNotBlank() } ?: "Add your delivery address"
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }
    var pureVegOnly by remember { mutableStateOf(false) }

    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    val storeMap = remember(storesList) { storesList.associateBy { it.id } }
    val allItems = (allItemsState as? UiState.Success)?.data.orEmpty()
    val minPriceByStore = remember(allItems) {
        allItems.groupBy { it.storeId }.mapValues { (_, list) -> list.minOfOrNull { it.price } }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Header with animated tint wash
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.tint, accent.background)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Location + Veg Toggle + Favorites + Notifications
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenAddresses)
                                .padding(vertical = 4.dp)
                                .testTag("home_address_bar"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = "Delivery address", tint = accent.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Delivering to",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accent.textPrimary
                                    )
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent.primary)
                                }
                                Text(
                                    text = addressLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (activeVertical != Vertical.SERVICES) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (pureVegOnly) GroceryTint else Color.White,
                                border = BorderStroke(1.dp, if (pureVegOnly) GroceryPrimary else accent.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { pureVegOnly = !pureVegOnly }
                                    .testTag("home_veg_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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

                        IconButton(onClick = onOpenFavorites, modifier = Modifier.testTag("home_favorites_button")) {
                            Icon(Icons.Filled.FavoriteBorder, contentDescription = "Favourites", tint = accent.textPrimary)
                        }
                        Box {
                            IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notifications_button")) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = accent.textPrimary)
                            }
                            if (unreadNotifications > 0) {
                                Surface(
                                    color = FoodPrimary,
                                    shape = CircleShape,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(16.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = unreadNotifications.coerceAtMost(9).toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Search trigger bar (Zomato/Swiggy shadow pill)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSearch)
                            .testTag("home_search_bar"),
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, accent.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = accent.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = when (activeVertical) {
                                    Vertical.FOOD -> "Search 'Biryani', 'Paneer', 'Dosa'..."
                                    Vertical.GROCERY -> "Search 'Milk', 'Tomatoes', 'Atta'..."
                                    Vertical.SERVICES -> "Search 'AC Repair', 'Electrician', 'Salon'..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent.textMuted
                            )
                        }
                    }

                    // Zomato & Swiggy Dual Food / Grocery Spotlight Bento Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VerticalSpotlightCard(
                            title = "Food Delivery",
                            subtitle = "Hot meals in 25m",
                            badge = "50% OFF",
                            icon = Icons.Filled.Restaurant,
                            gradientColors = listOf(FoodDark, FoodPrimary),
                            selected = activeVertical == Vertical.FOOD,
                            onClick = { onSelectVertical(Vertical.FOOD) },
                            modifier = Modifier.weight(1f).testTag("spotlight_food")
                        )
                        VerticalSpotlightCard(
                            title = "Fresh Grocery",
                            subtitle = "Instamart in 12m",
                            badge = "12 MINS",
                            icon = Icons.Filled.LocalGroceryStore,
                            gradientColors = listOf(GroceryDark, GroceryPrimary),
                            selected = activeVertical == Vertical.GROCERY,
                            onClick = { onSelectVertical(Vertical.GROCERY) },
                            modifier = Modifier.weight(1f).testTag("spotlight_grocery")
                        )
                    }

                    // Animated Food / Grocery / Services Switcher
                    VerticalSwitcher(
                        selected = activeVertical,
                        onSelect = onSelectVertical
                    )
                }
            }
        }

        // Hero Banners Carousel
        item {
            Spacer(Modifier.height(6.dp))
            when (bannersState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        com.example.ui.components.ShimmerBox(
                            modifier = Modifier.fillMaxWidth().height(164.dp),
                            cornerRadius = 18.dp
                        )
                    }
                }
                is UiState.Error -> {
                    // Show clean default Quicki banner fallback while keeping retry available on catalog
                }
                is UiState.Success -> {
                    val banners = bannersState.data
                    if (banners.isNotEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { banners.size })
                        Column {
                            HorizontalPager(
                                state = pagerState,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                pageSpacing = 12.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) { idx ->
                                val b = banners[idx]
                                QuickiBannerImageCard(
                                    imageKey = b.imageKey,
                                    badge = b.badge,
                                    title = b.title,
                                    subtitle = b.subtitle,
                                    ctaLabel = b.ctaLabel,
                                    onClick = { onSelectVertical(safeEnum(b.vertical, activeVertical)) }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                repeat(banners.size) { i ->
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .height(6.dp)
                                            .width(if (pagerState.currentPage == i) 20.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(if (pagerState.currentPage == i) accent.primary else accent.border)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Deals & Offers strip
        item {
            Spacer(Modifier.height(10.dp))
            val couponCount = (couponsState as? UiState.Success)?.data?.size ?: 0
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.offerTint,
                border = BorderStroke(1.dp, accent.offer.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenDeals)
                    .testTag("home_deals_strip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = accent.offerText, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Deals & Coupons Zone",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent.offerText
                            )
                            Text(
                                text = if (couponCount > 0) "$couponCount active codes + price drops up to 30% off" else "Save on food, groceries & services",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.offerText.copy(alpha = 0.85f)
                            )
                        }
                    }
                    OfferPill("VIEW ALL")
                }
            }
        }

        // Subcategories strip tailored to active vertical with starting prices
        item {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (activeVertical) {
                        Vertical.FOOD -> "Explore Food Subcategories"
                        Vertical.GROCERY -> "Shop Grocery Aisles"
                        Vertical.SERVICES -> "Home Service Categories"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                if (activeVertical == Vertical.SERVICES) {
                    TextButton(onClick = onOpenAllServices) {
                        Text("All 6", color = accent.primary, fontWeight = FontWeight.Bold)
                    }
                } else {
                    val firstSub = QuickiSeedData.subcategoriesFor(activeVertical).firstOrNull()?.label ?: "All"
                    TextButton(onClick = { onOpenSubcategory(activeVertical, firstSub) }) {
                        Text("Browse all", color = accent.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = activeVertical,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "home_cats"
            ) { v ->
                when (v) {
                    Vertical.FOOD -> SubcategoryCardRow(
                        items = QuickiSeedData.foodSubcategories,
                        onSubcategoryClick = { sub -> onOpenSubcategory(Vertical.FOOD, sub.label) }
                    )
                    Vertical.GROCERY -> SubcategoryCardRow(
                        items = QuickiSeedData.grocerySubcategories,
                        onSubcategoryClick = { sub -> onOpenSubcategory(Vertical.GROCERY, sub.label) }
                    )
                    Vertical.SERVICES -> LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(ServiceType.entries) { type ->
                            val pkgs = QuickiSeedData.packagesForService(type)
                            val minPrice = pkgs.minOfOrNull { it.price } ?: 199
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier
                                    .width(114.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenServiceType(type) }
                                    .testTag("home_service_chip_${type.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accent.tint,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(serviceTypeIcon(type), contentDescription = type.label, tint = accent.primary, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "From ${formatRupees(minPrice)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = GroceryPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Featured Items / Packages with Transparent Prices right on Home
        if (activeVertical == Vertical.SERVICES) {
            item {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Popular Service Rate Card", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenAllServices) {
                        Text("See all", color = accent.primary, fontWeight = FontWeight.Bold)
                    }
                }
                val topPackages = remember {
                    ServiceType.entries.mapNotNull { QuickiSeedData.packagesForService(it).firstOrNull() }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(topPackages, key = { it.id }) { pkg ->
                        HomeServicePackageCard(
                            pkg = pkg,
                            onClick = { onOpenServiceType(pkg.serviceType) }
                        )
                    }
                }
            }
        } else {
            val verticalItems = allItems
                .filter { it.vertical.equals(activeVertical.name, ignoreCase = true) }
                .filter { !pureVegOnly || it.veg }
            val trending = verticalItems.filter { it.recommended }.take(10)
            val under199 = verticalItems.filter { it.price <= 199L }.sortedBy { it.price }.take(10)

            if (trending.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeVertical == Vertical.FOOD) "Trending Dishes • With Prices" else "Daily Bestsellers • Best Price",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = { onOpenCatalogMode(activeVertical, "BESTSELLERS") }) {
                            Text("See all", color = accent.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(trending, key = { "trend_${it.storeId}_${it.id}" }) { item ->
                            val store = storeMap[item.storeId]
                            val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                            HomeItemPriceCard(
                                item = item,
                                store = store,
                                qtyInCart = qty,
                                onOpenDetail = { if (store != null) detailPair = store to item },
                                onAdd = {
                                    if (store != null) {
                                        if (item.addOns.isNotEmpty()) detailPair = store to item
                                        else onAddItem(store, item, emptyList(), 1)
                                    }
                                },
                                onDecrement = { onDecrementItem(item.id) }
                            )
                        }
                    }
                }
            }

            if (under199.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pocket Saver • Under ₹199", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onOpenCatalogMode(activeVertical, "BUDGET") }) {
                            Text("See all", color = accent.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(under199, key = { "budget_${it.storeId}_${it.id}" }) { item ->
                            val store = storeMap[item.storeId]
                            val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                            HomeItemPriceCard(
                                item = item,
                                store = store,
                                qtyInCart = qty,
                                onOpenDetail = { if (store != null) detailPair = store to item },
                                onAdd = {
                                    if (store != null) {
                                        if (item.addOns.isNotEmpty()) detailPair = store to item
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

        // Main Content Section
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (activeVertical) {
                        Vertical.FOOD -> "Nearby Restaurants"
                        Vertical.GROCERY -> "Express Grocery Stores"
                        Vertical.SERVICES -> "Top-Rated Local Pros"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (demoMode) {
                        Surface(color = accent.tint, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "DEMO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (activeVertical != Vertical.SERVICES) {
                        TextButton(onClick = { onOpenCatalogMode(activeVertical, "STORES") }) {
                            Text("See all", color = accent.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (activeVertical == Vertical.SERVICES) {
            when (providersState) {
                is UiState.Loading -> item { ListLoadingSkeleton(3) }
                is UiState.Error -> item { ErrorStateView(providersState.message, onRetry) }
                is UiState.Success -> {
                    val providers = providersState.data
                    if (providers.isEmpty()) {
                        item {
                            SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo)
                        }
                    } else {
                        items(providers, key = { it.id }) { provider ->
                            ProviderSummaryCard(
                                provider = provider,
                                onClick = { onOpenProvider(provider) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        } else {
            when (storesState) {
                is UiState.Loading -> item { ListLoadingSkeleton(3) }
                is UiState.Error -> item { ErrorStateView(storesState.message, onRetry) }
                is UiState.Success -> {
                    val filtered = storesState.data
                        .filter { it.vertical.equals(activeVertical.name, ignoreCase = true) }
                        .filter { !pureVegOnly || it.vegOnly }
                    if (filtered.isEmpty()) {
                        item {
                            SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo)
                        }
                    } else {
                        items(filtered, key = { it.id }) { store ->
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
}

@Composable
private fun VerticalSpotlightCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradientColors: List<Color>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = if (selected) BorderStroke(2.dp, Color.White) else null,
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(gradientColors))
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = Color.White.copy(alpha = 0.22f), shape = RoundedCornerShape(50)) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun VerticalSwitcher(selected: Vertical, onSelect: (Vertical) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple(Vertical.FOOD, "Food", Icons.Filled.Restaurant to FoodPrimary),
                Triple(Vertical.GROCERY, "Grocery", Icons.Filled.LocalGroceryStore to GroceryPrimary),
                Triple(Vertical.SERVICES, "Services", Icons.Filled.HomeRepairService to GroceryPrimary)
            ).forEach { (vertical, label, iconColor) ->
                val isSelected = selected == vertical
                val bg by animateColorAsState(if (isSelected) iconColor.second else Color.Transparent, tween(280), label = "sw_bg")
                val fg by animateColorAsState(if (isSelected) Color.White else Color(0xFF1C1C28), tween(280), label = "sw_fg")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { onSelect(vertical) }
                        .padding(vertical = 11.dp)
                        .testTag("vertical_tab_${vertical.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(iconColor.first, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubcategoryCardRow(
    items: List<SubcategoryInfo>,
    onSubcategoryClick: (SubcategoryInfo) -> Unit
) {
    val accent = LocalQuickiAccent.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { it.id }) { sub ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, accent.border),
                modifier = Modifier
                    .width(114.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSubcategoryClick(sub) }
                    .testTag("home_subcat_${sub.id}")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.tint,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = catalogIconForKey(sub.imageKey),
                                contentDescription = sub.label,
                                tint = accent.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = sub.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "From ${formatRupees(sub.startingPrice)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeItemPriceCard(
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("home_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(76.dp)) {
                StoreVisualTile(
                    imageKey = item.imageKey ?: store?.imageKey ?: "food_curry",
                    accentHex = store?.accentHex ?: if (item.veg) "#0B7A43" else "#D93A24",
                    iconSize = 28.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    VegIndicator(veg = item.veg, size = 14.dp)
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
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = store?.name ?: item.category,
                style = MaterialTheme.typography.labelSmall,
                color = accent.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formatRupees(item.price),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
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
            Spacer(Modifier.height(8.dp))
            QuantityStepper(
                quantity = qtyInCart,
                maxStock = item.stock.toInt(),
                onAdd = onAdd,
                onRemove = onDecrement,
                modifier = Modifier.fillMaxWidth(),
                testTagPrefix = "home_qty_${item.id}"
            )
        }
    }
}

@Composable
private fun HomeServicePackageCard(
    pkg: ServicePackage,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .width(194.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_pkg_${pkg.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = accent.tint, shape = RoundedCornerShape(50)) {
                    Text(
                        text = pkg.serviceType.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GroceryPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text("${pkg.durationMins}m", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
            }
            Text(
                text = pkg.name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = formatRupees(pkg.price),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = GroceryPrimary
                )
                if (pkg.mrp > pkg.price) {
                    Text(
                        text = formatRupees(pkg.mrp),
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                        color = accent.textMuted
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
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Zomato / Swiggy Hero Cover Header
            Box(modifier = Modifier.fillMaxWidth().height(134.dp)) {
                StoreVisualTile(
                    imageKey = store.imageKey,
                    accentHex = store.accentHex,
                    iconSize = 52.dp,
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
                                1.0f to Color.Black.copy(alpha = 0.48f)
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
                                tint = if (isFavorite) FoodPrimary else accent.textPrimary,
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
                            Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(13.dp), tint = GroceryPrimary)
                            Text(
                                text = "${store.etaMinutes} mins • ${String.format("%.1f", store.distanceKm)} km",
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

            // Card Details Footer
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
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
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
                        text = if (minItemPrice != null) "Items from ${formatRupees(minItemPrice)}" else "${formatRupees(store.costForTwo)} for two",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("provider_card_${provider.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoreVisualTile(
                imageKey = provider.imageKey ?: provider.serviceType.lowercase(),
                accentHex = provider.accentHex,
                iconSize = 30.dp,
                cornerRadius = 14.dp,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (provider.verified) {
                        Icon(Icons.Filled.Verified, contentDescription = "Verified pro", tint = GroceryPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = "${provider.serviceTypeLabel} • ${provider.experienceYears} yrs exp",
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
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = GroceryPrimary
                    )
                    Text(
                        text = "• ${provider.etaMinutes}m ETA",
                        style = MaterialTheme.typography.labelSmall,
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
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
                "Load Quicki demo data with 5 restaurants, 3 grocery stores (64 items), 12 service pros, 3 banners & 2 coupons.",
                style = MaterialTheme.typography.bodySmall,
                color = accent.textMuted
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onSeedDemo,
                enabled = !isSeeding,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                modifier = Modifier.testTag("home_seed_button")
            ) {
                if (isSeeding) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Seeding catalog...")
                } else {
                    Text("Seed Demo Data")
                }
            }
        }
    }
}
