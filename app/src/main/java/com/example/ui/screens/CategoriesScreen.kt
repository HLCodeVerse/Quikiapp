package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryItem
import com.example.data.model.Vertical
import com.example.ui.theme.FoodPrimary
import com.example.ui.theme.GroceryPrimary
import com.example.ui.theme.LocalQuickiAccent
import com.example.ui.theme.QuickiSpacing
import com.example.ui.theme.ServicesPrimary

private data class CategoryPresentation(
    val icon: ImageVector,
    val tint: Color,
    val subtitle: String
)

@Composable
fun CategoriesScreen(
    activeVertical: Vertical,
    categories: List<CategoryItem>,
    onSelectVertical: (Vertical) -> Unit,
    onOpenSubcategory: (Vertical, String) -> Unit
) {
    val accent = LocalQuickiAccent.current
    val verticalCategories = remember(categories, activeVertical) {
        categories.filter { it.vertical.equals(activeVertical.name, ignoreCase = true) }
    }
    val fallbackCategories = remember(activeVertical) {
        when (activeVertical) {
            Vertical.FOOD -> listOf("Biryani", "North Indian", "South Indian", "Pizza", "Burgers", "Desserts", "Chai & Snacks")
            Vertical.GROCERY -> listOf("Fresh Produce", "Dairy & Bakery", "Staples", "Snacks", "Beverages", "Household")
            Vertical.SERVICES -> listOf("Electrician", "Plumber", "Cleaning", "AC Repair", "Salon", "Pandit")
        }
    }
    val labels = if (verticalCategories.isNotEmpty()) verticalCategories.map { it.name } else fallbackCategories

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(accent.surfaceSoft)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = QuickiSpacing.screenHorizontal, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Browse by category",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent.textPrimary
            )
            Text(
                text = when (activeVertical) {
                    Vertical.FOOD -> "Find the right cuisine for your next craving."
                    Vertical.GROCERY -> "Shop everyday essentials by what you need."
                    Vertical.SERVICES -> "Book trusted local help for your home."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = accent.textMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerticalChoice("Food", Vertical.FOOD, activeVertical, FoodPrimary, onSelectVertical)
                VerticalChoice("Grocery", Vertical.GROCERY, activeVertical, GroceryPrimary, onSelectVertical)
                VerticalChoice("Services", Vertical.SERVICES, activeVertical, ServicesPrimary, onSelectVertical)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accent.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when (activeVertical) {
                                Vertical.FOOD -> "Make your next meal memorable"
                                Vertical.GROCERY -> "Your essentials, one tap away"
                                Vertical.SERVICES -> "Small fixes. Big relief."
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "Curated categories · Clear pricing · Quick checkout",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
            }
            items(labels, key = { "category_${activeVertical.name}_$it" }) { label ->
                val presentation = categoryPresentation(activeVertical, label)
                Surface(
                    onClick = { onOpenSubcategory(activeVertical, label) },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("category_${activeVertical.name}_${label.lowercase().replace(" ", "_")}"),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = presentation.tint.copy(alpha = 0.12f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(presentation.icon, contentDescription = label, tint = presentation.tint, modifier = Modifier.size(23.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent.textPrimary)
                            Text(presentation.subtitle, style = MaterialTheme.typography.bodySmall, color = accent.textMuted)
                        }
                        Text("Explore", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = presentation.tint)
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalChoice(
    label: String,
    vertical: Vertical,
    selected: Vertical,
    color: Color,
    onSelect: (Vertical) -> Unit
) {
    Surface(
        onClick = { onSelect(vertical) },
        shape = RoundedCornerShape(50),
        color = if (selected == vertical) color else Color(0xFFF5F6F8),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected == vertical) Color.White else Color(0xFF5C6470),
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        )
    }
}

private fun categoryPresentation(vertical: Vertical, label: String): CategoryPresentation {
    val normalized = label.lowercase()
    return when (vertical) {
        Vertical.FOOD -> when {
            "pizza" in normalized -> CategoryPresentation(Icons.Filled.BakeryDining, FoodPrimary, "Cheesy, warm, and ready to share")
            "dessert" in normalized -> CategoryPresentation(Icons.Filled.Spa, FoodPrimary, "Sweet treats for every mood")
            "biryani" in normalized -> CategoryPresentation(Icons.Filled.Restaurant, FoodPrimary, "Comforting bowls packed with flavour")
            else -> CategoryPresentation(Icons.Filled.Restaurant, FoodPrimary, "Popular dishes from local kitchens")
        }
        Vertical.GROCERY -> when {
            "produce" in normalized -> CategoryPresentation(Icons.Filled.Eco, GroceryPrimary, "Fresh fruits and vegetables")
            "dairy" in normalized -> CategoryPresentation(Icons.Filled.ShoppingBasket, GroceryPrimary, "Daily dairy and bakery staples")
            "beverage" in normalized -> CategoryPresentation(Icons.Filled.WaterDrop, GroceryPrimary, "Drinks for every occasion")
            else -> CategoryPresentation(Icons.Filled.LocalGroceryStore, GroceryPrimary, "Everyday essentials, delivered")
        }
        Vertical.SERVICES -> when {
            "electric" in normalized -> CategoryPresentation(Icons.Filled.Bolt, ServicesPrimary, "Reliable power and wiring help")
            "plumb" in normalized -> CategoryPresentation(Icons.Filled.WaterDrop, ServicesPrimary, "Fix leaks and water issues")
            "clean" in normalized -> CategoryPresentation(Icons.Filled.CleaningServices, ServicesPrimary, "A fresher, cleaner home")
            "ac" in normalized -> CategoryPresentation(Icons.Filled.AcUnit, ServicesPrimary, "Cooling support when you need it")
            else -> CategoryPresentation(Icons.Filled.HomeRepairService, ServicesPrimary, "Verified local professionals")
        }
    }
}
