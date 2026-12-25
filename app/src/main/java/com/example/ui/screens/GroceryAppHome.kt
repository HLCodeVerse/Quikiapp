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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.formatRupees
import com.example.data.model.CartState
import com.example.data.model.CategoryItem
import com.example.data.model.ItemAddOn
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.Vertical
import com.example.data.seed.QuickiSeedData
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.HomeLoadingSkeleton
import com.example.ui.components.QtyStepper
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.RestaurantCard
import com.example.ui.components.VegIndicator
import com.example.ui.components.photoDrawableForKey
import com.example.ui.theme.GroceryDark
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing

@Composable
fun GroceryAppHome(
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    cart: CartState,
    favStores: List<String>,
    isSeeding: Boolean,
    onOpenSearch: () -> Unit,
    onOpenDeals: () -> Unit,
    onOpenSubcategory: (Vertical, String) -> Unit,
    onOpenCatalogMode: (Vertical, String) -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenItemDetail: (Store, StoreItem) -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onSeedDemo: () -> Unit,
    onRetry: () -> Unit,
    categories: List<CategoryItem> = emptyList()
) {
    val accent = LocalQuickiAccent.current
    val storesList = (storesState as? UiState.Success)?.data.orEmpty()
    val groceryStores = remember(storesList) {
        storesList.filter { it.vertical.equals(Vertical.GROCERY.name, ignoreCase = true) }
    }
    val storeMap = remember(storesList) { storesList.associateBy { it.id } }
    val allItems = (allItemsState as? UiState.Success)?.data.orEmpty()
    val groceryItems = remember(allItems) {
        allItems.filter { it.vertical.equals(Vertical.GROCERY.name, ignoreCase = true) }
    }
    val fastestEta = remember(groceryStores) {
        groceryStores.minOfOrNull { it.etaMinutes } ?: 12L
    }
    val flashShelfItems = remember(groceryItems) {
        groceryItems.sortedByDescending { (it.mrp - it.price) }.take(10)
    }
    val under99Items = remember(groceryItems) {
        groceryItems.filter { it.price <= 99L }.sortedBy { it.price }.take(10)
    }

    val cartQtyByItemId = remember(cart.items) {
        cart.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }
    val groceryBannerBrush = remember { Brush.horizontalGradient(listOf(GroceryPrimary, GroceryDark)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(top = 10.dp, bottom = 110.dp)
    ) {
        // 1. Green gradient Offer Banner with produce cutout bleeding off the right edge
        item(key = "grocery_banner", contentType = "banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuickiSpacing.screenHorizontal)
                    .height(148.dp)
                    .clip(RoundedCornerShape(QuickiRadius.card))
                    .background(groceryBannerBrush)
                    .clickable {
                        onOpenSubcategory(
                            Vertical.GROCERY,
                            QuickiSeedData.grocerySubcategories.firstOrNull()?.label ?: "Fruits & Veg"
                        )
                    }
                    .testTag("grocery_crate_showcase")
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(160.dp)
                        .align(Alignment.CenterEnd)
                        .offset(x = 34.dp, y = 4.dp)
                ) {
                    QuickiShowcaseImage(
                        drawableRes = R.drawable.img_onboard_grocery_bowl,
                        contentDescription = "Fresh groceries delivered fast",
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
                            text = "Fresh in $fastestEta Min",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Up to 30% OFF farm greens & daily staples",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 2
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
                                text = "Shop Now",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = GroceryPrimary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = GroceryPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Shop By Aisle 4-column category grid
        item(key = "grocery_aisles", contentType = "aisles_grid") {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shop by Category",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.textPrimary
                )
                TextButton(onClick = {
                    onOpenSubcategory(Vertical.GROCERY, "ALL")
                }) {
                    Text(
                        text = "See All",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = GroceryPrimary
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = GroceryPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            val liveGroceryCats = remember(categories) {
                categories.filter { it.vertical.equals(Vertical.GROCERY.name, ignoreCase = true) }
            }
            if (liveGroceryCats.isNotEmpty()) {
                val liveRows = liveGroceryCats.take(7).chunked(4)
                Column(
                    modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    liveRows.forEachIndexed { idx, rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCats.forEach { cat ->
                                GroceryAisleCard(
                                    label = cat.name,
                                    imageKey = cat.imageKey ?: "groc_veg",
                                    onClick = { onOpenSubcategory(Vertical.GROCERY, cat.name) },
                                    modifier = Modifier.weight(1f).testTag("home_subcat_${cat.id}")
                                )
                            }
                            if (idx == liveRows.lastIndex) {
                                GroceryAisleCard(
                                    label = "Deals",
                                    imageKey = null,
                                    isDeals = true,
                                    onClick = onOpenDeals,
                                    modifier = Modifier.weight(1f).testTag("grocery_aisle_deals")
                                )
                            }
                        }
                    }
                }
            } else {
                val aisles = QuickiSeedData.grocerySubcategories
                val row1 = aisles.take(4)
                val row2 = aisles.drop(4).take(3)
                Column(
                    modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row1.forEach { sub ->
                            GroceryAisleCard(
                                label = sub.label,
                                imageKey = sub.imageKey,
                                onClick = { onOpenSubcategory(Vertical.GROCERY, sub.label) },
                                modifier = Modifier.weight(1f).testTag("home_subcat_${sub.id}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row2.forEach { sub ->
                            GroceryAisleCard(
                                label = sub.label,
                                imageKey = sub.imageKey,
                                onClick = { onOpenSubcategory(Vertical.GROCERY, sub.label) },
                                modifier = Modifier.weight(1f).testTag("home_subcat_${sub.id}")
                            )
                        }
                        GroceryAisleCard(
                            label = "Deals",
                            imageKey = null,
                            isDeals = true,
                            onClick = onOpenDeals,
                            modifier = Modifier.weight(1f).testTag("grocery_aisle_deals")
                        )
                    }
                }
            }
        }

        // 3. Express Dark Stores — sleek horizontal carousel
        item(key = "grocery_stores_hdr", contentType = "section_header") {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nearby Dark Stores",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.textPrimary
                )
                TextButton(onClick = { onOpenCatalogMode(Vertical.GROCERY, "STORES") }) {
                    Text(
                        text = "See All",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = GroceryPrimary
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = GroceryPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        when (storesState) {
            is UiState.Loading -> item(key = "grocery_loading", contentType = "skeleton") { HomeLoadingSkeleton() }
            is UiState.Error -> item(key = "grocery_error", contentType = "error") { ErrorStateView(storesState.message, onRetry) }
            is UiState.Success -> {
                if (groceryStores.isEmpty()) {
                    item(key = "grocery_seed", contentType = "seed") { SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo) }
                } else {
                    item(key = "grocery_stores_row", contentType = "store_carousel") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(groceryStores, key = { it.id }) { store ->
                                val reviewLabel = if (store.reviewCount >= 1000L) "${store.reviewCount / 1000}k+"
                                else if (store.reviewCount > 0L) "${store.reviewCount}" else ""
                                RestaurantCard(
                                    name = store.name,
                                    imageKey = store.imageKey,
                                    rating = store.rating,
                                    ratingCountLabel = reviewLabel,
                                    etaLabel = "${store.etaMinutes} min",
                                    isFavorite = store.id in favStores,
                                    offerBadge = store.offerBadge,
                                    subtitle = store.cuisineOrCategory,
                                    onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                    onClick = { onOpenStore(store) },
                                    testTag = "store_card_${store.id}",
                                    modifier = Modifier
                                        .width(268.dp)
                                        .height(156.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4b. Under ₹99 Daily Essentials horizontal strip
        if (under99Items.isNotEmpty()) {
            item(key = "grocery_under_99", contentType = "under99_strip") {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Under ₹99 · Daily Essentials",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent.textPrimary
                    )
                    TextButton(onClick = { onOpenCatalogMode(Vertical.GROCERY, "BESTSELLERS") }) {
                        Text(
                            text = "See All",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = GroceryPrimary
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(under99Items, key = { "u99_${it.id}" }, contentType = { "grocery_card" }) { item ->
                        val store = storeMap[item.storeId]
                        val qty = cartQtyByItemId[item.id] ?: 0
                        GroceryProductCard(
                            item = item,
                            storeName = store?.name.orEmpty(),
                            qtyInCart = qty,
                            onOpenDetail = { if (store != null) onOpenItemDetail(store, item) },
                            onAdd = { if (store != null) onAddItem(store, item, emptyList(), 1) },
                            onDecrement = { onDecrementItem(item.id) },
                            modifier = Modifier.width(160.dp)
                        )
                    }
                }
            }
        }

        // 5. 2-Column Fresh Picks Product Grid with weight, MRP strikethrough, price, and ADD → QtyStepper
        if (flashShelfItems.isNotEmpty()) {
            item(key = "grocery_bestsellers_hdr", contentType = "section_header") {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = QuickiSpacing.screenHorizontal, end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bestsellers & Offers",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent.textPrimary
                    )
                    TextButton(onClick = { onOpenCatalogMode(Vertical.GROCERY, "BESTSELLERS") }) {
                        Text(
                            text = "See All",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = GroceryPrimary
                        )
                    }
                }
            }

            val rows = flashShelfItems.chunked(2)
            items(
                items = rows,
                key = { pair -> "grow_${pair.first().id}" },
                contentType = { "grocery_row_2col" }
            ) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { item ->
                        val store = storeMap[item.storeId]
                        val qty = cartQtyByItemId[item.id] ?: 0
                        GroceryProductCard(
                            item = item,
                            storeName = store?.name.orEmpty(),
                            qtyInCart = qty,
                            onOpenDetail = { if (store != null) onOpenItemDetail(store, item) },
                            onAdd = { if (store != null) onAddItem(store, item, emptyList(), 1) },
                            onDecrement = { onDecrementItem(item.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GroceryAisleCard(
    label: String,
    imageKey: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDeals: Boolean = false
) {
    val accent = LocalQuickiAccent.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isDeals) GroceryTint else accent.surfaceSoft,
            border = if (isDeals) BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.25f)) else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (imageKey != null && !isDeals) {
                    CategoryThumbnailImage(
                        imageKey = imageKey,
                        contentDescription = label,
                        cornerRadius = 14.dp,
                        modifier = Modifier.size(62.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.LocalOffer,
                        contentDescription = label,
                        tint = GroceryPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isDeals) GroceryPrimary else accent.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GroceryProductCard(
    item: StoreItem,
    storeName: String,
    qtyInCart: Int,
    onOpenDetail: () -> Unit,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    val photoRes = photoDrawableForKey(item.imageKey)
    val pctOff = if (item.mrp > item.price && item.mrp > 0L) {
        (((item.mrp - item.price) * 100) / item.mrp).toInt()
    } else 0

    Card(
        shape = RoundedCornerShape(QuickiRadius.card),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, accent.divider),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
            .clip(RoundedCornerShape(QuickiRadius.card))
            .clickable(onClick = onOpenDetail)
            .testTag("grocery_shelf_${item.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(QuickiRadius.image))
                    .background(GroceryTint)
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
                    VegIndicator(veg = item.veg, size = 12.dp)
                }
                if (pctOff >= 5) {
                    Surface(
                        color = GroceryPrimary,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    ) {
                        Text(
                            text = "$pctOff% OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.unitLabel?.takeIf { it.isNotBlank() } ?: storeName.ifBlank { "1 pack" },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = GroceryPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Spacer(Modifier.height(8.dp))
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
                        testTagPrefix = "grocery_qty_${item.id}"
                    )
                } else {
                    Surface(
                        onClick = onAdd,
                        enabled = item.stock > 0L,
                        shape = RoundedCornerShape(10.dp),
                        color = GroceryTint,
                        border = BorderStroke(1.dp, GroceryPrimary),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("grocery_qty_${item.id}_add")
                    ) {
                        Text(
                            text = if (item.stock > 0L) "ADD" else "OUT",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (item.stock > 0L) GroceryPrimary else accent.textMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}
