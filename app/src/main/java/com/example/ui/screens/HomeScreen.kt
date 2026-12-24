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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatRupees
import com.example.core.safeEnum
import com.example.data.model.Banner
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuickiBannerImageCard
import com.example.ui.components.RatingBadge
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.VegIndicator
import com.example.ui.components.serviceTypeIcon
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.ServicesPrimary

@Composable
fun HomeScreen(
    activeVertical: Vertical,
    userProfile: UserProfile?,
    unreadNotifications: Int,
    bannersState: UiState<List<Banner>>,
    storesState: UiState<List<Store>>,
    providersState: UiState<List<ServiceProvider>>,
    isSeeding: Boolean,
    demoMode: Boolean,
    onSelectVertical: (Vertical) -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenServiceType: (ServiceType) -> Unit,
    onOpenProvider: (ServiceProvider) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onSeedDemo: () -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val addressLine = userProfile?.defaultAddressText?.takeIf { it.isNotBlank() } ?: "Add your delivery address"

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
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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

                        IconButton(onClick = onOpenFavorites, modifier = Modifier.testTag("home_favorites_button")) {
                            Icon(Icons.Filled.FavoriteBorder, contentDescription = "Favourites", tint = accent.textPrimary)
                        }
                        Box {
                            IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notifications_button")) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = accent.textPrimary)
                            }
                            if (unreadNotifications > 0) {
                                Surface(
                                    color = accent.primary,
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

                    // Search trigger bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSearch)
                            .testTag("home_search_bar"),
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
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
                                    Vertical.FOOD -> "Search biryani, dosa, paneer..."
                                    Vertical.GROCERY -> "Search milk, tomatoes, rice..."
                                    Vertical.SERVICES -> "Search electrician, AC, salon..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent.textMuted
                            )
                        }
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

        // Categories strip tailored to active vertical
        item {
            Spacer(Modifier.height(16.dp))
            Text(
                text = when (activeVertical) {
                    Vertical.FOOD -> "Craving something?"
                    Vertical.GROCERY -> "Shop by aisle"
                    Vertical.SERVICES -> "Home services"
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            AnimatedContent(
                targetState = activeVertical,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "home_cats"
            ) { v ->
                when (v) {
                    Vertical.FOOD -> QuickCategoryChipRow(
                        items = listOf("Biryani", "North Indian", "South Indian", "Chai & Snacks", "Thalis", "Desserts"),
                        onChipClick = { onOpenSearch() }
                    )
                    Vertical.GROCERY -> QuickCategoryChipRow(
                        items = listOf("Vegetables", "Fruits", "Dairy", "Staples", "Snacks", "Beverages", "Household"),
                        onChipClick = { onOpenSearch() }
                    )
                    Vertical.SERVICES -> LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(ServiceType.entries) { type ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier
                                    .width(96.dp)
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
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Content Section
        item {
            Spacer(Modifier.height(20.dp))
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
                if (demoMode) {
                    Surface(color = accent.tint, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "DEMO MODE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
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
                    val filtered = storesState.data.filter {
                        it.vertical.equals(activeVertical.name, ignoreCase = true)
                    }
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
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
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
                Triple(Vertical.SERVICES, "Services", Icons.Filled.HomeRepairService to ServicesPrimary)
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
private fun QuickCategoryChipRow(items: List<String>, onChipClick: (String) -> Unit) {
    val accent = LocalQuickiAccent.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items) { label ->
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White,
                border = BorderStroke(1.dp, accent.border),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onChipClick(label) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent.textPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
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
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("store_card_${store.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(86.dp)) {
                StoreVisualTile(
                    imageKey = store.imageKey,
                    accentHex = store.accentHex,
                    iconSize = 36.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (!store.offerBadge.isNullOrBlank()) {
                    OfferPill(
                        text = store.offerBadge,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (store.vegOnly) {
                        VegIndicator(veg = true, size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite ${store.name}",
                            tint = if (isFavorite) FoodPrimary else accent.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = store.cuisineOrCategory,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingBadge(rating = store.rating, compact = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(13.dp), tint = accent.textMuted)
                        Text("${store.etaMinutes} min", style = MaterialTheme.typography.labelSmall, color = accent.textPrimary)
                    }
                    Text(
                        text = "• ${formatRupees(store.costForTwo)} for two",
                        style = MaterialTheme.typography.labelSmall,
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
                        Icon(Icons.Filled.Verified, contentDescription = "Verified pro", tint = ServicesPrimary, modifier = Modifier.size(16.dp))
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
                        color = ServicesPrimary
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
