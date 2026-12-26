package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.core.formatTimestampShort
import com.example.data.model.AppConfig
import com.example.data.model.CartState
import com.example.data.model.ItemAddOn
import com.example.data.model.ItemVariant
import com.example.data.model.Review
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.CategoryCircle
import com.example.ui.components.DishRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.MenuLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QtyStepper
import com.example.ui.components.QuantityStepper
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StickyCartBar
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.TopBar
import com.example.ui.components.VegIndicator
import com.example.ui.components.catalogIconForKey
import com.example.ui.components.photoDrawableForKey
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import kotlinx.coroutines.launch

private enum class RestaurantTab(val label: String) {
    MENU("Menu"),
    REVIEWS("Reviews"),
    ABOUT("About")
}

private fun formatReviewCountLabel(count: Long): String = when {
    count >= 1000L -> "${count / 1000}k+"
    count > 0L -> "$count"
    else -> "New"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantMenuScreen(
    store: Store,
    itemsState: UiState<List<StoreItem>>,
    cart: CartState,
    config: AppConfig,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onToggleFavoriteStore: () -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onAddItem: (StoreItem, List<ItemAddOn>, Int) -> Unit,
    onAddItemWithVariant: ((StoreItem, List<ItemAddOn>, Int, ItemVariant?) -> Unit)? = null,
    onDecrementItem: (String) -> Unit,
    onOpenCart: () -> Unit,
    onRetry: () -> Unit,
    reviewsState: UiState<List<Review>> = UiState.Success(emptyList())
) {
    val accent = LocalQuickiAccent.current
    var activeTab by remember { mutableStateOf(RestaurantTab.MENU) }
    var vegOnlyFilter by remember { mutableStateOf(false) }
    var selectedMenuCat by remember { mutableStateOf("All") }
    var selectedItemForSheet by remember { mutableStateOf<StoreItem?>(null) }
    var showMenuSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()
    val isStoreFav = store.id in favStores
    val coverPhoto = photoDrawableForKey(store.imageKey)

    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()
    val cartQtyByItemId = remember(cart.items) {
        cart.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }
    val menuCategories = remember(allItems) {
        listOf("All") + allItems.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    val categoryThumbs = remember(allItems) {
        allItems.groupBy { it.category }.mapValues { (_, list) ->
            list.firstOrNull { !it.imageKey.isNullOrBlank() }?.imageKey ?: store.imageKey
        }
    }
    val categoryCounts = remember(allItems, vegOnlyFilter) {
        allItems.filter { !vegOnlyFilter || it.veg }
            .groupBy { it.category }
            .mapValues { it.value.size }
    }
    val totalFilteredCount = remember(allItems, vegOnlyFilter) {
        allItems.count { !vegOnlyFilter || it.veg }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cart.empty) 96.dp else 148.dp)
        ) {
            // 1. Full-bleed dark cover hero with overlapping 28dp white sheet (zero negative-offset gaps)
            item(key = "hero_and_sheet") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(236.dp)
                            .background(Color(0xFF1F1B18))
                    ) {
                        if (!store.imageUrl.isNullOrBlank() || coverPhoto != null) {
                            QuickiShowcaseImage(
                                drawableRes = coverPhoto ?: 0,
                                imageUrl = store.imageUrl,
                                contentDescription = store.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = catalogIconForKey(store.imageKey),
                                    contentDescription = store.name,
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.55f),
                                        0.35f to Color.Transparent,
                                        0.65f to Color.Black.copy(alpha = 0.15f),
                                        1.0f to Color.Black.copy(alpha = 0.68f)
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onBack)
                                    .testTag("top_bar_back"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.42f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleFavoriteStore)
                                    .testTag("restaurant_fav_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.42f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isStoreFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = if (isStoreFav) "Remove from favourites" else "Save to favourites",
                                            tint = if (isStoreFav) accent.danger else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, end = 16.dp, bottom = 38.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.62f),
                                shape = RoundedCornerShape(QuickiRadius.pill)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${store.etaMinutes} min",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            if (!store.offerBadge.isNullOrBlank()) {
                                OfferPill(text = store.offerBadge)
                            }
                        }
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(
                            topStart = QuickiRadius.sheetTop,
                            topEnd = QuickiRadius.sheetTop
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 212.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 16.dp)
                            ) {
                                Text(
                                    text = store.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 23.sp
                                    ),
                                    color = accent.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                if (store.cuisineOrCategory.isNotBlank()) {
                                    Text(
                                        text = store.cuisineOrCategory,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = accent.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = accent.offer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = String.format("%.1f", store.rating),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textPrimary
                                        )
                                        Text(
                                            text = "(${formatReviewCountLabel(store.reviewCount)} reviews)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = accent.textMuted
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccessTime,
                                            contentDescription = null,
                                            tint = accent.textMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "${store.etaMinutes} min • ${formatRupees(store.costForTwo)} for 2",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = accent.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (!store.open) {
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        color = Color(0xFFFFEBEE),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("store_closed_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Schedule,
                                                contentDescription = "Closed",
                                                tint = accent.danger,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Currently closed • Not accepting orders right now",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.danger
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = QuickiSpacing.screenHorizontal)
                            ) {
                                RestaurantTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clickable { activeTab = tab }
                                            .testTag("restaurant_tab_${tab.name.lowercase()}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) accent.primary else accent.textMuted,
                                            modifier = Modifier.padding(vertical = 12.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.75f)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                                .background(if (selected) accent.primary else Color.Transparent)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = accent.divider, thickness = 1.dp)
                        }
                    }
                }
            }

            // 3. Tab body content
            when (activeTab) {
                RestaurantTab.MENU -> {
                    item(key = "menu_category_circles", contentType = "category_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = QuickiSpacing.screenHorizontal),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (menuCategories.size > 1) "Menu Categories" else "Explore Menu",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accent.textPrimary
                                )
                                Surface(
                                    onClick = { vegOnlyFilter = !vegOnlyFilter },
                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                    color = if (vegOnlyFilter) accent.success.copy(alpha = 0.14f) else accent.surfaceSoft,
                                    border = if (vegOnlyFilter) BorderStroke(1.dp, accent.success) else BorderStroke(1.dp, accent.border),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("menu_veg_filter")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        VegIndicator(veg = true, size = 12.dp)
                                        Text(
                                            text = "Veg Only",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (vegOnlyFilter) accent.success else accent.textPrimary
                                        )
                                    }
                                }
                            }
                            if (menuCategories.size > 1) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(menuCategories, key = { "pill_$it" }, contentType = { "category_circle" }) { cat ->
                                        val isAll = cat == "All"
                                        val isSel = selectedMenuCat == cat
                                        val count = if (isAll) totalFilteredCount else (categoryCounts[cat] ?: 0)
                                        CategoryCircle(
                                            label = cat,
                                            imageKey = if (isAll) null else categoryThumbs[cat],
                                            iconOverride = if (isAll) Icons.Filled.RestaurantMenu else null,
                                            selected = isSel,
                                            size = 58.dp,
                                            badgeCount = count,
                                            onClick = { selectedMenuCat = cat },
                                            modifier = Modifier.testTag("menu_cat_pill_${cat.lowercase().replace(" ", "_")}")
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = accent.divider.copy(alpha = 0.7f),
                                    thickness = 1.dp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    when (itemsState) {
                        is UiState.Loading -> item(key = "menu_loading", contentType = "skeleton") {
                            MenuLoadingSkeleton()
                        }
                        is UiState.Error -> item(key = "menu_error", contentType = "error") {
                            ErrorStateView(itemsState.message, onRetry)
                        }
                        is UiState.Success -> {
                            val filtered = itemsState.data
                                .filter { !vegOnlyFilter || it.veg }
                                .filter { selectedMenuCat == "All" || it.category == selectedMenuCat }
                            if (filtered.isEmpty()) {
                                item(key = "menu_empty", contentType = "empty") {
                                    EmptyStateView(
                                        icon = Icons.Filled.RestaurantMenu,
                                        title = "No dishes match",
                                        subtitle = "Turn off the Veg filter or pick All categories to see every dish."
                                    )
                                }
                            } else {
                                val grouped = filtered.groupBy { it.category }
                                grouped.forEach { (category, list) ->
                                    if (grouped.size > 1 || selectedMenuCat == "All") {
                                        item(key = "cat_hdr_$category", contentType = "header") {
                                            Text(
                                                text = "$category (${list.size})",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = accent.textPrimary,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = QuickiSpacing.screenHorizontal,
                                                        end = QuickiSpacing.screenHorizontal,
                                                        top = 12.dp,
                                                        bottom = 4.dp
                                                    )
                                            )
                                        }
                                    }
                                    items(list, key = { it.id }, contentType = { "dish_row" }) { dish ->
                                        val qtyInCart = cartQtyByItemId[dish.id] ?: 0
                                        DishRow(
                                            name = dish.name,
                                            price = dish.price,
                                            veg = dish.veg,
                                            imageKey = dish.imageKey ?: "food_curry",
                                            imageUrl = dish.imageUrl ?: store.imageUrl,
                                            quantity = qtyInCart,
                                            description = dish.description,
                                            inStock = store.open && dish.stock > 0L,
                                            onAdd = {
                                                if (dish.variants.size > 1 || dish.addOns.isNotEmpty()) selectedItemForSheet = dish
                                                else onAddItem(dish, emptyList(), 1)
                                            },
                                            onDecrement = { onDecrementItem(dish.id) },
                                            onClick = { selectedItemForSheet = dish },
                                            modifier = Modifier
                                                .animateItem()
                                                .testTag("dish_card_${dish.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                RestaurantTab.REVIEWS -> {
                    item(key = "reviews_summary") {
                        Surface(
                            color = accent.surfaceSoft,
                            shape = RoundedCornerShape(QuickiRadius.card),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = String.format("%.1f", store.rating),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 32.sp
                                        ),
                                        color = accent.textPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        repeat(5) { idx ->
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = if (idx < store.rating.toInt()) accent.offer else accent.divider,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Based on ${formatReviewCountLabel(store.reviewCount)} ratings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textMuted
                                    )
                                }
                                Surface(
                                    color = accent.tint,
                                    shape = RoundedCornerShape(QuickiRadius.pill)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = accent.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Verified",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    when (reviewsState) {
                        is UiState.Loading -> item(key = "reviews_loading") { ListLoadingSkeleton(3) }
                        is UiState.Error -> item(key = "reviews_error") {
                            ErrorStateView(reviewsState.message, onRetry)
                        }
                        is UiState.Success -> {
                            val list = reviewsState.data
                            if (list.isEmpty()) {
                                item(key = "reviews_empty") {
                                    EmptyStateView(
                                        icon = Icons.Filled.RateReview,
                                        title = "No reviews yet",
                                        subtitle = "Order from ${store.name} and be the first to share your rating."
                                    )
                                }
                            } else {
                                items(list, key = { it.id }) { rev ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rev.userName.ifBlank { "Quiki Customer" },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textPrimary
                                            )
                                            Surface(
                                                color = accent.success.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(QuickiRadius.pill)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Star,
                                                        contentDescription = null,
                                                        tint = accent.success,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "${rev.rating}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = accent.success
                                                    )
                                                }
                                            }
                                        }
                                        if (!rev.comment.isNullOrBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = rev.comment,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = accent.textPrimary
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = formatTimestampShort(rev.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = accent.textMuted
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        HorizontalDivider(color = accent.divider)
                                    }
                                }
                            }
                        }
                    }
                }

                RestaurantTab.ABOUT -> {
                    item(key = "about_body") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 12.dp)
                        ) {
                            if (!store.tagline.isNullOrBlank()) {
                                Text(
                                    text = store.tagline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = accent.textMuted,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }
                            AboutInfoRow(
                                icon = Icons.Filled.Restaurant,
                                label = "Cuisine",
                                value = store.cuisineOrCategory.ifBlank { "—" }
                            )
                            AboutInfoRow(
                                icon = Icons.Filled.LocationOn,
                                label = "Location",
                                value = store.address?.takeIf { it.isNotBlank() }
                                    ?: "${String.format("%.1f", store.distanceKm)} km away"
                            )
                            AboutInfoRow(
                                icon = Icons.Filled.AccessTime,
                                label = "Average Delivery",
                                value = "${store.etaMinutes} minutes"
                            )
                            AboutInfoRow(
                                icon = Icons.Filled.Storefront,
                                label = "Kitchen Status",
                                value = if (store.open) "Open & accepting orders" else "Currently closed",
                                valueColor = if (store.open) accent.success else accent.danger
                            )
                            AboutInfoRow(
                                icon = Icons.Filled.Verified,
                                label = "Pricing",
                                value = "${formatRupees(store.costForTwo)} approx. for two",
                                showDivider = false
                            )
                        }
                    }
                }
            }
        }

        // Floating dark MENU quick-jump pill when on Menu tab
        if (activeTab == RestaurantTab.MENU && categoryCounts.size > 1) {
            Surface(
                shape = RoundedCornerShape(QuickiRadius.pill),
                color = Color(0xFF161616),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = if (cart.empty) 20.dp else 86.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(QuickiRadius.pill))
                    .clickable { showMenuSheet = true }
                    .testTag("menu_jump_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = "Menu categories",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "MENU",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }
            }
        }

        StickyCartBar(
            cart = cart,
            config = config,
            onOpenCart = onOpenCart,
            availableCoins = userProfile?.coinsBalance ?: 0L,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showMenuSheet) {
        val cats = allItems
            .filter { !vegOnlyFilter || it.veg }
            .groupBy { it.category }
        ModalBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Menu Categories",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedMenuCat = "All"
                            showMenuSheet = false
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All Dishes",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.primary
                    )
                    Text(
                        text = "${cats.values.sumOf { it.size }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.textMuted
                    )
                }
                cats.forEach { (cat, list) ->
                    HorizontalDivider(color = accent.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedMenuCat = cat
                                showMenuSheet = false
                            }
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selectedMenuCat == cat) accent.primary else accent.textPrimary,
                            fontWeight = if (selectedMenuCat == cat) FontWeight.Bold else FontWeight.Medium
                        )
                        Text(
                            text = "${list.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent.textMuted
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    selectedItemForSheet?.let { dish ->
        ItemDetailAndAddOnSheet(
            item = dish,
            isFav = dish.favoriteKey in favItems,
            onToggleFav = { onToggleFavoriteItem(dish.favoriteKey) },
            onDismiss = { selectedItemForSheet = null },
            onAddToCart = { addOns, qty ->
                onAddItem(dish, addOns, qty)
                selectedItemForSheet = null
            },
            onAddVariantToCart = onAddItemWithVariant?.let { cb ->
                { variant, addOns, qty ->
                    cb(dish, addOns, qty, variant)
                    selectedItemForSheet = null
                }
            },
            storeOpen = store.open
        )
    }
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color? = null,
    showDivider: Boolean = true
) {
    val accent = LocalQuickiAccent.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = accent.tint,
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.textMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = valueColor ?: accent.textPrimary
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(color = accent.divider)
        }
    }
}

