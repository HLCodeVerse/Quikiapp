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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.model.ItemAddOn
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.OfferPill
import com.example.ui.components.QuantityStepper
import com.example.ui.components.QuickiTopBar
import com.example.ui.components.RatingBadge
import com.example.ui.components.StickyCartBar
import com.example.ui.components.StoreVisualTile
import com.example.ui.components.VegIndicator
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent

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
    onDecrementItem: (String) -> Unit,
    onOpenCart: () -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var vegOnlyFilter by remember { mutableStateOf(false) }
    var selectedItemForSheet by remember { mutableStateOf<StoreItem?>(null) }
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    Box(modifier = Modifier.fillMaxSize().background(accent.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            QuickiTopBar(
                title = store.name,
                subtitle = store.cuisineOrCategory,
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onToggleFavoriteStore) {
                        Icon(
                            imageVector = if (store.id in favStores) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favourite store",
                            tint = if (store.id in favStores) FoodPrimary else accent.textPrimary
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 110.dp)
            ) {
                item {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RatingBadge(store.rating)
                                Text("(${store.reviewCount} reviews)", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent.textMuted)
                                    Text("${store.etaMinutes} mins", style = MaterialTheme.typography.labelSmall)
                                }
                                Text("• ${store.distanceKm} km", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
                            }
                            if (!store.offerBadge.isNullOrBlank()) {
                                Spacer(Modifier.height(10.dp))
                                OfferPill(store.offerBadge)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = vegOnlyFilter,
                                    onClick = { vegOnlyFilter = !vegOnlyFilter },
                                    label = { Text("Veg Only") },
                                    leadingIcon = { VegIndicator(veg = true, size = 14.dp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFEAF7F0),
                                        selectedLabelColor = Color(0xFF0B7A43)
                                    ),
                                    modifier = Modifier.testTag("menu_veg_filter")
                                )
                                Text(
                                    text = store.tagline.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                when (itemsState) {
                    is UiState.Loading -> item { ListLoadingSkeleton(4) }
                    is UiState.Error -> item { ErrorStateView(itemsState.message, onRetry) }
                    is UiState.Success -> {
                        val filtered = itemsState.data.filter { !vegOnlyFilter || it.veg }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Filled.RestaurantMenu,
                                    title = "No dishes match",
                                    subtitle = "Turn off Veg Only filter to explore all dishes."
                                )
                            }
                        } else {
                            val grouped = filtered.groupBy { it.category }
                            grouped.forEach { (category, list) ->
                                item(key = "cat_$category") {
                                    Text(
                                        text = "$category (${list.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                                items(list, key = { it.id }) { dish ->
                                    val qtyInCart = cart.items.filter { it.itemId == dish.id }.sumOf { it.quantity }
                                    DishRowCard(
                                        item = dish,
                                        qtyInCart = qtyInCart,
                                        isFav = dish.favoriteKey in favItems,
                                        onToggleFav = { onToggleFavoriteItem(dish.favoriteKey) },
                                        onOpenDetail = { selectedItemForSheet = dish },
                                        onAdd = {
                                            if (dish.addOns.isNotEmpty()) selectedItemForSheet = dish
                                            else onAddItem(dish, emptyList(), 1)
                                        },
                                        onDecrement = { onDecrementItem(dish.id) },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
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

    selectedItemForSheet?.let { dish ->
        ItemDetailAndAddOnSheet(
            item = dish,
            isFav = dish.favoriteKey in favItems,
            onToggleFav = { onToggleFavoriteItem(dish.favoriteKey) },
            onDismiss = { selectedItemForSheet = null },
            onAddToCart = { addOns, qty ->
                onAddItem(dish, addOns, qty)
                selectedItemForSheet = null
            }
        )
    }
}

@Composable
private fun DishRowCard(
    item: StoreItem,
    qtyInCart: Int,
    isFav: Boolean,
    onToggleFav: () -> Unit,
    onOpenDetail: () -> Unit,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("dish_card_${item.id}"),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VegIndicator(veg = item.veg, size = 14.dp)
                    if (item.recommended) {
                        Surface(color = accent.offerTint, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "BESTSELLER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.offerText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(text = item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                if (!item.description.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = formatRupees(item.price),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    if (item.mrp > item.price) {
                        Text(
                            text = formatRupees(item.mrp),
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = accent.textMuted
                        )
                    }
                    if (item.stock <= 5L && item.stock > 0L) {
                        Text("Only ${item.stock} left", style = MaterialTheme.typography.labelSmall, color = accent.error)
                    }
                }
                if (item.addOns.isNotEmpty()) {
                    Text("Customisable", style = MaterialTheme.typography.labelSmall, color = accent.primary)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(80.dp)) {
                    StoreVisualTile(
                        imageKey = item.imageKey ?: "food_curry",
                        accentHex = if (item.veg) "#0B7A43" else "#D93A24",
                        iconSize = 28.dp,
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
                    testTagPrefix = "item_${item.id}"
                )
            }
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
    onDecrementItem: (String) -> Unit,
    onOpenCart: () -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var selectedCategory by remember { mutableStateOf("All") }
    var detailItem by remember { mutableStateOf<StoreItem?>(null) }
    val favItems = userProfile?.favoriteItemKeys.orEmpty()

    Box(modifier = Modifier.fillMaxSize().background(accent.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            QuickiTopBar(
                title = store.name,
                subtitle = "${store.etaMinutes} min delivery • ${store.cuisineOrCategory}",
                onBack = onBack
            )

            when (itemsState) {
                is UiState.Loading -> ListLoadingSkeleton(5)
                is UiState.Error -> ErrorStateView(itemsState.message, onRetry)
                is UiState.Success -> {
                    val allItems = itemsState.data
                    val categories = remember(allItems) {
                        listOf("All") + allItems.map { it.category }.distinct()
                    }
                    val visibleItems = remember(allItems, selectedCategory) {
                        if (selectedCategory == "All") allItems
                        else allItems.filter { it.category == selectedCategory }
                    }

                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        // Left Category Rail
                        LazyColumn(
                            modifier = Modifier
                                .width(92.dp)
                                .fillMaxHeight()
                                .background(Color.White),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(categories) { cat ->
                                val isSel = selectedCategory == cat
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSel) GroceryPrimary.copy(alpha = 0.08f) else Color.Transparent)
                                        .clickable { selectedCategory = cat }
                                        .padding(vertical = 14.dp, horizontal = 8.dp)
                                        .testTag("grocery_rail_$cat"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(22.dp)
                                            .background(if (isSel) GroceryPrimary else Color.Transparent, RoundedCornerShape(4.dp))
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSel) GroceryPrimary else accent.textMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
                                items(visibleItems, key = { it.id }) { prod ->
                                    val qty = cart.items.filter { it.itemId == prod.id }.sumOf { it.quantity }
                                    val pctOff = if (prod.mrp > prod.price) (((prod.mrp - prod.price) * 100) / prod.mrp).toInt() else 0
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, accent.border),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { detailItem = prod }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                                                StoreVisualTile(
                                                    imageKey = prod.imageKey ?: "groc_veg",
                                                    accentHex = "#0B7A43",
                                                    iconSize = 30.dp,
                                                    cornerRadius = 12.dp,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (pctOff > 0) {
                                                    Surface(
                                                        color = accent.offer,
                                                        shape = RoundedCornerShape(6.dp),
                                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "$pctOff% OFF",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = accent.offerText,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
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
                                                        Text(
                                                            formatRupees(prod.mrp),
                                                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                                            color = accent.textMuted
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            QuantityStepper(
                                                quantity = qty,
                                                maxStock = prod.stock.toInt(),
                                                onAdd = { onAddItem(prod, 1) },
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
            }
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
    onAddToCart: (List<ItemAddOn>, Int) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedAddOns = remember { mutableStateListOf<ItemAddOn>() }
    var quantity by remember { mutableIntStateOf(1) }

    val unitTotal = item.price.toInt() + selectedAddOns.sumOf { it.price.toInt() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VegIndicator(veg = item.veg, size = 16.dp)
                Text(
                    text = item.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent.textMuted,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleFav) {
                    Icon(
                        imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favourite item",
                        tint = if (isFav) FoodPrimary else accent.textMuted
                    )
                }
            }
            Text(item.name, style = MaterialTheme.typography.headlineSmall)
            if (!item.unitLabel.isNullOrBlank()) {
                Text(item.unitLabel, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
            }
            if (!item.description.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(formatRupees(item.price), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                if (item.mrp > item.price) {
                    Text(
                        formatRupees(item.mrp),
                        style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                        color = accent.textMuted
                    )
                }
                RatingBadge(item.rating, compact = true)
                Text("Stock: ${item.stock}", style = MaterialTheme.typography.labelSmall, color = accent.textMuted)
            }

            if (item.addOns.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = accent.border)
                Spacer(Modifier.height(10.dp))
                Text("Customise with add-ons", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(6.dp))
                item.addOns.forEach { addOn ->
                    val checked = addOn in selectedAddOns
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (checked) selectedAddOns.remove(addOn) else selectedAddOns.add(addOn)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selectedAddOns.add(addOn) else selectedAddOns.remove(addOn)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = accent.primary)
                        )
                        Text(addOn.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("+${formatRupees(addOn.price)}", style = MaterialTheme.typography.labelLarge, color = accent.textMuted)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuantityStepper(
                    quantity = quantity,
                    maxStock = item.stock.toInt().coerceAtLeast(1),
                    onAdd = { if (quantity < item.stock) quantity++ },
                    onRemove = { if (quantity > 1) quantity-- },
                    testTagPrefix = "sheet_qty"
                )
                Button(
                    onClick = { onAddToCart(selectedAddOns.toList(), quantity) },
                    enabled = item.stock > 0L,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("sheet_add_to_cart")
                ) {
                    Text(
                        text = if (item.stock > 0L) "Add • ${formatRupees(unitTotal * quantity)}" else "Out of Stock",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun FavouritesScreen(
    storesState: UiState<List<Store>>,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onToggleFavoriteStore: (String) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val favIds = userProfile?.favoriteStoreIds.orEmpty()
    val stores = (storesState as? UiState.Success)?.data.orEmpty().filter { it.id in favIds }

    Column(modifier = Modifier.fillMaxSize().background(accent.background)) {
        QuickiTopBar(title = "Favourites", subtitle = "${stores.size} saved places", onBack = onBack)
        if (stores.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.FavoriteBorder,
                title = "No favourites yet",
                subtitle = "Tap the heart on any restaurant or grocery store to save it here."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(stores, key = { it.id }) { store ->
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
