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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.R
import com.example.core.formatRupees
import com.example.data.model.CartState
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
import com.example.ui.components.QuantityStepper
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.VegIndicator
import com.example.ui.components.catalogIconForKey
import com.example.ui.theme.GroceryDark
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.GroceryTint
import com.example.ui.theme.LocalQuickiAccent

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
    onRetry: () -> Unit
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
    val minPriceByStore = remember(groceryItems) {
        groceryItems.groupBy { it.storeId }.mapValues { (_, list) -> list.minOfOrNull { it.price } }
    }
    val fastestEta = remember(groceryStores) {
        groceryStores.minOfOrNull { it.etaMinutes } ?: 12L
    }
    val flashShelfItems = remember(groceryItems) {
        groceryItems.sortedByDescending { (it.mrp - it.price) }.take(8)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Blinkit / Instamart Dark-Store Express Header Banner + Search
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(colors = listOf(GroceryTint, accent.background))
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GroceryDark,
                    modifier = Modifier.fillMaxWidth().testTag("grocery_express_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFFFD600), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "$fastestEta MINS EXPRESS DELIVERY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFFFFD600)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Quicki Mart Dark Stores",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "${groceryStores.size.coerceAtLeast(3)} Stores • ${groceryItems.size.coerceAtLeast(24)} Fresh SKUs • Free ₹299+",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                        Surface(
                            color = GroceryPrimary,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("OPEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                            }
                        }
                    }
                }

                // Grocery Search Pill
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSearch)
                        .testTag("home_search_bar"),
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, GroceryPrimary.copy(alpha = 0.26f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search groceries", tint = GroceryPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Search milk, avocados, sourdough, dal...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Fresh Produce Crate Visual Showcase Card
        item {
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0A2E14),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        onOpenSubcategory(
                            Vertical.GROCERY,
                            QuickiSeedData.grocerySubcategories.firstOrNull()?.label ?: "Fruits & Veg"
                        )
                    }
                    .testTag("grocery_crate_showcase")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(144.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(0.95f).fillMaxSize()) {
                        QuickiShowcaseImage(
                            drawableRes = R.drawable.img_grocery_showcase,
                            contentDescription = "Quicki Mart fresh produce wooden crate",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.65f to Color.Transparent,
                                        1.0f to Color(0xFF0A2E14)
                                    )
                                )
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1.15f).padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        OfferPill("FRESH HARVEST • UP TO 30% OFF")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Farm Greens, A2 Milk & Artisanal Breads",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Handpicked every morning • Starts ₹35",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Shop By Aisle 4-Col Grid (Distinct Supermarket Layout)
        item {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shop By Aisle", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    onOpenSubcategory(
                        Vertical.GROCERY,
                        QuickiSeedData.grocerySubcategories.firstOrNull()?.label ?: "Fruits & Veg"
                    )
                }) {
                    Text("All Aisles", color = GroceryPrimary, fontWeight = FontWeight.Bold)
                }
            }

            val aisles = QuickiSeedData.grocerySubcategories
            val row1 = aisles.take(4)
            val row2 = aisles.drop(4).take(3)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row1.forEach { sub ->
                        GroceryAisleTile(
                            label = sub.label,
                            priceText = "From ${formatRupees(sub.startingPrice)}",
                            icon = catalogIconForKey(sub.imageKey),
                            imageKey = sub.imageKey,
                            onClick = { onOpenSubcategory(Vertical.GROCERY, sub.label) },
                            modifier = Modifier.weight(1f).testTag("home_subcat_${sub.id}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row2.forEach { sub ->
                        GroceryAisleTile(
                            label = sub.label,
                            priceText = "From ${formatRupees(sub.startingPrice)}",
                            icon = catalogIconForKey(sub.imageKey),
                            imageKey = sub.imageKey,
                            onClick = { onOpenSubcategory(Vertical.GROCERY, sub.label) },
                            modifier = Modifier.weight(1f).testTag("home_subcat_${sub.id}")
                        )
                    }
                    GroceryAisleTile(
                        label = "Mart Deals",
                        priceText = "Up to 30%",
                        icon = Icons.Filled.LocalOffer,
                        highlight = true,
                        onClick = onOpenDeals,
                        modifier = Modifier.weight(1f).testTag("grocery_aisle_deals")
                    )
                }
            }
        }

        // Flash Pantry Shelf — 2-Column Supermarket Pack Grid
        if (flashShelfItems.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Flash Pantry Shelf • Best Price", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onOpenCatalogMode(Vertical.GROCERY, "BESTSELLERS") }) {
                        Text("See all", color = GroceryPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            val rows = flashShelfItems.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { item ->
                        val store = storeMap[item.storeId]
                        val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                        GroceryShelfTile(
                            item = item,
                            store = store,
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

        // Express Dark Stores Section
        item {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Express Dark Stores (${groceryStores.size})", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { onOpenCatalogMode(Vertical.GROCERY, "STORES") }) {
                    Text("See all", color = GroceryPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        when (storesState) {
            is UiState.Loading -> item { ListLoadingSkeleton(2) }
            is UiState.Error -> item { ErrorStateView(storesState.message, onRetry) }
            is UiState.Success -> {
                if (groceryStores.isEmpty()) {
                    item { SeedPromptCard(isSeeding = isSeeding, onSeedDemo = onSeedDemo) }
                } else {
                    items(groceryStores, key = { it.id }) { store ->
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
private fun GroceryAisleTile(
    label: String,
    priceText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    imageKey: String? = null,
    highlight: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) accent.offerTint else Color.White,
        border = BorderStroke(1.dp, if (highlight) accent.offer else accent.border),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (imageKey != null && !highlight) {
                CategoryThumbnailImage(
                    imageKey = imageKey,
                    contentDescription = label,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(48.dp)
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = if (highlight) Color.White else GroceryTint,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = label, tint = if (highlight) accent.offerText else GroceryPrimary, modifier = Modifier.size(21.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) accent.offerText else accent.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = priceText,
                style = MaterialTheme.typography.labelSmall,
                color = GroceryPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GroceryShelfTile(
    item: StoreItem,
    store: Store?,
    qtyInCart: Int,
    onOpenDetail: () -> Unit,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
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
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("grocery_shelf_${item.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                StoreVisualTile(
                    imageKey = item.imageKey ?: store?.imageKey ?: "groc_fresh",
                    accentHex = store?.accentHex ?: "#0C831F",
                    iconSize = 26.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    VegIndicator(veg = item.veg, size = 13.dp)
                }
                if (pctOff >= 10) {
                    OfferPill(
                        text = "$pctOff% OFF",
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    )
                }
                item.unitLabel?.takeIf { it.isNotBlank() }?.let { unit ->
                    Surface(
                        color = Color.White.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                    ) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GroceryPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = accent.textMuted, modifier = Modifier.size(11.dp))
                Text(
                    text = "${item.stock} left • ${store?.name ?: "Mart"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                testTagPrefix = "grocery_qty_${item.id}"
            )
        }
    }
}
