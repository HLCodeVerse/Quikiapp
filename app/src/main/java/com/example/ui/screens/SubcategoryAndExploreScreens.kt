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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatRupees
import com.example.data.model.AppConfig
import com.example.data.model.CartState
import com.example.data.model.CategoryBrowseResult
import com.example.data.model.CategoryItem
import com.example.data.model.Coupon
import com.example.data.model.ItemAddOn
import com.example.data.model.ItemVariant
import com.example.data.model.ServicePackage
import com.example.data.model.ServiceProvider
import com.example.data.model.ServiceType
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Vertical
import com.example.ui.components.CategoriesLoadingSkeleton
import com.example.ui.components.CategoryCircle
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuantityStepper
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StickyCartBar
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.TopBar
import com.example.ui.components.VegIndicator
import com.example.ui.components.photoDrawableForKey
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing

@Composable
fun CatalogItemRowCard(
    item: StoreItem,
    store: Store?,
    qtyInCart: Int,
    isFav: Boolean,
    onToggleFav: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenStore: () -> Unit,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val pctOff = if (item.mrp > item.price && item.mrp > 0L) {
        (((item.mrp - item.price) * 100) / item.mrp).toInt()
    } else 0

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("catalog_item_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VegIndicator(veg = item.veg, size = 14.dp)
                        if (pctOff >= 10) {
                            OfferPill("$pctOff% OFF")
                        } else if (item.recommended) {
                            Surface(color = accent.offerTint, shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = "POPULAR",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.offerText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        RatingBadge(item.rating, compact = true)
                    }
                    Icon(
                        imageVector = if (isFav) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Save ${item.name}",
                        tint = if (isFav) accent.primary else accent.textMuted,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleFav)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!item.unitLabel.isNullOrBlank()) {
                    Text(item.unitLabel, style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                }
                if (store != null) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenStore)
                            .padding(vertical = 2.dp)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = accent.primary, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${store.name} • ${store.etaMinutes}m",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatRupees(item.price),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent.textPrimary
                    )
                    if (item.mrp > item.price) {
                        Text(
                            text = formatRupees(item.mrp),
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = accent.textMuted
                        )
                        Text(
                            text = "Save ${formatRupees(item.mrp - item.price)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF0B7A43)
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StoreVisualTile(
                    imageKey = item.imageKey ?: store?.imageKey ?: "food_curry",
                    imageUrl = item.imageUrl ?: store?.imageUrl,
                    accentHex = store?.accentHex ?: if (item.veg) "#0B7A43" else "#D93A24",
                    iconSize = 26.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(80.dp)
                )
                Spacer(Modifier.height(6.dp))
                QuantityStepper(
                    quantity = qtyInCart,
                    maxStock = item.stock.toInt(),
                    onAdd = onAdd,
                    onRemove = onDecrement,
                    testTagPrefix = "cat_${item.id}"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubcategoryExplorerScreen(
    vertical: Vertical,
    initialSubcategory: String,
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    cart: CartState,
    config: AppConfig,
    userProfile: UserProfile?,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onBack: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenCart: () -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onAddItemWithVariant: ((Store, StoreItem, List<ItemAddOn>, Int, ItemVariant?) -> Unit)? = null,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onRetry: () -> Unit,
    categories: List<CategoryItem> = emptyList(),
    categoryBrowseState: UiState<CategoryBrowseResult> = UiState.Loading,
    isApiMode: Boolean = false,
    onRetryCategory: () -> Unit = {}
) {
    val accent = LocalQuickiAccent.current
    val liveCategoryBrowse = (categoryBrowseState as? UiState.Success<CategoryBrowseResult>)?.data
    val allItemsForVertical = remember(allItemsState, vertical, liveCategoryBrowse) {
        val baseItems = (allItemsState as? UiState.Success)?.data.orEmpty()
            .filter { it.vertical.equals(vertical.name, ignoreCase = true) }
        if (isApiMode && liveCategoryBrowse != null) {
            liveCategoryBrowse.items.filter { it.vertical.equals(vertical.name, ignoreCase = true) }.ifEmpty { baseItems }
        } else {
            baseItems
        }
    }
    val subcats = remember(vertical, categories, allItemsForVertical) {
        val fromTable = categories.filter { it.vertical.equals(vertical.name, ignoreCase = true) }
        if (fromTable.isNotEmpty()) {
            fromTable
        } else {
            allItemsForVertical
                .filter { it.category.isNotBlank() }
                .groupBy { it.category.trim().lowercase() }
                .entries
                .mapIndexed { idx, (slug, items) ->
                    val first = items.first()
                    CategoryItem(
                        id = "cat_$slug",
                        name = first.category.trim(),
                        slug = slug,
                        vertical = vertical.name,
                        imageUrl = first.imageUrl,
                        imageKey = first.imageKey,
                        sortOrder = idx.toLong()
                    )
                }
        }
    }
    val startsAll = initialSubcategory.isBlank() || initialSubcategory.equals("ALL", ignoreCase = true)
    var selectedSubcat by remember(vertical, initialSubcategory, subcats) {
        mutableStateOf(
            if (startsAll) null
            else subcats.find {
                it.name.equals(initialSubcategory, ignoreCase = true) ||
                    it.id.equals(initialSubcategory, ignoreCase = true) ||
                    it.slug.equals(initialSubcategory, ignoreCase = true)
            }
        )
    }
    var vegOnly by remember { mutableStateOf(false) }
    var under200 by remember { mutableStateOf(false) }
    var sortLowToHigh by remember { mutableStateOf(false) }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }

    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()
    val cartQtyByItemId = remember(cart.items) {
        cart.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }
    val pullState = rememberPullToRefreshState()

    val subcatStats = remember(subcats, allItemsForVertical) {
        subcats.associate { sub ->
            val matching = allItemsForVertical.filter { item ->
                (!item.categoryId.isNullOrBlank() && item.categoryId == sub.id) ||
                    item.category.equals(sub.name, ignoreCase = true) ||
                    item.category.equals(sub.slug, ignoreCase = true)
            }
            sub.id to (matching.size to matching.minOfOrNull { it.price })
        }
    }
    val softTints = remember(vertical) {
        if (vertical == Vertical.GROCERY) {
            listOf(Color(0xFFEEF9F2), Color(0xFFF3F7FF), Color(0xFFFFF6EA), Color(0xFFF4F1FE))
        } else {
            listOf(Color(0xFFFFF4EC), Color(0xFFFFF0F3), Color(0xFFF4F8EE), Color(0xFFF3F1FF))
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Crisp clean header with subtle tint
            Surface(color = Color.White, shadowElevation = 0.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopBar(
                        title = selectedSubcat?.name ?: "${vertical.label} Categories",
                        onBack = onBack,
                        showBottomDivider = false,
                        trailing = {
                            if (selectedSubcat != null) {
                                IconButton(
                                    onClick = { selectedSubcat = null },
                                    modifier = Modifier.testTag("subcat_show_all_grid")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GridView,
                                        contentDescription = "View all categories",
                                        tint = accent.primary
                                    )
                                }
                            }
                        }
                    )

                    // Circular photo switcher strip matching Home's circular category design
                    if (selectedSubcat != null && subcats.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "subcat_circle_all") {
                                CategoryCircle(
                                    label = "All",
                                    imageKey = null,
                                    iconOverride = Icons.Filled.Apps,
                                    selected = false,
                                    size = 54.dp,
                                    onClick = { selectedSubcat = null },
                                    modifier = Modifier.testTag("subcat_pill_all")
                                )
                            }
                            items(subcats, key = { it.id }) { sub ->
                                CategoryCircle(
                                    label = sub.name,
                                    imageKey = sub.imageKey,
                                    imageUrl = sub.imageUrl,
                                    selected = selectedSubcat?.id == sub.id,
                                    size = 54.dp,
                                    badgeCount = subcatStats[sub.id]?.first ?: 0,
                                    onClick = { selectedSubcat = sub },
                                    modifier = Modifier.testTag("subcat_pill_${sub.id}")
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (vertical == Vertical.FOOD) {
                                item(key = "chip_veg") {
                                    CategoryFilterPill("Veg Only", vegOnly) { vegOnly = !vegOnly }
                                }
                            }
                            item(key = "chip_under200") {
                                CategoryFilterPill("Under ₹200", under200) { under200 = !under200 }
                            }
                            item(key = "chip_low_high") {
                                CategoryFilterPill("Price: Low to High", sortLowToHigh) { sortLowToHigh = !sortLowToHigh }
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFFF0F1F5))
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                state = pullState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullState,
                        isRefreshing = isRefreshing,
                        color = accent.primary,
                        containerColor = Color.White,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                when {
                    storesState is UiState.Loading || allItemsState is UiState.Loading -> CategoriesLoadingSkeleton()
                    storesState is UiState.Error -> ErrorStateView(storesState.message, onRetry)
                    allItemsState is UiState.Error -> ErrorStateView(allItemsState.message, onRetry)
                    else -> {
                        val stores = remember(storesState, vertical) {
                            (storesState as? UiState.Success)?.data.orEmpty()
                                .filter { it.vertical.equals(vertical.name, ignoreCase = true) }
                        }
                        val storeMap = remember(stores) { stores.associateBy { it.id } }
                        val activeCat = selectedSubcat
                        val filteredItems = remember(allItemsForVertical, activeCat, vegOnly, under200, sortLowToHigh) {
                            allItemsForVertical
                                .filter { item ->
                                    val matchesCat = activeCat == null ||
                                        (!item.categoryId.isNullOrBlank() && item.categoryId == activeCat.id) ||
                            item.category.equals(activeCat.name, ignoreCase = true) ||
                                        item.category.equals(activeCat.slug, ignoreCase = true)
                                    val matchesVeg = !vegOnly || item.veg
                                    val matchesPrice = !under200 || item.price <= 200L
                                    matchesCat && matchesVeg && matchesPrice
                                }
                                .let { list ->
                                    if (sortLowToHigh) list.sortedBy { it.price }
                                    else list.sortedByDescending { it.recommended }
                                }
                        }

                        val matchingStores = remember(stores, filteredItems) {
                            val ids = filteredItems.map { it.storeId }.toSet()
                            stores.filter { it.id in ids }
                        }

                        AnimatedContent(
                            targetState = selectedSubcat?.id ?: "ALL_GRID",
                            transitionSpec = { fadeIn(tween(190)) togetherWith fadeOut(tween(130)) },
                            label = "subcat_content_switch"
                        ) { _ ->
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Clean airy 3-column pastel visual Categories Grid (Blinkit/Zepto aesthetic)
                                if (selectedSubcat == null && subcats.isNotEmpty()) {
                                    item(key = "all_cats_header", contentType = "header") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Explore ${vertical.label}",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = accent.textPrimary
                                                )
                                                Text(
                                                    text = "${subcats.size} categories • ${allItemsForVertical.size} picks available",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = accent.textMuted
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(QuickiRadius.pill),
                                                color = accent.tint
                                            ) {
                                                Text(
                                                    text = "${allItemsForVertical.size} items",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = accent.primary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    val rows = subcats.chunked(3)
                                    items(rows.size, key = { "cat_grid_row_$it" }, contentType = { "cat_row_3col" }) { rowIdx ->
                                        val rowItems = rows[rowIdx]
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEachIndexed { colIdx, sub ->
                                                val stats = subcatStats[sub.id]
                                                val count = stats?.first ?: 0
                                                val minPrice = stats?.second
                                                val tintColor = softTints[(rowIdx * 3 + colIdx) % softTints.size]
                                                val photoRes = remember(sub.imageKey) { photoDrawableForKey(sub.imageKey) }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .clickable { selectedSubcat = sub }
                                                        .padding(bottom = 4.dp)
                                                        .testTag("cat_grid_card_${sub.id}")
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(20.dp),
                                                        color = tintColor,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(1f)
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.fillMaxSize().padding(10.dp)
                                                        ) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = Color.White,
                                                                shadowElevation = 2.dp,
                                                                modifier = Modifier.fillMaxSize()
                                                            ) {
                                                                if (!sub.imageUrl.isNullOrBlank() || photoRes != null) {
                                                                    QuickiShowcaseImage(
                                                                        drawableRes = photoRes ?: 0,
                                                                        imageUrl = sub.imageUrl,
                                                                        contentDescription = sub.name,
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier.fillMaxSize()
                                                                    )
                                                                } else {
                                                                    CategoryThumbnailImage(
                                                                        imageKey = sub.imageKey,
                                                                        imageUrl = sub.imageUrl,
                                                                        contentDescription = sub.name,
                                                                        cornerRadius = 50.dp,
                                                                        modifier = Modifier.fillMaxSize()
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Spacer(Modifier.height(7.dp))
                                                    Text(
                                                        text = sub.name,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.5.sp
                                                        ),
                                                        color = accent.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    Text(
                                                        text = when {
                                                            count > 0 && minPrice != null -> "$count items · ${formatRupees(minPrice)}+"
                                                            count > 0 -> "$count items"
                                                            else -> "View category"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                        color = accent.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                            repeat(3 - rowItems.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }

                                    item(key = "all_items_divider", contentType = "header") {
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Popular in ${vertical.label}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accent.textPrimary
                                            )
                                            Text(
                                                text = "${filteredItems.size} items",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = accent.textMuted
                                            )
                                        }
                                    }
                                } else if (filteredItems.isEmpty()) {
                                    item(key = "empty_subcat", contentType = "empty") {
                                        EmptyStateView(
                                            icon = Icons.Filled.ShoppingBag,
                                            title = "No items in ${selectedSubcat?.name ?: "this aisle"}",
                                            subtitle = "Try turning off filters or picking another category.",
                                            actionLabel = "Clear Filters",
                                            onAction = {
                                                vegOnly = false
                                                under200 = false
                                                sortLowToHigh = false
                                            }
                                        )
                                    }
                                } else {
                                    item(key = "subcat_count_header", contentType = "header") {
                                        val minP = filteredItems.minOfOrNull { it.price } ?: 0L
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = selectedSubcat?.name.orEmpty(),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accent.textPrimary
                                            )
                                            Text(
                                                text = "${filteredItems.size} items · from ${formatRupees(minP)}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent.primary
                                            )
                                        }
                                    }
                                }

                                if (filteredItems.isNotEmpty()) {
                                    items(filteredItems, key = { "${it.storeId}_${it.id}" }, contentType = { "catalog_row" }) { item ->
                                        val store = storeMap[item.storeId]
                                        val qty = cartQtyByItemId[item.id] ?: 0
                                        CatalogItemRowCard(
                                            item = item,
                                            store = store,
                                            qtyInCart = qty,
                                            isFav = item.favoriteKey in favItems,
                                            onToggleFav = { onToggleFavoriteItem(item.favoriteKey) },
                                            onOpenDetail = { if (store != null) detailPair = store to item },
                                            onOpenStore = { if (store != null) onOpenStore(store) },
                                            onAdd = {
                                                if (store != null) {
                                                    if (item.variants.size > 1 || item.addOns.isNotEmpty()) detailPair = store to item
                                                    else onAddItem(store, item, emptyList(), 1)
                                                }
                                            },
                                            onDecrement = { onDecrementItem(item.id) },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }

                                if (selectedSubcat != null && matchingStores.isNotEmpty()) {
                                    item(key = "matching_stores_header", contentType = "header") {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Stores serving ${selectedSubcat?.name ?: vertical.label} (${matchingStores.size})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textMuted
                                        )
                                    }
                                    items(matchingStores, key = { "sub_s_${it.id}" }, contentType = { "store_card" }) { s ->
                                        StoreSummaryCard(
                                            store = s,
                                            isFavorite = s.id in favStores,
                                            onToggleFavorite = { onToggleFavoriteStore(s.id) },
                                            onClick = { onOpenStore(s) },
                                            modifier = Modifier.animateItem()
                                        )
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
            },
            storeOpen = store.open
        )
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val bg by animateColorAsState(
        targetValue = if (selected) accent.primary else accent.surfaceSoft,
        animationSpec = tween(160),
        label = "cat_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else accent.textPrimary,
        animationSpec = tween(160),
        label = "cat_pill_fg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(QuickiRadius.pill),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, accent.border),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("subcat_filter_${label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}


@Composable
fun DealsAndOffersScreen(
    couponsState: UiState<List<Coupon>>,
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    cart: CartState,
    config: AppConfig,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onApplyCoupon: (Coupon) -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenCart: () -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onAddItemWithVariant: ((Store, StoreItem, List<ItemAddOn>, Int, ItemVariant?) -> Unit)? = null,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var filterVert by remember { mutableStateOf<Vertical?>(null) }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    val context = androidx.compose.ui.platform.LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                title = "Offers",
                onBack = onBack,
                showBottomDivider = true
            )

            LazyColumn(
                contentPadding = PaddingValues(
                    start = QuickiSpacing.screenHorizontal,
                    end = QuickiSpacing.screenHorizontal,
                    top = 14.dp,
                    bottom = 110.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (couponsState is UiState.Success && couponsState.data.isNotEmpty()) {
                    item {
                        Text(
                            text = "Available Coupons",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary
                        )
                    }
                    items(couponsState.data, key = { it.id }) { coupon ->
                        Card(
                            shape = RoundedCornerShape(QuickiRadius.card),
                            colors = CardDefaults.cardColors(containerColor = accent.tint),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.22f)),
                            elevation = CardDefaults.cardElevation(0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalOffer,
                                                contentDescription = null,
                                                tint = accent.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = coupon.code,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accent.primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Min ${formatRupees(coupon.minOrder)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent.textMuted
                                    )
                                }
                                Text(
                                    text = coupon.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textPrimary
                                )
                                if (!coupon.description.isNullOrBlank()) {
                                    Text(
                                        text = coupon.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textMuted
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Quiki Coupon", coupon.code))
                                            Toast.makeText(context, "Copied ${coupon.code}", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(QuickiRadius.pill),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("coupon_copy_${coupon.code}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = accent.primary, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Copy", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent.primary)
                                        }
                                    }
                                    Button(
                                        onClick = { onApplyCoupon(coupon) },
                                        shape = RoundedCornerShape(QuickiRadius.pill),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("coupon_apply_${coupon.code}")
                                    ) {
                                        Text(
                                            text = if (cart.empty) "Use Code" else "Apply",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Price Drops",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "All", Vertical.FOOD to "Food", Vertical.GROCERY to "Grocery").forEach { (v, label) ->
                            val selected = filterVert == v
                            Surface(
                                onClick = { filterVert = v },
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                color = if (selected) accent.primary else accent.surfaceSoft
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else accent.textPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }

                when {
                    allItemsState is UiState.Loading -> item { ListLoadingSkeleton(3) }
                    allItemsState is UiState.Error -> item { ErrorStateView(allItemsState.message, onRetry) }
                    else -> {
                        val stores = (storesState as? UiState.Success)?.data.orEmpty().associateBy { it.id }
                        val discounted = (allItemsState as? UiState.Success)?.data.orEmpty()
                            .filter { item ->
                                item.mrp > item.price &&
                                    (filterVert == null || item.vertical.equals(filterVert!!.name, ignoreCase = true))
                            }
                            .sortedByDescending { ((it.mrp - it.price) * 100) / it.mrp.coerceAtLeast(1L) }

                        items(discounted, key = { "deal_${it.storeId}_${it.id}" }) { item ->
                            val store = stores[item.storeId]
                            val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                            CatalogItemRowCard(
                                item = item,
                                store = store,
                                qtyInCart = qty,
                                isFav = item.favoriteKey in favItems,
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
            },
            storeOpen = store.open
        )
    }
}

@Composable
private fun CatalogPremiumHero(
    vertical: Vertical,
    title: String,
    isBudget: Boolean,
    isStores: Boolean
) {
    val accent = LocalQuickiAccent.current
    val eyebrow = when {
        isBudget -> "SMART PICKS"
        isStores && vertical == Vertical.FOOD -> "NEARBY KITCHENS"
        isStores -> "LOCAL STORES"
        else -> "CURATED FOR YOU"
    }
    val subtitle = when {
        isBudget -> "Good food, thoughtful prices, ready when you are."
        isStores -> "Trusted places, clear delivery times, and easy reordering."
        else -> "Popular picks selected from your neighbourhood."
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = accent.primary,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catalog_premium_hero")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.primaryGradient)
                .padding(horizontal = 18.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                ),
                color = Color.White.copy(alpha = 0.78f)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                ),
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CatalogHeroBadge("Verified listings")
                CatalogHeroBadge(if (vertical == Vertical.FOOD) "Live ETAs" else "Easy checkout")
            }
        }
    }
}

@Composable
private fun CatalogHeroBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun CatalogModeScreen(
    vertical: Vertical,
    mode: String,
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
    onToggleFavoriteItem: (String) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val isBudget = mode == "BUDGET"
    val isStores = mode == "STORES"
    val title = when (mode) {
        "BUDGET" -> "${vertical.label} Under ₹199"
        "STORES" -> if (vertical == Vertical.GROCERY) "All Grocery Stores" else "All Restaurants"
        else -> "Popular ${vertical.label} Picks"
    }
    var vegOnly by remember { mutableStateOf(false) }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    Box(modifier = Modifier.fillMaxSize().background(accent.surfaceSoft)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(title = title, onBack = onBack, showBottomDivider = true)

            when {
                storesState is UiState.Loading || allItemsState is UiState.Loading -> ListLoadingSkeleton(4)
                storesState is UiState.Error -> ErrorStateView(storesState.message, onRetry)
                allItemsState is UiState.Error -> ErrorStateView(allItemsState.message, onRetry)
                else -> {
                    val stores = (storesState as? UiState.Success)?.data.orEmpty()
                        .filter { it.vertical.equals(vertical.name, ignoreCase = true) }
                    val storeMap = stores.associateBy { it.id }

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "catalog_premium_hero", contentType = "catalog_hero") {
                            CatalogPremiumHero(
                                vertical = vertical,
                                title = title,
                                isBudget = isBudget,
                                isStores = isStores
                            )
                        }

                        if (vertical == Vertical.FOOD) {
                            item {
                                FilterChip(
                                    selected = vegOnly,
                                    onClick = { vegOnly = !vegOnly },
                                    label = { Text("Veg Only") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.tint, selectedLabelColor = accent.primary)
                                )
                            }
                        }

                        if (isStores) {
                            val list = stores.filter { !vegOnly || it.vegOnly }
                            items(list, key = { it.id }) { s ->
                                StoreSummaryCard(
                                    store = s,
                                    isFavorite = s.id in favStores,
                                    onToggleFavorite = { onToggleFavoriteStore(s.id) },
                                    onClick = { onOpenStore(s) }
                                )
                            }
                        } else {
                            val items = (allItemsState as? UiState.Success)?.data.orEmpty()
                                .filter { it.vertical.equals(vertical.name, ignoreCase = true) }
                                .filter { !vegOnly || it.veg }
                                .filter { !isBudget || it.price <= 199L }
                                .let { if (isBudget) it.sortedBy { i -> i.price } else it.sortedByDescending { i -> i.recommended } }

                            items(items, key = { "mode_${it.storeId}_${it.id}" }) { item ->
                                val store = storeMap[item.storeId]
                                val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                                CatalogItemRowCard(
                                    item = item,
                                    store = store,
                                    qtyInCart = qty,
                                    isFav = item.favoriteKey in favItems,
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
            },
            storeOpen = store.open
        )
    }
}

@Composable
fun ServicePackagesScreen(
    serviceType: ServiceType,
    categoryId: String? = null,
    categoryTitle: String? = null,
    providersState: UiState<List<ServiceProvider>>,
    servicePackages: List<ServicePackage> = emptyList(),
    onBack: () -> Unit,
    onSelectProvider: (ServiceProvider, ServicePackage?) -> Unit,
    onViewAllPros: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val packages = remember(serviceType, categoryId, servicePackages) {
        servicePackages.filter { pkg ->
            pkg.serviceType == serviceType &&
                (categoryId.isNullOrBlank() || pkg.categoryId == categoryId)
        }
    }
    val tags = remember(packages) { listOf("All") + packages.map { it.categoryTag }.distinct() }
    var selectedTag by remember(serviceType) { mutableStateOf("All") }
    val pros = (providersState as? UiState.Success)?.data.orEmpty()
        .filter { it.serviceType.equals(serviceType.name, ignoreCase = true) }
    val bestPro = pros.maxByOrNull { it.rating } ?: pros.firstOrNull()

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        TopBar(
            title = categoryTitle?.takeIf { it.isNotBlank() } ?: "${serviceType.label} Packages",
            onBack = onBack,
            showBottomDivider = true,
            trailing = {
                TextButton(onClick = onViewAllPros) {
                    Text("All (${pros.size})", color = accent.primary, fontWeight = FontWeight.Bold)
                }
            }
        )

        Surface(color = Color.White) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tags) { tag ->
                    val isSel = selectedTag == tag
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSel) GroceryPrimary else accent.background,
                        border = BorderStroke(1.dp, if (isSel) GroceryPrimary else accent.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedTag = tag }
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSel) Color.White else accent.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val filteredPkgs = if (selectedTag == "All") packages else packages.filter { it.categoryTag == selectedTag }
            items(filteredPkgs, key = { it.id }) { pkg ->
                val pctOff = if (pkg.mrp > pkg.price) (((pkg.mrp - pkg.price) * 100) / pkg.mrp) else 0
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, accent.border),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = GroceryTint, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = pkg.categoryTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GroceryPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent.textMuted)
                                Text("${pkg.durationMins} mins", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                            }
                        }
                        Text(pkg.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(formatRupees(pkg.price), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = GroceryPrimary)
                                    if (pkg.mrp > pkg.price) {
                                        Text(
                                            formatRupees(pkg.mrp),
                                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                            color = accent.textMuted
                                        )
                                    }
                                    if (pctOff > 0) OfferPill("$pctOff% OFF")
                                }
                                Text(
                                    text = if (bestPro != null) "With ${bestPro.name} (${bestPro.rating}★)" else "Includes verified visit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent.textMuted
                                )
                            }
                            Button(
                                onClick = {
                                    if (bestPro != null) onSelectProvider(bestPro, pkg)
                                    else onViewAllPros()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GroceryPrimary),
                                modifier = Modifier.testTag("book_pkg_${pkg.id}")
                            ) {
                                Text("Book • ${formatRupees(pkg.price)}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (pros.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Verified ${serviceType.label} Specialists (${pros.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent.textMuted)
                }
                items(pros, key = { it.id }) { pro ->
                    ProviderSummaryCard(provider = pro, onClick = { onSelectProvider(pro, null) })
                }
            }
        }
    }
}