@Composable
fun GroceryStoreScreen(
    store: Store,
    itemsState: UiState<List<StoreItem>>,
    cart: CartState,
    config: AppConfig,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onAddItem: (StoreItem, Int) -> Unit,
    onAddItemWithVariant: ((StoreItem, List<ItemAddOn>, Int, ItemVariant?) -> Unit)? = null,
    onDecrementItem: (String) -> Unit,
    onOpenCart: () -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var selectedCategory by remember { mutableStateOf("All") }
    var detailItem by remember { mutableStateOf<StoreItem?>(null) }
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    Box(modifier = Modifier.fillMaxSize().background(accent.background)) {
        Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
            TopBar(
                title = store.name,
                onBack = onBack,
                showBottomDivider = true
            )
            Surface(
                color = if (store.open) GroceryTint else Color(0xFFFFEBEE),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(if (store.open) "grocery_eta_banner" else "grocery_closed_banner")
            ) {
                Text(
                    text = if (store.open) {
                        "${store.etaMinutes} min delivery · ${store.cuisineOrCategory}"
                    } else {
                        "Store currently closed • Not accepting orders right now"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (store.open) GroceryPrimary else accent.danger,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            when (itemsState) {
                is UiState.Loading -> MenuLoadingSkeleton()
                is UiState.Error -> ErrorStateView(itemsState.message, onRetry)
                is UiState.Success -> {
                    val allItems = itemsState.data
                    val cartQtyByItemId = remember(cart.items) {
                        cart.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
                    }
                    val categories = remember(allItems) {
                        listOf("All") + allItems.map { it.category }.filter { it.isNotBlank() }.distinct()
                    }
                    val categoryThumbs = remember(allItems) {
                        allItems.groupBy { it.category }.mapValues { (_, list) ->
                            list.firstOrNull { !it.imageKey.isNullOrBlank() }?.imageKey ?: store.imageKey
                        }
                    }
                    val categoryCounts = remember(allItems) {
                        allItems.groupBy { it.category }.mapValues { it.value.size }
                    }
                    val visibleItems = remember(allItems, selectedCategory) {
                        if (selectedCategory == "All") allItems
                        else allItems.filter { it.category == selectedCategory }
                    }

                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        // Left Circular Photo Category Rail
                        LazyColumn(
                            modifier = Modifier
                                .width(88.dp)
                                .fillMaxHeight()
                                .background(Color(0xFFF8FBF9)),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(categories, key = { "groc_rail_key_$it" }, contentType = { "rail_cat" }) { cat ->
                                val isAll = cat == "All"
                                val isSel = selectedCategory == cat
                                val thumbKey = if (isAll) null else categoryThumbs[cat]
                                val thumbRes = remember(thumbKey) { photoDrawableForKey(thumbKey) }
                                val count = if (isAll) allItems.size else (categoryCounts[cat] ?: 0)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSel) GroceryPrimary.copy(alpha = 0.08f) else Color.Transparent)
                                        .clickable { selectedCategory = cat }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("grocery_rail_$cat"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(42.dp)
                                            .background(if (isSel) GroceryPrimary else Color.Transparent, RoundedCornerShape(4.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(modifier = Modifier.size(48.dp)) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isSel) GroceryTint else Color.White,
                                                border = if (isSel) BorderStroke(2.dp, GroceryPrimary) else BorderStroke(1.dp, accent.divider),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                if (isAll) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Apps,
                                                            contentDescription = "All categories",
                                                            tint = if (isSel) GroceryPrimary else accent.textPrimary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                } else if (thumbRes != null) {
                                                    QuickiShowcaseImage(
                                                        drawableRes = thumbRes,
                                                        contentDescription = cat,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = catalogIconForKey(thumbKey),
                                                            contentDescription = cat,
                                                            tint = if (isSel) GroceryPrimary else accent.textMuted,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (count > 0) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSel) GroceryPrimary else Color(0xFF1F242B),
                                                    border = BorderStroke(1.dp, Color.White),
                                                    modifier = Modifier.align(Alignment.TopEnd).size(18.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = if (count > 99) "99" else count.toString(),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            ),
                                                            color = Color.White,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 10.5.sp
                                            ),
                                            color = if (isSel) GroceryPrimary else accent.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        // Right Product Grid
                        if (visibleItems.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Filled.ShoppingBasket,
                                title = "No items in aisle",
                                subtitle = "Pick another category from the left rail."
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                contentPadding = PaddingValues(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 110.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(visibleItems, key = { it.id }, contentType = { "groc_card" }) { prod ->
                                    val qty = cartQtyByItemId[prod.id] ?: 0
                                    val pctOff = if (prod.mrp > prod.price) (((prod.mrp - prod.price) * 100) / prod.mrp).toInt() else 0
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, accent.border),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { detailItem = prod }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            StoreVisualTile(
                                                imageKey = prod.imageKey ?: "groc_veg",
                                                imageUrl = prod.imageUrl ?: store.imageUrl,
                                                accentHex = "#0B7A43",
                                                iconSize = 30.dp,
                                                cornerRadius = 12.dp,
                                                modifier = Modifier.fillMaxWidth().height(88.dp)
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = prod.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                minLines = 2
                                            )
                                            Text(
                                                text = prod.unitLabel.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = accent.textMuted
                                            )
                                            if (prod.stock <= 5L) {
                                                Text(
                                                    text = if (prod.stock == 0L) "Out of stock" else "Max ${prod.stock} left",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent.error
                                                )
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(formatRupees(prod.price), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                    if (prod.mrp > prod.price) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                formatRupees(prod.mrp),
                                                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                                                color = accent.textMuted
                                                            )
                                                            if (pctOff > 0) {
                                                                Text(
                                                                    "$pctOff% off",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = Color(0xFF0B7A43)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            QuantityStepper(
                                                quantity = qty,
                                                maxStock = if (store.open) prod.stock.toInt() else 0,
                                                onAdd = {
                                                    if (store.open) {
                                                        if (prod.variants.size > 1 || prod.addOns.isNotEmpty()) detailItem = prod
                                                        else onAddItem(prod, 1)
                                                    }
                                                },
                                                onRemove = { onDecrementItem(prod.id) },
                                                modifier = Modifier.fillMaxWidth(),
                                                testTagPrefix = "groc_${prod.id}"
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

        StickyCartBar(
            cart = cart,
            config = config,
            onOpenCart = onOpenCart,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    detailItem?.let { item ->
        ItemDetailAndAddOnSheet(
            item = item,
            isFav = item.favoriteKey in favItems,
            onToggleFav = { onToggleFavoriteItem(item.favoriteKey) },
            onDismiss = { detailItem = null },
            onAddToCart = { _, qty ->
                onAddItem(item, qty)
                detailItem = null
            },
            onAddVariantToCart = onAddItemWithVariant?.let { cb ->
                { variant, addOns, qty ->
                    cb(item, addOns, qty, variant)
                    detailItem = null
                }
            },
            storeOpen = store.open
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailAndAddOnSheet(
    item: StoreItem,
    isFav: Boolean,
    onToggleFav: () -> Unit,
    onDismiss: () -> Unit,
    onAddToCart: (List<ItemAddOn>, Int) -> Unit,
    onAddVariantToCart: ((ItemVariant?, List<ItemAddOn>, Int) -> Unit)? = null,
    storeOpen: Boolean = true
) {
    val accent = LocalQuickiAccent.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedAddOns = remember(item.id) { mutableStateListOf<ItemAddOn>() }
    var selectedVariant by remember(item.id) {
        mutableStateOf(
            item.variants.firstOrNull { it.id == item.defaultVariantId } ?: item.variants.firstOrNull()
        )
    }
    var quantity by remember(item.id) { mutableIntStateOf(1) }
    val heroPhoto = photoDrawableForKey(item.imageKey)

    val effectivePrice = selectedVariant?.price ?: item.price
    val effectiveMrp = selectedVariant?.mrp ?: item.mrp
    val effectiveStock = selectedVariant?.stock ?: item.stock
    val effectiveLabel = selectedVariant?.name?.takeIf { it.isNotBlank() } ?: item.unitLabel

    val unitTotal = effectivePrice.toInt() + selectedAddOns.sumOf { it.price.toInt() }
    val lineTotal = unitTotal * quantity

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                // Dark hero photo on top half
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(254.dp)
                        .background(Color(0xFF1A1614))
                ) {
                    if (!item.imageUrl.isNullOrBlank() || heroPhoto != null) {
                        QuickiShowcaseImage(
                            drawableRes = heroPhoto ?: 0,
                            imageUrl = item.imageUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = catalogIconForKey(item.imageKey),
                                contentDescription = item.name,
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(68.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.50f),
                                    0.45f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.45f)
                                )
                            )
                    )
                    // Back/close + favourite buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("dish_detail_close"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.44f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onToggleFav)
                                .testTag("dish_detail_fav"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.44f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = if (isFav) "Remove from saved" else "Save item",
                                        tint = if (isFav) accent.offer else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // White sheet content overlapping bottom of hero photo (zero dead bottom gap)
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 226.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(accent.divider)
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VegIndicator(veg = item.veg, size = 15.dp)
                            Text(
                                text = item.category.ifBlank { "Specialty" },
                                style = MaterialTheme.typography.labelMedium,
                                color = accent.textMuted
                            )
                            if (item.recommended) {
                                Surface(
                                    color = accent.tint,
                                    shape = RoundedCornerShape(QuickiRadius.pill)
                                ) {
                                    Text(
                                        text = "Bestseller",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp
                            ),
                            color = accent.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = accent.offer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = String.format("%.1f", item.rating),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary
                            )
                            if (!effectiveLabel.isNullOrBlank()) {
                                Text(
                                    text = "• $effectiveLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted
                                )
                            }
                            if (effectiveStock in 1L..5L) {
                                Text(
                                    text = "• Only $effectiveStock left",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accent.danger
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatRupees(effectivePrice),
                                style = PriceTextStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
                                color = accent.textPrimary
                            )
                            if (effectiveMrp > effectivePrice) {
                                val pctOff = (((effectiveMrp - effectivePrice) * 100) / effectiveMrp).toInt()
                                Text(
                                    text = formatRupees(effectiveMrp),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = accent.textMuted
                                )
                                if (pctOff > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(QuickiRadius.pill),
                                        color = Color(0xFFE7F7EE)
                                    ) {
                                        Text(
                                            text = "$pctOff% OFF",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFF0B7A43),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (!item.description.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = accent.textMuted
                            )
                        }

                        if (item.variants.size > 1) {
                            Spacer(Modifier.height(16.dp))
                            HorizontalDivider(color = accent.divider)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Choose option / pack size",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.textPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(item.variants, key = { it.id }) { variant ->
                                    val isSelected = selectedVariant?.id == variant.id
                                    Surface(
                                        onClick = {
                                            selectedVariant = variant
                                            val maxAllowed = variant.stock.toInt().coerceAtLeast(1)
                                            if (quantity > maxAllowed) quantity = maxAllowed
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) accent.tint else accent.surfaceSoft,
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) accent.primary else accent.divider
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("variant_chip_${variant.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = variant.name,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) accent.primary else accent.textPrimary
                                            )
                                            Text(
                                                text = formatRupees(variant.price),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (item.addOns.isNotEmpty()) {
                            Spacer(Modifier.height(18.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = accent.surfaceSoft,
                                border = BorderStroke(1.dp, accent.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "Customise your order",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accent.textPrimary
                                            )
                                            Text(
                                                text = if (selectedAddOns.isEmpty()) "Select optional extras" else "${selectedAddOns.size} selected",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent.textMuted
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(QuickiRadius.pill),
                                            color = if (selectedAddOns.isEmpty()) Color.White else accent.tint,
                                            border = BorderStroke(1.dp, if (selectedAddOns.isEmpty()) accent.divider else accent.primary.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = if (selectedAddOns.isEmpty()) "OPTIONAL" else "CUSTOMISED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                                color = if (selectedAddOns.isEmpty()) accent.textMuted else accent.primary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    item.addOns.forEach { addOn ->
                                        val checked = addOn in selectedAddOns
                                        Surface(
                                            onClick = {
                                                if (checked) selectedAddOns.remove(addOn) else selectedAddOns.add(addOn)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White,
                                            shadowElevation = if (checked) 2.dp else 0.dp,
                                            border = BorderStroke(
                                                width = if (checked) 1.5.dp else 1.dp,
                                                color = if (checked) accent.primary else accent.divider
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(if (checked) accent.primary else accent.surfaceSoft)
                                                        .border(
                                                            width = if (checked) 0.dp else 1.5.dp,
                                                            color = if (checked) Color.Transparent else accent.divider,
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (checked) {
                                                        Icon(
                                                            Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = addOn.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = accent.textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                                    color = if (checked) accent.tint else accent.surfaceSoft
                                                ) {
                                                    Text(
                                                        text = "+${formatRupees(addOn.price)}",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = if (checked) accent.primary else accent.textPrimary,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                    }
                }
            }

            // Pinned bottom CTA: compact qty stepper + bold "Add Item • ₹total"
            Surface(
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QtyStepper(
                        quantity = quantity,
                        maxQuantity = effectiveStock.toInt().coerceAtLeast(1),
                        onDecrement = { if (quantity > 1) quantity-- },
                        onIncrement = { if (quantity < effectiveStock) quantity++ },
                        testTagPrefix = "sheet_qty"
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        val canOrder = storeOpen && effectiveStock > 0L
                        PrimaryButton(
                            text = when {
                                !storeOpen -> "Store Closed"
                                effectiveStock > 0L -> "Add Item • ${formatRupees(lineTotal)}"
                                else -> "Out of Stock"
                            },
                            enabled = canOrder,
                            onClick = {
                                if (onAddVariantToCart != null) {
                                    onAddVariantToCart(selectedVariant, selectedAddOns.toList(), quantity)
                                } else {
                                    onAddToCart(selectedAddOns.toList(), quantity)
                                }
                            },
                            testTag = "sheet_add_to_cart"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FavouritesScreen(
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    cart: CartState,
    config: AppConfig,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenCart: () -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onAddItemWithVariant: ((Store, StoreItem, List<ItemAddOn>, Int, ItemVariant?) -> Unit)? = null,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onToggleFavoriteItem: (String) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val favIds = userProfile?.favoriteStoreIds.orEmpty()
    val favItemKeys = userProfile?.favoriteItemKeys.orEmpty()
    val allStores = (storesState as? UiState.Success)?.data.orEmpty()
    val storeMap = remember(allStores) { allStores.associateBy { it.id } }
    val favStores = allStores.filter { it.id in favIds }
    val favItems = (allItemsState as? UiState.Success)?.data.orEmpty()
        .filter { it.favoriteKey in favItemKeys }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                title = "Favourites",
                onBack = onBack,
                showBottomDivider = true
            )
            if (favStores.isEmpty() && favItems.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.FavoriteBorder,
                    title = "No favourites yet",
                    subtitle = "Tap the heart on any restaurant, grocery store, dish, or product to save it here."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (favItems.isNotEmpty()) {
                        item {
                            Text(
                                text = "Saved Dishes & Groceries (${favItems.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textMuted
                            )
                        }
                        items(favItems, key = { "fav_item_${it.favoriteKey}" }) { item ->
                            val store = storeMap[item.storeId]
                            val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                            CatalogItemRowCard(
                                item = item,
                                store = store,
                                qtyInCart = qty,
                                isFav = true,
                                onToggleFav = { onToggleFavoriteItem(item.favoriteKey) },
                                onOpenDetail = { if (store != null) detailPair = store to item },
                                onOpenStore = { if (store != null) onOpenStore(store) },
                                onAdd = {
                                    if (store != null) {
                                        if (item.variants.size > 1 || item.addOns.isNotEmpty()) detailPair = store to item
                                        else onAddItem(store, item, emptyList(), 1)
                                    }
                                },
                                onDecrement = { onDecrementItem(item.id) }
                            )
                        }
                    }
                    if (favStores.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Saved Stores & Restaurants (${favStores.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textMuted
                            )
                        }
                        items(favStores, key = { it.id }) { store ->
                            StoreSummaryCard(
                                store = store,
                                isFavorite = true,
                                onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                onClick = { onOpenStore(store) }
                            )
                        }
                    }
                }
            }
        }

        StickyCartBar(
            cart = cart,
            config = config,
            onOpenCart = onOpenCart,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    detailPair?.let { (store, item) ->
        ItemDetailAndAddOnSheet(
            item = item,
            isFav = item.favoriteKey in favItemKeys,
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
            },
            storeOpen = store.open
        )
    }
}
