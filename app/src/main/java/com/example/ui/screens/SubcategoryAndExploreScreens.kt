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
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatRupees
import com.example.data.model.AppConfig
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
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuantityStepper
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StickyCartBar
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.TopBar
import com.example.ui.components.VegIndicator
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
                Box(modifier = Modifier.size(76.dp)) {
                    StoreVisualTile(
                        imageKey = item.imageKey ?: store?.imageKey ?: "food_curry",
                        accentHex = store?.accentHex ?: if (item.veg) "#0B7A43" else "#D93A24",
                        iconSize = 26.dp,
                        cornerRadius = 12.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = onToggleFav,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite ${item.name}",
                            tint = if (isFav) FoodPrimary else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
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

@Composable
fun SubcategoryExplorerScreen(
    vertical: Vertical,
    initialSubcategory: String,
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    cart: CartState,
    config: AppConfig,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenCart: () -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val subcats = remember(vertical) { QuickiSeedData.subcategoriesFor(vertical) }
    var selectedSubcat by remember(vertical, initialSubcategory) {
        mutableStateOf(
            subcats.find { it.label.equals(initialSubcategory, ignoreCase = true) || it.id.equals(initialSubcategory, ignoreCase = true) }
                ?: subcats.firstOrNull()
        )
    }
    var vegOnly by remember { mutableStateOf(false) }
    var under200 by remember { mutableStateOf(false) }
    var sortLowToHigh by remember { mutableStateOf(false) }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }

    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    Box(modifier = Modifier.fillMaxSize().background(accent.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                title = selectedSubcat?.label ?: vertical.label,
                onBack = onBack,
                showBottomDivider = true
            )

            // Horizontal Subcategory Switcher inside sub-screen
            if (subcats.isNotEmpty()) {
                Surface(color = Color.White) {
                    Column(modifier = Modifier.padding(bottom = 10.dp)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(subcats, key = { it.id }) { sub ->
                                val isSel = selectedSubcat?.id == sub.id
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSel) accent.primary else accent.background,
                                    border = BorderStroke(1.dp, if (isSel) accent.primary else accent.border),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { selectedSubcat = sub }
                                        .testTag("subcat_pill_${sub.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CategoryThumbnailImage(
                                            imageKey = sub.imageKey,
                                            contentDescription = sub.label,
                                            cornerRadius = 12.dp,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = "${sub.label} • ₹${sub.startingPrice}+",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSel) Color.White else accent.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                            item {
                                FilterChip(
                                    selected = under200,
                                    onClick = { under200 = !under200 },
                                    label = { Text("Under ₹200") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.tint, selectedLabelColor = accent.primary)
                                )
                            }
                            item {
                                FilterChip(
                                    selected = sortLowToHigh,
                                    onClick = { sortLowToHigh = !sortLowToHigh },
                                    label = { Text("Price: Low to High") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.tint, selectedLabelColor = accent.primary)
                                )
                            }
                        }
                    }
                }
            }

            when {
                storesState is UiState.Loading || allItemsState is UiState.Loading -> ListLoadingSkeleton(4)
                storesState is UiState.Error -> ErrorStateView(storesState.message, onRetry)
                allItemsState is UiState.Error -> ErrorStateView(allItemsState.message, onRetry)
                else -> {
                    val stores = (storesState as? UiState.Success)?.data.orEmpty()
                        .filter { it.vertical.equals(vertical.name, ignoreCase = true) }
                    val storeMap = remember(stores) { stores.associateBy { it.id } }
                    val targetCats = selectedSubcat?.itemCategories.orEmpty()
                    val allItems = (allItemsState as? UiState.Success)?.data.orEmpty()
                        .filter { it.vertical.equals(vertical.name, ignoreCase = true) }

                    val filteredItems = allItems
                        .filter { item ->
                            val matchesCat = targetCats.isEmpty() || targetCats.any { it.equals(item.category, ignoreCase = true) }
                            val matchesVeg = !vegOnly || item.veg
                            val matchesPrice = !under200 || item.price <= 200L
                            matchesCat && matchesVeg && matchesPrice
                        }
                        .let { list ->
                            if (sortLowToHigh) list.sortedBy { it.price }
                            else list.sortedByDescending { it.recommended }
                        }

                    val matchingStoreIds = filteredItems.map { it.storeId }.toSet()
                    val matchingStores = stores.filter { it.id in matchingStoreIds }

                    if (filteredItems.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Filled.ShoppingBag,
                            title = "No items in ${selectedSubcat?.label ?: "this aisle"}",
                            subtitle = "Try turning off filters or picking another subcategory.",
                            actionLabel = "Clear Filters",
                            onAction = {
                                vegOnly = false
                                under200 = false
                                sortLowToHigh = false
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                val minP = filteredItems.minOfOrNull { it.price } ?: 0L
                                Text(
                                    text = "${filteredItems.size} items • Starting ${formatRupees(minP)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent.textMuted
                                )
                            }
                            items(filteredItems, key = { "${it.storeId}_${it.id}" }) { item ->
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
                                            if (item.addOns.isNotEmpty()) detailPair = store to item
                                            else onAddItem(store, item, emptyList(), 1)
                                        }
                                    },
                                    onDecrement = { onDecrementItem(item.id) }
                                )
                            }
                            if (matchingStores.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Stores serving ${selectedSubcat?.label ?: vertical.label} (${matchingStores.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent.textMuted
                                    )
                                }
                                items(matchingStores, key = { "sub_s_${it.id}" }) { s ->
                                    StoreSummaryCard(
                                        store = s,
                                        isFavorite = s.id in favStores,
                                        onToggleFavorite = { onToggleFavoriteStore(s.id) },
                                        onClick = { onOpenStore(s) }
                                    )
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
            }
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
                                            cm?.setPrimaryClip(ClipData.newPlainText("Quicki Coupon", coupon.code))
                                            Toast.makeText(context, "Copied ${coupon.code}", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(QuickiRadius.pill),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.weight(1f).height(42.dp).testTag("coupon_copy_${coupon.code}")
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
                                        modifier = Modifier.weight(1f).height(42.dp).testTag("coupon_apply_${coupon.code}")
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
            }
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

    Box(modifier = Modifier.fillMaxSize().background(accent.background)) {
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
            }
        )
    }
}

@Composable
fun ServicePackagesScreen(
    serviceType: ServiceType,
    providersState: UiState<List<ServiceProvider>>,
    onBack: () -> Unit,
    onSelectProvider: (ServiceProvider, ServicePackage?) -> Unit,
    onViewAllPros: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    val packages = remember(serviceType) { QuickiSeedData.packagesForService(serviceType) }
    val tags = remember(packages) { listOf("All") + packages.map { it.categoryTag }.distinct() }
    var selectedTag by remember(serviceType) { mutableStateOf("All") }
    val pros = (providersState as? UiState.Success)?.data.orEmpty()
        .filter { it.serviceType.equals(serviceType.name, ignoreCase = true) }
    val bestPro = pros.maxByOrNull { it.rating } ?: pros.firstOrNull()

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        TopBar(
            title = "${serviceType.label} Packages",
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
