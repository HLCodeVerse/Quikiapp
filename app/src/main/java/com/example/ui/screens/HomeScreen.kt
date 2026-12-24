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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.ui.components.OfferPill
import com.example.ui.components.QuantityStepper
import com.example.ui.components.RatingBadge
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.VegIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.FoodTint
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.OfferGold
import com.example.ui.theme.OfferGoldText
import com.example.ui.theme.OfferGoldTint
import com.example.ui.theme.ServicesPrimary
import com.example.ui.theme.ServicesTint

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
    val addressLine = userProfile?.defaultAddressText?.takeIf { it.isNotBlank() } ?: "Add your delivery address"
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }
    var pureVegOnly by remember { mutableStateOf(false) }

    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    val foodCount = remember(storesList) { storesList.count { it.vertical == Vertical.FOOD.name }.coerceAtLeast(5) }
    val groceryItemsCount = remember(allItemsState) {
        (allItemsState as? UiState.Success)?.data?.count { it.vertical == Vertical.GROCERY.name }?.coerceAtLeast(24) ?: 24
    }
    val prosCount = remember(providersState) {
        (providersState as? UiState.Success)?.data?.size?.coerceAtLeast(12) ?: 12
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background)
    ) {
        // Sticky Top Location Header + Separate Mini-App Top Tabs (Food | Grocery | Services)
        Surface(
            color = Color.White,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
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
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.LocationOn, contentDescription = "Delivery address", tint = accent.primary, modifier = Modifier.size(19.dp))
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

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = OfferGoldTint,
                        border = BorderStroke(1.dp, OfferGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenRewards)
                            .testTag("home_coins_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Stars, contentDescription = "Quicki Coins", tint = OfferGoldText, modifier = Modifier.size(16.dp))
                            Text(
                                text = (userProfile?.coinsBalance ?: 50L).toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = OfferGoldText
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

                TopMiniAppTabs(
                    selected = activeVertical,
                    foodStat = "24m • $foodCount Kitchens",
                    groceryStat = "12m • $groceryItemsCount SKUs",
                    servicesStat = "$prosCount Pros • 4.8★",
                    onSelect = onSelectVertical
                )
                HorizontalDivider(color = accent.border)
            }
        }

        // Mini-Application Body: Switching Top Tabs Loads a Complete Separate App Experience
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = activeVertical,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "mini_app_host"
            ) { vertical ->
                when (vertical) {
                    Vertical.FOOD -> FoodAppHome(
                        bannersState = bannersState,
                        couponsState = couponsState,
                        storesState = storesState,
                        allItemsState = allItemsState,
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

private data class MiniAppTabMeta(
    val vertical: Vertical,
    val title: String,
    val stat: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val activeColor: Color,
    val activeTint: Color
)

@Composable
private fun TopMiniAppTabs(
    selected: Vertical,
    foodStat: String,
    groceryStat: String,
    servicesStat: String,
    onSelect: (Vertical) -> Unit
) {
    val tabs = listOf(
        MiniAppTabMeta(Vertical.FOOD, stringResource(R.string.tab_food), foodStat, Icons.Filled.Restaurant, FoodPrimary, FoodTint),
        MiniAppTabMeta(Vertical.GROCERY, stringResource(R.string.tab_grocery), groceryStat, Icons.Filled.LocalGroceryStore, GroceryPrimary, GroceryTint),
        MiniAppTabMeta(Vertical.SERVICES, stringResource(R.string.tab_services), servicesStat, Icons.Filled.HomeRepairService, ServicesPrimary, ServicesTint)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { tab ->
            val isSelected = selected == tab.vertical
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) tab.activeTint else Color(0xFFF6F6F9),
                animationSpec = tween(220),
                label = "tab_bg_${tab.vertical.name}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) tab.activeColor else Color(0xFF4F5362),
                animationSpec = tween(220),
                label = "tab_fg_${tab.vertical.name}"
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                border = if (isSelected) BorderStroke(1.5.dp, tab.activeColor.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(tab.vertical) }
                    .testTag("vertical_tab_${tab.vertical.name}")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(tab.icon, contentDescription = tab.title, tint = contentColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                            ),
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.stat,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) tab.activeColor.copy(alpha = 0.88f) else Color(0xFF7B8090),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (isSelected) tab.activeColor else Color.Transparent)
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
                    iconSize = 26.dp,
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
            Box(modifier = Modifier.fillMaxWidth().height(134.dp)) {
                StoreVisualTile(
                    imageKey = store.imageKey,
                    accentHex = store.accentHex,
                    iconSize = 44.dp,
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
                iconSize = 28.dp,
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
