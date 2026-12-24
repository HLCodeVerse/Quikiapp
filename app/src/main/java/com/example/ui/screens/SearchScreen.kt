package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.model.CartState
import com.example.data.model.ItemAddOn
import com.example.data.model.ServiceProvider
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.theme.LocalQuickiAccent

@Composable
fun SearchScreen(
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    providersState: UiState<List<ServiceProvider>>,
    cart: CartState,
    recentSearches: List<String>,
    userProfile: UserProfile?,
    onSaveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenProvider: (ServiceProvider) -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onRetry: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    var query by remember { mutableStateOf("") }
    var vegOnly by remember { mutableStateOf(false) }
    var highRated by remember { mutableStateOf(false) }
    var under300 by remember { mutableStateOf(false) }
    var fastDelivery by remember { mutableStateOf(false) }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }

    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()
    val allStoresList = (storesState as? UiState.Success)?.data.orEmpty()
    val storeMap = remember(allStoresList) { allStoresList.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.background)
    ) {
        Surface(color = Color.White, shadowElevation = 0.dp) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Search", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Biryani, groceries, electrician...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = accent.primary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSaveRecent(query) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.primary,
                        unfocusedBorderColor = accent.border,
                        focusedContainerColor = accent.background,
                        unfocusedContainerColor = accent.background
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("search_input")
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        QuickFilterChip("Pure Veg", vegOnly, { vegOnly = !vegOnly }, "filter_veg")
                    }
                    item {
                        QuickFilterChip("Rating 4.5+", highRated, { highRated = !highRated }, "filter_rating")
                    }
                    item {
                        QuickFilterChip("Under ₹300", under300, { under300 = !under300 }, "filter_price")
                    }
                    item {
                        QuickFilterChip("Under 25m", fastDelivery, { fastDelivery = !fastDelivery }, "filter_time")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (query.isBlank() && recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = accent.textMuted, modifier = Modifier.size(16.dp))
                            Text("Recent Searches", style = MaterialTheme.typography.labelLarge, color = accent.textMuted)
                        }
                        TextButton(onClick = onClearRecent) {
                            Text("Clear", color = accent.primary)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentSearches) { term ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, accent.border),
                                modifier = Modifier.clickable { query = term }
                            ) {
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (storesState is UiState.Loading || providersState is UiState.Loading) {
                item { ListLoadingSkeleton(3) }
            } else if (storesState is UiState.Error) {
                item { ErrorStateView(storesState.message, onRetry) }
            } else {
                val q = query.trim().lowercase()

                val stores = allStoresList.filter { s ->
                    val matchesQ = q.isEmpty() ||
                        s.name.lowercase().contains(q) ||
                        s.cuisineOrCategory.lowercase().contains(q) ||
                        s.tagline.orEmpty().lowercase().contains(q) ||
                        s.vertical.lowercase().contains(q)
                    val matchesVeg = !vegOnly || s.vegOnly
                    val matchesRating = !highRated || s.rating >= 4.5
                    val matchesPrice = !under300 || s.costForTwo <= 300L
                    val matchesTime = !fastDelivery || s.etaMinutes <= 25L
                    matchesQ && matchesVeg && matchesRating && matchesPrice && matchesTime
                }

                val matchedItems = (allItemsState as? UiState.Success)?.data.orEmpty().filter { item ->
                    val store = storeMap[item.storeId]
                    val matchesQ = if (q.isEmpty()) item.recommended else (
                        item.name.lowercase().contains(q) ||
                            item.category.lowercase().contains(q) ||
                            item.description.orEmpty().lowercase().contains(q) ||
                            store?.name?.lowercase()?.contains(q) == true
                        )
                    val matchesVeg = !vegOnly || item.veg
                    val matchesRating = !highRated || item.rating >= 4.5
                    val matchesPrice = !under300 || item.price <= 300L
                    val matchesTime = !fastDelivery || (store?.etaMinutes ?: 30L) <= 25L
                    matchesQ && matchesVeg && matchesRating && matchesPrice && matchesTime
                }.take(16)

                val providers = if (vegOnly) emptyList() else (providersState as? UiState.Success)?.data.orEmpty().filter { p ->
                    val matchesQ = q.isEmpty() ||
                        p.name.lowercase().contains(q) ||
                        p.serviceTypeLabel.lowercase().contains(q) ||
                        p.skills.any { it.lowercase().contains(q) }
                    val matchesRating = !highRated || p.rating >= 4.5
                    val matchesPrice = !under300 || p.priceStart <= 300L
                    val matchesTime = !fastDelivery || p.etaMinutes <= 40L
                    matchesQ && matchesRating && matchesPrice && matchesTime
                }

                if (stores.isEmpty() && matchedItems.isEmpty() && providers.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Filled.Search,
                            title = "No matching results",
                            subtitle = "Try clearing a filter or searching for biryani, milk, or electrician.",
                            actionLabel = "Reset Filters",
                            onAction = {
                                query = ""
                                vegOnly = false
                                highRated = false
                                under300 = false
                                fastDelivery = false
                            }
                        )
                    }
                } else {
                    if (matchedItems.isNotEmpty()) {
                        item {
                            Text(
                                text = if (q.isEmpty()) "Popular Items & Prices (${matchedItems.size})" else "Matching Dishes & Products (${matchedItems.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textMuted
                            )
                        }
                        items(matchedItems, key = { "i_${it.storeId}_${it.id}" }) { item ->
                            val store = storeMap[item.storeId]
                            val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                            CatalogItemRowCard(
                                item = item,
                                store = store,
                                qtyInCart = qty,
                                isFav = item.favoriteKey in favItems,
                                onToggleFav = { onToggleFavoriteItem(item.favoriteKey) },
                                onOpenDetail = {
                                    if (query.isNotBlank()) onSaveRecent(query)
                                    if (store != null) detailPair = store to item
                                },
                                onOpenStore = {
                                    if (store != null) onOpenStore(store)
                                },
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
                    if (stores.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Stores & Restaurants (${stores.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textMuted
                            )
                        }
                        items(stores, key = { "s_${it.id}" }) { store ->
                            StoreSummaryCard(
                                store = store,
                                isFavorite = store.id in favStores,
                                onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                onClick = {
                                    if (query.isNotBlank()) onSaveRecent(query)
                                    onOpenStore(store)
                                }
                            )
                        }
                    }
                    if (providers.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Local Service Pros (${providers.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent.textMuted
                            )
                        }
                        items(providers, key = { "p_${it.id}" }) { provider ->
                            ProviderSummaryCard(
                                provider = provider,
                                onClick = {
                                    if (query.isNotBlank()) onSaveRecent(query)
                                    onOpenProvider(provider)
                                }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(88.dp)) }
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
private fun QuickFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val accent = LocalQuickiAccent.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.tint,
            selectedLabelColor = accent.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderColor = accent.primary,
            borderColor = accent.border
        ),
        modifier = Modifier.testTag(tag)
    )
}
