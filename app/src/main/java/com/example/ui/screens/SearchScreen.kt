package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CartState
import com.example.data.model.ItemAddOn
import com.example.data.model.ServiceProvider
import com.example.data.model.Store
import com.example.data.model.StoreItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.DishRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.ListLoadingSkeleton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RestaurantCard
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing

private enum class SearchSort(val label: String) {
    RELEVANCE("Relevance"),
    RATING("Rating"),
    ETA("Fastest"),
    PRICE("Price")
}

private val trendingSearchTerms = listOf("Biryani", "Dosa", "Paneer", "Chai", "Milk", "Electrician", "Cleaning", "AC Repair")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onRetry: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val focusRequester = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var verticalFilter by remember { mutableStateOf("ALL") }
    var vegOnly by remember { mutableStateOf(false) }
    var highRated by remember { mutableStateOf(false) }
    var under300 by remember { mutableStateOf(false) }
    var fastDelivery by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(SearchSort.RELEVANCE) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val activeFilterCount = listOf(vegOnly, highRated, under300, fastDelivery, verticalFilter != "ALL", sortBy != SearchSort.RELEVANCE).count { it }
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()
    val allStoresList = (storesState as? UiState.Success)?.data.orEmpty()
    val storeMap = remember(allStoresList) { allStoresList.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Auto-focused grey search bar header with optional back & filter button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (onBack != null) 4.dp else QuickiSpacing.screenHorizontal, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accent.textPrimary)
                }
            }
            Surface(
                color = accent.surfaceSoft,
                shape = RoundedCornerShape(QuickiRadius.input),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("search_input_container")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = accent.textMuted, modifier = Modifier.size(20.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search dishes, kitchens, services...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = accent.textPrimary),
                            cursorBrush = SolidColor(accent.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSaveRecent(query) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("search_input")
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = accent.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Box {
                IconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.testTag("search_filter_button")
                ) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "Filters",
                        tint = if (activeFilterCount > 0) accent.primary else accent.textPrimary
                    )
                }
                if (activeFilterCount > 0) {
                    Surface(
                        color = accent.primary,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = activeFilterCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // Recent & Trending suggestions when query is empty
            if (query.isBlank()) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = QuickiSpacing.screenHorizontal),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = accent.textMuted, modifier = Modifier.size(16.dp))
                                Text("Recent Searches", style = MaterialTheme.typography.titleSmall, color = accent.textPrimary)
                            }
                            TextButton(onClick = onClearRecent) {
                                Text("Clear", color = accent.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        FlowRow(
                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentSearches.forEach { term ->
                                Surface(
                                    shape = RoundedCornerShape(QuickiRadius.pill),
                                    color = accent.surfaceSoft,
                                    modifier = Modifier.clickable { query = term }
                                ) {
                                    Text(
                                        text = term,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                item {
                    Row(
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                        Text("Trending Now", style = MaterialTheme.typography.titleSmall, color = accent.textPrimary)
                    }
                    FlowRow(
                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        trendingSearchTerms.forEach { term ->
                            Surface(
                                shape = RoundedCornerShape(QuickiRadius.pill),
                                color = Color.White,
                                border = BorderStroke(1.dp, accent.divider),
                                modifier = Modifier.clickable {
                                    query = term
                                    onSaveRecent(term)
                                }
                            ) {
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = accent.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }

            if (storesState is UiState.Loading || providersState is UiState.Loading) {
                item { ListLoadingSkeleton(3) }
            } else if (storesState is UiState.Error) {
                item { ErrorStateView(storesState.message, onRetry) }
            } else {
                val q = query.trim().lowercase()

                val storesRaw = allStoresList.filter { s ->
                    val matchesVertical = verticalFilter == "ALL" || s.vertical.equals(verticalFilter, ignoreCase = true)
                    val matchesQ = q.isEmpty() ||
                        s.name.lowercase().contains(q) ||
                        s.cuisineOrCategory.lowercase().contains(q) ||
                        s.tagline.orEmpty().lowercase().contains(q) ||
                        s.vertical.lowercase().contains(q)
                    val matchesVeg = !vegOnly || s.vegOnly
                    val matchesRating = !highRated || s.rating >= 4.0
                    val matchesPrice = !under300 || s.costForTwo <= 300L
                    val matchesTime = !fastDelivery || s.etaMinutes <= 25L
                    matchesVertical && matchesQ && matchesVeg && matchesRating && matchesPrice && matchesTime
                }
                val stores = when (sortBy) {
                    SearchSort.RATING -> storesRaw.sortedByDescending { it.rating }
                    SearchSort.ETA -> storesRaw.sortedBy { it.etaMinutes }
                    SearchSort.PRICE -> storesRaw.sortedBy { it.costForTwo }
                    SearchSort.RELEVANCE -> storesRaw
                }

                val itemsRaw = (allItemsState as? UiState.Success)?.data.orEmpty().filter { item ->
                    val store = storeMap[item.storeId]
                    val matchesVertical = verticalFilter == "ALL" || item.vertical.equals(verticalFilter, ignoreCase = true)
                    val matchesQ = if (q.isEmpty()) item.recommended else (
                        item.name.lowercase().contains(q) ||
                            item.category.lowercase().contains(q) ||
                            item.description.orEmpty().lowercase().contains(q) ||
                            store?.name?.lowercase()?.contains(q) == true
                        )
                    val matchesVeg = !vegOnly || item.veg
                    val matchesRating = !highRated || item.rating >= 4.0
                    val matchesPrice = !under300 || item.price <= 300L
                    val matchesTime = !fastDelivery || (store?.etaMinutes ?: 30L) <= 25L
                    matchesVertical && matchesQ && matchesVeg && matchesRating && matchesPrice && matchesTime
                }
                val matchedItems = when (sortBy) {
                    SearchSort.RATING -> itemsRaw.sortedByDescending { it.rating }
                    SearchSort.PRICE -> itemsRaw.sortedBy { it.price }
                    SearchSort.ETA -> itemsRaw.sortedBy { storeMap[it.storeId]?.etaMinutes ?: 99L }
                    SearchSort.RELEVANCE -> itemsRaw
                }.take(16)

                val showPros = !vegOnly && (verticalFilter == "ALL" || verticalFilter == "SERVICES")
                val providers = if (!showPros) emptyList() else (providersState as? UiState.Success)?.data.orEmpty().filter { p ->
                    val matchesQ = q.isEmpty() ||
                        p.name.lowercase().contains(q) ||
                        p.serviceTypeLabel.lowercase().contains(q) ||
                        p.skills.any { it.lowercase().contains(q) }
                    val matchesRating = !highRated || p.rating >= 4.0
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
                                verticalFilter = "ALL"
                                vegOnly = false
                                highRated = false
                                under300 = false
                                fastDelivery = false
                                sortBy = SearchSort.RELEVANCE
                            }
                        )
                    }
                } else {
                    if (matchedItems.isNotEmpty()) {
                        item {
                            Text(
                                text = if (q.isEmpty()) "Popular Dishes & Items" else "Dishes & Items (${matchedItems.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent.textPrimary,
                                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 8.dp)
                            )
                        }
                        items(matchedItems, key = { "i_${it.storeId}_${it.id}" }) { item ->
                            val store = storeMap[item.storeId]
                            val qty = cart.items.filter { it.itemId == item.id }.sumOf { it.quantity }
                            DishRow(
                                name = item.name,
                                price = item.price,
                                veg = item.veg,
                                imageKey = item.imageKey ?: store?.imageKey,
                                description = store?.name ?: item.category,
                                quantity = qty,
                                inStock = item.stock > 0L,
                                onAdd = {
                                    if (store != null) {
                                        if (item.addOns.isNotEmpty()) detailPair = store to item
                                        else onAddItem(store, item, emptyList(), 1)
                                    }
                                },
                                onDecrement = { onDecrementItem(item.id) },
                                onClick = {
                                    if (query.isNotBlank()) onSaveRecent(query)
                                    if (store != null) detailPair = store to item
                                }
                            )
                        }
                    }

                    if (stores.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Kitchens & Stores (${stores.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent.textPrimary,
                                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                            )
                        }
                        items(stores, key = { "s_${it.id}" }) { store ->
                            val ratingCountStr = if (store.reviewCount >= 1000L) "${store.reviewCount / 1000}k+" else if (store.reviewCount > 0L) "${store.reviewCount}" else ""
                            RestaurantCard(
                                name = store.name,
                                imageKey = store.imageKey,
                                rating = store.rating,
                                ratingCountLabel = ratingCountStr,
                                etaLabel = "${store.etaMinutes} min",
                                isFavorite = store.id in favStores,
                                offerBadge = store.offerBadge,
                                subtitle = store.cuisineOrCategory,
                                onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                onClick = {
                                    if (query.isNotBlank()) onSaveRecent(query)
                                    onOpenStore(store)
                                },
                                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                            )
                        }
                    }

                    if (providers.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Service Pros (${providers.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent.textPrimary,
                                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                            )
                        }
                        items(providers, key = { "p_${it.id}" }) { provider ->
                            ProviderSummaryCard(
                                provider = provider,
                                onClick = {
                                    if (query.isNotBlank()) onSaveRecent(query)
                                    onOpenProvider(provider)
                                },
                                modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = QuickiRadius.sheetTop, topEnd = QuickiRadius.sheetTop)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Filters & Sort", style = MaterialTheme.typography.titleLarge)

                Text("Category", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "FOOD" to "Food", "GROCERY" to "Grocery", "SERVICES" to "Services").forEach { (key, label) ->
                        QuickFilterChip(label, verticalFilter == key, { verticalFilter = key }, "filter_cat_$key")
                    }
                }

                Text("Preferences", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickFilterChip("Pure Veg", vegOnly, { vegOnly = !vegOnly }, "filter_veg")
                    QuickFilterChip("Rating 4.0+", highRated, { highRated = !highRated }, "filter_rating")
                    QuickFilterChip("Under ₹300", under300, { under300 = !under300 }, "filter_price")
                    QuickFilterChip("Under 25m", fastDelivery, { fastDelivery = !fastDelivery }, "filter_time")
                }

                Text("Sort By", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchSort.entries.forEach { option ->
                        QuickFilterChip(option.label, sortBy == option, { sortBy = option }, "sort_${option.name}")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryButton(
                        text = "Clear All",
                        onClick = {
                            verticalFilter = "ALL"
                            vegOnly = false
                            highRated = false
                            under300 = false
                            fastDelivery = false
                            sortBy = SearchSort.RELEVANCE
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = "Apply",
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(16.dp))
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
        shape = RoundedCornerShape(QuickiRadius.pill),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.tint,
            selectedLabelColor = accent.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderColor = accent.primary,
            borderColor = accent.divider
        ),
        modifier = Modifier.testTag(tag)
    )
}
