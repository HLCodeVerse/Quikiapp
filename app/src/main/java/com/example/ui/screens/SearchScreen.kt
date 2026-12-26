package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuickiShowcaseImage
import com.example.ui.components.RestaurantCard
import com.example.ui.components.SearchLoadingSkeleton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.photoDrawableForKey
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.QuickiRadius
import com.example.ui.theme.QuickiSpacing
import kotlinx.coroutines.delay

private enum class SearchSort(val label: String) {
    RELEVANCE("Relevance"),
    RATING("Rating"),
    ETA("Fastest"),
    PRICE("Price")
}

private data class TrendingVisualTerm(val term: String, val imageKey: String?, val imageUrl: String? = null)

private val animatedPlaceholders = listOf(
    "Search restaurants & dishes...",
    "Search groceries & daily essentials...",
    "Search home services & pros..."
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    storesState: UiState<List<Store>>,
    allItemsState: UiState<List<StoreItem>>,
    providersState: UiState<List<ServiceProvider>>,
    cart: CartState,
    recentSearches: List<String>,
    userProfile: UserProfile?,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSaveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onOpenStore: (Store) -> Unit,
    onOpenProvider: (ServiceProvider) -> Unit,
    onAddItem: (Store, StoreItem, List<ItemAddOn>, Int) -> Unit,
    onDecrementItem: (String) -> Unit,
    onToggleFavoriteStore: (String) -> Unit,
    onToggleFavoriteItem: (String) -> Unit,
    onRetry: () -> Unit,
    onQueryChanged: (String) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val accent = LocalQuickiAccent.current
    val focusRequester = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var isFocused by remember { mutableStateOf(false) }
    var verticalFilter by remember { mutableStateOf("ALL") }
    var vegOnly by remember { mutableStateOf(false) }
    var highRated by remember { mutableStateOf(false) }
    var under300 by remember { mutableStateOf(false) }
    var fastDelivery by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(SearchSort.RELEVANCE) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var detailPair by remember { mutableStateOf<Pair<Store, StoreItem>?>(null) }
    var headerVisible by remember { mutableStateOf(false) }
    var placeholderIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(query) {
        onQueryChanged(query)
    }

    LaunchedEffect(Unit) {
        headerVisible = true
        runCatching { focusRequester.requestFocus() }
        while (true) {
            delay(2600L)
            placeholderIdx = (placeholderIdx + 1) % animatedPlaceholders.size
        }
    }

    val activeFilterCount = listOf(vegOnly, highRated, under300, fastDelivery, verticalFilter != "ALL", sortBy != SearchSort.RELEVANCE).count { it }
    val favStores = userProfile?.favoriteStoreIds.orEmpty()
    val favItems = userProfile?.favoriteItemKeys.orEmpty()
    val allStoresList = (storesState as? UiState.Success)?.data.orEmpty()
    val allItemsList = (allItemsState as? UiState.Success)?.data.orEmpty()
    val allProvidersList = (providersState as? UiState.Success)?.data.orEmpty()
    val storeMap = remember(allStoresList) { allStoresList.associateBy { it.id } }
    val cartQtyByItemId = remember(cart.items) {
        cart.items.groupBy { it.itemId }.mapValues { (_, list) -> list.sumOf { it.quantity } }
    }

    val searchBorderColor by animateColorAsState(
        targetValue = if (isFocused) accent.primary else Color(0xFFE6E8EE),
        animationSpec = tween(200),
        label = "search_border"
    )
    val searchBgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else accent.surfaceSoft,
        animationSpec = tween(200),
        label = "search_bg"
    )
    val pullState = rememberPullToRefreshState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.surfaceSoft)
    ) {
        // Animated modern search header with focus glow and rotating hints
        AnimatedVisibility(
            visible = headerVisible,
            enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { -it / 3 }
        ) {
            Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (onBack != null) 4.dp else QuickiSpacing.screenHorizontal,
                            end = 6.dp,
                            top = 10.dp,
                            bottom = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accent.textPrimary)
                        }
                    }
                    Surface(
                        color = searchBgColor,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, searchBorderColor),
                        shadowElevation = if (isFocused) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("search_input_container")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = if (isFocused) accent.primary else accent.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    AnimatedContent(
                                        targetState = animatedPlaceholders[placeholderIdx],
                                        transitionSpec = {
                                            (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 2 }) togetherWith
                                                (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 })
                                        },
                                        label = "search_placeholder_cycle"
                                    ) { hint ->
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = accent.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = accent.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(accent.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSaveRecent(query) }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .testTag("search_input")
                                )
                            }
                            AnimatedVisibility(
                                visible = query.isNotEmpty(),
                                enter = fadeIn(tween(160)) + scaleIn(tween(160)),
                                exit = fadeOut(tween(120)) + scaleOut(tween(120))
                            ) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Surface(shape = CircleShape, color = accent.surfaceSoft, modifier = Modifier.size(24.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = accent.textMuted, modifier = Modifier.size(14.dp))
                                        }
                                    }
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
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = activeFilterCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick animated vertical filter strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cats = listOf("ALL" to "All", "FOOD" to "Food", "GROCERY" to "Grocery", "SERVICES" to "Services")
                    items(cats, key = { it.first }) { (key, label) ->
                        val active = verticalFilter == key
                        val bg by animateColorAsState(if (active) accent.primary else accent.surfaceSoft, tween(180), label = "sc_bg_$key")
                        val fg by animateColorAsState(if (active) Color.White else accent.textPrimary, tween(180), label = "sc_fg_$key")
                        Surface(
                            onClick = { verticalFilter = key },
                            shape = RoundedCornerShape(QuickiRadius.pill),
                            color = bg,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = fg,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = Color(0xFFF0F1F5))
            }
        }

        // Pull-to-refresh body with smooth AnimatedContent across Loading / Error / Results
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
            val isLoading = storesState is UiState.Loading || providersState is UiState.Loading
            val hasError = storesState is UiState.Error
            val contentPhase = when {
                isLoading -> "LOADING"
                hasError -> "ERROR"
                query.isBlank() -> "DISCOVER"
                else -> "RESULTS"
            }

            AnimatedContent(
                targetState = contentPhase,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "search_phase"
            ) { phase ->
                when (phase) {
                    "LOADING" -> SearchLoadingSkeleton()
                    "ERROR" -> ErrorStateView((storesState as UiState.Error).message, onRetry)
                    else -> {
                        val q = query.trim().lowercase()
                        val filteredStores = remember(allStoresList, q, verticalFilter, vegOnly, highRated, under300, fastDelivery, sortBy) {
                            val raw = allStoresList.filter { s ->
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
                            when (sortBy) {
                                SearchSort.RATING -> raw.sortedByDescending { it.rating }
                                SearchSort.ETA -> raw.sortedBy { it.etaMinutes }
                                SearchSort.PRICE -> raw.sortedBy { it.costForTwo }
                                SearchSort.RELEVANCE -> raw
                            }
                        }

                        val matchedItems = remember(allItemsList, storeMap, q, verticalFilter, vegOnly, highRated, under300, fastDelivery, sortBy) {
                            val raw = allItemsList.filter { item ->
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
                            when (sortBy) {
                                SearchSort.RATING -> raw.sortedByDescending { it.rating }
                                SearchSort.PRICE -> raw.sortedBy { it.price }
                                SearchSort.ETA -> raw.sortedBy { storeMap[it.storeId]?.etaMinutes ?: 99L }
                                SearchSort.RELEVANCE -> raw
                            }.take(16)
                        }

                        val matchedProviders = remember(allProvidersList, q, verticalFilter, vegOnly, highRated, under300, fastDelivery) {
                            if (vegOnly || (verticalFilter != "ALL" && verticalFilter != "SERVICES")) emptyList()
                            else allProvidersList.filter { p ->
                                val matchesQ = q.isEmpty() ||
                                    p.name.lowercase().contains(q) ||
                                    p.serviceTypeLabel.lowercase().contains(q) ||
                                    p.skills.any { it.lowercase().contains(q) }
                                val matchesRating = !highRated || p.rating >= 4.0
                                val matchesPrice = !under300 || p.priceStart <= 300L
                                val matchesTime = !fastDelivery || p.etaMinutes <= 40L
                                matchesQ && matchesRating && matchesPrice && matchesTime
                            }
                        }

                        val dynamicTrending = remember(allItemsList, allProvidersList) {
                            val fromItems = allItemsList
                                .filter { it.category.isNotBlank() }
                                .groupBy { it.category.trim().lowercase() }
                                .values
                                .map { items ->
                                    val first = items.first()
                                    TrendingVisualTerm(
                                        term = first.category.trim(),
                                        imageKey = first.imageKey,
                                        imageUrl = first.imageUrl
                                    )
                                }
                            val fromPros = allProvidersList
                                .distinctBy { it.serviceType }
                                .map { p ->
                                    TrendingVisualTerm(
                                        term = p.serviceTypeLabel,
                                        imageKey = p.imageKey,
                                        imageUrl = null
                                    )
                                }
                            (fromItems + fromPros).distinctBy { it.term.lowercase() }.take(8)
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 10.dp, bottom = 108.dp)
                        ) {
                            if (phase == "DISCOVER") {
                                item(key = "search_discovery_hero", contentType = "search_hero") {
                                    SearchDiscoveryHero(
                                        onFocusSearch = { focusRequester.requestFocus() },
                                        modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                                    )
                                }
                                if (recentSearches.isNotEmpty()) {
                                    item(key = "recent_searches", contentType = "recent") {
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
                                                Text("Recent Searches", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary)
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
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(QuickiRadius.pill))
                                                        .clickable { query = term }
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

                                if (dynamicTrending.isNotEmpty()) {
                                    item(key = "trending_visual", contentType = "trending") {
                                        Row(
                                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                            Text("Popular Searches", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = QuickiSpacing.screenHorizontal),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(dynamicTrending, key = { it.term }) { entry ->
                                                val photoRes = remember(entry.imageKey) { photoDrawableForKey(entry.imageKey) }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(72.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            query = entry.term
                                                            onSaveRecent(entry.term)
                                                        }
                                                        .padding(vertical = 4.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = accent.tint,
                                                        border = BorderStroke(1.dp, accent.divider),
                                                        modifier = Modifier.size(62.dp)
                                                    ) {
                                                        if (!entry.imageUrl.isNullOrBlank() || photoRes != null) {
                                                            QuickiShowcaseImage(
                                                                drawableRes = photoRes ?: 0,
                                                                imageUrl = entry.imageUrl,
                                                                contentDescription = entry.term,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        } else {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.TrendingUp,
                                                                    contentDescription = entry.term,
                                                                    tint = accent.primary,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(Modifier.height(6.dp))
                                                    Text(
                                                        text = entry.term,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = accent.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(16.dp))
                                    }
                                }
                            }

                            if (filteredStores.isEmpty() && matchedItems.isEmpty() && matchedProviders.isEmpty()) {
                                item(key = "search_empty", contentType = "empty") {
                                    EmptyStateView(
                                        icon = Icons.Filled.Search,
                                        title = "No matching results",
                                        subtitle = "Try clearing a filter or searching for another item or service.",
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
                                    item(key = "items_hdr", contentType = "header") {
                                        Text(
                                            text = if (q.isEmpty()) "Popular Dishes & Items" else "Dishes & Items (${matchedItems.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textPrimary,
                                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 8.dp)
                                        )
                                    }
                                    items(matchedItems, key = { "i_${it.storeId}_${it.id}" }, contentType = { "dish_row" }) { item ->
                                        val store = storeMap[item.storeId]
                                        val qty = cartQtyByItemId[item.id] ?: 0
                                        DishRow(
                                            name = item.name,
                                            price = item.price,
                                            veg = item.veg,
                                            imageKey = item.imageKey ?: store?.imageKey,
                                            imageUrl = item.imageUrl ?: store?.imageUrl,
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
                                            },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }

                                if (filteredStores.isNotEmpty()) {
                                    item(key = "stores_hdr", contentType = "header") {
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = "Kitchens & Stores (${filteredStores.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textPrimary,
                                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                                        )
                                    }
                                    items(filteredStores, key = { "s_${it.id}" }, contentType = { "store_card" }) { store ->
                                        val ratingCountStr = if (store.reviewCount >= 1000L) "${store.reviewCount / 1000}k+" else if (store.reviewCount > 0L) "${store.reviewCount}" else ""
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                                                .animateItem()
                                        ) {
                                            RestaurantCard(
                                                name = store.name,
                                                imageKey = store.imageKey,
                                                imageUrl = store.imageUrl,
                                                rating = store.rating,
                                                ratingCountLabel = ratingCountStr,
                                                etaLabel = if (store.open) "${store.etaMinutes} min" else "Closed",
                                                isFavorite = store.id in favStores,
                                                offerBadge = if (store.open) store.offerBadge else (store.offerBadge ?: "Closed • Opens soon"),
                                                subtitle = if (store.open) store.cuisineOrCategory else "Unavailable right now • Outside operating hours",
                                                onToggleFavorite = { onToggleFavoriteStore(store.id) },
                                                onClick = {
                                                    if (query.isNotBlank()) onSaveRecent(query)
                                                    if (store.open) onOpenStore(store)
                                                },
                                                modifier = if (store.open) Modifier else Modifier.alpha(0.50f)
                                            )
                                            if (!store.open) {
                                                Surface(
                                                    color = Color(0xE6181A1F),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Lock,
                                                            contentDescription = "Closed",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = store.offerBadge ?: "CLOSED",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = Color.White,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (matchedProviders.isNotEmpty()) {
                                    item(key = "pros_hdr", contentType = "header") {
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = "Service Pros (${matchedProviders.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent.textPrimary,
                                            modifier = Modifier.padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 6.dp)
                                        )
                                    }
                                    items(matchedProviders, key = { "p_${it.id}" }, contentType = { "provider_card" }) { provider ->
                                        ProviderSummaryCard(
                                            provider = provider,
                                            onClick = {
                                                if (query.isNotBlank()) onSaveRecent(query)
                                                onOpenProvider(provider)
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 5.dp)
                                                .animateItem()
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
            },
            storeOpen = store.open
        )
    }
}

@Composable
private fun SearchDiscoveryHero(
    onFocusSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalQuickiAccent.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = accent.primary,
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth().testTag("search_discovery_hero")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(accent.gradientStart, accent.gradientEnd, accent.dark)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Find your next favourite",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.35).sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "Search across food, groceries, and trusted local pros.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
                Surface(
                    onClick = onFocusSearch,
                    shape = RoundedCornerShape(13.dp),
                    color = Color.White,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Start searching",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent.textPrimary
                        )
                    }
                }
            }
        }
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
