package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryItem
import com.example.data.model.Vertical
import com.example.ui.components.CategoryThumbnailImage
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary

@Composable
fun CategoriesScreen(
    activeVertical: Vertical,
    categories: List<CategoryItem>,
    onSelectVertical: (Vertical) -> Unit,
    onOpenSubcategory: (Vertical, CategoryItem) -> Unit,
    isRefreshing: Boolean = false,
    onRetry: () -> Unit = {}
) {
    val accent = LocalQuickiAccent.current
    val verticalCategories = remember(categories, activeVertical) {
        categories.asSequence()
            .filter { it.active && it.vertical.equals(activeVertical.name, ignoreCase = true) }
            .sortedWith(compareBy<CategoryItem> { it.sortOrder }.thenBy { it.name.lowercase() })
            .toList()
    }
    val verticalColor = when (activeVertical) {
        Vertical.FOOD -> FoodPrimary
        Vertical.GROCERY -> GroceryPrimary
        Vertical.SERVICES -> ServicesPrimary
    }
    val headline = when (activeVertical) {
        Vertical.FOOD -> "Find your next favourite"
        Vertical.GROCERY -> "Shop by what you need"
        Vertical.SERVICES -> "Help for home, nearby"
    }
    val supporting = when (activeVertical) {
        Vertical.FOOD -> "Explore cuisines and dishes available around you."
        Vertical.GROCERY -> "Browse everyday essentials from local stores."
        Vertical.SERVICES -> "Choose a service and see bookable packages."
    }

    Column(Modifier.fillMaxSize().background(accent.background)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White)
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Categories",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent.textPrimary
                )
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = accent.textMuted)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerticalChoice("Food", Vertical.FOOD, activeVertical, FoodPrimary, onSelectVertical, Modifier.weight(1f))
                VerticalChoice("Grocery", Vertical.GROCERY, activeVertical, GroceryPrimary, onSelectVertical, Modifier.weight(1f))
                VerticalChoice("Services", Vertical.SERVICES, activeVertical, ServicesPrimary, onSelectVertical, Modifier.weight(1f))
            }
        }

        if (verticalCategories.isEmpty()) {
            if (isRefreshing) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = verticalColor)
                }
            } else {
                EmptyStateView(
                    icon = Icons.Filled.Category,
                    title = "No categories available",
                    subtitle = "We couldn't find categories for this section right now. Try again in a moment.",
                    actionLabel = "Refresh",
                    onAction = onRetry,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(
                    start = QuickiSpacing.screenHorizontal,
                    top = 14.dp,
                    end = QuickiSpacing.screenHorizontal,
                    bottom = 112.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(shape = RoundedCornerShape(20.dp), color = verticalColor.copy(alpha = 0.09f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(14.dp), color = verticalColor, modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Category, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(headline, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary)
                                Text("${verticalCategories.size} live categories", style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                            }
                        }
                    }
                }
                items(verticalCategories, key = { "${activeVertical.name}_${it.id}" }) { category ->
                    CategoryCard(category, activeVertical, verticalColor) {
                        onOpenSubcategory(activeVertical, category)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: CategoryItem,
    vertical: Vertical,
    tint: Color,
    onClick: () -> Unit
) {
    val accent = LocalQuickiAccent.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accent.border.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            .testTag("category_${vertical.name}_${category.id}"),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(9.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1.16f)
                    .clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha = 0.08f))
            ) {
                CategoryThumbnailImage(
                    imageKey = category.imageKey,
                    imageUrl = category.imageUrl,
                    contentDescription = category.name,
                    cornerRadius = 13.dp,
                    modifier = Modifier.fillMaxSize()
                )
                val count = if (vertical == Vertical.SERVICES) category.storeCount else category.itemCount
                if (count > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.96f),
                        modifier = Modifier.align(Alignment.TopStart).padding(7.dp)
                    ) {
                        Text(
                            if (vertical == Vertical.SERVICES) "$count pros" else "$count items",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            Text(
                category.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent.textPrimary,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = when {
                    vertical == Vertical.SERVICES && category.itemCount > 0 -> "${category.itemCount} bookable packages"
                    vertical == Vertical.SERVICES -> "View local services"
                    category.storeCount > 0 -> "${category.storeCount} nearby ${if (category.storeCount == 1) "store" else "stores"}"
                    category.itemCount > 0 -> "Popular nearby picks"
                    else -> "Explore this category"
                },
                style = MaterialTheme.typography.bodySmall,
                color = accent.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VerticalChoice(
    label: String,
    vertical: Vertical,
    selected: Vertical,
    color: Color,
    onSelect: (Vertical) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLocked = vertical == Vertical.GROCERY || vertical == Vertical.SERVICES
    val isSelected = selected == vertical && !isLocked
    Surface(
        onClick = { onSelect(vertical) },
        shape = RoundedCornerShape(50),
        color = if (isSelected) color else Color(0xFFF2F3F5),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLocked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked",
                    tint = Color(0xFF8B95A5),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) Color.White else if (isLocked) Color(0xFF8B95A5) else Color(0xFF5C6470),
                maxLines = 1
            )
        }
    }
}
